package com.dan.fseachart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.awt.image.BufferedImage;

/**
 * BeanInfo für {@link FSeaChart3D}. Gemalte 16×16- und 32×32-Icons (kein Bild-Asset):
 * Wasserfläche mit Küstenlinie und Messpunkt-Pin im Türkis→Wein-Rahmen.
 *
 * @author com.dan
 */
public class FSeaChart3DBeanInfo extends SimpleBeanInfo {

    private static final Class<FSeaChart3D> BEAN = FSeaChart3D.class;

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
            float arc = s * 0.26f;
            float w = s - 2 * pad;
            float h = s - 2 * pad;

            // Wasserkörper: Tiefblau (unten) → Türkis (oben).
            RoundRectangle2D body = new RoundRectangle2D.Float(pad, pad, w, h, arc, arc);
            g.setPaint(new GradientPaint(0, pad, new Color(0x1B, 0x6E, 0x8C),
                    0, pad + h, new Color(0x05, 0x1E, 0x2B)));
            g.fill(body);

            // Landmasse / Küstenlinie (Nordwest-Ecke).
            GeneralPath land = new GeneralPath();
            land.moveTo(pad, pad);
            land.lineTo(pad + w * 0.62f, pad);
            land.curveTo(pad + w * 0.40f, pad + h * 0.22f,
                    pad + w * 0.34f, pad + h * 0.30f,
                    pad + w * 0.10f, pad + h * 0.34f);
            land.lineTo(pad, pad + h * 0.30f);
            land.closePath();
            g.setPaint(new GradientPaint(pad, pad, new Color(0x8C, 0x84, 0x74),
                    pad, pad + h * 0.4f, new Color(0x5C, 0x7B, 0x3C)));
            g.fill(land);

            // Fahrrinne (dunkle Diagonale).
            g.setStroke(new BasicStroke(Math.max(1f, s / 12f)));
            g.setColor(new Color(0x04, 0x16, 0x20, 200));
            g.drawLine((int) (pad + w * 0.30f), (int) (pad + h * 0.42f),
                    (int) (pad + w * 0.82f), (int) (pad + h * 0.92f));

            // Glasfüllung + Rim.
            g.setColor(new Color(180, 220, 255, 34));
            g.fill(body);
            g.setColor(new Color(0x00, 0xB5, 0xAD, 180));
            g.setStroke(new BasicStroke(Math.max(1f, s / 18f)));
            g.draw(body);

            // Sonnen-Glint.
            g.setColor(new Color(255, 243, 214, 200));
            int gr = Math.max(1, s / 14);
            g.fillOval((int) (pad + w * 0.58f), (int) (pad + h * 0.30f), gr, gr);

            // Messpunkt-Pin.
            int px = (int) (pad + w * 0.66f);
            int py = (int) (pad + h * 0.60f);
            int stick = Math.max(3, s / 5);
            g.setColor(new Color(0xEA, 0xF2, 0xF6, 230));
            g.setStroke(new BasicStroke(Math.max(1f, s / 20f)));
            g.drawLine(px, py, px, py - stick);
            int hr = Math.max(2, s / 9);
            g.setColor(new Color(0x00, 0xB5, 0xAD));
            g.fillOval(px - hr, py - stick - hr, hr * 2, hr * 2);
            g.setColor(Color.WHITE);
            g.drawOval(px - hr, py - stick - hr, hr * 2, hr * 2);

        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                    pd("model", "Höhenraster-Datenmodell (FSeaChartModel)"),
                    pd("styler", "Aussehens-Preset: Sonnenstand, Wasser- und Landpalette"),
                    pd("verticalExaggeration", "Vertikale Überhöhung des Reliefs"),
                    pd("showWater", "Halbtransparente Wasserebene anzeigen"),
                    pd("showMarkers", "Datenpunkte als Pins anzeigen"),
                    pd("showLabels", "Beschriftung der Pins anzeigen"),
                    pd("autoRotate", "Kamera automatisch drehen"),
                    pd("autoRotateSpeed", "Drehgeschwindigkeit der Auto-Rotation"),
                    pd("animatedWater", "Animierte Wasser-Glitzer (Timer)"),
                    pd("distance", "Kamera-Abstand (Zoom)"),
                    pd("yaw", "Kamera-Azimut"),
                    pd("pitch", "Kamera-Neigung"),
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
