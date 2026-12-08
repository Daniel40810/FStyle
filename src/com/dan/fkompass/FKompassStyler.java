package com.dan.fkompass;

import java.awt.Color;

import com.dan.ficons.FIconPaint;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FKompass}.
 * Mutiert kein Model, startet keine Timer — setzt nur Properties der Komponente.
 */
public final class FKompassStyler {

    public Color needleNorthColor = FIconPaint.WINE_RED;
    public Color needleSouthColor = new Color(0xEA, 0xFB, 0xFF);
    /** {@code null} => Rose übernimmt {@code FTheme.getText()} */
    public Color roseColor = null;
    public int diameter = 160;
    public boolean showRose = true;
    public boolean showCoordinates = true;
    public FKompassCoordFormat coordinateFormat = FKompassCoordFormat.DECIMAL;
    public FKompassRoseDetail roseDetail = FKompassRoseDetail.INTERCARDINAL;
    public boolean northUp = true;
    public boolean animated = true;

    public FKompassStyler() {
    }

    public void apply(FKompass k) {
        k.setNeedleNorthColor(needleNorthColor);
        k.setNeedleSouthColor(needleSouthColor);
        if (roseColor != null) {
            k.setRoseColor(roseColor);
        }
        k.setShowRose(showRose);
        k.setShowCoordinates(showCoordinates);
        k.setCoordinateFormat(coordinateFormat);
        k.setRoseDetail(roseDetail);
        k.setNorthUp(northUp);
        k.setAnimated(animated);
        k.setDiameter(diameter);
    }

    /** Standardgröße, für das freistehende Panel gedacht (160 px Ring + Koordinatenzeile). */
    public static FKompassStyler standard() {
        return new FKompassStyler();
    }

    /** Kompakt fürs Eckwidget (z. B. auf FGeoChart), ohne Koordinatentext. */
    public static FKompassStyler compact() {
        FKompassStyler s = new FKompassStyler();
        s.diameter = 96;
        s.showCoordinates = false;
        s.roseDetail = FKompassRoseDetail.CARDINAL;
        return s;
    }

    /** Groß für Navigations-Dialoge, feine Rose. */
    public static FKompassStyler large() {
        FKompassStyler s = new FKompassStyler();
        s.diameter = 220;
        s.roseDetail = FKompassRoseDetail.FINE;
        return s;
    }
}
