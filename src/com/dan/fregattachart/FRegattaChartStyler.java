package com.dan.fregattachart;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FRegattaChart}. Setzt Bahn,
 * Wellen, Kameralage und Detailgrad in einem Aufruf und hält die Komponente selbst
 * schlank. Der Styler mutiert kein Model und startet keine Timer.
 */
public class FRegattaChartStyler {

    private FRegattaCourse course = FRegattaCourse.STRAIGHT;
    private float courseLength = 24f;
    private float laneWidth = 2.7f;
    private float waveAmplitude = 0.22f;
    private float waveSpeed = 1.0f;
    private float sailBulgeScale = 110f;
    private float minSailBulge = 0.10f;
    private float heelAngle = 0.30f;
    private float boatScale = 1f;
    private float renderScale = 0.75f;
    private float ambientIntensity = 0.42f;
    private float yaw = -0.42f;
    private float pitch = 0.30f;
    private float zoom = 1f;
    private int targetFps = 24;
    private boolean showWake = true;
    private boolean showBuoys = true;
    private boolean showShadows = true;
    private boolean showJib = true;
    private boolean showRanking = true;
    private Color waterColor = null;

    public FRegattaChartStyler() {
    }

    public void apply(FRegattaChart chart) {
        if (chart == null) {
            return;
        }
        chart.setCourse(course);
        chart.setCourseLength(courseLength);
        chart.setLaneWidth(laneWidth);
        chart.setWaveAmplitude(waveAmplitude);
        chart.setWaveSpeed(waveSpeed);
        chart.setSailBulgeScale(sailBulgeScale);
        chart.setMinSailBulge(minSailBulge);
        chart.setHeelAngle(heelAngle);
        chart.setBoatScale(boatScale);
        chart.setRenderScale(renderScale);
        chart.setAmbientIntensity(ambientIntensity);
        chart.setYaw(yaw);
        chart.setPitch(pitch);
        chart.setZoom(zoom);
        chart.setTargetFps(targetFps);
        chart.setShowWake(showWake);
        chart.setShowBuoys(showBuoys);
        chart.setShowShadows(showShadows);
        chart.setShowJib(showJib);
        chart.setShowRanking(showRanking);
        chart.setWaterColor(waterColor);
    }

    // ---- Presets ------------------------------------------------------

    /** Ruhiges Küstenrevier — Standardlook für Verkaufs- und Team-Rankings. */
    public static FRegattaChartStyler regatta() {
        return new FRegattaChartStyler();
    }

    /** Frische Brise: höhere Wellen, mehr Krängung, deutlich reagierende Segel. */
    public static FRegattaChartStyler freshBreeze() {
        FRegattaChartStyler s = new FRegattaChartStyler();
        s.waveAmplitude = 0.38f;
        s.waveSpeed = 1.45f;
        s.sailBulgeScale = 150f;
        s.heelAngle = 0.42f;
        s.course = FRegattaCourse.SERPENTINE;
        s.pitch = 0.28f;
        return s;
    }

    /** Spiegelglattes Wasser, flache Kamera — ruhige Präsentationsansicht. */
    public static FRegattaChartStyler flatCalm() {
        FRegattaChartStyler s = new FRegattaChartStyler();
        s.waveAmplitude = 0.07f;
        s.waveSpeed = 0.45f;
        s.heelAngle = 0.16f;
        s.pitch = 0.20f;
        s.zoom = 1.05f;
        return s;
    }

    /** Sparsame Variante für schwache Rechner: kleinere Renderauflösung, weniger Details. */
    public static FRegattaChartStyler performance() {
        FRegattaChartStyler s = new FRegattaChartStyler();
        s.renderScale = 0.55f;
        s.targetFps = 24;
        s.showShadows = false;
        s.showJib = false;
        s.waveAmplitude = 0.16f;
        return s;
    }

    /** Nachtregatta: dunkles, kühles Wasser passend zum Laboratory-Dark-Theme. */
    public static FRegattaChartStyler nightRace() {
        FRegattaChartStyler s = new FRegattaChartStyler();
        s.waterColor = FColors.darken(FColors.blend(FTheme.getInstance().getSurface(),
                FTheme.getInstance().getPrimary(), 0.35f), 0.35f);
        s.ambientIntensity = 0.28f;
        s.waveAmplitude = 0.26f;
        return s;
    }

    // ---- Properties ---------------------------------------------------

    public FRegattaCourse getCourse() { return course; }
    public void setCourse(FRegattaCourse course) { this.course = course; }

    public float getCourseLength() { return courseLength; }
    public void setCourseLength(float v) { this.courseLength = v; }

    public float getLaneWidth() { return laneWidth; }
    public void setLaneWidth(float v) { this.laneWidth = v; }

    public float getWaveAmplitude() { return waveAmplitude; }
    public void setWaveAmplitude(float v) { this.waveAmplitude = v; }

    public float getWaveSpeed() { return waveSpeed; }
    public void setWaveSpeed(float v) { this.waveSpeed = v; }

    public float getSailBulgeScale() { return sailBulgeScale; }
    public void setSailBulgeScale(float v) { this.sailBulgeScale = v; }

    public float getMinSailBulge() { return minSailBulge; }
    public void setMinSailBulge(float v) { this.minSailBulge = v; }

    public float getHeelAngle() { return heelAngle; }
    public void setHeelAngle(float v) { this.heelAngle = v; }

    public float getBoatScale() { return boatScale; }
    public void setBoatScale(float v) { this.boatScale = v; }

    public float getRenderScale() { return renderScale; }
    public void setRenderScale(float v) { this.renderScale = v; }

    public float getAmbientIntensity() { return ambientIntensity; }
    public void setAmbientIntensity(float v) { this.ambientIntensity = v; }

    public float getYaw() { return yaw; }
    public void setYaw(float v) { this.yaw = v; }

    public float getPitch() { return pitch; }
    public void setPitch(float v) { this.pitch = v; }

    public float getZoom() { return zoom; }
    public void setZoom(float v) { this.zoom = v; }

    public int getTargetFps() { return targetFps; }
    public void setTargetFps(int v) { this.targetFps = v; }

    public boolean isShowWake() { return showWake; }
    public void setShowWake(boolean v) { this.showWake = v; }

    public boolean isShowBuoys() { return showBuoys; }
    public void setShowBuoys(boolean v) { this.showBuoys = v; }

    public boolean isShowShadows() { return showShadows; }
    public void setShowShadows(boolean v) { this.showShadows = v; }

    public boolean isShowJib() { return showJib; }
    public void setShowJib(boolean v) { this.showJib = v; }

    public boolean isShowRanking() { return showRanking; }
    public void setShowRanking(boolean v) { this.showRanking = v; }

    public Color getWaterColor() { return waterColor; }
    public void setWaterColor(Color c) { this.waterColor = c; }
}
