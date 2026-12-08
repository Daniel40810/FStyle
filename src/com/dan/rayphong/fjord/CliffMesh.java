package com.dan.rayphong.fjord;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>CliffMesh</b> — prozedurale Fjord-/Kliffformation &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Wie {@link com.dan.rayphong.canyon.CanyonMesh} nutzt das Rauschen
 * durchgehend {@link TerrainFactory#faceted} — Fjordgestein bricht entlang
 * von Schichtfl&auml;chen, genau wie Sedimentgestein. Die eigentliche
 * horizontale Schichtung entsteht wieder erst im {@link FjordShader} anhand
 * der absoluten Welt-Y-Position, nicht hier in der Geometrie.</p>
 *
 * @author com.dan
 */
public final class CliffMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 18;

    /** Vertikale Ringe. */
    private static final int RINGS = 15;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Kliff-Mesh (Ursprung = Basis-Mittelpunkt, an der Wasserlinie). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private CliffMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Fjord-/Kliffformation.
     *
     * @param type Formationstyp — steuert Profil, Facettierung und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link CliffMesh} (Ursprung = Basis-Mitte an der Wasserlinie, Y nach oben)
     */
    public static CliffMesh build(FjordType type, long seed) {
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
                true,   // capBottom — unter der Wasserlinie verborgener Sockel
                true);  // capTop — Krone (Gras, Fels oder Schnee)

        return new CliffMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(FjordType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;

        switch (type.fjordShape) {
            case HEADLAND_SHAPE: {
                // Landzunge — breite Wand, oben zur Krone hin gerundet
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.80f) {
                        profileR = 1f - t * 0.10f;
                    } else {
                        float k = (t - 0.80f) / 0.20f;
                        float cosR = (float) Math.cos(k * Math.PI / 2.0);
                        profileR = type.tipFraction + (0.92f - type.tipFraction) * cosR;
                    }
                    radii[i] = r * profileR;
                }
                break;
            }

            case WALL_SHAPE: {
                // Steilwand — fast senkrecht, minimale Verj&uuml;ngung, kurze Krone
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.92f) {
                        profileR = 0.96f + 0.04f * (1f - t);
                    } else {
                        float k = (t - 0.92f) / 0.08f;
                        profileR = 1.0f - k * (1f - type.tipFraction);
                    }
                    radii[i] = r * profileR;
                }
                break;
            }

            case SKERRY_SHAPE: {
                // Sch&auml;re — niedrig, breit, wellenpoliert gerundet
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    radii[i] = r * Math.max(type.tipFraction, cosR);
                }
                break;
            }

            case LEDGE_SHAPE: {
                // Grashang — deutlich sichtbare, breite Terrassenabsätze
                final int steps = 3;
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float stepT   = t * steps;
                    int   stepIdx = Math.min(steps - 1, (int) stepT);
                    float within  = stepT - stepIdx;
                    float stepBase = 1f - (1f - type.tipFraction) * (stepIdx / (float) steps);
                    float stepNext = 1f - (1f - type.tipFraction) * ((stepIdx + 1) / (float) steps);
                    float profileR;
                    if (within < 0.22f) {
                        float k = within / 0.22f;
                        profileR = stepBase + (stepNext - stepBase) * k;
                    } else {
                        profileR = stepNext;
                    }
                    radii[i] = r * profileR;
                }
                break;
            }

            case PEAK_SHAPE:
            default: {
                // Alpiner Gipfel — schlank zulaufend, schmale Schneekrone
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float lin = 1f - t * 0.85f;
                    float taper = (float) Math.pow(Math.max(0f, lin), 0.75);
                    radii[i] = r * Math.max(type.tipFraction, taper);
                }
                break;
            }
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(FjordType type, long seed) {
        final Displacement facetedBase =
                TerrainFactory.faceted(TerrainFactory.fractalNoise(seed, type.octaves), type.facetLevels);

        switch (type.fjordShape) {
            case HEADLAND_SHAPE:
            case LEDGE_SHAPE:
                // Ged&auml;mpft — sonst wirkt die begrünte, breite Wand wie eine Ruine
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return facetedBase.at(theta, t) * 0.55f;
                    }
                };

            case WALL_SHAPE:
                // Nackte Steilwand — voller Facettenbruch, zur Krone hin etwas ged&auml;mpft
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float weight = (t < 0.85f) ? 1.0f : 0.6f;
                        return v * weight;
                    }
                };

            case SKERRY_SHAPE:
                // Wellenpoliert — kaum Facetten, eher weich verrundet
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return facetedBase.at(theta, t) * 0.35f;
                    }
                };

            case PEAK_SHAPE:
            default:
                // Freiliegender Gipfelfels — starker Bruch, zunehmend zur Spitze
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        return v * (0.5f + t * 0.6f);
                    }
                };
        }
    }
}
