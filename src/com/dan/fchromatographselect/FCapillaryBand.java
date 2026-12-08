package com.dan.fchromatographselect;

import com.dan.ficons.FIconType;

import java.awt.Color;

/**
 * Ein Auswahleintrag der {@link FChromatographSelect} &mdash; die "Bande", die
 * sich beim Entwickeln auf der Säule herausbildet.
 *
 * <p>Kernwert ist der <b>Retentionsfaktor</b> {@code Rf} (0&nbsp;=&nbsp;bleibt
 * auf der Basislinie, 1&nbsp;=&nbsp;läuft mit der Laufmittelfront mit). Er
 * bestimmt sowohl die Endposition als auch die Wanderungsgeschwindigkeit: bei
 * einer Frontposition {@code f} steht die Bande physikalisch korrekt bei
 * {@code Rf · f}. Ist kein Rf gesetzt ({@link Double#NaN}), verteilt das Model
 * die Banden gleichmäßig über die Säule.</p>
 *
 * <p>{@link #getDiffusion()} steuert die Bandenschärfe: kleine Werte ergeben
 * scharf getrennte Banden, große das typische Verlaufen bei langen Laufzeiten.</p>
 *
 * @author com.dan
 */
public class FCapillaryBand {

    private String    label     = "";
    private Object    value;
    private String    detail;
    private FIconType icon;
    private Color     color;
    private double    rf        = Double.NaN;
    private double    intensity = 0.8;
    private double    diffusion = 1.0;
    private int       lane;
    private boolean   enabled   = true;

    // ============================================================ Konstruktoren

    public FCapillaryBand() { }

    public FCapillaryBand(String label) {
        this(label, label, Double.NaN);
    }

    public FCapillaryBand(String label, Object value) {
        this(label, value, Double.NaN);
    }

    public FCapillaryBand(String label, Object value, double rf) {
        this.label = label == null ? "" : label;
        this.value = value;
        setRf(rf);
    }

    public FCapillaryBand(String label, Object value, double rf, double intensity) {
        this(label, value, rf);
        setIntensity(intensity);
    }

    // ============================================================ Fluent-API

    public FCapillaryBand withDetail(String detail) {
        this.detail = detail;
        return this;
    }

    public FCapillaryBand withIcon(FIconType icon) {
        this.icon = icon;
        return this;
    }

    public FCapillaryBand withColor(Color color) {
        this.color = color;
        return this;
    }

    public FCapillaryBand withRf(double rf) {
        setRf(rf);
        return this;
    }

    public FCapillaryBand withIntensity(double i) {
        setIntensity(i);
        return this;
    }

    /** Setzt die Diffusionsbreite und gibt {@code this} zurück. */
    public FCapillaryBand withDiffusion(double d) {
        setDiffusion(d);
        return this;
    }

    /** Setzt die Spur (Lane) und gibt {@code this} zurück. */
    public FCapillaryBand withLane(int lane) {
        setLane(lane);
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

    /** Optionales Glyph neben der Bande. */
    public FIconType getIcon() { return icon; }
    public void setIcon(FIconType icon) { this.icon = icon; }

    /** Eigenfarbe; {@code null} überlässt die Farbe dem {@link FSolventTint}. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    /** Retentionsfaktor 0..1 oder {@link Double#NaN} für automatische Verteilung. */
    public double getRf() { return rf; }
    public void setRf(double rf) {
        if (Double.isNaN(rf) || Double.isInfinite(rf)) {
            this.rf = Double.NaN;
        } else {
            this.rf = rf < 0.0 ? 0.0 : (rf > 1.0 ? 1.0 : rf);
        }
    }

    /** {@code true}, wenn ein echter Rf-Wert hinterlegt ist. */
    public boolean hasRf() { return !Double.isNaN(rf); }

    /** Farbstärke der Bande 0..1. */
    public double getIntensity() { return intensity; }
    public void setIntensity(double i) {
        this.intensity = i < 0.0 ? 0.0 : (i > 1.0 ? 1.0 : i);
    }

    /** Bandenverbreiterung, sinnvoll 0.3&ndash;3.0; größer = stärker verlaufen. */
    public double getDiffusion() { return diffusion; }
    public void setDiffusion(double d) {
        this.diffusion = d < 0.25 ? 0.25 : (d > 3.0 ? 3.0 : d);
    }

    /** Index der Spur (Säule), auf der die Bande läuft; 0 = erste Spur. */
    public int getLane() { return lane; }
    public void setLane(int lane) { this.lane = Math.max(0, lane); }

    /** Deaktivierte Banden werden gezeichnet, sind aber nicht wählbar. */
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /** {@code true}, wenn {@code needle} (bereits kleingeschrieben) passt. */
    public boolean matches(String needle) {
        if (needle == null || needle.length() == 0) return true;
        if (label.toLowerCase().contains(needle)) return true;
        if (detail != null && detail.toLowerCase().contains(needle)) return true;
        // Ziffern im Filter auch gegen den Rf-Wert prüfen ("0.6" findet Rf 0,62)
        return hasRf() && formatRf().contains(needle);
    }

    /** Rf mit zwei Nachkommastellen, Punkt als Trenner (Filter-tauglich). */
    public String formatRf() {
        if (!hasRf()) return "–";
        return String.format(java.util.Locale.US, "%.2f", Double.valueOf(rf));
    }

    @Override
    public String toString() { return label; }
}
