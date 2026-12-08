package com.dan.fspectrometer;

/**
 * Eine Spektrallinie.
 *
 * <p>Der {@link #getWavelength() Wert} ist im Normalfall die Wellenlänge in
 * Nanometern. In den Modi {@link FValueMapping#LINEAR} und
 * {@link FValueMapping#LOGARITHMIC} wird er als beliebiger Datenwert gelesen und
 * auf den dargestellten Spektralbereich abgebildet.</p>
 *
 * <p>Die {@link #getIntensity() Intensität} steuert Helligkeit, Leuchthof und
 * Höhe des Peaks in der Intensitätskurve &mdash; eine Farbe wird nicht
 * angegeben, die folgt aus der Wellenlänge.</p>
 *
 * <p>Direkte Setter benachrichtigen das Model <b>nicht</b>. Zur Laufzeit
 * {@link DefaultFSpectrometerModel#setLineIntensity(int, double)} benutzen.</p>
 *
 * @author com.dan
 */
public class FSpectralLine {

    private String label      = "";
    private double wavelength = 550.0;
    private double intensity  = 1.0;
    private double width      = 1.0;
    private String annotation = null;

    public FSpectralLine() { }

    public FSpectralLine(String label, double wavelength) {
        setLabel(label);
        this.wavelength = wavelength;
    }

    public FSpectralLine(String label, double wavelength, double intensity) {
        this(label, wavelength);
        setIntensity(intensity);
    }

    public FSpectralLine(String label, double wavelength, double intensity, double width) {
        this(label, wavelength, intensity);
        setWidth(width);
    }

    /** Bezeichnung, üblicherweise das Element: {@code "H&alpha;"}, {@code "Na D2"}. */
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Wellenlänge in Nanometern &mdash; oder Datenwert je nach {@link FValueMapping}. */
    public double getWavelength() { return wavelength; }
    public void setWavelength(double wavelength) { this.wavelength = wavelength; }

    /** Relative Intensität 0.0&ndash;1.0. */
    public double getIntensity() { return intensity; }
    public void setIntensity(double intensity) {
        this.intensity = intensity < 0 ? 0 : (intensity > 1 ? 1 : intensity);
    }

    /** Linienbreite als Vielfaches der Grundschärfe; 1.0 ist scharf. */
    public double getWidth() { return width; }
    public void setWidth(double width) {
        this.width = width < 0.1 ? 0.1 : (width > 20 ? 20 : width);
    }

    /** Optionale Zusatzzeile im Popup, z.&nbsp;B. der Übergang. */
    public String getAnnotation() { return annotation; }
    public void setAnnotation(String annotation) { this.annotation = annotation; }

    @Override
    public String toString() {
        return "FSpectralLine[" + label + " @ " + wavelength + " nm]";
    }
}
