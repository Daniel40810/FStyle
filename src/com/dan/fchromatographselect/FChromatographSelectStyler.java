package com.dan.fchromatographselect;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FChromatographSelect}.
 *
 * <p>Setzt in einem Aufruf ({@link #apply(FChromatographSelect)}) alle Farb-,
 * Glow- und Geometrie-Properties einer Instanz. Der Styler mutiert kein Model
 * und startet keine Timer.</p>
 *
 * <pre>{@code
 * FChromatographSelectStyler.tlc().apply(picker);
 * }</pre>
 *
 * @author com.dan
 */
public class FChromatographSelectStyler {

    // ---- Farben ----------------------------------------------------------
    /** Farbe der Laufmittelfront (Meniskus). */
    public Color frontColor   = new Color(0xEA, 0xFB, 0xFF);
    /** Farbe des additiven Blooms um die Banden. */
    public Color glowColor    = new Color(0x00, 0xE5, 0xD0);
    /** Farbe von Rf-Skala, Basislinie und Beschriftungen. */
    public Color axisColor    = new Color(0x7A, 0xE8, 0xE0);
    /** Farbe des Densitogramms. */
    public Color traceColor   = new Color(0x00, 0xB5, 0xAD);
    /** Farbe des Auswahlmarkers und des Elutions-Blitzes. */
    public Color elutionColor = new Color(0xFF, 0xD9, 0x6B);
    /** Glasfarbe der Säulen. */
    public Color glassColor   = new Color(0xB4, 0xDC, 0xFF);
    /** Abdunkelung des Hintergrunds hinter der Säulenkammer. */
    public Color veilColor    = new Color(0x05, 0x0A, 0x10);

    // ---- Geometrie -------------------------------------------------------
    /** Bevorzugte Breite der Kammer in px. */
    public int panelWidth     = 860;
    /** Höhe der Säulen in px. */
    public int columnHeight   = 340;
    /** Maximale Breite einer Spur in px. */
    public int laneWidth      = 92;
    /** Abstand zwischen zwei Spuren in px. */
    public int laneGap        = 18;
    /** Breite des Densitogramms in px; 0 blendet es aus. */
    public int densitogramWidth = 104;
    /** Eckenradius der Kammer. */
    public int panelArc       = 20;
    /** Grundhöhe einer Bande in px (vor Diffusion). */
    public float bandHeight   = 9f;

    // ---- Intensitäten ----------------------------------------------------
    /** Maximale Deckkraft des Schleiers, 0..1. */
    public float veilAlpha    = 0.82f;
    /** Deckkraft des Laufmittels unterhalb der Front, 0..1. */
    public float solventAlpha = 0.36f;
    /** Bloom-Stärke, 0..1. */
    public float bloomAlpha   = 0.80f;
    /** Restdeckkraft herausgefilterter Banden ("Schlieren"), 0..1. */
    public float smearAlpha   = 0.13f;
    /** Deckkraft des Glaskörpers, 0..1. */
    public float glassAlpha   = 0.16f;

    // ---- Verhalten -------------------------------------------------------
    /** Anfärbung der Banden. */
    public FSolventTint tint = FSolventTint.NATIVE;
    /** Laufrichtung der Entwicklung. */
    public FCapillaryFlow flow = FCapillaryFlow.ASCENDING;
    /** Dauer einer kompletten Entwicklung in Sekunden. */
    public double developSeconds = 2.2;
    /** Additives Leuchten aktiv. */
    public boolean bloom       = true;
    /** Densitogramm der überflogenen Spur zeichnen. */
    public boolean densitogram = true;
    /** Aufsteigende Bläschen im Laufmittel zeichnen. */
    public boolean bubbles     = true;
    /** Rf-Skala mit Ticks zeichnen. */
    public boolean rfAxis      = true;
    /** Spurnamen unter den Säulen zeichnen. */
    public boolean laneLabels  = true;
    /** Beschriftungs-Chip beim Überfliegen einblenden. */
    public boolean hoverChip   = true;
    /** Beschriftung jeder Bande dauerhaft anzeigen. */
    public boolean alwaysLabels = false;
    /** Tippen filtert die Banden live. */
    public boolean typeAhead   = true;

    public FChromatographSelectStyler() { }

    // ============================================================ Presets

    /** Laboratory-Dark-Standard: native Farben, aufsteigend, volle Ausstattung. */
    public static FChromatographSelectStyler defaults() {
        return new FChromatographSelectStyler();
    }

    /** Bezieht Achsen-, Kurven- und Glow-Farbe aus dem globalen {@link FTheme}. */
    public static FChromatographSelectStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FChromatographSelectStyler s = new FChromatographSelectStyler();
        s.axisColor    = FColors.lighten(t.getPrimary(), 0.35f);
        s.traceColor   = t.getPrimary();
        s.glowColor    = t.getGlow();
        s.elutionColor = t.getAccent();
        s.veilColor    = t.getBackground();
        s.tint         = FSolventTint.HOUSE;
        return s;
    }

    /** Klassische Dünnschichtchromatographie: langsam, scharfe Banden, native Farben. */
    public static FChromatographSelectStyler tlc() {
        FChromatographSelectStyler s = new FChromatographSelectStyler();
        s.tint            = FSolventTint.NATIVE;
        s.developSeconds  = 3.0;
        s.columnHeight    = 380;
        s.bandHeight      = 8f;
        s.solventAlpha    = 0.30f;
        s.bloomAlpha      = 0.62f;
        return s;
    }

    /** Unter der UV-Lampe: kaltes Blaugrün, starkes Leuchten, dunkle Kammer. */
    public static FChromatographSelectStyler uvLamp() {
        FChromatographSelectStyler s = new FChromatographSelectStyler();
        s.tint         = FSolventTint.UV_254;
        s.frontColor   = new Color(0xB8, 0xF0, 0xFF);
        s.glowColor    = new Color(0x4F, 0xC3, 0xFF);
        s.traceColor   = new Color(0x2A, 0xB8, 0xD8);
        s.axisColor    = new Color(0x9C, 0xD8, 0xF0);
        s.veilAlpha    = 0.90f;
        s.bloomAlpha   = 1.0f;
        s.solventAlpha = 0.26f;
        return s;
    }

    /** Iodkammer: warme Brauntöne, verlaufene Banden, schnelle Entwicklung. */
    public static FChromatographSelectStyler iodine() {
        FChromatographSelectStyler s = new FChromatographSelectStyler();
        s.tint           = FSolventTint.IODINE;
        s.frontColor     = new Color(0xFF, 0xE8, 0xC0);
        s.glowColor      = new Color(0xC8, 0x8E, 0x38);
        s.traceColor     = new Color(0xC8, 0x8E, 0x38);
        s.axisColor      = new Color(0xE4, 0xBC, 0x72);
        s.elutionColor   = new Color(0xFF, 0xF2, 0xD0);
        s.bandHeight     = 13f;
        s.developSeconds = 1.4;
        return s;
    }

    /** Reduziert: kein Bloom, keine Blasen, kein Densitogramm, feste Beschriftungen. */
    public static FChromatographSelectStyler minimal() {
        FChromatographSelectStyler s = new FChromatographSelectStyler();
        s.bloom            = false;
        s.bubbles          = false;
        s.densitogram      = false;
        s.densitogramWidth = 0;
        s.alwaysLabels     = true;
        s.tint             = FSolventTint.HOUSE;
        s.solventAlpha     = 0.20f;
        s.glassAlpha       = 0.10f;
        s.columnHeight     = 280;
        s.developSeconds   = 0.9;
        return s;
    }

    // ============================================================ Anwenden

    /** Überträgt alle Werte auf {@code c}. */
    public void apply(FChromatographSelect c) {
        if (c == null) return;
        c.setFrontColor(frontColor);
        c.setGlowColor(glowColor);
        c.setAxisColor(axisColor);
        c.setTraceColor(traceColor);
        c.setElutionColor(elutionColor);
        c.setGlassColor(glassColor);
        c.setVeilColor(veilColor);

        c.setPanelWidth(panelWidth);
        c.setColumnHeight(columnHeight);
        c.setLaneWidth(laneWidth);
        c.setLaneGap(laneGap);
        c.setDensitogramWidth(densitogramWidth);
        c.setPanelArc(panelArc);
        c.setBandHeight(bandHeight);

        c.setVeilAlpha(veilAlpha);
        c.setSolventAlpha(solventAlpha);
        c.setBloomAlpha(bloomAlpha);
        c.setSmearAlpha(smearAlpha);
        c.setGlassAlpha(glassAlpha);

        c.setTint(tint);
        c.setFlow(flow);
        c.setDevelopSeconds(developSeconds);
        c.setBloomEnabled(bloom);
        c.setDensitogramVisible(densitogram);
        c.setBubblesVisible(bubbles);
        c.setRfAxisVisible(rfAxis);
        c.setLaneLabelsVisible(laneLabels);
        c.setHoverChipVisible(hoverChip);
        c.setAlwaysShowLabels(alwaysLabels);
        c.setTypeAheadEnabled(typeAhead);
    }

    /** Tiefe Kopie. */
    public FChromatographSelectStyler copy() {
        FChromatographSelectStyler s = new FChromatographSelectStyler();
        s.frontColor = frontColor;
        s.glowColor = glowColor;
        s.axisColor = axisColor;
        s.traceColor = traceColor;
        s.elutionColor = elutionColor;
        s.glassColor = glassColor;
        s.veilColor = veilColor;
        s.panelWidth = panelWidth;
        s.columnHeight = columnHeight;
        s.laneWidth = laneWidth;
        s.laneGap = laneGap;
        s.densitogramWidth = densitogramWidth;
        s.panelArc = panelArc;
        s.bandHeight = bandHeight;
        s.veilAlpha = veilAlpha;
        s.solventAlpha = solventAlpha;
        s.bloomAlpha = bloomAlpha;
        s.smearAlpha = smearAlpha;
        s.glassAlpha = glassAlpha;
        s.tint = tint;
        s.flow = flow;
        s.developSeconds = developSeconds;
        s.bloom = bloom;
        s.densitogram = densitogram;
        s.bubbles = bubbles;
        s.rfAxis = rfAxis;
        s.laneLabels = laneLabels;
        s.hoverChip = hoverChip;
        s.alwaysLabels = alwaysLabels;
        s.typeAhead = typeAhead;
        return s;
    }
}
