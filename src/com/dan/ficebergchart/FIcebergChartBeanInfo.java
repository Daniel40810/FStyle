package com.dan.ficebergchart;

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
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * BeanInfo f&uuml;r {@link FIcebergChart}: gemaltes Palette-Icon (16/32) im F-Stil und
 * beschriftete Properties f&uuml;r das NetBeans-Property-Sheet.
 *
 * <p>Das Icon zeigt genau die Aussage der Komponente: eine kleine wei&szlig;e Spitze
 * &uuml;ber der Wasserlinie, darunter der ungleich gr&ouml;&szlig;ere blaugr&uuml;ne Rumpf. Wer
 * es in der Palette sieht, wei&szlig;, was er zieht.</p>
 *
 * @author com.dan
 */
public class FIcebergChartBeanInfo extends SimpleBeanInfo {

    private static final Color DARK = new Color(0x0E, 0x14, 0x1C);
    private static final Color SKY = new Color(0x27, 0x3C, 0x55);
    private static final Color SEA_TOP = new Color(0x14, 0x44, 0x60);
    private static final Color SEA_DEEP = new Color(0x05, 0x1B, 0x2A);
    private static final Color ICE = new Color(0xEA, 0xF7, 0xFB);
    private static final Color ICE_DEEP = new Color(0x6F, 0xC9, 0xD2);
    private static final Color SUN = new Color(0xFF, 0xD9, 0x92);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float s = size;
            float waterline = s * 0.38f;

