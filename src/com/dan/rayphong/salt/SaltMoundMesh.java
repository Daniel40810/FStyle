package com.dan.rayphong.salt;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>SaltMoundMesh</b> — prozedurale Salzkrusten-Formation &uuml;ber
 * {@link TerrainFactory#lofted}.
 *
 * <p>Wie {@link com.dan.rayphong.desert.DuneMesh} ein Ringstapel mit
 * verformtem Mantel, aber deutlich kleiner ({@link #SLICES} = 14,
 * {@link #RINGS} = 10 reichen f&uuml;r Formationen von unter einem bis
 * wenigen Metern H&ouml;he) und mit einer zweiten Verformungs-Fasson:
 * w&auml;hrend D&uuml;nen weich verwittern, bricht eingetrocknete Salzkruste
 * entlang scharfer Kanten — deshalb kommt hier bei den kantigen Typen
 * {@link TerrainFactory#faceted} zum Einsatz, genau wie bei {@link
 * com.dan.rayphong.crystal.CrystalMesh}.</p>
 *
 * @author com.dan
 */
public final class SaltMoundMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 14;

    /** Vertikale Ringe. */
    private static final int RINGS = 10;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Formations-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private SaltMoundMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Salzkrusten-Formation.
     *
     * @param type Formationstyp — steuert Profil und Bruchcharakter
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link SaltMoundMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static SaltMoundMesh build(SaltType type, long seed) {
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

        // ---- Verformung ----
        Displacement disp = buildDisplacement(type, seed);

        // Stumpfe Formen bekommen eine echte Deckfl&auml;che, spitze/gerundete nicht.
        boolean capTop = type.tipFraction > 0.45f;

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,     // capBottom — im Boden verwachsener Sockel
                capTop);

        return new SaltMoundMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(SaltType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;
        float tipR = r * type.tipFraction;

        switch (type.saltShape) {
            case TEPEE_SHAPE: {
                // Drucksch&ouml;llen — nahezu geradlinig zur Spitze, wie eine Falte
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float lin = 1f - t * 0.92f;
                    radii[i] = r * Math.max(tipR / r, lin);
                }
                break;
            }

            case RIDGE_SHAPE: {
                // Wulst — breite, fast ebene Krone, kurzer Abfall zum Rand
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.65f) {
                        profileR = 1f - t * 0.10f;
                    } else {
                        float k = (t - 0.65f) / 0.35f;
                        profileR = 0.935f - k * (0.935f - type.tipFraction);
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }

            case DOME_SHAPE: {
                // Gipskuppe — glatte Kosinus-Kuppel
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    radii[i] = r * Math.max(tipR / r, cosR);
                }
                break;
            }

            case BLISTER_SHAPE: {
                // Krustenblase — sehr flache, breite Kosinus-Kuppel
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    float wide = cosR * cosR;
                    radii[i] = r * Math.max(tipR / r, wide);
                }
                break;
            }

            case CAIRN_SHAPE: {
                // Salzhaufen — dreistufig, kantig, wie ein loser Steinstapel
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.35f) {
                        profileR = 1f - t * 0.35f;
                    } else if (t < 0.72f) {
                        profileR = 0.878f - (t - 0.35f) / 0.37f * 0.40f;
                    } else {
                        profileR = 0.478f - (t - 0.72f) / 0.28f * 0.35f;
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;
            }

            case FLAT_SHAPE:
            default: {
                // Geisterh&uuml;gel — sehr breit, schnell abflachend
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float flat = 1f - (float) Math.pow(t, 0.5);
                    radii[i] = r * Math.max(tipR / r, flat);
                }
                break;
            }
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(final SaltType type, long seed) {
        final Displacement base       = TerrainFactory.fractalNoise(seed, type.octaves);
        final Displacement facetedVer = TerrainFactory.faceted(base, type.facetLevels);

        switch (type.saltShape) {
            case TEPEE_SHAPE:
                // Scharfe Faltkanten, st&auml;rker zur Spitze hin
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return facetedVer.at(theta, t) * (0.4f + t * 0.6f);
                    }
                };

            case RIDGE_SHAPE:
                // Sechsseitiges Facettenmuster deutet die Polygon-Kruste an
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedVer.at(theta, t);
                        float hex = 0.65f + 0.35f * (float) Math.abs(Math.cos(theta * 3.0));
                        return v * hex * (0.5f + t * 0.5f);
                    }
                };

            case CAIRN_SHAPE:
                // Mehrere lose Brocken — Lappenmuster wie ein B&uuml;schel
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedVer.at(theta, t);
                        float lobes = 0.4f + 0.6f * (float) Math.abs(Math.cos(theta * 4.0 + t * 1.4));
                        return v * lobes * (0.5f + t * 0.8f);
                    }
                };

            case DOME_SHAPE:
                // Glatt — nur ein Hauch Rauschen, keine Facetten
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return base.at(theta, t) * 0.35f;
                    }
                };

            case BLISTER_SHAPE:
                // Fast spiegelglatt — minimale Unebenheit
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return base.at(theta, t) * 0.20f;
                    }
                };

            case FLAT_SHAPE:
            default:
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return base.at(theta, t) * 0.5f;
                    }
                };
        }
    }
}
