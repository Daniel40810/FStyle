package com.dan.fliquidtabs;

/**
 * Verhalten, wenn die Tabs breiter sind als die Leiste.
 *
 * @author com.dan
 */
public enum FTabOverflow {

    /**
     * Die Leiste wird scrollbar (Mausrad / automatisch zum gewählten Tab) und
     * blendet rechts ein Chevron ein, das eine Liste aller Tabs öffnet.
     */
    CHEVRON("Chevron + Scrollen"),

    /** Alle Tabs werden gleichmäßig gestaucht, bis sie passen. */
    SHRINK("Stauchen");

    private final String label;

    FTabOverflow(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    @Override
    public String toString() { return label; }
}
