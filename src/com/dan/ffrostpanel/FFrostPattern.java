package com.dan.ffrostpanel;

/**
 * Wuchsform der Eiskristalle.
 *
 * <p>Alle Formen entstehen aus demselben Verfahren &mdash; diffusionsbegrenzte
 * Anlagerung (DLA): ein Teilchen taumelt zufällig durch die Fläche, bis es an
 * bestehendes Eis stößt, und friert dort fest. Was die Formen unterscheidet,
 * sind drei Zahlen: wie stark das Taumeln nach außen gezogen wird
 * ({@link #getDrift() drift}), wie sicher ein Teilchen beim ersten Kontakt
 * hängen bleibt ({@link #getStickiness() stickiness}) und wie weit es pro
 * Schritt springt.</p>
 *
 * <p>Der Zusammenhang ist der aus der Natur: hohe Klebrigkeit lässt zerklüftete
 * Farne wachsen, weil das erste Teilchen an einer Spitze hängen bleibt und die
 * Spitze weiter vorwächst; niedrige Klebrigkeit lässt Teilchen in die Buchten
 * wandern und erzeugt kompakte, geschlossene Blüten.</p>
 *
 * @author com.dan
 */
public enum FFrostPattern {

    /** Verästelte Dendriten &mdash; das klassische Fensterblumen-Geflecht. */
    DENDRITE("Dendriten", 0.25, 0.95, 1.0, 1.0),

    /** Federn &mdash; feine, stark nach außen gezogene Farnwedel. */
    FERN("Farne", 0.62, 1.00, 1.15, 0.85),

    /** Nadeln &mdash; lange, gerade Spieße mit wenigen Abzweigungen. */
    NEEDLE("Nadeln", 0.85, 1.00, 1.60, 0.75),

    /** Blüten &mdash; kompakte, dichte Rosetten ohne lange Arme. */
    BLOOM("Blüten", 0.10, 0.45, 0.85, 1.35),

    /** Raureif &mdash; kurze, dichte Körnung, kaum Struktur. */
    RIME("Raureif", 0.05, 0.30, 0.70, 1.60);

    private final String displayName;
    private final double drift;
    private final double stickiness;
    private final double stepLength;
    private final double widthFactor;

    FFrostPattern(String displayName, double drift, double stickiness,
                  double stepLength, double widthFactor) {
        this.displayName = displayName;
        this.drift       = drift;
        this.stickiness  = stickiness;
        this.stepLength  = stepLength;
        this.widthFactor = widthFactor;
    }

    /** Wie stark das Taumeln nach außen gezogen wird, 0..1. */
    public double getDrift() { return drift; }

    /** Anlagerungswahrscheinlichkeit beim ersten Kontakt, 0..1. */
    public double getStickiness() { return stickiness; }

    /** Schrittweite eines Teilchens in Gitterzellen. */
    public double getStepLength() { return stepLength; }

    /** Strichbreite der gezeichneten Kristalläste relativ zur Grundbreite. */
    public double getWidthFactor() { return widthFactor; }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
