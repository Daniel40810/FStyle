package com.dan.rayphong.moor;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>MoorMesh</b> — prozeduraler Moor-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Wie {@link com.dan.rayphong.swamp.SwampMesh} bewusst <b>ohne</b> {@link
 * TerrainFactory#faceted} — Torf, Moorholz und Heide brechen nicht entlang
 * ebener Fl&auml;chen, sondern wachsen bzw. verwittern rund und knorrig.
 * {@link #buildDisplacement} &uuml;berlagert genau wie bei Swamp zwei
 * Rauschfrequenzen (grob f&uuml;r die Gesamtform, fein f&uuml;r knorrige Detailtextur).</p>
 *
 * @author com.dan
 */
public final class MoorMesh {

    // ---------------------------------------------------------------- Konfig

    private static final int SLICES = 16;
    private static final int RINGS  = 13;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Moor-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private MoorMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Moorformation.
     *
     * @param type Formationstyp — steuert Profil und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link MoorMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static MoorMesh build(MoorType type, long seed) {
        Random rnd = new Random(seed);

        float hVar = 0.90f + rnd.nextFloat() * 0.20f;
        float rVar = 0.90f + rnd.nextFloat() * 0.20f;
        float h = type.height * hVar;
        float r = type.baseRadius * rVar;

        float[] ys    = new float[RINGS + 1];
        float[] radii = new float[RINGS + 1];
        buildProfile(type, h, r, ys, radii);

        Displacement disp = buildDisplacement(type, seed);

        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,   // capBottom — im Torf verwurzelter/versunkener Sockel
                true);  // capTop

        return new MoorMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(MoorType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;
        float tipR = r * type.tipFraction;

        switch (type.moorShape) {
            case HUMMOCK: {
                // Torfh&uuml;gel — runde Kuppel.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    radii[i] = r * Math.max(tipR / r, cosR);
                }
                break;
            }

            case STUMP: {
                // Moorleiche-Stumpf — fast zylindrisch, oben abrupt "abgebrochen".
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.80f) {
                        profileR = 0.85f + 0.15f * t;
                    } else {
                        float k = (t - 0.80f) / 0.20f;
                        profileR = 1.0f - k * (1f - type.tipFraction);
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }

            case TUSSOCK: {
                // Wollgras-Bulte — d&uuml;nner Stiel, bulb&ouml;ser Schopf nahe der Spitze.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float stem  = 0.22f;
                    float bulge = (t > 0.62f)
                            ? (float) Math.sin((t - 0.62f) / 0.38f * Math.PI) * 1.05f
                            : 0f;
                    float profileR = stem + bulge;
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }

            case MOUND: {
                // Heidebusch — dicht, bulb&ouml;s, Mitte breiter als Fu&szlig; und Kopf.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float bulge = (float) Math.sin(t * Math.PI);
                    float profileR = type.tipFraction + (1f - type.tipFraction) * bulge;
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }

            case HAG: {
                // Torfhag — verj&uuml;ngt sich, weitet sich kurz vor der Spitze wieder
                // (Erosionskante), dann kleine, leicht &uuml;berh&auml;ngende Kappe.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.72f) {
                        profileR = 1f - t * 0.55f;
                    } else if (t < 0.92f) {
                        float k = (t - 0.72f) / 0.20f;
                        profileR = (1f - 0.72f * 0.55f) + k * 0.35f;
                    } else {
                        float k = (t - 0.92f) / 0.08f;
                        profileR = (1f - 0.72f * 0.55f + 0.35f) * (1f - 0.25f * k);
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }

            case ROOT_TANGLE:
            default: {
                // Mooreichen-Wurzel — niedrig, fast zylindrisch, leichte Verj&uuml;ngung.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR = 0.90f + 0.10f * (1f - t) - t * (0.90f - type.tipFraction) * 0.3f;
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(MoorType type, long seed) {
        final Displacement coarse = TerrainFactory.fractalNoise(seed, type.octaves);
        final Displacement fine   = TerrainFactory.fractalNoise(seed ^ 0x6D00_F1E5L, type.detailOctaves);

        switch (type.moorShape) {
            case ROOT_TANGLE:
                // Kr&auml;ftige L&auml;ngsrippen — verholztes Wurzelgeflecht.
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.6f + fine.at(theta, t) * 0.4f;
                        float ribs = 0.5f + 0.5f * (float) Math.cos(theta * 5.0);
                        return v * (0.5f + ribs * 0.7f);
                    }
                };

            case STUMP:
                // Oben st&auml;rker zerfasert/gesplittert.
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.55f + fine.at(theta, t) * 0.45f;
                        float weight = (t < 0.78f) ? 0.6f : 1.5f;
                        return v * weight;
                    }
                };

            case HAG:
                // Erosionsrillen st&auml;rker in der unteren H&auml;lfte (Regen-Auswaschung).
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.6f + fine.at(theta, t) * 0.4f;
                        float weight = (t < 0.5f) ? 1.3f : 0.6f;
                        return v * weight;
                    }
                };

            case TUSSOCK:
                // Feine, dichte L&auml;ngsriefen im Grasstiel, ruhiger Schopf.
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.4f + fine.at(theta, t) * 0.3f;
                        float blades = 0.5f + 0.5f * (float) Math.cos(theta * 9.0);
                        float weight = (t < 0.6f) ? (0.4f + blades * 0.5f) : 0.3f;
                        return v * weight;
                    }
                };

            case MOUND:
            case HUMMOCK:
            default:
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return coarse.at(theta, t) * 0.6f + fine.at(theta, t) * 0.4f;
                    }
                };
        }
    }
}
