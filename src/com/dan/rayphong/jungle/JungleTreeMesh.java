package com.dan.rayphong.jungle;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>JungleTreeMesh</b> — prozeduraler Vegetations-Mesh f&uuml;r den Nebeldschungel.
 *
 * <p>Wie {@link com.dan.rayphong.forest.TreeMesh} besteht jede Pflanze aus
 * Stamm + Krone, die zu einem einzigen {@link Mesh} zusammengef&uuml;gt werden —
 * hier allerdings &uuml;ber den {@code appendMesh}-Zusammenbau von {@link
 * com.dan.rayphong.ruins.RuinMesh} (Grundk&ouml;rper transformieren, in einen
 * gemeinsamen {@link MeshBuilder} kopieren), weil tropische Kronen aus mehr als
 * zwei Teilen bestehen k&ouml;nnen (Wedelb&uuml;schel, herabh&auml;ngende Lianen,
 * &uuml;berlappende Strauchklumpen).</p>
 *
 * <p>Wedel (Farn/Bananenpalme) werden aus einem einzigen wiederverwendeten
 * "Blatt-Kegel"-Grundk&ouml;rper ({@link #buildUnitBladeCone}) erzeugt: ein
 * flacher, spitz zulaufender Kegel entlang der Z-Achse, der per nicht-uniformer
 * Skalierung (breit × d&uuml;nn × lang) zu einer Blattform gequetscht wird —
 * schneller und robuster als eine echte Null-Dicke-Ebene (kein Backface-Culling-
 * Risiko, da massiv).</p>
 *
 * <p>Die Wind-Gewichte ({@link #windWeights}, genutzt von {@link
 * JungleAnimator} + {@link com.dan.rayphong.forest.WindField}, das hier direkt
 * wiederverwendet wird) folgen — anders als TreeMesh's Zwei-Zonen-Modell —
 * einer einzigen, nach der H&ouml;he potenzierten Formel: bei so unterschiedlich
 * aufgebauten Kronen (Wedel vs. Ellipsoid vs. Lianen) ist eine einzelne,
 * kontinuierliche H&ouml;henfunktion robuster als eine feste Stamm/Kron-Grenze.</p>
 *
 * @author com.dan
 */
public final class JungleTreeMesh {

    // ---------------------------------------------------------------- Konfig

    private static final int TRUNK_RINGS  = 7;
    private static final int TRUNK_SLICES = 10;
    private static final int BLADE_SLICES = 8;

    // ---------------------------------------------------------------- Felder

    /** Das kombinierte Stamm+Kronen-Mesh (Ruhelage, wird nie mutiert). */
    public final Mesh mesh;

    /**
     * Wind-Gewichte parallel zu {@link Mesh#positions}.
     * 0 = Stammbasis (kein Schwingen), 1 = h&ouml;chster Punkt (volle Auslenkung).
     */
    public final float[] windWeights;

    /** N&auml;herungsweise Y-Koordinate des Kronmittelpunkts (Kamera-Targeting). */
    public final float crownCenterY;

    /** H&ouml;chster Punkt der Pflanze &uuml;ber dem Boden (nach Variation). */
    public final float actualHeight;

    // ---------------------------------------------------------------- Konstruktor

    private JungleTreeMesh(Mesh mesh, float[] windWeights, float crownCenterY, float actualHeight) {
        this.mesh         = mesh;
        this.windWeights  = windWeights;
        this.crownCenterY = crownCenterY;
        this.actualHeight = actualHeight;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Dschungel-Pflanze.
     *
     * @param type Vegetationstyp — steuert Proportionen und Kronenform
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link JungleTreeMesh} (Ursprung = Stammfu&szlig;, Y nach oben)
     */
    public static JungleTreeMesh build(JungleTreeType type, long seed) {
        Random rnd = new Random(seed);

        float heightVar = 0.85f + rnd.nextFloat() * 0.30f;
        float th = type.trunkHeight * heightVar;
        float rb = type.trunkRadiusBase * (0.90f + rnd.nextFloat() * 0.20f);
        float rt = type.trunkRadiusTip  * (0.90f + rnd.nextFloat() * 0.20f);

        MeshBuilder all = new MeshBuilder();

        switch (type.crownShape) {
            case BROAD_CANOPY: {
                appendMesh(all, buildTrunk(th, rb, rt, 0.35f).toMesh(), Mat4.identity());
                float centerY = th + th * 0.28f;
                appendMesh(all, buildEllipsoid(th * 0.85f, th * 0.30f, CROWN_STACKS, CROWN_SLICES).toMesh(),
                        Mat4.translation(0, centerY, 0));
                break;
            }
            case FROND_CLUSTER: {
                appendMesh(all, buildTrunk(th, rb, rt, 0.10f).toMesh(), Mat4.identity());
                Mesh blade = buildUnitBladeCone(BLADE_SLICES);
                int fronds = 7 + rnd.nextInt(3);
                for (int i = 0; i < fronds; i++) {
                    float ang   = (float)(2.0 * Math.PI * i / fronds) + rnd.nextFloat() * 0.3f;
                    float droop = (float) Math.toRadians(35 + rnd.nextFloat() * 25);
                    float len   = th * (1.6f + rnd.nextFloat() * 0.6f);
                    float wid   = th * (0.34f + rnd.nextFloat() * 0.10f);
                    appendFrondBlade(all, blade, th * 0.92f, ang, droop, len, wid, th * 0.06f);
                }
                break;
            }
            case PALM_FROND: {
                appendMesh(all, buildTrunk(th, rb, rt, 0.05f).toMesh(), Mat4.identity());
                Mesh blade = buildUnitBladeCone(BLADE_SLICES);
                int fronds = 5 + rnd.nextInt(3);
                for (int i = 0; i < fronds; i++) {
                    float ang   = (float)(2.0 * Math.PI * i / fronds) + rnd.nextFloat() * 0.25f;
                    float droop = (float) Math.toRadians(20 + rnd.nextFloat() * 20);
                    float len   = th * (1.15f + rnd.nextFloat() * 0.35f);
                    float wid   = th * (0.22f + rnd.nextFloat() * 0.08f);
                    appendFrondBlade(all, blade, th * 0.98f, ang, droop, len, wid, th * 0.045f);
                }
                break;
            }
            case DRAPED_CANOPY: {
                appendMesh(all, buildTrunk(th, rb, rt, 0.20f).toMesh(), Mat4.identity());
                float radY  = th * 0.26f;
                float radXZ = radY * 1.25f;
                float centerY = th + radY * 0.7f;
                float canopyBottomY = centerY - radY;
                appendMesh(all, buildEllipsoid(radXZ, radY, CROWN_STACKS, CROWN_SLICES).toMesh(),
                        Mat4.translation(0, centerY, 0));

                int lianas = 4 + rnd.nextInt(4);
                for (int i = 0; i < lianas; i++) {
                    float ang = rnd.nextFloat() * (float)(2.0 * Math.PI);
                    float r   = rnd.nextFloat() * radXZ * 0.75f;
                    float lx  = (float) Math.cos(ang) * r;
                    float lz  = (float) Math.sin(ang) * r;
                    float len = canopyBottomY * (0.55f + rnd.nextFloat() * 0.40f);
                    float lianaRad = th * 0.012f + rnd.nextFloat() * th * 0.006f;
                    float tiltX = (rnd.nextFloat() - 0.5f) * 0.25f;
                    float tiltZ = (rnd.nextFloat() - 0.5f) * 0.25f;

                    Mesh liana = MeshFactory.cylinder(lianaRad, len, 5, true);
                    appendMesh(all, liana,
                            Mat4.translation(lx, canopyBottomY - len * 0.5f, lz)
                                .multiply(Mat4.rotationX(tiltX))
                                .multiply(Mat4.rotationZ(tiltZ)));
                }
                break;
            }
            case ROOT_TANGLE_CANOPY: {
                appendMesh(all, buildTrunk(th, rb, rt, 1.35f).toMesh(), Mat4.identity());
                float radY  = th * 0.20f;
                float radXZ = radY * 1.10f;
                float centerY = th + radY * 0.6f;
                appendMesh(all, buildEllipsoid(radXZ, radY, CROWN_STACKS, CROWN_SLICES).toMesh(),
                        Mat4.translation(0, centerY, 0));
                break;
            }
            case SHRUB_CLUSTER:
            default: {
                appendMesh(all, buildTrunk(th, rb, rt, 0.05f).toMesh(), Mat4.identity());
                int blobs = 3 + rnd.nextInt(3);
                for (int i = 0; i < blobs; i++) {
                    float ang = rnd.nextFloat() * (float)(2.0 * Math.PI);
                    float r   = rnd.nextFloat() * th * 0.9f;
                    float bx  = (float) Math.cos(ang) * r;
                    float bz  = (float) Math.sin(ang) * r;
                    float radY  = th * (0.55f + rnd.nextFloat() * 0.35f);
                    float radXZ = radY * (1.1f + rnd.nextFloat() * 0.3f);
                    float by  = th * (0.6f + rnd.nextFloat() * 0.5f);
                    appendMesh(all, buildEllipsoid(radXZ, radY, 5, 8).toMesh(),
                            Mat4.translation(bx, by, bz));
                }
                break;
            }
        }

        Mesh combined = all.toMesh();

        // ---- H&ouml;chster Punkt + Wind-Gewichte ----
        float top = 0.01f;
        for (int i = 0; i < combined.positions.length; i++) {
            float y = combined.positions[i].y;
            if (y > top) top = y;
        }

        float[] windW = new float[combined.positions.length];
        for (int i = 0; i < combined.positions.length; i++) {
            float t = clamp01(combined.positions[i].y / top);
            windW[i] = (float) Math.pow(t, 1.3);
        }

        return new JungleTreeMesh(combined, windW, top * 0.7f, top);
    }

    // ---------------------------------------------------------------- Konfig (Ellipsoid)

    private static final int CROWN_STACKS = 6;
    private static final int CROWN_SLICES = 10;

    // ================================================================ Stamm

    /**
     * @param flare Zus&auml;tzliche Verdickung nahe der Basis (0 = keine, &gt;1 = starke
     *              Strebwurzel wie bei der W&uuml;rgefeige)
     */
    private static MeshBuilder buildTrunk(float height, float radiusBase, float radiusTip, float flare) {
        MeshBuilder b = new MeshBuilder();

        int rings  = TRUNK_RINGS;
        int slices = TRUNK_SLICES;

        for (int r = 0; r <= rings; r++) {
            float tRing = (float) r / rings;
            float y     = height * tRing;
            float rad   = radiusBase + (radiusTip - radiusBase) * tRing;
            if (flare > 0.001f && tRing < 0.22f) {
                rad += flare * radiusBase * (1f - tRing / 0.22f);
            }

            for (int s = 0; s <= slices; s++) {
                float theta = (float) (2.0 * Math.PI * s / slices);
                float cx    = (float) Math.cos(theta);
                float cz    = (float) Math.sin(theta);

                float slope = (radiusBase - radiusTip) / height;
                Vec3 normal = new Vec3(cx, slope, cz).normalize();

                b.add(new Vec3(rad * cx, y, rad * cz), normal,
                        new Vec2((float) s / slices, tRing));
            }
        }

        int rowLen = slices + 1;
        for (int r = 0; r < rings; r++) {
            for (int s = 0; s < slices; s++) {
                int a = r * rowLen + s;
                int c = a + 1;
                int bIdx = a + rowLen;
                int d  = bIdx + 1;
                b.tri(a, c, bIdx);
                b.tri(c, d, bIdx);
            }
        }

        int centerBot = b.posCount;
        b.add(new Vec3(0, 0, 0), new Vec3(0, -1, 0), new Vec2(0.5f, 0.5f));
        for (int s = 0; s < slices; s++) {
            b.tri(centerBot, (s + 1) % (slices + 1), s);
        }

        return b;
    }

    // ================================================================ Krone: Ellipsoid

    private static MeshBuilder buildEllipsoid(float radXZ, float radY, int stacks, int slices) {
        MeshBuilder b = new MeshBuilder();

        for (int i = 0; i <= stacks; i++) {
            float v   = (float) i / stacks;
            float phi = (float) (v * Math.PI);
            float y   = -radY * (float) Math.cos(phi);
            float rR  = radXZ * (float) Math.sin(phi);

            for (int j = 0; j <= slices; j++) {
                float u     = (float) j / slices;
                float theta = (float) (u * 2.0 * Math.PI);
                float cx    = (float) Math.cos(theta);
                float cz    = (float) Math.sin(theta);

                Vec3 n = new Vec3(rR * cx / (radXZ * radXZ),
                        y / (radY * radY),
                        rR * cz / (radXZ * radXZ)).normalize();

                b.add(new Vec3(rR * cx, y, rR * cz), n, new Vec2(u, v));
            }
        }

        int rowLen = slices + 1;
        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int a = i * rowLen + j;
                int c = a + 1;
                int bv = a + rowLen;
                int d  = bv + 1;
                b.tri(a, c, bv);
                b.tri(c, d, bv);
            }
        }
        return b;
    }

    // ================================================================ Wedel

    /**
     * Wiederverwendbarer "Blatt-Kegel"-Grundk&ouml;rper: flacher Kegel entlang
     * der Z-Achse (Ring bei z=0 mit Radius 1, Spitze bei z=1). Wird pro Wedel
     * &uuml;ber {@link #appendFrondBlade} mit unterschiedlicher, nicht-uniformer
     * Skalierung + Transform in den Gesamt-Mesh &uuml;bernommen.
     */
    private static Mesh buildUnitBladeCone(int slices) {
        MeshBuilder b = new MeshBuilder();

        float slopeAngle = (float) Math.atan2(1.0, 1.0);
        float normalAxis = (float) Math.sin(slopeAngle);
        float normalR    = (float) Math.cos(slopeAngle);

        int baseStart = b.posCount;
        for (int s = 0; s <= slices; s++) {
            float theta = (float) (2.0 * Math.PI * s / slices);
            float cx = (float) Math.cos(theta);
            float cy = (float) Math.sin(theta);
            Vec3 n = new Vec3(cx * normalR, cy * normalR, normalAxis).normalize();
            b.add(new Vec3(cx, cy, 0), n, new Vec2((float) s / slices, 0f));
        }
        int apex = b.posCount;
        b.add(new Vec3(0, 0, 1), new Vec3(0, 0, 1), new Vec2(0.5f, 1f));

        for (int s = 0; s < slices; s++) {
            b.tri(baseStart + s, baseStart + s + 1, apex);
        }

        int centerBase = b.posCount;
        b.add(new Vec3(0, 0, 0), new Vec3(0, 0, -1), new Vec2(0.5f, 0.5f));
        for (int s = 0; s < slices; s++) {
            b.tri(centerBase, baseStart + (s + 1) % (slices + 1), baseStart + s);
        }

        return b.toMesh();
    }

    /**
     * Transformiert den Blatt-Kegel-Grundk&ouml;rper zu einem konkreten Wedel:
     * erst nicht-uniform skalieren (breit × d&uuml;nn × lang), dann um die lokale
     * X-Achse h&auml;ngen lassen ({@code droopRad}), dann um Y auf die
     * Radialposition um den Stamm drehen, dann an {@code originY} verschieben.
     */
    private static void appendFrondBlade(MeshBuilder out, Mesh unitBlade, float originY,
                                          float angleRad, float droopRad,
                                          float length, float width, float thickness) {
        Mat4 transform = Mat4.translation(0, originY, 0)
                .multiply(Mat4.rotationY(angleRad))
                .multiply(Mat4.rotationX(droopRad))
                .multiply(Mat4.scale(width * 0.5f, thickness * 0.5f, length));
        appendMesh(out, unitBlade, transform);
    }

    // ================================================================ Zusammenf&uuml;gen

    /**
     * Transformiert alle Vertices/Normalen von {@code sub} mit {@code transform}
     * und h&auml;ngt sie an {@code out} an (Face-Indizes entsprechend verschoben).
     * Identische Technik wie {@code RuinMesh#appendMesh}.
     */
    private static void appendMesh(MeshBuilder out, Mesh sub, Mat4 transform) {
        int base = out.posCount;
        Mat4 normalMat = transform.upper3x3AsMat4();

        for (int i = 0; i < sub.positions.length; i++) {
            Vec4 tp = transform.transform(sub.positions[i], 1f);
            Vec3 p  = new Vec3(tp.x, tp.y, tp.z);
            Vec3 n  = normalMat.transformDirection(sub.normals[i]).normalize();
            out.add(p, n, sub.uvs[i]);
        }
        for (int f = 0; f < sub.faces.length; f++) {
            out.faces.add(sub.faces[f] + base);
        }
    }

    // ================================================================ Hilfsmethoden

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    // ================================================================ MeshBuilder

    /** Minimaler Hilfs-Builder — sammelt Vertices/Normalen/UVs und Fl&auml;chen-Indizes. */
    private static final class MeshBuilder {

        final List<Vec3> positions = new ArrayList<Vec3>();
        final List<Vec3> normals   = new ArrayList<Vec3>();
        final List<Vec2> uvs       = new ArrayList<Vec2>();
        final List<Integer> faces  = new ArrayList<Integer>();

        int posCount = 0;

        void add(Vec3 pos, Vec3 normal, Vec2 uv) {
            positions.add(pos);
            normals.add(normal);
            uvs.add(uv);
            posCount++;
        }

        void tri(int a, int b, int c) {
            faces.add(a);
            faces.add(b);
            faces.add(c);
        }

        Mesh toMesh() {
            Vec3[] pArr = positions.toArray(new Vec3[0]);
            Vec3[] nArr = normals.toArray(new Vec3[0]);
            Vec2[] uArr = uvs.toArray(new Vec2[0]);
            int[] fArr = new int[faces.size()];
            for (int i = 0; i < fArr.length; i++) {
                fArr[i] = faces.get(i);
            }
            return new Mesh(pArr, nArr, uArr, fArr);
        }
    }
}
