package com.dan.fgeofilter;

import java.awt.Color;

/**
 * Kapselt ein wiederverwendbares Aussehens-Preset für {@link FGeoFilterPanel}
 * in einem Aufruf. Mutiert keine Modelle, startet keine Timer.
 */
public final class FGeoFilterPanelStyler {

    public Color liquidColorTop = new Color(0x00, 0xB5, 0xAD);
    public Color liquidColorBottom = new Color(0x8B, 0x00, 0x24);
    public Color glassBody = new Color(180, 220, 255, 30);
    public Color glassRim = new Color(140, 200, 255, 150);
    public Color glassHighlight = new Color(255, 255, 255, 40);
    public Color canvasGridColor = new Color(255, 255, 255, 24);
    public Color canvasBackground = new Color(0x0E, 0x11, 0x19);
    public int arc = 16;
    public float rimStrokeWidth = 1.6f;

    public FGeoFilterPanelStyler() {
    }

    public void apply(FGeoFilterPanel panel) {
        panel.setLiquidColorTop(liquidColorTop);
        panel.setLiquidColorBottom(liquidColorBottom);
        panel.setGlassBody(glassBody);
        panel.setGlassRim(glassRim);
        panel.setGlassHighlight(glassHighlight);
        panel.setCanvasGridColor(canvasGridColor);
        panel.setCanvasBackground(canvasBackground);
        panel.setArc(arc);
        panel.setRimStrokeWidth(rimStrokeWidth);
    }

    /** Türkis/Weinrot-Standard (Laboratory Dark). */
    public static FGeoFilterPanelStyler standard() {
        return new FGeoFilterPanelStyler();
    }

    /** Etwas kompakteres Erscheinungsbild (dünnerer Rand, kleinerer Radius). */
    public static FGeoFilterPanelStyler compact() {
        FGeoFilterPanelStyler s = new FGeoFilterPanelStyler();
        s.arc = 10;
        s.rimStrokeWidth = 1.2f;
        return s;
    }
}
