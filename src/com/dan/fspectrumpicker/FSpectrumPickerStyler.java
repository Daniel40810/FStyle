package com.dan.fspectrumpicker;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FSpectrumPicker}.
 *
 * <p>Setzt in einem Aufruf ({@link #apply(FSpectrumPicker)}) alle Farb-, Glow-
 * und Geometrie-Properties einer Instanz. Der Styler mutiert kein Model und
 * startet keine Timer.</p>
 *
 * <pre>{@code
 * FSpectrumPickerStyler.laboratory().apply(picker);
 * }</pre>
 *
 * @author com.dan
 */
public class FSpectrumPickerStyler {

    // ---- Farben ----------------------------------------------------------
    /** Farbe des Scan-Balkens. */
    public Color sweepColor    = new Color(0xEA, 0xFB, 0xFF);
    /** Farbe des additiven Blooms um die Linien. */
    public Color glowColor     = new Color(0x00, 0xE5, 0xD0);
    /** Farbe von Achsen, Ticks und Beschriftungen der Skala. */
    public Color axisColor     = new Color(0x7A, 0xE8, 0xE0);
    /** Farbe der Intensitätskurve. */
    public Color traceColor    = new Color(0x00, 0xB5, 0xAD);
    /** Farbe des Auswahl-Markers und des Lock-Blitzes. */
    public Color lockColor     = new Color(0xFF, 0xD9, 0x6B);
    /** Grundton der Bandzonen ohne Eigenfarbe. */
    public Color bandColor     = new Color(0x4F, 0xC3, 0xFF);
    /** Abdunkelung des Hintergrunds hinter dem Analysefeld. */
    public Color veilColor     = new Color(0x05, 0x0A, 0x10);

    // ---- Geometrie -------------------------------------------------------
    /** Bevorzugte Breite des Analysefelds in px. */
    public int panelWidth   = 820;
    /** Höhe des Spektralbalkens in px. */
    public int barHeight    = 132;
    /** Höhe des Intensitätsdiagramms in px; 0 blendet es aus. */
    public int traceHeight  = 74;
    /** Basisbreite einer Emissionslinie in px. */
    public float lineWidth  = 2.6f;
    /** Eckenradius des Analysefelds. */
    public int panelArc     = 20;

    // ---- Intensitäten ----------------------------------------------------
    /** Maximale Deckkraft des Schleiers, 0..1. */
    public float veilAlpha     = 0.82f;
    /** Deckkraft des Spektrum-Farbverlaufs im Hintergrund, 0..1. */
    public float spectrumAlpha = 0.30f;
    /** Bloom-Stärke, 0..1. */
    public float bloomAlpha    = 0.85f;
    /** Deckkraft der Bandzonen, 0..1. */
    public float bandAlpha     = 0.12f;
    /** Restdeckkraft herausgefilterter Linien ("Rauschen"), 0..1. */
    public float noiseAlpha    = 0.14f;

    // ---- Verhalten -------------------------------------------------------
    /** Palette des Spektralbalkens. */
    public FSpectrumPalette palette = FSpectrumPalette.SPECTRAL;
    /** Dargestellter Wellenlängenbereich. */
    public FSpectrumScale   scale   = FSpectrumScale.VISIBLE;
    /** Dauer eines kompletten Sweeps in Sekunden. */
    public double sweepSeconds = 1.15;
    /** Additives Leuchten aktiv. */
    public boolean bloom        = true;
    /** Intensitätsdiagramm zeichnen. */
    public boolean trace        = true;
    /** Bandzonen und Bandnamen zeichnen. */
    public boolean bands        = true;
    /** Skala mit nm-Ticks zeichnen. */
    public boolean axis         = true;
    /** Beschriftungs-Chip beim Überfliegen einblenden. */
    public boolean hoverChip    = true;
    /** Beschriftung jeder Linie dauerhaft anzeigen. */
    public boolean alwaysLabels = false;
    /** Tippen filtert die Linien live. */
    public boolean typeAhead    = true;

    public FSpectrumPickerStyler() { }

    // ============================================================ Presets

    /** Laboratory-Dark-Standard: echtes Spektrum, sichtbarer Bereich. */
    public static FSpectrumPickerStyler defaults() {
        return new FSpectrumPickerStyler();
    }

    /** Bezieht Achsen-, Kurven- und Glow-Farbe aus dem globalen {@link FTheme}. */
    public static FSpectrumPickerStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FSpectrumPickerStyler s = new FSpectrumPickerStyler();
        s.axisColor  = FColors.lighten(t.getPrimary(), 0.35f);
        s.traceColor = t.getPrimary();
        s.glowColor  = t.getGlow();
        s.lockColor  = t.getAccent();
        s.veilColor  = t.getBackground();
        return s;
    }

    /** Messgerät-Look: volle Skala, kräftige Achsen, langsamer Sweep. */
    public static FSpectrumPickerStyler laboratory() {
        FSpectrumPickerStyler s = new FSpectrumPickerStyler();
        s.scale         = FSpectrumScale.UV_VIS;
        s.sweepSeconds  = 1.65;
        s.spectrumAlpha = 0.24f;
        s.barHeight     = 148;
        s.traceHeight   = 88;
        s.bloomAlpha    = 0.70f;
        return s;
    }

    /** Heiß und hell: Thermo-Palette, starkes Bloom, schneller Sweep. */
    public static FSpectrumPickerStyler thermal() {
        FSpectrumPickerStyler s = new FSpectrumPickerStyler();
        s.palette       = FSpectrumPalette.THERMAL;
        s.sweepColor    = new Color(0xFF, 0xF2, 0xC0);
        s.glowColor     = new Color(0xFF, 0x9E, 0x3A);
        s.traceColor    = new Color(0xFF, 0xB0, 0x30);
        s.axisColor     = new Color(0xE8, 0xB8, 0x8A);
        s.lockColor     = new Color(0xFF, 0xF6, 0xD8);
        s.spectrumAlpha = 0.38f;
        s.bloomAlpha    = 1.0f;
        s.sweepSeconds  = 0.85;
        return s;
    }

    /** Kalt und ruhig: Eis-Palette, kein Bloom, gedämpfte Skala. */
    public static FSpectrumPickerStyler cryo() {
        FSpectrumPickerStyler s = new FSpectrumPickerStyler();
        s.palette       = FSpectrumPalette.ICE;
        s.glowColor     = new Color(0x7A, 0xE8, 0xE0);
        s.traceColor    = new Color(0x2A, 0xB8, 0xD8);
        s.axisColor     = new Color(0x9C, 0xD8, 0xF0);
        s.bloom         = false;
        s.spectrumAlpha = 0.22f;
        s.sweepSeconds  = 1.9;
        return s;
    }

    /** Reduziert: keine Bänder, kein Diagramm, kein Bloom, feste Beschriftungen. */
    public static FSpectrumPickerStyler minimal() {
        FSpectrumPickerStyler s = new FSpectrumPickerStyler();
        s.palette       = FSpectrumPalette.MONO;
        s.bloom         = false;
        s.trace         = false;
        s.bands         = false;
        s.alwaysLabels  = true;
        s.spectrumAlpha = 0.14f;
        s.barHeight     = 108;
        s.traceHeight   = 0;
        s.sweepSeconds  = 0.6;
        return s;
    }

    // ============================================================ Anwenden

    /** Überträgt alle Werte auf {@code c}. */
    public void apply(FSpectrumPicker c) {
        if (c == null) return;
        c.setSweepColor(sweepColor);
        c.setGlowColor(glowColor);
        c.setAxisColor(axisColor);
        c.setTraceColor(traceColor);
        c.setLockColor(lockColor);
        c.setBandColor(bandColor);
        c.setVeilColor(veilColor);

        c.setPanelWidth(panelWidth);
        c.setBarHeight(barHeight);
        c.setTraceHeight(traceHeight);
        c.setLineWidth(lineWidth);
        c.setPanelArc(panelArc);

        c.setVeilAlpha(veilAlpha);
        c.setSpectrumAlpha(spectrumAlpha);
        c.setBloomAlpha(bloomAlpha);
        c.setBandAlpha(bandAlpha);
        c.setNoiseAlpha(noiseAlpha);

        c.setPalette(palette);
        c.setScale(scale);
        c.setSweepSeconds(sweepSeconds);
        c.setBloomEnabled(bloom);
        c.setTraceVisible(trace);
        c.setBandsVisible(bands);
        c.setAxisVisible(axis);
        c.setHoverChipVisible(hoverChip);
        c.setAlwaysShowLabels(alwaysLabels);
        c.setTypeAheadEnabled(typeAhead);
    }

    /** Tiefe Kopie. */
    public FSpectrumPickerStyler copy() {
        FSpectrumPickerStyler s = new FSpectrumPickerStyler();
        s.sweepColor = sweepColor;
        s.glowColor = glowColor;
        s.axisColor = axisColor;
        s.traceColor = traceColor;
        s.lockColor = lockColor;
        s.bandColor = bandColor;
        s.veilColor = veilColor;
        s.panelWidth = panelWidth;
        s.barHeight = barHeight;
        s.traceHeight = traceHeight;
        s.lineWidth = lineWidth;
        s.panelArc = panelArc;
        s.veilAlpha = veilAlpha;
        s.spectrumAlpha = spectrumAlpha;
        s.bloomAlpha = bloomAlpha;
        s.bandAlpha = bandAlpha;
        s.noiseAlpha = noiseAlpha;
        s.palette = palette;
        s.scale = scale;
        s.sweepSeconds = sweepSeconds;
        s.bloom = bloom;
        s.trace = trace;
        s.bands = bands;
        s.axis = axis;
        s.hoverChip = hoverChip;
        s.alwaysLabels = alwaysLabels;
        s.typeAhead = typeAhead;
        return s;
    }
}
