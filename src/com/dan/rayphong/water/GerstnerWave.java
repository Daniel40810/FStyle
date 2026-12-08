package com.dan.rayphong.water;

import java.io.Serializable;
import java.util.Random;

/**
 * <b>GerstnerWave</b> &mdash; ein einzelner Wellenzug einer Gerstner-Oberfl&auml;che.
 *
 * <p>Eine Gerstner-Welle verschiebt einen Oberfl&auml;chenpunkt nicht nur vertikal,
 * sondern zieht ihn zus&auml;tzlich horizontal zum Wellenkamm hin. Dadurch entstehen
 * die typisch spitzen K&auml;mme und breiten T&auml;ler echten Seegangs statt der weichen
 * Sinus-H&uuml;gel. Erst mehrere solcher Z&uuml;ge mit unterschiedlicher Richtung,
 * Wellenl&auml;nge und Geschwindigkeit ergeben eine unregelm&auml;&szlig;ige, nie exakt
 * wiederkehrende See &mdash; siehe {@link WaterSurface}.</p>
 *
 * <p>Die Klasse ist ein reiner Parametersatz ohne eigene Auswertung: Wer eine
 * H&ouml;he oder Normale braucht, summiert &uuml;ber ein Feld solcher Z&uuml;ge
 * ({@link WaterSurface} tut genau das). Getrennt gehalten, damit auch andere
 * Komponenten &mdash; Str&ouml;mungsfelder, Fahnen, Sanddünen &mdash; dieselbe
 * Spektral-Erzeugung nutzen k&ouml;nnen, ohne eine ganze Wasserfl&auml;che zu erben.</p>
 *
 * @author com.dan
 */
public final class GerstnerWave implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Erdbeschleunigung f&uuml;r die Tiefwasser-Dispersionsrelation. */
    public static final float GRAVITY = 9.81f;

    /** Normierte Ausbreitungsrichtung in der XZ-Ebene. */
    public final float dirX;
    public final float dirZ;
    /** Vertikale Auslenkung dieses Zugs. */
    public final float amplitude;
    /** Wellenzahl {@code 2*pi/Wellenl&auml;nge}. */
    public final float k;
    /** Kreisfrequenz. */
    public final float omega;
    /** Anteil der horizontalen Verschiebung, 0..1. */
    public final float steepness;
    /** Phasenversatz in Radiant. */
    public final float phase;

    public GerstnerWave(float dirX, float dirZ, float amplitude, float k,
                        float omega, float steepness, float phase) {
        this.dirX = dirX;
        this.dirZ = dirZ;
        this.amplitude = amplitude;
        this.k = k;
        this.omega = omega;
        this.steepness = steepness;
        this.phase = phase;
    }

    /**
     * Erzeugt einen kompletten Satz Wellenz&uuml;ge nach dem &uuml;blichen Spektralrezept:
     * jeder weitere Zug ist k&uuml;rzer, flacher und schneller als der vorige, seine
     * Richtung streut um die Windrichtung.
     *
     * <p>Die Frequenz folgt der Tiefwasser-Dispersionsrelation
     * {@code omega = sqrt(g*k)} &mdash; dadurch laufen lange Wellen schneller als
     * kurze, was der See ihre charakteristische, nie synchron wirkende Bewegung
     * gibt. Gleicher {@code seed} liefert immer dieselbe See.</p>
     *
     * @param count           Anzahl Z&uuml;ge (mindestens 1)
     * @param amplitude       H&ouml;he des l&auml;ngsten Zugs
     * @param wavelength      Wellenl&auml;nge des l&auml;ngsten Zugs
     * @param choppiness      Steilheit der K&auml;mme, 0..1
     * @param speed           globaler Tempofaktor
     * @param windDirectionDeg Hauptrichtung in Grad (0 = entlang +Z, 90 = entlang +X)
     * @param spreadDeg       Streuung der Zugrichtungen um den Wind, in Grad
     * @param seed            Zufallssaat
     */
    public static GerstnerWave[] spectrum(int count, float amplitude, float wavelength,
                                          float choppiness, float speed,
                                          float windDirectionDeg, float spreadDeg, long seed) {
        int n = Math.max(1, count);
        GerstnerWave[] waves = new GerstnerWave[n];
        Random rnd = new Random(seed);

        float baseDir = (float) Math.toRadians(windDirectionDeg);
        float spreadRad = (float) Math.toRadians(spreadDeg);

        for (int i = 0; i < n; i++) {
            float fraction = i / (float) n;

            float angle = baseDir + (rnd.nextFloat() * 2f - 1f) * spreadRad;
            float dx = (float) Math.sin(angle);
            float dz = (float) Math.cos(angle);

            // Geometrische Reihe: jeder Zug rund 30 % kuerzer, dazu etwas Streuung.
            float lambda = wavelength * (float) Math.pow(0.68, i) * (0.85f + rnd.nextFloat() * 0.3f);
            lambda = Math.max(0.15f, lambda);
            float k = (float) (2 * Math.PI / lambda);

            // Amplitude proportional zur Wellenlaenge - sonst wirken kurze Zuege wie Rauschen.
            float amp = amplitude * (lambda / Math.max(1e-4f, wavelength)) * (0.75f + rnd.nextFloat() * 0.5f);

            float omega = (float) Math.sqrt(GRAVITY * k) * speed;

            // Steilheit auf alle Zuege aufteilen, damit die Summe sich nicht ueberschlaegt.
            // WICHTIG: aus der noch UNGEDAEMPFTEN Amplitude. Die Reihenfolge ist nicht
            // beliebig - wird zuerst gedaempft, faellt die Steilheit hoeher aus und die
            // gesamte Seegangsform aendert sich sichtbar.
            float steep = choppiness / (k * amp * n + 1e-4f);
            float limit = 1f / (k * Math.max(amp, 1e-4f) * n);
            if (steep > limit) {
                steep = limit;
            }
            if (steep < 0f) {
                steep = 0f;
            }

            float phase = rnd.nextFloat() * (float) (Math.PI * 2);

            // Feiner werdende Zuege sollen die Grundwelle nicht dominieren.
            amp *= (1f - 0.35f * fraction);

            waves[i] = new GerstnerWave(dx, dz, amp, k, omega, steep, phase);
        }
        return waves;
    }

    @Override
    public String toString() {
        return "GerstnerWave(dir=" + dirX + "/" + dirZ + ", a=" + amplitude
                + ", k=" + k + ", omega=" + omega + ")";
    }
}
