package com.dan.fsealanemap;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * BeanInfo f&uuml;r {@link FSeaLaneMap}: gemaltes Palette-Icon (16/32) im F-Stil und
 * beschriftete Properties f&uuml;r das NetBeans-Property-Sheet.
 *
 * <p>Das Icon zeigt die Aussage: zwei Punkte, eine geschwungene Route dazwischen,
 * ein Schiff darauf und eine helle Spur hinter ihm. Nicht die Route ist die
 * Information, sondern <b>wo auf ihr</b> etwas gerade steht und woher es kam.</p>
 *
 * @author com.dan
 */
public class FSeaLaneMapBeanInfo extends SimpleBeanInfo {

    private static final Color DEEP = new Color(0x06, 0x14, 0x1E);
    private static final Color SEA = new Color(0x12, 0x33, 0x44);
    private static final Color LANE = new Color(0x9F, 0xB6, 0xC2);
    private static final Color FOAM = new Color(0xDF, 0xF2, 0xF8);
    private static final Color PORT = new Color(0x6E, 0x7C, 0x88);
    private static final Color HULL = new Color(0xC6, 0xD2, 0xDA);
    private static final Color STACK = new Color(0x00, 0xB5, 0xAD);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float s = size;

            // Seeflaeche
            g2.setPaint(new GradientPaint(0, 0, SEA, 0, s, DEEP));
            g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.16f, s * 0.16f));

            // Zwei Haefen
            float r = Math.max(1.1f, s * 0.075f);
            g2.setColor(PORT);
            g2.fill(new Ellipse2D.Float(s * 0.13f - r, s * 0.74f - r, r * 2, r * 2));
            g2.fill(new Ellipse2D.Float(s * 0.86f - r, s * 0.26f - r, r * 2, r * 2));

            // Route: eine geschwungene Bahn, keine Gerade
            GeneralPath lane = new GeneralPath();
            lane.moveTo(s * 0.13f, s * 0.74f);
            lane.quadTo(s * 0.30f, s * 0.24f, s * 0.86f, s * 0.26f);
            g2.setStroke(new BasicStroke(Math.max(0.7f, s * 0.035f), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND, 10f,
                    new float[] { Math.max(1.2f, s * 0.09f), Math.max(1.2f, s * 0.07f) }, 0f));
            g2.setColor(new Color(LANE.getRed(), LANE.getGreen(), LANE.getBlue(), 130));
            g2.draw(lane);

            // Kielwasser: der zurueckgelegte Teil, hell und nach hinten verlaufend
            GeneralPath wake = new GeneralPath();
            wake.moveTo(s * 0.15f, s * 0.71f);
            wake.quadTo(s * 0.28f, s * 0.36f, s * 0.52f, s * 0.31f);
            g2.setStroke(new BasicStroke(Math.max(0.9f, s * 0.075f), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(FOAM.getRed(), FOAM.getGreen(), FOAM.getBlue(), 70));
            g2.draw(wake);
            g2.setStroke(new BasicStroke(Math.max(0.6f, s * 0.035f), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(FOAM.getRed(), FOAM.getGreen(), FOAM.getBlue(), 130));
            g2.draw(wake);

            // Das Schiff am Kopf der Spur: Rumpf plus zwei Ladungsbloecke
            GeneralPath hull = new GeneralPath();
            hull.moveTo(s * 0.44f, s * 0.36f);
            hull.lineTo(s * 0.70f, s * 0.30f);
            hull.lineTo(s * 0.66f, s * 0.38f);
            hull.lineTo(s * 0.46f, s * 0.42f);
            hull.closePath();
            g2.setColor(HULL);
            g2.fill(hull);
            g2.setColor(STACK);
            g2.fill(new RoundRectangle2D.Float(s * 0.52f, s * 0.28f, s * 0.09f, s * 0.07f, 1f, 1f));
            g2.fill(new RoundRectangle2D.Float(s * 0.62f, s * 0.26f, s * 0.07f, s * 0.07f, 1f, 1f));

            // Wasserlinie als Andeutung von Tiefe
            g2.setStroke(new BasicStroke(Math.max(0.5f, s * 0.025f)));
            g2.setColor(new Color(255, 255, 255, 30));
            g2.draw(new Line2D.Float(s * 0.05f, s * 0.90f, s * 0.95f, s * 0.87f));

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
            add(pds, "yaw", "Kameraschwenk", "Drehung um die Karte in Grad.");
            add(pds, "pitch", "Blickwinkel", "Grad über der Wasserfläche; 90 wäre die reine Draufsicht.");
            add(pds, "distance", "Kameraabstand", "Abstand zur Kartenmitte.");
            add(pds, "autoOrbit", "Auto-Schwenk", "Lässt die Kamera langsam um die Karte kreisen.");
            add(pds, "autoOrbitSpeed", "Schwenkgeschwindigkeit", "Grad pro Sekunde.");

            add(pds, "mapSize", "Kartengröße", "Kantenlänge der Wasserfläche in Weltkoordinaten.");
            add(pds, "waterExtent", "Wasserausdehnung", "Vielfaches der Kartengröße, das als Wasser gerendert wird.");
            add(pds, "horizonReach", "Horizontweite", "Wie weit das Wasser bis zum Horizont reicht.");
            add(pds, "waterResolution", "Wasserauflösung", "Gitterpunkte je Kante der Wasserfläche.");

            add(pds, "vesselScale", "Schiffsgröße", "Gemeinsamer Faktor über alle Schiffe.");
            add(pds, "vesselLength", "Rumpflänge", "Länge über alles in Weltkoordinaten.");
            add(pds, "vesselBeam", "Rumpfbreite", "Größte Breite des Rumpfs.");
            add(pds, "hullStations", "Spantenzahl", "Querschnitte je Rumpf (5..40) — höhere Werte glätten den Bug.");
            add(pds, "bobbing", "Seegang", "Wie stark die Schiffe der Welle folgen (0..1).");
            add(pds, "correctionRate", "Kopplung",
                    "Wie schnell die gezeichnete Position auf die Meldung zurückgezogen wird. "
                            + "1 = keine Koppelnavigation, das Bild zeigt nur Gemessenes.");

            add(pds, "showWakes", "Kielwasser", "Den zurückgelegten Weg als verblassende Spur zeigen.");
            add(pds, "wakeCapacity", "Spurlänge", "Höchstzahl gespeicherter Spurpunkte je Schiff.");
            add(pds, "wakeLifetime", "Spurdauer", "Lebensdauer eines Spurpunkts in Sekunden.");
            add(pds, "wakeWidth", "Spurbreite", "Breite der Gischt in Weltkoordinaten.");
            add(pds, "wakeIntensity", "Spurdeckkraft", "Deckkraft der Gischt (0..3).");

            add(pds, "showLanes", "Routen", "Die Fahrrinnen als gestrichelte Bahnen zeigen.");
            add(pds, "laneIntensity", "Routendeckkraft", "Sichtbarkeit der Fahrrinnen (0..2).");
            add(pds, "showPorts", "Häfen", "Molen an den Enden der Routen.");
            add(pds, "quayRadius", "Molenradius", "Größe einer Hafenmole.");

            add(pds, "sunAzimuth", "Sonnenrichtung", "Himmelsrichtung der Sonne in Grad.");
            add(pds, "sunElevation", "Sonnenhöhe", "Grad über dem Horizont; niedrig = lange Reflexe.");
            add(pds, "sunIntensity", "Sonnenstärke", "Helligkeit des Sonnenlichts.");
            add(pds, "skyIntensity", "Himmelslicht", "Diffuses Licht von oben.");
            add(pds, "rimIntensity", "Gegenlicht", "Streiflicht von der Gegenseite — trennt Rumpf und Wasser.");
            add(pds, "ambientIntensity", "Grundhelligkeit", "Helligkeit unbeleuchteter Flächen (0..1).");
            add(pds, "waterGloss", "Wasserglanz", "Schärfe der Spiegelung auf dem Wasser (0..3).");
            add(pds, "waterReflectivity", "Spiegelung", "Anteil der Himmelsspiegelung (0..1).");

            add(pds, "showGlitter", "Glitzern", "Funkelnde Reflexe auf der Wasseroberfläche.");
            add(pds, "showHorizon", "Horizont", "Dunstband und Sonnenscheibe am Horizont.");
            add(pds, "showLabels", "Beschriftung", "Namen der Schiffe und Häfen.");
            add(pds, "showTooltip", "Tooltip", "Glas-Popup beim Überfahren eines Schiffs.");
            add(pds, "showHud", "Kopfzeile", "Gesamtlage am unteren Rand.");

            add(pds, "hullColor", "Rumpffarbe", "Grundton der Rümpfe; null = heller Grauton.");
            add(pds, "quayColor", "Molenfarbe", "null = gedämpftes Blaugrau.");
            add(pds, "waterColor", "Wasserfarbe", "null = aus dem Theme ableiten.");
            add(pds, "horizonColor", "Horizontfarbe", "null = aus dem Theme ableiten.");
            add(pds, "sunColor", "Sonnenfarbe", "null = aus dem Theme ableiten.");

            add(pds, "animated", "Animiert", "Lässt Wasser, Flotte und Kielwasser leben.");
            add(pds, "interactive", "Interaktiv", "Schwenken, Zoomen und Auswahl per Maus.");
            add(pds, "renderScale", "Renderauflösung", "Obergrenze relativ zur Komponentengröße (0.2..1).");
        } catch (IntrospectionException ex) {
            return null; // Introspection uebernimmt
        }
        return pds.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> pds, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FSeaLaneMap.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        pds.add(pd);
    }
}
