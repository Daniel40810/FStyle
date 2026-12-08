package com.dan.fliquidtabs;

/**
 * Lage der Tab-Leiste relativ zum Inhalt.
 *
 * @author com.dan
 */
public enum FTabPlacement {

    /** Leiste über dem Inhalt; die Akzentkante sitzt unten. */
    TOP("Oben"),

    /** Leiste unter dem Inhalt; die Akzentkante sitzt oben. */
    BOTTOM("Unten");

    private final String label;

    FTabPlacement(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    @Override
    public String toString() { return label; }
}
