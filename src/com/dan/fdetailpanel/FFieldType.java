package com.dan.fdetailpanel;

/**
 * Typ eines Detail-Feldes. Steuert Renderer und Inline-Editor im {@link FDetailPanel}.
 */
public enum FFieldType {
    /** Freitext — JTextField-Inline-Editor. */
    STRING("Text"),
    /** Zahl — Inline-Editor mit Zahlen-Parsing (Long/Double). */
    NUMBER("Zahl"),
    /** java.awt.Color — Live-Swatch mit Puls, Hex-Inline-Editor (#RRGGBB). */
    COLOR("Farbe"),
    /** java.time.LocalDate — ISO-Inline-Editor (yyyy-MM-dd). */
    DATE("Datum"),
    /** Boolean — Klick toggelt direkt (animierter Glas-Toggle). */
    BOOLEAN("Schalter"),
    /** Enum-Wert — Klick rotiert durch die Konstanten. */
    ENUM("Auswahl"),
    /** java.util.List&lt;String&gt; — Tag-Chips, Inline-Editor kommagetrennt. */
    LIST("Liste"),
    /** Beliebiger Wert, Darstellung über den Converter, nicht editierbar per Default. */
    CUSTOM("Frei");

    private final String label;

    FFieldType(String label) {
        this.label = label;
    }

    /** Deutscher Anzeigename (Tooltips, Property-Sheet). */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
