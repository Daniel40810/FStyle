package com.dan.fcodeeditor;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten für {@link FCodeEditor}: gemaltes Icon
 * ("&lt;/&gt;"-Glyph auf Glas-Hintergrund) + benannte Property-Beschreibungen.
 */
public class FCodeEditorBeanInfo extends SimpleBeanInfo {

    @Override
    public java.awt.Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        return paintIcon(dim);
    }

    private java.awt.Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(0x12, 0x14, 0x1E));
            g2.fill(new RoundRectangle2D.Float(0, 0, dim, dim, dim / 4f, dim / 4f));
            g2.setStroke(new BasicStroke(Math.max(1f, dim / 16f)));
            g2.setColor(new Color(140, 200, 255, 150));
            g2.draw(new RoundRectangle2D.Float(0.7f, 0.7f, dim - 1.4f, dim - 1.4f, dim / 4f, dim / 4f));

            Font f = new Font(Font.MONOSPACED, Font.BOLD, Math.round(dim * 0.55f));
            g2.setFont(f);
            g2.setColor(new Color(0x00, 0xD8, 0xCE));
            String glyph = "</>";
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int x = (dim - fm.stringWidth(glyph)) / 2;
            int y = (dim - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(glyph, x, y);
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor language = new PropertyDescriptor("language", FCodeEditor.class);
            language.setDisplayName("Sprache");
            language.setShortDescription("SQL/JSON/Properties/Reiner Text — bestimmt den Tokenizer");

            PropertyDescriptor showLineNumbers = new PropertyDescriptor("showLineNumbers", FCodeEditor.class);
            showLineNumbers.setDisplayName("Zeilennummern");

            PropertyDescriptor editable = new PropertyDescriptor("editable", FCodeEditor.class);
            editable.setDisplayName("Editierbar");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FCodeEditor.class);
            animated.setDisplayName("Animiert (aktuelle Zeile)");

            return new PropertyDescriptor[] { language, showLineNumbers, editable, animated };
        } catch (IntrospectionException e) {
            return new PropertyDescriptor[0];
        }
    }
}
