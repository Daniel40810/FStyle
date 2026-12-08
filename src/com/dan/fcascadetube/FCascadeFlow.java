package com.dan.fcascadetube;

/**
 * Laufrichtung der Kaskade in {@link FCascadeTube}.
 *
 * <p>Bestimmt, zu welcher Seite die tieferen Ebenen aufgereiht werden und in
 * welche Richtung der Tropfen durch die Rohrleitung läuft. {@link #RIGHT_TO_LEFT}
 * ist für Oberflächen in Sprachen mit rechtsläufiger Leserichtung gedacht.</p>
 *
 * @author com.dan
 */
public enum FCascadeFlow {

    /** Wurzel links, jede weitere Ebene rechts daneben. */
    LEFT_TO_RIGHT("Links nach rechts"),

    /** Wurzel rechts, jede weitere Ebene links daneben. */
    RIGHT_TO_LEFT("Rechts nach links");

    private final String label;

    FCascadeFlow(String label) { this.label = label; }

    /** Kurzbezeichnung für Anzeigen. */
    public String getLabel() { return label; }

    /** {@code +1} für {@link #LEFT_TO_RIGHT}, {@code -1} sonst. */
    public int getSign() { return this == LEFT_TO_RIGHT ? 1 : -1; }

    @Override
    public String toString() { return label; }
}
