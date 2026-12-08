package com.dan.flighthousemonitor;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Palette-Metadaten für {@link FLighthouseMonitor}. Das Icon wird programmatisch
 * gemalt (kein externes Asset): Türkis-nach-Weinrot-Gradient, Turmsilhouette,
 * Laterne mit abgehendem Lichtkegel.
 *
 * @author com.dan
 */
public class FLighthouseMonitorBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);

    @Override
    public Image getIcon(int iconKind) {
        switch (iconKind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paintIcon(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paintIcon(32);
            default:
                return null;
        }
    }

    private Image paintIcon(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Nachthimmel-Kachel mit Glas-Rim
            g.setPaint(new GradientPaint(0, 0, new Color(0x0B, 0x16, 0x22), 0, s, new Color(0x05, 0x0A, 0x12)));
            g.fillRoundRect(0, 0, s - 1, s - 1, s / 4, s / 4);
            g.setColor(new Color(255, 255, 255, 40));
            g.drawRoundRect(0, 0, s - 1, s - 1, s / 4, s / 4);

            float u = s / 16f;   // Einheit, damit 16 und 32 identisch aussehen

            // Felsklippe
            g.setColor(new Color(0x2A, 0x2F, 0x36));
            Path2D.Float rock = new Path2D.Float();
            rock.moveTo(1.5f * u, 14.5f * u);
            rock.lineTo(4.0f * u, 11.0f * u);
            rock.lineTo(11.5f * u, 11.0f * u);
            rock.lineTo(14.5f * u, 14.5f * u);
            rock.closePath();
            g.fill(rock);

            // Lichtkegel nach rechts
            g.setPaint(new GradientPaint(9 * u, 4 * u, new Color(0x00, 0xB5, 0xAD, 170),
                    16 * u, 4 * u, new Color(0x00, 0xB5, 0xAD, 0)));
            Path2D.Float beam = new Path2D.Float();
            beam.moveTo(8.6f * u, 4.2f * u);
            beam.lineTo(16f * u, 1.5f * u);
            beam.lineTo(16f * u, 7.5f * u);
            beam.closePath();
            g.fill(beam);

            // Turm (Kegelstumpf), Türkis→Weinrot
            g.setPaint(new GradientPaint(0, 4 * u, TURQUOISE, 0, 12 * u, WINE));
            Path2D.Float tower = new Path2D.Float();
            tower.moveTo(6.4f * u, 11.5f * u);
            tower.lineTo(7.2f * u, 5.2f * u);
            tower.lineTo(9.0f * u, 5.2f * u);
            tower.lineTo(9.8f * u, 11.5f * u);
            tower.closePath();
            g.fill(tower);

            // Laternenhaus + Dach
            g.setColor(new Color(0x3A, 0x44, 0x4E));
            g.fillRect((int) (6.6f * u), (int) (4.6f * u), (int) (3.8f * u), (int) (0.7f * u));
            Path2D.Float roof = new Path2D.Float();
            roof.moveTo(6.6f * u, 4.6f * u);
            roof.lineTo(8.5f * u, 2.6f * u);
            roof.lineTo(10.4f * u, 4.6f * u);
            roof.closePath();
            g.fill(roof);

            // Lampe (Shine)
            g.setColor(new Color(0xE6, 0xFF, 0xFD));
            float lr = 1.1f * u;
            g.fill(new Ellipse2D.Float(8.5f * u - lr / 2, 4.4f * u - lr / 2, lr, lr));
            g.setColor(new Color(0x00, 0xB5, 0xAD, 110));
            g.fill(new Ellipse2D.Float(8.5f * u - lr, 4.4f * u - lr, lr * 2, lr * 2));
        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            add(list, "model", "Model", "Datenquelle: Datenpunkte, Gesundheit und Status.");
            add(list, "statusOverride", "Status (erzwungen)",
                    "Überschreibt den Status des Models — steuert Blinkfrequenz, Farbe und Nebel.");
            add(list, "animated", "Animiert", "Rotation, Blinken und Nebel laufen lassen.");
            add(list, "beamHalfAngleDeg", "Strahl-Halbwinkel (°)", "Öffnung des Lichtkegels.");
            add(list, "beamLength", "Strahl-Länge", "Reichweite des Volumenstrahls in Weltkoordinaten.");
            add(list, "beamIntensity", "Strahl-Intensität", "Deckkraft des Volumenstrahls (0 … 2).");
            add(list, "beamTiltDeg", "Strahl-Neigung (°)", "Neigung des Kegels nach unten.");
            add(list, "twinBeam", "Doppelstrahl", "Zweiter, um 180° versetzter Strahl.");
            add(list, "fogEnabled", "Nebel", "Nebel-Layer zeichnen.");
            add(list, "fogLayers", "Nebel-Bänder", "Anzahl der Nebelschichten (1 … 16).");
            add(list, "fogDensityOverride", "Nebeldichte (fest)",
                    "0 … 1 fest vorgeben; negativ = automatisch aus dem Status.");
            add(list, "showDataPoints", "Datenpunkte", "Objekte im Umkreis zeichnen.");
            add(list, "showLabels", "Beschriftungen", "Enthüllte Datenpunkte beschriften.");
            add(list, "showHud", "HUD", "Zustandstext, Blinkpunkt und Gesundheitsbalken.");
            add(list, "showStars", "Sterne", "Sternenhimmel im Hintergrund.");
            add(list, "renderQuality", "Render-Qualität", "Interne Auflösung als Anteil (0.25 … 1.0).");
            add(list, "ambientIntensity", "Umgebungslicht", "Globales Ambient der Phong-Beleuchtung.");
            add(list, "cameraYaw", "Kamera-Gierwinkel", "Drehung um die Szene (rad).");
            add(list, "cameraPitch", "Kamera-Neigung", "Höhenwinkel der Kamera (rad).");
            add(list, "cameraDistance", "Kamera-Abstand", "Abstand zur Szene.");
            add(list, "orbitEnabled", "Maus-Orbit", "Kamera per Ziehen drehbar.");
            add(list, "skyTopColor", "Himmel oben", "Farbe am oberen Bildrand.");
            add(list, "skyHorizonColor", "Himmel Horizont", "Farbe am Horizont.");
            add(list, "seaColor", "Meerfarbe", "Grundfarbe der Wasserfläche.");
            add(list, "rockColor", "Felsfarbe", "Grundfarbe der Klippe.");
            add(list, "towerColor", "Turmfarbe", "Grundfarbe des Turmschafts.");
            add(list, "towerBandColor", "Signalband", "Farbe des Rings am Turm.");
        } catch (IntrospectionException ex) {
            return null;   // Introspection übernimmt
        }
        return list.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> list, String name,
                            String display, String shortDescription) throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FLighthouseMonitor.class);
        pd.setDisplayName(display);
        pd.setShortDescription(shortDescription);
        list.add(pd);
    }
}
