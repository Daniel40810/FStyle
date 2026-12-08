package com.dan.fdatepicker;

import com.dan.ficons.FIconPaint;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten fuer {@link FDatePicker}: gemaltes 16x16/32x32
 * Icon (Mini-Kalender-Grid im Glas-Look) und benannte Property-Descriptoren
 * fuer die wichtigsten Bean-Properties.
 */
public class FDatePickerBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        if (kind != BeanInfo.ICON_COLOR_16x16 && kind != BeanInfo.ICON_COLOR_32x32
                && kind != BeanInfo.ICON_MONO_16x16 && kind != BeanInfo.ICON_MONO_32x32) {
            return null;
        }
        int dim = (kind == BeanInfo.ICON_COLOR_32x32 || kind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;

        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        {
            FIconPaint.hints(g2);

            float pad = dim * 0.08f;
            float w = dim - 2 * pad;
            float h = dim - 2 * pad;
            float arc = dim * 0.18f;

            Shape body = new RoundRectangle2D.Float(pad, pad, w, h, arc, arc);
            g2.setPaint(FIconPaint.liquid(pad, pad, w, h));
            g2.fill(body);
            FIconPaint.rim(g2, body, Math.max(1f, dim * 0.045f));

            // Kopfleiste (Monatsbalken)
            float headerH = h * 0.28f;
            Shape header = new RoundRectangle2D.Float(pad, pad, w, headerH, arc, arc);
            g2.setColor(FIconPaint.alpha(FIconPaint.WINE_RED, 200));
            g2.fill(header);
            // untere Ecken des Headers wieder eckig ueberdecken, damit nur oben gerundet ist
            g2.fillRect((int) pad, (int) (pad + headerH - arc), (int) w, (int) arc);

            // Tage-Gitter: 3x3 Punkte
            float gridTop = pad + headerH + h * 0.08f;
            float gridH = h - headerH - h * 0.16f;
            float cell = Math.min(w, gridH) / 3.4f;
            g2.setColor(FIconPaint.INK);
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    float cx = pad + w * 0.18f + col * (cell + cell * 0.35f);
                    float cy = gridTop + row * (cell + cell * 0.35f);
                    g2.fillOval((int) cx, (int) cy, (int) cell, (int) cell);
                }
            }

            g2.dispose();
            return img;
        }
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor selectedDate = new PropertyDescriptor("selectedDate", FDatePicker.class);
            selectedDate.setDisplayName("Ausgewaehltes Datum");
            selectedDate.setShortDescription("Aktuell im Kalender ausgewaehltes Datum (LocalDate).");

            PropertyDescriptor showToday = new PropertyDescriptor("showToday", FDatePicker.class);
            showToday.setDisplayName("Heute anzeigen");
            showToday.setShortDescription("Pulsierender Ring um den heutigen Tag.");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FDatePicker.class);
            animated.setDisplayName("Animiert");
            animated.setShortDescription("Hover-, Ripple- und Puls-Animationen ein-/ausschalten.");

            PropertyDescriptor hoverColor = new PropertyDescriptor("hoverColor", FDatePicker.class);
            hoverColor.setDisplayName("Hover-Farbe");

            PropertyDescriptor selectionColor = new PropertyDescriptor("selectionColor", FDatePicker.class);
            selectionColor.setDisplayName("Auswahl-Farbe");

            PropertyDescriptor todayGlowColor = new PropertyDescriptor("todayGlowColor", FDatePicker.class);
            todayGlowColor.setDisplayName("Heute-Glow-Farbe");

            PropertyDescriptor dateFormat = new PropertyDescriptor("dateFormat", FDatePicker.class);
            dateFormat.setDisplayName("Datumsformat");
            dateFormat.setShortDescription("DateTimeFormatter-Muster, z. B. dd.MM.yyyy");

            return new PropertyDescriptor[] {
                    selectedDate, showToday, animated, hoverColor, selectionColor, todayGlowColor, dateFormat
            };
        } catch (IntrospectionException e) {
            return new PropertyDescriptor[0];
        }
    }
}
