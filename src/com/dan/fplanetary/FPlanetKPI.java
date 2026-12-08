package com.dan.fplanetary;

import java.awt.Color;

/**
 * Ein KPI als Planet. Der normierte {@link #getValue() Wert} (0..1 = Zielerreichung)
 * bestimmt das Material, das {@link #getWeight() Gewicht} den Kugelradius, die
 * {@link #getEccentricity() Exzentrizität} und {@link #getInclination() Inklination}
 * die Bahnform.
 *
 * <p>Reiner JavaBean-Datencontainer: kein Painting, keine Timer, keine Listener.
 * Änderungen propagiert das {@link FPlanetaryModel}.</p>
 */
public class FPlanetKPI {

    private String name = "KPI";
    private String category = "";
    private String unit = "";

    private double value = 0.5d;      // normierte Zielerreichung 0..1
    private double rawValue = 0d;     // Rohwert für Anzeige
    private double targetValue = 0d;  // Zielwert für Anzeige
    private double weight = 0.5d;     // 0..1 -> Kugelradius

    private Color color;              // null => Styler leitet Farbe ab

    // --- Bahnelemente (Kepler) -------------------------------------------------
    private double semiMajorAxis = 0d;      // 0 => Styler vergibt nach Index
    private double eccentricity = 0.12d;    // 0 = Kreis
    private double inclination = 0d;        // rad, Bahnneigung gegen Referenzebene
    private double ascendingNode = 0d;      // rad, Knotenlänge
    private double periapsisArg = 0d;       // rad, Argument der Periapsis
    private double meanAnomalyEpoch = 0d;   // rad, mittlere Anomalie zu t=0

    public FPlanetKPI() {
    }

    public FPlanetKPI(String name, double value) {
        this.name = name;
        this.value = clamp01(value);
    }

    public FPlanetKPI(String name, double value, double weight, Color color) {
        this.name = name;
        this.value = clamp01(value);
        this.weight = clamp01(weight);
        this.color = color;
    }

    // --- Stammdaten ------------------------------------------------------------

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    /** Normierte Zielerreichung 0..1 — steuert das Material. */
    public double getValue() { return value; }
    public void setValue(double value) { this.value = clamp01(value); }

    public double getRawValue() { return rawValue; }
    public void setRawValue(double rawValue) { this.rawValue = rawValue; }

    public double getTargetValue() { return targetValue; }
    public void setTargetValue(double targetValue) { this.targetValue = targetValue; }

    /** Relatives Gewicht 0..1 — steuert den Kugelradius. */
    public double getWeight() { return weight; }
    public void setWeight(double weight) { this.weight = clamp01(weight); }

    /** Kategoriefarbe; {@code null} überlässt die Wahl dem {@link FPlanetaryStyler}. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    // --- Bahnelemente ----------------------------------------------------------

    /** Große Halbachse in Weltkoordinaten; {@code <= 0} => Styler vergibt nach Index. */
    public double getSemiMajorAxis() { return semiMajorAxis; }
    public void setSemiMajorAxis(double a) { this.semiMajorAxis = a; }

    public double getEccentricity() { return eccentricity; }
    public void setEccentricity(double e) {
        this.eccentricity = e < 0d ? 0d : (e > 0.85d ? 0.85d : e);
    }

    public double getInclination() { return inclination; }
    public void setInclination(double radians) { this.inclination = radians; }

    public double getAscendingNode() { return ascendingNode; }
    public void setAscendingNode(double radians) { this.ascendingNode = radians; }

    public double getPeriapsisArg() { return periapsisArg; }
    public void setPeriapsisArg(double radians) { this.periapsisArg = radians; }

    public double getMeanAnomalyEpoch() { return meanAnomalyEpoch; }
    public void setMeanAnomalyEpoch(double radians) { this.meanAnomalyEpoch = radians; }

    // --- Abgeleitet ------------------------------------------------------------

    /** Materialstufe aus dem normierten Wert. */
    public FMaterialFinish getFinish() {
        return FMaterialFinish.forValue(value);
    }

    @Override
    public String toString() {
        return name + " (" + Math.round(value * 100d) + "%)";
    }

    private static double clamp01(double v) {
        return v < 0d ? 0d : (v > 1d ? 1d : v);
    }
}
