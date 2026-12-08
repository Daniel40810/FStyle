package com.dan.rayphong.canyon;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>CanyonMesh</b> — prozeduraler Canyon-/Mesa-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Wie {@link com.dan.rayphong.ice.IceMesh} nutzt das Rauschen durchgehend
 * {@link TerrainFactory#faceted} — Sedimentgestein bricht entlang von
 * Schichtfl&auml;chen statt rund zu verwittern. Die eigentliche Schichtung
 * (horizontale B&auml;nder) entsteht aber nicht hier, sondern erst im
 * {@link CanyonShader} anhand der absoluten Welt-Y-Position.</p>
 *
 * @author com.dan
 */
public final class CanyonMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 16;

    /** Vertikale Ringe. */
    private static final int RINGS = 14;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Canyon-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private CanyonMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Canyon-/Mesa-Formation.
     *
     * @param type Formationstyp — steuert Profil, Facettierung und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link CanyonMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static CanyonMesh build(CanyonType type, long seed) {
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

        // ---- Facettierte Verformung — Schichtgestein bricht, es verwittert nicht rund ----
        Displacement disp = buildDisplacement(type, seed);

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,   // capBottom — gebrochener/erodierter Sockel
                true);  // capTop — Plateau, Caprock oder Terrassen-Krone

        return new CanyonMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(CanyonType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;

        switch (type.canyonShape) {
            case MESA_SHAPE:
                // Mesa/Butte — fast senkrechte W&auml;nde, oben flaches Plateau
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t > 0.90f) {
                        profileR = type.tipFraction;
                    } else {
                        float k = t / 0.90f;
                        profileR = 1f - (1f - type.tipFraction) * k * k;
                    }
                    radii[i] = r * profileR;
                }
                break;

            case HOODOO_SHAPE:
                // Hoodoo — schlanker Stiel, dann ausladende Deckplatte (Caprock)
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.70f) {
                        profileR = 0.32f + t * 0.10f;
                    } else if (t < 0.90f) {
                        float k = (t - 0.70f) / 0.20f;
                        profileR = 0.39f + k * (type.tipFraction - 0.39f) * 0.9f;
                    } else {
                        profileR = type.tipFraction;
                    }
                    radii[i] = r * profileR;
                }
                break;

            case FIN_SHAPE:
                // Flosse — d&uuml;nn, fast konstant, schmale erodierte Kante oben
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.85f) {
                        profileR = 0.90f + 0.10f * t;
                    } else {
                        float k = (t - 0.85f) / 0.15f;
                        profileR = 1.0f - k * (1f - type.tipFraction);
                    }
                    radii[i] = r * profileR;
                }
                break;

            case CHIMNEY_SHAPE:
                // Schlot — sehr schmal, nahezu gerade, leicht gerundete Spitze
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.90f) {
                        profileR = 0.85f + 0.15f * t;
                    } else {
                        float k = (t - 0.90f) / 0.10f;
                        profileR = 1.0f - k * (1f - type.tipFraction);
                    }
                    radii[i] = r * profileR;
                }
                break;

            case TERRACE_SHAPE:
            default:
                // Terrasse — gestufter Hang mit sichtbaren Schicht-Absätzen
                final int steps = 4;
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float stepT   = t * steps;
                    int   stepIdx = Math.min(steps - 1, (int) stepT);
                    float within  = stepT - stepIdx;
                    float stepBase = 1f - (1f - type.tipFraction) * (stepIdx / (float) steps);
                    float stepNext = 1f - (1f - type.tipFraction) * ((stepIdx + 1) / (float) steps);
                    float profileR;
                    if (within < 0.18f) {
                        float k = within / 0.18f;
                        profileR = stepBase + (stepNext - stepBase) * k;
                    } else {
                        profileR = stepNext;
                    }
                    radii[i] = r * profileR;
                }
                break;
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(CanyonType type, long seed) {
        final Displacement facetedBase =
                TerrainFactory.faceted(TerrainFactory.fractalNoise(seed, type.octaves), type.facetLevels);

        switch (type.canyonShape) {
            case MESA_SHAPE:
            case TERRACE_SHAPE:
                // Klippen brechen scharf, aber ged&auml;mpft — sonst wirken die
                // senkrechten W&auml;nde wie zerkl&uuml;ftete Ruinen statt Felswand.
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return facetedBase.at(theta, t) * 0.55f;
                    }
                };

            case HOODOO_SHAPE:
                // St&auml;rker erodierter, wellig-schlanker Stiel
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float weight = (t < 0.68f) ? 1.15f : 0.45f;
                        return v * weight;
                    }
                };

            case FIN_SHAPE:
                // Richtungs-Asymmetrie f&uuml;r eine schmale, blattartige Silhouette
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float asym = 1f + 0.45f * (float) Math.cos(theta);
                        return v * asym;
                    }
                };

            case CHIMNEY_SHAPE:
            default:
                return facetedBase;
        }
    }
}
