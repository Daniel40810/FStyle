package com.dan.fregattachart;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Kleiner, allokationsarmer Mesh-Zusammenbauer für die Regatta-Geometrie
 * (Rumpf, Segel, Mast, Bojen, Kielwasser).
 *
 * <p>Der {@code com.dan.rayphong}-Rasterizer betreibt Backface-Culling im View-Raum,
 * deshalb ist die Wickelreihenfolge relevant: {@link #quad(int, int, int, int)} erwartet
 * die Ecken gegen den Uhrzeigersinn von der Sichtseite aus. Für einseitige Flächen, die
 * von beiden Seiten sichtbar sein müssen (Segel, Flaggen), gibt es
 * {@link #quadDoubleSided(int, int, int, int)} — dort wird das Dreieckspaar zusätzlich in
 * umgekehrter Reihenfolge emittiert.</p>
 *
 * <p>Normalen werden beim {@link #build()} aus flächengewichteten Face-Normalen gemittelt
 * (weiche Schattierung). {@link #buildFlat()} dupliziert stattdessen alle Vertices und
 * erzeugt harte Kanten.</p>
 */
public final class FMeshBuilder {

    private final List<Vec3> positions = new ArrayList<Vec3>();
    private final List<Vec2> uvs = new ArrayList<Vec2>();
    private final List<Integer> faces = new ArrayList<Integer>();

    public FMeshBuilder() {
    }

    public int vertexCount() {
        return positions.size();
    }

    public int triangleCount() {
        return faces.size() / 3;
    }

    public int vertex(float x, float y, float z) {
        return vertex(x, y, z, 0f, 0f);
    }

    public int vertex(float x, float y, float z, float u, float v) {
        positions.add(new Vec3(x, y, z));
        uvs.add(new Vec2(u, v));
        return positions.size() - 1;
    }

    public int vertex(Vec3 p, float u, float v) {
        return vertex(p.x, p.y, p.z, u, v);
    }

    public void triangle(int a, int b, int c) {
        faces.add(Integer.valueOf(a));
        faces.add(Integer.valueOf(b));
        faces.add(Integer.valueOf(c));
    }

    public void triangleDoubleSided(int a, int b, int c) {
        triangle(a, b, c);
        triangle(c, b, a);
    }

    public void quad(int a, int b, int c, int d) {
        triangle(a, b, c);
        triangle(a, c, d);
    }

    public void quadDoubleSided(int a, int b, int c, int d) {
        quad(a, b, c, d);
        quad(d, c, b, a);
    }

    /** Hängt ein weiteres Builder-Ergebnis an (Indizes werden verschoben). */
    public void append(FMeshBuilder other) {
        int base = positions.size();
        positions.addAll(other.positions);
        uvs.addAll(other.uvs);
        for (int i = 0; i < other.faces.size(); i++) {
            faces.add(Integer.valueOf(other.faces.get(i).intValue() + base));
        }
    }

    /** Weich schattiertes Mesh mit gemittelten Vertex-Normalen. */
    public Mesh build() {
        int n = positions.size();
        Vec3[] pos = positions.toArray(new Vec3[n]);
        Vec2[] uv = uvs.toArray(new Vec2[n]);
        int[] idx = toIntArray(faces);
        Vec3[] normals = smoothNormals(pos, idx);
        return new Mesh(pos, normals, uv, idx);
    }

    /** Facettiertes Mesh mit harten Kanten (jede Fläche eigene Vertices). */
    public Mesh buildFlat() {
        int triCount = faces.size() / 3;
        Vec3[] pos = new Vec3[triCount * 3];
        Vec3[] nrm = new Vec3[triCount * 3];
        Vec2[] uv = new Vec2[triCount * 3];
        int[] idx = new int[triCount * 3];

        for (int t = 0; t < triCount; t++) {
            int a = faces.get(t * 3).intValue();
            int b = faces.get(t * 3 + 1).intValue();
            int c = faces.get(t * 3 + 2).intValue();
            Vec3 pa = positions.get(a);
            Vec3 pb = positions.get(b);
            Vec3 pc = positions.get(c);
            Vec3 n = safeNormal(pb.sub(pa).cross(pc.sub(pa)));

            pos[t * 3] = pa;
            pos[t * 3 + 1] = pb;
            pos[t * 3 + 2] = pc;
            nrm[t * 3] = n;
            nrm[t * 3 + 1] = n;
            nrm[t * 3 + 2] = n;
            uv[t * 3] = uvs.get(a);
            uv[t * 3 + 1] = uvs.get(b);
            uv[t * 3 + 2] = uvs.get(c);
            idx[t * 3] = t * 3;
            idx[t * 3 + 1] = t * 3 + 1;
            idx[t * 3 + 2] = t * 3 + 2;
        }
        return new Mesh(pos, nrm, uv, idx);
    }

    // ---- Hilfsgeometrie ----------------------------------------------

    /**
     * Zylinder entlang der Y-Achse von {@code y0} bis {@code y1}, geschlossene Deckel.
     * Nützlich für Masten, Bojenstangen und Zielpfosten.
     */
    public void cylinder(float cx, float cz, float y0, float y1, float radius, int segments) {
        int bottomCenter = vertex(cx, y0, cz, 0.5f, 0f);
        int topCenter = vertex(cx, y1, cz, 0.5f, 1f);
        int[] lower = new int[segments];
        int[] upper = new int[segments];
        for (int i = 0; i < segments; i++) {
            double a = i * 2.0 * Math.PI / segments;
            float x = cx + (float) Math.cos(a) * radius;
            float z = cz + (float) Math.sin(a) * radius;
            float u = (float) i / segments;
            lower[i] = vertex(x, y0, z, u, 0f);
            upper[i] = vertex(x, y1, z, u, 1f);
        }
        for (int i = 0; i < segments; i++) {
            int j = (i + 1) % segments;
            quad(lower[j], lower[i], upper[i], upper[j]);   // Mantel, Normale nach außen
            triangle(bottomCenter, lower[i], lower[j]);     // Boden, Normale -Y
            triangle(topCenter, upper[j], upper[i]);        // Deckel, Normale +Y
        }
    }

    /** Kegel entlang der Y-Achse: Basis bei {@code y0}, Spitze bei {@code y1}. */
    public void cone(float cx, float cz, float y0, float y1, float radius, int segments) {
        int apex = vertex(cx, y1, cz, 0.5f, 1f);
        int center = vertex(cx, y0, cz, 0.5f, 0f);
        int[] ring = new int[segments];
        for (int i = 0; i < segments; i++) {
            double a = i * 2.0 * Math.PI / segments;
            ring[i] = vertex(cx + (float) Math.cos(a) * radius, y0, cz + (float) Math.sin(a) * radius,
                    (float) i / segments, 0f);
        }
        for (int i = 0; i < segments; i++) {
            int j = (i + 1) % segments;
            triangle(ring[j], ring[i], apex);   // Mantel, Normale nach außen
            triangle(center, ring[i], ring[j]); // Boden, Normale -Y
        }
    }

    /** Horizontale Scheibe in der XZ-Ebene (Normale +Y) — für weiche Schatten unter den Booten. */
    public void disc(float cx, float y, float cz, float radius, int segments) {
        int center = vertex(cx, y, cz, 0.5f, 0.5f);
        int[] ring = new int[segments];
        for (int i = 0; i < segments; i++) {
            double a = i * 2.0 * Math.PI / segments;
            float dx = (float) Math.cos(a);
            float dz = (float) Math.sin(a);
            ring[i] = vertex(cx + dx * radius, y, cz + dz * radius, 0.5f + dx * 0.5f, 0.5f + dz * 0.5f);
        }
        for (int i = 0; i < segments; i++) {
            int j = (i + 1) % segments;
            // Von oben (+Y) betrachtet gegen den Uhrzeigersinn -> gleiche Wicklung wie MeshFactory.plane
            triangle(center, ring[j], ring[i]);
        }
    }

    // ---- intern ------------------------------------------------------

    private static Vec3[] smoothNormals(Vec3[] pos, int[] idx) {
        Vec3[] acc = new Vec3[pos.length];
        for (int i = 0; i < acc.length; i++) {
            acc[i] = Vec3.ZERO;
        }
        for (int t = 0; t < idx.length / 3; t++) {
            int a = idx[t * 3];
            int b = idx[t * 3 + 1];
            int c = idx[t * 3 + 2];
            // NICHT normiert akkumulieren -> größere Flächen wiegen stärker (Standardverfahren)
            Vec3 fn = pos[b].sub(pos[a]).cross(pos[c].sub(pos[a]));
            acc[a] = acc[a].add(fn);
            acc[b] = acc[b].add(fn);
            acc[c] = acc[c].add(fn);
        }
        Vec3[] out = new Vec3[pos.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = safeNormal(acc[i]);
        }
        return out;
    }

    private static Vec3 safeNormal(Vec3 v) {
        float len = v.length();
        if (len < 1e-9f) {
            return new Vec3(0, 1, 0);
        }
        return v.scale(1f / len);
    }

    private static int[] toIntArray(List<Integer> list) {
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.get(i).intValue();
        }
        return out;
    }
}
