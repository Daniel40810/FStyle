package com.dan.fmodelcombo;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * FModelCellRenderer &mdash; Zellen-Renderer fuer {@link FModelComboBox}: zeigt neben dem
 * Modellnamen ein kleines, per {@link FModelThumbnailRenderer} gerendertes Vorschaubild in
 * einem abgerundeten Glas-Rahmen, im selben Tuerkis&rarr;Weinrot-Auswahl-Look wie der
 * eingebaute Renderer von {@link com.dan.fcombobox.FComboBox}.
 *
 * <p>Wird von {@link FModelComboBox} per {@code setRenderer(...)} anstelle des
 * Standard-Text-Renderers eingesetzt &mdash; die Glasoptik der Box selbst (Koerper, Rand,
 * Pfeil, Popup) bleibt unveraendert von {@link com.dan.fcombobox.FComboBoxUI} gezeichnet.</p>
 *
 * @author com.dan
 */
public class FModelCellRenderer extends JLabel implements ListCellRenderer<FModelEntry> {

    private final FModelComboBox owner;
    private boolean sel;

    public FModelCellRenderer(FModelComboBox owner) {
        this.owner = owner;
        setOpaque(false);
        setIconTextGap(10);
        setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends FModelEntry> list, FModelEntry value,
            int index, boolean isSelected, boolean cellHasFocus) {
        setText(value == null ? "" : value.getName());
        setFont(owner.getFont());
        setForeground(owner.textColor);
        this.sel = isSelected;
        BufferedImage thumb = value == null ? null : value.getThumbnail();
        setIcon(thumb == null ? null : new ThumbIcon(thumb, owner.getThumbnailSize()));
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(owner.popupBackground);
            g2.fillRect(0, 0, w, h);
            if (sel) {
                g2.setPaint(new GradientPaint(
                        0, 0, withAlpha(owner.liquidColorTop, 70),
                        w, 0, withAlpha(owner.liquidColorBottom, 70)));
                g2.fill(new RoundRectangle2D.Float(3, 2, w - 6, h - 4, 10, 10));
                g2.setColor(withAlpha(owner.liquidColorTop, 200));
                g2.fillRoundRect(3, 2, 4, h - 4, 4, 4);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    private static Color withAlpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    /** Malt das rohe Render-Bild skaliert und mit Glas-Rahmen statt es 1:1 zu zeichnen. */
    private static final class ThumbIcon implements Icon {
        private final BufferedImage img;
        private final int size;

        ThumbIcon(BufferedImage img, int size) {
            this.img = img;
            this.size = size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                RoundRectangle2D.Float clip = new RoundRectangle2D.Float(x, y, size, size, 8, 8);
                g2.setColor(new Color(0, 0, 0, 60));
                g2.fill(clip);
                Shape oldClip = g2.getClip();
                g2.clip(clip);
                g2.drawImage(img, x, y, size, size, null);
                g2.setClip(oldClip);
                g2.setColor(new Color(140, 200, 255, 140));
                g2.draw(clip);
            } finally {
                g2.dispose();
            }
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }
}
