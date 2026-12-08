package com.dan.fcolorchooser;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

import com.dan.ficons.FIcon;
import com.dan.ficons.FIconPaint;

/**
 * FColorChooserBeanInfo — NetBeans-Palette-Icon für {@link FColorChooser}.
 *
 * <p>Das Icon wird als {@link FIcon}-Glyph definiert und über
 * {@code FIconPaint.render(...)} in 16×16 / 32×32 gerendert — dadurch
 * bekommt es denselben Glas-Hintergrund wie alle anderen F-Icons.
 * Keine externen Bild-Assets.</p>
 *
 * @author com.dan
 */
public class FColorChooserBeanInfo extends SimpleBeanInfo {

    /** 2×2-Mini-Palette mit Haken — als F-Glyph. */
    private static final FIcon GLYPH = new FIcon() {
        @Override public void paintGlyph(Graphics2D g, int s) {
            float pad = s * 0.20f;
            float cell = (s - 2 * pad - s * 0.06f) / 2f;
            float gap = s * 0.06f;
            float arc = Math.max(1.5f, s * 0.10f);

            Color[] cells = {
                    FIconPaint.TURQUOISE,
                    new Color(0xFF, 0xC1, 0x07),
                    FIconPaint.WINE_RED,
                    new Color(0x4C, 0xAF, 0x50)
            };
            for (int i = 0; i < 4; i++) {
                float x = pad + (i % 2) * (cell + gap);
                float y = pad + (i / 2) * (cell + gap);
                RoundRectangle2D r = new RoundRectangle2D.Float(x, y, cell, cell, arc, arc);
                g.setColor(cells[i]);
                g.fill(r);
                FIconPaint.rim(g, r, 0.8f);
            }

            // Haken über dem letzten Feld (Auswahl-Symbol)
            float cx = pad + cell + gap + cell * 0.5f;
            float cy = pad + cell + gap + cell * 0.5f;
            float k = cell * 0.42f;
            Path2D p = new Path2D.Float();
            p.moveTo(cx - k, cy);
            p.lineTo(cx - k * 0.2f, cy + k * 0.8f);
            p.lineTo(cx + k, cy - k * 0.7f);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(Math.max(1.2f, s * 0.07f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(p);
        }
    };

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return FIconPaint.render(GLYPH, 16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return FIconPaint.render(GLYPH, 32);
            default:
                return null;
        }
    }
}
