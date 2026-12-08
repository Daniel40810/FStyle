package com.dan.f3dmesh;

import com.dan.fdal.spatial.MeshData;
import com.dan.fdal.spatial.Point3D;
import com.dan.fdal.spatial.Vector3D;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Echte 3D-Delaunay-Tetraedrisierung (Bowyer-Watson ueber Tetraeder statt
 * Dreiecken/Kanten wie im klassischen 2D-Fall), ersetzt {@link NaiveFanMeshGenerator}.
 * <p>
 * <b>Wichtig zu verstehen (bewusste Entscheidung, kein Bug):</b> Das Ergebnis
 * ist die <b>konvexe Huelle</b> (Shrink-Wrap) der Punktwolke, nicht ein
 * Hoehenfeld/TIN wie man es aus GIS/Terrain-Kontext evtl. erwarten wuerde.
 * Punkte, die im Inneren der Huelle liegen (keine Randpunkte der Punktwolke),
 * werden NICHT Teil des Mesh - sie bleiben als Punkte sichtbar, tragen aber
 * keine Flaeche bei. Fuer konkave Formen (z.B. ein "L" aus Punkten) wird die
 * Konkavitaet ueberbrueckt, nicht nachgebildet. Falls du spaeter ein echtes
 * Hoehenfeld (2.5D-Delaunay in X/Y, Z als Hoehe) brauchst, sag Bescheid -
 * das waere ein separater, einfacherer Generator (kein Tetraeder-Handling noetig).
 * <p>
 * <b>Bekannte Grenze:</b> Exakt komplanare Punktmengen (z.B. alle Z=0) haben
 * kein wohldefiniertes 3D-Delaunay (Volumen=0 fuer jedes moegliche Tetraeder).
 * Degenerierte Tetraeder werden erkannt und uebersprungen (kein Crash), das
 * Ergebnis ist dann aber ein leeres oder sehr luecken haftes Mesh - siehe
 * {@link #DEGENERACY_EPSILON}.
 * <p>
 * <b>Performance:</b> Naive Implementierung ohne raeumlichen Index (O(n^2)-artig
 * ueber alle Tetraeder je Einfuegung). Fuer manuell platzierte Punktmengen
 * (typischerweise weit unter 500) mehr als ausreichend; bei mehreren tausend
 * automatisiert importierten Punkten ggf. Profiling/Optimierung noetig.
 */
public final class DelaunayMeshGenerator implements MeshGenerator {

    /** Sicherheitsfaktor fuer die Groesse des einhuellenden Super-Tetraeders relativ zur Punktwolken-Diagonale. */
    private static final double SUPER_TET_MARGIN = 20.0;

    /** Numerische Toleranz beim Umkugel-Test (vermeidet Flackern durch Gleitkomma-Rauschen exakt auf dem Rand). */
    private static final double CIRCUMSPHERE_TOLERANCE = 1e-9;

    /** Relative Toleranz (skaliert mit Kantenlaenge^3) zur Erkennung entarteter (quasi-komplanarer) Tetraeder. */
    private static final double DEGENERACY_EPSILON = 1e-9;

    @Override
    public MeshData generate(Point3D[] vertices) {
        int n = vertices == null ? 0 : vertices.length;
        if (n < 4) {
            return new MeshData(new int[0][], zeroVectors(n));
        }

        Point3D[] combined = buildCombinedPoints(vertices);
        int superStart = n;

        List<Tetrahedron> tetrahedra = new ArrayList<>();
        tetrahedra.add(new Tetrahedron(n, n + 1, n + 2, n + 3, combined));

        for (int i = 0; i < n; i++) {
            insertPoint(tetrahedra, combined, i);
        }

        List<Tetrahedron> finalTets = new ArrayList<>();
        for (Tetrahedron t : tetrahedra) {
            if (!t.touchesSuper(superStart)) {
                finalTets.add(t);
            }
        }

        int[][] hullTriangles = extractHullTriangles(finalTets, combined);
        Vector3D[] normals = computeVertexNormals(vertices, hullTriangles);

        return new MeshData(hullTriangles, normals);
    }

    // ------------------------------------------------------------------
    // Bowyer-Watson Kernschleife
    // ------------------------------------------------------------------

    private static void insertPoint(List<Tetrahedron> tetrahedra, Point3D[] combined, int pointIndex) {
        Point3D p = combined[pointIndex];

        List<Tetrahedron> bad = new ArrayList<>();
        for (Tetrahedron t : tetrahedra) {
            if (t.circumsphereContains(p)) {
                bad.add(t);
            }
        }
        if (bad.isEmpty()) {
            // Sollte innerhalb des Super-Tetraeders nicht vorkommen; defensiv statt Exception.
            return;
        }

        // Cavity-Rand ermitteln: Flaechen, die in genau einem Bad-Tetraeder vorkommen
        // (Toggle-Technik - verallgemeinert das 2D-Kanten-Verfahren auf 3D-Dreiecksflaechen).
        Map<FaceKey, int[]> boundary = new LinkedHashMap<>();
        for (Tetrahedron t : bad) {
            for (int[] face : t.faces()) {
                FaceKey key = new FaceKey(face[0], face[1], face[2]);
                if (boundary.containsKey(key)) {
                    boundary.remove(key);
                } else {
                    boundary.put(key, face);
                }
            }
        }

        tetrahedra.removeAll(bad);

        for (int[] face : boundary.values()) {
            Tetrahedron nt = new Tetrahedron(face[0], face[1], face[2], pointIndex, combined);
            if (!nt.degenerate) {
                tetrahedra.add(nt);
            }
            // sonst: entartetes (quasi-komplanares) Tetraeder - bewusst uebersprungen, siehe Klassen-Doku.
        }
    }

    // ------------------------------------------------------------------
    // Huellflaechen-Extraktion + Orientierung
    // ------------------------------------------------------------------

    private static int[][] extractHullTriangles(List<Tetrahedron> finalTets, Point3D[] combined) {
        Map<FaceKey, FaceOcc> map = new LinkedHashMap<>();
        for (Tetrahedron t : finalTets) {
            for (int[] face : t.faces()) {
                FaceKey key = new FaceKey(face[0], face[1], face[2]);
                FaceOcc occ = map.get(key);
                if (occ == null) {
                    map.put(key, new FaceOcc(face[0], face[1], face[2], t));
                } else {
                    occ.count++;
                }
            }
        }

        List<int[]> result = new ArrayList<>();
        for (FaceOcc occ : map.values()) {
            if (occ.count == 1) {
                result.add(orientOutward(occ.a, occ.b, occ.c, occ.owner, combined));
            }
        }
        return result.toArray(new int[0][]);
    }

    /** Richtet eine Huellflaeche so aus, dass ihre Normale vom Schwerpunkt des einzigen anliegenden Tetraeders wegzeigt. */
    private static int[] orientOutward(int a, int b, int c, Tetrahedron owner, Point3D[] pts) {
        Point3D pa = pts[a];
        Point3D pb = pts[b];
        Point3D pc = pts[c];

        double ux = pb.x - pa.x;
        double uy = pb.y - pa.y;
        double uz = pb.z - pa.z;
        double vx = pc.x - pa.x;
        double vy = pc.y - pa.y;
        double vz = pc.z - pa.z;

        double nx = uy * vz - uz * vy;
        double ny = uz * vx - ux * vz;
        double nz = ux * vy - uy * vx;

        Point3D centroid = owner.centroid(pts);
        double tox = centroid.x - pa.x;
        double toy = centroid.y - pa.y;
        double toz = centroid.z - pa.z;

        double dot = nx * tox + ny * toy + nz * toz;
        return dot > 0 ? new int[]{a, c, b} : new int[]{a, b, c};
    }

    // ------------------------------------------------------------------
    // Normalen (flaechengewichtet ueber Kreuzprodukt-Magnitude)
    // ------------------------------------------------------------------

    private static Vector3D[] computeVertexNormals(Point3D[] vertices, int[][] triangles) {
        Vector3D[] accum = new Vector3D[vertices.length];
        for (int i = 0; i < accum.length; i++) {
            accum[i] = new Vector3D(0, 0, 0);
        }

        for (int[] tri : triangles) {
            Point3D pa = vertices[tri[0]];
            Point3D pb = vertices[tri[1]];
            Point3D pc = vertices[tri[2]];
            Vector3D u = new Vector3D(pb.x - pa.x, pb.y - pa.y, pb.z - pa.z);
            Vector3D v = new Vector3D(pc.x - pa.x, pc.y - pa.y, pc.z - pa.z);
            Vector3D faceNormal = Vector3D.cross(u, v); // Magnitude ~ 2*Flaeche -> natuerliche Flaechen-Gewichtung

            accum[tri[0]] = accum[tri[0]].add(faceNormal);
            accum[tri[1]] = accum[tri[1]].add(faceNormal);
            accum[tri[2]] = accum[tri[2]].add(faceNormal);
        }

        Vector3D[] normals = new Vector3D[vertices.length];
        for (int i = 0; i < normals.length; i++) {
            normals[i] = accum[i].normalized(); // (0,0,0) fuer Punkte, die nicht auf der Huelle liegen
        }
        return normals;
    }

    private static Vector3D[] zeroVectors(int n) {
        Vector3D[] arr = new Vector3D[Math.max(n, 0)];
        Arrays.fill(arr, new Vector3D(0, 0, 0));
        return arr;
    }

    // ------------------------------------------------------------------
    // Super-Tetraeder (einhuellend, regulaeres Tetraeder um die Bounding-Box)
    // ------------------------------------------------------------------

    private static Point3D[] buildCombinedPoints(Point3D[] vertices) {
        int n = vertices.length;
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (Point3D p : vertices) {
            minX = Math.min(minX, p.x);
            maxX = Math.max(maxX, p.x);
            minY = Math.min(minY, p.y);
            maxY = Math.max(maxY, p.y);
            minZ = Math.min(minZ, p.z);
            maxZ = Math.max(maxZ, p.z);
        }
        double cx = (minX + maxX) / 2.0;
        double cy = (minY + maxY) / 2.0;
        double cz = (minZ + maxZ) / 2.0;
        double dx = maxX - minX;
        double dy = maxY - minY;
        double dz = maxZ - minZ;
        double diag = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (diag < 1e-9) {
            diag = 1.0; // alle Punkte (quasi-)identisch -> Fallback-Groesse
        }
        double r = diag * SUPER_TET_MARGIN;

        Point3D[] combined = new Point3D[n + 4];
        System.arraycopy(vertices, 0, combined, 0, n);
        combined[n] = new Point3D(cx + r, cy + r, cz + r);
        combined[n + 1] = new Point3D(cx + r, cy - r, cz - r);
        combined[n + 2] = new Point3D(cx - r, cy + r, cz - r);
        combined[n + 3] = new Point3D(cx - r, cy - r, cz + r);
        return combined;
    }

    // ------------------------------------------------------------------
    // Interne Hilfstypen
    // ------------------------------------------------------------------

    private static final class Tetrahedron {
        final int v0, v1, v2, v3;
        final boolean degenerate;
        final double centerX, centerY, centerZ, radiusSq;

        Tetrahedron(int v0, int v1, int v2, int v3, Point3D[] pts) {
            this.v0 = v0;
            this.v1 = v1;
            this.v2 = v2;
            this.v3 = v3;

            Point3D p0 = pts[v0];
            Point3D p1 = pts[v1];
            Point3D p2 = pts[v2];
            Point3D p3 = pts[v3];

            double ax = 2 * (p1.x - p0.x), ay = 2 * (p1.y - p0.y), az = 2 * (p1.z - p0.z);
            double bx = 2 * (p2.x - p0.x), by = 2 * (p2.y - p0.y), bz = 2 * (p2.z - p0.z);
            double gx = 2 * (p3.x - p0.x), gy = 2 * (p3.y - p0.y), gz = 2 * (p3.z - p0.z);

            double det = det3(ax, ay, az, bx, by, bz, gx, gy, gz);

            double edgeScale = Math.max(p0.distanceTo(p1), Math.max(p0.distanceTo(p2), p0.distanceTo(p3)));
            double scale3 = Math.max(edgeScale * edgeScale * edgeScale, 1e-12);

            if (Math.abs(det) < DEGENERACY_EPSILON * scale3) {
                this.degenerate = true;
                this.centerX = Double.NaN;
                this.centerY = Double.NaN;
                this.centerZ = Double.NaN;
                this.radiusSq = Double.NaN;
                return;
            }
            this.degenerate = false;

            double rhs1 = sqLen(p1) - sqLen(p0);
            double rhs2 = sqLen(p2) - sqLen(p0);
            double rhs3 = sqLen(p3) - sqLen(p0);

            double detX = det3(rhs1, ay, az, rhs2, by, bz, rhs3, gy, gz);
            double detY = det3(ax, rhs1, az, bx, rhs2, bz, gx, rhs3, gz);
            double detZ = det3(ax, ay, rhs1, bx, by, rhs2, gx, gy, rhs3);

            this.centerX = detX / det;
            this.centerY = detY / det;
            this.centerZ = detZ / det;
            double dx = centerX - p0.x, dy = centerY - p0.y, dz = centerZ - p0.z;
            this.radiusSq = dx * dx + dy * dy + dz * dz;
        }

        boolean circumsphereContains(Point3D p) {
            if (degenerate) {
                return false;
            }
            double dx = p.x - centerX, dy = p.y - centerY, dz = p.z - centerZ;
            return (dx * dx + dy * dy + dz * dz) < radiusSq - CIRCUMSPHERE_TOLERANCE;
        }

        int[][] faces() {
            return new int[][]{
                    {v1, v2, v3},
                    {v0, v2, v3},
                    {v0, v1, v3},
                    {v0, v1, v2}
            };
        }

        boolean touchesSuper(int superStartIndex) {
            return v0 >= superStartIndex || v1 >= superStartIndex || v2 >= superStartIndex || v3 >= superStartIndex;
        }

        Point3D centroid(Point3D[] pts) {
            Point3D a = pts[v0], b = pts[v1], c = pts[v2], d = pts[v3];
            return new Point3D((a.x + b.x + c.x + d.x) / 4.0, (a.y + b.y + c.y + d.y) / 4.0, (a.z + b.z + c.z + d.z) / 4.0);
        }

        private static double sqLen(Point3D p) {
            return p.x * p.x + p.y * p.y + p.z * p.z;
        }

        private static double det3(double a, double b, double c, double d, double e, double f, double g, double h, double i) {
            return a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
        }
    }

    /** Ungeordneter Flaechen-Schluessel (sortierte Indizes) fuer Cavity-/Huell-Erkennung per HashMap. */
    private static final class FaceKey {
        final int a, b, c;

        FaceKey(int i0, int i1, int i2) {
            int lo = Math.min(i0, Math.min(i1, i2));
            int hi = Math.max(i0, Math.max(i1, i2));
            int mid = i0 + i1 + i2 - lo - hi;
            this.a = lo;
            this.b = mid;
            this.c = hi;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof FaceKey)) {
                return false;
            }
            FaceKey f = (FaceKey) o;
            return a == f.a && b == f.b && c == f.c;
        }

        @Override
        public int hashCode() {
            return Objects.hash(a, b, c);
        }
    }

    /** Zaehlt, wie oft eine Flaeche unter den finalen Tetraedern vorkommt; haelt Original-Reihenfolge + Besitzer fuer Orientierung. */
    private static final class FaceOcc {
        int count = 1;
        final int a, b, c;
        final Tetrahedron owner;

        FaceOcc(int a, int b, int c, Tetrahedron owner) {
            this.a = a;
            this.b = b;
            this.c = c;
            this.owner = owner;
        }
    }
}
