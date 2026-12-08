package com.dan.fsealanemap;

import java.io.Serializable;

/**
 * <b>FPort</b> &mdash; ein Hafen: Anfang oder Ende einer Route.
 *
 * <p>Fachlich ist ein Hafen ein Zustand, in dem etwas ankommt oder losl&auml;uft
 * &mdash; ein System, eine Warteschlange, eine Stufe im Prozess. Seine Lage in der
 * Karte ist eine Darstellungsentscheidung und keine Fachinformation; deshalb
 * darf sie fehlen und wird dann vom Model verteilt.</p>
 *
 * @author com.dan
 */
public class FPort implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private String category;
    private float x;
    private float z;
    private boolean placed;
    private double throughput;

    public FPort() { }

    public FPort(String name) {
        this.name = name;
    }

    public FPort(String name, float x, float z) {
        this.name = name;
        setPosition(x, z);
    }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }

    public void setCategory(String category) { this.category = category; }

    public float getX() { return x; }

    public float getZ() { return z; }

    public void setPosition(float x, float z) {
        this.x = x;
        this.z = z;
        this.placed = true;
    }

    /** {@code false}, solange keine Lage gesetzt wurde &mdash; dann verteilt das Model. */
    public boolean isPlaced() { return placed; }

    public double getThroughput() { return throughput; }

    /** Umschlag des Hafens &mdash; bestimmt die Gr&ouml;&szlig;e der Mole. */
    public void setThroughput(double v) { this.throughput = Math.max(0d, v); }

    public String displayName() {
        return (name == null || name.isEmpty()) ? "Hafen" : name;
    }

    @Override
    public String toString() {
        return displayName();
    }
}
