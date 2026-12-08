package com.dan.fcascadetube;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FCascadeTube}.
 *
 * <p>Setzt in einem Aufruf ({@link #apply(FCascadeTube)}) alle Farb-, Glow- und
 * Geometrie-Properties einer Instanz. Der Styler mutiert kein Model und startet
 * keine Timer.</p>
 *
 * <pre>{@code
 * FCascadeTubeStyler.laboratory().apply(cascade);
 * }</pre>
 *
 * @author com.dan
 */
public class FCascadeTubeStyler {

    // ---- Farben ----------------------------------------------------------
    /** Farbe von Meniskus, Tropfen und Rohrleitungs-Highlight. */
    public Color liquidHighlight = new Color(0xEA, 0xFB, 0xFF);
    /** Farbe des additiven Blooms. */
    public Color glowColor       = new Color(0x00, 0xE5, 0xD0);
    /** Farbe der Rohrleitung zwischen den Röhrchen. */
    public Color pipeColor       = new Color(0x7A, 0xE8, 0xE0);
    /** Farbe des Auswahlmarkers und des Abschluss-Blitzes. */
    public Color commitColor     = new Color(0xFF, 0xD9, 0x6B);
    /** Glasfarbe der Röhrchen. */
    public Color glassColor      = new Color(0xB4, 0xDC, 0xFF);
    /** Abdunkelung des Hintergrunds hinter der Kammer. */
    public Color veilColor       = new Color(0x05, 0x0A, 0x10);

    // ---- Geometrie -------------------------------------------------------
    /** Bevorzugte Breite der Kammer in px. */
    public int panelWidth   = 880;
    /** Höhe der Röhrchen in px. */
    public int tubeHeight   = 330;
    /** Breite eines Röhrchens in px. */
    public int tubeWidth    = 132;
    /** Abstand zwischen zwei Röhrchen in px. */
    public int tubeGap      = 46;
    /** Höchstzahl gleichzeitig sichtbarer Röhrchen. */
    public int maxTubes     = 4;
    /** Eckenradius der Kammer. */
    public int panelArc     = 20;

    // ---- Intensitäten ----------------------------------------------------
    /** Maximale Deckkraft des Schleiers, 0..1. */
    public float veilAlpha   = 0.82f;
    /** Deckkraft der Flüssigkeitsschichten, 0..1. */
    public float liquidAlpha = 0.92f;
    /** Bloom-Stärke, 0..1. */
    public float bloomAlpha  = 0.80f;
    /** Restdeckkraft herausgefilterter Schichten, 0..1. */
    public float clearAlpha  = 0.12f;
    /** Deckkraft des Glaskörpers, 0..1. */
    public float glassAlpha  = 0.16f;

    // ---- Verhalten -------------------------------------------------------
    /** Farbgebung der Schichten. */
    public FCascadeTint tint = FCascadeTint.REAGENT;
    /** Laufrichtung der Kaskade. */
    public FCascadeFlow flow = FCascadeFlow.LEFT_TO_RIGHT;
    /** Dauer einer Füllung in Sekunden. */
    public double fillSeconds = 0.55;
    /** Dauer eines Tropfenlaufs durch die Rohrleitung in Sekunden. */
    public double dropSeconds = 0.42;
    /** Additives Leuchten aktiv. */
    public boolean bloom     = true;
    /** Aufsteigende Bläschen zeichnen. */
    public boolean bubbles   = true;
    /** Wellenbewegung des Meniskus zeichnen. */
    public boolean waves     = true;
    /** Rohrleitungs-Breadcrumb unter den Röhrchen zeichnen. */
    public boolean pipeline  = true;
    /** Beschriftungen der Schichten anzeigen. */
    public boolean layerLabels = true;
    /** Beschriftungs-Chip beim Überfliegen einblenden. */
    public boolean hoverChip = true;
    /** Tippen filtert die Schichten der aktuellen Ebene live. */
    public boolean typeAhead = true;

    public FCascadeTubeStyler() { }

    // ============================================================ Presets

    /** Laboratory-Dark-Standard: Reagenzfarben, vier Röhrchen, volle Ausstattung. */
    public static FCascadeTubeStyler defaults() {
        return new FCascadeTubeStyler();
    }

    /** Bezieht Rohr-, Glow- und Commit-Farbe aus dem globalen {@link FTheme}. */
    public static FCascadeTubeStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FCascadeTubeStyler s = new FCascadeTubeStyler();
        s.pipeColor   = FColors.lighten(t.getPrimary(), 0.35f);
        s.glowColor   = t.getGlow();
        s.commitColor = t.getAccent();
        s.veilColor   = t.getBackground();
        s.tint        = FCascadeTint.HOUSE;
        return s;
    }

    /** Ruhiges Laborbild: schmale Röhrchen, langsames Füllen, fünf Ebenen. */
    public static FCascadeTubeStyler laboratory() {
        FCascadeTubeStyler s = new FCascadeTubeStyler();
        s.tubeWidth   = 116;
        s.tubeHeight  = 360;
        s.maxTubes    = 5;
        s.fillSeconds = 0.85;
        s.dropSeconds = 0.60;
        s.bloomAlpha  = 0.62f;
        return s;
    }

    /** pH-Reihe: Indikatorfarben, kräftiges Leuchten, breite Röhrchen. */
    public static FCascadeTubeStyler indicator() {
        FCascadeTubeStyler s = new FCascadeTubeStyler();
        s.tint            = FCascadeTint.INDICATOR;
        s.glowColor       = new Color(0x9C, 0xE0, 0x7A);
        s.pipeColor       = new Color(0xC8, 0xE8, 0x9C);
        s.liquidHighlight = new Color(0xFF, 0xFA, 0xE8);
        s.tubeWidth       = 148;
        s.bloomAlpha      = 1.0f;
        s.fillSeconds     = 0.40;
        return s;
    }

    /** Mineralisch und warm: Erdtöne, träges Fließen, dickes Glas. */
    public static FCascadeTubeStyler mineral() {
        FCascadeTubeStyler s = new FCascadeTubeStyler();
        s.tint            = FCascadeTint.MINERAL;
        s.glowColor       = new Color(0xC8, 0x8E, 0x38);
        s.pipeColor       = new Color(0xE4, 0xBC, 0x72);
        s.commitColor     = new Color(0xFF, 0xF2, 0xD0);
        s.glassAlpha      = 0.24f;
        s.fillSeconds     = 1.10;
        s.dropSeconds     = 0.75;
        return s;
    }

    /** Reduziert: kein Bloom, keine Blasen, keine Wellen, kompakte Kammer. */
    public static FCascadeTubeStyler minimal() {
        FCascadeTubeStyler s = new FCascadeTubeStyler();
        s.tint        = FCascadeTint.MONO;
        s.bloom       = false;
        s.bubbles     = false;
        s.waves       = false;
        s.pipeline    = false;
        s.glassAlpha  = 0.10f;
        s.liquidAlpha = 0.80f;
        s.tubeHeight  = 260;
        s.tubeWidth   = 120;
        s.maxTubes    = 3;
        s.fillSeconds = 0.25;
        s.dropSeconds = 0.18;
        return s;
    }

    // ============================================================ Anwenden

    /** Überträgt alle Werte auf {@code c}. */
    public void apply(FCascadeTube c) {
        if (c == null) return;
        c.setLiquidHighlight(liquidHighlight);
        c.setGlowColor(glowColor);
        c.setPipeColor(pipeColor);
        c.setCommitColor(commitColor);
        c.setGlassColor(glassColor);
        c.setVeilColor(veilColor);

        c.setPanelWidth(panelWidth);
        c.setTubeHeight(tubeHeight);
        c.setTubeWidth(tubeWidth);
        c.setTubeGap(tubeGap);
        c.setMaxTubes(maxTubes);
        c.setPanelArc(panelArc);

        c.setVeilAlpha(veilAlpha);
        c.setLiquidAlpha(liquidAlpha);
        c.setBloomAlpha(bloomAlpha);
        c.setClearAlpha(clearAlpha);
        c.setGlassAlpha(glassAlpha);

        c.setTint(tint);
        c.setFlow(flow);
        c.setFillSeconds(fillSeconds);
        c.setDropSeconds(dropSeconds);
        c.setBloomEnabled(bloom);
        c.setBubblesVisible(bubbles);
        c.setWavesVisible(waves);
        c.setPipelineVisible(pipeline);
        c.setLayerLabelsVisible(layerLabels);
        c.setHoverChipVisible(hoverChip);
        c.setTypeAheadEnabled(typeAhead);
    }

    /** Tiefe Kopie. */
    public FCascadeTubeStyler copy() {
        FCascadeTubeStyler s = new FCascadeTubeStyler();
        s.liquidHighlight = liquidHighlight;
        s.glowColor = glowColor;
        s.pipeColor = pipeColor;
        s.commitColor = commitColor;
        s.glassColor = glassColor;
        s.veilColor = veilColor;
        s.panelWidth = panelWidth;
        s.tubeHeight = tubeHeight;
        s.tubeWidth = tubeWidth;
        s.tubeGap = tubeGap;
        s.maxTubes = maxTubes;
        s.panelArc = panelArc;
        s.veilAlpha = veilAlpha;
        s.liquidAlpha = liquidAlpha;
        s.bloomAlpha = bloomAlpha;
        s.clearAlpha = clearAlpha;
        s.glassAlpha = glassAlpha;
        s.tint = tint;
        s.flow = flow;
        s.fillSeconds = fillSeconds;
        s.dropSeconds = dropSeconds;
        s.bloom = bloom;
        s.bubbles = bubbles;
        s.waves = waves;
        s.pipeline = pipeline;
        s.layerLabels = layerLabels;
        s.hoverChip = hoverChip;
        s.typeAhead = typeAhead;
        return s;
    }
}
