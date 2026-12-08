package com.dan.rayphong.coral;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>CoralMesh</b> — prozeduraler Korallen-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Wie {@link com.dan.rayphong.swamp.SwampMesh} verzichtet dieser Mesh auf
 * {@link TerrainFactory#faceted} — Korallengewebe bricht nicht kristallin.
 * Statt echter Verzweigung (die {@link TerrainFactory#lofted} als reiner
 * Rotationsk&ouml;rper nicht abbilden kann) t&auml;uscht {@link CoralShape#BRANCH}
 * mehrere divergierende &Auml;ste &uuml;ber ein mehrlappiges Winkelmuster im
 * Displacement vor — aus der N&auml;he wirkt der Umriss zerklüftet-verzweigt,
 * aus der Ferne wie ein Geweihkoralle-Busch.</p>
 *
 * @author com.dan
 */
public final class CoralMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 18;

    /** Vertikale Ringe. */
    private static final int RINGS = 13;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Korallen-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private CoralMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Korallenformation.
     *
     * @param type Formationstyp — steuert Profil und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link CoralMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static CoralMesh build(CoralType type, long seed) {
        Random rnd = new Random(seed);

        // Variation ±12 %
        float hVar = 0.88f + rnd.nextFloat() * 0.24f;
        float rVar = 0.88f + rnd.nextFloat() * 0.24f;
        float h = type.height * hVar;
        float r = type.baseRadius * rVar;

        // ---- Profil aufbauen ----
        float[] ys    = new float[RINGS + 1];
        float[] radii = new float[RINGS + 1];
        buildProfile(type, h, r, ys, radii);

        // ---- Organische Verformung ----
        Displacement disp = buildDisplacement(type, seed);

        boolean flatTop = (type.coralShape == CoralType.CoralShape.TABLE
                         || type.coralShape == CoralType.CoralShape.BRAIN);

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,     // capBottom — am Riffgestein verwachsener Sockel
                flatTop); // capTop — nur Tisch-/Hirnkoralle haben eine echte Deckfl&auml;che

        return new CoralMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(CoralType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;

        switch (type.coralShape) {
            case BRANCH: {
                // Geweihkoralle — steil, spitz zulaufend, wie mehrere &Auml;ste
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float lin = 1f - t * 0.94f;
                    float sharp = (float) Math.pow(lin, 0.55);
                    radii[i] = r * Math.max(type.tipFraction, sharp);
                }
                break;
            }

            case BRAIN: {
                // Hirnkoralle — massive, fast flache Kuppel
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    float profileR = type.tipFraction + (1f - type.tipFraction) * cosR;
                    radii[i] = r * profileR;
                }
                break;
            }

            case TABLE: {
                // Tischkoralle — schmaler Stiel, dann weit ausladende flache Krone
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.75f) {
                        profileR = 0.22f + t * 0.10f;
                    } else if (t < 0.92f) {
                        float k = (t - 0.75f) / 0.17f;
                        profileR = 0.30f + k * (type.tipFraction - 0.30f);
                    } else {
                        profileR = type.tipFraction;
                    }
                    radii[i] = r * profileR;
                }
                break;
            }

            case FAN: {
                // Seef&auml;cher — d&uuml;nn, hoch, spitzenartig ausfransender Rand
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.15f) {
                        profileR = 0.55f + t / 0.15f * 0.45f;   // schmaler Fu&szlig;
                    } else if (t < 0.85f) {
                        profileR = 1.0f;                         // volle F&auml;cherbreite
                    } else {
                        float k = (t - 0.85f) / 0.15f;
                        profileR = 1.0f - k * (1f - type.tipFraction);
                    }
                    radii[i] = r * profileR;
                }
                break;
            }

            case TUBE: {
                // R&ouml;hrenschwamm — schlank, fast zylindrisch, leicht ausladende M&uuml;ndung
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.88f) {
                        profileR = 0.70f + 0.20f * t;
                    } else {
                        float k = (t - 0.88f) / 0.12f;
                        profileR = 0.90f + k * (type.tipFraction - 0.90f);
                    }
                    radii[i] = r * profileR;
                }
                break;
            }

            case ANEMONE:
            default: {
                // Anemonenfelsen — rundliche Kuppel, dicht genoppt (Detail im Displacement)
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    float profileR = type.tipFraction + (1f - type.tipFraction) * cosR;
                    radii[i] = r * profileR;
                }
                break;
            }
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(CoralType type, long seed) {
        final Displacement coarse = TerrainFactory.fractalNoise(seed, type.octaves);
        final Displacement fine   = TerrainFactory.fractalNoise(seed ^ 0x3AC0_7A11L,
                Math.min(5, type.octaves + 1));

        switch (type.coralShape) {
            case BRANCH:
                // Mehrlappiges Winkelmuster t&auml;uscht mehrere divergierende &Auml;ste vor
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.5f + fine.at(theta, t) * 0.5f;
                        float lobes = 0.4f + 0.6f * (float) Math.abs(Math.cos(theta * 4.0 + t * 2.0));
                        return v * lobes * (0.5f + t * 0.9f);
                    }
                };

            case ANEMONE:
                // Dichte, feine Noppentextur — st&auml;rker gewichtet als bei anderen Formen
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return coarse.at(theta, t) * 0.35f + fine.at(theta, t) * 0.65f;
                    }
                };

            case BRAIN:
                // Gewundene Furchen: niederfrequent, aber tief
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t);
                        return v * (0.5f + 0.5f * t);
                    }
                };

            case FAN:
                // Ausgefranster Rand oben, ruhiger Fu&szlig;
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.5f + fine.at(theta, t) * 0.5f;
                        float weight = 0.35f + t * 1.1f;
                        return v * weight;
                    }
                };

            case TABLE:
            case TUBE:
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
