package com.dan.fchromatograph;

import java.awt.Color;

/**
 * Eine einzelne Bande in einer Gelspur.
 *
 * <p>Der {@link #getValue() Wert} bestimmt über den
 * {@link FMigrationMode} die Laufweite, die {@link #getIntensity() Intensität}
 * Dicke und Deckkraft der Bande. Bleibt {@link #getColor() color} auf
 * {@code null}, färbt der {@link FGelStain} des Gels.</p>
 *
 * <p>Direkte Setter benachrichtigen das Model <b>nicht</b>. Für Änderungen zur
 * Laufzeit {@link DefaultFChromatographModel#setBandValue(int, int, double)}
 * benutzen.</p>
 *
 * @author com.dan
 */
public class FGelBand {

    private String label      = "";
    private double value      = 0;
    private double intensity  = 1.0;
    private Color  color      = null;
    private String annotation = null;

    public FGelBand() { }

    public FGelBand(String label, double value) {
        setLabel(label);
        this.value = value;
    }

    public FGelBand(String label, double value, double intensity) {
        this(label, value);
        setIntensity(intensity);
    }

    public FGelBand(String label, double value, double intensity, Color color) {
        this(label, value, intensity);
        this.color = color;
    }

    /** Beschriftung im Popup, z.&nbsp;B. &bdquo;Aktin&ldquo; oder &bdquo;550&nbsp;bp&ldquo;. */
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Datenwert &mdash; Grundlage der Laufweite. */
    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }

    /** Bandenstärke 0.0&ndash;1.0; steuert Deckkraft, Dicke und Leuchten. */
    public double getIntensity() { return intensity; }
    public void setIntensity(double intensity) {
        this.intensity = intensity < 0 ? 0 : (intensity > 1 ? 1 : intensity);
    }

    /** Eigene Farbe oder {@code null} für die Färbung des Gels. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    /** Optionale Zusatzzeile im Popup. */
    public String getAnnotation() { return annotation; }
    public void setAnnotation(String annotation) { this.annotation = annotation; }

    @Override
    public String toString() {
        return "FGelBand[" + label + " = " + value + "]";
    }
}
