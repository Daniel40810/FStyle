package com.dan.fbeaconcoast;

import java.awt.Color;
import java.io.Serializable;

/**
 * <b>FBeacon</b> &mdash; ein Leuchtfeuer an der Bucht, also ein System, eine
 * Region oder ein Dienst.
 *
 * <p>Getragen werden <b>zwei unabh&auml;ngige Kennzahlen</b>, und sie landen bewusst
 * an verschiedenen Stellen des Bildes:</p>
 *
 * <ul>
 *   <li>{@link #getLoad()} &mdash; die Auslastung, 0..1. Sie bestimmt die
 *       <b>Drehzahl</b> des Feuers. Ein rasend kreisendes Feuer liest sich ohne
 *       jede Legende als &Uuml;berlast, weil Geschwindigkeit die einzige Gr&ouml;&szlig;e
 *       ist, die man auch aus dem Augenwinkel und ohne Bezugsma&szlig;stab
 *       einsch&auml;tzen kann.</li>
 *   <li>{@link #getThroughput()} &mdash; der Durchsatz in fachlichen Einheiten.
 *       Er bestimmt <b>Reichweite und Helligkeit</b> des Strahls. Ein weit
 *       hinausreichender Strahl bedeutet viel bewegte Menge.</li>
 * </ul>
 *
 * <p>Beide zusammen ergeben die vier F&auml;lle, um die es in der Praxis geht: viel
 * Durchsatz bei geringer Auslastung (gesund), wenig Durchsatz bei hoher
 * Auslastung (Engpass), beides hoch (am Limit), beides niedrig (leerlaufend).
 * Sie sind im Bild sofort unterscheidbar, ohne dass man Zahlen vergleicht.</p>
 *
 * <p>{@link #getRhythm()} tr&auml;gt keine Kennzahl, sondern die Identit&auml;t &mdash;
 * siehe {@link FBeaconRhythm}. {@link #getStatus()} f&auml;rbt das Feuer und
 * l&ouml;scht es im Ausfall.</p>
 *
 * @author com.dan
 */
public class FBeacon implements Serializable {

    private static final long serialVersionUID = 1L;

    private String label;
    private String category;
    private String info;

    private float load;
    private double throughput;

    private FBeaconStatus status = FBeaconStatus.OPERATIONAL;
    private FBeaconRhythm rhythm = FBeaconRhythm.FLASH;

    /** Lage auf dem Bogen der Bucht in Grad; {@link Float#NaN} = vom Model verteilen. */
    private float bearing = Float.NaN;

    private Color color;
    private float scale = 1f;
    private float height = 1f;
    private long seed = Long.MIN_VALUE;

    private transient Object userObject;

    public FBeacon() { }

    public FBeacon(String label, float load, double throughput) {
        this.label = label;
        setLoad(load);
        setThroughput(throughput);
    }

    public FBeacon(String label, String category, float load, double throughput,
                   FBeaconRhythm rhythm, FBeaconStatus status) {
        this(label, load, throughput);
        this.category = category;
        setRhythm(rhythm);
        setStatus(status);
    }

    // ------------------------------------------------------------ Kennzahlen

    public float getLoad() { return load; }

    /**
     * Auslastung 0..1 &mdash; steuert die Drehzahl. Werte &uuml;ber 1 werden geklemmt:
     * Ein Feuer, das sich schneller dreht als das schnellste, w&auml;re nicht mehr
     * als Bewegung lesbar, sondern nur noch als Flackern.
     */
    public void setLoad(float load) {
        this.load = load < 0f ? 0f : (load > 1f ? 1f : load);
    }

    /** Bequemer Zugang in Prozent. */
    public float getLoadPercent() { return load * 100f; }

    public void setLoadPercent(float percent) { setLoad(percent / 100f); }

    public double getThroughput() { return throughput; }

    /** Durchsatz in fachlichen Einheiten &mdash; steuert Reichweite und Helligkeit des Strahls. */
    public void setThroughput(double throughput) {
        this.throughput = Math.max(0d, throughput);
    }

    // ------------------------------------------------------------ Identit&auml;t

    public String getLabel() { return label; }

    public void setLabel(String label) { this.label = label; }

    public String getCategory() { return category; }

    public void setCategory(String category) { this.category = category; }

    public String getInfo() { return info; }

    /** Freitext f&uuml;r den Tooltip. */
    public void setInfo(String info) { this.info = info; }

    public FBeaconStatus getStatus() { return status; }

    public void setStatus(FBeaconStatus status) {
        this.status = (status == null) ? FBeaconStatus.OPERATIONAL : status;
    }

    public FBeaconRhythm getRhythm() { return rhythm; }

    public void setRhythm(FBeaconRhythm rhythm) {
        this.rhythm = (rhythm == null) ? FBeaconRhythm.FLASH : rhythm;
    }

    // ------------------------------------------------------------ Lage und Gestalt

    public float getBearing() { return bearing; }

    /**
     * Lage auf dem Bogen der Bucht in Grad. {@link Float#NaN} &uuml;berl&auml;sst die
     * Verteilung dem Model &mdash; der Normalfall, denn ein Dienst hat keine
     * Himmelsrichtung.
     */
    public void setBearing(float degrees) { this.bearing = degrees; }

    public boolean hasBearing() { return !Float.isNaN(bearing); }

    public float getScale() { return scale; }

    /** Gr&ouml;&szlig;enfaktor des ganzen Turms. */
    public void setScale(float scale) { this.scale = Math.max(0.2f, scale); }

    public float getHeight() { return height; }

    /**
     * H&ouml;henfaktor des Turmschafts, unabh&auml;ngig von {@link #setScale}. Rein
     * gestalterisch &mdash; eine K&uuml;ste aus lauter gleich hohen T&uuml;rmen sieht
     * gestempelt aus.
     */
    public void setHeight(float height) { this.height = Math.max(0.4f, Math.min(2.2f, height)); }

    public Color getColor() { return color; }

    /** &Uuml;berschreibt die aus Kategorie oder Status abgeleitete Farbe. */
    public void setColor(Color color) { this.color = color; }

    /**
     * Formsaat f&uuml;r Fels und Turmproportionen. Ohne Vorgabe aus dem Label
     * abgeleitet, damit derselbe Posten immer denselben Turm bekommt.
     */
    public long getSeed() {
        if (seed != Long.MIN_VALUE) {
            return seed;
        }
        if (label == null) {
            return 11L;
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
        return (label == null || label.isEmpty()) ? "Feuer" : label;
    }

    @Override
    public String toString() {
        return displayName() + " (" + Math.round(load * 100) + " %, "
                + throughput + ", " + rhythm.getChartSymbol() + ")";
    }
}
