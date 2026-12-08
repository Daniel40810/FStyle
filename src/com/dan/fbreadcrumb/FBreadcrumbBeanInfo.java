package com.dan.fbreadcrumb;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * Palette-Icon für {@link FBreadcrumb}: drei kleine Glas-Blöcke, per Chevron verbunden,
 * im Türkis→Weinrot-Verlauf der ReagenzglasBar-Identität. Vollständig programmatisch
 * gemalt — kein externes Bild-Asset.
 */
public class FBreadcrumbBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            paint(g2, dim);
        } finally {
            g2.dispose();
        }
        return img;
    }

    private void paint(Graphics2D g2, int dim) {
        float d = dim;
        float blockH = d * 0.3f;
        float y = (d - blockH) / 2f;
        float gap = d * 0.06f;

        // Drei Blöcke wachsender "Bedeutsamkeit": klein, mittel, groß (aktuell)
        float[] widths = {d * 0.18f, d * 0.22f, d * 0.28f};
        Color top = new Color(0x00, 0xB5, 0xAD);
        Color bottom = new Color(0x8B, 0x00, 0x24);

        float x = d * 0.06f;
        for (int i = 0; i < widths.length; i++) {
            float w = widths[i];
            float alpha = 0.35f + 0.325f * i; // dritter Block am kräftigsten (= aktuell)
            Color c = blend(top, bottom, i / 2f);
            g2.setColor(withAlpha(c, alpha));
            g2.fillRoundRect(Math.round(x), Math.round(y), Math.round(w), Math.round(blockH),
                    Math.round(d * 0.06f), Math.round(d * 0.06f));

            x += w;
            if (i < widths.length - 1) {
                // Chevron
                float cx = x + gap * 1.4f;
                float cy = d / 2f;
                float half = d * 0.07f;
                g2.setColor(new Color(0xEA, 0xFB, 0xFF, 200));
                g2.setStroke(new BasicStroke(Math.max(1f, d * 0.055f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(Math.round(cx - half / 2), Math.round(cy - half),
                        Math.round(cx + half / 2), Math.round(cy));
                g2.drawLine(Math.round(cx - half / 2), Math.round(cy + half),
                        Math.round(cx + half / 2), Math.round(cy));
                x += gap * 2.8f;
            }
        }
    }

    private static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static Color withAlpha(Color c, float alpha01) {
        int a = Math.round(Math.max(0f, Math.min(1f, alpha01)) * 255);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor model = new PropertyDescriptor("model", FBreadcrumb.class);
            model.setDisplayName("Model");
            model.setShortDescription("Datenquelle der Breadcrumb-Spur");

            PropertyDescriptor fontRole = new PropertyDescriptor("fontRole", FBreadcrumb.class);
            fontRole.setDisplayName("Schriftrolle");
            fontRole.setShortDescription("Semantische Schriftgröße (CAPTION für kompakt, LABEL Standard)");

            PropertyDescriptor hoverGlow = new PropertyDescriptor("hoverGlowEnabled", FBreadcrumb.class);
            hoverGlow.setDisplayName("Hover-Glow");
            hoverGlow.setShortDescription("Wachsende Akzentlinie + Hover-Pille bei klickbaren Einträgen");

            PropertyDescriptor maxVisible = new PropertyDescriptor("maxVisibleItems", FBreadcrumb.class);
            maxVisible.setDisplayName("Max. sichtbare Einträge");
            maxVisible.setShortDescription("0 = alle zeigen; sonst erster + '…' + letzte (n-1) Einträge");

            return new PropertyDescriptor[]{model, fontRole, hoverGlow, maxVisible};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
