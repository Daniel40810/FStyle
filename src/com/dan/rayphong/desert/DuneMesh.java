package com.dan.rayphong.desert;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>DuneMesh</b> — prozeduraler D&uuml;nen-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Erzeugt f&uuml;r jeden {@link DesertType} ein typisches D&uuml;nenprofil
 * und w&auml;hlt die Verformung so, dass die D&uuml;ne wie ein vom Wind geformter
 * Sandh&uuml;gel aussieht. Sine-Harmonics-Rauschen erzeugt weiche Unebenheiten —
 * keine externen Noise-Bibliotheken n&ouml;tig.</p>
 *
 * <p>D&uuml;nen unterscheiden sich von Bergen durch:</p>
 * <ul>
 *   <li>Kleinere Skala (2–8 Welt-Einheiten H&ouml;he)</li>
 *   <li>Glattere, weichere Silhouette ({@link #SLICES} = 16, {@link #RINGS} = 12)</li>
 *   <li>Profilformen: Crescent, Star, Linear, Wave, Rolling, Flat</li>
 *   <li>Asymmetrische Verformung f&uuml;r Leeseiten-Effekte</li>
 * </ul>
 *
 * @author com.dan
 */
public final class DuneMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 16;

    /** Vertikale Ringe. */
    private static final int RINGS = 12;

    // ---------------------------------------------------------------- Felder

    /** Das fertige D&uuml;nen-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der D&uuml;ne in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private DuneMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt einen prozeduralen D&uuml;nen-Mesh.
     *
     * @param type D&uuml;nentyp — steuert Profil und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link DuneMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static DuneMesh build(DesertType type, long seed) {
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
                false);  // capTop — D&uuml;nen haben eine Krone

        return new DuneMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(DesertType type, float h, float r,
                                     float[] ys, float[] radii) {
        int n = ys.length - 1;
        float tipR = r * type.tipFraction;

        switch (type.duneShape) {
            case CRESCENT:
                // Sicheld&uuml;ne: breite flache Basis, asymmetrisch steil oben
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Parabel: breit am Boden, schnell verjüngend
                    float parab = 1f - t * t * 0.7f;
                    radii[i] = r * Math.max(tipR / r, parab);
                }
                break;

            case STAR:
                // Sternd&uuml;ne: breit am Boden, steiler Mittelteil, spitzer Gipfel
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Dreistufig: breit → mittel → schmal
                    float profileR;
                    if (t < 0.30f) {
                        profileR = 1f - t * 0.3f;
                    } else if (t < 0.70f) {
                        profileR = 0.91f - (t - 0.30f) / 0.40f * 0.45f;
                    } else {
                        profileR = 0.46f - (t - 0.70f) / 0.30f * 0.38f;
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;

            case LINEAR:
                // Längsdüne: schmaler Kamm, steile Flanken
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Dreieckig: linear verjüngend
                    float lin = 1f - t * 0.85f;
                    radii[i] = r * Math.max(tipR / r, lin);
                }
                break;

            case WAVE:
                // Querdüne: breite Wellenform, sanft gerundet
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Kosinus-Halbwelle: breit und flach
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    radii[i] = r * Math.max(tipR / r, cosR);
                }
                break;

            case ROLLING:
                // Sanft rollend: sehr flach, breite Kosinus-Kuppel
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Extrem breite Kuppel
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    float wide = cosR * cosR;   // noch flacher
                    radii[i] = r * Math.max(tipR / r, wide);
                }
                break;

            case FLAT:
            default:
                // Flache Felsw&uuml;ste: kaum H&ouml;he, breit, rau
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Sehr breiter Sockel, schnell flach
                    float flat = 1f - (float) Math.pow(t, 0.5);
                    radii[i] = r * Math.max(tipR / r, flat);
                }
                break;
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(DesertType type, long seed) {
        final Displacement base = TerrainFactory.fractalNoise(seed, type.octaves);

        switch (type.duneShape) {
            case CRESCENT:
                // Asymmetrisch: Luvseite glatt, Leeseite steiler
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        // theta-abh&auml;ngig: Halbkreis-Asymmetrie
                        float asym = 1f + 0.5f * (float) Math.cos(theta);
                        float smooth = 0.4f + t * 0.6f;
                        return v * smooth * asym;
                    }
                };

            case STAR:
                // Sternf&ouml;rmige Grate: 4-5 Arme &uuml;ber Theta-Modulation
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        // 4 Grate als Kosinus-Peaks
                        float arms = 0.7f + 0.3f * (float) Math.abs(Math.cos(theta * 2.0));
                        float heightGrow = 0.3f + t * 0.7f;
                        return v * heightGrow * arms;
                    }
                };

            case LINEAR:
                // L&auml;ngs-Asymmetrie: schmaler in einer Richtung
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        // Streckung in einer Achse
                        float stretch = 1f + 0.6f * (float) Math.abs(Math.cos(theta));
                        return v * stretch * (0.5f + t * 0.5f);
                    }
                };

            case WAVE:
                // Wellenf&ouml;rmige Rippelung entlang Theta
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        float ripple = 1f + 0.2f * (float) Math.sin(theta * 6.0);
                        return v * ripple * (0.6f + t * 0.4f);
                    }
                };

            case FLAT:
                // Rau, aber flach — volles Rauschen
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return base.at(theta, t);
                    }
                };

            case ROLLING:
            default:
                // Sanft — ged&auml;mpftes Rauschen
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        return v * 0.6f;
                    }
                };
        }
    }
}
