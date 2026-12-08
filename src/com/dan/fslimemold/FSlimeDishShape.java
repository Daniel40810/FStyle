package com.dan.fslimemold;

/**
 * Form des Substrats, auf dem die Kultur wächst.
 *
 * <p>Die Form begrenzt die Agenten physisch: an der Wand werden sie reflektiert.
 * {@link #CIRCLE} sieht aus wie eine echte Petrischale mit Glasrand,
 * {@link #RECTANGLE} eignet sich für Karten und Diagrammflächen.</p>
 *
 * @author com.dan
 */
public enum FSlimeDishShape {

    /** Runde Petrischale mit Glasrand. */
    CIRCLE("Petrischale"),

    /** Rechteckige Platte mit abgerundeten Ecken. */
    RECTANGLE("Platte");

    private final String displayName;

    FSlimeDishShape(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
