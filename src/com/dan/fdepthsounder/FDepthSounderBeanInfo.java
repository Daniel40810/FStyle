package com.dan.fdepthsounder;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * BeanInfo f&uuml;r {@link FDepthSounder}: gemaltes Palette-Icon (16/32) im F-Stil und
 * beschriftete Properties f&uuml;r das NetBeans-Property-Sheet.
 *
 * <p>Das Icon zeigt die Aussage: eine helle Wasserlinie oben, ein ansteigendes
 * Bodenprofil unten, dazwischen ein paar Echos. Der Abstand zwischen beiden ist
 * das, worum es geht.</p>
 *
 * @author com.dan
 */
public class FDepthSounderBeanInfo extends SimpleBeanInfo {

    private static final Color DEEP = new Color(0x07, 0x1A, 0x22);
    private static final Color WATER = new Color(0x14, 0x3B, 0x48);
    private static final Color SURFACE = new Color(0x8F, 0xD8, 0xE0);
    private static final Color FLOOR = new Color(0x5E, 0x6B, 0x5E);
    private static final Color ECHO = new Color(0xF0, 0xC0, 0x6A);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float s = size;

            // Wassersaeule
            g2.setPaint(new GradientPaint(0, 0, WATER, 0, s, DEEP));
            g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.16f, s * 0.16f));

            // Wasserlinie
            g2.setStroke(new BasicStroke(Math.max(0.8f, s * 0.045f)));
            g2.setColor(SURFACE);
            g2.draw(new java.awt.geom.Line2D.Float(s * 0.06f, s * 0.20f, s * 0.94f, s * 0.17f));

            // Bodenprofil: links tief, rechts ansteigend -- die Untiefe
            GeneralPath floor = new GeneralPath();
            floor.moveTo(0, s * 0.82f);
            floor.curveTo(s * 0.22f, s * 0.74f, s * 0.34f, s * 0.86f, s * 0.52f, s * 0.72f);
            floor.curveTo(s * 0.70f, s * 0.58f, s * 0.80f, s * 0.52f, s, s * 0.42f);
            floor.lineTo(s, s);
            floor.lineTo(0, s);
            floor.closePath();
            g2.setPaint(new GradientPaint(0, s * 0.5f, FLOOR, 0, s, DEEP));
            g2.fill(floor);

            // Zweite, aeltere Spur dahinter -- angedeutet
            g2.setStroke(new BasicStroke(Math.max(0.6f, s * 0.03f)));
            g2.setColor(new Color(255, 255, 255, 45));
            GeneralPath old = new GeneralPath();
            old.moveTo(0, s * 0.88f);
            old.curveTo(s * 0.3f, s * 0.82f, s * 0.6f, s * 0.78f, s, s * 0.60f);
            g2.draw(old);

            // Echos ueber dem Grund
            g2.setColor(ECHO);
            float[][] echo = { {0.30f, 0.60f}, {0.38f, 0.55f}, {0.60f, 0.50f}, {0.68f, 0.44f}, {0.80f, 0.34f} };
            for (int i = 0; i < echo.length; i++) {
                float r = Math.max(0.6f, s * 0.032f);
                g2.fill(new Ellipse2D.Float(echo[i][0] * s - r, echo[i][1] * s - r, r * 2, r * 2));
            }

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
            add(pds, "yaw", "Kameraschwenk", "Drehung um das Profil in Grad; 0 = frontaler Streifen.");
            add(pds, "pitch", "Blickwinkel", "Grad (-22..46); negativ blickt zur Oberfläche hinauf.");
            add(pds, "distance", "Kameraabstand", "Abstand zur Profilmitte (4..90).");
            add(pds, "autoOrbit", "Auto-Schwenk", "Lässt die Kamera langsam pendeln.");
            add(pds, "autoOrbitSpeed", "Schwenkgeschwindigkeit", "Grad pro Sekunde.");

            add(pds, "profileLength", "Profillänge", "Länge der Zeitachse in Weltkoordinaten.");
            add(pds, "columnDepth", "Säulentiefe", "Volle Skala von der Oberfläche bis zum tiefsten Grund.");
            add(pds, "trackWidth", "Spurbreite", "Tiefe eines Lotstreifens quer zur Zeitachse.");
            add(pds, "trackGap", "Spurabstand", "Abstand zwischen gestaffelten Spuren.");
            add(pds, "subdiv", "Glättung", "Zwischenschritte je Messabschnitt (1..24).");
            add(pds, "zSteps", "Querauflösung", "Unterteilungen quer zur Zeitachse (1..12).");
            add(pds, "floorRoughness", "Bodenrauheit", "Feinstruktur der Bodenoberfläche (0..1).");

            add(pds, "showSwarms", "Schwärme", "Spitzen als Echos über dem Grund zeigen.");
            add(pds, "swarmDensity", "Schwarmdichte", "Größte Anzahl Brocken je Lotung (1..12).");
            add(pds, "swarmDetail", "Schwarmauflösung", "Feinheit der einzelnen Brocken (2..8).");
            add(pds, "swarmSize", "Schwarmgröße", "Grundgröße eines Brockens.");
            add(pds, "swarmSpread", "Schwarmstreuung", "Wie weit sich ein Schwarm verteilt (0..2).");

            add(pds, "depthAbsorption", "Tiefenabsorption", "Wie schnell Licht mit der Tiefe verschluckt wird.");
            add(pds, "distanceAbsorption", "Sichtweite", "Absorption entlang der Sichtstrecke — trennt die Spuren.");
            add(pds, "causticStrength", "Kaustiken", "Stärke der Lichtnetze auf dem Grund (0..2).");
            add(pds, "showShafts", "Lichtschächte", "Von der Oberfläche einfallendes Licht.");

            add(pds, "sunAzimuth", "Sonnenrichtung", "Himmelsrichtung der Sonne in Grad.");
            add(pds, "sunElevation", "Sonnenhöhe", "Grad über dem Horizont; hoch = senkrechter Lichteinfall.");
            add(pds, "sunIntensity", "Sonnenstärke", "Helligkeit des einfallenden Lichts (0..5).");
            add(pds, "fillIntensity", "Fülllicht", "Diffuses Licht von oben (0..4).");
            add(pds, "ambientIntensity", "Grundhelligkeit", "Helligkeit unbeleuchteter Flächen (0..1).");

            add(pds, "showWaterline", "Wasserlinie", "Bewegte Oberfläche über dem Profil.");
            add(pds, "showScale", "Tiefenskala", "Wertskala am linken Rand und Zeitmarken unten.");
            add(pds, "showLabels", "Beschriftung", "Namen der Spuren.");
            add(pds, "showTooltip", "Tooltip", "Glas-Popup beim Überfahren einer Lotung.");
            add(pds, "showHud", "Kopfzeile", "Gesamtlage am unteren Rand.");
            add(pds, "hudShowsWorst", "Kopfzeile: engste Spur",
                    "Die Kopfzeile spricht von der gewählten Spur, sonst von der mit dem wenigsten freien Wasser.");

            add(pds, "floorColor", "Bodenfarbe", "null = gedämpftes Grüngrau.");
            add(pds, "swarmColor", "Schwarmfarbe", "null = aus dem Theme ableiten.");
            add(pds, "deepColor", "Tiefenfarbe", "Farbe der Wassersäule; null = aus dem Theme.");
            add(pds, "surfaceColor", "Oberflächenfarbe", "null = aus dem Theme ableiten.");

            add(pds, "animated", "Animiert", "Lässt Wasser, Kaustiken und Schwärme leben.");
            add(pds, "interactive", "Interaktiv", "Schwenken, Zoomen und Auswahl per Maus.");
            add(pds, "renderScale", "Renderauflösung", "Obergrenze relativ zur Komponentengröße (0.2..1).");
        } catch (IntrospectionException ex) {
            return null; // Introspection uebernimmt
        }
        return pds.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> pds, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FDepthSounder.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        pds.add(pd);
    }
}
