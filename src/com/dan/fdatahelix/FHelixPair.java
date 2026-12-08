package com.dan.fdatahelix;

import java.awt.Color;
import java.io.Serializable;

/**
 * Ein Datenpunkt der Doppelhelix: zwei zusammengehörige Messwerte plus Label.
 *
 * <p>Ein Paar entspricht optisch einer Sprosse &mdash; links der Wert von
 * {@link FHelixStrand#A}, rechts der von {@link FHelixStrand#B}. Genau darin
 * liegt der Zweck der Komponente: paarweise Daten (Soll/Ist, Vorjahr/Aktuell)
 * bleiben visuell verbunden, statt in zwei getrennte Balkenreihen zu zerfallen.</p>
 *
 * <p>Setter mutieren still. Wurde das Paar bereits in ein
 * {@link DefaultFDataHelixModel} eingefügt, muss danach
 * {@link DefaultFDataHelixModel#fireDataChanged()} gerufen werden.</p>
 *
 * @author com.dan
 */
public class FHelixPair implements Serializable {

    private static final long serialVersionUID = 1L;

    private String label;
    private double valueA;
    private double valueB;
    private Color colorA;
    private Color colorB;
    private Object userObject;

    /** JavaBean-Konstruktor: beide Werte 0, kein Label. */
    public FHelixPair() {
        this(null, 0, 0);
    }

    public FHelixPair(String label, double valueA, double valueB) {
        this.label = label;
        this.valueA = valueA;
        this.valueB = valueB;
    }

    public String getLabel() { return label; }

    public void setLabel(String label) { this.label = label; }

    /** Wert des Strangs {@link FHelixStrand#A}. */
    public double getValueA() { return valueA; }

    public void setValueA(double valueA) { this.valueA = valueA; }

    /** Wert des Strangs {@link FHelixStrand#B}. */
    public double getValueB() { return valueB; }

    public void setValueB(double valueB) { this.valueB = valueB; }

    /** Individuelle Markerfarbe für Strang A; {@code null} = Farbe der Komponente. */
    public Color getColorA() { return colorA; }

    public void setColorA(Color colorA) { this.colorA = colorA; }

    /** Individuelle Markerfarbe für Strang B; {@code null} = Farbe der Komponente. */
    public Color getColorB() { return colorB; }

    public void setColorB(Color colorB) { this.colorB = colorB; }

    /** Beliebige Nutzlast (z. B. der Datensatz hinter dem Paar). */
    public Object getUserObject() { return userObject; }

    public void setUserObject(Object userObject) { this.userObject = userObject; }

    // ------------------------------------------------------------ Bequem-API

    /** Wert des angegebenen Strangs. */
    public double getValue(FHelixStrand strand) {
        return (strand == FHelixStrand.B) ? valueB : valueA;
    }

    public void setValue(FHelixStrand strand, double value) {
        if (strand == FHelixStrand.B) {
            valueB = value;
        } else {
            valueA = value;
        }
    }

    /** Individuelle Farbe des angegebenen Strangs oder {@code null}. */
    public Color getColor(FHelixStrand strand) {
        return (strand == FHelixStrand.B) ? colorB : colorA;
    }

    public void setColor(FHelixStrand strand, Color color) {
        if (strand == FHelixStrand.B) {
            colorB = color;
        } else {
            colorA = color;
        }
    }

    /** Differenz B &minus; A &mdash; bei Soll/Ist die Abweichung. */
    public double getDelta() {
        return valueB - valueA;
    }

    /**
     * Relative Abweichung {@code (B - A) / |A|}. Liefert 0, wenn A praktisch
     * null ist &mdash; eine Division gegen 0 wäre hier keine sinnvolle Aussage,
     * sondern nur eine Unendlichkeit im Tooltip.
     */
    public double getRelativeDelta() {
        double base = Math.abs(valueA);
        return (base < 1e-12) ? 0.0 : (valueB - valueA) / base;
    }

    /** Anzeigetext: Label, sonst eine Kurzform beider Werte. */
    public String displayName() {
        return (label != null && !label.isEmpty()) ? label : (valueA + " / " + valueB);
    }

    @Override
    public String toString() {
        return "FHelixPair[" + displayName() + ": A=" + valueA + ", B=" + valueB + "]";
    }
}
