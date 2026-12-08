package com.dan.faquarium;

import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ein schwebender Datenpunkt im Becken: fachliche Daten (Label, Wert, Details) plus
 * Live-Zustand der Stroemungssimulation (Position, Geschwindigkeit, Eigenrotation).
 *
 * <p>Bewusst eine schlanke, mutierbare Klasse und kein unveraenderlicher Wert-Typ: die
 * Physik schreibt pro Frame direkt in {@code position}/{@code velocity}, und eine
 * Neu-Allokation von tausenden Punkten pro Sekunde waere in einem 16&nbsp;ms-Timer
 * unnoetiger GC-Druck (siehe Qualitaetsregel "keine vielen Allokationen im Tick").</p>
 *
 * <p>Die Physikfelder sind package-private-schreibbar ueber die Setter, damit
 * {@link FAquariumCurrent} sie fortschreiben kann, aber auch oeffentlich lesbar,
 * damit Anwendungscode z.&nbsp;B. eine Startposition vorgeben kann.</p>
 */
public class FAquariumPoint {

    private String label = "";
    private double value;
    private Color color = new Color(0x00B5AD);
    private FAquariumShape shape = FAquariumShape.SPHERE;
    private float radius = 0.32f;

    /** Zusatzinformationen fuer das Hover-Popup, Reihenfolge bleibt wie eingefuegt. */
    private final Map<String, String> details = new LinkedHashMap<String, String>();

    // ---- Live-Zustand der Simulation ---------------------------------

    private Vec3 position = Vec3.ZERO;
    private Vec3 velocity = Vec3.ZERO;

    /** Aktueller Eigendrehwinkel (rad) um die drei Achsen — rein visuell. */
    private float spinX, spinY, spinZ;

    /** Individuelle Drehgeschwindigkeit, damit nicht alle Objekte synchron rotieren. */
    private float spinSpeedX = 0.004f, spinSpeedY = 0.007f, spinSpeedZ = 0.002f;

    /**
     * Phasenversatz fuer die Stroemungs-Sinusse. Ohne diesen Offset laufen alle Punkte
     * exakt im Gleichtakt und das Becken wirkt wie eine Marschkolonne statt wie Wasser.
     */
    private float phase;

    /**
     * Bremsfaktor 0..1: 0 = frei treibend, 1 = vollstaendig angehalten. Wird beim Hover
     * weich hochgefahren ("Hover bremst ein Objekt") und danach wieder abgebaut.
     */
    private float brake;

    /** Weich animierter Hervorhebungsgrad 0..1 (Glanz/Groesse beim Hover). */
    private float highlight;

    public FAquariumPoint() {
    }

    public FAquariumPoint(String label, double value) {
        this.label = label;
        this.value = value;
    }

    public FAquariumPoint(String label, double value, Color color, FAquariumShape shape, float radius) {
        this.label = label;
        this.value = value;
        this.color = color;
        this.shape = shape;
        this.radius = radius;
    }

    // ---- Fachliche Properties ----------------------------------------

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color == null ? new Color(0x00B5AD) : color;
    }

    public FAquariumShape getShape() {
        return shape;
    }

    public void setShape(FAquariumShape shape) {
        this.shape = shape == null ? FAquariumShape.SPHERE : shape;
    }

    public float getRadius() {
        return radius;
    }

    public void setRadius(float radius) {
        this.radius = Math.max(0.02f, radius);
    }

    /** Direkt bearbeitbare Detail-Map fuer das Hover-Popup (Einfuegereihenfolge bleibt erhalten). */
    public Map<String, String> getDetails() {
        return details;
    }

    /** Bequemer Fluent-Zusatz: {@code p.detail("Region", "EU").detail("Status", "ok")}. */
    public FAquariumPoint detail(String key, String value) {
        details.put(key, value);
        return this;
    }

    // ---- Simulationszustand ------------------------------------------

    public Vec3 getPosition() {
        return position;
    }

    public void setPosition(Vec3 position) {
        this.position = position == null ? Vec3.ZERO : position;
    }

    public Vec3 getVelocity() {
        return velocity;
    }

    public void setVelocity(Vec3 velocity) {
        this.velocity = velocity == null ? Vec3.ZERO : velocity;
    }

    public float getSpinX() {
        return spinX;
    }

    public void setSpinX(float spinX) {
        this.spinX = spinX;
    }

    public float getSpinY() {
        return spinY;
    }

    public void setSpinY(float spinY) {
        this.spinY = spinY;
    }

    public float getSpinZ() {
        return spinZ;
    }

    public void setSpinZ(float spinZ) {
        this.spinZ = spinZ;
    }

    public float getSpinSpeedX() {
        return spinSpeedX;
    }

    public void setSpinSpeedX(float v) {
        this.spinSpeedX = v;
    }

    public float getSpinSpeedY() {
        return spinSpeedY;
    }

    public void setSpinSpeedY(float v) {
        this.spinSpeedY = v;
    }

    public float getSpinSpeedZ() {
        return spinSpeedZ;
    }

    public void setSpinSpeedZ(float v) {
        this.spinSpeedZ = v;
    }

    public float getPhase() {
        return phase;
    }

    public void setPhase(float phase) {
        this.phase = phase;
    }

    public float getBrake() {
        return brake;
    }

    public void setBrake(float brake) {
        this.brake = clamp01(brake);
    }

    public float getHighlight() {
        return highlight;
    }

    public void setHighlight(float highlight) {
        this.highlight = clamp01(highlight);
    }

    private static float clamp01(float v) {
        if (v < 0f) {
            return 0f;
        }
        if (v > 1f) {
            return 1f;
        }
        return v;
    }

    @Override
    public String toString() {
        return "FAquariumPoint[" + label + " = " + value + "]";
    }
}
