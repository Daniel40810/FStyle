package com.dan.fsealanemap;

import com.dan.rayphong.Vec3;

import java.io.Serializable;

/**
 * <b>FLane</b> &mdash; eine Seestra&szlig;e zwischen zwei H&auml;fen.
 *
 * <p>Die Route ist eine <b>quadratische B&eacute;zierkurve</b>, kein gerader Strich.
 * Das hat einen handfesten Grund: Zwischen denselben beiden H&auml;fen kann es
 * mehrere Verbindungen geben, und auf einer Geraden l&auml;gen sie exakt
 * &uuml;bereinander &mdash; zwei Schiffe f&uuml;hren durcheinander hindurch, und niemand
 * s&auml;he, dass es zwei sind. Mit einer Auslenkung ({@link #setBow}) bekommt jede
 * Route ihren eigenen Weg, ohne dass Anfang und Ende wandern.</p>
 *
 * <p>Die Kurve ist zudem der Ort, an dem die Richtung herkommt: {@link #tangentAt}
 * liefert die Fahrtrichtung, nach der ein Schiff ausgerichtet wird. Bei einer
 * Geraden w&auml;re das eine Konstante &mdash; und eine Flotte, die alle in dieselbe
 * Richtung zeigt, sieht aus wie ein Regal, nicht wie Verkehr.</p>
 *
 * @author com.dan
 */
public class FLane implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private int fromPort;
    private int toPort;
    private float bow = 0.18f;
    private boolean twoWay = true;

    public FLane() { }

    public FLane(String name, int fromPort, int toPort) {
        this.name = name;
        this.fromPort = fromPort;
        this.toPort = toPort;
    }

    public FLane(String name, int fromPort, int toPort, float bow) {
        this(name, fromPort, toPort);
        setBow(bow);
    }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public int getFromPort() { return fromPort; }

    public void setFromPort(int index) { this.fromPort = index; }

    public int getToPort() { return toPort; }

    public void setToPort(int index) { this.toPort = index; }

    public float getBow() { return bow; }

    /**
     * Seitliche Auslenkung der Route, als Anteil ihrer L&auml;nge. Negative Werte
     * biegen zur anderen Seite &mdash; damit lassen sich Hin- und R&uuml;ckweg als zwei
     * getrennte Fahrrinnen zeichnen, so wie es sie auch auf See gibt.
     */
    public void setBow(float bow) {
        this.bow = Math.max(-1.5f, Math.min(1.5f, bow));
    }

    public boolean isTwoWay() { return twoWay; }

    /** Ob auf dieser Route auch zur&uuml;ckgefahren wird. Nur f&uuml;r die Darstellung der Linie. */
    public void setTwoWay(boolean b) { this.twoWay = b; }

    // ------------------------------------------------------------ Geometrie

    /**
     * Punkt auf der Route bei Fortschritt {@code t} (0 = Startha
     * fen, 1 = Zielhafen).
     *
     * @param a Position des Starthafens
     * @param b Position des Zielhafens
     */
    public Vec3 pointAt(Vec3 a, Vec3 b, float t) {
        Vec3 c = control(a, b);
        float u = 1f - t;
        float w0 = u * u;
        float w1 = 2f * u * t;
        float w2 = t * t;
        return new Vec3(
                a.x * w0 + c.x * w1 + b.x * w2,
                0f,
                a.z * w0 + c.z * w1 + b.z * w2);
    }

    /** Normierte Fahrtrichtung auf der Route bei Fortschritt {@code t}. */
    public Vec3 tangentAt(Vec3 a, Vec3 b, float t) {
        Vec3 c = control(a, b);
        float u = 1f - t;
        float dx = 2f * u * (c.x - a.x) + 2f * t * (b.x - c.x);
        float dz = 2f * u * (c.z - a.z) + 2f * t * (b.z - c.z);
        Vec3 d = new Vec3(dx, 0f, dz);
        return (d.length() < 1e-6f) ? new Vec3(0, 0, 1) : d.normalize();
    }

    /**
     * Der Kontrollpunkt: Mitte zwischen den H&auml;fen, seitlich um {@link #getBow()}
     * versetzt. Die Senkrechte in der XZ-Ebene ist {@code (-dz, 0, dx)}.
     */
    private Vec3 control(Vec3 a, Vec3 b) {
        float mx = (a.x + b.x) * 0.5f;
        float mz = (a.z + b.z) * 0.5f;
        float dx = b.x - a.x;
        float dz = b.z - a.z;
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-6f) {
            return new Vec3(mx, 0f, mz);
        }
        // Der Kontrollpunkt liegt beim Doppelten der gewuenschten Auslenkung: Eine
        // quadratische Bezier laeuft nur halb so weit hinaus wie ihr Stuetzpunkt.
        float off = bow * len * 2f;
        return new Vec3(mx + (-dz / len) * off, 0f, mz + (dx / len) * off);
    }

    public String displayName() {
        return (name == null || name.isEmpty()) ? "Route" : name;
    }

    @Override
    public String toString() {
        return displayName() + " (" + fromPort + " -> " + toPort + ")";
    }
}
