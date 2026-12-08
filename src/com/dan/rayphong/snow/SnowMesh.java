package com.dan.rayphong.snow;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>SnowMesh</b> — prozeduraler Schnee-/Eis-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Erzeugt f&uuml;r jeden {@link SnowType} eine typische Schneeformation:
 * von weichen Pulverschneekuppeln &uuml;ber flache Eisplatten bis hin
 * zu scharfen Sastrugi-Rippen. Sine-Harmonics-Rauschen erzeugt
 * nat&uuml;rliche Unebenheiten — keine externen Noise-Bibliotheken n&ouml;tig.</p>
 *
 * <p>Schneeformationen unterscheiden sich von D&uuml;nen durch:</p>
 * <ul>
 *   <li>Weichere, rundere Silhouette (au&szlig;er Sastrugi)</li>
 *   <li>Komprimierte Eisschichten in der Tiefe</li>
 *   <li>{@link #SLICES} = 16, {@link #RINGS} = 12</li>
 * </ul>
 *
 * @author com.dan
 */
public final class SnowMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 16;

    /** Vertikale Ringe. */
    private static final int RINGS = 12;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Schnee-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private SnowMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt einen prozeduralen Schnee-/Eis-Mesh.
     *
     * @param type Schneetyp — steuert Profil und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link SnowMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static SnowMesh build(SnowType type, long seed) {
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

        // ---- Verformung ----
        Displacement disp = buildDisplacement(type, seed);

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,    // capBottom
                false);  // capTop

        return new SnowMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(SnowType type, float h, float r,
                                     float[] ys, float[] radii) {
        int n = ys.length - 1;
        float tipR = r * type.tipFraction;

        switch (type.snowShape) {
            case DOME:
                // Weiche Kuppel — Kosinus-Halbwelle, sehr breit
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    // Extra-weich: Quadrat f&uuml;r Pulverschnee-Kuppel
                    radii[i] = r * Math.max(tipR / r, cosR * cosR);
                }
                break;

            case SLAB:
                // Flache Platte — breit, kaum H&ouml;he, steile R&auml;nder
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.60f) {
                        profileR = 1f;                               // breite Platte
                    } else {
                        profileR = 1f - (t - 0.60f) / 0.40f * 0.85f; // R&auml;nder abfallend
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;

            case DRIFT:
                // Asymmetrische Wehe — eine Seite steil (Leeseite), andere sanft
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Bauchig unten, &Uuml;berhang oben
                    float profileR;
                    if (t < 0.40f) {
                        profileR = 0.85f + t / 0.40f * 0.15f;
                    } else if (t < 0.75f) {
                        profileR = 1f - (t - 0.40f) / 0.35f * 0.50f;
                    } else {
                        profileR = 0.50f - (t - 0.75f) / 0.25f * 0.42f;
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;

            case RIDGE:
                // Langgestreckter Grat — Gletscher-Profil
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Dreieckig mit breiter Basis
                    float profileR;
                    if (t < 0.25f) {
                        profileR = 0.80f + t / 0.25f * 0.20f;
                    } else {
                        profileR = 1f - (t - 0.25f) / 0.75f * 0.90f;
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;

            case SHARP:
                // Spitze Rippen — Sastrugi: steil, schmal, kantig
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Fast linearer Abfall, schmale Spitze
                    float lin = 1f - t * 0.90f;
                    // Leichte Konkavit&auml;t f&uuml;r scharfe Kante
                    float concave = (float) Math.pow(lin, 0.8);
                    radii[i] = r * Math.max(tipR / r, concave);
                }
                break;

            case ROUGH:
            default:
                // Raue Krusten — flach, breit, uneben
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float flat = 1f - (float) Math.pow(t, 0.4);
                    radii[i] = r * Math.max(tipR / r, flat);
                }
                break;
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(SnowType type, long seed) {
        final Displacement base = TerrainFactory.fractalNoise(seed, type.octaves);

        switch (type.snowShape) {
            case DOME:
                // Pulverschnee: sehr sanftes Rauschen, ged&auml;mpft
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return base.at(theta, t) * 0.4f;
                    }
                };

            case SLAB:
                // Eisplatte: glatt oben, Bruchkanten am Rand
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        // Oben (t < 0.5) glatt, R&auml;nder rauer
                        float edgeRough = (t > 0.50f)
                                ? (t - 0.50f) / 0.50f * 1.5f
                                : 0.2f;
                        return v * edgeRough;
                    }
                };

            case DRIFT:
                // Schneewehe: asymmetrisch, eine Seite glatt (Luv), andere rau
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        float asym = 1f + 0.6f * (float) Math.cos(theta);
                        float smooth = 0.3f + t * 0.7f;
                        return v * smooth * asym;
                    }
                };

            case RIDGE:
                // Gletscher: starkes Rauschen, Theta-Asymmetrie f&uuml;r Grat
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        float asym = 1f + 0.4f * (float) Math.cos(theta);
                        float heightGrow = 0.3f + t * 0.7f;
                        return v * heightGrow * asym;
                    }
                };

            case SHARP:
                // Sastrugi: starkes Rauschen mit winkelabh&auml;ngiger Sch&auml;rfung
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        // Scharfe Kanten durch Kosinus-Peaks
                        float sharp = 0.6f + 0.4f * (float) Math.abs(Math.cos(theta * 3.0));
                        return v * sharp * (0.4f + t * 0.6f);
                    }
                };

            case ROUGH:
            default:
                // Permafrost: volles Rauschen, gleichm&auml;&szlig;ig rau
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return base.at(theta, t);
                    }
                };
        }
    }
}
