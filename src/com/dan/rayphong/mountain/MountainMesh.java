package com.dan.rayphong.mountain;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>MountainMesh</b> — prozeduraler Berg-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Erzeugt f&uuml;r jeden {@link MountainType} ein dramatisches H&ouml;henprofil
 * (deutlich h&ouml;her als Felsen) und w&auml;hlt die Verformung so, dass Berge
 * naturalistisch zerklüftet wirken, ohne dass externe Noise-Bibliotheken
 * n&ouml;tig w&auml;ren.</p>
 *
 * <p>Berge unterscheiden sich von Felsen durch:</p>
 * <ul>
 *   <li>Gr&ouml;&szlig;ere Skala (10–20 Welt-Einheiten H&ouml;he)</li>
 *   <li>Mehr Ringe f&uuml;r sanftere Silhouette ({@link #RINGS} = 16)</li>
 *   <li>Profilformen: Peak, Cone, Plateau, Ridge, Pyramid, Dome</li>
 *   <li>Horizontaler Felsband-D&auml;mpfer: Rauschen wächst mit H&ouml;he</li>
 * </ul>
 *
 * @author com.dan
 */
public final class MountainMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum — mehr als bei Felsen f&uuml;r weichere Silhouette. */
    private static final int SLICES = 18;

    /** Vertikale Ringe — genug f&uuml;r dramatische Profile. */
    private static final int RINGS = 16;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Berg-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he des Bergs in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Basisradius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private MountainMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt einen prozeduralen Berg-Mesh.
     *
     * @param type Bergtyp — steuert Profil, Rauheit und Zonen
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link MountainMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static MountainMesh build(MountainType type, long seed) {
        Random rnd = new Random(seed);

        // Variation ±12 %
        float hVar = 0.88f + rnd.nextFloat() * 0.24f;
        float rVar = 0.88f + rnd.nextFloat() * 0.24f;
        float h = type.height * hVar;
        float r = type.baseRadius * rVar;

        // ---- Profil aufbauen ----
        float[] ys    = new float[RINGS + 1];
        float[] radii = new float[RINGS + 1];
        buildProfile(type, h, r, ys, radii, rnd);

        // ---- Verformung ----
        Displacement disp = buildDisplacement(type, seed, h);

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,    // capBottom
                false);  // capTop — Berge haben eine Spitze, keinen Deckel

        return new MountainMesh(mesh, h, r);
    }

    // ================================================================ Profil

    private static void buildProfile(MountainType type, float h, float r,
                                     float[] ys, float[] radii, Random rnd) {
        int n = ys.length - 1;
        float tipR = r * type.tipFraction;

        switch (type.profileShape) {
            case CONE:
                // Steiler Kegel, oben leicht abgeflacht (Krater-Andeutung)
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Linearer Kegel mit leichter Einbuchtung oben
                    float lin = 1f - t;
                    float crater = (t > 0.90f) ? (t - 0.90f) / 0.10f * 0.15f : 0f;
                    radii[i] = r * Math.max(tipR / r, lin + crater);
                }
                break;

            case PLATEAU:
                // Steile Flanken, flaches Plateau ab ~70 %
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float profileR;
                    if (t < 0.15f) {
                        profileR = 1f;                                // breite Basis
                    } else if (t < 0.70f) {
                        profileR = 1f - (t - 0.15f) / 0.55f * 0.35f; // sanftes Schrumpfen
                    } else {
                        profileR = 0.65f;                             // Plateau
                    }
                    radii[i] = r * profileR;
                }
                break;

            case RIDGE:
                // Schmaler Kamm — asymmetrisch elliptisch (wir nutzen den Rotationskörper
                // und erzeugen die Asymmetrie über das Rauschen)
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Dreiecksprofil, schmale Spitze
                    float profileR;
                    if (t < 0.30f) {
                        profileR = 0.80f + t / 0.30f * 0.20f;
                    } else {
                        profileR = 1f - (t - 0.30f) / 0.70f * 0.92f;
                    }
                    radii[i] = r * Math.max(tipR / r, profileR);
                }
                break;

            case PYRAMID:
                // Extrem steile, fast lineare Verjüngung
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Leicht konkav für dramatischen Effekt
                    float concave = 1f - (float) Math.pow(t, 0.85);
                    radii[i] = r * Math.max(tipR / r, concave);
                }
                break;

            case DOME:
                // Sanfte Kuppel, Kosinus-Profil
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Kosinus-Halbwelle: breit und flach
                    float cosR = (float) Math.cos(t * Math.PI / 2.0);
                    radii[i] = r * Math.max(0.05f, cosR);
                }
                break;

            case PEAK:
            default:
                // Klassischer Alpengipfel — sinusoidal, bauchig unten, spitz oben
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Sinusoidal + leichte Konkavität oben
                    float sinR = (float) Math.cos(t * Math.PI / 2.0);
                    float concave = 1f - t * 0.12f;
                    radii[i] = r * Math.max(tipR / r, sinR * concave);
                }
                break;
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(MountainType type, long seed,
                                                  final float totalHeight) {
        final Displacement base = TerrainFactory.fractalNoise(seed, type.octaves);

        // Berge: Rauschen wächst mit Höhe — der Fuß ist glatt (Geröllfeld),
        // die obere Hälfte ist zerklüftet (Verwitterung, Frostsprengung).
        // Plateau-Berge bekommen zusätzlich gedämpftes Plateau-Rauschen.
        if (type.profileShape == MountainType.ProfileShape.PLATEAU) {
            return new Displacement() {
                @Override
                public float at(float theta, float t) {
                    float v = base.at(theta, t);
                    // Flanken stärker verbeult, Plateau-Oberseite glatt
                    float damp = (t > 0.65f) ? Math.max(0.15f, 1f - (t - 0.65f) / 0.35f * 0.85f) : t;
                    return v * damp;
                }
            };
        }

        if (type.profileShape == MountainType.ProfileShape.RIDGE) {
            // Asymmetrisches Rauschen: eine Seite steiler (simuliert Grat)
            return new Displacement() {
                @Override
                public float at(float theta, float t) {
                    float v = base.at(theta, t);
                    // theta-abhängige Asymmetrie: eine Flanke steiler
                    float asym = 1f + 0.4f * (float) Math.cos(theta);
                    float heightGrow = 0.3f + t * 0.7f;
                    return v * heightGrow * asym;
                }
            };
        }

        // Standard: Rauschen wächst mit Höhe
        return new Displacement() {
            @Override
            public float at(float theta, float t) {
                float v = base.at(theta, t);
                // Fuß (t=0): 30% Rauschen, Gipfel (t=1): 100%
                float heightGrow = 0.30f + t * 0.70f;
                return v * heightGrow;
            }
        };
    }
}
