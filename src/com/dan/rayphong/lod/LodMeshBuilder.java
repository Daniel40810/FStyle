package com.dan.rayphong.lod;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <b>LodMeshBuilder</b> — Factory für {@link LodMesh}-Objekte.
 *
 * <p>Stellt zwei statische Factory-Methoden bereit:</p>
 * <ul>
 *   <li>{@link #build(Mesh)} — Erstellt ein {@link LodMesh} aus einem beliebigen
 *       Quell-Mesh via Vertex-Grid-Clustering-Decimation.</li>
 *   <li>{@link #createSphereLodMesh(float)} — Erstellt ein {@link LodMesh} mit
 *       vier Icosphere-Stufen (Subdivision 0–3: 8 / 32 / 128 / 512 Dreiecke).</li>
 * </ul>
 *
 * <h3>Vertex-Grid-Clustering</h3>
 * <ol>
 *   <li>AABB des Quell-Meshs berechnen.</li>
 *   <li>3D-Gitter der Auflösung {@code gridRes³} anlegen.</li>
 *   <li>Jeden Vertex einer Gitterzelle zuordnen.</li>
 *   <li>Pro Zelle: Position, Normale und UV der enthaltenen Vertices mitteln.</li>
 *   <li>Faces remappen; degenerierte Dreiecke (zwei gleiche Indices) verwerfen.</li>
 * </ol>
 *
 * <h3>Icosphere-Subdivision</h3>
 * <p>Startet mit einem Oktaeder (8 Dreiecke) und teilt jede Kante mittels
 * Midpoint-Cache auf. Alle neuen Vertices werden auf den Kugelradius normiert.
 * CCW-Wicklung bleibt erhalten (kompatibel mit dem Rasterizer-Backface-Culling).</p>
 *
 * @author com.dan
 */
public final class LodMeshBuilder {

    private LodMeshBuilder() { }

    // ================================================================ build(Mesh)

    /**
     * Erzeugt ein {@link LodMesh} aus einem beliebigen Quell-Mesh.
     *
     * <ul>
     *   <li>{@link LodLevel#FULL}     — Quell-Mesh unverändert</li>
     *   <li>{@link LodLevel#MEDIUM}   — Grid-Decimation, gridRes = 10</li>
     *   <li>{@link LodLevel#LOW}      — Grid-Decimation, gridRes = 4</li>
     *   <li>{@link LodLevel#IMPOSTOR} — Oktaeder-Proxy (Hüllkugel-Radius)</li>
     * </ul>
     *
     * @param source Quell-Mesh (muss mindestens ein Dreieck enthalten)
     * @return vollständig initialisiertes {@link LodMesh}
     */
    public static LodMesh build(Mesh source) {
        // Hüllkugel-Radius aus dem Quell-Mesh ableiten
        float maxR2 = 0f;
        for (Vec3 p : source.positions) {
            float r2 = p.x * p.x + p.y * p.y + p.z * p.z;
            if (r2 > maxR2) maxR2 = r2;
        }
        float bsr = (float) Math.sqrt(maxR2);

        Mesh[] meshes = new Mesh[LodLevel.values().length];
        meshes[LodLevel.FULL.ordinal()]     = source;
        meshes[LodLevel.MEDIUM.ordinal()]   = decimateGrid(source, 10);
        meshes[LodLevel.LOW.ordinal()]      = decimateGrid(source,  4);
        meshes[LodLevel.IMPOSTOR.ordinal()] = buildOctahedron(bsr);

        return new LodMesh(meshes, bsr);
    }

    // ================================================================ createSphereLodMesh

    /**
     * Erzeugt ein {@link LodMesh} aus konzentrischen Icospheres.
     *
     * <ul>
     *   <li>{@link LodLevel#FULL}     — Subdivision 3 → 512 Dreiecke</li>
     *   <li>{@link LodLevel#MEDIUM}   — Subdivision 2 → 128 Dreiecke</li>
     *   <li>{@link LodLevel#LOW}      — Subdivision 1 →  32 Dreiecke</li>
     *   <li>{@link LodLevel#IMPOSTOR} — Subdivision 0 →   8 Dreiecke (Oktaeder)</li>
     * </ul>
     *
     * @param radius Kugelradius in Welteinheiten
     * @return vollständig initialisiertes {@link LodMesh}
     */
    public static LodMesh createSphereLodMesh(float radius) {
        Mesh[] meshes = new Mesh[LodLevel.values().length];
        meshes[LodLevel.FULL.ordinal()]     = buildIcosphere(radius, 3); //  512 Dreiecke
        meshes[LodLevel.MEDIUM.ordinal()]   = buildIcosphere(radius, 2); //  128 Dreiecke
        meshes[LodLevel.LOW.ordinal()]      = buildIcosphere(radius, 1); //   32 Dreiecke
        meshes[LodLevel.IMPOSTOR.ordinal()] = buildOctahedron(radius);   //    8 Dreiecke

        return new LodMesh(meshes, radius);
    }

    // ================================================================ Grid-Decimation

    /**
     * Reduziert ein Mesh durch Vertex-Grid-Clustering.
     *
     * @param src     Quell-Mesh
     * @param gridRes Auflösung des 3D-Gitters (je niedriger, desto stärker die Reduktion)
     * @return reduziertes Mesh; fällt auf {@code src} zurück, wenn keine Faces übrig bleiben
     */
    private static Mesh decimateGrid(Mesh src, int gridRes) {
        final int nv = src.positions.length;

        // ---- AABB -------------------------------------------------------------
        float minX =  Float.MAX_VALUE, minY =  Float.MAX_VALUE, minZ =  Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        for (Vec3 p : src.positions) {
            if (p.x < minX) minX = p.x; if (p.x > maxX) maxX = p.x;
            if (p.y < minY) minY = p.y; if (p.y > maxY) maxY = p.y;
            if (p.z < minZ) minZ = p.z; if (p.z > maxZ) maxZ = p.z;
        }
        // Degenerations-Schutz
        float dx = maxX - minX; if (dx < 1e-6f) dx = 1e-6f;
        float dy = maxY - minY; if (dy < 1e-6f) dy = 1e-6f;
        float dz = maxZ - minZ; if (dz < 1e-6f) dz = 1e-6f;

        // ---- Vertex → Zelle --------------------------------------------------
        final int G = gridRes;
        int[] cellIndex = new int[nv];
        for (int i = 0; i < nv; i++) {
            Vec3 p  = src.positions[i];
            int  cx = Math.min((int)((p.x - minX) / dx * G), G - 1);
            int  cy = Math.min((int)((p.y - minY) / dy * G), G - 1);
            int  cz = Math.min((int)((p.z - minZ) / dz * G), G - 1);
            cellIndex[i] = cx + cy * G + cz * G * G;
        }

        // ---- Vertices pro Zelle akkumulieren ---------------------------------
        final int totalCells = G * G * G;
        float[] sumPX = new float[totalCells], sumPY = new float[totalCells], sumPZ = new float[totalCells];
        float[] sumNX = new float[totalCells], sumNY = new float[totalCells], sumNZ = new float[totalCells];
        float[] sumU  = new float[totalCells], sumV  = new float[totalCells];
        int[]   cnt   = new int[totalCells];

        for (int i = 0; i < nv; i++) {
            int  c  = cellIndex[i];
            Vec3 p  = src.positions[i];
            Vec3 n  = src.normals[i];
            Vec2 uv = src.uvs[i];
            sumPX[c] += p.x;  sumPY[c] += p.y;  sumPZ[c] += p.z;
            sumNX[c] += n.x;  sumNY[c] += n.y;  sumNZ[c] += n.z;
            sumU[c]  += uv.u; sumV[c]  += uv.v;
            cnt[c]++;
        }

        // ---- Repräsentanten pro Zelle erzeugen -------------------------------
        int[] cellToNew = new int[totalCells];
        Arrays.fill(cellToNew, -1);

        List<Vec3> newPos  = new ArrayList<Vec3>();
        List<Vec3> newNorm = new ArrayList<Vec3>();
        List<Vec2> newUVs  = new ArrayList<Vec2>();

        for (int c = 0; c < totalCells; c++) {
            if (cnt[c] == 0) continue;
            float inv = 1f / cnt[c];
            newPos.add(new Vec3(sumPX[c] * inv, sumPY[c] * inv, sumPZ[c] * inv));
            // Gemittelte Normale normalisieren
            float nx = sumNX[c] * inv, ny = sumNY[c] * inv, nz = sumNZ[c] * inv;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1e-6f) { nx /= len; ny /= len; nz /= len; }
            else              { ny = 1f; }
            newNorm.add(new Vec3(nx, ny, nz));
            newUVs.add(new Vec2(sumU[c] * inv, sumV[c] * inv));
            cellToNew[c] = newPos.size() - 1;
        }

        // ---- Faces remappen, degenerierte verwerfen --------------------------
        List<Integer> newFaces = new ArrayList<Integer>();
        for (int i = 0; i < src.faces.length; i += 3) {
            int a = cellToNew[cellIndex[src.faces[i    ]]];
            int b = cellToNew[cellIndex[src.faces[i + 1]]];
            int c = cellToNew[cellIndex[src.faces[i + 2]]];
            if (a < 0 || b < 0 || c < 0) continue;
            if (a == b || b == c || a == c) continue; // degeneriert
            newFaces.add(a); newFaces.add(b); newFaces.add(c);
        }

        if (newFaces.isEmpty()) return src; // Fallback: Quell-Mesh beibehalten

        Vec3[] pArr = newPos.toArray(new Vec3[0]);
        Vec3[] nArr = newNorm.toArray(new Vec3[0]);
        Vec2[] uArr = newUVs.toArray(new Vec2[0]);
        int[]  fArr = new int[newFaces.size()];
        for (int i = 0; i < fArr.length; i++) fArr[i] = newFaces.get(i);

        return new Mesh(pArr, nArr, uArr, fArr);
    }

    // ================================================================ Icosphere

    /**
     * Baut eine Icosphere aus einem Oktaeder durch wiederholte Kantenmittelpunkt-Subdivision.
     *
     * <p>CCW-Wicklung bleibt bei jedem Subdivision-Schritt erhalten und ist mit dem
     * Rasterizer-Backface-Culling kompatibel.</p>
     *
     * @param radius       Kugelradius
     * @param subdivisions Anzahl der Subdivision-Schritte (0 = Oktaeder, 8 Dreiecke)
     * @return fertiger Mesh mit Positionen, Normalen und sphärischen UVs
     */
    private static Mesh buildIcosphere(float radius, int subdivisions) {
        // ---- Start-Oktaeder -------------------------------------------------
        //   0=top(0,r,0)  1=bot(0,-r,0)
        //   2=right(r,0,0) 3=left(-r,0,0)
        //   4=front(0,0,r) 5=back(0,0,-r)
        List<Vec3>  verts = new ArrayList<Vec3>();
        List<int[]> tris  = new ArrayList<int[]>();

        verts.add(new Vec3( 0,  radius,  0));  // 0 top
        verts.add(new Vec3( 0, -radius,  0));  // 1 bot
        verts.add(new Vec3( radius,  0,  0));  // 2 right
        verts.add(new Vec3(-radius,  0,  0));  // 3 left
        verts.add(new Vec3( 0,  0,  radius)); // 4 front
        verts.add(new Vec3( 0,  0, -radius)); // 5 back

        // Obere Kappe — CCW nach außen (verifiziert per Kreuzprodukt)
        tris.add(new int[]{0, 4, 2});
        tris.add(new int[]{0, 2, 5});
        tris.add(new int[]{0, 5, 3});
        tris.add(new int[]{0, 3, 4});
        // Untere Kappe — CCW nach außen
        tris.add(new int[]{1, 2, 4});
        tris.add(new int[]{1, 5, 2});
        tris.add(new int[]{1, 3, 5});
        tris.add(new int[]{1, 4, 3});

        // ---- Subdivision-Schritte -------------------------------------------
        for (int s = 0; s < subdivisions; s++) {
            Map<Long, Integer> midCache = new HashMap<Long, Integer>();
            List<int[]>        newTris  = new ArrayList<int[]>();

            for (int[] tri : tris) {
                int a  = tri[0], b  = tri[1], c  = tri[2];
                int ab = midpointVertex(verts, midCache, a,  b, radius);
                int bc = midpointVertex(verts, midCache, b,  c, radius);
                int ca = midpointVertex(verts, midCache, c,  a, radius);

                // Vier CCW-Teildreiecke (Wicklung bleibt bei Mittelungssubdivision erhalten)
                newTris.add(new int[]{ a, ab, ca});
                newTris.add(new int[]{ab,  b, bc});
                newTris.add(new int[]{ca, bc,  c});
                newTris.add(new int[]{ab, bc, ca});
            }
            tris = newTris;
        }

        // ---- Arrays aufbauen ------------------------------------------------
        final int nv = verts.size();
        final int nt = tris.size();

        Vec3[] positions = new Vec3[nv];
        Vec3[] normals   = new Vec3[nv];
        Vec2[] uvs       = new Vec2[nv];
        int[]  faces     = new int[nt * 3];

        for (int i = 0; i < nv; i++) {
            Vec3  p   = verts.get(i);
            positions[i] = p;
            // Normale = normierte Position (Einheitskugel)
            float len = (float) Math.sqrt(p.x * p.x + p.y * p.y + p.z * p.z);
            normals[i]   = (len > 1e-6f)
                    ? new Vec3(p.x / len, p.y / len, p.z / len)
                    : new Vec3(0, 1, 0);
            // Sphärische UV-Abbildung (atan2 / asin)
            float u = 0.5f + (float)(Math.atan2(p.z, p.x) / (2.0 * Math.PI));
            float v = 0.5f - (float)(Math.asin(
                    Math.max(-1.0, Math.min(1.0, p.y / radius))) / Math.PI);
            uvs[i] = new Vec2(u, v);
        }
        for (int i = 0; i < nt; i++) {
            faces[i * 3    ] = tris.get(i)[0];
            faces[i * 3 + 1] = tris.get(i)[1];
            faces[i * 3 + 2] = tris.get(i)[2];
        }

        return new Mesh(positions, normals, uvs, faces);
    }

    /**
     * Berechnet den Mittelpunkt-Vertex der Kante (a, b), normiert ihn auf die Kugel
     * und cacht das Ergebnis (Kanten-unabhängig von Reihenfolge).
     */
    private static int midpointVertex(List<Vec3> verts, Map<Long, Integer> cache,
                                       int a, int b, float radius) {
        // Symmetrischer Schlüssel (kleinerer Index zuerst)
        long key = (a < b) ? ((long) a << 32 | b) : ((long) b << 32 | a);
        Integer idx = cache.get(key);
        if (idx != null) return idx;

        Vec3 pa = verts.get(a);
        Vec3 pb = verts.get(b);
        float mx = (pa.x + pb.x) * 0.5f;
        float my = (pa.y + pb.y) * 0.5f;
        float mz = (pa.z + pb.z) * 0.5f;
        // Auf Kugelradius projizieren
        float len = (float) Math.sqrt(mx * mx + my * my + mz * mz);
        if (len < 1e-6f) len = 1f;
        verts.add(new Vec3(mx / len * radius, my / len * radius, mz / len * radius));

        idx = verts.size() - 1;
        cache.put(key, idx);
        return idx;
    }

    // ================================================================ Oktaeder-Proxy

    /**
     * Baut einen Oktaeder mit dem angegebenen Hüllkugel-Radius (= Subdivision 0).
     *
     * @param radius Hüllkugel-Radius
     * @return Oktaeder-Mesh (8 Dreiecke)
     */
    private static Mesh buildOctahedron(float radius) {
        return buildIcosphere(radius, 0);
    }
}
