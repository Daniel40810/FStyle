package com.dan.rayphong.toxic;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>ToxicMesh</b> — prozeduraler Giftsumpf-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Wie {@link com.dan.rayphong.swamp.SwampMesh} bleibt die Geometrie
 * &uuml;berwiegend organisch-rund (zwei &uuml;berlagerte Rauschfrequenzen statt
 * {@link TerrainFactory#faceted}), mit zwei Ausnahmen: {@code CRAGGY_VENT}
 * (zerkl&uuml;fteter Gasfels) und {@code THORN_TANGLE} (scharfe Dornen) nutzen
 * bewusst facettiertes Rauschen f&uuml;r harte Kanten bzw. Spitzen — das
 * eigentliche Signature-Merkmal des Bioms sitzt ohnehin nicht in der Geometrie,
 * sondern im pulsierenden Leuchten von {@link ToxicShader}.</p>
 *
 * @author com.dan
 */
public final class ToxicMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 16;

    /** Vertikale Ringe. */
    private static final int RINGS = 13;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Giftsumpf-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private ToxicMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale Giftsumpf-Formation.
     *
     * @param type Formationstyp — steuert Profil und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link ToxicMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static ToxicMesh build(ToxicType type, long seed) {
        Random rnd = new Random(seed);

        // Variation ±10 %
        float hVar = 0.90f + rnd.nextFloat() * 0.20f;
        float rVar = 0.90f + rnd.nextFloat() * 0.20f;
        float h = type.height * hVar;
        float r = type.baseRadius * rVar;

        // ---- Profil aufbauen ----
        float[] ys    = new float[RINGS + 1];
        float[] radii = new float[RINGS + 1];
        float maxR = buildProfile(type, h, r, ys, radii);

        // ---- Verformung ----
        Displacement disp = buildDisplacement(type, seed);

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,   // capBottom — im Schlamm verwurzelter/verankerter Sockel
                true);  // capTop

        return new ToxicMesh(mesh, h, maxR);
    }

    // ================================================================ Profil

    private static float buildProfile(ToxicType type, float h, float r,
                                       float[] ys, float[] radii) {
        int n = ys.length - 1;
        float tipR = r * type.tipFraction;
        float maxR = r;

        switch (type.shape) {
            case MUSHROOM_CAP: {
                // Riesenpilz — schlanker Stiel bis 55 %, dann breiter,
                // leicht &uuml;berh&auml;ngender Hut mit abgerundeter Kante.
                float stemFrac = 0.16f;
                float capFrac  = 2.6f;
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.55f) {
                        float k = t / 0.55f;
                        profileR = stemFrac + k * 0.04f;
                    } else if (t < 0.86f) {
                        float k = (t - 0.55f) / 0.31f;
                        profileR = stemFrac + 0.04f + k * (capFrac - stemFrac - 0.04f);
                    } else {
                        // Hutkante rundet sich zur Spitze hin leicht nach innen.
                        float k = (t - 0.86f) / 0.14f;
                        profileR = capFrac * (1f - 0.30f * k * k);
                    }
                    radii[i] = r * profileR;
                    if (radii[i] > maxR) maxR = radii[i];
                }
                break;
            }

            case BULB_STALK: {
                // Sporenstiel — d&uuml;nn, mit bulb&ouml;sem Sporenkopf nahe der Spitze.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float stem  = 0.30f;
                    float bulge = (t > 0.68f)
                            ? (float) Math.sin((t - 0.68f) / 0.32f * Math.PI) * 1.15f
                            : 0f;
                    float profileR = stem + bulge;
                    radii[i] = r * Math.max(tipR / r, profileR);
                    if (radii[i] > maxR) maxR = radii[i];
                }
                break;
            }

            case CRAGGY_VENT: {
                // Gasfels — zerkl&uuml;ftet, grob konisch mit unregelm&auml;&szlig;iger Silhouette.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR = 1f - t * (1f - type.tipFraction) * 0.85f;
                    radii[i] = r * Math.max(tipR / r, profileR);
                    if (radii[i] > maxR) maxR = radii[i];
                }
                break;
            }

            case BLOATED_MASS: {
                // Aufgebl&auml;hter Kadaver — breit, niedrig, bauchig gew&ouml;lbt.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float bulge = (float) Math.sin(Math.pow(t, 0.7) * Math.PI * 0.92);
                    float profileR = 0.25f + 0.9f * bulge;
                    radii[i] = r * Math.max(tipR / r, profileR);
                    if (radii[i] > maxR) maxR = radii[i];
                }
                break;
            }

            case THORN_TANGLE: {
                // Dornenknoten — knorrig verj&uuml;ngend, fast zylindrisch mit Einschn&uuml;rungen.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float pinch = 0.15f * (float) Math.sin(t * Math.PI * 3.3);
                    float profileR = (1f - t * (1f - type.tipFraction)) + pinch;
                    radii[i] = r * Math.max(tipR / r, profileR);
                    if (radii[i] > maxR) maxR = radii[i];
                }
                break;
            }

            case OOZE_MOUND:
            default: {
                // Schleimfelsblock — runde Kuppel mit ausladendem Schleimsaum am Fu&szlig;.
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float dome = (float) Math.cos(t * Math.PI / 2.0);
                    float skirt = (t < 0.12f) ? (1f + (0.12f - t) * 1.8f) : 1f;
                    float profileR = Math.max(tipR / r, dome) * skirt;
                    radii[i] = r * profileR;
                    if (radii[i] > maxR) maxR = radii[i];
                }
                break;
            }
        }

        return maxR;
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(ToxicType type, long seed) {
        final Displacement coarse = TerrainFactory.fractalNoise(seed, type.octaves);
        final Displacement fine   = TerrainFactory.fractalNoise(seed ^ 0x70A5_11CEL, type.detailOctaves);

        switch (type.shape) {
            case CRAGGY_VENT:
                // Facettierter Gasfels — harte, zerkl&uuml;ftete Br&uuml;che statt runder Verformung.
                return TerrainFactory.faceted(
                        new Displacement() {
                            @Override
                            public float at(float theta, float t) {
                                return coarse.at(theta, t) * 0.6f + fine.at(theta, t) * 0.4f;
                            }
                        }, 5);

            case THORN_TANGLE:
                // Scharfe, hochfrequente Dornenspitzen, per Facettierung zugespitzt.
                return TerrainFactory.faceted(
                        new Displacement() {
                            @Override
                            public float at(float theta, float t) {
                                float thorn = 0.5f + 0.5f * (float) Math.cos(theta * 11.0 + t * 6.0);
                                return coarse.at(theta, t) * 0.35f
                                        + fine.at(theta, t) * 0.25f
                                        + thorn * 0.6f;
                            }
                        }, 7);

            case MUSHROOM_CAP:
                // Ruhiger Stiel, feine Radialrillen auf der Hutunterseite.
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = coarse.at(theta, t) * 0.55f + fine.at(theta, t) * 0.45f;
                        float weight = (t > 0.55f) ? 1.3f : 0.5f;
                        float gills = (t > 0.55f) ? 0.15f * (float) Math.cos(theta * 20.0) : 0f;
                        return v * weight + gills;
                    }
                };

            case BULB_STALK:
            case BLOATED_MASS:
            case OOZE_MOUND:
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
