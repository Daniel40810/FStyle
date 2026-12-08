package com.dan.fbuoyfield;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * BeanInfo für {@link FBuoyField}: gemaltes Palette-Icon (16/32) im F-Stil und
 * beschriftete Properties für das NetBeans-Property-Sheet.
 *
 * @author com.dan
 */
public class FBuoyFieldBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);
    private static final Color DARK = new Color(0x0E, 0x14, 0x1C);
    private static final Color SUN = new Color(0xFF, 0xD9, 0x92);
    private static final Color SEA = new Color(0x0C, 0x33, 0x5E);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float s = size;
            float horizon = s * 0.46f;

            // Himmel
            g2.setColor(DARK);
            g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.16f, s * 0.16f));
            g2.setPaint(new LinearGradientPaint(
                    new Point2D.Float(0, 0), new Point2D.Float(0, horizon),
                    new float[] { 0f, 1f },
                    new Color[] { DARK, new Color(0x27, 0x3C, 0x55) }));
            g2.fill(new RoundRectangle2D.Float(0, 0, s, horizon + s * 0.1f, s * 0.16f, s * 0.16f));

            // Tief stehende Sonne mit Halo
            float sx = s * 0.68f;
            float sy = horizon - s * 0.06f;
            float halo = s * 0.30f;
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(sx, sy), halo,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(255, 217, 146, 170), new Color(255, 217, 146, 0) }));
            g2.fill(new Ellipse2D.Float(sx - halo, sy - halo, halo * 2, halo * 2));
            float sr = Math.max(1.1f, s * 0.072f);
            g2.setColor(SUN);
            g2.fill(new Ellipse2D.Float(sx - sr, sy - sr, sr * 2, sr * 2));

            // Wasser
            g2.setPaint(new GradientPaint(0, horizon, new Color(0x1B, 0x4C, 0x7E),
                                          0, s, SEA));
            g2.fill(new RoundRectangle2D.Float(0, horizon, s, s - horizon, s * 0.16f, s * 0.16f));
            g2.setColor(new Color(0x2A, 0x3E, 0x58));
            g2.fill(new java.awt.geom.Rectangle2D.Float(0, horizon - s * 0.02f, s, s * 0.05f));

            // Wellenkämme
            g2.setStroke(new BasicStroke(Math.max(0.7f, s * 0.032f)));
            g2.setColor(new Color(0, 181, 173, 130));
            for (int i = 0; i < 3; i++) {
                float y = horizon + s * (0.16f + i * 0.19f);
                GeneralPath p = new GeneralPath();
                p.moveTo(-s * 0.05f, y);
                p.quadTo(s * 0.25f, y - s * 0.06f, s * 0.5f, y);
                p.quadTo(s * 0.75f, y + s * 0.06f, s * 1.05f, y);
                g2.draw(p);
            }

            // Glitzerpfad zur Sonne
            g2.setColor(new Color(255, 232, 190, 190));
            for (int i = 0; i < 4; i++) {
                float t = i / 3f;
                float gx = sx + (s * 0.5f - sx) * t * 0.55f;
                float gy = horizon + s * 0.07f + t * s * 0.34f;
                float gr = Math.max(0.5f, s * (0.020f + 0.014f * t));
                g2.fill(new Ellipse2D.Float(gx - gr, gy - gr, gr * 2, gr * 2));
            }

            // Zwei Bojen: Kugel + Kegel + Licht
            paintBuoy(g2, s, s * 0.30f, horizon + s * 0.30f, s * 0.115f, TURQUOISE, true);
            paintBuoy(g2, s, s * 0.63f, horizon + s * 0.46f, s * 0.150f, WINE, false);

            // Glas-Rim
            g2.setStroke(new BasicStroke(Math.max(0.8f, s * 0.045f)));
            g2.setColor(new Color(255, 255, 255, 60));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, s - 1, s - 1, s * 0.15f, s * 0.15f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    private static void paintBuoy(Graphics2D g2, float s, float cx, float cy, float r,
                                   Color color, boolean lit) {
        // Schwimmkörper, halb im Wasser
        g2.setPaint(new GradientPaint(cx - r, cy - r, brighten(color, 0.45f),
                                      cx + r, cy + r, color));
        g2.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 1.55f));

        // Kegelaufbau
        GeneralPath cone = new GeneralPath();
        cone.moveTo(cx - r * 0.55f, cy - r * 0.35f);
        cone.lineTo(cx + r * 0.55f, cy - r * 0.35f);
        cone.lineTo(cx, cy - r * 2.1f);
        cone.closePath();
        g2.setColor(brighten(color, 0.15f));
        g2.fill(cone);

        // Laterne
        float lr = Math.max(0.6f, r * 0.34f);
        float ly = cy - r * 2.35f;
        if (lit) {
            float glow = lr * 4.2f;
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(cx, ly), glow,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(255, 255, 255, 160), new Color(255, 255, 255, 0) }));
            g2.fill(new Ellipse2D.Float(cx - glow, ly - glow, glow * 2, glow * 2));
        }
        g2.setColor(lit ? Color.WHITE : brighten(color, 0.55f));
        g2.fill(new Ellipse2D.Float(cx - lr, ly - lr, lr * 2, lr * 2));
    }

    private static Color brighten(Color c, float amt) {
        return new Color(
                Math.min(255, Math.round(c.getRed() + (255 - c.getRed()) * amt)),
                Math.min(255, Math.round(c.getGreen() + (255 - c.getGreen()) * amt)),
                Math.min(255, Math.round(c.getBlue() + (255 - c.getBlue()) * amt)));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> pds = new ArrayList<PropertyDescriptor>();
        try {
            add(pds, "yaw", "Kameraschwenk", "Drehung der Kamera um das Feld in Grad.");
            add(pds, "pitch", "Blickwinkel", "Höhe der Kamera über dem Wasser in Grad (4..78).");
            add(pds, "distance", "Kameraabstand", "Abstand zur Feldmitte (4..90).");
            add(pds, "autoOrbit", "Auto-Kreisen", "Lässt die Kamera langsam um das Feld ziehen.");
            add(pds, "autoOrbitSpeed", "Kreisgeschwindigkeit", "Grad pro Sekunde.");

            add(pds, "fieldSize", "Feldgröße", "Kantenlänge des Bojenfeldes in Weltkoordinaten.");
            add(pds, "waterExtent", "Wasserausdehnung", "Wassernetz als Vielfaches der Feldgröße (1..8).");
            add(pds, "horizonReach", "Horizontweite", "Dehnung des Netzrandes bis in den Dunst (1..40).");
            add(pds, "waterResolution", "Wasserauflösung", "Unterteilungen des Wellennetzes pro Kante (8..200).");

            add(pds, "sunAzimuth", "Sonnenrichtung", "Himmelsrichtung der Sonne in Grad.");
            add(pds, "sunElevation", "Sonnenhöhe", "Grad über dem Horizont (1..88); flach = langer Glitzerpfad.");
            add(pds, "sunIntensity", "Sonnenstärke", "Helligkeit des Sonnenlichts (0..5).");
            add(pds, "skyIntensity", "Himmelslicht (türkis)", "Stärke des Lichts von oben (0..4).");
            add(pds, "rimIntensity", "Gegenlicht (weinrot)", "Stärke des Gegenlichts (0..4).");
            add(pds, "ambientIntensity", "Grundhelligkeit", "Helligkeit unbeleuchteter Flächen (0..1).");
            add(pds, "sunColor", "Sonnenfarbe", "null = warmes Gold.");

            add(pds, "waterColor", "Wasserfarbe", "null = aus dem Theme ableiten.");
            add(pds, "horizonColor", "Horizontfarbe", "Himmel und Dunst; null = aus dem Theme.");
            add(pds, "waterGloss", "Wasserglanz", "Glanzstärke der Oberfläche (0..2).");
            add(pds, "waterReflectivity", "Spiegelung", "Fresnel-Himmelsspiegelung (0..1).");
            add(pds, "showGlitter", "Glitzerpfad", "Sonnenreflexion als Funkenpfad auf dem Wasser.");
            add(pds, "glitterIntensity", "Glitzerstärke", "Helligkeit der Funken (0..3).");
            add(pds, "glitterDensity", "Glitzerdichte", "Abtastdichte des Pfads pro Kante (8..140).");
            add(pds, "showHorizon", "Horizont", "Himmelsverlauf und Dunstband.");
            add(pds, "fogStrength", "Dunst", "Dichte des Horizontdunstes (0..1).");

            add(pds, "buoyScale", "Bojengröße", "Radius des Schwimmkörpers in Weltkoordinaten.");
            add(pds, "draftDepth", "Tiefgang", "Wie viel tiefer die schwerste Boje liegt (0..2).");
            add(pds, "maxTilt", "Maximale Krängung", "Grenze der Bojenneigung in Grad (0..80).");
            add(pds, "lowColor", "Farbe Kategorie 1", "Erster Stopp der Kategorierampe (null = Theme).");
            add(pds, "midColor", "Farbe Mitte", "Mittlerer Stopp der Kategorierampe (null = Bernstein).");
            add(pds, "highColor", "Farbe Kategorie N", "Letzter Stopp der Kategorierampe (null = Theme).");
            add(pds, "showLights", "Blinklichter", "Blinkende Laternen auf den Bojen.");
            add(pds, "lightGlow", "Leuchtkraft", "Stärke des Lichtscheins (0..3).");

            add(pds, "animated", "Animiert", "Lässt die See laufen.");
            add(pds, "interactive", "Interaktiv", "Schwenken, Zoomen und Bojenauswahl per Maus.");
            add(pds, "showTooltip", "Tooltip", "Glas-Popup beim Überfahren einer Boje.");
            add(pds, "renderScale", "Renderauflösung", "Obergrenze relativ zur Komponentengröße (0.2..1).");
        } catch (IntrospectionException ex) {
            return null; // Introspection übernimmt
        }
        return pds.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> pds, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FBuoyField.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        pds.add(pd);
    }
}
