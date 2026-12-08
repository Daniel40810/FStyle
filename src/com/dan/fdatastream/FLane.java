package com.dan.fdatastream;

import java.awt.Color;
import java.io.Serializable;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Comparator;
import javax.swing.SwingConstants;

/**
 * Spaltendefinition (&bdquo;Spur&ldquo;) einer {@link FDataStream}-Kapsel.
 *
 * <p>Eine Lane verbindet eine Datenspalte des {@link FDataStreamModel} mit einer
 * Darstellungsart ({@link FLaneType}) und der Layout-Information, wie viel Platz
 * sie in der Kapsel bekommt.</p>
 *
 * <p><b>Breitenmodell:</b> {@link #getFixedWidth()} &gt; 0 reserviert feste Pixel,
 * sonst teilt sich die Lane den Restplatz nach {@link #getWeight()}.</p>
 *
 * @author com.dan
 */
public class FLane implements Serializable {

    private static final long serialVersionUID = 1L;

    private String     title       = "";
    private int        columnIndex = 0;
    private FLaneType  type        = FLaneType.TEXT;
    private int        fixedWidth  = 0;
    private float      weight      = 1f;
    private int        alignment   = SwingConstants.LEFT;
    private boolean    visible     = true;
    private boolean    sortable    = true;

    private double     minValue    = 0d;
    private double     maxValue    = 100d;
    private Color      barColor    = null;   // null = Theme-Primärfarbe
    private boolean    showBarValue = true;

    private NumberFormat numberFormat = new DecimalFormat("#,##0.##");
    private transient Comparator<Object> comparator = null;

    /** Palette-tauglicher no-arg Konstruktor. */
    public FLane() { }

    /** Kurzform für die häufigste Konfiguration. */
    public FLane(String title, int columnIndex, FLaneType type) {
        setTitle(title);
        setColumnIndex(columnIndex);
        setType(type);
        if (type == FLaneType.NUMBER || type == FLaneType.LIQUID_BAR) {
            this.alignment = SwingConstants.RIGHT;
        }
    }

    // ------------------------------------------------------- Fluent-Setter

    /** Fluent: setzt die Gewichtung und gibt {@code this} zurück. */
    public FLane withWeight(float w) { setWeight(w); return this; }

    /** Fluent: setzt eine feste Breite und gibt {@code this} zurück. */
    public FLane withFixedWidth(int px) { setFixedWidth(px); return this; }

    /** Fluent: setzt den Wertebereich einer Liquid-Säule. */
    public FLane withRange(double min, double max) {
        setMinValue(min);
        setMaxValue(max);
        return this;
    }

    /** Fluent: setzt die Ausrichtung. */
    public FLane withAlignment(int a) { setAlignment(a); return this; }

    /** Fluent: setzt die Säulenfarbe. */
    public FLane withBarColor(Color c) { setBarColor(c); return this; }

    // ---------------------------------------------------------- Properties

    public String getTitle() { return title; }
    public final void setTitle(String title) { this.title = (title == null) ? "" : title; }

    public int getColumnIndex() { return columnIndex; }
    public final void setColumnIndex(int columnIndex) { this.columnIndex = Math.max(0, columnIndex); }

    public FLaneType getType() { return type; }
    public final void setType(FLaneType type) { this.type = (type == null) ? FLaneType.TEXT : type; }

    public int getFixedWidth() { return fixedWidth; }
    public final void setFixedWidth(int fixedWidth) { this.fixedWidth = Math.max(0, fixedWidth); }

    public float getWeight() { return weight; }
    public final void setWeight(float weight) { this.weight = Math.max(0.05f, weight); }

    /** {@link SwingConstants#LEFT}, {@code CENTER} oder {@code RIGHT}. */
    public int getAlignment() { return alignment; }
    public final void setAlignment(int alignment) { this.alignment = alignment; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public boolean isSortable() { return sortable; }
    public void setSortable(boolean sortable) { this.sortable = sortable; }

    public double getMinValue() { return minValue; }
    public final void setMinValue(double minValue) { this.minValue = minValue; }

    public double getMaxValue() { return maxValue; }
    public final void setMaxValue(double maxValue) { this.maxValue = maxValue; }

    /** Farbe der Liquid-Säule; {@code null} = Primärfarbe des Themes. */
    public Color getBarColor() { return barColor; }
    public final void setBarColor(Color barColor) { this.barColor = barColor; }

    /** Ob neben der Säule der Zahlenwert steht. */
    public boolean isShowBarValue() { return showBarValue; }
    public void setShowBarValue(boolean showBarValue) { this.showBarValue = showBarValue; }

    public NumberFormat getNumberFormat() { return numberFormat; }
    public void setNumberFormat(NumberFormat f) {
        this.numberFormat = (f == null) ? new DecimalFormat("#,##0.##") : f;
    }

    /** Eigener Comparator für die Sortierung; {@code null} = Standardlogik. */
    public Comparator<Object> getComparator() { return comparator; }
    public void setComparator(Comparator<Object> comparator) { this.comparator = comparator; }

    // ------------------------------------------------------------ Helfer

    /** Normiert {@code value} auf 0..1 innerhalb {@code [minValue, maxValue]}. */
    public double fraction(Object value) {
        double span = maxValue - minValue;
        if (span == 0d) return 0d;
        double v = toDouble(value);
        double f = (v - minValue) / span;
        if (f < 0d) return 0d;
        if (f > 1d) return 1d;
        return f;
    }

    /** Robuste Zahl-Extraktion (Number, oder parsebarer String). */
    public static double toDouble(Object value) {
        if (value instanceof Number) return ((Number) value).doubleValue();
        if (value instanceof Boolean) return ((Boolean) value).booleanValue() ? 1d : 0d;
        if (value != null) {
            String s = value.toString().trim().replace(',', '.');
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException ignore) {
                return 0d;
            }
        }
        return 0d;
    }

    /** Formatierter Anzeigetext eines Rohwerts gemäß Lane-Typ. */
    public String format(Object value) {
        if (value == null) return "";
        switch (type) {
            case NUMBER:
            case LIQUID_BAR:
                return numberFormat.format(toDouble(value));
            default:
                return String.valueOf(value);
        }
    }

    @Override public String toString() {
        return "FLane[" + title + ", col=" + columnIndex + ", " + type + "]";
    }
}
