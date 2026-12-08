package com.dan.fmodelcombo;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo fuer {@link FModelPartComboBox}. Gemaltes 16&times;16- und 32&times;32-Icon (kein
 * Bild-Asset): ein kleiner isometrischer Wuerfel aus drei sichtbaren Bauteil-Facetten, von
 * denen eine tuerkis emissiv hervorgehoben ist &mdash; das Prinzip "Klick auf ein Bauteil des
 * 3D-Modells waehlt es aus", ohne Popup oder Pfeil-Symbol (die es bei diesem Bauteil bewusst
 * nicht gibt).
 *
 * @author com.dan
 */
public class FModelPartComboBoxBeanInfo extends SimpleBeanInfo {

    private static final Class<FModelPartComboBox> BEAN = FModelPartComboBox.class;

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
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float pad = s * 0.08f;
            float arc = s * 0.24f;
            float w = s - 2 * pad;
            float h = s - 2 * pad;
            RoundRectangle2D.Float frame = new RoundRectangle2D.Float(pad, pad, w, h, arc, arc);

            // Glasrahmen (das "Fenster", in dem das Modell selbst die Bedienoberflaeche ist).
            g.setPaint(new GradientPaint(0, pad, new Color(18, 22, 34), 0, pad + h, new Color(10, 12, 20)));
            g.fill(frame);
            g.setColor(new Color(140, 200, 255, 160));
            g.setStroke(new BasicStroke(Math.max(1f, s / 18f)));
            g.draw(frame);

            // Isometrischer Wuerfel aus drei Facetten = drei "Bauteile" eines Modells.
            float cx = s * 0.5f;
            float cy = s * 0.56f;
            float cs = s * 0.30f;
            float dep = cs * 0.58f;

            Color wineTop = new Color(0x8B, 0x00, 0x24);
            Color turquoise = new Color(0x00, 0xB5, 0xAD);
            Color turquoiseGlow = new Color(0x5F, 0xF3, 0xEC);

            // Obere Facette (neutrales Bauteil).
            GeneralPath top1 = new GeneralPath();
            top1.moveTo(cx - cs / 2, cy - cs / 2);
            top1.lineTo(cx - cs / 2 + dep, cy - cs / 2 - dep);
            top1.lineTo(cx + cs / 2 + dep, cy - cs / 2 - dep);
            top1.lineTo(cx + cs / 2, cy - cs / 2);
            top1.closePath();
            g.setPaint(new GradientPaint(cx, cy - cs, new Color(0xD6, 0xDE, 0xE6), cx, cy, new Color(0xA8, 0xB4, 0xC2)));
            g.fill(top1);

            // Linke Facette = das ausgewaehlte Bauteil, tuerkis emissiv hervorgehoben.
            GeneralPath left = new GeneralPath();
            left.moveTo(cx - cs / 2, cy - cs / 2);
            left.lineTo(cx - cs / 2, cy + cs / 2);
            left.lineTo(cx - cs / 2 + dep, cy + cs / 2 - dep);
            left.lineTo(cx - cs / 2 + dep, cy - cs / 2 - dep);
            left.closePath();
            g.setPaint(new GradientPaint(cx - cs, cy, turquoiseGlow, cx, cy, turquoise));
            g.fill(left);
            g.setColor(new Color(255, 255, 255, 140));
            g.setStroke(new BasicStroke(Math.max(0.8f, s / 26f)));
            g.draw(left);

            // Rechte Facette (neutrales Bauteil, dunkler = unbeleuchtete Seite).
            GeneralPath right = new GeneralPath();
            right.moveTo(cx + cs / 2, cy - cs / 2);
            right.lineTo(cx + cs / 2 + dep, cy - cs / 2 - dep);
            right.lineTo(cx + cs / 2 + dep, cy + cs / 2 - dep);
            right.lineTo(cx + cs / 2, cy + cs / 2);
            right.closePath();
            g.setPaint(new GradientPaint(cx, cy, new Color(0x5A, 0x62, 0x70), cx + cs, cy, wineTop));
            g.fill(right);

            g.setColor(new Color(20, 24, 34, 200));
            g.setStroke(new BasicStroke(Math.max(0.7f, s / 30f)));
            g.draw(top1);
            g.draw(right);

            // Kleiner "Klick"-Zeiger auf der hervorgehobenen Facette statt eines Popup-Pfeils.
            float px = cx - cs / 2 + dep * 0.45f;
            float py = cy;
            GeneralPath cursor = new GeneralPath();
            cursor.moveTo(px, py - s * 0.05f);
            cursor.lineTo(px, py + s * 0.07f);
            cursor.lineTo(px + s * 0.035f, py + s * 0.045f);
            cursor.lineTo(px + s * 0.06f, py + s * 0.09f);
            cursor.lineTo(px + s * 0.075f, py + s * 0.075f);
            cursor.lineTo(px + s * 0.05f, py + s * 0.03f);
            cursor.lineTo(px + s * 0.075f, py + s * 0.025f);
            cursor.closePath();
            g.setColor(Color.WHITE);
            g.fill(cursor);
            g.setColor(new Color(0, 0, 0, 160));
            g.setStroke(new BasicStroke(Math.max(0.5f, s / 40f)));
            g.draw(cursor);

        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                    pd("pickMode", "Wie Bauteile aus dem OBJ gruppiert werden: Objekt/Gruppe oder Material"),
                    pd("partBaseColor", "Basisfarbe (Diffuse) fuer unausgewaehlte Bauteile"),
                    pd("selectedEmissionColor", "Leuchtfarbe des aktuell ausgewaehlten Bauteils"),
                    pd("selectedEmissionStrength", "Leuchtstaerke des ausgewaehlten Bauteils (0..1+)"),
                    pd("hoverEmissionColor", "Leuchtfarbe des Bauteils unter dem Mauszeiger"),
                    pd("hoverEmissionStrength", "Leuchtstaerke des Hover-Bauteils (0..1+)"),
                    pd("glassRim", "Randfarbe des Glasrahmens"),
                    pd("rimStrokeWidth", "Randstaerke des Glasrahmens in Pixeln"),
                    pd("arc", "Eckenradius des Glasrahmens in Pixeln"),
                    pd("cameraYaw", "Horizontaler Kamerawinkel in Grad"),
                    pd("cameraPitch", "Vertikaler Kamerawinkel in Grad"),
                    pd("cameraDistance", "Kameraabstand vom Modellmittelpunkt"),
            };
        } catch (IntrospectionException ex) {
            return super.getPropertyDescriptors();
        }
    }

    private static PropertyDescriptor pd(String name, String desc) throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, BEAN);
        d.setShortDescription(desc);
        return d;
    }
}
