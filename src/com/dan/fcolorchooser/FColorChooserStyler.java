package com.dan.fcolorchooser;

/**
 * FColorChooserStyler — wiederverwendbare Aussehens-Presets für
 * {@link FColorChooser}. Setzt nur Geometrie-/Flag-Properties;
 * mutiert kein Model und startet keine Timer.
 *
 * @author com.dan
 */
public final class FColorChooserStyler {

    public int          columns        = 6;
    public int          swatchSize     = 34;
    public int          swatchGap      = 8;
    public int          swatchArc      = 10;
    public FSwatchShape shape          = FSwatchShape.ROUNDED;
    public boolean      previewVisible = true;
    public int          previewHeight  = 40;
    public boolean      themeBound     = false;

    public FColorChooserStyler() { }

    public void apply(FColorChooser c) {
        c.setColumns(columns);
        c.setSwatchSize(swatchSize);
        c.setSwatchGap(swatchGap);
        c.setSwatchArc(swatchArc);
        c.setSwatchShape(shape);
        c.setPreviewVisible(previewVisible);
        c.setPreviewHeight(previewHeight);
        c.setThemeBound(themeBound);
    }

    // ---- Presets ----

    /** Kompaktes Grid für Toolbars/Popups: 8 Spalten, kleine runde Swatches, ohne Preview. */
    public static FColorChooserStyler compact() {
        FColorChooserStyler s = new FColorChooserStyler();
        s.columns = 8;
        s.swatchSize = 22;
        s.swatchGap = 5;
        s.shape = FSwatchShape.CIRCLE;
        s.previewVisible = false;
        return s;
    }

    /** Großes Studio-Grid mit Preview (Default für ColorPaletteStudio). */
    public static FColorChooserStyler studio() {
        FColorChooserStyler s = new FColorChooserStyler();
        s.columns = 6;
        s.swatchSize = 40;
        s.swatchGap = 10;
        s.swatchArc = 12;
        s.previewHeight = 46;
        return s;
    }

    /** Theme-gebundene Variante: folgt FTheme-Preset-Wechseln live. */
    public static FColorChooserStyler themed() {
        FColorChooserStyler s = studio();
        s.themeBound = true;
        return s;
    }
}
