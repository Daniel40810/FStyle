package com.dan.rayphong.sky;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.io.Serializable;

/**
 * <b>Atmosphere</b> &mdash; Himmel, Horizontdunst, Sonnenstand und die Wassers&auml;ule
 * unterhalb der Oberfl&auml;che als wiederverwendbarer Satz von 2D-Lagen.
 *
 * <p>Alles hier Gemalte liegt <i>hinter</i> oder <i>vor</i> der gerasterten
 * Geometrie, nie darin. Das ist kein Kompromiss, sondern die richtige
 * Aufteilung: Ein Himmelsverlauf, ein Dunstband oder ein Sonnenhalo sind
 * bildschirmf&uuml;llende Farbverl&auml;ufe ohne Tiefe &mdash; sie durch den Rasterizer zu
 * schicken w&uuml;rde nur Rechenzeit kosten und s&auml;he schlechter aus, weil
 * {@code Graphics2D} hier mit voller Aufl&ouml;sung und Antialiasing arbeitet,
 * w&auml;hrend das 3D-Bild oft verkleinert gerendert wird.</p>
 *
 * <p><b>Der Horizonttrick:</b> {@link #paintBackdrop} l&auml;sst den Himmelsverlauf
 * nicht am Horizont enden, sondern darunter mit exakt derselben Rampe
 * weiterlaufen, mit der {@link #paintFogBand} das gerenderte Wasser in den Dunst
 * blendet. Damit verschwindet die endliche Kante eines Wassernetzes: Der
 * Streifen zwischen Horizont und Netzrand, in dem gar keine Geometrie
 * gerendert wurde, hat dieselbe Farbe wie stark verdunstetes fernes Wasser
 * &mdash; die Naht ist unsichtbar, ohne das Netz aufzubl&auml;hen.</p>
 *
 * <p>Steht die Kamera unter der Wasserlinie, liefert {@link #paintUnderwaterBackdrop}
 * das Gegenst&uuml;ck: eine nach unten hin absorbierende Wassers&auml;ule mit hellem
 * Deckel dort, wo von unten die Oberfl&auml;che zu sehen w&auml;re.</p>
 *
 * @author com.dan
 */
public class Atmosphere implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Vorgabe f&uuml;r {@link #setFogDepth}: Anteil der Bildh&ouml;he, &uuml;ber den der Dunst
     * unterhalb des Horizonts ausl&auml;uft.
     *
     * <p>Himmelsrampe und Dunstband m&uuml;ssen zwingend <i>denselben</i> Wert
     * benutzen, sonst reisst die Naht zwischen gerendertem Wasser und gemaltem
     * Dunst auf und die endliche Netzkante wird sichtbar. Genau deshalb ist das
     * eine gemeinsame Zahl und keine zwei.</p>
     */
    public static final float DEFAULT_FOG_DEPTH = 0.42f;

    // ------------------------------------------------------------ Sonne

    private float sunAzimuth = 204f;
    private float sunElevation = 3.5f;
    private Color sunColor = new Color(0xFF, 0xD9, 0x9E);
    private boolean showSunDisc = true;
    private float sunHaloScale = 0.42f;

    // ------------------------------------------------------------ Farben

    private Color skyTop = new Color(0x0A, 0x18, 0x24);
    private Color horizonColor = new Color(0x2C, 0x4A, 0x5C);
    private Color deepColor = new Color(0x06, 0x18, 0x22);

    // ------------------------------------------------------------ Dunst

    private float fogStrength = 0.9f;
    private float fogDepth = DEFAULT_FOG_DEPTH;

    public Atmosphere() { }

    // ------------------------------------------------------------ Properties

    public float getSunAzimuth() { return sunAzimuth; }

    /** Sonnenazimut in Grad (0 = entlang +Z, 90 = entlang +X). */
    public void setSunAzimuth(float degrees) { this.sunAzimuth = degrees; }

    public float getSunElevation() { return sunElevation; }

    /** Sonnenh&ouml;he in Grad &uuml;ber dem Horizont; negativ = untergegangen. */
    public void setSunElevation(float degrees) { this.sunElevation = clamp(degrees, -20f, 89f); }

    public Color getSunColor() { return sunColor; }

    public void setSunColor(Color c) { if (c != null) { this.sunColor = c; } }

    public boolean isShowSunDisc() { return showSunDisc; }

    public void setShowSunDisc(boolean b) { this.showSunDisc = b; }

    public float getSunHaloScale() { return sunHaloScale; }

    /** Halo-Radius als Anteil der kleineren Bildkante. */
    public void setSunHaloScale(float v) { this.sunHaloScale = clamp(v, 0.05f, 1.5f); }

    public Color getSkyTop() { return skyTop; }

