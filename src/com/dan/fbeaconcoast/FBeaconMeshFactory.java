package com.dan.fbeaconcoast;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

/**
 * <b>FBeaconMeshFactory</b> &mdash; Turm, Landzunge und der Bogen der Bucht.
 *
 * <p>Die Rotationsk&ouml;rper des Turms kommen vollst&auml;ndig aus
 * {@link MeshFactory}, der Fels aus {@link TerrainFactory}. Eigen ist hier nur,
 * was es dort zu Recht nicht gibt: die <b>gekr&uuml;mmte K&uuml;stenlinie</b>. Sie ist
 * kein Rotationsk&ouml;rper, sondern ein Band entlang eines Kreisbogens &mdash; ein
 * Streifen, der auf der einen Seite unter Wasser beginnt und auf der anderen zu
 * einem R&uuml;cken ansteigt.</p>
 *
 * <p><b>Warum eine Bucht und keine gerade K&uuml;ste:</b> Auf einer Geraden stehen
 * die entfernten T&uuml;rme perspektivisch hintereinander und verdecken sich; die
 * Enden laufen ins Nichts. Ein Bogen, dessen Mittelpunkt bei der Kamera liegt,
 * h&auml;lt alle Feuer im gleichen Abstand und damit in gleicher Gr&ouml;&szlig;e &mdash; die
 * Bilddiagonale wird zur Skala, und kein Feuer ist bevorzugt.</p>
 *
 * @author com.dan
 */
public final class FBeaconMeshFactory {

    private FBeaconMeshFactory() { }

    // ------------------------------------------------------------ Turm

    /** Ein Leuchtturm in seine Bauteile zerlegt, jedes mit seiner H&ouml;he im lokalen System. */
    public static final class Tower {
        /** Turmschaft, Basis bei {@code y = 0}. */
        public final Mesh shaft;
        /** Umlaufendes Signalband. */
        public final Mesh band;
        /** Galerie unter dem Laternenhaus. */
        public final Mesh gallery;
        /** Laternenhaus (verglast). */
        public final Mesh lantern;
        /** Dach. */
        public final Mesh roof;
        /** Die Optik selbst &mdash; emissiv zu shaden. */
        public final Mesh lamp;

        public final float shaftHeight;
        public final float bandY;
        public final float galleryY;
        public final float lanternY;
        public final float lanternHeight;
        public final float roofY;
        /** Weltposition der Optik im lokalen System &mdash; Ursprung aller Strahlen. */
        public final Vec3 lampPos;
        /** Gesamth&ouml;he bis zur Dachspitze. */
        public final float totalHeight;

        Tower(Mesh shaft, Mesh band, Mesh gallery, Mesh lantern, Mesh roof, Mesh lamp,
              float shaftHeight, float bandY, float galleryY, float lanternY,
              float lanternHeight, float roofY, Vec3 lampPos, float totalHeight) {
            this.shaft = shaft;
            this.band = band;
            this.gallery = gallery;
            this.lantern = lantern;
            this.roof = roof;
            this.lamp = lamp;
            this.shaftHeight = shaftHeight;
            this.bandY = bandY;
            this.galleryY = galleryY;
            this.lanternY = lanternY;
            this.lanternHeight = lanternHeight;
            this.roofY = roofY;
            this.lampPos = lampPos;
            this.totalHeight = totalHeight;
        }
    }

    private static final float R_BOTTOM = 0.30f;
    private static final float R_TOP = 0.20f;
    private static final float LANTERN_R = 0.185f;
    private static final float LANTERN_H = 0.34f;
    private static final float ROOF_H = 0.25f;

    /**
     * Baut einen Leuchtturm.
     *
     * @param heightFactor Streckung des Schafts, 0.4 bis 2.2
     * @param slices       Segmente rundum (&gt;= 8)
     */
    public static Tower tower(float heightFactor, int slices) {
        float hf = clamp(heightFactor, 0.4f, 2.2f);
        int s = Math.max(8, slices);

        float shaftHeight = 1.6f * hf;
        float bandY = shaftHeight * 0.40f;
        float galleryY = shaftHeight;
        float lanternY = shaftHeight + 0.06f;
        float roofY = lanternY + LANTERN_H;

        Mesh shaft = MeshFactory.frustum(R_BOTTOM, R_TOP, shaftHeight, s, true, false);
        // Das Band sitzt minimal ueber dem Schaft, sonst kaempfen zwei Flaechen im
        // Z-Buffer um dieselben Pixel und es flimmert beim Drehen.
        Mesh band = MeshFactory.frustum(R_BOTTOM * 0.995f + 0.004f, R_TOP * 0.995f + 0.004f,
                shaftHeight * 0.16f, s, false, false);
        Mesh gallery = MeshFactory.frustum(LANTERN_R * 1.7f, LANTERN_R * 1.6f, 0.05f, s, true, true);
        Mesh lantern = MeshFactory.frustum(LANTERN_R, LANTERN_R * 0.94f, LANTERN_H, s, false, false);
        Mesh roof = MeshFactory.cone(LANTERN_R * 1.35f, ROOF_H, s);
        Mesh lamp = MeshFactory.sphere(LANTERN_R * 0.52f, 8, 12);

        Vec3 lampPos = new Vec3(0f, lanternY + LANTERN_H * 0.5f, 0f);
        return new Tower(shaft, band, gallery, lantern, roof, lamp,
                shaftHeight, bandY, galleryY, lanternY, LANTERN_H, roofY,
                lampPos, roofY + ROOF_H);
    }

