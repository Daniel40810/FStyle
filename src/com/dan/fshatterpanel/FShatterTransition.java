package com.dan.fshatterpanel;

/**
 * Art des Uebergangs zwischen zwei Inhalten in {@link FShatterPanel}.
 *
 * @author com.dan
 */
public enum FShatterTransition {

    /**
     * Der alte Inhalt zerspringt und fliegt mit Rotation und Gravitation weg,
     * darunter liegt bereits der neue Inhalt. Schnell und direkt.
     */
    SHATTER_OUT("Zerspringen"),

    /**
     * Der neue Inhalt setzt sich aus Scherben zusammen, die von aussen
     * hereinfliegen und mit Sprungfeder einrasten.
     */
    HEAL_IN("Heilen"),

    /**
     * Beides nacheinander: der alte Inhalt zerspringt ins Leere, danach heilt
     * der neue aus Scherben zusammen. Standard.
     */
    SHATTER_AND_HEAL("Zerspringen und heilen");

    private final String displayName;

    FShatterTransition(String displayName) {
        this.displayName = displayName;
    }

    /** Anzeigename fuer UI und Property-Sheet. */
    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
