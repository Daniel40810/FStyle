package com.dan.fseachart;

import com.dan.rayphong.Vec3;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FSeaChart3D}: Sonnenstand (Azimut/Elevation
 * des Streiflichts), Licht-/Ambientfarben, Wasser- und Tiefenpalette, Land-Farbrampe und
 * Hintergrundverlauf. Hält die Komponente selbst schlank — die Palette lebt hier.
 * <p>
 * Als JavaBean nutzbar (no-arg Konstruktor + Getter/Setter). Statische Presets liefern
 * fertige Stimmungen; {@link #apply(FSeaChart3D)} setzt den Styler auf eine Komponente.
 *
 * @author com.dan
 */
public final class FSeaChartStyler {

    // Streiflicht der tiefstehenden Sonne (Azimut aus dem Nordwesten, flache Elevation).
    private float sunAzimuthDeg = 315f;
    private float sunElevationDeg = 12f;
    private Color sunColor = new Color(0xFF, 0xE4, 0xB0);
    private float sunIntensity = 1.7f;

    private Color ambientColor = new Color(0x2A, 0x36, 0x52);
    private float ambientIntensity = 0.5f;

    private Color backgroundTop = new Color(0x0B, 0x12, 0x1C);
    private Color backgroundBottom = new Color(0x22, 0x33, 0x47);

    // Wasser.
    private Color waterSurfaceColor = new Color(0x1B, 0x6E, 0x8C);
    private Color waterDeepColor = new Color(0x05, 0x1E, 0x2B);
    private float waterAlpha = 0.60f;
    private float waterShininess = 64f;
    private Color glintColor = new Color(0xFF, 0xF3, 0xD6);

    // Meeresboden (flach → tief eingefärbt).
    private Color shallowSeabedColor = new Color(0xBC, 0xA6, 0x6E);
    private float depthFadeMeters = 13f;

    // Land-Farbrampe (Wasserlinie → Marsch → Düne/Fels).
    private Color shoreColor = new Color(0xCB, 0xB4, 0x7C);
    private Color landLowColor = new Color(0x5C, 0x7B, 0x3C);
    private Color landHighColor = new Color(0x8C, 0x84, 0x74);

    public FSeaChartStyler() {
    }

    // ---- statische Presets ------------------------------------------

    /** Standard: tiefstehende Abendsonne, kühles Wasser, plastische Steilküsten. */
    public static FSeaChartStyler nauticalDusk() {
        return new FSeaChartStyler();
    }

    /** Heller Tag: hohe, neutrale Sonne, klareres Wasser. */
    public static FSeaChartStyler brightDay() {
        FSeaChartStyler s = new FSeaChartStyler();
        s.sunElevationDeg = 42f;
        s.sunColor = new Color(0xFF, 0xF6, 0xE6);
        s.sunIntensity = 1.9f;
        s.ambientColor = new Color(0x3A, 0x48, 0x60);
        s.ambientIntensity = 0.62f;
        s.backgroundTop = new Color(0x14, 0x24, 0x38);
        s.backgroundBottom = new Color(0x3A, 0x55, 0x70);
        s.waterSurfaceColor = new Color(0x2A, 0x8C, 0xA8);
        s.waterAlpha = 0.52f;
        return s;
    }

    /** Vermessungs-Look: monochrome Blaugrautöne, wenig Sättigung, hoher Kontrast. */
    public static FSeaChartStyler monochromeSurvey() {
        FSeaChartStyler s = new FSeaChartStyler();
        s.sunColor = new Color(0xE8, 0xEE, 0xF4);
        s.ambientColor = new Color(0x2E, 0x38, 0x44);
        s.waterSurfaceColor = new Color(0x35, 0x50, 0x62);
        s.waterDeepColor = new Color(0x0A, 0x14, 0x1C);
        s.shallowSeabedColor = new Color(0x8A, 0x93, 0x9C);
        s.shoreColor = new Color(0xB6, 0xBD, 0xC4);
        s.landLowColor = new Color(0x6C, 0x77, 0x80);
        s.landHighColor = new Color(0x9A, 0xA2, 0xAA);
        return s;
    }

    /** Setzt diesen Styler auf die Komponente (und löst ein Neu-Rendern aus). */
    public void apply(FSeaChart3D chart) {
        chart.setStyler(this);
    }

    // ---- abgeleitete Werte für den Renderer -------------------------

    /** Normierte Richtung von der Oberfläche <b>zur</b> Sonne (Welt-Raum). */
    public Vec3 sunDirection() {
        double az = Math.toRadians(sunAzimuthDeg);
        double el = Math.toRadians(sunElevationDeg);
        float cosEl = (float) Math.cos(el);
        // Azimut 0 = Nord (+Z), 90 = Ost (+X); Elevation hebt nach +Y.
        float x = cosEl * (float) Math.sin(az);
        float z = cosEl * (float) Math.cos(az);
        float y = (float) Math.sin(el);
        return new Vec3(x, y, z).normalize();
    }

    // ---- JavaBean-Getter/Setter -------------------------------------

    public float getSunAzimuthDeg() {
        return sunAzimuthDeg;
    }

    public void setSunAzimuthDeg(float v) {
        this.sunAzimuthDeg = v;
    }

    public float getSunElevationDeg() {
        return sunElevationDeg;
    }

    public void setSunElevationDeg(float v) {
        this.sunElevationDeg = v;
    }

    public Color getSunColor() {
        return sunColor;
    }

    public void setSunColor(Color c) {
        this.sunColor = c;
    }

    public float getSunIntensity() {
        return sunIntensity;
    }

    public void setSunIntensity(float v) {
        this.sunIntensity = v;
    }

    public Color getAmbientColor() {
        return ambientColor;
    }

    public void setAmbientColor(Color c) {
        this.ambientColor = c;
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float v) {
        this.ambientIntensity = v;
    }

    public Color getBackgroundTop() {
        return backgroundTop;
    }

    public void setBackgroundTop(Color c) {
        this.backgroundTop = c;
    }

    public Color getBackgroundBottom() {
        return backgroundBottom;
    }

    public void setBackgroundBottom(Color c) {
        this.backgroundBottom = c;
    }

    public Color getWaterSurfaceColor() {
        return waterSurfaceColor;
    }

    public void setWaterSurfaceColor(Color c) {
        this.waterSurfaceColor = c;
    }

    public Color getWaterDeepColor() {
        return waterDeepColor;
    }

    public void setWaterDeepColor(Color c) {
        this.waterDeepColor = c;
    }

    public float getWaterAlpha() {
        return waterAlpha;
    }

    public void setWaterAlpha(float v) {
        this.waterAlpha = clamp01(v);
    }

    public float getWaterShininess() {
        return waterShininess;
    }

    public void setWaterShininess(float v) {
        this.waterShininess = Math.max(1f, v);
    }

    public Color getGlintColor() {
        return glintColor;
    }

    public void setGlintColor(Color c) {
        this.glintColor = c;
    }

    public Color getShallowSeabedColor() {
        return shallowSeabedColor;
    }

    public void setShallowSeabedColor(Color c) {
        this.shallowSeabedColor = c;
    }

    public float getDepthFadeMeters() {
        return depthFadeMeters;
    }

    public void setDepthFadeMeters(float v) {
        this.depthFadeMeters = Math.max(0.5f, v);
    }

    public Color getShoreColor() {
        return shoreColor;
    }

    public void setShoreColor(Color c) {
        this.shoreColor = c;
    }

    public Color getLandLowColor() {
        return landLowColor;
    }

    public void setLandLowColor(Color c) {
        this.landLowColor = c;
    }

    public Color getLandHighColor() {
        return landHighColor;
    }

    public void setLandHighColor(Color c) {
        this.landHighColor = c;
    }

    private static float clamp01(float v) {
        if (v < 0f) {
            return 0f;
        }
        if (v > 1f) {
            return 1f;
        }
        return v;
    }
}
