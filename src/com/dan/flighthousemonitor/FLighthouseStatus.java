package com.dan.flighthousemonitor;

import java.awt.Color;

/**
 * Systemzustand des {@link FLighthouseMonitor}. Der Zustand kodiert sich visuell
 * über <b>drei</b> unabhängige Kanäle, damit die Komponente aus zehn Metern
 * Entfernung lesbar bleibt:
 *
 * <ul>
 *   <li><b>Blinkfrequenz</b> — {@link #getBlinkPeriodMs()}: ruhig = langsames,
 *       weiches Pulsen; kritisch = hektisches Stroboskop.</li>
 *   <li><b>Strahlfarbe</b> — {@link #getBeamColor()}: Türkis → Grün → Amber → Rot.</li>
 *   <li><b>Nebeldichte</b> — {@link #getFogDensity()}: bei schlechten Kennzahlen
 *       verdichtet sich der Nebel-Layer und schluckt die Szene.</li>
 * </ul>
 *
 * <p>Zusätzlich steuert {@link #getRotationSpeed()} die Umlaufgeschwindigkeit des
 * Lichtkegels — je kritischer, desto hektischer streicht der Strahl.</p>
 *
 * @author com.dan
 */
public enum FLighthouseStatus {

    /** Alles ruhig — langsames, weiches Türkis-Blinken, klare Sicht. */
    CALM("Ruhig", new Color(0x00, 0xB5, 0xAD), 2600, 0.14f, 0.55f),

    /** Leicht erhöhte Werte — schnelleres Grün, dünner Dunst. */
    ELEVATED("Erhöht", new Color(0x2F, 0xD4, 0x8A), 1600, 0.30f, 0.85f),

    /** Warnung — Amber, spürbar hektischer, deutlicher Nebel. */
    WARNING("Warnung", new Color(0xF2, 0xA9, 0x3B), 880, 0.55f, 1.30f),

    /** Kritisch — hektisches Rot, dichter Nebel, schnelle Rotation. */
    CRITICAL("Kritisch", new Color(0xE0, 0x3A, 0x3A), 360, 0.86f, 2.10f);

    private final String label;
    private final Color beamColor;
    private final int blinkPeriodMs;
    private final float fogDensity;
    private final float rotationSpeed;

    FLighthouseStatus(String label, Color beamColor, int blinkPeriodMs,
                      float fogDensity, float rotationSpeed) {
        this.label = label;
        this.beamColor = beamColor;
        this.blinkPeriodMs = blinkPeriodMs;
        this.fogDensity = fogDensity;
        this.rotationSpeed = rotationSpeed;
    }

    /** Anzeigename für HUD und Tooltips. */
    public String getLabel() {
        return label;
    }

    /** Farbe des Volumenstrahls und der Laterne. */
    public Color getBeamColor() {
        return beamColor;
    }

    /** Dauer eines vollen Blink-Zyklus in Millisekunden. */
    public int getBlinkPeriodMs() {
        return blinkPeriodMs;
    }

    /** Basis-Nebeldichte 0..1. */
    public float getFogDensity() {
        return fogDensity;
    }

    /** Umläufe des Lichtkegels pro Sekunde (Faktor, 1.0 ≈ 1 Umlauf / 6 s). */
    public float getRotationSpeed() {
        return rotationSpeed;
    }

    /** {@code true}, wenn der Zustand Aufmerksamkeit verlangt (WARNING oder CRITICAL). */
    public boolean isAlarming() {
        return this == WARNING || this == CRITICAL;
    }

    /**
     * Leitet den Zustand aus einer Gesundheits-Kennzahl ab.
     *
     * @param health01 1.0 = alles gesund, 0.0 = totaler Ausfall
     */
    public static FLighthouseStatus fromHealth(double health01) {
        if (health01 >= 0.85) return CALM;
        if (health01 >= 0.60) return ELEVATED;
        if (health01 >= 0.30) return WARNING;
        return CRITICAL;
    }
}
