package com.dan.fharborbasin;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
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
 * Palette-Metadaten für {@link FHarborBasin}. Das Icon wird programmatisch gemalt
 * (Türkis→Weinrot-Verlauf, Glas-Rim, Shine, Schiffssilhouette am Kai) — keine Bilddateien.
 */
public class FHarborBasinBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);
    private static final Color DARK = new Color(0x0E, 0x16, 0x1E);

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

    private Image paintIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        float s = size;
        float pad = size * 0.06f;
        float arc = size * 0.30f;

        // Körper: Türkis -> Weinrot
        g.setPaint(new GradientPaint(0, 0, TURQUOISE, s, s, WINE));
        g.fill(new RoundRectangle2D.Float(pad, pad, s - 2 * pad, s - 2 * pad, arc, arc));

        // Beckenwasser (dunkles Feld in der Mitte)
        float wx = s * 0.16f;
        float wy = s * 0.40f;
        float ww = s * 0.68f;
        float wh = s * 0.40f;
        g.setPaint(new GradientPaint(0, wy, new Color(0x0C, 0x2A, 0x3A), 0, wy + wh, DARK));
        g.fill(new RoundRectangle2D.Float(wx, wy, ww, wh, s * 0.10f, s * 0.10f));

        // Wellenlinien
        g.setStroke(new BasicStroke(Math.max(1f, s * 0.045f)));
        g.setColor(new Color(0xC8, 0xF2, 0xFF, 120));
        for (int i = 0; i < 2; i++) {
            float ly = wy + wh * (0.55f + i * 0.26f);
            g.draw(new java.awt.geom.Line2D.Float(wx + s * 0.06f, ly, wx + ww - s * 0.06f, ly));
        }

        // Schiffssilhouette (Rumpf + Aufbau)
        GeneralPath hull = new GeneralPath();
        float hy = wy + wh * 0.42f;
        float hh = s * 0.13f;
        float hx0 = wx + ww * 0.14f;
        float hx1 = wx + ww * 0.80f;
        hull.moveTo(hx0, hy);
        hull.lineTo(hx1, hy);
        hull.lineTo(hx1 - hh * 0.9f, hy + hh);
        hull.lineTo(hx0 + hh * 0.35f, hy + hh);
        hull.closePath();
        g.setColor(new Color(0xE8, 0xF2, 0xF8));
        g.fill(hull);
        g.setColor(TURQUOISE);
        g.fill(new Rectangle2D.Float(hx0 + ww * 0.06f, hy - hh * 0.72f, ww * 0.16f, hh * 0.72f));

        // Kran am Kai (Portal + Ausleger)
        g.setColor(new Color(0x11, 0x19, 0x22));
        float cx = wx + ww * 0.80f;
        float ctop = wy - s * 0.20f;
        g.setStroke(new BasicStroke(Math.max(1f, s * 0.055f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new java.awt.geom.Line2D.Float(cx, ctop, cx, wy + wh * 0.42f));
        g.draw(new java.awt.geom.Line2D.Float(wx + ww * 0.30f, ctop, cx + ww * 0.12f, ctop));

        // Glas-Rim
        g.setStroke(new BasicStroke(Math.max(1f, s * 0.055f)));
        g.setColor(new Color(255, 255, 255, 92));
        g.draw(new RoundRectangle2D.Float(pad, pad, s - 2 * pad, s - 2 * pad, arc, arc));

        // Shine oben
        g.setPaint(new GradientPaint(0, pad, new Color(255, 255, 255, 96),
                0, s * 0.46f, new Color(255, 255, 255, 0)));
        g.fill(new RoundRectangle2D.Float(pad + 1, pad + 1, s - 2 * pad - 2, s * 0.40f, arc, arc));

        g.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            add(list, "model", "Datenmodell", "Schiffe und Liegeplätze des Beckens");
            add(list, "title", "Titel", "Überschrift im Overlay");
            add(list, "animated", "Animiert", "Wellen, Fahrt, Kräne und Partikel");
            add(list, "simulationEnabled", "Simulation", "Verkehrs-Zustandsmaschine des Modells ticken");
            add(list, "shadowsEnabled", "Schatten", "Shadow Map für Schiffs- und Kranschatten");
            add(list, "shadowMapSize", "Shadow-Map-Größe", "Kantenlänge der Tiefenkarte in Texeln");
            add(list, "renderScale", "Render-Skalierung", "Auflösung des 3D-Puffers relativ zur Komponente");
            add(list, "maxRenderWidth", "Max. Renderbreite", "Obergrenze für die Breite des 3D-Puffers");
            add(list, "frameIntervalMs", "Frame-Intervall (ms)", "Mindestabstand zweier 3D-Pässe");
            add(list, "orbitYaw", "Kamera-Gierwinkel", "Drehung um die Hochachse im Bogenmaß");
            add(list, "orbitPitch", "Kamera-Neigung", "Blickwinkel von schräg oben im Bogenmaß");
            add(list, "distance", "Kamera-Abstand", "Abstand der Kamera zum Beckenmittelpunkt");
            add(list, "fovDegrees", "Öffnungswinkel", "Vertikaler Blickwinkel in Grad");
            add(list, "orbitEnabled", "Orbit erlaubt", "Maus-Drag dreht, Mausrad zoomt");
            add(list, "basinWidth", "Beckenbreite", "Wasserbreite zwischen den Kais");
            add(list, "basinLength", "Beckenlänge", "Ausdehnung des Beckens entlang der Fahrrinne");
            add(list, "quayWidth", "Kaibreite", "Tiefe der Kaianlage");
            add(list, "quayHeight", "Kaihöhe", "Höhe der Kaimauer über der Wasserlinie");
            add(list, "craneHeight", "Kranhöhe", "Höhe der Portalkräne");
            add(list, "craneReach", "Kran-Ausladung", "Wie weit der Ausleger über das Wasser reicht");
            add(list, "waveAmplitude", "Wellenhöhe", "Maximale Auslenkung der Wasserfläche");
            add(list, "waveLength", "Wellenlänge", "Grundwellenlänge der Wasserfläche");
            add(list, "waterCols", "Wasser-Spalten", "Gitterauflösung der Wasserfläche entlang X");
            add(list, "waterRows", "Wasser-Zeilen", "Gitterauflösung der Wasserfläche entlang Z");
            add(list, "legendVisible", "Legende", "Kategorie-Legende einblenden");
            add(list, "labelsVisible", "Beschriftungen", "Schiffsnamen im Becken einblenden");
            add(list, "tooltipEnabled", "Tooltip", "Kennzahlen-Popup beim Überfahren");
            add(list, "wakeEnabled", "Bugwelle", "Partikelspur fahrender Schiffe");
            add(list, "waterColor", "Wasserfarbe", "Grundfarbe der Wasserfläche");
            add(list, "skyTopColor", "Himmel oben", "Obere Farbe des Hintergrundverlaufs");
            add(list, "skyBottomColor", "Himmel unten", "Untere Farbe des Hintergrundverlaufs");
            add(list, "quayColor", "Kaifarbe", "Farbe der Kaianlage");
            add(list, "quayEdgeColor", "Kaikanten-Akzent", "Akzentstreifen an der Kaikante");
            add(list, "craneColor", "Kranfarbe", "Farbe der Kranstruktur");
            add(list, "craneAccentColor", "Kran-Akzent", "Farbe von Laufkatze und Spreader");
            add(list, "accentColor", "Akzentfarbe", "Leitfarbe für Auswahl und Overlay");
            add(list, "ambientColor", "Ambientfarbe", "Umgebungslichtfarbe der Szene");
            add(list, "ambientIntensity", "Ambient-Intensität", "Stärke des Umgebungslichts");
            add(list, "textColor", "Textfarbe", "Overlay-Textfarbe");
            add(list, "panelColor", "Panelfarbe", "Hintergrund von Tooltip und Legende");
        } catch (IntrospectionException ex) {
            return null;
        }
        return list.toArray(new PropertyDescriptor[0]);
    }

    private void add(List<PropertyDescriptor> list, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FHarborBasin.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        list.add(pd);
    }
}