    // ------------------------------------------------------------ Landzunge

    /**
     * Felsen, auf dem ein einzelner Turm steht: ein Plateau bei {@code y = 0},
     * das nach unten breiter wird und unter der Wasserlinie verschwindet.
     *
     * @param topRadius Radius des Plateaus
     * @param depth     Tiefe bis zum Fu&szlig;
     * @param seed      Formsaat
     */
    public static Mesh headland(float topRadius, float depth, long seed) {
        return TerrainFactory.cliff(topRadius, topRadius * 1.5f, depth, 6, 22, 0.3f, seed);
    }

    // ------------------------------------------------------------ K&uuml;stenlinie

    /**
     * Der Bogen der Bucht: ein gekr&uuml;mmtes Landband, das an der Wasserkante
     * beginnt und nach au&szlig;en zu einem R&uuml;cken ansteigt.
     *
     * <p>Die innere Kante liegt bewusst <i>unter</i> der Wasserlinie
     * ({@code -0.35}), nicht genau auf ihr. Genau auf {@code y = 0} tr&auml;fen zwei
     * fast parallele Fl&auml;chen aufeinander und die Wellen s&auml;gten in jedem Frame
     * eine andere Zackenkante hinein. Ein Str&auml;ndchen, das im Wasser
     * verschwindet, l&ouml;st das ohne jede Sonderbehandlung &mdash; und ist zugleich
     * das, was ein Ufer tut.</p>
     *
     * @param innerRadius Abstand der Wasserkante vom Ursprung
     * @param width       Tiefe des Landbandes nach au&szlig;en
     * @param arcDegrees  &Ouml;ffnungswinkel des Bogens
     * @param crestHeight H&ouml;he des R&uuml;ckens am &auml;u&szlig;eren Rand
     * @param rings       Unterteilungen quer zum Ufer (&gt;= 3)
     * @param slices      Unterteilungen entlang des Ufers (&gt;= 12)
     * @param roughness   Unruhe des Gel&auml;ndes, 0 bis etwa 0.6
     * @param seed        Formsaat
     */
    /**
     * H&ouml;he des Ufers im Abstand {@code r} vom Ursprung &mdash; dasselbe Profil, das
     * {@link #shoreline} verwendet, nur ohne Rauschen.
     *
     * <p>Damit setzt der Aufrufer seine T&uuml;rme auf den Boden statt daneben. Die
     * Alternative w&auml;re, die H&ouml;he aus dem fertigen Mesh zur&uuml;ckzusuchen &mdash;
     * derselbe Wert, nur teurer und abh&auml;ngig von der Aufl&ouml;sung.</p>
     */
    public static float shoreHeightAt(float innerRadius, float width, float crestHeight, float r) {
        float v = (width <= 1e-4f) ? 0f : clamp((r - innerRadius) / width, 0f, 1f);
        return -0.35f + (crestHeight + 0.35f) * smoothstep(0f, 1f, v);
    }

