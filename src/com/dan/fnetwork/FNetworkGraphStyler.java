package com.dan.fnetwork;

import java.awt.Color;

/**
 * Preset-Styler fuer {@link FNetworkGraph} (Aussehen-Preset, mutiert keine
 * Models, startet keine Timer, ruft kein {@code repaint()} selbst auf).
 *
 * <p>Analog zu {@code com.dan.fgeochart.FGeoChartStyler}: alle relevanten
 * Farb-/Geometrie-/Flag-Properties in einem Aufruf setzen.</p>
 */
public final class FNetworkGraphStyler {

    public Color backgroundDark;
    public Color edgeColor;
    public Color nodeColor;
    public Color glassRim;
    public Color labelColor;
    public Color mutedColor;
    public Color hoverGlowColor;
    public Color selectedGlowColor;
    public Color routeColor;
    public Color flowLowColor;
    public Color flowHighColor;

    public int nodeRadius = 7;
    public int nodeRadiusMax = 10;
    public boolean sizeByValue = false;
    public float edgeStrokeWidth = 1.6f;
    public boolean showLabels = false;
    public boolean showHoverPopup = true;

    public FNetworkGraphStyler() {
    }

    /** Wendet alle gesetzten Felder auf die Komponente an. {@code null}-Felder werden uebersprungen. */
    public void apply(FNetworkGraph g) {
        if (backgroundDark != null) {
            g.setBackgroundDark(backgroundDark);
        }
        if (edgeColor != null) {
            g.setEdgeColor(edgeColor);
        }
        if (nodeColor != null) {
            g.setNodeColor(nodeColor);
        }
        if (glassRim != null) {
            g.setGlassRim(glassRim);
        }
        if (labelColor != null) {
            g.setLabelColor(labelColor);
        }
        if (mutedColor != null) {
            g.setMutedColor(mutedColor);
        }
        if (hoverGlowColor != null) {
            g.setHoverGlowColor(hoverGlowColor);
        }
        if (selectedGlowColor != null) {
            g.setSelectedGlowColor(selectedGlowColor);
        }
        if (routeColor != null) {
            g.setRouteColor(routeColor);
        }
        if (flowLowColor != null) {
            g.setFlowLowColor(flowLowColor);
        }
        if (flowHighColor != null) {
            g.setFlowHighColor(flowHighColor);
        }
        g.setNodeRadius(nodeRadius);
        g.setNodeRadiusMax(nodeRadiusMax);
        g.setSizeByValue(sizeByValue);
        g.setEdgeStrokeWidth(edgeStrokeWidth);
        g.setShowLabels(showLabels);
        g.setShowHoverPopup(showHoverPopup);
    }

    // -----------------------------------------------------------------
    // Statische Presets
    // -----------------------------------------------------------------

    /** Standard-Look: Tuerkis-Knoten, Weinrot-Akzent, wie FTheme.LABORATORY_DARK. */
    public static FNetworkGraphStyler laboratoryDark() {
        FNetworkGraphStyler s = new FNetworkGraphStyler();
        s.backgroundDark = new Color(0x12, 0x14, 0x1E);
        s.nodeColor = new Color(0x00, 0xB5, 0xAD);
        s.selectedGlowColor = new Color(0x8B, 0x00, 0x24);
        s.routeColor = new Color(0x8B, 0x00, 0x24);
        s.flowLowColor = new Color(0x00, 0xB5, 0xAD);
        s.flowHighColor = new Color(0x8B, 0x00, 0x24);
        return s;
    }

    /**
     * Verkehrs-Preset: groessere, wertskalierte Knoten, Labels an,
     * kraeftigere Fluss-Kanten &mdash; fuer NetworkGraphStudio-artige
     * Verkehrsflussdarstellung.
     */
    public static FNetworkGraphStyler traffic() {
        FNetworkGraphStyler s = laboratoryDark();
        s.sizeByValue = true;
        s.nodeRadius = 6;
        s.nodeRadiusMax = 14;
        s.edgeStrokeWidth = 2.0f;
        s.showLabels = true;
        return s;
    }

    /** Kompaktes Topologie-Preset: kleine Knoten, keine Labels, dezente Kanten. */
    public static FNetworkGraphStyler topology() {
        FNetworkGraphStyler s = laboratoryDark();
        s.nodeRadius = 5;
        s.nodeRadiusMax = 5;
        s.sizeByValue = false;
        s.edgeStrokeWidth = 1.2f;
        s.showLabels = false;
        s.showHoverPopup = true;
        return s;
    }
}
