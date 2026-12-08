package com.dan.fganttplus;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

/** Palette-Icon: zwei Balken mit Verbindungspfeil + Resize-Griff (unterscheidet FGanttPlus visuell von FGanttChart). */
public class FGanttPlusBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_32x32 || kind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        return paintIcon(dim);
    }

    private Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float s = dim / 16f;

        Color turquoise = new Color(0x00, 0xB5, 0xAD);
        Color wine = new Color(0x8B, 0x00, 0x24);

        // Balken 1 (oben)
        RoundRectangle2D bar1 = new RoundRectangle2D.Float(1.5f * s, 3.5f * s, 8f * s, 3f * s, 2f * s, 2f * s);
        g2.setPaint(new GradientPaint(0, 3.5f * s, turquoise, 0, 6.5f * s, wine));
        g2.fill(bar1);

        // Balken 2 (unten, versetzt -> deutet Abhängigkeit an)
        RoundRectangle2D bar2 = new RoundRectangle2D.Float(6.5f * s, 9.5f * s, 8f * s, 3f * s, 2f * s, 2f * s);
        g2.setPaint(new GradientPaint(0, 9.5f * s, turquoise, 0, 12.5f * s, wine));
        g2.fill(bar2);

        g2.setColor(new Color(140, 200, 255, 180));
        g2.setStroke(new BasicStroke(0.9f * s));
        g2.draw(bar1);
        g2.draw(bar2);

        // Verbindungspfeil (Abhängigkeitskante)
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(1.1f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D path = new Path2D.Float();
        path.moveTo(9.5f * s, 6.5f * s);
        path.lineTo(9.5f * s, 9.5f * s + 1.5f * s);
        path.lineTo(6.5f * s, 9.5f * s + 1.5f * s);
        g2.draw(path);
        Path2D arrow = new Path2D.Float();
        float ax = 6.5f * s, ay = 11f * s;
        arrow.moveTo(ax, ay);
        arrow.lineTo(ax + 1.6f * s, ay - 1.2f * s);
        arrow.lineTo(ax + 1.6f * s, ay + 1.2f * s);
        arrow.closePath();
        g2.fill(arrow);

        // Resize-Griff-Andeutung am rechten Ende von Balken 1
        g2.setColor(turquoise);
        g2.fill(new Ellipse2D.Float(9.2f * s, 4.2f * s, 1.6f * s, 1.6f * s));

        g2.dispose();
        return img;
    }
}
