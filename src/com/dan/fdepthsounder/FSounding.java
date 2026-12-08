package com.dan.fdepthsounder;

import java.io.Serializable;

/**
 * <b>FSounding</b> &mdash; eine einzelne Lotung, also ein Zeitpunkt der Messreihe.
 *
 * <p>Sie tr&auml;gt zwei Werte, die im Bild an verschiedenen Orten der Wassers&auml;ule
 * landen:</p>
 *
 * <ul>
 *   <li>{@link #getBaseline()} &mdash; die <b>Grundlast</b>. Sie hebt und senkt den
 *       Meeresboden: Je h&ouml;her die Grundlast, desto weiter kommt der Grund herauf
 *       und desto weniger freies Wasser bleibt dar&uuml;ber. Eine Untiefe ist damit
 *       ohne Legende lesbar &mdash; dort wird es eng.</li>
 *   <li>{@link #getPeak()} &mdash; die <b>Spitze</b>. Sie erscheint als Schwarm
 *       &uuml;ber dem Grund: je gr&ouml;&szlig;er der Ausschlag, desto dichter und h&ouml;her
 *       steht er in der S&auml;ule.</li>
 * </ul>
 *
 * <p><b>Warum diese Aufteilung und nicht zwei Linien:</b> Grundlast und Spitze
 * sind keine gleichrangigen Reihen, die man nebeneinanderlegt. Die eine ist der
 * Sockel, auf dem die andere steht &mdash; und genau dieses Verh&auml;ltnis interessiert.
 * Zwei Linien in einem Diagramm zwingen zum Nachrechnen des Abstands; ein Grund
 * mit etwas dar&uuml;ber zeigt ihn.</p>
 *
 * <p>Die Werte sind roh, nicht normiert. Die Umrechnung in Tiefe geschieht in der
 * Komponente gegen den gr&ouml;&szlig;ten Wert des gesamten Datensatzes &mdash; nur so bleiben
 * mehrere Spuren untereinander vergleichbar.</p>
 *
 * @author com.dan
 */
public class FSounding implements Serializable {

    private static final long serialVersionUID = 1L;

    private double baseline;
    private double peak;
    private String label;
    private String info;

    private transient Object userObject;

    public FSounding() { }

    public FSounding(double baseline, double peak) {
        setBaseline(baseline);
        setPeak(peak);
    }

    public FSounding(double baseline, double peak, String label) {
        this(baseline, peak);
        this.label = label;
    }

    public double getBaseline() { return baseline; }

    /** Grundlast &mdash; hebt den Meeresboden. Negative Werte werden auf 0 geklemmt. */
    public void setBaseline(double v) { this.baseline = Math.max(0d, v); }

    public double getPeak() { return peak; }

    /** Spitze &uuml;ber der Grundlast &mdash; erscheint als Schwarm. */
    public void setPeak(double v) { this.peak = Math.max(0d, v); }

    /** Summe beider Anteile &mdash; die Gesamtlast zu diesem Zeitpunkt. */
    public double total() {
        return baseline + peak;
    }

    public String getLabel() { return label; }

    /** Zeitmarke oder Bezeichnung, z.&nbsp;B. {@code "14:00"}. */
    public void setLabel(String label) { this.label = label; }

    public String getInfo() { return info; }

    public void setInfo(String info) { this.info = info; }

    public Object getUserObject() { return userObject; }

    public void setUserObject(Object userObject) { this.userObject = userObject; }

    @Override
    public String toString() {
        return (label == null ? "Lotung" : label) + " (Grund " + baseline + ", Spitze " + peak + ")";
    }
}
