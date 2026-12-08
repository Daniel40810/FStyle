package com.dan.fprogressbar;

import java.awt.Color;

/**
 * Feste Farb-Presets fuer {@link FProgressBar}. Jeder Wert liefert eine
 * Liquid-Ober- und -Unterfarbe im ReagenzglasBar-Stil (Laboratory Dark Look).
 */
public enum FProgressVariant {

    /** Tuerkis -&gt; Weinrot (Standard). */
    PRIMARY(new Color(0x00, 0xB5, 0xAD), new Color(0x8B, 0x00, 0x24)),
    /** Toxisch-Gruen fuer Erfolgs-/Abschluss-Zustaende. */
    SUCCESS(new Color(0x00, 0xCC, 0x66), new Color(0x00, 0x44, 0x22)),
    /** Warn-/Fehler-Rot. */
    DANGER (new Color(0xFF, 0x4D, 0x3D), new Color(0x66, 0x00, 0x12));

    private final Color top;
    private final Color bottom;

    FProgressVariant(Color top, Color bottom) {
        this.top = top;
        this.bottom = bottom;
    }

    /** Liquid-Oberflaechenfarbe (fuehrende Kante / rechts). */
    public Color getTop() {
        return top;
    }

    /** Liquid-Bodenfarbe (links / Tiefe). */
    public Color getBottom() {
        return bottom;
    }
}
