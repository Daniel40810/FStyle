package com.dan.fnetworkflow;

import java.awt.Color;

/** Preset-Styler nach dem Model/Enum/Styler-Trennungsmuster der Bibliothek. */
public final class FNetworkFlowStyler {

    public Color backgroundDark = new Color(0x12141E);
    public Color flowLowColor = new Color(0x1FB05A);
    public Color flowMidColor = new Color(0xE8B32C);
    public Color flowHighColor = new Color(0xD8323C);
    public boolean showLabels = true;
    public boolean showLegend = true;
    public boolean showVehicles = true;
    public float widthScale = 1.0f;
    public int maxVehiclesPerSegment = 6;
    public double vehicleSpeedFactor = 1.0;

    public void apply(FNetworkFlowVisualizer v) {
        v.backgroundDark = backgroundDark;
        v.flowLowColor = flowLowColor;
        v.flowMidColor = flowMidColor;
        v.flowHighColor = flowHighColor;
        v.setShowLabels(showLabels);
        v.setShowLegend(showLegend);
        v.setShowVehicles(showVehicles);
        v.setWidthScale(widthScale);
        v.setMaxVehiclesPerSegment(maxVehiclesPerSegment);
        v.setVehicleSpeedFactor(vehicleSpeedFactor);
        v.repaint();
    }

    /** Standard-Look, dezenter Verkehr. */
    public static FNetworkFlowStyler laboratoryDark() {
        return new FNetworkFlowStyler();
    }

    /** Stoßzeit-Simulation: mehr Fahrzeuge, kräftigere Stau-Farben, langsamerer Verkehrsfluss. */
    public static FNetworkFlowStyler rushHour() {
        FNetworkFlowStyler s = new FNetworkFlowStyler();
        s.flowHighColor = new Color(0xE23A2E);
        s.maxVehiclesPerSegment = 12;
        s.vehicleSpeedFactor = 0.7;
        return s;
    }

    /** Übersichtsmodus ohne Fahrzeuge/Labels — für kleine Vorschau-Kacheln. */
    public static FNetworkFlowStyler overview() {
        FNetworkFlowStyler s = new FNetworkFlowStyler();
        s.showLabels = false;
        s.showVehicles = false;
        s.showLegend = false;
        return s;
    }
}
