package com.dan.fbuoyfield;

import java.awt.Color;
import java.io.Serializable;

/**
 * <b>FBuoy</b> &mdash; eine einzelne Boje im {@link FBuoyField}.
 *
 * <p>Die drei Datenkanäle der Komponente hängen an genau drei Feldern:</p>
 * <ul>
 *   <li>{@link #getValue() value} &rarr; <b>Tiefgang</b>. Je größer der Wert,
 *       desto schwerer die Boje beladen und desto tiefer liegt sie im Wasser.
 *       Eine überladene Station steht sichtbar bis zum Kragen im Wasser.</li>
 *   <li>{@link #getCategory() category} &rarr; <b>Farbe</b>. Bojen derselben
 *       Kategorie bekommen automatisch dieselbe Farbe aus der Rampe des
 *       Feldes; {@link #setColor(Color)} überschreibt das für Einzelfälle.</li>
 *   <li>{@link #getRhythm() rhythm} &rarr; <b>Blinkkennung</b> und damit der
 *       Status (siehe {@link FBuoyRhythm}).</li>
 * </ul>
 *
 * <p>{@link #getX() x} und {@link #getZ() z} sind Gitterkoordinaten der
 * Wasseroberfläche, nicht Bildschirmpixel: Der Ursprung liegt in der Feldmitte,
 * sinnvolle Werte reichen von {@code -fieldSize/2} bis {@code +fieldSize/2}
 * (siehe {@link FBuoyField#setFieldSize(float)}). Die Höhe wird nicht gesetzt
 * &mdash; sie ergibt sich jeden Frame aus der Wellenhöhe an dieser Stelle.</p>
 *
 * <p>Mutationen eines bereits eingehängten Objekts meldet das Model nicht von
 * selbst; danach {@link DefaultFBuoyFieldModel#fireDataChanged()} rufen.</p>
 *
 * @author com.dan
 */
public class FBuoy implements Serializable {

    private static final long serialVersionUID = 1L;

    private float x;
    private float z;
    private double value;
    private String label;
    private String category;
    private String info;
    private Color color;
    private FBuoyRhythm rhythm = FBuoyRhythm.STEADY;
    private float scale = 1f;
    private float phaseOffset;
    private Object userObject;

    /** JavaBean-Konstruktor: Boje in der Feldmitte, Wert 0, Festfeuer. */
    public FBuoy() { }

    public FBuoy(float x, float z, double value) {
        this(x, z, value, null);
    }

    public FBuoy(float x, float z, double value, String label) {
        this.x = x;
        this.z = z;
        this.value = value;
        this.label = label;
    }

    public FBuoy(float x, float z, double value, String label, String category, FBuoyRhythm rhythm) {
        this(x, z, value, label);
        this.category = category;
        setRhythm(rhythm);
    }

    // ------------------------------------------------------------ Position

    public float getX() { return x; }

    /** Position quer zum Feld, Feldmitte = 0. */
    public void setX(float x) { this.x = x; }

    public float getZ() { return z; }

    /** Position längs zum Feld, Feldmitte = 0. */
    public void setZ(float z) { this.z = z; }

    // ------------------------------------------------------------ Daten

    public double getValue() { return value; }

    /** Messwert; steuert, wie tief die Boje im Wasser liegt. */
    public void setValue(double value) { this.value = value; }

    public String getLabel() { return label; }

    /** Anzeigename, z. B. die Stationskennung. */
    public void setLabel(String label) { this.label = label; }

    public String getCategory() { return category; }

    /** Kategorie; bestimmt die Farbe, sofern keine eigene gesetzt ist. */
    public void setCategory(String category) { this.category = category; }

    public String getInfo() { return info; }

    /** Freie Zusatzzeile für den Hover-Tooltip. */
    public void setInfo(String info) { this.info = info; }

    /** Eigene Farbe oder {@code null} für die Kategorie-Farbe des Feldes. */
    public Color getColor() { return color; }

    public void setColor(Color color) { this.color = color; }

    public FBuoyRhythm getRhythm() { return rhythm; }

    /** Blinkkennung des Bojenlichts; {@code null} setzt {@link FBuoyRhythm#STEADY}. */
    public void setRhythm(FBuoyRhythm rhythm) {
        this.rhythm = (rhythm != null) ? rhythm : FBuoyRhythm.STEADY;
    }

    public float getScale() { return scale; }

    /** Größenfaktor dieser Boje relativ zur Feldeinstellung, geklemmt auf 0.2..4. */
    public void setScale(float scale) {
        this.scale = scale < 0.2f ? 0.2f : (scale > 4f ? 4f : scale);
    }

    public float getPhaseOffset() { return phaseOffset; }

    /**
     * Versatz der Blinkkennung in Sekunden. Ohne Versatz blitzen alle Bojen
     * derselben Kennung im Gleichtakt, was künstlich wirkt; {@link FBuoyField}
     * vergibt daher automatisch einen Versatz, wenn hier 0 steht.
     */
    public void setPhaseOffset(float phaseOffset) { this.phaseOffset = phaseOffset; }

    /** Beliebige Nutzlast, z. B. der Datensatz hinter der Station. */
    public Object getUserObject() { return userObject; }

    public void setUserObject(Object userObject) { this.userObject = userObject; }

    // ------------------------------------------------------------ Komfort

    /** Anzeigetext für Tooltips: Label, sonst die Position. */
    public String displayName() {
        if (label != null && !label.isEmpty()) {
            return label;
        }
        return String.format("%.1f / %.1f", x, z);
    }

    @Override
    public String toString() {
        return "FBuoy[" + displayName() + " = " + value + ", " + rhythm + "]";
    }
}
