package com.dan.fparticlegauge;

/**
 * Bogenform des {@link FParticleGauge}.
 *
 * <p>Winkel in <b>Bildschirm-Konvention</b>: 0° zeigt nach rechts, positive
 * Werte laufen im Uhrzeigersinn (weil die y-Achse nach unten zeigt). 135° ist
 * damit unten links, 45° unten rechts.</p>
 *
 * @author com.dan
 */
public enum FGaugeShape {

    /** Geschlossener Ring &mdash; die Partikel zirkulieren endlos. */
    FULL_CIRCLE("Vollkreis", -90.0, 360.0),

    /** Weit geöffneter Bogen, kleine Lücke unten. */
    ARC_300("Bogen 300°", 120.0, 300.0),

    /** Klassischer Tacho-Bogen. */
    ARC_270("Bogen 270°", 135.0, 270.0),

    /** Kompakter Bogen mit breiter Basis. */
    ARC_240("Bogen 240°", 150.0, 240.0),

    /** Halbkreis &mdash; flach, für Kopfzeilen und Dashboards. */
    ARC_180("Halbkreis", 180.0, 180.0);

    private final String label;

    /** Startwinkel in Grad (Bildschirm-Konvention). */
    public final double startDeg;

    /** Überstrichener Winkel in Grad, im Uhrzeigersinn. */
    public final double sweepDeg;

    FGaugeShape(String label, double startDeg, double sweepDeg) {
        this.label = label;
        this.startDeg = startDeg;
        this.sweepDeg = sweepDeg;
    }

    public String getLabel() { return label; }

    public double startRad() { return Math.toRadians(startDeg); }

    public double sweepRad() { return Math.toRadians(sweepDeg); }

    /** {@code true}, wenn Anfang und Ende zusammenfallen. */
    public boolean isClosed() { return this == FULL_CIRCLE; }

    /**
     * {@code true}, wenn die Öffnung unten liegt &mdash; dann ist unterhalb der
     * Mitte Platz für die Einheit bzw. zusätzliche Beschriftung.
     */
    public boolean hasBottomGap() {
        return this == ARC_300 || this == ARC_270 || this == ARC_240;
    }

    @Override
    public String toString() { return label; }
}
