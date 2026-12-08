package com.dan.fdatamicroscope;

import java.awt.Color;
import java.io.Serializable;

/**
 * Eine einzelne Zelle / ein Partikel in der Petrischale von
 * {@link FDataMicroscope}.
 *
 * <p><b>Koordinatensystem:</b> {@link #getDishX()} und {@link #getDishY()}
 * liegen in Einheiten des Schalenradius, also im Bereich {@code -1..+1} vom
 * Schalenmittelpunkt aus gemessen (Draufsicht: {@code +x} nach rechts,
 * {@code +y} nach unten auf dem Bildschirm). {@link #getDepth()} ist die
 * Position entlang der Fokusachse, ebenfalls {@code -1..+1}: {@code -1} liegt
 * am Schalenboden, {@code +1} direkt unter der Oberflaeche des Mediums. Zellen
 * ausserhalb der eingestellten Fokusebene werden unscharf gerendert.</p>
 *
 * <p><b>Datenkodierung:</b> {@link #getValue()} steuert den Zelldurchmesser,
 * {@link #getCategory()} die Farbe (ueber die Palette der Komponente, sofern
 * kein {@link #getColor()} gesetzt ist) und {@link #getStatus()} die
 * Oberflaeche (matt/glaenzend).</p>
 *
 * <p>Aenderungen an einer Zelle werden vom {@link DefaultFDataMicroscopeModel}
 * <i>nicht</i> automatisch gemeldet — dafuer
 * {@link DefaultFDataMicroscopeModel#fireDataChanged()} aufrufen.</p>
 *
 * @author com.dan
 */
public class FCell implements Serializable {

    private static final long serialVersionUID = 1L;

    private double dishX;
    private double dishY;
    private double depth;
    private double value;
    private String category;
    private FCellStatus status = FCellStatus.ACTIVE;
    private String label;
    private Color color;
    private Object userObject;

    /** JavaBean-Konstruktor: Zelle im Schalenmittelpunkt, Wert 0, aktiv. */
    public FCell() {
    }

    public FCell(double dishX, double dishY, double value) {
        this(dishX, dishY, 0d, value, null, FCellStatus.ACTIVE, null);
    }

    public FCell(double dishX, double dishY, double value, String category) {
        this(dishX, dishY, 0d, value, category, FCellStatus.ACTIVE, null);
    }

    public FCell(double dishX, double dishY, double depth, double value,
                 String category, FCellStatus status, String label) {
        setDishX(dishX);
        setDishY(dishY);
        setDepth(depth);
        this.value = value;
        this.category = category;
        setStatus(status);
        this.label = label;
    }

    /** X-Position in Einheiten des Schalenradius (-1..+1). */
    public double getDishX() {
        return dishX;
    }

    public void setDishX(double dishX) {
        this.dishX = clamp(dishX, -1.4d, 1.4d);
    }

    /** Y-Position in Einheiten des Schalenradius (-1..+1). */
    public double getDishY() {
        return dishY;
    }

    public void setDishY(double dishY) {
        this.dishY = clamp(dishY, -1.4d, 1.4d);
    }

    /** Position entlang der Fokusachse: -1 = Schalenboden, +1 = Medienoberflaeche. */
    public double getDepth() {
        return depth;
    }

    public void setDepth(double depth) {
        this.depth = clamp(depth, -1d, 1d);
    }

    /** Messwert — bestimmt den Zelldurchmesser. */
    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    /** Kategorie — bestimmt die Farbe ueber die Palette der Komponente. */
    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    /** Status — bestimmt die Oberflaeche (matt/glaenzend). Nie {@code null}. */
    public FCellStatus getStatus() {
        return status;
    }

    public void setStatus(FCellStatus status) {
        this.status = (status != null) ? status : FCellStatus.ACTIVE;
    }

    /** Freier Anzeigename fuer Tooltips; {@code null} = automatischer Text. */
    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    /** Individuelle Zellfarbe oder {@code null} fuer die Kategoriepalette. */
    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    /** Beliebige Nutzlast (z. B. der Datensatz hinter der Zelle). */
    public Object getUserObject() {
        return userObject;
    }

    public void setUserObject(Object userObject) {
        this.userObject = userObject;
    }

    /** Abstand vom Schalenmittelpunkt in Einheiten des Schalenradius. */
    public double radialDistance() {
        return Math.sqrt(dishX * dishX + dishY * dishY);
    }

    /** Anzeigetext fuer Tooltips: Label, sonst Kategorie, sonst Koordinate. */
    public String displayName() {
        if (label != null && !label.isEmpty()) {
            return label;
        }
        if (category != null && !category.isEmpty()) {
            return category;
        }
        return String.format("Zelle (%.2f / %.2f)", dishX, dishY);
    }

    @Override
    public String toString() {
        return "FCell[" + displayName() + " = " + value + ", " + status + "]";
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
