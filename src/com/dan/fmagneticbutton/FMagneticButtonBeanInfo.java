package com.dan.fmagneticbutton;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FMagneticButton}. Palette-Icons in 16&times;16 und
 * 32&times;32 werden programmatisch gemalt &mdash; kein Bild-Asset im JAR.
 *
 * <p>Das Icon zeigt das Motiv der Komponente: eine zum Cursor hin verzogene
 * Flüssigkapsel mit einem abgelösten Tropfen, verbunden durch eine echte
 * {@linkplain FMagneticHull#metaball Metaball-Brücke} &mdash; dasselbe
 * Verfahren, das die Komponente zur Laufzeit benutzt.</p>
 *
 * @author com.dan
 */
public class FMagneticButtonBeanInfo extends SimpleBeanInfo {

    private static final Class<FMagneticButton> BEAN = FMagneticButton.class;

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paint(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paint(32);
            default:
                return null;
        }
    }

    private Image paint(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            final Color turquoise = new Color(0x00, 0xB5, 0xAD);
            final Color wine      = new Color(0x8B, 0x00, 0x24);
            final Color halo      = new Color(0x7C, 0xFF, 0xF4);

            // Körper: zur oberen rechten Ecke verzogene Kapsel
            double bx = s * 0.14, by = s * 0.36;
            double bw = s * 0.62, bh = s * 0.30;
            double cx = bx + bw / 2, cy = by + bh / 2;
            double br = bh / 2;

            Path2D.Double blob = new Path2D.Double();
            blob.moveTo(bx, cy);
            blob.curveTo(bx, by - s * 0.06, bx + bw * 0.30, by - s * 0.10,
                         bx + bw * 0.62, by - s * 0.02);
            blob.curveTo(bx + bw * 0.95, by + s * 0.02, bx + bw, cy - br * 0.3,
                         bx + bw, cy);
            blob.curveTo(bx + bw, by + bh + s * 0.05, bx + bw * 0.60, by + bh + s * 0.04,
                         bx + bw * 0.30, by + bh);
            blob.curveTo(bx + bw * 0.08, by + bh - s * 0.01, bx, cy + br * 0.4, bx, cy);
            blob.closePath();

            // Tropfen oben rechts + Metaball-Bruecke
            double dx = s * 0.82, dy = s * 0.20, dr = s * 0.115;
            Area body = new Area(blob);
            body.add(new Area(new Ellipse2D.Double(dx - dr, dy - dr, dr * 2, dr * 2)));
            Path2D.Double bridge = FMagneticHull.metaball(
                    cx + bw * 0.28, cy - bh * 0.12, br * 0.95,
                    dx, dy, dr, 0.5, 2.4, s * 0.9);
            if (bridge != null) body.add(new Area(bridge));

            // Feldleuchten
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Double(dx, dy), (float) (dr * 3.2),
                    new float[] { 0f, 1f },
                    new Color[] { new Color(halo.getRed(), halo.getGreen(), halo.getBlue(), 110),
                                  new Color(halo.getRed(), halo.getGreen(), halo.getBlue(), 0) }));
            g.fill(new Ellipse2D.Double(dx - dr * 3.2, dy - dr * 3.2, dr * 6.4, dr * 6.4));

            // Füllung
            g.setPaint(new GradientPaint(0, (float) (by - s * 0.10f), turquoise,
                    0, (float) (by + bh + s * 0.05f), wine));
            g.fill(body);
            g.setColor(new Color(180, 220, 255, 45));
            g.fill(body);

            // Glanz
            g.setPaint(new GradientPaint((float) bx, 0, new Color(255, 255, 255, 105),
                    (float) (bx + bw * 0.28), 0, new Color(255, 255, 255, 0)));
            g.fill(new java.awt.geom.Rectangle2D.Double(bx, by - s * 0.10, bw * 0.28, bh + s * 0.18));

            // Rand
            g.setStroke(new BasicStroke(Math.max(0.9f, s / 20f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(140, 200, 255, 180));
            g.draw(body);

        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("variant",        "Farbvariante (PRIMARY / ACCENT / DANGER / SUCCESS / GHOST)"),
                    pd("mode",           "Cursor-Feld: ATTRACT / REPEL / JELLY"),

                    pd("magnetStrength", "Stärke des Cursor-Feldes"),
                    pd("magnetRadius",   "Reichweite des Cursor-Feldes in Pixeln"),
                    pd("parallax",       "Versatz des Labels zum Cursor (0..1)"),

                    pd("hullPoints",     "Kontrollpunkte der Hülle (8..96)"),
                    pd("stiffness",      "Rückstellkraft zur Ruheform"),
                    pd("damping",        "Dämpfung: kleiner = zappeliger"),
                    pd("tension",        "Oberflächenspannung (Kopplung der Nachbarpunkte)"),
                    pd("maxDeform",      "Maximale Auslenkung eines Punkts in Pixeln"),
                    pd("smoothing",      "Straffung der Kontur-Tangenten"),

                    pd("squashAmount",   "Stauchung beim Drücken"),
                    pd("clickImpulse",   "Wucht der Klick-Welle"),
                    pd("dropEnabled",    "Tropfen beim Loslassen ablösen"),
                    pd("dropRadius",     "Radius des Tropfens"),
                    pd("dropSpeed",      "Anfangsgeschwindigkeit des Tropfens"),
                    pd("dropGravity",    "Schwerkraft auf Tropfen"),
                    pd("dropReturnPull", "Rückzugskraft zum Körper"),
                    pd("maxDrops",       "Gleichzeitig fliegende Tropfen"),

                    pd("animated",       "Physik aktiv"),
                    pd("hoverEnabled",   "Hover-Reaktion aktiv"),
                    pd("shineVisible",   "Glanzstreifen sichtbar"),
                    pd("haloVisible",    "Feldleuchten sichtbar"),
                    pd("glowIntensity",  "Helligkeit des Feldleuchtens (0..2)"),

                    pd("arc",            "Eckenradius der Ruheform (999 = Kapsel)"),
                    pd("padX",           "Horizontaler Innenabstand"),
                    pd("padY",           "Vertikaler Innenabstand"),
                    pd("deformMargin",   "Freiraum für die Verformung"),
                    pd("rimStrokeWidth", "Strichbreite des Randes"),
                    pd("iconGap",        "Abstand Icon zu Text"),
                    pd("fIcon",          "Optionales Icon links vom Text"),

                    pd("haloColor",      "Farbe des Feldleuchtens (null = Variante)"),
                    pd("glassRim",       "Farbe des Randes"),
                    pd("glassBody",      "Farbe der Glasfüllung"),
                    pd("glassHighlight", "Farbe des Glanzstreifens"),
                    pd("shadowColor",    "Schattenfarbe"),
                    pd("normalTextColor","Textfarbe im Ruhezustand"),
                    pd("hoverTextColor", "Textfarbe beim Hover"),
                    pd("pressTextColor", "Textfarbe beim Drücken"),

                    pd("restAlpha",      "Glasfläche im Ruhezustand (0..255)"),
                    pd("hoverAlpha",     "Glasfläche beim Hover (0..255)"),
                    pd("pressAlpha",     "Glasfläche beim Drücken (0..255)"),
                    pd("hoverEaseIn",    "Easing beim Einblenden"),
                    pd("hoverEaseOut",   "Easing beim Ausblenden"),
                    pd("pressEase",      "Easing der Stauchung"),
                    pd("focusEase",      "Easing des Fokusrings"),
            };
        } catch (IntrospectionException ex) {
            return super.getPropertyDescriptors();
        }
    }

    private static PropertyDescriptor pd(String name, String desc)
            throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, BEAN);
        d.setShortDescription(desc);
        return d;
    }
}
