package com.dan.fregattachart;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

/**
 * Animierte Wasserfläche als Gitter-Mesh in der XZ-Ebene (y = Wellenhöhe).
 *
 * <p>Die Wellen sind eine Summe aus vier gerichteten Sinus-Termen. Weil die Funktion
 * analytisch vorliegt, lassen sich Höhe UND Normale exakt berechnen — die Boote,
 * Kielwasserspuren und Bojen sampeln dieselbe Funktion und sitzen dadurch pixelgenau
 * auf der Welle statt darüber zu schweben.</p>
 *
 * <p>Das Gitter wird einmal gebaut; pro Frame werden nur die Inhalte der
 * {@code positions}/{@code normals}-Arrays ersetzt (kein Neuaufbau der Indexliste,
 * keine Tangenten-Neuberechnung).</p>
 */
public final class FWaterSurface {

    private final int nx;
    private final int nz;
    private final float width;
    private final float depth;
    private final Mesh mesh;
    private final float[] baseX;
    private final float[] baseZ;

    public FWaterSurface(float width, float depth, int nx, int nz) {
        this.width = width;
        this.depth = depth;
        this.nx = Math.max(2, nx);
        this.nz = Math.max(2, nz);

        int cols = this.nx + 1;
        int rows = this.nz + 1;
        int count = cols * rows;

        Vec3[] positions = new Vec3[count];
        Vec3[] normals = new Vec3[count];
        Vec2[] uvs = new Vec2[count];
        baseX = new float[count];
        baseZ = new float[count];

        float hw = width / 2f;
        float hd = depth / 2f;
        float dx = width / this.nx;
        float dz = depth / this.nz;

        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                int k = j * cols + i;
                float x = -hw + i * dx;
                float z = hd - j * dz;
                baseX[k] = x;
                baseZ[k] = z;
                positions[k] = new Vec3(x, 0f, z);
                normals[k] = new Vec3(0f, 1f, 0f);
                uvs[k] = new Vec2((float) i / this.nx * 6f, (float) j / this.nz * 6f);
            }
        }

        int[] faces = new int[this.nx * this.nz * 6];
        int f = 0;
        for (int j = 0; j < this.nz; j++) {
            for (int i = 0; i < this.nx; i++) {
                int a = j * cols + i;
                int b = a + 1;
                int c = b + cols;
                int d = a + cols;
                // Gleiche Wicklung wie MeshFactory.plane() -> Normale zeigt nach +Y
                faces[f++] = a;
                faces[f++] = b;
                faces[f++] = c;
                faces[f++] = a;
                faces[f++] = c;
                faces[f++] = d;
            }
        }
        this.mesh = new Mesh(positions, normals, uvs, faces);
    }

    public Mesh getMesh() {
        return mesh;
    }

    public float getWidth() {
        return width;
    }

    public float getDepth() {
        return depth;
    }

    /**
     * Schreibt Höhen und Normalen des Gitters für den Zeitpunkt {@code t} neu.
     *
     * <p>Zum Rand hin läuft die Wellenamplitude weich auf 0 aus. Dadurch endet das
     * Gitter mit einer glatten, geraden Kante statt mit einer gezackten Wellensilhouette
     * und geht praktisch unsichtbar in das gemalte offene Meer über.</p>
     */
    public void update(float t, float amplitude) {
        Vec3[] pos = mesh.positions;
        Vec3[] nrm = mesh.normals;
        float hw = width / 2f;
        float hd = depth / 2f;
        for (int k = 0; k < pos.length; k++) {
            float x = baseX[k];
            float z = baseZ[k];
            float a = amplitude * edgeFade(Math.max(Math.abs(x) / hw, Math.abs(z) / hd));
            pos[k] = new Vec3(x, heightAt(x, z, t, a), z);
            nrm[k] = normalAt(x, z, t, a);
        }
    }

    /** 1 im Inneren, weich auf 0 auslaufend ab 55 % der halben Ausdehnung (Smoothstep). */
    private static float edgeFade(float r) {
        if (r <= 0.55f) {
            return 1f;
        }
        if (r >= 1f) {
            return 0f;
        }
        float u = (r - 0.55f) / 0.45f;
        return 1f - (u * u * (3f - 2f * u));
    }

    // ---- Wellenfeld (analytisch, deterministisch) ---------------------

    private static final float A1 = 0.55f, K1X = 0.62f, W1 = 1.10f;
    private static final float A2 = 0.35f, K2Z = 0.90f, W2 = -0.83f;
    private static final float A3 = 0.28f, K3X = 0.41f, K3Z = 0.57f, W3 = 1.55f;
    private static final float A4 = 0.13f, K4X = 1.70f, K4Z = -1.30f, W4 = 2.10f;

    /** Wellenhöhe an (x,z) zur Zeit t. */
    public static float heightAt(float x, float z, float t, float amplitude) {
        double h = A1 * Math.sin(K1X * x + W1 * t)
                + A2 * Math.sin(K2Z * z + W2 * t)
                + A3 * Math.sin(K3X * x + K3Z * z + W3 * t)
                + A4 * Math.sin(K4X * x + K4Z * z + W4 * t);
        return (float) (h * amplitude);
    }

    /** Steigung in X-Richtung (dh/dx) — für Nick-/Rollwinkel der Boote. */
    public static float slopeX(float x, float z, float t, float amplitude) {
        double d = A1 * K1X * Math.cos(K1X * x + W1 * t)
                + A3 * K3X * Math.cos(K3X * x + K3Z * z + W3 * t)
                + A4 * K4X * Math.cos(K4X * x + K4Z * z + W4 * t);
        return (float) (d * amplitude);
    }

    /** Steigung in Z-Richtung (dh/dz). */
    public static float slopeZ(float x, float z, float t, float amplitude) {
        double d = A2 * K2Z * Math.cos(K2Z * z + W2 * t)
                + A3 * K3Z * Math.cos(K3X * x + K3Z * z + W3 * t)
                + A4 * K4Z * Math.cos(K4X * x + K4Z * z + W4 * t);
        return (float) (d * amplitude);
    }

    /** Exakte Oberflächennormale aus den analytischen Ableitungen. */
    public static Vec3 normalAt(float x, float z, float t, float amplitude) {
        float dx = slopeX(x, z, t, amplitude);
        float dz = slopeZ(x, z, t, amplitude);
        return new Vec3(-dx, 1f, -dz).normalize();
    }
}
