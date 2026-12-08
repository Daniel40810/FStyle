package com.dan.fspectrumpicker;

import com.dan.ficons.FIconType;

import java.awt.Color;

/**
 * Ein Auswahleintrag der {@link FSpectrumPicker} &mdash; die "Emissionslinie" im
 * Spektralbalken.
 *
 * <p>Trägt eine Wellenlänge in nm (bestimmt die Position auf der Skala und in der
 * Palette {@link FSpectrumPalette#SPECTRAL} auch die Farbe) sowie eine
 * Intensität {@code 0..1} (bestimmt Linienhöhe und Peak im Intensitätsdiagramm).
 * Ist keine Wellenlänge gesetzt ({@link Double#NaN}), verteilt das Model die
 * Einträge gleichmäßig über die Skala.</p>
 *
 * <p>JavaBean-konform mit public no-arg Konstruktor und Fluent-API.</p>
 *
 * @author com.dan
 */
public class FSpectralEntry {

    private String    label      = "";
    private Object    value;
    private String    detail;
    private FIconType icon;
    private Color     color;
    private double    wavelength = Double.NaN;
    private double    intensity  = 0.75;
    private double    width      = 1.0;
    private String    band;
    private boolean   enabled    = true;

    // ============================================================ Konstruktoren

    public FSpectralEntry() { }

    public FSpectralEntry(String label) {
        this(label, label, Double.NaN);
    }

    public FSpectralEntry(String label, Object value) {
        this(label, value, Double.NaN);
    }

    public FSpectralEntry(String label, Object value, double wavelength) {
        this.label = label == null ? "" : label;
        this.value = value;
        setWavelength(wavelength);
    }

    public FSpectralEntry(String label, Object value, double wavelength, double intensity) {
        this(label, value, wavelength);
        setIntensity(intensity);
    }

    // ============================================================ Fluent-API

    public FSpectralEntry withDetail(String detail) {
        this.detail = detail;
        return this;
    }

    public FSpectralEntry withIcon(FIconType icon) {
        this.icon = icon;
        return this;
    }

    public FSpectralEntry withColor(Color color) {
        this.color = color;
        return this;
    }

    public FSpectralEntry withWavelength(double nm) {
        setWavelength(nm);
        return this;
    }

    public FSpectralEntry withIntensity(double i) {
        setIntensity(i);
        return this;
    }

    /** Setzt die Linienbreite (Peak-Breite im Diagramm) und gibt {@code this} zurück. */
    public FSpectralEntry withWidth(double w) {
        setWidth(w);
        return this;
    }

    /** Setzt die Bandzugehörigkeit (Gruppenname) und gibt {@code this} zurück. */
    public FSpectralEntry withBand(String band) {
        this.band = band;
        return this;
    }

    // ============================================================ Properties

    /** Sichtbare Beschriftung. */
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Nutzwert; fällt auf {@link #getLabel()} zurück, wenn nicht gesetzt. */
    public Object getValue() { return value != null ? value : label; }
    public void setValue(Object value) { this.value = value; }

    /** Zweite Zeile im Chip und im Readout (optional). */
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    /** Optionales Glyph über der Linie. */
    public FIconType getIcon() { return icon; }
    public void setIcon(FIconType icon) { this.icon = icon; }

    /** Eigenfarbe; {@code null} überlässt die Farbe der Palette. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    /** Wellenlänge in nm oder {@link Double#NaN} für automatische Verteilung. */
    public double getWavelength() { return wavelength; }
    public void setWavelength(double nm) {
        this.wavelength = (Double.isNaN(nm) || Double.isInfinite(nm))
                ? Double.NaN : Math.max(0.0, nm);
    }

    /** {@code true}, wenn eine echte Wellenlänge hinterlegt ist. */
    public boolean hasWavelength() { return !Double.isNaN(wavelength); }

    /** Relative Linienstärke 0..1. */
    public double getIntensity() { return intensity; }
    public void setIntensity(double i) {
        this.intensity = i < 0.0 ? 0.0 : (i > 1.0 ? 1.0 : i);
    }

    /** Peak-Breite im Intensitätsdiagramm, sinnvoll 0.25&ndash;4.0. */
    public double getWidth() { return width; }
    public void setWidth(double w) {
        this.width = w < 0.25 ? 0.25 : (w > 4.0 ? 4.0 : w);
    }

    /** Optionale Gruppenzugehörigkeit (siehe {@link FSpectrumBand}). */
    public String getBand() { return band; }
    public void setBand(String band) { this.band = band; }

    /** Deaktivierte Linien werden gezeichnet, sind aber nicht wählbar. */
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /** {@code true}, wenn {@code needle} (bereits kleingeschrieben) passt. */
    public boolean matches(String needle) {
        if (needle == null || needle.length() == 0) return true;
        if (label.toLowerCase().contains(needle)) return true;
        if (detail != null && detail.toLowerCase().contains(needle)) return true;
        if (band != null && band.toLowerCase().contains(needle)) return true;
        // Ziffern im Filter auch gegen die Wellenlänge prüfen ("589" findet Natrium-D)
        return hasWavelength() && String.valueOf(Math.round(wavelength)).contains(needle);
    }

    @Override
    public String toString() { return label; }
}
