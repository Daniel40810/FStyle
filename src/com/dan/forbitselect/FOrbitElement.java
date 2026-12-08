package com.dan.forbitselect;

import com.dan.ficons.FIconType;

import java.awt.Color;

/**
 * Ein Auswahleintrag der {@link FOrbitSelect} &mdash; das "Elektron" auf einer
 * {@link FOrbitShell}.
 *
 * <p>Reiner Datentyp ohne Swing-Abhängigkeit: Beschriftung, Nutzwert, optionale
 * Detailzeile, optionales {@link FIconType}-Glyph, Schalen-Zuordnung und
 * optionale Eigenfarbe. Ist {@link #getColor()} {@code null}, malt die Komponente
 * das Element in der Akzentfarbe des {@link FOrbitSelectStyler}.</p>
 *
 * <p>JavaBean-konform (public no-arg Konstruktor, Getter/Setter), damit Elemente
 * auch im NetBeans-Property-Sheet erzeugbar sind.</p>
 *
 * @author com.dan
 */
public class FOrbitElement {

    private String    label   = "";
    private Object    value;
    private String    detail;
    private FIconType icon;
    private Color     color;
    private int       shell   = 0;
    private boolean   enabled = true;
    private double    mass    = 1.0;

    // ============================================================ Konstruktoren

    public FOrbitElement() { }

    public FOrbitElement(String label) {
        this(label, label, 0);
    }

    public FOrbitElement(String label, Object value) {
        this(label, value, 0);
    }

    public FOrbitElement(String label, Object value, int shell) {
        this.label = label == null ? "" : label;
        this.value = value;
        this.shell = Math.max(0, shell);
    }

    // ============================================================ Fluent-API

    /** Setzt die Detailzeile und gibt {@code this} zurück. */
    public FOrbitElement withDetail(String detail) {
        this.detail = detail;
        return this;
    }

    /** Setzt das Glyph und gibt {@code this} zurück. */
    public FOrbitElement withIcon(FIconType icon) {
        this.icon = icon;
        return this;
    }

    /** Setzt die Eigenfarbe und gibt {@code this} zurück. */
    public FOrbitElement withColor(Color color) {
        this.color = color;
        return this;
    }

    /** Setzt die Schale und gibt {@code this} zurück. */
    public FOrbitElement withShell(int shell) {
        this.shell = Math.max(0, shell);
        return this;
    }

    /** Setzt die relative Masse (Partikelgröße) und gibt {@code this} zurück. */
    public FOrbitElement withMass(double mass) {
        setMass(mass);
        return this;
    }

    // ============================================================ Properties

    /** Sichtbare Beschriftung. */
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Nutzwert; fällt auf {@link #getLabel()} zurück, wenn nicht gesetzt. */
    public Object getValue() { return value != null ? value : label; }
    public void setValue(Object value) { this.value = value; }

    /** Zweite Zeile im Hover-Chip (optional). */
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    /** Optionales Glyph im Partikel. */
    public FIconType getIcon() { return icon; }
    public void setIcon(FIconType icon) { this.icon = icon; }

    /** Eigenfarbe oder {@code null} für die Styler-Akzentfarbe. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    /** Index der Schale, auf der das Element kreist (0 = innerste). */
    public int getShell() { return shell; }
    public void setShell(int shell) { this.shell = Math.max(0, shell); }

    /** Deaktivierte Elemente sind sichtbar, aber nicht wählbar. */
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /** Relative Partikelgröße, sinnvoll 0.5&ndash;2.0. */
    public double getMass() { return mass; }
    public void setMass(double mass) {
        this.mass = mass < 0.25 ? 0.25 : (mass > 3.0 ? 3.0 : mass);
    }

    /** {@code true}, wenn {@code needle} (bereits kleingeschrieben) passt. */
    public boolean matches(String needle) {
        if (needle == null || needle.length() == 0) return true;
        if (label.toLowerCase().contains(needle)) return true;
        return detail != null && detail.toLowerCase().contains(needle);
    }

    @Override
    public String toString() { return label; }
}
