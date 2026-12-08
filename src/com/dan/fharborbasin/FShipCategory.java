package com.dan.fharborbasin;

import java.awt.Color;

/**
 * Kategorie eines Schiffs im {@link FHarborBasin} — bestimmt die Rumpffarbe und die
 * Legenden-Beschriftung. In der Dashboard-Lesart entspricht eine Kategorie einer
 * Datenquelle bzw. einem Pipeline-Typ.
 *
 * <p>Farbwelt im F-Stil (Laboratory Dark): Türkis-Akzent als Leitfarbe, Weinrot als
 * Gegenpol, dazwischen kühle Blau-/Grüntöne mit ausreichendem Abstand zueinander.</p>
 */
public enum FShipCategory {

    /** Massengut / Rohdaten-Ingest. */
    BULK("Bulk", new Color(0x00, 0xB5, 0xAD), new Color(0x00, 0x6E, 0x69)),
    /** Container / strukturierte Batches. */
    CONTAINER("Container", new Color(0x2E, 0x86, 0xF0), new Color(0x14, 0x45, 0x86)),
    /** Tanker / Streaming-Volumen. */
    TANKER("Tanker", new Color(0x8B, 0x00, 0x24), new Color(0x4D, 0x00, 0x14)),
    /** Kühlgut / zeitkritische Daten. */
    REEFER("Reefer", new Color(0x35, 0xC7, 0x8A), new Color(0x18, 0x74, 0x4E)),
    /** Stückgut / Sonderlieferungen. */
    GENERAL("Stückgut", new Color(0xE0, 0x9B, 0x2E), new Color(0x82, 0x55, 0x10)),
    /** Schlepper / Service-Jobs. */
    TUG("Schlepper", new Color(0x9C, 0x7B, 0xE8), new Color(0x51, 0x3B, 0x86));

    private final String label;
    private final Color hullColor;
    private final Color hullShadeColor;

    FShipCategory(String label, Color hullColor, Color hullShadeColor) {
        this.label = label;
        this.hullColor = hullColor;
        this.hullShadeColor = hullShadeColor;
    }

    /** Anzeigename für Legende und Tooltip. */
    public String getLabel() {
        return label;
    }

    /** Grundfarbe des Rumpfs über der Wasserlinie. */
    public Color getHullColor() {
        return hullColor;
    }

    /** Dunklerer Ton für Unterwasserschiff, Legenden-Rahmen und Kai-Markierung. */
    public Color getHullShadeColor() {
        return hullShadeColor;
    }

    @Override
    public String toString() {
        return label;
    }
}