    public void setSkyTop(Color c) { if (c != null) { this.skyTop = c; } }

    public Color getHorizonColor() { return horizonColor; }

    public void setHorizonColor(Color c) { if (c != null) { this.horizonColor = c; } }

    public Color getDeepColor() { return deepColor; }

    /** Farbe unterhalb des Horizonts bzw. der Wassers&auml;ule. */
    public void setDeepColor(Color c) { if (c != null) { this.deepColor = c; } }

    public float getFogStrength() { return fogStrength; }

    public void setFogStrength(float v) { this.fogStrength = clamp(v, 0f, 1f); }

    public float getFogDepth() { return fogDepth; }

    /**
     * Tiefe des Dunstauslaufs als Anteil der Bildh&ouml;he. Gr&ouml;&szlig;ere Werte
     * verschleiern mehr Wasser vor dem Horizont &mdash; und verstecken damit eine
     * weiter innen liegende Netzkante.
     */
    public void setFogDepth(float v) { this.fogDepth = clamp(v, 0.01f, 0.9f); }

    // ------------------------------------------------------------ Geometrie

    /** Einheitsvektor vom Ursprung zur Sonne. */
    public Vec3 sunDirection() {
        float az = (float) Math.toRadians(sunAzimuth);
        float el = (float) Math.toRadians(sunElevation);
        float cos = (float) Math.cos(el);
        return new Vec3(cos * (float) Math.sin(az), (float) Math.sin(el), cos * (float) Math.cos(az));
    }

    // ------------------------------------------------------------ Lagen

    /**
     * Himmel als vertikaler Verlauf, unterhalb des Horizonts weiterlaufend bis in
     * die Tiefenfarbe. Immer als erste Lage zeichnen.
     *
     * @param horizonY Bildschirm-Y der Horizontlinie (siehe {@link Camera#horizonScreenY})
     */
    public void paintBackdrop(Graphics2D g2, int w, int h, float horizonY) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Color haze = horizonColor;
        Color top = darken(blend(haze, skyTop, 0.72f), 0.18f);
        Color below = darken(deepColor, 0.35f);

