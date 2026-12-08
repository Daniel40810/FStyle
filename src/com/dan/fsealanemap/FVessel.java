package com.dan.fsealanemap;

import java.awt.Color;
import java.io.Serializable;

/**
 * <b>FVessel</b> &mdash; ein Schiff auf einer Route: ein Auftrag, ein Transfer, ein
 * Vorgang unterwegs von einer Stufe zur n&auml;chsten.
 *
 * <h3>Zwei Fortschritte, und warum</h3>
 * <p>{@link #getReportedProgress()} ist der Wert aus den Daten &mdash; der letzte
 * gemeldete Stand. {@link #getProgress()} ist die Position, an der das Schiff
 * gerade gezeichnet wird. Beide sind absichtlich getrennt.</p>
 *
 * <p>Meldungen kommen in Abst&auml;nden, Bewegung ist stetig. W&uuml;rde nur der gemeldete
 * Stand gezeichnet, st&uuml;nde die ganze Flotte zwischen zwei Abfragen still und
 * spr&auml;nge dann ruckartig weiter &mdash; das sieht nicht nur schlecht aus, es ist
 * auch schwerer zu lesen, weil das Auge Bewegung viel besser verfolgt als
 * Positionswechsel. Also l&auml;uft das Schiff mit seiner gemeldeten Geschwindigkeit
 * weiter (Koppelnavigation) und wird bei jeder neuen Meldung sanft auf den
 * wahren Stand zur&uuml;ckgezogen.</p>
 *
 * <p><b>Der Preis, offen benannt:</b> Zwischen zwei Meldungen zeigt das Bild eine
 * Position, die niemand gemessen hat. {@link #getDrift()} macht das pr&uuml;fbar
 * &mdash; es liefert, wie weit die gezeichnete Position gerade von der gemeldeten
 * abweicht. Wer das nicht will, setzt die Korrekturrate der Komponente auf
 * ihren H&ouml;chstwert; dann sitzt das Schiff immer exakt auf dem gemeldeten Stand.</p>
 *
 * @author com.dan
 */
public class FVessel implements Serializable {

    private static final long serialVersionUID = 1L;

    private String label;
    private String category;
    private String info;

    private int lane;
    private boolean inbound;

    private float reportedProgress;
    private float speed = 0.05f;
    private double cargo;

    private FVesselStatus status = FVesselStatus.UNDERWAY;
    private Color color;
    private float scale = 1f;
    private long seed = Long.MIN_VALUE;

    /** Gezeichnete Position; wird von der Komponente fortgeschrieben. */
    private transient float progress = -1f;

    private transient Object userObject;

    public FVessel() { }

    public FVessel(String label, int lane, float reportedProgress, double cargo) {
        this.label = label;
        this.lane = lane;
        setReportedProgress(reportedProgress);
        setCargo(cargo);
    }

    public FVessel(String label, String category, int lane, float reportedProgress,
                   float speed, double cargo, FVesselStatus status) {
        this(label, lane, reportedProgress, cargo);
        this.category = category;
        setSpeed(speed);
        setStatus(status);
    }

    // ------------------------------------------------------------ Fahrt

    public int getLane() { return lane; }

    public void setLane(int laneIndex) { this.lane = laneIndex; }

    public boolean isInbound() { return inbound; }

    /** {@code true} f&auml;hrt die Route r&uuml;ckw&auml;rts, vom Ziel zum Start. */
    public void setInbound(boolean b) { this.inbound = b; }

    public float getReportedProgress() { return reportedProgress; }

    /**
     * Zuletzt gemeldeter Fortschritt auf der Route, 0..1. Setzt zugleich die
     * gezeichnete Position, solange es noch keine gibt &mdash; ein frisch geladenes
     * Schiff soll nicht erst von 0 heranfahren.
     */
    public void setReportedProgress(float p) {
        this.reportedProgress = clamp(p, 0f, 1f);
        if (this.progress < 0f) {
            this.progress = this.reportedProgress;
        }
    }

    public float getProgress() {
        return (progress < 0f) ? reportedProgress : progress;
    }

    /** Setzt die gezeichnete Position; normalerweise Sache der Komponente. */
    public void setProgress(float p) {
        this.progress = clamp(p, 0f, 1f);
    }

    /**
     * Abweichung zwischen gezeichneter und gemeldeter Position, mit Vorzeichen.
     * Positiv hei&szlig;t: Das Bild ist der Meldung voraus.
     */
    public float getDrift() {
        return getProgress() - reportedProgress;
    }

    public float getSpeed() { return speed; }

    /** Fortschritt pro Sekunde &mdash; treibt die Koppelnavigation zwischen den Meldungen. */
    public void setSpeed(float perSecond) {
        this.speed = Math.max(0f, perSecond);
    }

    public double getCargo() { return cargo; }

    /** Ladung &mdash; bestimmt Gr&ouml;&szlig;e des Rumpfs und Breite des Kielwassers. */
    public void setCargo(double v) { this.cargo = Math.max(0d, v); }

    // ------------------------------------------------------------ Darstellung

    public String getLabel() { return label; }

    public void setLabel(String label) { this.label = label; }

    public String getCategory() { return category; }

    public void setCategory(String category) { this.category = category; }

    public String getInfo() { return info; }

    public void setInfo(String info) { this.info = info; }

    public FVesselStatus getStatus() { return status; }

    public void setStatus(FVesselStatus status) {
        this.status = (status == null) ? FVesselStatus.UNDERWAY : status;
    }

    public Color getColor() { return color; }

    public void setColor(Color color) { this.color = color; }

    public float getScale() { return scale; }

    public void setScale(float scale) { this.scale = Math.max(0.2f, scale); }

    /** Formsaat; ohne Vorgabe aus dem Label abgeleitet. */
    public long getSeed() {
        if (seed != Long.MIN_VALUE) {
            return seed;
        }
        if (label == null) {
            return 5L;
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

    public String displayName() {
        return (label == null || label.isEmpty()) ? "Schiff" : label;
    }

    @Override
    public String toString() {
        return displayName() + " (Route " + lane + ", "
                + Math.round(reportedProgress * 100) + " %, Ladung " + cargo + ")";
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
