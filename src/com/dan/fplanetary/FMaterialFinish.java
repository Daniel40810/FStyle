package com.dan.fplanetary;

/**
 * Materialstufe eines Planeten — das visuelle Vokabular, in dem FPlanetaryData die
 * Zielerreichung eines KPI erzählt: je besser der Wert, desto glatter und glänzender
 * die Oberfläche.
 *
 * <p>Von {@code ROUGH} (staubig, kein Glanzpunkt) bis {@code MIRROR} (lackiert,
 * enger heller Highlight plus Fresnel-Reflexion).</p>
 */
public enum FMaterialFinish {

    /** 0.00 – 0.20 — deutlich unter Ziel: staubig, matt, kein Glanzpunkt. */
    ROUGH("Kritisch", 2f, 0.24f, 0.90f, 0.02f, 0.00f),

    /** 0.20 – 0.45 — unter Ziel: matt, sehr breiter, schwacher Glanz. */
    MATTE("Unter Ziel", 8f, 0.20f, 0.85f, 0.10f, 0.00f),

    /** 0.45 – 0.70 — nahe Ziel: seidig, erkennbarer weicher Glanzpunkt. */
    SATIN("Nahe Ziel", 34f, 0.16f, 0.74f, 0.36f, 0.04f),

    /** 0.70 – 0.90 — Ziel erreicht: lackiert, klarer enger Glanzpunkt. */
    GLOSSY("Im Ziel", 96f, 0.13f, 0.62f, 0.72f, 0.10f),

    /** 0.90 – 1.00 — Ziel übertroffen: spiegelnd, harter Highlight plus Reflexion. */
    MIRROR("Übertroffen", 180f, 0.10f, 0.52f, 0.95f, 0.22f);

    /** Anzeigename für Legende und Tooltip. */
    public final String label;
    /** Phong-Glanzexponent. */
    public final float shininess;
    /** Ambient-Koeffizient. */
    public final float ambientK;
    /** Diffus-Koeffizient. */
    public final float diffuseK;
    /** Specular-Koeffizient. */
    public final float specularK;
    /** Reflexionsstärke (0 = aus) für den prozeduralen Himmel-Fallback. */
    public final float reflectivity;

    FMaterialFinish(String label, float shininess, float ambientK,
                    float diffuseK, float specularK, float reflectivity) {
        this.label = label;
        this.shininess = shininess;
        this.ambientK = ambientK;
        this.diffuseK = diffuseK;
        this.specularK = specularK;
        this.reflectivity = reflectivity;
    }

    /** Stufe für einen normierten KPI-Wert (0..1, wird geklemmt). */
    public static FMaterialFinish forValue(double value01) {
        double v = value01;
        if (v < 0d) {
            v = 0d;
        } else if (v > 1d) {
            v = 1d;
        }
        if (v < 0.20d) {
            return ROUGH;
        }
        if (v < 0.45d) {
            return MATTE;
        }
        if (v < 0.70d) {
            return SATIN;
        }
        if (v < 0.90d) {
            return GLOSSY;
        }
        return MIRROR;
    }
}
