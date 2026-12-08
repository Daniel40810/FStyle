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
 * BeanInfo fuer {@link FModelComboBox}. Gemaltes 16&times;16- und 32&times;32-Icon (kein
 * Bild-Asset): Glas-Pille im ReagenzglasBar-Stil mit einem kleinen gemalten Wuerfel-Symbol,
 * das die 3D-Modellvorschau andeutet.
 *
 * @author com.dan
 */
public class FModelComboBoxBeanInfo extends SimpleBeanInfo {

    private static final Class<FModelComboBox> BEAN = FModelComboBox.class;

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

            float pad = s * 0.10f;
            float arc = s * 0.28f;
            float w = s - 2 * pad;
            float h = s * 0.62f;
            float y = s * 0.18f;

            Color top = new Color(0x00, 0xB5, 0xAD);
            Color bot = new Color(0x8B, 0x00, 0x24);
            RoundRectangle2D.Float body = new RoundRectangle2D.Float(pad, y, w, h, arc, arc);

            // Glaskoerper
            g.setPaint(new GradientPaint(0, y, new Color(18, 22, 34), 0, y + h, new Color(10, 12, 20)));
            g.fill(body);

            // Rim
            g.setColor(new Color(140, 200, 255, 170));
            g.setStroke(new BasicStroke(Math.max(1f, s / 18f)));
            g.draw(body);

            // Kleiner gemalter Wuerfel (deutet die 3D-Modellvorschau an), zentriert im Glaskoerper.
            float cx = s * 0.5f;
            float cy = y + h * 0.52f;
            float cs = s * 0.24f; // Kantenlaenge der Wuerfel-Vorderseite
            float dep = cs * 0.55f; // Tiefenversatz

            GeneralPath top1 = new GeneralPath();
            top1.moveTo(cx - cs / 2, cy - cs / 2);
            top1.lineTo(cx - cs / 2 + dep, cy - cs / 2 - dep);
            top1.lineTo(cx + cs / 2 + dep, cy - cs / 2 - dep);
            top1.lineTo(cx + cs / 2, cy - cs / 2);
            top1.closePath();
            g.setColor(new Color(0xBF, 0xEE, 0xEB));
            g.fill(top1);

            GeneralPath right = new GeneralPath();
            right.moveTo(cx + cs / 2, cy - cs / 2);
            right.lineTo(cx + cs / 2 + dep, cy - cs / 2 - dep);
            right.lineTo(cx + cs / 2 + dep, cy + cs / 2 - dep);
            right.lineTo(cx + cs / 2, cy + cs / 2);
            right.closePath();
            g.setColor(new Color(0x00, 0x8F, 0x89));
            g.fill(right);

            RoundRectangle2D.Float front = new RoundRectangle2D.Float(cx - cs / 2, cy - cs / 2, cs, cs, cs * 0.15f, cs * 0.15f);
            g.setPaint(new GradientPaint(cx, cy - cs / 2, top, cx, cy + cs / 2, bot));
            g.fill(front);
            g.setColor(new Color(255, 255, 255, 90));
            g.setStroke(new BasicStroke(Math.max(0.6f, s / 32f)));
            g.draw(front);

            // Chevron unten rechts, wie der echte Combo-Pfeil.
            float ch = s * 0.12f;
            float chx = pad + w - ch * 1.6f;
            float chy = y + h - ch * 1.3f;
            GeneralPath chevron = new GeneralPath();
            chevron.moveTo(chx, chy);
            chevron.lineTo(chx + ch * 0.5f, chy + ch * 0.5f);
            chevron.lineTo(chx + ch, chy);
            g.setColor(new Color(0xBF, 0xEE, 0xEB));
            g.setStroke(new BasicStroke(Math.max(1f, s / 20f)));
            g.draw(chevron);

        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                    pd("thumbnailSize", "Kantenlaenge des Vorschaubilds in Pixeln"),
                    pd("spinEnabled", "Dreht das ausgewaehlte Modell bei geoeffnetem Popup"),
                    pd("spinSpeedDegPerTick", "Drehgeschwindigkeit in Grad pro 16ms-Tick"),
                    pd("modelColor", "Basisfarbe (Diffuse) fuer die gerenderte Vorschau"),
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
