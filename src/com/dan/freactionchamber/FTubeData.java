package com.dan.freactionchamber;

import java.awt.Color;

/**
 * Datensatz genau <b>eines</b> Reagenzglases in der {@link FReactionChamber}.
 *
 * <p>Bewusst mutierbar (JavaBean-Setter), damit die Komponente Werte live nachziehen kann;
 * Änderungen werden nicht selbst gemeldet — dafür ist das {@link FReactionChamberModel}
 * zuständig, das nach einem {@code setValue(...)} sein PropertyChange feuert.</p>
 *
 * <p>Java 8 kompatibel.</p>
 */
public class FTubeData {

    private String label;
    private double value;
    private FTubeCategory category;
    private Color liquidColorOverride;
    private String unit;

    /** Palette-tauglicher no-arg Konstruktor. */
    public FTubeData() {
        this("", 0d, FTubeCategory.NEUTRAL);
    }

    public FTubeData(String label, double value) {
        this(label, value, FTubeCategory.NEUTRAL);
    }

    public FTubeData(String label, double value, FTubeCategory category) {
        this.label = label == null ? "" : label;
        this.value = value;
        this.category = category == null ? FTubeCategory.NEUTRAL : category;
        this.unit = "";
    }

    /** Kurzbeschriftung unter dem Glas (z. B. "H2SO4", "Q1"). */
    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
    }

    /** Datenwert; wird über {@code minimum}/{@code maximum} der Kammer auf die Füllhöhe abgebildet. */
    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    /** Kategorie = Flüssigkeitsfarbe. */
    public FTubeCategory getCategory() {
        return category;
    }

    public void setCategory(FTubeCategory category) {
        this.category = category == null ? FTubeCategory.NEUTRAL : category;
    }

    /**
     * Optionale Einzelfarbe, die die Kategorie-Farbe überschreibt ({@code null} = Kategorie gilt).
     * Nützlich für Ampel-Färbung anhand von Grenzwerten statt anhand der Stoffklasse.
     */
    public Color getLiquidColorOverride() {
        return liquidColorOverride;
    }

    public void setLiquidColorOverride(Color liquidColorOverride) {
        this.liquidColorOverride = liquidColorOverride;
    }

    /** Einheit für Tooltip/Wertanzeige (z. B. "ml", "%"). Nie {@code null}. */
    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit == null ? "" : unit;
    }

    /** Effektive Flüssigkeitsfarbe: Override, sonst Kategorie-Mischfarbe. */
    public Color resolveLiquidColor() {
        return liquidColorOverride != null ? liquidColorOverride : category.blended(0.55f);
    }

    @Override
    public String toString() {
        return label + "=" + value + " (" + category + ")";
    }
}
