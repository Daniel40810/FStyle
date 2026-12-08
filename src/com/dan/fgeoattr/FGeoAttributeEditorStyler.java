package com.dan.fgeoattr;

import java.awt.Dimension;

/** Preset-Styler nach dem Model/Enum/Styler-Trennungsmuster der Bibliothek. */
public final class FGeoAttributeEditorStyler {

    public Dimension preferredSize = new Dimension(420, 380);
    public boolean showColorSection = true;
    public boolean readOnly = false;

    public void apply(FGeoAttributeEditor editor) {
        editor.setPreferredSize(preferredSize);
        editor.setShowColorSection(showColorSection);
        editor.setReadOnly(readOnly);
        editor.revalidate();
        editor.repaint();
    }

    /** Standard: eingebettetes Panel mit Farbsektion. */
    public static FGeoAttributeEditorStyler laboratoryDark() {
        return new FGeoAttributeEditorStyler();
    }

    /** Kompakt für schmale Seitenleisten / Karten-Popups. */
    public static FGeoAttributeEditorStyler compact() {
        FGeoAttributeEditorStyler s = new FGeoAttributeEditorStyler();
        s.preferredSize = new Dimension(340, 300);
        return s;
    }

    /** Nur-Lesen-Inspektor: keine Editoren, keine Farbzuordnung. */
    public static FGeoAttributeEditorStyler inspector() {
        FGeoAttributeEditorStyler s = new FGeoAttributeEditorStyler();
        s.readOnly = true;
        s.showColorSection = false;
        return s;
    }
}
