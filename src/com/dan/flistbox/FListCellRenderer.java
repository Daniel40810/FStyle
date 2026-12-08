package com.dan.flistbox;

import com.dan.fstyle.FColors;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;

/**
 * Zeichnet eine einzelne {@link FListBox}-Zeile im ReagenzglasBar-Glas-Look.
 *
 * <p>Der Renderer ist ein wiederverwendeter "Stempel": Vor jedem Paint holt er
 * sich Wert, Index und den <i>animierten</i> Hover-/Selection-Progress aus der
 * zugehörigen {@link FListBox} und malt entsprechend &mdash; so entstehen weiche
 * Übergänge, obwohl JList den Renderer nur als Stempel benutzt.</p>
 *
 * @param <E> Element-Typ
 * @author com.dan
 */
public class FListCellRenderer<E> extends JComponent implements ListCellRenderer<E> {

    private final FListBox<E> box;

    private transient Object value;
    private double selProg;
    private double hoverProg;

    public FListCellRenderer(FListBox<E> box) {
        this.box = box;
        setOpaque(false);
    }

    @Override
    public java.awt.Component getListCellRendererComponent(
            JList<? extends E> list, E value, int index,
            boolean isSelected, boolean cellHasFocus) {
        this.value     = value;
        this.selProg   = box.selectionProgressFor(index);
        this.hoverProg = box.hoverProgressFor(index);
        setFont(box.getFont());
        setComponentOrientation(list.getComponentOrientation());
        setEnabled(list.isEnabled());
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            FListVariant var = box.getVariant();

            float x  = var.hMargin;
            float y  = var.vMargin;
            float rw = w - 2f * var.hMargin;
            float rh = h - 2f * var.vMargin;
            if (rw <= 1 || rh <= 1) { paintText(g2, w, h, 0f); g2.dispose(); return; }

            int arc = var.pill ? Math.round(rh) : box.getArc();
            RoundRectangle2D shape = new RoundRectangle2D.Float(x, y, rw - 1f, rh - 1f, arc, arc);

            float sp = (float) clamp(selProg, 0, 1);
            float hp = (float) clamp(hoverProg, 0, 1);

            // Hover-Glas (unter der Selektion, daher mit (1-sp) gedämpft)
            if (hp > 0.01f && sp < 0.99f) {
                paintHover(g2, shape, x, y, rw, rh, hp * (1f - sp));
            }
            // Selektion
            if (sp > 0.01f) {
                paintSelection(g2, shape, x, y, rw, rh, sp);
            } else if (var.separators) {
                g2.setColor(FColors.withAlpha(box.getRimColor(), 28));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine((int) x + 6, h - 1, (int) (x + rw) - 6, h - 1);
            }

            paintText(g2, w, h, sp);
        } finally {
            g2.dispose();
        }
    }

    private void paintHover(Graphics2D g2, Shape shape, float x, float y,
                            float rw, float rh, float hp) {
        Shape oldClip = g2.getClip();
        g2.clip(shape);
        int a = (int) (box.getHoverFillAlpha() * hp);
        g2.setColor(FColors.withAlpha(box.getPrimaryColor(), a));
        g2.fill(shape);
        // dezenter Glanz oben
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                x, y, FColors.withAlpha(box.getGlassHighlightColor(),
                        (int) (box.getGlassHighlightColor().getAlpha() * 0.4f * hp)),
                x, y + rh * 0.6f, FColors.withAlpha(box.getGlassHighlightColor(), 0)));
        g2.fill(shape);
        g2.setPaint(op);
        g2.setClip(oldClip);

        g2.setStroke(new BasicStroke(box.getRimStroke()));
        g2.setColor(FColors.withAlpha(box.getRimColor(),
                (int) (box.getRimColor().getAlpha() * 0.45f * hp)));
        g2.draw(shape);
    }

    private void paintSelection(Graphics2D g2, RoundRectangle2D shape, float x, float y,
                                float rw, float rh, float sp) {
        FSelectionStyle st = box.getSelectionStyle();
        Shape oldClip = g2.getClip();
        g2.clip(shape);

        // 1 · Füllung (Türkis→Weinrot)
        int fillA = (st == FSelectionStyle.BAR)
                ? (int) (box.getSelectionFillAlpha() * 0.35f * sp)
                : (int) (box.getSelectionFillAlpha() * sp);
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                0, y, FColors.withAlpha(box.getPrimaryColor(), fillA),
                0, y + rh, FColors.withAlpha(box.getAccentColor(), fillA)));
        g2.fill(shape);

        // 2 · Glasfüllung
        g2.setColor(FColors.withAlpha(box.getGlassBodyColor(),
                (int) (box.getGlassBodyColor().getAlpha() * sp)));
        g2.fill(shape);

        // 3 · Glanzstreifen links
        int stripeW = Math.max(4, (int) (rw * 0.18f));
        g2.setPaint(new GradientPaint(
                x, 0, FColors.withAlpha(box.getGlassHighlightColor(),
                        (int) (box.getGlassHighlightColor().getAlpha() * sp)),
                x + stripeW, 0, FColors.withAlpha(box.getGlassHighlightColor(), 0)));
        g2.fillRect((int) x, (int) y, stripeW, (int) rh);
        g2.setPaint(op);
        g2.setClip(oldClip);

        // 4 · Akzent-Balken links
        float barW = box.getAccentBarWidth();
        RoundRectangle2D bar = new RoundRectangle2D.Float(x + 2f, y + 2f, barW, rh - 4f, barW, barW);
        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clampF(sp)));
        g2.setPaint(new GradientPaint(0, y, box.getAccentColor(), 0, y + rh, box.getPrimaryColor()));
        g2.fill(bar);
        g2.setComposite(oc);

        // 5 · GLOW: weicher innerer Glanz am Rand (geclippt, kein Bleed in Nachbarzeilen)
        if (st == FSelectionStyle.GLOW) {
            Shape c2 = g2.getClip();
            g2.clip(shape);
            for (int i = 1; i <= 3; i++) {
                g2.setStroke(new BasicStroke(box.getRimStroke() + i * 2.2f));
                g2.setColor(FColors.withAlpha(box.getGlowColor(), (int) ((46 - i * 12) * sp)));
                g2.draw(shape);
            }
            g2.setClip(c2);
        }

        // 6 · Rim
        g2.setStroke(new BasicStroke(box.getRimStroke()));
        g2.setColor(FColors.withAlpha(box.getRimColor(),
                (int) (box.getRimColor().getAlpha() * sp)));
        g2.draw(shape);
    }

    private void paintText(Graphics2D g2, int w, int h, float sp) {
        Font f = getFont();
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();

        int leftInset = box.getVariant().hMargin + Math.round(box.getAccentBarWidth()) + 12;
        int ty = (h - fm.getHeight()) / 2 + fm.getAscent();

        // Icon-Unterstützung (falls Wert ein Icon ist)
        int tx = leftInset;
        if (value instanceof Icon) {
            Icon ic = (Icon) value;
            int iy = (h - ic.getIconHeight()) / 2;
            ic.paintIcon(this, g2, tx, iy);
            return;
        }

        Color base = isEnabled() ? box.getTextColor() : box.getMutedColor();
        Color sel  = FColors.lighten(box.getTextColor(), 0.16f);
        Color tc   = FColors.blend(base, sel, sp);
        g2.setColor(tc);

        String text = box.textFor(asElement(value));
        // Ellipsis bei Überlänge
        int maxW = w - leftInset - 10;
        text = clip(text, fm, maxW);
        g2.drawString(text, tx, ty);
    }

    @SuppressWarnings("unchecked")
    private E asElement(Object o) { return (E) o; }

    private static String clip(String s, FontMetrics fm, int maxW) {
        if (s == null) return "";
        if (fm.stringWidth(s) <= maxW || maxW <= 0) return s;
        String ell = "…";
        int ew = fm.stringWidth(ell);
        StringBuilder sb = new StringBuilder();
        int wsum = 0;
        for (int i = 0; i < s.length(); i++) {
            int cw = fm.charWidth(s.charAt(i));
            if (wsum + cw + ew > maxW) break;
            sb.append(s.charAt(i));
            wsum += cw;
        }
        return sb.append(ell).toString();
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static float clampF(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
