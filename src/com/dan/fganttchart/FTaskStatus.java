package com.dan.fganttchart;

import java.awt.Color;

/**
 * Zustand eines Gantt-Balkens. Jeder Zustand traegt sein eigenes
 * Farbpaar (Balken-Ober-/Unterkante) fuer den Glas-/Liquid-Look.
 */
public enum FTaskStatus {

    PLANNED   ("Geplant",      new Color(0x3A, 0x4A, 0x60), new Color(0x24, 0x30, 0x42)),
    ACTIVE    ("Aktiv",        new Color(0x00, 0xB5, 0xAD), new Color(0x00, 0x6E, 0x6A)),
    AT_RISK   ("Gefährdet",    new Color(0xF2, 0xA6, 0x23), new Color(0xB5, 0x6E, 0x0C)),
    DONE      ("Fertig",       new Color(0x39, 0xC6, 0x7A), new Color(0x1E, 0x7A, 0x46)),
    BLOCKED   ("Blockiert",    new Color(0xB3, 0x00, 0x1B), new Color(0x66, 0x00, 0x10)),
    MILESTONE ("Meilenstein",  new Color(0xC8, 0x9B, 0xFF), new Color(0x7A, 0x4A, 0xC8));

    private final String label;
    private final Color top;
    private final Color bottom;

    FTaskStatus(String label, Color top, Color bottom) {
        this.label = label;
        this.top = top;
        this.bottom = bottom;
    }

    public String getLabel()  { return label; }
    public Color getTop()     { return top; }
    public Color getBottom()  { return bottom; }
}
