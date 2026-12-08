package com.dan.fshoal;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Palette-Metadaten f&uuml;r {@link FShoal}. Das Icon wird programmatisch gemalt
 * (Wasser, Godray, drei Fischsilhouetten im T&uuml;rkis&rarr;Wein-Verlauf) &mdash;
 * keine externen Bild-Assets.
 *
 * @author com.dan
 */
public class FShoalBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FShoal.class);
        bd.setDisplayName("FShoal");
        bd.setShortDescription("Fischschwarm mit Boids-Physik: Größe = Wert, Farbe = Kategorie, "
                + "Schwarm-Zusammenhalt = Datenqualität.");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            list.add(describe("behavior", "Verhaltens-Preset der Boids-Simulation"));
            list.add(describe("model", "Datenquelle (FShoalModel)"));
            list.add(describe("animated", "Simulation läuft"));
            list.add(describe("renderScale", "Auflösung des 3D-Puffers (0.35..1.0) — kleiner = schneller"));
            list.add(describe("showLegend", "Legende für Kategorien und Datenqualität einblenden"));
            list.add(describe("showGodrays", "Lichtstrahlen von oben einblenden"));
            list.add(describe("showParticles", "Plankton-Partikel einblenden"));
            list.add(describe("highlightOutliers", "Ausreißer mit Signalring markieren"));
            list.add(describe("fogDensity", "Wassertrübung / Tiefenwirkung (0..1)"));
            list.add(describe("godrayCount", "Anzahl der Lichtstrahlen"));
            list.add(describe("godrayAlpha", "Deckkraft der Lichtstrahlen (0..1)"));
            list.add(describe("particleCount", "Anzahl Plankton-Partikel"));
            list.add(describe("minFishScale", "Fischgröße beim kleinsten Datenwert"));
            list.add(describe("maxFishScale", "Fischgröße beim größten Datenwert"));
            list.add(describe("cameraDistance", "Kamerabstand zum Schwarmzentrum"));
            list.add(describe("volumeHalfWidth", "Halbe Breite des Unterwasser-Volumens"));
            list.add(describe("volumeHalfHeight", "Halbe Höhe des Unterwasser-Volumens"));
            list.add(describe("volumeHalfDepth", "Halbe Tiefe des Unterwasser-Volumens"));
            list.add(describe("meshStacks", "Mesh-Auflösung längs (Performance)"));
            list.add(describe("meshSlices", "Mesh-Auflösung rundum (Performance)"));
        } catch (IntrospectionException e) {
            return null; // Introspection uebernimmt
        }
        return list.toArray(new PropertyDescriptor[list.size()]);
    }

    private static PropertyDescriptor describe(String name, String desc) throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FShoal.class);
        pd.setShortDescription(desc);
        return pd;
    }

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float s = size;

        // Wasserkoerper
        g2.setPaint(new GradientPaint(0, 0, new Color(0x10, 0x50, 0x60), 0, s, new Color(0x05, 0x0C, 0x16)));
        g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.16f, s * 0.16f));

        // Godray
        Path2D.Float ray = new Path2D.Float();
        ray.moveTo(s * 0.30f, 0);
        ray.lineTo(s * 0.46f, 0);
        ray.lineTo(s * 0.72f, s);
        ray.lineTo(s * 0.34f, s);
        ray.closePath();
        g2.setPaint(new GradientPaint(0, 0, new Color(0x8E, 0xE6, 0xFF, 90), 0, s, new Color(0x8E, 0xE6, 0xFF, 0)));
        g2.fill(ray);

        // Schwarm: zwei Fische im Verband ...
        g2.setPaint(new GradientPaint(0, s * 0.35f, TURQUOISE, s, s, WINE));
        drawFish(g2, s * 0.34f, s * 0.52f, s * 0.52f, -0.12f);
        drawFish(g2, s * 0.56f, s * 0.76f, s * 0.44f, -0.06f);

        // ... und einer, der ausschert: der Ausreisser in Signalfarbe.
        g2.setColor(new Color(0xE2, 0x4B, 0x4A));
        drawFish(g2, s * 0.72f, s * 0.26f, s * 0.40f, 0.70f);

        // Glanzkante oben
        g2.setColor(new Color(255, 255, 255, 46));
        g2.fill(new RoundRectangle2D.Float(s * 0.06f, s * 0.05f, s * 0.88f, s * 0.10f, s * 0.08f, s * 0.08f));

        g2.dispose();
        return img;
    }

    /** Kompakte Fischsilhouette: Ellipsenkoerper + dreieckige Schwanzflosse. */
    private static void drawFish(Graphics2D g2, float cx, float cy, float len, float angle) {
        java.awt.geom.AffineTransform old = g2.getTransform();
        g2.translate(cx, cy);
        g2.rotate(angle);
        float h = len * 0.42f;
        g2.fill(new Ellipse2D.Float(-len * 0.5f, -h * 0.5f, len * 0.78f, h));
        Path2D.Float tail = new Path2D.Float();
        tail.moveTo(len * 0.26f, 0);
        tail.lineTo(len * 0.52f, -h * 0.62f);
        tail.lineTo(len * 0.52f, h * 0.62f);
        tail.closePath();
        g2.fill(tail);
        g2.setTransform(old);
    }
}
