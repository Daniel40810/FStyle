package com.dan.rayphong.lava;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>LavaMesh</b> — prozeduraler Lava-/Vulkan-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Erzeugt f&uuml;r jeden {@link LavaType} eine typische Lavaformation:
 * von glatten Stricklava-Str&ouml;men &uuml;ber raue Aa-Felder bis hin
 * zu stufigen Basalts&auml;ulen. Sine-Harmonics-Rauschen erzeugt
 * nat&uuml;rliche Verformungen — keine externen Noise-Bibliotheken n&ouml;tig.</p>
 *
 * <ul>
 *   <li><b>ROPY</b> — glatte, gewellte Seil-Silhouette (Pahoehoe)</li>
 *   <li><b>JAGGED</b> — zerklüftetes, kantiges Profil (Aa)</li>
 *   <li><b>BULBOUS</b> — bauchige Kissenform (Pillow)</li>
 *   <li><b>DOME</b> — breiter, massiver Vulkankoppe</li>
 *   <li><b>GLASSY</b> — flacher, glatter Obsidianstrom</li>
 *   <li><b>COLUMNAR</b> — stufig-terrassierter Basalt</li>
 * </ul>
 *
 * @author com.dan
 */
public final class LavaMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 16;

    /** Vertikale Ringe. */
    private static final int RINGS = 12;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Lava-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he der Formation in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private LavaMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt einen prozeduralen Lava-Mesh.
     *
     * @param type Lava-Typ — steuert Profil und Rauheit
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link LavaMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static LavaMesh build(LavaType type, long seed) {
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

        return new LavaMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(LavaType type, float h, float r,
                                     float[] ys, float[] radii) {
        int n = ys.length - 1;
        float tipR = r * type.tipFraction;

        switch (type.lavaShape) {
            case ROPY:
                // Stricklava: flie&szlig;end-wellig, niedrig, breite Basis
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Sanfte Kosinus-Welle mit leichten Wellen
                    float wave = 1f - t * 0.65f;
                    float ripple = 1f + 0.04f * (float) Math.sin(t * Math.PI * 6.0);
                    radii[i] = r * Math.max(tipR / r, wave * ripple);
                }
                break;

            case JAGGED:
                // Aa-Lava: raues Profil mit gezackten Kanten
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float base = 1f - t * 0.75f;
                    // Zacken simulieren
                    float jagged = 1f + 0.08f * (float) Math.sin(t * Math.PI * 8.0)
                                      + 0.04f * (float) Math.cos(t * Math.PI * 13.0);
                    radii[i] = r * Math.max(tipR / r, base * jagged);
                }
                break;

            case BULBOUS:
                // Kissenlava: bauchig-rund, mehrere W&ouml;lbungen
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Kissen: Sinus-Bauch mit Einschn&uuml;rung
                    float bulge = (float) Math.sin(t * Math.PI);
                    float base = 1f - t * 0.55f;
                    radii[i] = r * Math.max(tipR / r, base * (0.7f + 0.3f * bulge));
                }
                break;

            case DOME:
                // Vulkankuppe: breiter Dom, massiv, gleichm&auml;&szlig;ig
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Paraboloid-Profil
                    float dome = 1f - t * t * 0.80f;
                    radii[i] = r * Math.max(tipR / r, dome);
                }
                break;

            case GLASSY:
                // Obsidian: sehr flach, weit auslaufend, glatt
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Sqrt-Abfall f&uuml;r breite, flache Silhouette
                    float profileR;
                    if (t < 0.30f) {
                        profileR = 1f;
                    } else {
                        profileR = 1f - (float) Math.pow((t - 0.30f) / 0.70f, 0.6) * 0.80f;
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;

            case COLUMNAR:
                // Basalts&auml;ulen: stufig, kantige Terrassen
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Stufenprofil: quantisierte R&auml;nder
                    float base = 1f - t * 0.70f;
                    int steps = 5;
                    float quantized = (float) Math.floor(base * steps) / steps;
                    float blended = quantized * 0.6f + base * 0.4f;
                    radii[i] = r * Math.max(tipR / r, blended);
                }
                break;

            default:
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    radii[i] = r * Math.max(tipR / r, 1f - t * 0.70f);
                }
                break;
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(LavaType type, long seed) {
        final Displacement base = TerrainFactory.fractalNoise(seed, type.octaves);

        switch (type.lavaShape) {
            case ROPY:
                // Stricklava: sanft, ged&auml;mpft, leichte Wellen
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        // Seil-Wellung: periodische Theta-Modulation
                        float rope = 0.15f * (float) Math.sin(theta * 4.0 + t * 8.0);
                        return v * 0.5f + rope;
                    }
                };

            case JAGGED:
                // Aa-Lava: volles Rauschen, dazu kantige &Uuml;berlagerung
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        // Extra-Rauhigkeit durch Absolutwert
                        float sharp = Math.abs(v) * 0.3f;
                        return v + sharp;
                    }
                };

            case BULBOUS:
                // Kissenlava: bauchige Ausw&ouml;lbungen pro Segment
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        float pillow = 0.25f * (float) Math.sin(theta * 3.0)
                                     * (float) Math.sin(t * Math.PI * 2.0);
                        return v * 0.6f + pillow;
                    }
                };

            case DOME:
                // Vulkankuppe: moderates Rauschen, w&auml;chst mit H&ouml;he
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        float heightGrow = 0.3f + t * 0.7f;
                        return v * heightGrow * 0.8f;
                    }
                };

            case GLASSY:
                // Obsidian: sehr glatt, minimales Rauschen
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        return base.at(theta, t) * 0.2f;
                    }
                };

            case COLUMNAR:
                // Basalt: kantige Verformung, winkelabh&auml;ngig
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        float v = base.at(theta, t);
                        // Hexagonale Andeutung durch 6-fach Kosinus
                        float hex = 0.12f * (float) Math.cos(theta * 6.0);
                        return v * 0.7f + hex;
                    }
                };

            default:
                return base;
        }
    }
}
