package com.dan.fslimemold;

/**
 * Rolle eines Knotens im Physarum-Feld.
 *
 * <p>Die Rolle bestimmt, wie stark der Knoten Lockstoff abgibt, wie groß er
 * gezeichnet wird und ob von ihm Agenten starten. Ein {@link #INERT}-Knoten ist
 * reine Beschriftung: er zieht nichts an und erzeugt nichts.</p>
 *
 * @author com.dan
 */
public enum FSlimeNodeType {

    /** Nahrungsquelle &mdash; starker Lockstoff, Agenten starten hier. */
    FOOD("Nahrungsquelle", 1.00, 1.00, true),

    /** Knotenpunkt &mdash; sehr starker Lockstoff, groß gezeichnet. */
    HUB("Knotenpunkt", 1.45, 1.60, true),

    /** Außenposten &mdash; schwacher Lockstoff am Rand des Feldes. */
    OUTPOST("Außenposten", 0.75, 0.55, true),

    /** Passiv &mdash; nur Markierung, ohne Lockstoff und ohne Agenten. */
    INERT("Passiv", 0.60, 0.00, false);

    private final String  displayName;
    private final double  sizeFactor;
    private final double  attractionFactor;
    private final boolean spawning;

    FSlimeNodeType(String displayName, double sizeFactor,
                   double attractionFactor, boolean spawning) {
        this.displayName      = displayName;
        this.sizeFactor       = sizeFactor;
        this.attractionFactor = attractionFactor;
        this.spawning         = spawning;
    }

    /** Größe relativ zum eingestellten Knotenradius. */
    public double getSizeFactor() { return sizeFactor; }

    /** Stärke des abgegebenen Lockstoffs relativ zur Grundanziehung. */
    public double getAttractionFactor() { return attractionFactor; }

    /** {@code true}, wenn von diesem Knoten Agenten ausgehen. */
    public boolean isSpawning() { return spawning; }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
