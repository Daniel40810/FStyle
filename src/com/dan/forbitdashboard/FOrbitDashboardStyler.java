package com.dan.forbitdashboard;

import java.awt.Color;

/**
 * Aussehens-Preset für {@link FOrbitDashboard}.
 *
 * <pre>
 *   FOrbitDashboardStyler.showcase().apply(dashboard);
 * </pre>
 */
public class FOrbitDashboardStyler {

    // ---- Felder ------------------------------------------------------------

    public Color  backgroundColor    = new Color(0x0A0C14);
    public Color  orbitLineColor     = new Color(0x1A2040);
    public int    orbitLineAlpha     = 60;
    public int    minPlanetRadius    = 14;
    public int    maxPlanetRadius    = 44;
    public int    centerRadius       = 36;
    public double minOrbitRadius     = 70.0;
    public double orbitSpacing       = 68.0;
    public double baseOrbitSpeed     = 0.0006;  // rad/frame bei Basisgeschwindigkeit
    public double speedMultiplier    = 3.5;      // velocity-Einfluss auf Geschwindigkeit
    public int    trailLength        = 80;       // Schweif-Punkte
    public float  trailWidth         = 1.8f;
    public int    glowLayers         = 5;
    public double warnPulseSpeed     = 0.07;
    public double critPulseSpeed     = 0.14;
    public boolean showOrbitLines    = true;
    public boolean showTrail         = true;
    public boolean showLabels        = true;
    public boolean showValues        = true;
    public boolean showStarfield     = true;     // Hintergrundsterne
    public FOrbitMode orbitMode      = FOrbitMode.KEPLER;

    public FOrbitDashboardStyler() {}

    public void apply(FOrbitDashboard d) {
        d.setBackgroundColor(backgroundColor);
        d.setOrbitLineColor(orbitLineColor);
        d.setOrbitLineAlpha(orbitLineAlpha);
        d.setMinPlanetRadius(minPlanetRadius);
        d.setMaxPlanetRadius(maxPlanetRadius);
        d.setCenterRadius(centerRadius);
        d.setMinOrbitRadius(minOrbitRadius);
        d.setOrbitSpacing(orbitSpacing);
        d.setBaseOrbitSpeed(baseOrbitSpeed);
        d.setSpeedMultiplier(speedMultiplier);
        d.setTrailLength(trailLength);
        d.setTrailWidth(trailWidth);
        d.setGlowLayers(glowLayers);
        d.setWarnPulseSpeed(warnPulseSpeed);
        d.setCritPulseSpeed(critPulseSpeed);
        d.setShowOrbitLines(showOrbitLines);
        d.setShowTrail(showTrail);
        d.setShowLabels(showLabels);
        d.setShowValues(showValues);
        d.setShowStarfield(showStarfield);
        d.setOrbitMode(orbitMode);
    }

    // ---- Statische Presets -------------------------------------------------

    /** Standard Laboratory-Dark. */
    public static FOrbitDashboardStyler laboratoryDark() {
        return new FOrbitDashboardStyler();
    }

    /** Showcase — großer Stern, lange Schweife, lebhafte Kepler-Bewegung. */
    public static FOrbitDashboardStyler showcase() {
        FOrbitDashboardStyler s = new FOrbitDashboardStyler();
        s.minPlanetRadius  = 16;
        s.maxPlanetRadius  = 52;
        s.centerRadius     = 44;
        s.orbitSpacing     = 76;
        s.trailLength      = 120;
        s.trailWidth       = 2.2f;
        s.glowLayers       = 7;
        s.baseOrbitSpeed   = 0.0007;
        s.speedMultiplier  = 4.0;
        return s;
    }

    /** Kompakt — kleine Planeten, enge Bahnen, wenig Effekte. */
    public static FOrbitDashboardStyler compact() {
        FOrbitDashboardStyler s = new FOrbitDashboardStyler();
        s.minPlanetRadius  = 10;
        s.maxPlanetRadius  = 28;
        s.centerRadius     = 26;
        s.minOrbitRadius   = 50.0;
        s.orbitSpacing     = 48.0;
        s.trailLength      = 50;
        s.trailWidth       = 1.4f;
        s.glowLayers       = 3;
        return s;
    }

    /** Circular — einfache Kreisbahnen, übersichtlicher. */
    public static FOrbitDashboardStyler circular() {
        FOrbitDashboardStyler s = new FOrbitDashboardStyler();
        s.orbitMode        = FOrbitMode.CIRCULAR;
        s.baseOrbitSpeed   = 0.0008;
        s.trailLength      = 60;
        return s;
    }

    /** Spiral — viele Planeten ohne Überlappung. */
    public static FOrbitDashboardStyler spiral() {
        FOrbitDashboardStyler s = new FOrbitDashboardStyler();
        s.orbitMode        = FOrbitMode.SPIRAL;
        s.minOrbitRadius   = 55.0;
        s.orbitSpacing     = 42.0;
        return s;
    }

    /** Alarm-Modus — rote Töne, schnelle Pulse. */
    public static FOrbitDashboardStyler alarm() {
        FOrbitDashboardStyler s = new FOrbitDashboardStyler();
        s.backgroundColor  = new Color(0x100608);
        s.orbitLineColor   = new Color(0x300810);
        s.warnPulseSpeed   = 0.12;
        s.critPulseSpeed   = 0.22;
        s.baseOrbitSpeed   = 0.0010;
        return s;
    }
}
