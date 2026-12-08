package com.dan.rayphong.island;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>IslandMesh</b> — prozedurale schwebende Insel &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Der Meshaufbau ist wortw&ouml;rtlich der eines {@link
 * com.dan.rayphong.crystal.CrystalMesh} — ein Ringstapel mit verformtem
 * Mantel — nur mit umgekehrtem Vorzeichen: das lokale {@code y = 0} liegt
 * an der <em>Deckfl&auml;che</em> (dort steht man), der Ring bei {@code y =
 * -height} bildet die Wurzelspitze. {@link #buildProfile} erzeugt dabei
 * bewusst keinen monoton schrumpfenden Radius wie bei einem Kristall,
 * sondern eine Ausbauchung kurz unter dem Plateau ({@link
 * IslandType#bulgeFactor}) — genau der &Uuml;berhang, an dem man eine
 * schwebende Insel auf den ersten Blick erkennt.</p>
 *
 * @author com.dan
 */
public final class IslandMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum. */
    private static final int SLICES = 20;

    /** Vertikale Ringe. */
    private static final int RINGS = 16;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Insel-Mesh (Ursprung = Mittelpunkt der Deckfl&auml;che, y=0 oben). */
    public final Mesh mesh;

    /** H&ouml;he des h&auml;ngenden K&ouml;rpers in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Radius der Deckfl&auml;che (nach Variation). */
    public final float actualTopRadius;

    /** Maximaler Radius inklusive Ausbauchung (nach Variation) — f&uuml;r Platzierungsabstand. */
    public final float actualBulgeRadius;

    // ---------------------------------------------------------------- Konstruktor

    private IslandMesh(Mesh mesh, float actualHeight, float actualTopRadius, float actualBulgeRadius) {
        this.mesh              = mesh;
        this.actualHeight      = actualHeight;
        this.actualTopRadius   = actualTopRadius;
        this.actualBulgeRadius = actualBulgeRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt eine prozedurale schwebende Insel.
     *
     * @param type Formationstyp — steuert Profil, Ausbauchung und Wurzelform
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link IslandMesh} (Ursprung = Deckfl&auml;chen-Mitte, y=0 oben, Wurzel nach unten)
     */
    public static IslandMesh build(IslandType type, long seed) {
        Random rnd = new Random(seed);

        // Variation ±12 %
        float hVar = 0.88f + rnd.nextFloat() * 0.24f;
        float rVar = 0.88f + rnd.nextFloat() * 0.24f;
        float h = type.height * hVar;
        float r = type.topRadius * rVar;

        // ---- Profil aufbauen (y=0 oben an der Deckfl&auml;che, -h an der Wurzelspitze) ----
        float[] ys    = new float[RINGS + 1];
        float[] radii = new float[RINGS + 1];
        buildProfile(type, h, r, ys, radii);

        // ---- Verformung (Facetten + optionale Wurzelfinger) ----
        Displacement disp = buildDisplacement(type, seed);

        // ---- Mesh erzeugen ----
        // capBottom immer geschlossen: selbst eine spitz zulaufende Wurzel hat noch
        // einen Restradius > 0 (siehe tipFraction) — ohne Deckel bliebe dort ein
        // kleines, aber sichtbares Loch, sobald man von unten an die Insel heranfliegt.
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,    // capBottom — Wurzelspitze immer geschlossen
                true);   // capTop — die begehbare Grasdecke ist immer geschlossen

        float bulgeRadius = r * type.bulgeFactor;
        return new IslandMesh(mesh, h, r, bulgeRadius);
    }

    // ================================================================ Profil

    /**
     * Radiusprofil von der Wurzelspitze ({@code t=0}) zur Deckfl&auml;che
     * ({@code t=1}): erst eine Verj&uuml;ngung mit {@link IslandType#taperPower}
     * bis zur Ausbauchung bei {@link IslandType#bulgeHeightT}, danach ein
     * sanftes Zur&uuml;ckziehen auf {@link IslandType#topRadius} — die
     * Deckfl&auml;che ist immer schmaler als der &Uuml;berhang darunter.
     */
    private static void buildProfile(IslandType type, float h, float r,
                                      float[] ys, float[] radii) {
        int n = ys.length - 1;
        float bulgeT = clamp01(type.bulgeHeightT);

        for (int i = 0; i <= n; i++) {
            float t = (float) i / n;
            ys[i] = -h + h * t;

            float profileFrac;
            if (t >= bulgeT) {
                float k = (bulgeT < 0.999f) ? (t - bulgeT) / (1f - bulgeT) : 1f;
                float ease = smoothstep(0f, 1f, k);
                profileFrac = lerp(type.bulgeFactor, 1f, ease);
            } else {
                float k = (bulgeT > 1e-4f) ? t / bulgeT : 1f;
                float taper = (float) Math.pow(Math.max(0f, k), type.taperPower);
                profileFrac = lerp(type.tipFraction, type.bulgeFactor, taper);
            }
            radii[i] = r * profileFrac;
        }
    }

    // ================================================================ Verformung

    private static Displacement buildDisplacement(final IslandType type, long seed) {
        final Displacement facetedBase =
                TerrainFactory.faceted(TerrainFactory.fractalNoise(seed, type.octaves), type.facetLevels);
        final int lobes = type.lobeCount;

        if (lobes <= 0) {
            // Glatter Einzelk&ouml;rper — nur an der Deckfl&auml;che ged&auml;mpft, damit das
            // Plateau eben bleibt und nicht in die begehbare Grasfl&auml;che hineinbeult.
            return new Displacement() {
                @Override
                public float at(float theta, float t) {
                    float v = facetedBase.at(theta, t);
                    float topDamp = 1f - smoothstep(0.80f, 1f, t) * 0.90f;
                    return v * topDamp;
                }
            };
        }

        // Wurzelfinger — winkelabh&auml;ngiges Lappenmuster, st&auml;rker nahe der Spitze
        // (t klein), zur Deckfl&auml;che hin auf nahe Null ged&auml;mpft.
        return new Displacement() {
            @Override
            public float at(float theta, float t) {
                float v = facetedBase.at(theta, t);
                float lobePattern = 0.35f + 0.65f * (float) Math.abs(Math.cos(theta * lobes + t * 1.3f));
                float rootWeight = 1f - smoothstep(0.55f, 0.95f, t);
                float topDamp = 1f - smoothstep(0.80f, 1f, t) * 0.90f;
                return v * (0.5f + lobePattern * rootWeight) * topDamp;
            }
        };
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static float smoothstep(float edge0, float edge1, float x) {
        float t = clamp01((x - edge0) / (edge1 - edge0 + 1e-6f));
        return t * t * (3f - 2f * t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
