package com.dan.flegendstyler;

import java.awt.Dimension;

/** Preset-Styler nach dem Model/Enum/Styler-Trennungsmuster der Bibliothek. */
public final class FLegendStylerStyler {

    public Dimension preferredSize = new Dimension(420, 260);

    public void apply(FLegendStyler s) {
        s.setPreferredSize(preferredSize);
        s.revalidate();
        s.repaint();
    }

    /** Standardgröße für ein eingebettetes Panel. */
    public static FLegendStylerStyler laboratoryDark() {
        return new FLegendStylerStyler();
    }

    /** Kompakte Variante für schmale Seitenleisten. */
    public static FLegendStylerStyler compact() {
        FLegendStylerStyler s = new FLegendStylerStyler();
        s.preferredSize = new Dimension(320, 220);
        return s;
    }
}
