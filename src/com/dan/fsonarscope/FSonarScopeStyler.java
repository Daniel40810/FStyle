package com.dan.fsonarscope;

/**
 * Wiederverwendbares Erscheinungs-Preset fuer {@link FSonarScope}. Setzt in einem Aufruf
 * Palette, Sweep-Verhalten, Relief und Overlays. Als JavaBean nutzbar (no-arg Konstruktor
 * plus public Felder/Setter), mutiert keine Models und startet keine Timer.
 */
public final class FSonarScopeStyler {

    public FSonarPalette palette = FSonarPalette.TURQUOISE;
    public int sweepPeriodMs = 4200;
    public float afterglowSeconds = 7.0f;
    public double beamWidthDeg = 26.0;
    public float reliefStrength = 1.0f;
    public int meshResolution = 96;
    public boolean showRangeRings = true;
    public int ringCount = 4;
    public boolean showBearingScale = true;
    public boolean showDepthContours = true;
    public double contourIntervalMeters = 25.0;
    public boolean showDetailCard = true;
    public boolean showReadout = true;
    public float glowStrength = 1.0f;

    public FSonarScopeStyler() {
    }

    public void apply(FSonarScope scope) {
        if (scope == null) {
            return;
        }
        scope.setPalette(palette);
        scope.setSweepPeriodMs(sweepPeriodMs);
        scope.setAfterglowSeconds(afterglowSeconds);
        scope.setBeamWidthDeg(beamWidthDeg);
        scope.setReliefStrength(reliefStrength);
        scope.setMeshResolution(meshResolution);
        scope.setShowRangeRings(showRangeRings);
        scope.setRingCount(ringCount);
        scope.setShowBearingScale(showBearingScale);
        scope.setShowDepthContours(showDepthContours);
        scope.setContourIntervalMeters(contourIntervalMeters);
        scope.setShowDetailCard(showDetailCard);
        scope.setShowReadout(showReadout);
        scope.setGlowStrength(glowStrength);
    }

    // ------------------------------------------------------------------
    // Presets
    // ------------------------------------------------------------------

    /** ReagenzglasBar-Standard: ruhiger Sweep, langes Nachleuchten, Tiefenlinien an. */
    public static FSonarScopeStyler reagenzglas() {
        return new FSonarScopeStyler();
    }

    /** Klassischer Radarschirm: Phosphorgruen, schneller Sweep, schmaler Kegel. */
    public static FSonarScopeStyler classicRadar() {
        FSonarScopeStyler s = new FSonarScopeStyler();
        s.palette = FSonarPalette.PHOSPHOR_GREEN;
        s.sweepPeriodMs = 2600;
        s.afterglowSeconds = 4.5f;
        s.beamWidthDeg = 16;
        s.showDepthContours = false;
        s.glowStrength = 1.25f;
        return s;
    }

    /** Vermessungsmodus: langsamer Sweep, starkes Relief, enge Tiefenlinien. */
    public static FSonarScopeStyler survey() {
        FSonarScopeStyler s = new FSonarScopeStyler();
        s.sweepPeriodMs = 7000;
        s.afterglowSeconds = 22f;
        s.beamWidthDeg = 34;
        s.reliefStrength = 1.6f;
        s.meshResolution = 140;
        s.contourIntervalMeters = 10;
        s.ringCount = 6;
        return s;
    }

    /** Bernstein-Variante mit weichem Glow fuer Praesentationen. */
    public static FSonarScopeStyler amber() {
        FSonarScopeStyler s = new FSonarScopeStyler();
        s.palette = FSonarPalette.AMBER;
        s.afterglowSeconds = 9f;
        s.glowStrength = 1.15f;
        return s;
    }
}
