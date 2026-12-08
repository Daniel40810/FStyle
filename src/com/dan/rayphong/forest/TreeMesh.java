package com.dan.rayphong.forest;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>TreeMesh</b> — prozeduraler Baum-Mesh für den RayPhong-Wald.
 *
 * <p>Jeder Baum besteht aus zwei geometrisch getrennten Teilen, die zu einem
 * einzigen {@link Mesh} zusammengefügt werden:</p>
 * <ul>
 *   <li><b>Stamm</b> — verjüngter Zylinder (Kegelstumpf), Ringe aus {@code TRUNK_RINGS}
 *       waagerechten Querschnitten, {@code TRUNK_SLICES} Segmente pro Ring.</li>
 *   <li><b>Krone</b> — abhängig von {@link TreeType#crownShape}:
 *       {@code CONES} = übereinander gestapelte Kegelringe (Fichte/Kiefer),
 *       {@code SPHERE} = leicht abgeplattete UV-Kugel (Eiche/Birke).</li>
 * </ul>
 *
 * <p>Parallel zum {@link Mesh} hält diese Klasse ein {@code float[] windWeights}-Array
 * (gleiche Länge wie {@code mesh.positions}): 0.0 an der Stammbasis (kein Schwingen),
 * 1.0 an der Kronspitze (volle Wind-Auslenkung). {@link ForestAnimator} multipliziert
 * den Windversatz mit diesem Gewicht, um die typische "biegende" Bewegung zu erzielen.</p>
 *
 * @author com.dan
 */
public final class TreeMesh {

    // ---------------------------------------------------------------- Konfig

    private static final int TRUNK_RINGS  = 8;
    private static final int TRUNK_SLICES = 10;
    private static final int CROWN_STACKS = 7;
    private static final int CROWN_SLICES = 10;
    private static final int CONE_TIERS   = 4;   // für CrownShape.CONES

    // ---------------------------------------------------------------- Felder

    /** Das kombinierte Stamm+Krone-Mesh (Ruhelage, wird nie mutiert). */
    public final Mesh mesh;

    /**
     * Wind-Gewichte parallel zu {@link Mesh#positions}.
     * 0 = Stammbasis (kein Schwingen), 1 = Kronspitze (volle Auslenkung).
     */
    public final float[] windWeights;

    /** Y-Koordinate des Kronmittelpunkts (für Kamera-Targeting nützlich). */
    public final float crownCenterY;

    // ---------------------------------------------------------------- Konstruktor

    private TreeMesh(Mesh mesh, float[] windWeights, float crownCenterY) {
        this.mesh         = mesh;
        this.windWeights  = windWeights;
        this.crownCenterY = crownCenterY;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt einen prozeduralen Baum-Mesh.
     *
     * @param type Baumtyp — steuert Proportionen und Kronenform
     * @param seed Zufallssaat für subtile geometrische Variation
     * @return fertiger {@link TreeMesh} in Ruhepose (Ursprung = Stammfuß)
     */
    public static TreeMesh build(TreeType type, long seed) {
        Random rnd = new Random(seed);

        // Leichte Variation damit identische Typen nicht alle gleich aussehen
        float heightVar = 0.85f + rnd.nextFloat() * 0.30f;
        float th = type.trunkHeight * heightVar;
        float rb = type.trunkRadiusBase * (0.90f + rnd.nextFloat() * 0.20f);
        float rt = type.trunkRadiusTip  * (0.90f + rnd.nextFloat() * 0.20f);

        // ---- Stamm aufbauen -----------------------------------------------
        MeshBuilder trunk = buildTrunk(th, rb, rt);

        // ---- Krone aufbauen -----------------------------------------------
        MeshBuilder crown;
        float crownBaseY;
        float crownTopY;

        if (type.crownShape == TreeType.CrownShape.CONES) {
            // Nadelbaum: 4 übereinander gestapelte Kegel-Tiers
            float crownHeight   = th * (0.55f + rnd.nextFloat() * 0.15f);  // 55-70 % der Baumhöhe
            float crownRadiusBase = th * (0.28f + rnd.nextFloat() * 0.08f);
            crownBaseY = th * 0.25f;   // erste Tier-Basis etwas unterhalb der Stammspitze
            crownTopY  = crownBaseY + crownHeight;
            crown = buildConeTiers(crownBaseY, crownHeight, crownRadiusBase, CONE_TIERS);
        } else {
            // Laubbaum: abgeplattete Kugel
            float crownRadY = th * (0.30f + rnd.nextFloat() * 0.10f); // halbe Höhe der Kugel
            float crownRadXZ = crownRadY * (1.30f + rnd.nextFloat() * 0.30f); // etwas breiter als hoch
            float centerY = th + crownRadY * 0.6f; // Kugelzentrum knapp über Stammspitze
            crownBaseY = centerY - crownRadY;
            crownTopY  = centerY + crownRadY;
            crown = buildEllipsoid(centerY, crownRadXZ, crownRadY, CROWN_STACKS, CROWN_SLICES);
        }

        // ---- Wind-Gewichte berechnen -------------------------------------
        // Stamm-Vertices: 0.0 (Fuß) .. TRUNK_TIP_WEIGHT (Stammspitze)
        // Kron-Vertices:  CROWN_BASE_WEIGHT .. 1.0 (Spitze)
        final float TRUNK_TIP_WEIGHT  = 0.30f;
        final float CROWN_BASE_WEIGHT = 0.45f;

        int trunkVC = trunk.posCount;
        int crownVC = crown.posCount;
        float[] windW = new float[trunkVC + crownVC];

        // Stamm
        for (int i = 0; i < trunkVC; i++) {
            float hy = trunk.posY(i);
            float t  = clamp01(hy / th);
            windW[i] = t * TRUNK_TIP_WEIGHT;
        }
        // Krone
        float crownSpan = Math.max(1e-4f, crownTopY - crownBaseY);
        for (int i = 0; i < crownVC; i++) {
            float hy = crown.posY(i);
            float t  = clamp01((hy - crownBaseY) / crownSpan);
            windW[trunkVC + i] = CROWN_BASE_WEIGHT + t * (1f - CROWN_BASE_WEIGHT);
        }

        // ---- Meshes zusammenführen ----------------------------------------
        Mesh combined = merge(trunk, crown);
        float crownCenterY = (crownBaseY + crownTopY) * 0.5f;

        return new TreeMesh(combined, windW, crownCenterY);
    }

    // ================================================================ Stamm

    private static MeshBuilder buildTrunk(float height, float radiusBase, float radiusTip) {
        MeshBuilder b = new MeshBuilder();

        int rings  = TRUNK_RINGS;
        int slices = TRUNK_SLICES;

        // Vertices ring × slice
        for (int r = 0; r <= rings; r++) {
            float tRing = (float) r / rings;
            float y     = height * tRing;
            float rad   = radiusBase + (radiusTip - radiusBase) * tRing;

            for (int s = 0; s <= slices; s++) {
                float theta = (float) (2.0 * Math.PI * s / slices);
                float cx    = (float) Math.cos(theta);
                float cz    = (float) Math.sin(theta);

                // Normale: nach außen + leicht nach oben wegen Verjüngung
                float slope = (radiusBase - radiusTip) / height; // >0 wenn breiter unten
                Vec3 normal = new Vec3(cx, slope, cz).normalize();

                b.add(new Vec3(rad * cx, y, rad * cz), normal,
                        new Vec2((float) s / slices, tRing));
            }
        }

        // Flächen (Quads als Dreieckspaare)
        int rowLen = slices + 1;
        for (int r = 0; r < rings; r++) {
            for (int s = 0; s < slices; s++) {
                int a = r * rowLen + s;
                int c = a + 1;
                int b2 = a + rowLen;
                int d  = b2 + 1;
                b.tri(a, c, b2);
                b.tri(c, d, b2);
            }
        }

        // Bodenscheibe (Deckel)
        int centerBot = b.posCount;
        b.add(new Vec3(0, 0, 0), new Vec3(0, -1, 0), new Vec2(0.5f, 0.5f));
        int firstRingBot = 0; // erster Ring = Index 0..slices
        for (int s = 0; s < slices; s++) {
            b.tri(centerBot, firstRingBot + (s + 1) % (slices + 1), firstRingBot + s);
        }

        return b;
    }

    // ================================================================ Krone: Kegel-Tiers

    private static MeshBuilder buildConeTiers(float baseY, float totalHeight,
                                               float baseRadius, int tiers) {
        MeshBuilder b = new MeshBuilder();
        int slices = TRUNK_SLICES + 2;

        for (int tier = 0; tier < tiers; tier++) {
            float fraction = (float) tier / tiers;          // 0..1
            float tierBase = baseY + totalHeight * fraction * 0.65f;
            float tierTop  = tierBase + totalHeight * (0.45f - fraction * 0.10f);
            float r        = baseRadius * (1.0f - fraction * 0.55f);

            // Kegelseite: Ring unten (Radius r) → Spitze oben
            // Normale: nach außen + leicht nach oben (Kegel-Steigung)
            float slopeAngle = (float) Math.atan2(r, tierTop - tierBase);
            float normalY    = (float) Math.sin(slopeAngle);
            float normalR    = (float) Math.cos(slopeAngle);

            int baseStart = b.posCount;
            for (int s = 0; s <= slices; s++) {
                float theta = (float) (2.0 * Math.PI * s / slices);
                float cx = (float) Math.cos(theta);
                float cz = (float) Math.sin(theta);
                Vec3 n = new Vec3(cx * normalR, normalY, cz * normalR);
                b.add(new Vec3(r * cx, tierBase, r * cz), n,
                        new Vec2((float) s / slices, 0f));
            }
            int tip = b.posCount;
            b.add(new Vec3(0, tierTop, 0), new Vec3(0, 1, 0), new Vec2(0.5f, 1f));

            for (int s = 0; s < slices; s++) {
                b.tri(baseStart + s, baseStart + s + 1, tip);
            }

            // Unterseite (optional — sichtbar wenn Kamera tief)
            int centerBot = b.posCount;
            b.add(new Vec3(0, tierBase, 0), new Vec3(0, -1, 0), new Vec2(0.5f, 0.5f));
            for (int s = 0; s < slices; s++) {
                b.tri(centerBot, baseStart + s, baseStart + (s + 1) % (slices + 1));
            }
        }
        return b;
    }

    // ================================================================ Krone: Ellipsoid

    private static MeshBuilder buildEllipsoid(float centerY, float radXZ, float radY,
                                               int stacks, int slices) {
        MeshBuilder b = new MeshBuilder();

        for (int i = 0; i <= stacks; i++) {
            float v   = (float) i / stacks;
            float phi = (float) (v * Math.PI);  // 0 = Nordpol, PI = Südpol
            float y   = centerY - radY * (float) Math.cos(phi);   // Nordpol oben
            float rR  = radXZ * (float) Math.sin(phi);

            for (int j = 0; j <= slices; j++) {
                float u     = (float) j / slices;
                float theta = (float) (u * 2.0 * Math.PI);
                float cx    = (float) Math.cos(theta);
                float cz    = (float) Math.sin(theta);

                // Ellipsoid-Normale: (x/radXZ², y/radY², z/radXZ²), normiert
                Vec3 n = new Vec3(rR * cx / (radXZ * radXZ),
                        (y - centerY) / (radY * radY),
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

    // ================================================================ Merge

    /** Kombiniert zwei MeshBuilder zu einem einzigen Mesh (Index-Offset für 2. Teil). */
    private static Mesh merge(MeshBuilder a, MeshBuilder b2) {
        int va = a.posCount;
        int vb = b2.posCount;
        int total = va + vb;

        Vec3[] pos  = new Vec3[total];
        Vec3[] norm = new Vec3[total];
        Vec2[] uvs  = new Vec2[total];

        System.arraycopy(a.positions.toArray(new Vec3[0]), 0, pos,  0,  va);
        System.arraycopy(b2.positions.toArray(new Vec3[0]), 0, pos,  va, vb);
        System.arraycopy(a.normals.toArray(new Vec3[0]),   0, norm, 0,  va);
        System.arraycopy(b2.normals.toArray(new Vec3[0]),  0, norm, va, vb);
        System.arraycopy(a.uvList.toArray(new Vec2[0]),    0, uvs,  0,  va);
        System.arraycopy(b2.uvList.toArray(new Vec2[0]),   0, uvs,  va, vb);

        int fa = a.faces.size();
        int fb = b2.faces.size();
        int[] faces = new int[fa + fb];
        for (int i = 0; i < fa; i++) faces[i]      = a.faces.get(i);
        for (int i = 0; i < fb; i++) faces[fa + i] = b2.faces.get(i) + va;

        return new Mesh(pos, norm, uvs, faces);
    }

    // ================================================================ Hilfsmethoden

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    // ================================================================ MeshBuilder

    /**
     * Minimaler Hilfs-Builder: sammelt Vertices und Flächen-Indizes, bietet
     * posY() für Windgewichts-Berechnung.
     */
    private static final class MeshBuilder {

        final List<Vec3> positions = new ArrayList<Vec3>();
        final List<Vec3> normals   = new ArrayList<Vec3>();
        final List<Vec2> uvList    = new ArrayList<Vec2>();
        final List<Integer> faces  = new ArrayList<Integer>();

        int posCount = 0;

        void add(Vec3 pos, Vec3 normal, Vec2 uv) {
            positions.add(pos);
            normals.add(normal);
            uvList.add(uv);
            posCount++;
        }

        void tri(int a, int b, int c) {
            faces.add(a);
            faces.add(b);
            faces.add(c);
        }

        /** Y-Koordinate des i-ten Vertex (für Wind-Gewichts-Berechnung). */
        float posY(int i) {
            return positions.get(i).y;
        }
    }
}
