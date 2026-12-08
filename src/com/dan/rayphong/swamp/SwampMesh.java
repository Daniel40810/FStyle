package com.dan.rayphong.swamp;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>SwampMesh</b> — prozeduraler Sumpf-/Dschungel-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Bewusst <b>ohne</b> {@link TerrainFactory#faceted} — Holz, Wurzelwerk und
 * Moos brechen nicht entlang ebener Fl&auml;chen wie Kristall ({@link
 * com.dan.rayphong.ice.IceMesh}) oder Sedimentgestein ({@link
 * com.dan.rayphong.canyon.CanyonMesh}), sondern wachsen rund und knorrig.
 * Stattdessen &uuml;berlagert {@link #buildDisplacement} zwei Rauschfrequenzen:
 * eine grobe f&uuml;r die Gesamtform (H&ouml;cker, Beulen) und eine feinere f&uuml;r
 * knorrige Detailtextur (Rindenrisse, Wurzelknoten).</p>
 *
 * @author com.dan
 */
public final class SwampMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 16;

    /** Vertikale Ringe. */
    private static final int RINGS = 13;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Sumpf-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private SwampMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Sumpf-/Dschungelformation.
     *
     * @param type Formationstyp — steuert Profil und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link SwampMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static SwampMesh build(SwampType type, long seed) {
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

        // ---- Knorrige Verformung (zwei Rauschfrequenzen, kein Facettieren) ----
        Displacement disp = buildDisplacement(type, seed);

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,   // capBottom — im Schlamm verwurzelter Sockel
                true);  // capTop — auch beim Snag/Mound ausreichend rund geschlossen

        return new SwampMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(SwampType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;
        float tipR = r * type.tipFraction;

        switch (type.swampShape) {
            case BUTTRESS: {
                // Mangrove — weit ausladender Wurzelfu&szlig;, dann schlanker Stamm
                float stemFrac = 0.38f;
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.28f) {
                        float k = t / 0.28f;
                        profileR = 1f - k * (1f - stemFrac);
                    } else {
                        float k = (t - 0.28f) / 0.72f;
                        profileR = stemFrac - k * (stemFrac - type.tipFraction);
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }

            case KNEE: {
                // Zypressenknie — bullig-bulbös, Mitte breiter als Fu&szlig; und Kopf
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float bulge = (float) Math.sin(t * Math.PI);
                    float profileR = type.tipFraction + (1f - type.tipFraction) * bulge;
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }

            case HUMMOCK: {
                // Moos&uuml;bel — runde Kuppel
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    radii[i] = r * Math.max(tipR / r, cosR);
                }
                break;
            }

            case SNAG: {
                // Totholz-Stumpf — fast zylindrisch, oben abrupt "abgebrochen"
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.82f) {
                        profileR = 0.82f + 0.18f * t;
                    } else {
                        float k = (t - 0.82f) / 0.18f;
                        profileR = 1.0f - k * (1f - type.tipFraction);
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }

            case MOUND: {
                // Termitenh&uuml;gel — hoher Kegel, sanft konkave Flanke
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float lin = 1f - t * 0.94f;
                    float concave = (float) Math.pow(lin, 1.15);
                    radii[i] = r * Math.max(tipR / r, concave);
                }
                break;
            }

            case ROOT_TANGLE:
            default: {
                // Banyan-Wurzelpfeiler — fast zylindrisch, leichte Verj&uuml;ngung
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR = 0.88f + 0.12f * (1f - t) - t * (0.88f - type.tipFraction) * 0.3f;
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(SwampType type, long seed) {
        final Displacement coarse = TerrainFactory.fractalNoise(seed, type.octaves);
        final Displacement fine   = TerrainFactory.fractalNoise(seed ^ 0x51EE_7A55L, type.detailOctaves);

        switch (type.swampShape) {
            case ROOT_TANGLE:
                // Kr&auml;ftige L&auml;ngsrippen: mehrlappiges Winkelmuster addiert
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.6f + fine.at(theta, t) * 0.4f;
                        float ribs = 0.5f + 0.5f * (float) Math.cos(theta * 5.0);
                        return v * (0.5f + ribs * 0.7f);
                    }
                };

            case SNAG:
                // Oben st&auml;rker zerfasert/gesplittert
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.55f + fine.at(theta, t) * 0.45f;
                        float weight = (t < 0.80f) ? 0.6f : 1.4f;
                        return v * weight;
                    }
                };

            case BUTTRESS:
                // Am Wurzelfu&szlig; grober, am Stamm ruhiger
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.65f + fine.at(theta, t) * 0.35f;
                        float weight = (t < 0.30f) ? 1.2f : 0.5f;
                        return v * weight;
                    }
                };

            case KNEE:
            case HUMMOCK:
            case MOUND:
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
