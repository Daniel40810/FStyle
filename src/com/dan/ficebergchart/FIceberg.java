package com.dan.ficebergchart;

import java.awt.Color;
import java.io.Serializable;

/**
 * <b>FIceberg</b> &mdash; ein Datenpunkt des {@link FIcebergChart}.
 *
 * <p>Getragen werden <b>zwei</b> Kennzahlen zu derselben Sache: der sichtbare
 * Anteil ({@link #getVisibleValue()}) und der verborgene ({@link #getHiddenValue()}).
 * Genau dieses Paar macht die Darstellung aus &mdash; ein einzelner Wert w&auml;re ein
 * Balken. Typische Paare: gemeldeter gegen tats&auml;chlichen Aufwand, abgerechneter
 * gegen offener Umsatz, bekannte gegen vermutete Fehler, genutzte gegen
 * gebundene Kapazit&auml;t.</p>
 *
 * <p>Die Gr&ouml;&szlig;enverh&auml;ltnisse des gerenderten K&ouml;rpers folgen den Werten
 * unmittelbar: Der Rauminhalt &uuml;ber und unter der Wasserlinie verh&auml;lt sich wie
 * die beiden Zahlen. Wer also einen Eisberg sieht, dessen Masse zu vier
 * F&uuml;nfteln unter Wasser liegt, sieht keine Metapher, sondern das gemessene
 * Verh&auml;ltnis.</p>
 *
 * <p>{@link #getSeed()} bestimmt die zerkl&uuml;ftete Form. Gleicher Seed hei&szlig;t
 * gleiche Silhouette &uuml;ber alle Sitzungen hinweg &mdash; ein Posten ist damit
 * wiedererkennbar, auch wenn seine Zahlen sich &auml;ndern. Voreingestellt wird der
 * Seed aus dem Label abgeleitet, sodass sich derselbe Datensatz ohne
 * Zusatzaufwand immer gleich zeigt.</p>
 *
 * @author com.dan
 */
public class FIceberg implements Serializable {

    private static final long serialVersionUID = 1L;

    private String label;
    private String category;
    private String info;

    private double visibleValue;
    private double hiddenValue;

    private float x;
    private float z;

    private FIcebergStatus status = FIcebergStatus.STABLE;
    private Color color;
    private float scale = 1f;
    private long seed = Long.MIN_VALUE;
    private float headingDegrees;

    private transient Object userObject;

    public FIceberg() { }

    public FIceberg(String label, double visibleValue, double hiddenValue) {
        this.label = label;
        this.visibleValue = Math.max(0d, visibleValue);
        this.hiddenValue = Math.max(0d, hiddenValue);
    }

    public FIceberg(String label, double visibleValue, double hiddenValue, float x, float z) {
        this(label, visibleValue, hiddenValue);
        this.x = x;
        this.z = z;
    }

    public FIceberg(String label, String category, double visibleValue, double hiddenValue,
                    float x, float z, FIcebergStatus status) {
        this(label, visibleValue, hiddenValue, x, z);
        this.category = category;
        setStatus(status);
    }

    // ------------------------------------------------------------ Werte

    public double getVisibleValue() { return visibleValue; }

    /** Sichtbarer, gemeldeter, bereits realisierter Anteil. Negative Werte werden auf 0 geklemmt. */
    public void setVisibleValue(double v) { this.visibleValue = Math.max(0d, v); }

    public double getHiddenValue() { return hiddenValue; }

    /** Verborgener, noch nicht sichtbarer Anteil. Negative Werte werden auf 0 geklemmt. */
    public void setHiddenValue(double v) { this.hiddenValue = Math.max(0d, v); }

    /** Summe beider Anteile &mdash; bestimmt die Gesamtgr&ouml;&szlig;e des K&ouml;rpers. */
    public double total() {
        return visibleValue + hiddenValue;
    }

    /**
     * Anteil des Verborgenen an der Gesamtmenge, 0..1. Bei leerem Datenpunkt
     * wird der nat&uuml;rliche Wert 0.87 geliefert &mdash; das reale Verh&auml;ltnis eines
     * Eisbergs &mdash; damit ein Platzhalter nicht wie eine flache Scholle aussieht.
     */
    public double hiddenRatio() {
        double t = total();
        return (t < 1e-9) ? 0.87 : hiddenValue / t;
    }

    // ------------------------------------------------------------ Lage

    public float getX() { return x; }

    public void setX(float x) { this.x = x; }

    public float getZ() { return z; }

    public void setZ(float z) { this.z = z; }

    public float getHeadingDegrees() { return headingDegrees; }

    /** Drehung um die Hochachse &mdash; nur Optik, damit gleiche Formen nicht gleich stehen. */
    public void setHeadingDegrees(float degrees) { this.headingDegrees = degrees; }

    // ------------------------------------------------------------ Darstellung

    public String getLabel() { return label; }

    public void setLabel(String label) { this.label = label; }

    public String getCategory() { return category; }

    public void setCategory(String category) { this.category = category; }

    public String getInfo() { return info; }

    /** Freitext f&uuml;r den Tooltip. */
    public void setInfo(String info) { this.info = info; }

    public FIcebergStatus getStatus() { return status; }

    public void setStatus(FIcebergStatus status) {
        this.status = (status == null) ? FIcebergStatus.STABLE : status;
    }

    public Color getColor() { return color; }

    /** &Uuml;berschreibt die aus Kategorie oder Verh&auml;ltnis abgeleitete Farbe. */
    public void setColor(Color color) { this.color = color; }

    public float getScale() { return scale; }

    public void setScale(float scale) { this.scale = Math.max(0.05f, scale); }

    /**
     * Formsaat. Ohne ausdr&uuml;ckliche Vorgabe aus dem Label abgeleitet, damit
     * derselbe Posten immer dieselbe Silhouette bekommt.
     */
    public long getSeed() {
        if (seed != Long.MIN_VALUE) {
            return seed;
        }
        if (label == null) {
            return 7L;
        }
        long h = 1125899906842597L;
        for (int i = 0; i < label.length(); i++) {
            h = 31 * h + label.charAt(i);
        }
        return h;
    }

    public void setSeed(long seed) { this.seed = seed; }

    public Object getUserObject() { return userObject; }

    public void setUserObject(Object userObject) { this.userObject = userObject; }

    /** Label oder ein Ersatzname, nie {@code null}. */
    public String displayName() {
        return (label == null || label.isEmpty()) ? "Eisberg" : label;
    }

    @Override
    public String toString() {
        return displayName() + " (sichtbar " + visibleValue + ", verborgen " + hiddenValue + ")";
    }
}
