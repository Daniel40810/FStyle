package com.dan.fmaptiles;

import java.awt.Color;

/**
 * Styler-Preset für {@link FMapTileSelector}: setzt in einem Aufruf alle
 * Farb-/Geometrie-Properties. Mutiert kein Model, startet keinen Timer,
 * ruft selbst kein {@code repaint()} (das erledigen die Setter der Komponente).
 */
public final class FMapTileSelectorStyler {

    public int cellSize = 28;
    public int cellGap = 2;

    public Color glowColor = new Color(0x00, 0xB5, 0xAD);
    public Color selectedTop = new Color(0x00, 0xB5, 0xAD);
    public Color selectedBottom = new Color(0x8B, 0x00, 0x24);
    public Color cachedColor = new Color(0x3A, 0x6B, 0x4A);
    public Color errorColor = new Color(0xB3, 0x1B, 0x2E);
    public Color queuedColor = new Color(0x8A, 0x8A, 0x2E);
    public Color glassRim = new Color(140, 200, 255, 150);
    public Color glassBody = new Color(180, 220, 255, 40);

    public boolean showCoordLabels = true;

    public FMapTileSelectorStyler() { }

    public void apply(FMapTileSelector s) {
        s.setCellSize(cellSize);
        s.setCellGap(cellGap);
        s.setGlowColor(glowColor);
        s.setSelectedTop(selectedTop);
        s.setSelectedBottom(selectedBottom);
        s.setCachedColor(cachedColor);
        s.setErrorColor(errorColor);
        s.setQueuedColor(queuedColor);
        s.setGlassRim(glassRim);
        s.setGlassBody(glassBody);
        s.setShowCoordLabels(showCoordLabels);
    }

    /** Kompaktes Preset für Vorschau-Panels (kleine Zellen, keine Beschriftung). */
    public static FMapTileSelectorStyler compact() {
        FMapTileSelectorStyler s = new FMapTileSelectorStyler();
        s.cellSize = 18;
        s.cellGap = 1;
        s.showCoordLabels = false;
        return s;
    }

    /** Weinrot-Akzent statt Türkis für die Auswahl (z. B. "Achtung großer Bereich"). */
    public static FMapTileSelectorStyler accent() {
        FMapTileSelectorStyler s = new FMapTileSelectorStyler();
        s.selectedTop = new Color(0x8B, 0x00, 0x24);
        s.selectedBottom = new Color(0x00, 0xB5, 0xAD);
        s.glowColor = new Color(0x8B, 0x00, 0x24);
        return s;
    }
}
