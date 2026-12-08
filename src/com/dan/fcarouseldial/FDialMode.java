package com.dan.fcarouseldial;

/**
 * Bauform des Zifferblatts in {@link FCarouselDial}.
 *
 * <p>Bestimmt, wie die Einträge auf der Scheibe verteilt werden und wo die
 * aktive Position sitzt.</p>
 *
 * @author com.dan
 */
public enum FDialMode {

    /**
     * Volle Rundskala: die Einträge verteilen sich über 360°, die Scheibe läuft
     * endlos um. Die aktive Position steht oben (12&nbsp;Uhr).
     */
    ROTARY("Rundskala", 360.0, true),

    /**
     * Segmentskala wie bei einem Messgerät: die Einträge liegen auf einem
     * 260°-Bogen mit Anschlag an beiden Enden.
     */
    GAUGE("Segmentskala", 260.0, false),

    /**
     * Aufgerollte Bandskala: nur ein schmaler Ausschnitt des Umfangs ist
     * sichtbar, die Einträge laufen wie auf einer Trommel vorbei.
     */
    DRUM("Trommel", 150.0, true);

    private final String  label;
    private final double  sweepDegrees;
    private final boolean endless;

    FDialMode(String label, double sweepDegrees, boolean endless) {
        this.label = label;
        this.sweepDegrees = sweepDegrees;
        this.endless = endless;
    }

    /** Kurzbezeichnung für Anzeigen. */
    public String getLabel() { return label; }

    /** Winkelbereich, über den die Einträge verteilt werden (Grad). */
    public double getSweepDegrees() { return sweepDegrees; }

    /** Winkelbereich in Radiant. */
    public double getSweep() { return Math.toRadians(sweepDegrees); }

    /** {@code true}, wenn die Scheibe endlos umläuft (kein Anschlag). */
    public boolean isEndless() { return endless; }

    @Override
    public String toString() { return label; }
}