            // Himmel
            g2.setPaint(new LinearGradientPaint(
                    new Point2D.Float(0, 0), new Point2D.Float(0, waterline),
                    new float[] { 0f, 1f },
                    new Color[] { DARK, SKY }));
            g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.16f, s * 0.16f));

            // Tief stehende Sonne
            float sx = s * 0.76f;
            float sy = waterline - s * 0.11f;
            float halo = s * 0.26f;
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(sx, sy), halo,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(255, 217, 146, 150), new Color(255, 217, 146, 0) }));
            g2.fill(new Ellipse2D.Float(sx - halo, sy - halo, halo * 2, halo * 2));
            float sr = Math.max(0.9f, s * 0.055f);
            g2.setColor(SUN);
            g2.fill(new Ellipse2D.Float(sx - sr, sy - sr, sr * 2, sr * 2));

            // Wassersaeule
            g2.setPaint(new GradientPaint(0, waterline, SEA_TOP, 0, s, SEA_DEEP));
            g2.fill(new RoundRectangle2D.Float(0, waterline, s, s - waterline, s * 0.16f, s * 0.16f));
            g2.fill(new Rectangle2D.Float(0, waterline, s, s * 0.2f));

            // Unterwasserrumpf - der Punkt der Komponente: deutlich groesser
            float cx = s * 0.42f;
            GeneralPath hull = new GeneralPath();
            hull.moveTo(cx - s * 0.30f, waterline);
            hull.lineTo(cx + s * 0.30f, waterline);
            hull.curveTo(cx + s * 0.36f, s * 0.62f, cx + s * 0.14f, s * 0.80f, cx + s * 0.03f, s * 0.90f);
            hull.curveTo(cx - s * 0.10f, s * 0.80f, cx - s * 0.34f, s * 0.66f, cx - s * 0.30f, waterline);
            hull.closePath();
            g2.setPaint(new GradientPaint(cx, waterline, ICE_DEEP, cx, s * 0.92f,
                    new Color(0x24, 0x63, 0x74)));
            g2.fill(hull);

            // Spitze ueber Wasser
            GeneralPath peak = new GeneralPath();
            peak.moveTo(cx - s * 0.22f, waterline);
            peak.lineTo(cx - s * 0.04f, waterline - s * 0.20f);
            peak.lineTo(cx + s * 0.07f, waterline - s * 0.09f);
            peak.lineTo(cx + s * 0.24f, waterline);
            peak.closePath();
            g2.setPaint(new GradientPaint(cx - s * 0.2f, waterline - s * 0.2f, Color.WHITE,
                    cx + s * 0.2f, waterline, ICE));
            g2.fill(peak);

            // Wasserlinie als helle Kante
            g2.setStroke(new BasicStroke(Math.max(0.7f, s * 0.035f)));
            g2.setColor(new Color(0, 181, 173, 170));
            g2.draw(new java.awt.geom.Line2D.Float(0, waterline, s, waterline));

            // Glas-Rim
            g2.setStroke(new BasicStroke(Math.max(0.8f, s * 0.045f)));
            g2.setColor(new Color(255, 255, 255, 60));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, s - 1, s - 1, s * 0.15f, s * 0.15f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> pds = new ArrayList<PropertyDescriptor>();
        try {
            add(pds, "yaw", "Kameraschwenk", "Drehung der Kamera um die Szene in Grad.");
            add(pds, "pitch", "Blickwinkel", "Höhe der Kamera in Grad (-58..76). Negativ = unter Wasser.");
            add(pds, "distance", "Kameraabstand", "Abstand zur Mitte (3..90).");
            add(pds, "autoOrbit", "Auto-Kreisen", "Lässt die Kamera langsam um die Szene ziehen.");
            add(pds, "autoOrbitSpeed", "Kreisgeschwindigkeit", "Grad pro Sekunde.");

            add(pds, "fieldSize", "Feldgröße", "Kantenlänge der Szene in Weltkoordinaten.");
            add(pds, "waterExtent", "Wasserausdehnung", "Wassernetz als Vielfaches der Feldgröße (1..12).");
            add(pds, "horizonReach", "Horizontweite", "Dehnung des Netzrandes bis in den Dunst (1..40).");
            add(pds, "waterResolution", "Wasserauflösung", "Unterteilungen des Wellennetzes pro Kante (8..220).");

            add(pds, "bergRadius", "Eisberggröße", "Wasserlinienradius des größten Körpers.");
            add(pds, "bergRings", "Ringe", "Vertikale Unterteilungen je Hälfte (3..40).");
            add(pds, "bergSlices", "Segmente", "Segmente rundum (8..96).");
            add(pds, "roughness", "Zerklüftung", "Stärke der Verformung (0..0.45).");
            add(pds, "bobbing", "Wellengang-Kopplung", "Wie stark die Körper der Dünung folgen (0..1).");

            add(pds, "sunAzimuth", "Sonnenrichtung", "Himmelsrichtung der Sonne in Grad.");
            add(pds, "sunElevation", "Sonnenhöhe", "Grad über dem Horizont; flach = langer Glitzerpfad.");
            add(pds, "sunIntensity", "Sonnenstärke", "Helligkeit des Sonnenlichts (0..5).");
            add(pds, "skyIntensity", "Himmelslicht", "Stärke des Lichts von oben (0..4).");
            add(pds, "rimIntensity", "Gegenlicht", "Stärke des Gegenlichts (0..4).");
            add(pds, "ambientIntensity", "Grundhelligkeit", "Helligkeit unbeleuchteter Flächen (0..1).");

            add(pds, "waterGloss", "Wasserglanz", "Glanzstärke der Oberfläche (0..3).");
            add(pds, "waterReflectivity", "Spiegelung", "Himmelsspiegelung (0..1).");
            add(pds, "waterClarity", "Klarheit", "Wie weit man senkrecht hineinschaut (0..1).");
            add(pds, "turbidity", "Trübung", "Schwebstoffe; verschleiert die Tiefe (0..1).");
            add(pds, "depthAbsorption", "Tiefenabsorption", "Wie schnell Licht mit der Tiefe verschluckt wird.");
            add(pds, "distanceAbsorption", "Sichtweite", "Absorption entlang der Sichtstrecke.");
            add(pds, "causticStrength", "Kaustiken", "Stärke der Lichtnetze auf dem Unterwassereis (0..2).");

            add(pds, "showGlitter", "Glitzerpfad", "Sonnenreflexion als Funkenpfad auf dem Wasser.");
            add(pds, "showLightShafts", "Lichtschächte", "Von der Oberfläche einfallende Lichtkeile.");
            add(pds, "showStars", "Sterne", "Sternenhimmel bei tiefer Sonne.");
            add(pds, "showHorizon", "Horizont", "Himmelsverlauf, Dunstband und Sonnenscheibe.");
            add(pds, "showWaterline", "Wasserlinie", "Helle Trennkante auf Höhe der Wasseroberfläche.");
            add(pds, "showLabels", "Beschriftung", "Namen über den Spitzen.");
            add(pds, "showTooltip", "Tooltip", "Glas-Popup beim Überfahren eines Eisbergs.");

            add(pds, "iceColor", "Eisfarbe", "Farbe über Wasser; null = aus dem Theme.");
            add(pds, "deepIceColor", "Eisfarbe (Tiefe)", "Farbe unter Wasser; null = aus dem Theme.");
            add(pds, "waterColor", "Wasserfarbe", "null = aus dem Theme ableiten.");
            add(pds, "horizonColor", "Horizontfarbe", "Himmel und Dunst; null = aus dem Theme.");
            add(pds, "deepColor", "Tiefenfarbe", "Farbe der Wassersäule; null = aus dem Theme.");
            add(pds, "sunColor", "Sonnenfarbe", "null = warmes Gold.");

            add(pds, "animated", "Animiert", "Lässt die See laufen.");
            add(pds, "interactive", "Interaktiv", "Schwenken, Zoomen und Auswahl per Maus.");
            add(pds, "renderScale", "Renderauflösung", "Obergrenze relativ zur Komponentengröße (0.2..1).");
        } catch (IntrospectionException ex) {
            return null; // Introspection uebernimmt
        }
        return pds.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> pds, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FIcebergChart.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        pds.add(pd);
    }
}
