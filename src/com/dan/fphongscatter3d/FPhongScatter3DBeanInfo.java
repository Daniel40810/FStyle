package com.dan.fphongscatter3d;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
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
 * Palette-Anbindung für {@link FPhongScatter3D}: gemaltes Icon (16&times;16 und 32&times;32,
 * keine externen Bild-Assets) plus sprechende Anzeigenamen für die wichtigsten Properties.
 *
 * @author com.dan
 */
public class FPhongScatter3DBeanInfo extends SimpleBeanInfo {

    private static final Color BG = new Color(0x12, 0x14, 0x1E);
    private static final Color TEAL = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);
    private static final Color GROUND = new Color(0x1B, 0x25, 0x30);

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FPhongScatter3D.class);
        bd.setDisplayName("F Phong Scatter 3D");
        bd.setShortDescription("3D-Streudiagramm mit Phong-Kugeln und echten Shadow Maps (5 Datendimensionen)");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        add(list, "colorScale", "Farbskala", "Farbverlauf für die Farb-Dimension");
        add(list, "quality", "Qualität", "Kugel-Tessellierung und Shadow-Map-Auflösung");
        add(list, "interactiveQualityFallback", "Qualität beim Ziehen senken",
                "Rendert während Maus-Orbit eine Stufe niedriger");
        add(list, "minPointRadius", "Min. Punktradius", "Kugelradius beim kleinsten Größenwert");
        add(list, "maxPointRadius", "Max. Punktradius", "Kugelradius beim größten Größenwert");
        add(list, "pointShininess", "Glanzexponent", "Phong-Shininess der Kugeln (1 = matt, 200 = lackiert)");
        add(list, "pointSpecular", "Glanzstärke", "Specular-Anteil der Kugeln");
        add(list, "ambientIntensity", "Umgebungslicht", "Anteil des Ambient-Terms");
        add(list, "showGround", "Bodenebene", "Bodenebene zeichnen (Träger der Schatten)");
        add(list, "showShadows", "Schatten", "Echte Shadow Map berechnen");
        add(list, "showGrid", "Gitter", "Gitternetz auf der Bodenebene");
        add(list, "showAxes", "Achsen", "Achsenlinien zeichnen");
        add(list, "showTickLabels", "Achsenbeschriftung", "Tick-Werte und Achsentitel");
        add(list, "showDropLines", "Fallstriche", "Senkrechte Hilfslinie zum Boden je Punkt");
        add(list, "showLegend", "Farblegende", "Farbbalken mit Min/Max");
        add(list, "showTooltip", "Hover-Popup", "Wertepopup beim Überfahren eines Punktes");
        add(list, "gridDivisions", "Gitterfelder", "Anzahl Felder je Bodenachse");
        add(list, "maxShadowCasters", "Max. Schattenwerfer", "Obergrenze der Kugeln im Schatten-Pass");
        add(list, "autoRotate", "Auto-Rotation", "Dreht die Szene kontinuierlich");
        add(list, "autoRotateSpeed", "Rotationsgeschwindigkeit", "Radiant pro Frame");
        add(list, "distance", "Kameraabstand", "Abstand der Kamera zum Plot-Zentrum");
        add(list, "backgroundColor", "Hintergrundfarbe", "null = Farbe aus FTheme");
        add(list, "gridColor", "Gitterfarbe", "null = Farbe aus FTheme");
        add(list, "textColor", "Textfarbe", "null = Farbe aus FTheme");
        return list.toArray(new PropertyDescriptor[list.size()]);
    }

    private static void add(List<PropertyDescriptor> list, String name, String display, String desc) {
        try {
            PropertyDescriptor pd = new PropertyDescriptor(name, FPhongScatter3D.class);
            pd.setDisplayName(display);
            pd.setShortDescription(desc);
            list.add(pd);
        } catch (IntrospectionException ignored) {
            // Property existiert nicht (mehr) — still überspringen, Introspection übernimmt.
        }
    }

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float s = size;
        g2.setColor(BG);
        g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.16f, s * 0.16f));

        // Bodenebene als Parallelogramm-Andeutung
        g2.setColor(GROUND);
        g2.fill(new Ellipse2D.Float(s * 0.06f, s * 0.62f, s * 0.88f, s * 0.30f));

        // Achsenkreuz
        g2.setColor(new Color(0xA3, 0xAD, 0xBB, 150));
        g2.draw(new Line2D.Float(s * 0.14f, s * 0.86f, s * 0.90f, s * 0.72f));
        g2.draw(new Line2D.Float(s * 0.14f, s * 0.86f, s * 0.14f, s * 0.16f));

        // Drei Kugeln unterschiedlicher Größe/Höhe, jeweils mit Bodenschatten
        drawBall(g2, s * 0.30f, s * 0.50f, s * 0.24f, TEAL, s);
        drawBall(g2, s * 0.62f, s * 0.28f, s * 0.30f, WINE, s);
        drawBall(g2, s * 0.78f, s * 0.56f, s * 0.17f, new Color(0x7C, 0xF5, 0xEE), s);

        g2.dispose();
        return img;
    }

    /** Kugel mit Türkis&rarr;Wein-Verlauf, Glanzpunkt und elliptischem Bodenschatten. */
    private static void drawBall(Graphics2D g2, float cx, float cy, float d, Color tint, float s) {
        float groundY = s * 0.76f;
        g2.setColor(new Color(0, 0, 0, 90));
        g2.fill(new Ellipse2D.Float(cx - d * 0.55f, groundY - d * 0.12f, d * 1.10f, d * 0.30f));

        float x = cx - d / 2f;
        float y = cy - d / 2f;
        g2.setPaint(new GradientPaint(x, y, brighten(tint), x + d, y + d, darken(tint)));
        g2.fill(new Ellipse2D.Float(x, y, d, d));
        g2.setColor(new Color(255, 255, 255, 170));
        g2.fill(new Ellipse2D.Float(x + d * 0.22f, y + d * 0.18f, d * 0.26f, d * 0.20f));
    }

    private static Color brighten(Color c) {
        return new Color(Math.min(255, c.getRed() + 60), Math.min(255, c.getGreen() + 60),
                Math.min(255, c.getBlue() + 60));
    }

    private static Color darken(Color c) {
        return new Color((int) (c.getRed() * 0.45f), (int) (c.getGreen() * 0.45f), (int) (c.getBlue() * 0.45f));
    }
}
