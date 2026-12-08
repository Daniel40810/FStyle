package com.dan.rayphong.ice;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>IceMesh</b> — prozeduraler Eis-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Erzeugt f&uuml;r jeden {@link IceType} eine typische Eisformation. Der
 * entscheidende Unterschied zu {@link com.dan.rayphong.snow.SnowMesh}: das
 * Rauschen l&auml;uft immer durch {@link TerrainFactory#faceted}, sodass die
 * Oberfl&auml;che entlang ebener Bruchfl&auml;chen bricht statt weich zu wellen —
 * Kristall verwittert nicht rund.</p>
 *
 * <p>{@link IceType#ICEBERG} nutzt zus&auml;tzlich einen doppelseitigen
 * Bodendeckel ({@code doubleSided = true}): der Sockel steht f&uuml;r die
 * unterspülte Wasserlinie und muss aus jedem Blickwinkel korrekt erscheinen.</p>
 *
 * @author com.dan
 */
public final class IceMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 16;

    /** Vertikale Ringe. */
    private static final int RINGS = 12;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Eis-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private IceMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Eisformation.
     *
     * @param type Eistyp — steuert Profil, Facettierung und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link IceMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static IceMesh build(IceType type, long seed) {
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

        // ---- Facettierte Verformung — Kristall bricht, es verwittert nicht ----
        Displacement disp = buildDisplacement(type, seed);

        boolean tabular = (type.iceShape == IceType.IceShape.TABULAR);

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,     // capBottom — unterspülter/gebrochener Sockel
                tabular,  // capTop — nur die tafelf&ouml;rmige Eisberg-Krone ist flach oben
                tabular); // doubleSided — Wasserlinien-Sockel aus jedem Blickwinkel sichtbar

        return new IceMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(IceType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;
        float tipR = r * type.tipFraction;

        switch (type.iceShape) {
            case TOWER:
                // Ser&aacute;c — steil, fast lineare Verj&uuml;ngung, schmale Spitze
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float lin = 1f - t * 0.92f;
                    float concave = (float) Math.pow(lin, 0.7);
                    radii[i] = r * Math.max(tipR / r, concave);
                }
                break;

            case TABULAR:
                // Eisberg — unterspülter Sockel, dann ausladend zur flachen Krone
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.20f) {
                        profileR = 0.55f + t / 0.20f * 0.10f;          // unterspülter Fu&szlig;
                    } else if (t < 0.85f) {
                        profileR = 0.65f + (t - 0.20f) / 0.65f * 0.35f; // ausladender Bauch
                    } else {
                        profileR = 1.0f;                                // flache Krone
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;

            case BLADE:
                // Gletscherspalten-Wand — d&uuml;nn, fast senkrecht, abrupte Spitze
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.82f) {
                        profileR = 0.82f + t * 0.18f;
                    } else {
                        profileR = 1.0f - (t - 0.82f) / 0.18f * (1.0f - type.tipFraction);
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;

            case FLOE:
                // Eisscholle — flach, breit, gebrochene R&auml;nder
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR = (t < 0.55f) ? 1f : 1f - (t - 0.55f) / 0.45f * 0.92f;
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;

            case SPIKE:
                // Pe&ntilde;itente — sehr schmal, scharfe Nadel
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float lin = 1f - t * 0.95f;
                    float sharp = (float) Math.pow(lin, 0.5);
                    radii[i] = r * Math.max(tipR / r, sharp);
                }
                break;

            case BOULDER:
            default:
                // Blaue Grotte — rundlich, verwittert, keine Spitze
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    radii[i] = r * Math.max(tipR / r, cosR);
                }
                break;
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(IceType type, long seed) {
        final Displacement facetedBase =
                TerrainFactory.faceted(TerrainFactory.fractalNoise(seed, type.octaves), type.facetLevels);

        switch (type.iceShape) {
            case TABULAR:
                // Eisberg: Sockel st&auml;rker gebrochen, Krone ruhiger
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float weight = (t < 0.85f) ? 1.1f : 0.35f;
                        return v * weight;
                    }
                };

            case BLADE:
                // Spaltenwand: Richtungs-Asymmetrie f&uuml;r eine "d&uuml;nne" Silhouette
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float asym = 1f + 0.5f * (float) Math.cos(theta);
                        return v * asym;
                    }
                };

            case FLOE:
                // Scholle: Oberseite ruhig, gebrochene Kanten
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float edgeRough = (t > 0.55f) ? (t - 0.55f) / 0.45f * 1.6f : 0.15f;
                        return v * edgeRough;
                    }
                };

            case SPIKE:
                // Pe&ntilde;itente: winkelabh&auml;ngige Sch&auml;rfung f&uuml;r Kammbildung
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = facetedBase.at(theta, t);
                        float sharp = 0.6f + 0.4f * (float) Math.abs(Math.cos(theta * 3.0));
                        return v * sharp;
                    }
                };

            case TOWER:
            case BOULDER:
            default:
                return facetedBase;
        }
    }
}
