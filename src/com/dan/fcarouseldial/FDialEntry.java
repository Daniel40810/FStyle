package com.dan.fcarouseldial;

import com.dan.ficons.FIconType;

import java.awt.Color;

/**
 * Ein Auswahleintrag der {@link FCarouselDial} &mdash; eine Rastposition auf der
 * Messscheibe.
 *
 * <p>Positionen entstehen aus der Reihenfolge im Model; jeder Eintrag bekommt
 * seine eigene Tick-Marke. {@link #isMajor()} macht daraus eine <em>Hauptmarke</em>
 * mit längerem Strich und Beschriftung auf der Skala &mdash; wie die
 * beschrifteten Zehnerschritte eines echten Zifferblatts.</p>
 *
 * @author com.dan
 */
public class FDialEntry {

    private String    label   = "";
    private Object    value;
    private String    detail;
    private String    unit;
    private FIconType icon;
    private Color     color;
    private boolean   major   = true;
    private boolean   enabled = true;

    // ============================================================ Konstruktoren

    public FDialEntry() { }

    public FDialEntry(String label) {
        this(label, label);
    }

    public FDialEntry(String label, Object value) {
        this.label = label == null ? "" : label;
        this.value = value;
    }

    public FDialEntry(String label, Object value, String detail) {
        this(label, value);
        this.detail = detail;
    }

    // ============================================================ Fluent-API

    public FDialEntry withDetail(String detail) {
        this.detail = detail;
        return this;
    }

    /** Setzt die Einheit (wird hinter der Beschriftung angezeigt). */
    public FDialEntry withUnit(String unit) {
        this.unit = unit;
        return this;
    }

    public FDialEntry withIcon(FIconType icon) {
        this.icon = icon;
        return this;
    }

    public FDialEntry withColor(Color color) {
        this.color = color;
        return this;
    }

    /** Macht den Eintrag zur Nebenmarke (kurzer Strich, keine Skalenbeschriftung). */
    public FDialEntry asMinor() {
        this.major = false;
        return this;
    }

    /** Macht den Eintrag zur Hauptmarke. */
    public FDialEntry asMajor() {
        this.major = true;
        return this;
    }

    // ============================================================ Properties

    /** Sichtbare Beschriftung. */
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Nutzwert; fällt auf {@link #getLabel()} zurück, wenn nicht gesetzt. */
    public Object getValue() { return value != null ? value : label; }
    public void setValue(Object value) { this.value = value; }

    /** Zweite Zeile im Readout (optional). */
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    /** Einheit hinter der Beschriftung, z.&nbsp;B. {@code "mV"}. */
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    /** Optionales Glyph über der Rastposition. */
    public FIconType getIcon() { return icon; }
    public void setIcon(FIconType icon) { this.icon = icon; }

    /** Eigenfarbe; {@code null} überlässt die Farbe dem {@link FDialTint}. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    /** Hauptmarken bekommen einen langen Strich und eine Skalenbeschriftung. */
    public boolean isMajor() { return major; }
    public void setMajor(boolean major) { this.major = major; }

    /** Deaktivierte Positionen werden gezeichnet, rasten aber nicht ein. */
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /** Beschriftung inklusive Einheit, wie sie im Readout erscheint. */
    public String getDisplayText() {
        return (unit == null || unit.length() == 0) ? label : (label + " " + unit);
    }

    /** {@code true}, wenn {@code needle} (bereits kleingeschrieben) passt. */
    public boolean matches(String needle) {
        if (needle == null || needle.length() == 0) return true;
        if (label.toLowerCase().contains(needle)) return true;
        if (detail != null && detail.toLowerCase().contains(needle)) return true;
        if (unit != null && unit.toLowerCase().contains(needle)) return true;
        Object v = getValue();
        return v != null && String.valueOf(v).toLowerCase().contains(needle);
    }

    @Override
    public String toString() { return label; }
}