    public static Mesh shoreline(float innerRadius, float width, float arcDegrees,
                                 float crestHeight, int rings, int slices,
                                 float roughness, long seed) {
        int nv = Math.max(3, rings);
        int nu = Math.max(12, slices);
        int rowLen = nu + 1;

        float half = (float) Math.toRadians(clamp(arcDegrees, 20f, 355f)) * 0.5f;
        Vec3[][] grid = new Vec3[nv + 1][rowLen];

        for (int iv = 0; iv <= nv; iv++) {
            float v = (float) iv / nv;                 // 0 = Wasserkante, 1 = Ruecken
            float r = innerRadius + width * v;
            // Die Hoehe folgt einer weichen S-Kurve: flacher Strand, dann Anstieg.
            float base = -0.35f + (crestHeight + 0.35f) * smoothstep(0f, 1f, v);
            for (int iu = 0; iu <= nu; iu++) {
                float u = (float) iu / nu;
                float a = -half + 2f * half * u;
                // Beide Enden laufen ins Wasser aus. Ein Bogen, der einfach aufhoert,
                // zeigt dem Betrachter seine Schnittkante als senkrechte Wand -- und
                // die ist durch nichts zu kaschieren, weil sie geometrisch da ist.
                // Eine Landzunge, die untertaucht, endet dagegen so, wie Land endet.
                float endFade = smoothstep(0f, 0.24f, u) * smoothstep(0f, 0.24f, 1f - u);
                float n = ridge(a, v, seed);
                // Am Wasser ausgedaempft, damit die Uferlinie ruhig bleibt und die
                // Unruhe erst im Hinterland einsetzt.
                float damp = smoothstep(0f, 0.45f, v);
                float rr = r + roughness * n * width * 0.22f * damp;
                float y = -0.35f + (base + 0.35f) * endFade
                        + roughness * n * crestHeight * 0.55f * damp * endFade;
                // -Z wie bei den Feuern: Der Bogen liegt dem Betrachter gegenueber.
                grid[iv][iu] = new Vec3((float) Math.sin(a) * rr, y, -(float) Math.cos(a) * rr);
            }
        }

        int count = (nv + 1) * rowLen;
        Vec3[] pos = new Vec3[count];
        Vec3[] nrm = new Vec3[count];
        Vec2[] uvs = new Vec2[count];
        for (int iv = 0; iv <= nv; iv++) {
            for (int iu = 0; iu <= nu; iu++) {
                int idx = iv * rowLen + iu;
                pos[idx] = grid[iv][iu];
                nrm[idx] = gridNormal(grid, iv, iu, nv, nu);
                uvs[idx] = new Vec2((float) iu / nu, (float) iv / nv);
            }
        }

        int[] faces = new int[nv * nu * 6];
        int f = 0;
        for (int iv = 0; iv < nv; iv++) {
            for (int iu = 0; iu < nu; iu++) {
                int a = iv * rowLen + iu;
                int b = a + rowLen;
                int c = a + 1;
                int d = b + 1;
                // Wicklung so, dass die Flaechennormale nach OBEN zeigt. Andersherum
                // waere das ganze Land von oben unsichtbar - es steht dann zwar da,
                // wird aber vom Rueckseiten-Culling weggeworfen, und man sucht den
                // Fehler in der Beleuchtung statt in der Reihenfolge dreier Zahlen.
                faces[f++] = a; faces[f++] = c; faces[f++] = b;
                faces[f++] = c; faces[f++] = d; faces[f++] = b;
            }
        }
        return new Mesh(pos, nrm, uvs, faces);
    }

    // ---------------------------------------------------------------- intern

    /**
     * Gel&auml;nderauschen aus wenigen Sinusgliedern. Anders als beim geschlossenen
     * Rotationsk&ouml;rper muss hier <i>nichts</i> periodisch sein &mdash; ein Bogen hat
     * zwei Enden und keine Naht. Deshalb d&uuml;rfen die Frequenzen krumm sein, was
     * das Muster schneller unregelm&auml;&szlig;ig wirken l&auml;sst.
     */
    private static float ridge(float a, float v, long seed) {
        float s = (seed % 997L) * 0.021f;
        return (float) (Math.sin(a * 3.7 + s) * 0.45
                + Math.sin(a * 8.3 - v * 2.1 + s * 1.7) * 0.32
                + Math.sin(a * 17.1 + v * 5.3 + s * 2.9) * 0.23);
    }

    /** Normale aus den vier Gitternachbarn (zentrale Differenzen, R&auml;nder geklemmt). */
    private static Vec3 gridNormal(Vec3[][] grid, int iv, int iu, int nv, int nu) {
        Vec3 c = grid[iv][iu];
        Vec3 down = grid[Math.max(0, iv - 1)][iu];
        Vec3 up = grid[Math.min(nv, iv + 1)][iu];
        Vec3 left = grid[iv][Math.max(0, iu - 1)];
        Vec3 right = grid[iv][Math.min(nu, iu + 1)];
        Vec3 n = right.sub(left).cross(up.sub(down));
        if (n.length() < 1e-6f) {
            return new Vec3(0, 1, 0);
        }
        n = n.normalize();
        return (n.y < 0f) ? n.negate() : n;   // Gelaende zeigt immer nach oben
    }

    private static float smoothstep(float a, float b, float x) {
        float t = clamp((x - a) / (b - a), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
