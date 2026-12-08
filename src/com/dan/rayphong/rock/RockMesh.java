package com.dan.rayphong.rock;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.TerrainFactory.Displacement;

import java.util.Random;

/**
 * <b>RockMesh</b> — prozeduraler Fels-Mesh &uuml;ber {@link TerrainFactory#lofted}.
 *
 * <p>Erzeugt f&uuml;r jeden {@link RockType} ein passendes H&ouml;henprofil (Radien und
 * Y-Werte) und w&auml;hlt die Verformung gem&auml;&szlig; {@link RockType.NoiseStyle}:</p>
 * <ul>
 *   <li><b>SMOOTH</b> — {@code fractalNoise} direkt (runde Findlinge)</li>
 *   <li><b>FACETED</b> — {@code faceted(fractalNoise)} (kantige Bruchfl&auml;chen)</li>
 *   <li><b>LAYERED</b> — horizontale Schichtung + leichtes Rauschen (Sediment)</li>
 * </ul>
 *
 * <p>Der Seed sorgt daf&uuml;r, dass jeder Fels in einer Szene trotz gleichem Typ
 * einzigartig aussieht. Zus&auml;tzlich variiert {@link #build} H&ouml;he und Radius
 * leicht zuf&auml;llig (±15 %).</p>
 *
 * @author com.dan
 */
public final class RockMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum — 14 reicht f&uuml;r einen Fels, spart Dreiecke. */
    private static final int SLICES = 14;

    /** Vertikale Ringe — genug f&uuml;r sichtbare Verformung. */
    private static final int RINGS = 10;

    // ---------------------------------------------------------------- Felder

    /** Das fertige Fels-Mesh (Ursprung = Basis-Mittelpunkt). */
    public final Mesh mesh;

    /** H&ouml;he des Felsens in Welt-Einheiten (nach Variation). */
    public final float actualHeight;

    /** Maximaler Radius (nach Variation). */
    public final float actualRadius;

    // ---------------------------------------------------------------- Konstruktor

    private RockMesh(Mesh mesh, float actualHeight, float actualRadius) {
        this.mesh         = mesh;
        this.actualHeight = actualHeight;
        this.actualRadius = actualRadius;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt einen prozeduralen Fels-Mesh.
     *
     * @param type Felstyp — steuert Profil, Rauheit und Verformungsstil
     * @param seed Zufallssaat f&uuml;r geometrische Variation
     * @return fertiger {@link RockMesh} (Ursprung = Basis-Mitte, Y nach oben)
     */
    public static RockMesh build(RockType type, long seed) {
        Random rnd = new Random(seed);

        // Leichte Variation, damit gleiche Typen nicht identisch aussehen
        float hVar = 0.85f + rnd.nextFloat() * 0.30f;
        float rVar = 0.85f + rnd.nextFloat() * 0.30f;
        float h = type.height * hVar;
        float r = type.radius * rVar;

        // ---- Profil aufbauen: Radien und Y-Werte ----
        float[] ys    = new float[RINGS + 1];
        float[] radii = new float[RINGS + 1];

        buildProfile(type, h, r, ys, radii, rnd);

        // ---- Verformung w&auml;hlen ----
        Displacement disp = buildDisplacement(type, seed);

        // ---- Mesh erzeugen ----
        Mesh mesh = TerrainFactory.lofted(
                ys, radii, SLICES,
                type.roughness, disp,
                true,   // capBottom — Fels steht auf dem Boden
                true);  // capTop — Oberseite sichtbar

        return new RockMesh(mesh, h, r);
    }

    // ================================================================ Profil-Erzeugung

    /**
     * Baut das Rotationsprofil (ys[] und radii[]) abh&auml;ngig vom Typ.
     *
     * <p>Alle Profile beginnen bei Y=0 (Basis) und enden bei Y=h (Spitze).
     * Die Radienverteilung bestimmt die Silhouette:</p>
     * <ul>
     *   <li>BOULDER, ERRATIC, LIMESTONE — bauchig, oben verjüngt</li>
     *   <li>GRANITE_SHARD — breit in der Mitte, kantig zulaufend</li>
     *   <li>SANDSTONE — breit und flach, kaum Verjüngung</li>
     *   <li>BASALT_COLUMN — nahezu zylindrisch, leicht konisch</li>
     * </ul>
     */
    private static void buildProfile(RockType type, float h, float r,
                                     float[] ys, float[] radii, Random rnd) {
        int n = ys.length - 1;

        switch (type) {
            case BASALT_COLUMN:
                // Fast zylindrisch, leicht nach oben verjüngt
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Radius: 95% unten, verjüngt sich oben leicht
                    radii[i] = r * (1f - t * 0.15f);
                }
                // Spitze etwas schm&auml;ler
                radii[n] = r * 0.6f;
                break;

            case SANDSTONE:
                // Breit und flach, leicht trapezf&ouml;rmig
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Breite Basis, oben leicht schmaler
                    float profileT = t < 0.15f
                            ? t / 0.15f                            // Einlauf unten
                            : 1f - (t - 0.15f) * 0.2f / 0.85f;   // sanftes Verjüngen
                    radii[i] = r * Math.max(0.3f, profileT);
                }
                break;

            case GRANITE_SHARD:
                // Breiter Bauch bei 40%, kantig zulaufend oben und unten
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    float belly = 0.40f + rnd.nextFloat() * 0.10f;
                    float profileR;
                    if (t < belly) {
                        profileR = 0.4f + (t / belly) * 0.6f;     // wachsend
                    } else {
                        profileR = 1f - ((t - belly) / (1f - belly)) * 0.85f;  // schrumpfend
                    }
                    radii[i] = r * Math.max(0.08f, profileR);
                }
                break;

            default:
                // BOULDER, ERRATIC, LIMESTONE — bauchig-ellipsoidal
                for (int i = 0; i <= n; i++) {
                    float t = (float) i / n;
                    ys[i] = h * t;
                    // Ellipsoidale Silhouette: sin-basiert
                    float sinT = (float) Math.sin(t * Math.PI);
                    // Unten etwas breiter als oben f&uuml;r Stabilit&auml;t
                    float bias = 1f - t * 0.15f;
                    radii[i] = r * sinT * bias;
                    // Kleine Mindest-Radien an den Enden, damit Deckel entstehen
                    if (i == 0) radii[i] = r * 0.35f;
                    if (i == n) radii[i] = r * 0.10f;
                }
                break;
        }
    }

    // ================================================================ Verformung

    /**
     * Erzeugt die passende {@link Displacement} f&uuml;r den gegebenen Typ.
     */
    private static Displacement buildDisplacement(RockType type, long seed) {
        Displacement base = TerrainFactory.fractalNoise(seed, type.octaves);

        switch (type.noiseStyle) {
            case FACETED:
                return TerrainFactory.faceted(base, 4);

            case LAYERED:
                // Horizontale Schichtlinien: Rauschen haupts&auml;chlich in t-Richtung,
                // &uuml;berlagert mit leichtem radialen Rauschen
                final Displacement radial = base;
                return new Displacement() {
                    @Override
                    public float at(float theta, float t) {
                        // Schichtung: sin-basierte Stufen in t
                        float layers = (float) Math.sin(t * 18f) * 0.5f
                                     + (float) Math.sin(t * 7f + 1.3f) * 0.3f;
                        // Leichtes radiales Rauschen dazu
                        float rad = radial.at(theta, t) * 0.4f;
                        return layers * 0.6f + rad;
                    }
                };

            case SMOOTH:
            default:
                return base;
        }
    }
}
