package com.dan.fshoal;

import java.awt.Color;

/**
 * Ein Schwarm-Agent &mdash; die Laufzeit-Repr&auml;sentation genau eines
 * {@link FShoalDataPoint}.
 *
 * <p>Position und Geschwindigkeit liegen bewusst als einzelne {@code float}-Felder vor und
 * nicht als {@code Vec3}: die O(n&sup2;)-Nachbarschaftsschleife l&auml;uft 60&times;/s und darf
 * keine Objekte allokieren. In {@code Vec3} umgewandelt wird erst beim Rendern.</p>
 *
 * @author com.dan
 */
public class FBoid {

    // --- Bindung an die Daten -------------------------------------------
    /** Zugeh&ouml;riger Datenpunkt, nie {@code null}. */
    public FShoalDataPoint point;

    /** Index der Kategorie in der Kategorien-Liste des Schwarms (schneller Vergleich). */
    public int categoryIndex;

    /** Farbe aus der Kategorie. */
    public Color color = Color.WHITE;

    /** Klassifizierte Datenqualit&auml;t. */
    public FShoalQuality quality = FShoalQuality.CONSISTENT;

    /** Robuster z-Score des Werts innerhalb der eigenen Kategorie. */
    public float robustZ;

    /** Konformit&auml;t 0..1 &mdash; 1 = mittig in der Kategorie, 0 = extremer Ausrei&szlig;er. */
    public float conformity = 1f;

    /** Skalierung des Fisch-Mesh (aus dem Wert abgeleitet). */
    public float size = 1f;

    // --- Physik ----------------------------------------------------------
    public float px, py, pz;
    public float vx, vy, vz;

    /** Akkumulierte Beschleunigung des aktuellen Ticks. */
    public float ax, ay, az;

    // --- Darstellung -----------------------------------------------------
    /** Phase des Schwanzschlags in Radiant, l&auml;uft mit der Geschwindigkeit. */
    public float tailPhase;

    /** 1 = eingefroren (angeklickt), 0 = schwimmt. Weich interpoliert f&uuml;r sanftes Anhalten. */
    public float freeze;

    /** Zielwert von {@link #freeze}. */
    public boolean frozen;

    /** Zuletzt berechnete Bildschirmposition (f&uuml;r Picking und Overlay-Anker). */
    public float screenX, screenY, screenDepth;

    /** Perspektivisch korrekter Bildschirmradius des Fisches in Pixeln. */
    public float screenRadius = 10f;

    /** Ob {@link #screenX}/{@link #screenY} im aktuellen Frame g&uuml;ltig sind. */
    public boolean screenValid;

    public FBoid(FShoalDataPoint point) {
        this.point = point;
    }

    public float speed() {
        return (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
    }

    /** Setzt die Beschleunigung des Ticks zur&uuml;ck. */
    public void clearAcceleration() {
        ax = 0f;
        ay = 0f;
        az = 0f;
    }

    /** Addiert eine Kraft, begrenzt auf {@code maxForce}. */
    public void addForce(float fx, float fy, float fz, float weight, float maxForce) {
        float len = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        if (len < 1e-6f) {
            return;
        }
        float scale = weight / len;
        float nx = fx * scale;
        float ny = fy * scale;
        float nz = fz * scale;
        float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl > maxForce) {
            float k = maxForce / nl;
            nx *= k;
            ny *= k;
            nz *= k;
        }
        ax += nx;
        ay += ny;
        az += nz;
    }

    @Override
    public String toString() {
        return "FBoid[" + (point == null ? "?" : point.getLabel()) + " q=" + quality + "]";
    }
}
