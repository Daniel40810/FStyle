package com.dan.ftidalgauge;

/**
 * Anzeigemodus des {@link FTidalGauge}.
 *
 * @author com.dan
 */
public enum FTidalViewMode {

    /** Pegelhaus links, Tidenkurve rechts (Standard). */
    SCENE_AND_CURVE("Pegelhaus + Tidenkurve"),

    /** Nur die Tidenkurve &mdash; fuer schmale Dashboards. */
    CURVE_ONLY("Nur Tidenkurve"),

    /** Nur das Pegelhaus mit Messlatte &mdash; als kompakte Statusanzeige. */
    SCENE_ONLY("Nur Pegelhaus");

    private final String displayName;

    FTidalViewMode(String displayName) { this.displayName = displayName; }

    public String getDisplayName() { return displayName; }

    /** {@code true}, wenn die 3D-Szene sichtbar ist. */
    public boolean showsScene() { return this != CURVE_ONLY; }

    /** {@code true}, wenn das Kurvendiagramm sichtbar ist. */
    public boolean showsCurve() { return this != SCENE_ONLY; }

    @Override
    public String toString() { return displayName; }
}
