package com.dan.rayphong.ruins;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>RuinMesh</b> — prozedurale Ruinenformation, zusammengesetzt aus
 * Grundk&ouml;rpern.
 *
 * <p>Alle bisherigen RayPhong-Biome sind letztlich ein einzelner, verformter
 * Rotationsk&ouml;rper &uuml;ber {@link TerrainFactory#lofted}. Architektur
 * funktioniert anders: eine S&auml;ule ist Schaft <em>plus</em> Kapitell, ein
 * Torbogen zwei Pfeiler <em>plus</em> Sturzbalken. Dieser Zusammenbau folgt
 * demselben Prinzip wie {@link com.dan.rayphong.forest.TreeMesh} (Stamm +
 * Krone), nur mit mehr und eckigeren Teilen: einzelne Grundk&ouml;rper aus
 * {@link MeshFactory} bzw. {@link TerrainFactory#lofted} werden &uuml;ber
 * {@link #appendMesh} transformiert in einen gemeinsamen {@link MeshBuilder}
 * &uuml;bertragen und am Ende zu einem einzigen {@link Mesh} verschmolzen.</p>
 *
 * @author com.dan
 */
public final class RuinMesh {

    // ---------------------------------------------------------------- Konfig

    private static final int SHAFT_SLICES = 22;
    private static final int SHAFT_RINGS  = 10;
    private static final int FLUTE_COUNT  = 18;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Ruinen-Mesh (Ursprung = Bodenmitte). */
    public final Mesh mesh;

    /** H&ouml;chster Punkt der Formation &uuml;ber dem Boden (nach Variation). */
    public final float actualHeight;

    /** Grobe Ausdehnung am Boden (nach Variation) — f&uuml;r Platzierungsabstand. */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private RuinMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Ruinenformation.
     *
     * @param type Bauwerkstyp — steuert Zusammenbau und Proportionen
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link RuinMesh} (Ursprung = Bodenmitte, Y nach oben)
     */
    public static RuinMesh build(RuinType type, long seed) {
        Random rnd = new Random(seed);

        float hVar = 0.90f + rnd.nextFloat() * 0.20f;
        float wVar = 0.90f + rnd.nextFloat() * 0.20f;
        float h = type.height * hVar;
        float w = type.baseWidth * wVar;

        MeshBuilder b = new MeshBuilder();
        float maxRadius;

        switch (type.ruinShape) {
            case COLUMN_SHAPE:
                maxRadius = buildColumn(b, h, w, seed, false);
                break;
            case STUMP_SHAPE:
                maxRadius = buildColumn(b, h, w, seed, true);
                break;
            case WALL_SHAPE:
                maxRadius = buildWall(b, h, w, seed, rnd);
                break;
            case ARCH_SHAPE:
                maxRadius = buildArch(b, h, w, seed, rnd);
                break;
            case PLATFORM_SHAPE:
                maxRadius = buildPlatform(b, h, w, rnd);
                break;
            case RUBBLE_SHAPE:
            default:
                maxRadius = buildRubble(b, h, w, rnd);
                break;
        }

        Mesh combined = b.toMesh();

        float top = 0f;
        for (int i = 0; i < combined.positions.length; i++) {
            float y = combined.positions[i].y;
            if (y > top) top = y;
        }

        return new RuinMesh(combined, Math.max(top, 0.01f), maxRadius);
    }

    // ================================================================ S&auml;ule (COLUMN / STUMP)

    /**
     * Kannelierter Schaft &uuml;ber {@link TerrainFactory#lofted}, optional mit
     * Kapitell (intakte S&auml;ule) oder mit zerkl&uuml;fteter Bruchkante statt
     * Deckfl&auml;che (Stumpf).
     *
     * @return maximaler Radius (f&uuml;r Platzierungsabstand)
     */
    private static float buildColumn(MeshBuilder b, float height, float radius,
                                      long seed, boolean broken) {
        float shaftHeight = broken ? height : height * 0.90f;

        float[] ys    = new float[SHAFT_RINGS + 1];
        float[] radii = new float[SHAFT_RINGS + 1];
        for (int i = 0; i <= SHAFT_RINGS; i++) {
            float t = (float) i / SHAFT_RINGS;
            ys[i] = shaftHeight * t;
            // Leichte Entasis: sanfte Ausbauchung um die Schaftmitte, klassische Proportion.
            float entasis = 1f + 0.04f * (float) Math.sin(t * Math.PI);
            float taper   = 1f - t * 0.10f;
            radii[i] = radius * entasis * taper;
        }

        Displacement disp = buildShaftDisplacement(seed, broken);
        Mesh shaft = TerrainFactory.lofted(
                ys, radii, SHAFT_SLICES, 0.12f, disp,
                true,     // capBottom — im Boden verwachsener Sockel
                !broken); // capTop — nur die intakte S&auml;ule hat eine echte Deckfl&auml;che

        appendMesh(b, shaft, Mat4.identity());

        if (!broken) {
            // Kapitell: kurzer, breiterer Zylinder + quadratischer Abakus obenauf.
            Mesh capitalDrum = MeshFactory.cylinder(radius * 1.35f, height * 0.07f, SHAFT_SLICES, true);
            appendMesh(b, capitalDrum,
                    Mat4.translation(0, shaftHeight + height * 0.035f, 0));

            Mesh abacus = MeshFactory.cube(1f);
            float abacusSide = radius * 2.6f;
            float abacusH    = height * 0.045f;
            appendMesh(b, abacus,
                    Mat4.translation(0, shaftHeight + height * 0.07f + abacusH * 0.5f, 0)
                        .multiply(Mat4.scale(abacusSide, abacusH, abacusSide)));

            return radius * 1.35f;
        }

        return radius * 1.15f;
    }

    private static Displacement buildShaftDisplacement(long seed, final boolean broken) {
        final Displacement weather = TerrainFactory.faceted(TerrainFactory.fractalNoise(seed, 3), 4);
        return new Displacement() {
            @Override
            public float at(float theta, float t) {
                // Kannelierung — feine, gleichm&auml;&szlig;ige, senkrechte Rillen.
                float flute = (float) Math.cos(theta * FLUTE_COUNT) * 0.30f;
                float w = weather.at(theta, t) * 0.22f;
                if (!broken) {
                    return flute + w;
                }
                // Bruchkante — wird zur Spitze hin zunehmend zerkl&uuml;ftet, statt einer
                // sauberen Deckfl&auml;che bricht der Stein hier unregelm&auml;&szlig;ig ab.
                float breakZone = (float) Math.pow(Math.max(0f, t - 0.55f) / 0.45f, 1.4);
                float jagged = weather.at(theta * 1.7f, t) * 2.2f;
                return flute * (1f - breakZone) + w + breakZone * jagged;
            }
        };
    }

    // ================================================================ Mauerfragment

    private static float buildWall(MeshBuilder b, float height, float halfThickness,
                                    long seed, Random rnd) {
        float wallWidth = halfThickness * 3.4f;
        float thickness = halfThickness * 0.55f;
        float solidH    = height * 0.72f;   // sauberer Wandk&ouml;rper unterhalb der Bruchkante

        Mesh wallBody = MeshFactory.cube(1f);
        appendMesh(b, wallBody,
                Mat4.translation(0, solidH * 0.5f, 0)
                    .multiply(Mat4.scale(wallWidth, solidH, thickness)));

        // Zerkl&uuml;ftete Bruchkante: mehrere unterschiedlich hohe Zahnst&uuml;cke oben auf der Wand.
        int teeth = 5 + rnd.nextInt(3);
        float toothWidth = wallWidth / teeth;
        for (int i = 0; i < teeth; i++) {
            float cx = -wallWidth * 0.5f + toothWidth * (i + 0.5f);
            float toothH = solidH * (0.10f + rnd.nextFloat() * 0.28f);
            float toothW = toothWidth * (0.55f + rnd.nextFloat() * 0.35f);
            float rot    = (rnd.nextFloat() - 0.5f) * 0.25f;

            Mesh tooth = MeshFactory.cube(1f);
            appendMesh(b, tooth,
                    Mat4.translation(cx, solidH + toothH * 0.5f, 0)
                        .multiply(Mat4.rotationZ(rot))
                        .multiply(Mat4.scale(toothW, toothH, thickness * 0.90f)));
        }

        return (float) Math.sqrt(wallWidth * wallWidth + thickness * thickness) * 0.5f;
    }

    // ================================================================ Torbogen

    private static float buildArch(MeshBuilder b, float height, float pierRadius,
                                    long seed, Random rnd) {
        float span      = pierRadius * 6.0f;
        float pierHeight = height * 0.82f;
        float halfSpan   = span * 0.5f;

        // Zwei Pfeiler — vereinfachte, kaum kannelierte S&auml;ulen ohne Kapitell,
        // damit der Sturzbalken sauber aufsitzt.
        float[] ys    = new float[SHAFT_RINGS + 1];
        float[] radii = new float[SHAFT_RINGS + 1];
        for (int i = 0; i <= SHAFT_RINGS; i++) {
            float t = (float) i / SHAFT_RINGS;
            ys[i] = pierHeight * t;
            radii[i] = pierRadius * (1f - t * 0.06f);
        }
        Displacement disp = TerrainFactory.faceted(TerrainFactory.fractalNoise(seed, 2), 4);
        Mesh pier = TerrainFactory.lofted(ys, radii, SHAFT_SLICES, 0.08f, disp, true, true);

        appendMesh(b, pier, Mat4.translation(-halfSpan, 0, 0));
        appendMesh(b, pier, Mat4.translation(halfSpan, 0, 0));

        // Sturzbalken — verbindet die beiden Pfeilerkronen.
        float lintelH = height * 0.14f;
        float lintelD = pierRadius * 2.2f;
        Mesh lintel = MeshFactory.cube(1f);
        appendMesh(b, lintel,
                Mat4.translation(0, pierHeight + lintelH * 0.5f, 0)
                    .multiply(Mat4.scale(span + pierRadius * 2.2f, lintelH, lintelD)));

        // Ein paar herabgefallene Bruchst&uuml;cke am Fu&szlig; deuten Einsturz an.
        int debris = 2 + rnd.nextInt(2);
        for (int i = 0; i < debris; i++) {
            float dx = (rnd.nextFloat() - 0.5f) * span * 0.7f;
            float dz = pierRadius * 1.6f + rnd.nextFloat() * pierRadius * 1.5f;
            float s  = pierRadius * (0.5f + rnd.nextFloat() * 0.5f);
            float rotY = rnd.nextFloat() * (float)(2.0 * Math.PI);
            float rotX = (rnd.nextFloat() - 0.5f) * 0.6f;

            Mesh block = MeshFactory.cube(1f);
            appendMesh(b, block,
                    Mat4.translation(dx, s * 0.35f, dz)
                        .multiply(Mat4.rotationY(rotY))
                        .multiply(Mat4.rotationX(rotX))
                        .multiply(Mat4.scale(s, s * 0.7f, s)));
        }

        return halfSpan + pierRadius * 1.3f;
    }

    // ================================================================ Stufensockel

    private static float buildPlatform(MeshBuilder b, float height, float baseHalfWidth, Random rnd) {
        int steps = 4;
        float stepH = height / steps;
        float y = 0f;

        for (int i = 0; i < steps; i++) {
            float shrink = 1f - (i / (float) steps) * 0.55f;
            float w = baseHalfWidth * 2f * shrink;
            float d = baseHalfWidth * 2f * shrink;

            Mesh step = MeshFactory.cube(1f);
            appendMesh(b, step,
                    Mat4.translation(0, y + stepH * 0.5f, 0)
                        .multiply(Mat4.scale(w, stepH, d)));
            y += stepH;
        }

        // Kleiner Aufbau (Sockel eines verschwundenen Standbilds) obenauf.
        float pedestalW = baseHalfWidth * 0.55f;
        float pedestalH = height * 0.35f;
        Mesh pedestal = MeshFactory.cube(1f);
        appendMesh(b, pedestal,
                Mat4.translation(0, y + pedestalH * 0.5f, 0)
                    .multiply(Mat4.rotationY(rnd.nextFloat() * 0.3f))
                    .multiply(Mat4.scale(pedestalW, pedestalH, pedestalW)));

        return baseHalfWidth * 1.05f;
    }

    // ================================================================ Tr&uuml;mmerhaufen

    private static float buildRubble(MeshBuilder b, float height, float spread, Random rnd) {
        int blockCount = 5 + rnd.nextInt(3);
        float maxR = 0f;

        for (int i = 0; i < blockCount; i++) {
            float ang = (float)(2.0 * Math.PI * i / blockCount) + rnd.nextFloat() * 0.6f;
            float dist = rnd.nextFloat() * spread * 0.75f;
            float dx = (float) Math.cos(ang) * dist;
            float dz = (float) Math.sin(ang) * dist;

            float sx = height * (0.55f + rnd.nextFloat() * 0.55f);
            float sy = height * (0.35f + rnd.nextFloat() * 0.45f);
            float sz = height * (0.55f + rnd.nextFloat() * 0.55f);

            float rotY = rnd.nextFloat() * (float)(2.0 * Math.PI);
            float rotX = (rnd.nextFloat() - 0.5f) * 0.7f;
            float rotZTilt = (rnd.nextFloat() - 0.5f) * 0.5f;

            Mesh block = MeshFactory.cube(1f);
            appendMesh(b, block,
                    Mat4.translation(dx, sy * 0.42f, dz)
                        .multiply(Mat4.rotationY(rotY))
                        .multiply(Mat4.rotationX(rotX))
                        .multiply(Mat4.rotationZ(rotZTilt))
                        .multiply(Mat4.scale(sx, sy, sz)));

            float reach = dist + Math.max(sx, sz) * 0.7f;
            if (reach > maxR) maxR = reach;
        }

        return maxR;
    }

    // ================================================================ Zusammenf&uuml;gen

    /**
     * Transformiert alle Vertices/Normalen von {@code sub} mit {@code transform}
     * und h&auml;ngt sie an {@code out} an (Face-Indizes entsprechend verschoben).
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

    // ================================================================ MeshBuilder

    /** Minimaler Hilfs-Builder — sammelt Vertices/Normalen/UVs und Flächen-Indizes. */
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
