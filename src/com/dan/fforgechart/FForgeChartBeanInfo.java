package com.dan.fforgechart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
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
 * BeanInfo für {@link FForgeChart}: gemaltes Palette-Icon (16/32) im F-Stil und
 * beschriftete Properties für das NetBeans-Property-Sheet.
 *
 * <p>Das Icon zeigt drei Barren auf einer Ambossplatte — der linke kalt, der rechte
 * glühend, mit Funke. Vollständig programmatisch gemalt, keine externen Assets.</p>
 *
 * @author com.dan
 */
public class FForgeChartBeanInfo extends SimpleBeanInfo {

    private static final Color DARK = new Color(0x0E, 0x14, 0x1C);
    private static final Color ANVIL = new Color(0x30, 0x35, 0x3D);
    private static final Color ANVIL_LIT = new Color(0x4A, 0x51, 0x5B);
    private static final Color COLD = new Color(0x3A, 0x40, 0x49);
    private static final Color WARM = new Color(0xB8, 0x22, 0x0C);
    private static final Color HOT = new Color(0xFF, 0xB4, 0x3A);
    private static final Color WHITE_HOT = new Color(0xFF, 0xEA, 0xB0);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float s = size;
            g2.setColor(DARK);
            g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.16f, s * 0.16f));

            // Glutschein hinter dem heißesten Barren
            float gx = s * 0.72f;
            float gy = s * 0.44f;
            float gr = s * 0.46f;
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(gx, gy), gr,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(255, 150, 40, 130), new Color(255, 150, 40, 0) }));
            g2.fill(new Ellipse2D.Float(gx - gr, gy - gr, gr * 2, gr * 2));

            // Ambossplatte in leichter Aufsicht (Parallelogramm)
            float py = s * 0.76f;
            float ph = s * 0.11f;
            GeneralPath plate = new GeneralPath();
            plate.moveTo(s * 0.10f, py);
            plate.lineTo(s * 0.90f, py);
            plate.lineTo(s * 0.78f, py + ph);
            plate.lineTo(s * 0.22f, py + ph);
            plate.closePath();
            g2.setPaint(new GradientPaint(0, py, ANVIL_LIT, 0, py + ph, ANVIL));
            g2.fill(plate);

            // Drei Barren: kalt, warm, glühend — je ein leicht verjüngter Quader
            drawIngot(g2, s, 0.24f, 0.40f, COLD, null);
            drawIngot(g2, s, 0.49f, 0.55f, WARM, new Color(0xFF, 0x6A, 0x20));
            drawIngot(g2, s, 0.74f, 0.72f, HOT, WHITE_HOT);

            // Funke über dem heißesten Barren
            float sx = s * 0.83f;
            float sy = s * 0.16f;
            float sr = Math.max(1f, s * 0.07f);
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(sx, sy), sr * 3f,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(255, 236, 190, 190), new Color(255, 236, 190, 0) }));
            g2.fill(new Ellipse2D.Float(sx - sr * 3f, sy - sr * 3f, sr * 6f, sr * 6f));
            g2.setColor(WHITE_HOT);
            g2.fill(new Ellipse2D.Float(sx - sr * 0.5f, sy - sr * 0.5f, sr, sr));
        } finally {
            g2.dispose();
        }
        return img;
    }

    /**
     * Ein Barren des Icons: verjüngter Quader mit Glutverlauf und hellerer Deckfläche.
     *
     * @param centerX  Mittelachse relativ zur Icongröße (0..1)
     * @param heightF  Höhe relativ zur Icongröße (0..1)
     * @param body     Farbe des Korpus
     * @param topGlow  Farbe der Deckfläche, {@code null} = aus {@code body} aufgehellt
     */
    private static void drawIngot(Graphics2D g2, float s, float centerX, float heightF,
                                   Color body, Color topGlow) {
        float baseY = s * 0.77f;
        float h = s * heightF * 0.62f;
        float bw = s * 0.15f;
        float tw = bw * 0.72f;
        float cx = s * centerX;
        float topY = baseY - h;

        GeneralPath p = new GeneralPath();
        p.moveTo(cx - bw / 2f, baseY);
        p.lineTo(cx + bw / 2f, baseY);
        p.lineTo(cx + tw / 2f, topY);
        p.lineTo(cx - tw / 2f, topY);
        p.closePath();

        Color top = topGlow != null ? topGlow : body.brighter();
        g2.setPaint(new GradientPaint(0, topY, top, 0, baseY, body.darker()));
        g2.fill(p);

        // Deckfläche als schmale Ellipse — sie glüht am stärksten
        g2.setColor(top);
        g2.fill(new Ellipse2D.Float(cx - tw / 2f, topY - Math.max(0.8f, s * 0.035f),
                tw, Math.max(1.4f, s * 0.07f)));

        // Glas-Rim wie in der übrigen F-Familie
        g2.setStroke(new BasicStroke(Math.max(0.6f, s * 0.025f)));
        g2.setColor(new Color(255, 255, 255, 60));
        g2.draw(p);
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> pds = new ArrayList<PropertyDescriptor>();
        try {
            add(pds, "barShape", "Barrenform", "INGOT (verjüngter Gussbarren), BILLET (Knüppel) oder ROD (Rundstahl).");
            add(pds, "heatRamp", "Glutrampe", "Farbverlauf der Hitze: FORGE, EMBER oder PLASMA.");
            add(pds, "barWidth", "Barrenbreite", "Breite eines Barrens in Welteinheiten.");
            add(pds, "barDepth", "Barrentiefe", "Tiefe eines Barrens in Welteinheiten.");
            add(pds, "barGap", "Barrenabstand", "Lücke zwischen zwei Barren.");
            add(pds, "maxBarHeight", "Maximalhöhe", "Höhe des Barrens beim größten Wert.");
            add(pds, "rodSegments", "Rundstahl-Segmente", "Umfangsunterteilung bei Barrenform ROD.");

            add(pds, "showGround", "Bodenplatte", "Werkbank-/Ambossplatte unter den Barren.");
            add(pds, "groundPadding", "Plattenrand", "Überstand der Bodenplatte über die Barrenreihe.");
            add(pds, "groundTextureSize", "Plattentextur", "Kantenlänge der gebackenen Bodentextur in Texeln.");
            add(pds, "groundGridCells", "Plattenfugen", "Anzahl der Fugen pro Kachel; 0 = keine.");
            add(pds, "groundRustiness", "Rostanteil", "Rostflecken auf der Bodenplatte (0..1).");

            add(pds, "showShadows", "Schlagschatten", "Shadow Map der Barren auf der Bodenplatte.");
            add(pds, "shadowMapSize", "Schattenauflösung", "Kantenlänge der Shadow Map in Texeln.");
            add(pds, "ambientIntensity", "Grundhelligkeit", "Globales Umgebungslicht (0..2).");
            add(pds, "keyLightIntensity", "Key-Light", "Warmes Hauptlicht; 1 = volle Helligkeit im Zentrum.");
            add(pds, "fillLightIntensity", "Fill-Light", "Kaltes Gegenlicht aus der Theme-Primärfarbe.");

            add(pds, "glowIntensity", "Leuchtstärke", "Skaliert Emission und Hitzeschleier (0..3).");
            add(pds, "hoverBoost", "Hover-Glut", "Zusätzliches Aufglühen unter der Maus (0..3).");
            add(pds, "sparksEnabled", "Funken", "Funkenflug bei Wertewechsel.");
            add(pds, "sparkBurstCount", "Funkenmenge", "Partikel pro Wertewechsel (Richtwert).");
            add(pds, "sparkLifeMs", "Funkenlebensdauer", "Mittlere Flugdauer eines Funkens in ms.");

            add(pds, "yaw", "Drehung", "Kameradrehung um die Hochachse in Grad.");
            add(pds, "pitch", "Neigung", "Kameraneigung in Grad (1..77).");
            add(pds, "distance", "Kameraabstand", "Abstand zum Szenenzentrum; setzt Auto-Rahmung aus.");
            add(pds, "autoFrame", "Auto-Rahmung", "Kameraabstand automatisch aus der Barrenanzahl ableiten.");
            add(pds, "autoRotate", "Auto-Rotation", "Dreht die Szene fortlaufend.");
            add(pds, "autoRotateSpeed", "Rotationsgeschwindigkeit", "Grad pro Sekunde.");

            add(pds, "interactive", "Interaktiv", "Drehen, Zoomen und Hover per Maus.");
            add(pds, "showLabels", "Beschriftung", "Barrenbeschriftung unter der Bodenplatte.");
            add(pds, "showValues", "Werte", "Zahlenwert über dem Barren.");
            add(pds, "showTooltip", "Tooltip", "Glas-Popup beim Überfahren eines Barrens.");
            add(pds, "animated", "Animation", "Weiches Hochglühen mit Overshoot bei Wertewechsel.");
            add(pds, "animationSpeed", "Animationstempo", "Einschwinggeschwindigkeit (0.02..0.8).");
            add(pds, "overshoot", "Überschwingen", "Wie weit der Barren über das Ziel hinausschießt.");
            add(pds, "renderScale", "Renderauflösung", "Auflösung relativ zur Komponentengröße (0.25..1).");
            add(pds, "minRenderIntervalMs", "Render-Drosselung", "Mindestabstand zwischen zwei 3D-Durchläufen in ms; Funken laufen unabhängig davon flüssig.");
            add(pds, "valueFormat", "Zahlenformat", "DecimalFormat-Muster für die Wertanzeige.");
            add(pds, "baseMetalColor", "Metallton", "Überschreibt den Grundton des Metalls; null = Glutrampe.");

            add(pds, "autoScale", "Auto-Skalierung", "Wertebereich automatisch aus den Daten ableiten.");
            add(pds, "minValue", "Minimalwert", "Untere Grenze der Hitzeskala; setzt Auto-Skalierung aus.");
            add(pds, "maxValue", "Maximalwert", "Obere Grenze der Hitzeskala; setzt Auto-Skalierung aus.");
        } catch (IntrospectionException ex) {
            return null; // Introspection übernimmt
        }
        return pds.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> pds, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FForgeChart.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        pds.add(pd);
    }
}
