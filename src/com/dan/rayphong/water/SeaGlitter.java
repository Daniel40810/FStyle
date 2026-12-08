package com.dan.rayphong.water;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * <b>SeaGlitter</b> &mdash; die Sonnenstra&szlig;e auf bewegtem Wasser.
 *
 * <p>Gesucht sind die Stellen, an denen die Wasseroberfl&auml;che die Sonne genau ins
 * Auge des Betrachters spiegelt. Ausgewertet wird der klassische
 * Halfway-Vektor: Liegt die Wellennormale nahe an der Winkelhalbierenden
 * zwischen Sonnenrichtung und Blickrichtung, blitzt der Punkt auf. Ein sehr
 * hoher Glanzexponent macht daraus die charakteristisch harten, einzeln
 * aufblitzenden Funken statt eines weichen Lichtflecks.</p>
 *
 * <p><b>Warum nicht im Rasterizer?</b> Ein Glanzlicht dieser Sch&auml;rfe liegt
 * zwischen den Vertices eines Wassernetzes und f&auml;llt bei interpolierten
 * Normalen fast immer durchs Raster &mdash; man s&auml;he ein flackerndes
 * Dreiecksmuster. Weil die Funken hier direkt aus derselben analytischen
 * Wellenformel abgetastet werden wie das Mesh, sitzt jeder exakt auf seiner
 * Welle und ist von der Netzaufl&ouml;sung unabh&auml;ngig.</p>
 *
 * @author com.dan
 */
public class SeaGlitter implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Ein einzelner Funken in Bildschirmkoordinaten. */
    public static final class Spark {
        public float x, y;
        public float intensity;
        public float size;
    }

    private int density = 64;
    private float intensity = 1f;
    private float exponent = 900f;
    private float threshold = 0.995f;

    public SeaGlitter() { }

    public int getDensity() { return density; }

    /** Abtastungen pro Kante des Wasserfeldes. Quadratischer Aufwand. */
    public void setDensity(int density) {
        this.density = Math.max(0, Math.min(256, density));
    }

    public float getIntensity() { return intensity; }

    public void setIntensity(float v) { this.intensity = Math.max(0f, v); }

    public float getExponent() { return exponent; }

    /** Glanzexponent &mdash; h&ouml;her ergibt kleinere, h&auml;rtere Funken. */
    public void setExponent(float v) { this.exponent = Math.max(1f, v); }

    public float getThreshold() { return threshold; }

    /**
     * Vorfilter auf den Halfway-Vektor: Nur Punkte oberhalb dieses Werts werden
     * &uuml;berhaupt potenziert. Spart den teuren {@code Math.pow}-Aufruf f&uuml;r die
     * &uuml;berwiegende Mehrheit der Abtastpunkte.
     */
    public void setThreshold(float v) { this.threshold = Atmos.clamp(v, 0.5f, 0.9999f); }

    /**
     * Tastet das Wasserfeld ab und liefert die sichtbaren Funken.
     *
     * @param surface   Wellenfeld
     * @param t         Zeit in Sekunden
     * @param fieldSize Kantenl&auml;nge des abgetasteten Bereichs
     * @param sun       Einheitsvektor zur Sonne
     * @param camera    aktualisierte Kamera
     * @param w         Zielbreite in Pixeln
     * @param h         Zielh&ouml;he in Pixeln
     */
    public List<Spark> build(WaterSurface surface, float t, float fieldSize,
                             Vec3 sun, Camera camera, int w, int h) {
        List<Spark> out = new ArrayList<Spark>();
        if (density <= 0 || intensity <= 0f || w <= 0 || h <= 0 || surface == null || camera == null) {
            return out;
        }
        Vec3 cameraPos = camera.getPosition();
        float step = fieldSize / density;
        float half = fieldSize * 0.5f;

        for (int iz = 0; iz < density; iz++) {
            for (int ix = 0; ix < density; ix++) {
                // Deterministisches Jitter, damit kein Abtastraster sichtbar wird.
                float jx = hash(ix * 73856093 ^ iz * 19349663);
                float jz = hash(ix * 83492791 ^ iz * 2971215073L);
                float x = -half + (ix + jx) * step;
                float z = -half + (iz + jz) * step;

                Vec3 p = surface.displace(x, z, t);
                Vec3 nrm = surface.normalAt(x, z, t);
                Vec3 viewDir = cameraPos.sub(p).normalize();
                Vec3 halfway = sun.add(viewDir).normalize();

                float ndh = nrm.dot(halfway);
                if (ndh <= threshold) {
                    continue;
                }
                float spec = (float) Math.pow(ndh, exponent);
                if (spec < 0.03f) {
                    continue;
                }

                float[] scr = camera.project(p, w, h);
                if (scr == null || scr[0] < -20 || scr[0] > w + 20 || scr[1] < -20 || scr[1] > h + 20) {
                    continue;
                }
                Spark sp = new Spark();
                sp.x = scr[0];
                sp.y = scr[1];
                sp.intensity = spec;
                // Nahe Funken groesser als ferne - sonst wirkt die Sonnenstrasse flach.
                sp.size = Atmos.clamp(46f / Math.max(scr[2], 1f), 0.5f, 2.2f);
                out.add(sp);
            }
        }
        return out;
    }

    /** Zeichnet zuvor gebaute Funken. */
    public void paint(Graphics2D g2, List<Spark> sparks, Color warm) {
        if (sparks == null || sparks.isEmpty()) {
            return;
        }
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            for (int i = 0; i < sparks.size(); i++) {
                Spark s = sparks.get(i);
                float a = Atmos.clamp(s.intensity * intensity, 0f, 1f);
                float r = Math.max(1.2f, s.size * (0.6f + 1.2f * a) * 2.4f);
                gg.setPaint(new RadialGradientPaint(
                        new Point2D.Float(s.x, s.y), r,
                        new float[] { 0f, 0.26f, 1f },
                        new Color[] { alpha(warm, Math.round(245 * a)),
                                      alpha(warm, Math.round(90 * a)),
                                      alpha(warm, 0) }));
                gg.fill(new Ellipse2D.Float(s.x - r, s.y - r, r * 2, r * 2));
            }
        } finally {
            gg.dispose();
        }
    }

    private static Color alpha(Color c, int a) {
        int v = a < 0 ? 0 : (a > 255 ? 255 : a);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), v);
    }

    /**
     * Deterministischer Pseudo-Zufall in [0,1) aus einem Ganzzahlschl&uuml;ssel
     * (SplitMix-Mischschritt). Bewusst identisch zu der Fassung, die vor der
     * Auslagerung im Bojenfeld stand &mdash; gleicher Schl&uuml;ssel, gleiches
     * Funkelmuster, damit die Migration am Bild nachweisbar nichts ver&auml;ndert.
     */
    private static float hash(long key) {
        long x = key * 0x9E3779B97F4A7C15L;
        x ^= (x >>> 29);
        x *= 0xBF58476D1CE4E5B9L;
        x ^= (x >>> 32);
        return ((x >>> 40) & 0xFFFF) / 65535f;
    }

    /** Winzige Klemm-Hilfe, damit dieses Paket ohne UI-Abh&auml;ngigkeit auskommt. */
    static final class Atmos {
        private Atmos() { }
        static float clamp(float v, float lo, float hi) {
            return v < lo ? lo : (v > hi ? hi : v);
        }
    }
}
