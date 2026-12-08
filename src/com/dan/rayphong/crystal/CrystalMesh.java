package com.dan.rayphong.crystal;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>CrystalMesh</b> — prozeduraler H&ouml;hlenkristall-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Wie {@link com.dan.rayphong.ice.IceMesh} l&auml;uft das Rauschen durchgehend
 * &uuml;ber {@link TerrainFactory#faceted} — Kristall bricht entlang ebener
 * Fl&auml;chen. Der Unterschied liegt in der Facetten-Gr&ouml;&szlig;e: {@link
 * CrystalType#PRISM_PILLAR} nutzt nur 2 Oktaven und 3 Facettenstufen f&uuml;r
 * wenige, gro&szlig;e, geometrische Fl&auml;chen (wie eine Basaltprisma-S&auml;ule),
 * w&auml;hrend {@link CrystalType#CLUSTER} und {@link CrystalType#GEODE_HALF}
 * viele feine Facetten f&uuml;r ein funkelndes Erscheinungsbild nutzen.</p>
 *
 * @author com.dan
 */
public final class CrystalMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 16;

    /** Vertikale Ringe. */
    private static final int RINGS = 13;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Kristall-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private CrystalMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Kristallformation.
     *
     * @param type Formationstyp — steuert Profil, Facettierung und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link CrystalMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static CrystalMesh build(CrystalType type, long seed) {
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

        // ---- Facettierte Verformung ----
        Displacement disp = buildDisplacement(type, seed);

        boolean flatTop = (type.crystalShape == CrystalType.CrystalShape.SLAB_SHAPE
                         || type.crystalShape == CrystalType.CrystalShape.GEODE_SHAPE);

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,     // capBottom — im Gestein verwachsener Sockel
                flatTop); // capTop — nur Platte/Geode haben eine echte Deckfl&auml;che

        return new CrystalMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(CrystalType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;

        switch (type.crystalShape) {
            case CLUSTER_SHAPE: {
                // B&uuml;schel — steil, spitz zulaufend (mehrere Spitzen im Displacement)
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float lin = 1f - t * 0.94f;
                    float sharp = (float) Math.pow(lin, 0.55);
                    radii[i] = r * Math.max(type.tipFraction, sharp);
                }
                break;
            }

            case SPIRE_SHAPE: {
                // Einzelspitze — schlank, konkav zulaufend
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float lin = 1f - t * 0.96f;
                    float concave = (float) Math.pow(lin, 0.65);
                    radii[i] = r * Math.max(type.tipFraction, concave);
                }
                break;
            }

            case GEODE_SHAPE: {
                // Geode — runde Kuppel, innen dicht facettiert
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    float profileR = type.tipFraction + (1f - type.tipFraction) * cosR;
                    radii[i] = r * profileR;
                }
                break;
            }

            case SLAB_SHAPE: {
                // Quarzplatte — schmaler Fu&szlig;, dann breite flache Platte
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.55f) {
                        profileR = 0.32f + t * 0.16f;
                    } else if (t < 0.85f) {
                        float k = (t - 0.55f) / 0.30f;
                        profileR = 0.41f + k * (type.tipFraction - 0.41f);
                    } else {
                        profileR = type.tipFraction;
                    }
                    radii[i] = r * profileR;
                }
                break;
            }

            case STALAGMITE_SHAPE: {
                // Stalagmit — geschichtet, mit sanften Tropfstein-Riffelringen
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float lin = 1f - t * 0.90f;
                    float taper = (float) Math.pow(lin, 0.85);
                    float ripple = 1f + 0.12f * (float) Math.sin(t * 11.0);
                    float profileR = Math.max(type.tipFraction, taper) * ripple;
                    radii[i] = r * profileR;
                }
                break;
            }

            case PRISM_SHAPE:
            default: {
                // Prismens&auml;ule — fast gerade, minimale Verj&uuml;ngung
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR = 0.92f + 0.08f * (1f - t) - t * (0.92f - type.tipFraction) * 0.5f;
                    radii[i] = r * Math.max(type.tipFraction, profileR);
                }
                break;
            }
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(CrystalType type, long seed) {
        final Displacement facetedBase =
                TerrainFactory.faceted(TerrainFactory.fractalNoise(seed, type.octaves), type.facetLevels);

        switch (type.crystalShape) {
            case CLUSTER_SHAPE:
                // Mehrlappiges Winkelmuster t&auml;uscht mehrere divergierende Spitzen vor
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float lobes = 0.4f + 0.6f * (float) Math.abs(Math.cos(theta * 3.0 + t * 1.5));
                        return v * lobes * (0.5f + t * 0.9f);
                    }
                };

            case GEODE_SHAPE:
                // Innen (oben) dichter facettiert als am Fu&szlig;
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        return v * (0.4f + 0.9f * t);
                    }
                };

            case SLAB_SHAPE:
                // Facettierter Rand, ruhige Deckfl&auml;che
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float edgeWeight = (t > 0.55f) ? 1.2f : 0.25f;
                        return v * edgeWeight;
                    }
                };

            case PRISM_SHAPE:
                // Gro&szlig;e, ruhige Facetten — kaum vertikale Variation
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return facetedBase.at(theta, t) * 0.7f;
                    }
                };

            case SPIRE_SHAPE:
            case STALAGMITE_SHAPE:
            default:
                return facetedBase;
        }
    }
}
