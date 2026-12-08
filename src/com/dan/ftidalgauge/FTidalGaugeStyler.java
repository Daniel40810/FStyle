package com.dan.ftidalgauge;

import java.awt.Color;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

/**
 * Wiederverwendbares Erscheinungsbild-Preset fuer {@link FTidalGauge}.
 *
 * <p>Setzt in einem Aufruf alle Farb- und Geometrie-Properties einer
 * Gauge-Instanz. Der Styler mutiert kein Model und startet keine Timer &mdash;
 * er setzt ausschliesslich Properties.</p>
 *
 * <pre>{@code
 * FTidalGaugeStyler.northSea().apply(gauge);
 * }</pre>
 *
 * @author com.dan
 */
public final class FTidalGaugeStyler {

    // ---- Wasser ----
    /** Wasserfarbe an der Oberflaeche. */
    public Color waterTop     = new Color(0x1E, 0x7C, 0x8C);
    /** Wasserfarbe in der Tiefe. */
    public Color waterBottom  = new Color(0x07, 0x22, 0x2E);
    /** Farbe der Schaumkrone auf der Wasserlinie. */
    public Color foam         = new Color(0xCF, 0xF4, 0xF8);

    // ---- Bauwerk ----
    /** Grundfarbe der Pegelhaus-Waende. */
    public Color houseWall    = new Color(0x27, 0x36, 0x46);
    /** Farbe des Daches. */
    public Color houseRoof    = new Color(0x8B, 0x00, 0x24);
    /** Warmes Licht im Fenster. */
    public Color houseWindow  = new Color(0xFF, 0xD1, 0x7A);
    /** Farbe der Pfaehle. */
    public Color pile         = new Color(0x3A, 0x2E, 0x28);

    // ---- Messlatte ----
    /** Heller Dezimeterblock der Messlatte. */
    public Color staffLight   = new Color(0xEC, 0xF3, 0xF7);
    /** Dunkler Dezimeterblock der Messlatte. */
    public Color staffDark    = new Color(0x8B, 0x00, 0x24);

    // ---- Bewuchs ----
    /** Algenfarbe im dauerhaft nassen Bereich. */
    public Color algae        = new Color(0x2C, 0x5A, 0x33);
    /** Muschelfarbe im Wechselwasserbereich. */
    public Color barnacle     = new Color(0xD6, 0xCB, 0xB4);

    // ---- Kurve ----
    /** Farbe der gemessenen/vergangenen Tidenkurve. */
    public Color curve        = new Color(0x00, 0xB5, 0xAD);
    /** Farbe der Vorhersagekurve (geda&#228;mpft). */
    public Color forecast     = new Color(0x5E, 0x86, 0x96);
    /** Farbe der Hochwassermarken. */
    public Color highWater    = new Color(0x6D, 0xE8, 0xE0);
    /** Farbe der Niedrigwassermarken. */
    public Color lowWater     = new Color(0x8F, 0xA9, 0xB6);
    /** Farbe der historischen Hoechstmarke. */
    public Color historic     = new Color(0xF2, 0xC0, 0x36);

    /** Eckenradius der Glasflaechen. */
    public int arc = 18;
    /** Anteil der Szene an der Gesamtbreite (0.2 .. 0.7). */
    public float sceneRatio = 0.38f;

    public FTidalGaugeStyler() { }

    /** Uebertraegt alle Werte auf die Komponente. */
    public void apply(FTidalGauge g) {
        if (g == null) return;
        g.setWaterColorTop(waterTop);
        g.setWaterColorBottom(waterBottom);
        g.setFoamColor(foam);
        g.setHouseWallColor(houseWall);
        g.setHouseRoofColor(houseRoof);
        g.setHouseWindowColor(houseWindow);
        g.setPileColor(pile);
        g.setStaffLightColor(staffLight);
        g.setStaffDarkColor(staffDark);
        g.setAlgaeColor(algae);
        g.setBarnacleColor(barnacle);
        g.setCurveColor(curve);
        g.setForecastColor(forecast);
        g.setHighWaterColor(highWater);
        g.setLowWaterColor(lowWater);
        g.setHistoricColor(historic);
        g.setArc(arc);
        g.setSceneRatio(sceneRatio);
    }

    // ====================================================== Presets

    /** Standard: Nordsee bei Daemmerung, Tuerkis/Weinrot (Laboratory Dark). */
    public static FTidalGaugeStyler northSea() {
        return new FTidalGaugeStyler();
    }

    /** Nachtpegel: kuehles Blau, gedimmtes Licht. */
    public static FTidalGaugeStyler midnight() {
        FTidalGaugeStyler s = new FTidalGaugeStyler();
        s.waterTop    = new Color(0x14, 0x3A, 0x6B);
        s.waterBottom = new Color(0x05, 0x0D, 0x1C);
        s.foam        = new Color(0xB9, 0xD4, 0xF2);
        s.houseWall   = new Color(0x18, 0x24, 0x3C);
        s.houseRoof   = new Color(0xFF, 0x6B, 0x00);
        s.curve       = new Color(0x1E, 0x7A, 0xFF);
        s.forecast    = new Color(0x4A, 0x63, 0x8C);
        s.highWater   = new Color(0x7F, 0xB4, 0xFF);
        s.staffDark   = new Color(0x1E, 0x3F, 0x7A);
        return s;
    }

    /** Neon-Cyberpunk: Magenta/Cyan, harte Kontraste. */
    public static FTidalGaugeStyler neon() {
        FTidalGaugeStyler s = new FTidalGaugeStyler();
        s.waterTop    = new Color(0x16, 0x8F, 0x8A);
        s.waterBottom = new Color(0x14, 0x06, 0x22);
        s.foam        = new Color(0xB4, 0xFF, 0xF7);
        s.houseWall   = new Color(0x1E, 0x0E, 0x2C);
        s.houseRoof   = new Color(0xFF, 0x2B, 0xD6);
        s.houseWindow = new Color(0x16, 0xF2, 0xE6);
        s.curve       = new Color(0x16, 0xF2, 0xE6);
        s.forecast    = new Color(0x7A, 0x50, 0x9E);
        s.highWater   = new Color(0xFF, 0x2B, 0xD6);
        s.staffDark   = new Color(0xFF, 0x2B, 0xD6);
        s.algae       = new Color(0x1E, 0x5E, 0x50);
        return s;
    }

    /** Leitet ein Preset aus dem aktuellen {@link FTheme} ab. */
    public static FTidalGaugeStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FTidalGaugeStyler s = new FTidalGaugeStyler();
        s.curve      = t.getPrimary();
        s.highWater  = FColors.lighten(t.getPrimary(), 0.35f);
        s.lowWater   = t.getTextMuted();
        s.forecast   = FColors.blend(t.getPrimary(), t.getTextMuted(), 0.65f);
        s.houseRoof  = t.getAccent();
        s.houseWall  = FColors.lighten(t.getSurface(), 0.08f);
        s.waterBottom = FColors.darken(t.getBackground(), 0.25f);
        s.waterTop   = FColors.blend(t.getBackground(), t.getPrimary(), 0.45f);
        s.staffDark  = t.getAccent();
        s.arc        = t.getGeometryConfig().arc;
        return s;
    }

    @Override
    public String toString() { return "FTidalGaugeStyler[curve=" + FColors.toHex(curve) + "]"; }
}
