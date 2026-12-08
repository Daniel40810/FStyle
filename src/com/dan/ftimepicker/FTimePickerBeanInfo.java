package com.dan.ftimepicker;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten fuer {@link FTimePicker}: gemaltes 16x16/32x32
 * Icon (Mini-Ziffernblatt mit zwei Zeigern im Glas-Look) und benannte
 * Property-Descriptoren fuer die wichtigsten Bean-Properties.
 */
public class FTimePickerBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        if (kind != BeanInfo.ICON_COLOR_16x16 && kind != BeanInfo.ICON_COLOR_32x32
                && kind != BeanInfo.ICON_MONO_16x16 && kind != BeanInfo.ICON_MONO_32x32) {
            return null;
        }
        int dim = (kind == BeanInfo.ICON_COLOR_32x32 || kind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;

        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();

        FIconPaint.hints(g2);

        float pad = dim * 0.08f;
        float w = dim - 2 * pad;
        float cx = dim / 2f;
        float cy = dim / 2f;
        float r = w / 2f;

        Shape face = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        g2.setPaint(FIconPaint.liquid(cx - r, cy - r, r * 2, r * 2));
        g2.fill(face);
        FIconPaint.rim(g2, face, Math.max(1f, dim * 0.045f));

        // 12/3/6/9-Ticks
        g2.setColor(FIconPaint.INK);
        g2.setStroke(new BasicStroke(Math.max(1f, dim * 0.05f)));
        for (int i = 0; i < 4; i++) {
            double deg = i * 90.0;
            double rad = Math.toRadians(deg);
            float x1 = (float) (cx + r * 0.78f * Math.sin(rad));
            float y1 = (float) (cy - r * 0.78f * Math.cos(rad));
            float x2 = (float) (cx + r * 0.92f * Math.sin(rad));
            float y2 = (float) (cy - r * 0.92f * Math.cos(rad));
            g2.draw(new Line2D.Float(x1, y1, x2, y2));
        }

        // Stunden- und Minutenzeiger (auf ~10:10, klassische Uhr-Icon-Pose)
        g2.setStroke(new BasicStroke(Math.max(1.4f, dim * 0.09f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FIconPaint.WINE_RED);
        drawHand(g2, cx, cy, r * 0.42f, -60);
        g2.setStroke(new BasicStroke(Math.max(1f, dim * 0.06f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FIconPaint.TURQUOISE);
        drawHand(g2, cx, cy, r * 0.62f, 60);

        float pivotR = Math.max(1f, dim * 0.06f);
        g2.setColor(FIconPaint.DARK_HOLE);
        g2.fill(new Ellipse2D.Float(cx - pivotR, cy - pivotR, pivotR * 2, pivotR * 2));

        g2.dispose();
        return img;
    }

    private void drawHand(Graphics2D g2, float cx, float cy, float length, double clockDegrees) {
        double rad = Math.toRadians(clockDegrees);
        float x = (float) (cx + length * Math.sin(rad));
        float y = (float) (cy - length * Math.cos(rad));
        g2.draw(new Line2D.Float(cx, cy, x, y));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor selectedTime = new PropertyDescriptor("selectedTime", FTimePicker.class);
            selectedTime.setDisplayName("Ausgewaehlte Zeit");
            selectedTime.setShortDescription("Aktuell auf dem Ziffernblatt eingestellte Uhrzeit (LocalTime).");

            PropertyDescriptor showSeconds = new PropertyDescriptor("showSeconds", FTimePicker.class);
            showSeconds.setDisplayName("Sekunden anzeigen");

            PropertyDescriptor use24Hour = new PropertyDescriptor("use24Hour", FTimePicker.class);
            use24Hour.setDisplayName("24-Stunden-Format");
            use24Hour.setShortDescription("Doppelring 1-12/13-24 statt AM/PM-Badge.");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FTimePicker.class);
            animated.setDisplayName("Animiert");

            PropertyDescriptor minuteStep = new PropertyDescriptor("minuteStep", FTimePicker.class);
            minuteStep.setDisplayName("Minuten-Schrittweite");

            PropertyDescriptor hourColor = new PropertyDescriptor("hourColor", FTimePicker.class);
            hourColor.setDisplayName("Stundenzeiger-Farbe");

            PropertyDescriptor minuteColor = new PropertyDescriptor("minuteColor", FTimePicker.class);
            minuteColor.setDisplayName("Minutenzeiger-Farbe");

            PropertyDescriptor secondColor = new PropertyDescriptor("secondColor", FTimePicker.class);
            secondColor.setDisplayName("Sekundenzeiger-Farbe");

            return new PropertyDescriptor[] {
                    selectedTime, showSeconds, use24Hour, animated, minuteStep,
                    hourColor, minuteColor, secondColor
            };
        } catch (IntrospectionException e) {
            return new PropertyDescriptor[0];
        }
    }
}
