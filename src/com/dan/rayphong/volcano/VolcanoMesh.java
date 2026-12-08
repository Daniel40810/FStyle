package com.dan.rayphong.volcano;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>VolcanoMesh</b> — prozeduraler Vulkan-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Der Krater bei {@link VolcanoType.VolcanoShape#CONE_CRATER} entsteht &uuml;ber
 * ein <b>nicht monoton steigendes</b> {@code ys[]}-Profil: die letzten Ringe
 * sinken vom Kraterrand wieder ab, um die Mulde zu bilden. {@link
 * TerrainFactory#lofted} verkn&uuml;pft Ringe rein nach Index, nicht nach
 * H&ouml;he — ein solcher "R&uuml;ckw&auml;rtsgang" erzeugt also einfach eine
 * geschlossene Mulde obenauf, keinen fehlerhaften K&ouml;rper.</p>
 *
 * @author com.dan
 */
public final class VolcanoMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 20;

    /** Vertikale Ringe (mehr als bei den anderen Biomen — der Krater braucht Aufl&ouml;sung). */
    private static final int RINGS = 18;

    /** Anteil der Ringe, der bis zum Kraterrand aufsteigt (Rest bildet die Mulde). */
    private static final float RIM_T = 0.80f;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Vulkan-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation, bis zum Kraterrand). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private VolcanoMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Vulkanformation.
     *
     * @param type Formationstyp — steuert Profil, Krater und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link VolcanoMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static VolcanoMesh build(VolcanoType type, long seed) {
        Random rnd = new Random(seed);

        // Variation ±10 %
        float hVar = 0.90f + rnd.nextFloat() * 0.20f;
        float rVar = 0.90f + rnd.nextFloat() * 0.20f;
        float h = type.height * hVar;
        float r = type.baseRadius * rVar;

        // ---- Profil aufbauen ----
        float[] ys    = new float[RINGS + 1];
        float[] radii = new float[RINGS + 1];
        buildProfile(type, h, r, ys, radii);

        // ---- Facettierte Verformung — vulkanisches Gestein bricht kantig ----
        Displacement disp = buildDisplacement(type, seed);

        // ---- Mesh erzeugen ----
        // doubleSided: beim Krater ist der Boden eine echte Schnittfl&auml;che
        // (Blick von schr&auml;g oben hinein), keine geschlossene K&ouml;rperunterseite —
        // dieselbe Technik wie bei der Eisberg-Wasserlinie.
        boolean crater = (type.volcanoShape == VolcanoType.VolcanoShape.CONE_CRATER);
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,    // capBottom — im Gel&auml;nde verwurzelter Sockel
                true,    // capTop — Kraterboden bzw. Dom-/Wandkrone
                crater); // doubleSided nur beim Krater n&ouml;tig

        return new VolcanoMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(VolcanoType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;

        switch (type.volcanoShape) {
            case CONE_CRATER: {
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    if (t <= RIM_T) {
                        // Aufstieg zum Kraterrand — leicht konkave Flanke (typische Vulkansilhouette)
                        float s = t / RIM_T;
                        ys[i] = h * (float) Math.pow(s, 0.82);
                        radii[i] = r * lerp(1f, type.rimFraction, (float) Math.pow(s, 1.15));
                    } else {
                        // Abstieg in den Kraterboden
                        float k = (t - RIM_T) / (1f - RIM_T);
                        ys[i] = h - h * type.craterDepthFraction * k;
                        radii[i] = r * lerp(type.rimFraction, type.craterFloorFraction, k);
                    }
                }
                break;
            }

            case DOME: {
                // Bauchige Extrusion — kreisbogenartiges Profil, kein Krater
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float bulge = (float) Math.sqrt(Math.max(0.0, 1.0 - t * t));
                    radii[i] = r * bulge;
                }
                break;
            }

            case WALL:
            default: {
                // Kraterrand-Wand — hoch, fast senkrecht, schmale zerkl&uuml;ftete Krone
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.85f) {
                        profileR = 0.85f + 0.15f * t;
                    } else {
                        float k = (t - 0.85f) / 0.15f;
                        profileR = 1.0f - k * 0.65f;
                    }
                    radii[i] = r * profileR;
                }
                break;
            }
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(VolcanoType type, long seed) {
        final Displacement facetedBase =
                TerrainFactory.faceted(TerrainFactory.fractalNoise(seed, type.octaves), type.facetLevels);

        switch (type.volcanoShape) {
            case CONE_CRATER:
                // Rauer nahe des Randes (Auswurf, Bruchkanten), ruhiger an der Basis
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float weight = 0.35f + t * 0.9f;
                        return v * weight;
                    }
                };

            case WALL:
                // Durchgehend stark zerkl&uuml;ftet, leichte Richtungs-Asymmetrie
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float asym = 1f + 0.4f * (float) Math.cos(theta);
                        return v * asym * 1.1f;
                    }
                };

            case DOME:
            default:
                return facetedBase;
        }
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
