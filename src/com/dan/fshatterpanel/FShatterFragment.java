package com.dan.fshatterpanel;

import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Eine einzelne Glasscherbe eines {@link FShatterPanel}.
 *
 * <p>Die Scherbe kennt ihre Voronoi-Zelle ({@link #shape}, in Koordinaten des
 * Schnappschusses) und ihren Schwerpunkt. Alles andere ist Physik-Zustand:
 * Versatz zur Ruhelage, Geschwindigkeit, Drehung, Deckkraft und Skalierung.</p>
 *
 * <p>Die Ruhelage ist immer {@code dx = dy = 0}, {@code angle = 0},
 * {@code scale = 1}, {@code alpha = 1} &ndash; dann deckt sich die Scherbe
 * exakt mit ihrem Ausschnitt im Schnappschuss und der Bruch ist unsichtbar.</p>
 *
 * @author com.dan
 */
public class FShatterFragment {

    /** Voronoi-Zelle in Schnappschuss-Koordinaten. */
    public final Path2D.Float shape;

    /** Schwerpunkt der Zelle &ndash; Dreh- und Skalierzentrum. */
    public final float cx;
    /** Schwerpunkt der Zelle &ndash; Dreh- und Skalierzentrum. */
    public final float cy;

    /** Umschliessendes Rechteck der Zelle &ndash; einmal berechnet, fuer Verlaeufe. */
    public final Rectangle2D bounds;

    /** Versatz zur Ruhelage in Pixeln. */
    public float dx;
    /** Versatz zur Ruhelage in Pixeln. */
    public float dy;

    /** Geschwindigkeit in Pixeln pro Frame. */
    public float vx;
    /** Geschwindigkeit in Pixeln pro Frame. */
    public float vy;

    /** Drehwinkel im Bogenmass. */
    public float angle;
    /** Winkelgeschwindigkeit im Bogenmass pro Frame. */
    public float angularVelocity;

    /** Deckkraft 0..1. */
    public float alpha = 1f;
    /** Skalierung, 1 = Ruhelage. */
    public float scale = 1f;

    /** Abstand des Schwerpunkts zum Einschlagpunkt (fuer Energieabfall). */
    public float impactDistance;

    public FShatterFragment(Path2D.Float shape, float cx, float cy) {
        this.shape = shape;
        this.cx = cx;
        this.cy = cy;
        this.bounds = shape.getBounds2D();
    }

    /** Setzt die Scherbe exakt auf ihre Ruhelage zurueck. */
    public void resetToRest() {
        dx = 0f; dy = 0f;
        vx = 0f; vy = 0f;
        angle = 0f; angularVelocity = 0f;
        alpha = 1f; scale = 1f;
    }

    // =========================================================================
    //  Physik
    // =========================================================================

    /**
     * Ein Frame Wegfliegen: Gravitation, Luftwiderstand, Drehung, Ausblenden.
     *
     * @param gravity Beschleunigung nach unten in Pixel/Frame^2
     * @param drag    Geschwindigkeitsdaempfung pro Frame (0.9&ndash;1.0)
     * @param fade    Alpha-Abbau pro Frame
     * @return {@code true}, solange die Scherbe noch sichtbar ist
     */
    public boolean updateShatter(float gravity, float drag, float fade) {
        vy += gravity;
        vx *= drag;
        vy *= drag;
        dx += vx;
        dy += vy;
        angle += angularVelocity;
        angularVelocity *= 0.995f;
        scale = Math.max(0.15f, scale - 0.0035f);
        alpha -= fade;
        if (alpha <= 0f) {
            alpha = 0f;
            return false;
        }
        return true;
    }

    /**
     * Ein Frame Zusammenfliegen: Sprungfeder zur Ruhelage mit Ueberschwingen,
     * Drehung und Skalierung federn mit.
     *
     * @param stiffness Federhaerte (0.05&ndash;0.30), groesser = schnelleres Einrasten
     * @param damping   Daempfung (0.60&ndash;0.95), kleiner = weniger Ueberschwingen
     * @param appear    Alpha-Zuwachs pro Frame
     * @return {@code true}, solange sich die Scherbe noch bewegt
     */
    public boolean updateHeal(float stiffness, float damping, float appear) {
        vx += (0f - dx) * stiffness;
        vy += (0f - dy) * stiffness;
        vx *= damping;
        vy *= damping;
        dx += vx;
        dy += vy;

        angularVelocity += (0f - angle) * stiffness;
        angularVelocity *= damping;
        angle += angularVelocity;

        scale += (1f - scale) * stiffness * 1.8f;
        alpha = Math.min(1f, alpha + appear);

        boolean moving =
                Math.abs(dx) > 0.35f || Math.abs(dy) > 0.35f ||
                Math.abs(vx) > 0.12f || Math.abs(vy) > 0.12f ||
                Math.abs(angle) > 0.006f || Math.abs(angularVelocity) > 0.004f ||
                Math.abs(1f - scale) > 0.010f || alpha < 1f;

        if (!moving) {
            resetToRest();
        }
        return moving;
    }
}
