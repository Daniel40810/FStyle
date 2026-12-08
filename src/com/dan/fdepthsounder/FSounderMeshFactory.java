package com.dan.fdepthsounder;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>FSounderMeshFactory</b> &mdash; der Meeresboden einer Messspur als Block.
 *
 * <p>Eine Lotspur ist geometrisch ein <i>Prisma</i>: oben die Bodenkontur, die
 * mit der Grundlast auf und ab geht, seitlich ein B&auml;ndchen Tiefe, davor und
 * dahinter je eine Schnittfl&auml;che. Genau das baut {@link #terrace}. In
 * {@code com.dan.rayphong} hat das nichts zu suchen &mdash; dort wohnen
 * Rotationsk&ouml;rper und Ringgel&auml;nde, und ein Streifen entlang einer Achse ist
 * beides nicht.</p>
 *
 * <h3>Warum die Kontur gegl&auml;ttet wird</h3>
 * <p>Zwischen zwei Messpunkten wird mit einer Catmull-Rom-Kurve interpoliert,
 * nicht linear. Das ist keine Sch&ouml;nf&auml;rberei: Ein Polygonzug mit sichtbaren
 * Knicken an jedem St&uuml;tzpunkt suggeriert, an genau diesen Stellen sei etwas
 * passiert &mdash; tats&auml;chlich sind es nur die Zeitpunkte, zu denen gemessen wurde.
 * Die Kurve l&auml;uft dabei <b>durch</b> alle St&uuml;tzpunkte, erfindet also keine
 * Messwerte, sondern nur den Weg dazwischen.</p>
 *
 * @author com.dan
 */
public final class FSounderMeshFactory {

    private FSounderMeshFactory() { }

    /**
     * Baut den Bodenblock einer Spur.
     *
     * @param floorY    Bodenh&ouml;he je Lotung in Weltkoordinaten (negativ = tief)
     * @param x0        x der ersten Lotung
     * @param dx        Abstand zwischen zwei Lotungen
     * @param subdiv    Zwischenschritte je Abschnitt (&gt;= 1)
     * @param zFront    vordere Kante des Streifens
     * @param zBack     hintere Kante (kleiner als {@code zFront})
     * @param zSteps    Unterteilungen quer (&gt;= 1)
     * @param bottomY   Unterkante des Blocks
     * @param roughness Rauheit der Bodenoberfl&auml;che
     * @param seed      Formsaat
     */
    public static Mesh terrace(float[] floorY, float x0, float dx, int subdiv,
                               float zFront, float zBack, int zSteps,
                               float bottomY, float roughness, long seed) {
        if (floorY == null || floorY.length < 2) {
            throw new IllegalArgumentException("floorY braucht mindestens zwei Werte");
        }
        int sub = Math.max(1, subdiv);
        int nz = Math.max(1, zSteps);
        int nx = (floorY.length - 1) * sub;          // Segmente in x
        int cols = nx + 1;
        int rows = nz + 1;

        float[] xs = new float[cols];
        float[] ys = new float[cols];
        for (int i = 0; i < cols; i++) {
            float t = (float) i / sub;               // Position in St&uuml;tzpunkt-Einheiten
            xs[i] = x0 + t * dx;
            ys[i] = catmullRom(floorY, t);
        }

        List<Vec3> pos = new ArrayList<Vec3>();
        List<Vec3> nrm = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // ---- Oberflaeche
        Vec3[][] grid = new Vec3[rows][cols];
        for (int iz = 0; iz < rows; iz++) {
            float fz = (float) iz / nz;
            float z = zBack + (zFront - zBack) * fz;
            for (int ix = 0; ix < cols; ix++) {
                float n = ripple(xs[ix], z, seed);
                grid[iz][ix] = new Vec3(xs[ix], ys[ix] + roughness * n, z);
            }
        }
        int topBase = pos.size();
        for (int iz = 0; iz < rows; iz++) {
            for (int ix = 0; ix < cols; ix++) {
                pos.add(grid[iz][ix]);
                nrm.add(gridNormal(grid, iz, ix, nz, nx));
                uvs.add(new Vec2((float) ix / nx, (float) iz / nz));
            }
        }
        for (int iz = 0; iz < nz; iz++) {
            for (int ix = 0; ix < nx; ix++) {
                int a = topBase + iz * cols + ix;
                int b = a + 1;
                int c = a + cols;
                int d = c + 1;
                // (a, c, b) und (b, c, d) ergeben bei wachsendem x und z die
                // Flaechennormale +Y -- geprueft, nicht geraten.
                faces.add(a); faces.add(c); faces.add(b);
                faces.add(b); faces.add(c); faces.add(d);
            }
        }

        // ---- Vorder- und Rueckwand
        addWall(pos, nrm, uvs, faces, grid[nz], xs, zFront, bottomY, true);
        addWall(pos, nrm, uvs, faces, grid[0], xs, zBack, bottomY, false);

        // ---- Stirnseiten
        addEnd(pos, nrm, uvs, faces, grid, 0, nz, zBack, zFront, bottomY, false);
        addEnd(pos, nrm, uvs, faces, grid, nx, nz, zBack, zFront, bottomY, true);

        return toMesh(pos, nrm, uvs, faces);
    }

    /**
     * Ein kleiner Brocken f&uuml;r einen Schwarm.
     *
     * <p>Bewusst grob aufgel&ouml;st: Ein Schwarm besteht aus vielen davon, und was
     * z&auml;hlt, ist die Wolke, nicht der einzelne K&ouml;rper. Eine glatte Kugel w&auml;re
     * hier verschwendete Rechenzeit &mdash; und s&auml;he obendrein nach Murmeln aus
     * statt nach einem Echo.</p>
     */
    public static Mesh blob(int detail) {
        int d = Math.max(2, Math.min(8, detail));
        return com.dan.rayphong.MeshFactory.sphere(1f, d, d + 2);
    }

    // ---------------------------------------------------------------- intern

    /** Wand entlang x an fester z-Kante; {@code front} bestimmt die Normalenrichtung. */
    private static void addWall(List<Vec3> pos, List<Vec3> nrm, List<Vec2> uvs,
                                List<Integer> faces, Vec3[] top, float[] xs,
                                float z, float bottomY, boolean front) {
        int cols = top.length;
        Vec3 n = new Vec3(0, 0, front ? 1f : -1f);
        int base = pos.size();
        for (int ix = 0; ix < cols; ix++) {
            pos.add(new Vec3(xs[ix], top[ix].y, z));
            nrm.add(n);
            uvs.add(new Vec2((float) ix / (cols - 1), 0f));
            pos.add(new Vec3(xs[ix], bottomY, z));
            nrm.add(n);
            uvs.add(new Vec2((float) ix / (cols - 1), 1f));
        }
        for (int ix = 0; ix < cols - 1; ix++) {
            int t0 = base + ix * 2;
            int b0 = t0 + 1;
            int t1 = t0 + 2;
            int b1 = t0 + 3;
            if (front) {
                faces.add(t0); faces.add(b0); faces.add(t1);
                faces.add(t1); faces.add(b0); faces.add(b1);
            } else {
                faces.add(t0); faces.add(t1); faces.add(b0);
                faces.add(t1); faces.add(b1); faces.add(b0);
            }
        }
    }

    /** Stirnseite quer zur Zeitachse am Spaltenindex {@code ix}. */
    private static void addEnd(List<Vec3> pos, List<Vec3> nrm, List<Vec2> uvs,
                               List<Integer> faces, Vec3[][] grid, int ix, int nz,
                               float zBack, float zFront, float bottomY, boolean right) {
        Vec3 n = new Vec3(right ? 1f : -1f, 0, 0);
        int base = pos.size();
        for (int iz = 0; iz <= nz; iz++) {
            Vec3 t = grid[iz][ix];
            pos.add(new Vec3(t.x, t.y, t.z));
            nrm.add(n);
            uvs.add(new Vec2((float) iz / nz, 0f));
            pos.add(new Vec3(t.x, bottomY, t.z));
            nrm.add(n);
            uvs.add(new Vec2((float) iz / nz, 1f));
        }
        for (int iz = 0; iz < nz; iz++) {
            int t0 = base + iz * 2;
            int b0 = t0 + 1;
            int t1 = t0 + 2;
            int b1 = t0 + 3;
            if (right) {
                faces.add(t0); faces.add(t1); faces.add(b0);
                faces.add(t1); faces.add(b1); faces.add(b0);
            } else {
                faces.add(t0); faces.add(b0); faces.add(t1);
                faces.add(t1); faces.add(b0); faces.add(b1);
            }
        }
    }

    /**
     * Catmull-Rom-Interpolation durch die St&uuml;tzpunkte; {@code t} in
     * St&uuml;tzpunkt-Einheiten. An den R&auml;ndern werden die Endwerte gespiegelt
     * fortgesetzt, damit die Kurve dort nicht ausschl&auml;gt.
     */
    private static float catmullRom(float[] v, float t) {
        int n = v.length;
        int i = (int) Math.floor(t);
        if (i >= n - 1) {
            return v[n - 1];
        }
        if (i < 0) {
            return v[0];
        }
        float f = t - i;
        float p0 = v[Math.max(0, i - 1)];
        float p1 = v[i];
        float p2 = v[Math.min(n - 1, i + 1)];
        float p3 = v[Math.min(n - 1, i + 2)];
        float f2 = f * f;
        float f3 = f2 * f;
        return 0.5f * ((2f * p1)
                + (-p0 + p2) * f
                + (2f * p0 - 5f * p1 + 4f * p2 - p3) * f2
                + (-p0 + 3f * p1 - 3f * p2 + p3) * f3);
    }

    /** Feines Bodenrauschen; frei w&auml;hlbare Frequenzen, weil hier nichts periodisch sein muss. */
    private static float ripple(float x, float z, long seed) {
        float s = (seed % 887L) * 0.019f;
        return (float) (Math.sin(x * 2.9 + s) * 0.5
                + Math.sin(x * 7.3 + z * 1.7 + s * 1.6) * 0.32
                + Math.sin(z * 4.1 - x * 1.3 + s * 2.4) * 0.18);
    }

    private static Vec3 gridNormal(Vec3[][] grid, int iz, int ix, int nz, int nx) {
        Vec3 left = grid[iz][Math.max(0, ix - 1)];
        Vec3 right = grid[iz][Math.min(nx, ix + 1)];
        Vec3 back = grid[Math.max(0, iz - 1)][ix];
        Vec3 front = grid[Math.min(nz, iz + 1)][ix];
        Vec3 n = front.sub(back).cross(right.sub(left));
        if (n.length() < 1e-6f) {
            return new Vec3(0, 1, 0);
        }
        n = n.normalize();
        return (n.y < 0f) ? n.negate() : n;
    }

    private static Mesh toMesh(List<Vec3> pos, List<Vec3> nrm, List<Vec2> uvs, List<Integer> faces) {
        Vec3[] p = pos.toArray(new Vec3[0]);
        Vec3[] n = nrm.toArray(new Vec3[0]);
        Vec2[] u = uvs.toArray(new Vec2[0]);
        int[] f = new int[faces.size()];
        for (int i = 0; i < f.length; i++) {
            f[i] = faces.get(i).intValue();
        }
        return new Mesh(p, n, u, f);
    }
}