        float hy = clamp(horizonY, -h * 8f, h * 8f);
        float frac = clamp(hy / h, 0.0005f, 0.9990f);
        float fogFrac = Math.min(0.9995f, frac + fogDepth);

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setPaint(new LinearGradientPaint(
                    new Point2D.Float(0, 0), new Point2D.Float(0, h),
                    new float[] { 0f, Math.max(0.0001f, frac * 0.55f), frac,
                                  frac + (fogFrac - frac) * 0.34f, fogFrac, 1f },
                    new Color[] { top, blend(top, haze, 0.55f), haze,
                                  blend(haze, below, 0.58f), below, below }));
            gg.fillRect(0, 0, w, h);
        } finally {
            gg.dispose();
        }
    }

    /**
     * Gegenst&uuml;ck f&uuml;r eine Kamera unter der Wasserlinie: eine Wassers&auml;ule, die
     * nach unten hin absorbiert, mit hellem Deckel dort, wo von unten die
     * Oberfl&auml;che zu sehen ist.
     *
     * <p>Warum ein eigener Verlauf und nicht dasselbe Bild gespiegelt: Unter Wasser
     * kehrt sich die Helligkeitsverteilung um. Oben ist es hell (die Oberfl&auml;che
     * l&auml;sst Licht durch), nach unten wird es schnell dunkel und blaugr&uuml;n, weil
     * Wasser die roten Anteile zuerst schluckt. Genau diese Umkehr macht den
     * Blick unter die Wasserlinie sofort lesbar.</p>
     *
     * @param surfaceY Bildschirm-Y der von unten gesehenen Wasseroberfl&auml;che
     */
    public void paintUnderwaterBackdrop(Graphics2D g2, int w, int h, float surfaceY) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Color surface = blend(lighten(deepColor, 0.40f), horizonColor, 0.30f);
        Color mid = darken(deepColor, 0.22f);
        Color abyss = darken(deepColor, 0.80f);

        // Von unten liegt die Oberflaeche OBERHALB der Horizontlinie und fuellt bei
        // aufwaerts gerichteter Kamera das halbe bis ganze Bild. Der Verlauf ist
        // deshalb oben am hellsten und wird zur Horizontlinie hin dunkler; erst
        // darunter beginnt das freie Wasser und schliesslich die Tiefe. Ein an der
        // Horizontlinie angesetzter heller Streifen -- die naheliegende Uebertragung
        // vom Ueberwasserfall -- ergaebe genau die falsche Richtung.
        float a = clamp(surfaceY / h, 0.05f, 0.95f);
        float b = Math.min(0.995f, a + 0.22f);

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setPaint(new LinearGradientPaint(
                    new Point2D.Float(0, 0), new Point2D.Float(0, h),
                    new float[] { 0f, Math.max(0.001f, a * 0.55f), a,
                                  a + (b - a) * 0.5f, b, 1f },
                    new Color[] { lighten(surface, 0.16f), surface,
                                  blend(surface, mid, 0.65f),
                                  mid, blend(mid, abyss, 0.6f), abyss }));
            gg.fillRect(0, 0, w, h);
        } finally {
            gg.dispose();
        }
    }

    /**
     * Dunstband unterhalb der Horizontlinie: verschleiert entfernte Wellen und
     * verdeckt zugleich die harte Kante eines endlichen Wassernetzes. Nach der
     * Geometrie zeichnen.
     */
    public void paintFogBand(Graphics2D g2, int w, int h, float horizonY) {
        if (fogStrength <= 0.01f || horizonY > h) {
            return;
        }
        float top = Math.max(0f, horizonY);
        float depth = Math.max(8f, h * fogDepth);
        int a = Math.round(252 * fogStrength);

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.clipRect(0, Math.round(top), w, h);
            gg.setPaint(new LinearGradientPaint(
                    new Point2D.Float(0, top), new Point2D.Float(0, top + depth),
                    new float[] { 0f, 0.34f, 1f },
                    new Color[] { withAlpha(horizonColor, a),
                                  withAlpha(horizonColor, Math.round(a * 0.42f)),
                                  withAlpha(horizonColor, 0) }));
            gg.fillRect(0, Math.round(top), w, h - Math.round(top));
        } finally {
            gg.dispose();
        }
    }

    /**
     * Sonnenscheibe mit Halo an der projizierten Sonnenposition. Bewusst
     * <i>nach</i> dem Dunst zeichnen &mdash; das Halo bl&uuml;ht dann auch &uuml;ber das
     * Wasser, statt an der Wasserlinie hart abzurei&szlig;en.
     */
    public void paintSunDisc(Graphics2D g2, int w, int h, Camera camera) {
        if (!showSunDisc || camera == null) {
            return;
        }
        float[] scr = camera.project(sunDirection().scale(200f), w, h);
        if (scr == null) {
            return;
        }
        // Untergehend ausblenden: Die Scheibe verschwindet, das Halo bleibt noch
        // eine Weile stehen. Ohne diese Staffelung stuende bei negativer
        // Sonnenhoehe eine volle weisse Kugel unter dem Horizont.
        // Bewusst so gelegt, dass beide Faktoren bei jeder Sonne UEBER dem Horizont
        // exakt 1 sind: Das Ausblenden ist eine Ergaenzung fuer untergegangene
        // Sonnen und darf am bewaehrten Tagbild nichts veraendern.
        float el = sunElevation;
        float disc = clamp((el + 2f) / 2f, 0f, 1f);
        float glow = clamp((el + 6f) / 6f, 0f, 1f);
        if (glow <= 0.01f) {
            return;
        }
        float halo = Math.max(24f, Math.min(w, h) * sunHaloScale);
        float core = Math.max(3f, Math.min(w, h) * 0.021f);

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setPaint(new RadialGradientPaint(
                    new Point2D.Float(scr[0], scr[1]), halo,
                    new float[] { 0f, 0.16f, 0.45f, 1f },
                    new Color[] { withAlpha(sunColor, Math.round(132 * glow)),
                                  withAlpha(sunColor, Math.round(54 * glow)),
                                  withAlpha(sunColor, Math.round(16 * glow)),
                                  withAlpha(sunColor, 0) }));
            gg.fill(new Ellipse2D.Float(scr[0] - halo, scr[1] - halo, halo * 2, halo * 2));
            if (disc > 0.01f) {
                gg.setColor(withAlpha(lighten(sunColor, 0.6f), Math.round(225 * disc)));
                gg.fill(new Ellipse2D.Float(scr[0] - core, scr[1] - core, core * 2, core * 2));
            }
        } finally {
            gg.dispose();
        }
    }

    // ------------------------------------------------------------ Farbhilfen
    // Bewusst lokal statt aus com.dan.fstyle: rayphong bleibt damit eine
    // eigenstaendige Render-Bibliothek ohne Abhaengigkeit zur UI-Schicht.

    static Color blend(Color a, Color b, float t) {
        float k = clamp(t, 0f, 1f);
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * k),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * k));
    }

    static Color lighten(Color c, float amount) {
        return blend(c, Color.WHITE, amount);
    }

    static Color darken(Color c, float amount) {
        return blend(c, Color.BLACK, amount);
    }

    static Color withAlpha(Color c, int alpha) {
        int a = alpha < 0 ? 0 : (alpha > 255 ? 255 : alpha);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
