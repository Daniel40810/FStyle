package com.dan.rayphong.forest;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.water.GerstnerWave;

/**
 * <b>WindField</b> — räumlich-zeitliches Windfeld für Baum-Animationen.
 *
 * <p>Intern wird dasselbe Spektral-Rezept wie {@link GerstnerWave} verwendet:
 * Mehrere überlagerte Wellenzüge mit unterschiedlicher Richtung, Wellenlänge und
 * Geschwindigkeit ergeben ein Feld, das sich nie exakt wiederholt. Anders als bei
 * Wasser werden hier nur die <em>horizontalen</em> XZ-Verschiebungen ausgewertet —
 * Bäume biegen sich seitwärts, nicht vertikal.</p>
 *
 * <p>Zusätzlich moduliert eine langsame Böen-Frequenz die Gesamtamplitude, damit
 * der Wind schubweise anschwillt und nachlässt statt gleichmäßig zu blasen.</p>
 *
 * <p>Typische Verwendung durch {@link ForestAnimator}:
 * <pre>
 *     Vec3 disp = wind.displacement(tree.position.x, tree.position.z, timeSeconds);
 *     // disp.x und disp.z geben den Versatz an der Baumwurzel;
 *     // ForestAnimator skaliert ihn pro Vertex mit dem Windgewicht.
 * </pre>
 * </p>
 *
 * @author com.dan
 */
public final class WindField {

    /** Globale Windstärke — 0 = Windstille, 1 = starke Brise. */
    public float strength;

    // ---- Interne Wellenzüge (aus GerstnerWave.spectrum erzeugt) -----------
    private final GerstnerWave[] waves;

    // ---- Böen-Parameter ---------------------------------------------------
    /** Kreisfrequenz der Böen (langsam, ≈ 0.15–0.4 rad/s). */
    private final float gustFreq;
    /** Phasenversatz der Böen (baumindividuell über den Aufrufer addierbar). */
    private final float gustPhase;

    // -----------------------------------------------------------------------

    /**
     * Erzeugt ein Windfeld.
     *
     * @param windDirectionDeg Hauptwindrichtung in Grad (0 = entlang +Z, 90 = entlang +X)
     * @param strength         Globale Stärke; typische Werte: 0.3 (leicht), 0.7 (stark)
     * @param seed             Zufallssaat — gleicher Seed ergibt immer dasselbe Windmuster
     */
    public WindField(float windDirectionDeg, float strength, long seed) {
        this.strength = strength;

        // 4 Wellenzüge: langer Hauptzug + 3 kürzere, variierte Züge — reicht für
        // ein organisches, nie exakt periodisches Windmuster auf Waldebene.
        this.waves = GerstnerWave.spectrum(
                4,          // count
                0.25f,      // amplitude (skaliert später mit strength)
                6.0f,       // wavelength (Meter)
                0.3f,       // choppiness (niedrig: kein Überschlagen)
                0.8f,       // speed
                windDirectionDeg,
                35f,        // spreadDeg: Fächer von ±35° um Hauptrichtung
                seed
        );

        // Böen — eigene, sehr niedrige Frequenz
        java.util.Random rnd = new java.util.Random(seed ^ 0xFACEL);
        this.gustFreq  = 0.15f + rnd.nextFloat() * 0.20f;   // 0.15..0.35 rad/s
        this.gustPhase = rnd.nextFloat() * (float) (Math.PI * 2);
    }

    // -----------------------------------------------------------------------

    /**
     * Gibt den horizontalen Windversatz am Boden-Punkt {@code (rootX, rootZ)}
     * zum Zeitpunkt {@code t} (Sekunden) zurück.
     *
     * <p>Der zurückgegebene Vektor liegt in der XZ-Ebene ({@code y == 0}).
     * {@link ForestAnimator} multipliziert ihn pro Vertex mit dem Windgewicht
     * (0 an der Wurzel, 1 an der Kronspitze).</p>
     *
     * @param rootX   Weltkoordinate X des Baum-Fußpunkts
     * @param rootZ   Weltkoordinate Z des Baum-Fußpunkts
     * @param t       Zeitpunkt in Sekunden
     * @return        XZ-Versatz-Vektor (y immer 0)
     */
    public Vec3 displacement(float rootX, float rootZ, float t) {
        float dx = 0f;
        float dz = 0f;

        for (GerstnerWave w : waves) {
            // Räumlich-zeitliche Phase des Wellenzugs an dieser Position
            float phi = w.k * (w.dirX * rootX + w.dirZ * rootZ) - w.omega * t + w.phase;
            // Nur horizontale Komponente: sin (nicht cos wie beim vollen Gerstner-Ansatz)
            // — gibt weichere Schwingung ohne Spitzen, passend für Baumgeäst.
            float s = (float) Math.sin(phi);
            dx += w.amplitude * w.dirX * s;
            dz += w.amplitude * w.dirZ * s;
        }

        // Böen-Modulation: 0.5 … 1.0 — der Wind lässt nie ganz nach
        float gust = 0.5f + 0.5f * (float) Math.sin(gustFreq * t + gustPhase);

        float scale = strength * gust;
        return new Vec3(dx * scale, 0f, dz * scale);
    }

    /**
     * Wie {@link #displacement(float, float, float)}, aber mit zusätzlichem
     * individuellem Phasenversatz {@code extraPhase}. Damit schaukelt jeder Baum
     * im Wald leicht unterschiedlich, obwohl alle dasselbe WindField nutzen.
     */
    public Vec3 displacement(float rootX, float rootZ, float t, float extraPhase) {
        // Verschobene Zeit: äquivalent zu einem festen Phasenversatz über alle Züge
        return displacement(rootX + extraPhase * 0.4f, rootZ + extraPhase * 0.3f, t);
    }
}
