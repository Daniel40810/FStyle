package com.dan.fdatacrystal;

/**
 * Ein einzelner Datenpunkt im {@link FDataCrystal}-Mineralienkabinett.
 *
 * <p>Drei Dimensionen werden auf sichtbare Kristall-Eigenschaften abgebildet:
 * <ul>
 *   <li>{@link #value}   → <b>Größe/Höhe</b> des Kristalls (wächst/schrumpft animiert)</li>
 *   <li>{@link #category}→ <b>Farbe</b> (über {@link FCrystalPalette} auf eine Kategorie-Farbe gemappt)</li>
 *   <li>{@link #gloss}   → <b>Glanz</b> (Shininess/Specular; zweiter Datenwert, 0..1)</li>
 * </ul>
 * Reines JavaBean-Datenobjekt ohne eigenes Verhalten — die Animation lebt in {@link FDataCrystal}.</p>
 */
public class FCrystalDatum {

    private String label;
    private double value;
    private int category;
    private double gloss;

    public FCrystalDatum() {
        this("", 1.0, 0, 0.5);
    }

    public FCrystalDatum(String label, double value, int category, double gloss) {
        this.label = label;
        this.value = value;
        this.category = category;
        this.gloss = gloss;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    /** Datenwert → Kristallgröße (>= 0). */
    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    /** Kategorie-Index → Farbe über {@link FCrystalPalette}. */
    public int getCategory() {
        return category;
    }

    public void setCategory(int category) {
        this.category = category;
    }

    /** Zweiter Datenwert 0..1 → Glanz (Shininess/Specular). */
    public double getGloss() {
        return gloss;
    }

    public void setGloss(double gloss) {
        this.gloss = gloss;
    }
}
