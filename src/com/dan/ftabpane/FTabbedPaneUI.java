package com.dan.ftabpane;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.AlphaComposite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/**
 * UI-Delegate für {@link FTabPane}. Malt Tabs, Hover-Glas, Ripple, den
 * gleitenden Aktiv-Unterstrich, das Schließen-Kreuz, den Inhalts-Rahmen und
 * den Content-Fade-Schleier im "ReagenzglasBar"-Stil.
 *
 * @author com.dan
 */
public class FTabbedPaneUI extends BasicTabbedPaneUI {

    public static ComponentUI createUI(JComponent c) {
        return new FTabbedPaneUI();
    }

    private FTabPane pane() {
        return (FTabPane) tabPane;
    }

    private static int safe(int v, int fallback) {
        return v <= 0 ? fallback : v;
    }

    // ---------------------------------------------------------- Geometrie

    @Override
    protected void installDefaults() {
        super.installDefaults();
        tabAreaInsets = new Insets(6, 8, 4, 8);
        contentBorderInsets = new Insets(0, 0, 0, 0);
        selectedTabPadInsets = new Insets(0, 0, 0, 0);
        tabInsets = new Insets(0, 16, 0, 16);
    }

    @Override
    protected Insets getTabInsets(int tabPlacement, int tabIndex) {
        FTabPane p = pane();
        int padX = safe(p.padX, 16);
        int left = padX;
        int right = padX;
        if (p.isCloseableAt(tabIndex)) {
            right += safe(p.closeButtonSize, 14) + 8;
        }
        return new Insets(4, left, 4, right);
    }

    @Override
    protected int calculateTabHeight(int tabPlacement, int tabIndex, int fontHeight) {
        FTabPane p = pane();
        return Math.max(safe(p.tabHeight, 38), fontHeight + 10);
    }

    // ---------------------------------------------------------- Tab-Hintergrund

    @Override
    protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                                      int x, int y, int w, int h, boolean isSelected) {
        FTabPane p = pane();
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int arc = safe(p.arc, 14);
            float inset = Math.max(1f, p.rimStrokeWidth);
            RoundRectangle2D shape = new RoundRectangle2D.Float(
                    x + inset, y + inset, w - 2 * inset, h - 2 * inset, arc, arc);

            float hp = 0f;
            if (p.hoverProgress != null && tabIndex < p.hoverProgress.length) {
                hp = (float) FTabPane.clamp(p.hoverProgress[tabIndex], 0, 1);
            }
            float fill = Math.max(isSelected ? 1f : 0f, p.hoverEnabled ? hp : 0f);

            // Schatten bei aktivem/gehovertem Tab
            if (fill > 0.01f && p.tabStyle == FTabStyle.FILL) {
                drawShadow(g2, p, x, y, w, h, inset, arc, fill);
            }

            switch (p.tabStyle) {
                case FILL:
                    if (fill > 0.01f) {
                        drawGlassFill(g2, p, shape, y, h, inset, fill);
                        drawHighlight(g2, p, shape, x, y, w, h, fill);
                    }
                    break;
                case OUTLINE:
                    if (fill > 0.01f) {
                        g2.setColor(FTabPane.withAlpha(p.glassBody,
                                (int) (p.glassBody.getAlpha() * fill)));
                        g2.fill(shape);
                    }
                    break;
                case GLOW:
                    if (fill > 0.01f) {
                        drawGlow(g2, p, x, y, w, h, arc, fill);
                    }
                    break;
                default:
                    break;
            }

            // Ripples — auf diesen Tab geclippt
            drawRipples(g2, p, tabIndex, shape);

            // Rim
            if (fill > 0.01f && p.tabStyle != FTabStyle.GLOW) {
                drawRim(g2, p, shape, fill);
            }
        } finally {
            g2.dispose();
        }
    }

    @Override
    protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                                  int x, int y, int w, int h, boolean isSelected) {
        // Rim wird in paintTabBackground gezogen — hier bewusst nichts.
    }

    private void drawShadow(Graphics2D g2, FTabPane p, int x, int y, int w, int h,
                            float inset, int arc, float a) {
        Composite oc = g2.getComposite();
        for (int i = 1; i <= 3; i++) {
            float al = (0.05f + i * 0.02f) * a;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, FTabPane.clampF(al)));
            g2.setColor(p.shadowColor);
            g2.fill(new RoundRectangle2D.Float(
                    x + inset, y + inset + i, w - 2 * inset, h - 2 * inset, arc, arc));
        }
        g2.setComposite(oc);
    }

    private void drawGlassFill(Graphics2D g2, FTabPane p, Shape shape, int y, int h,
                               float inset, float a) {
        Shape old = g2.getClip();
        g2.clip(shape);
        int alpha = (int) FTabPane.clamp(p.bgAlpha * a, 0, 255);
        Color top = FTabPane.withAlpha(p.liquidColorTop, alpha);
        Color bot = FTabPane.withAlpha(p.liquidColorBottom, alpha);
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(0, y + inset, top, 0, y + h - inset, bot));
        g2.fill(shape);
        g2.setColor(FTabPane.withAlpha(p.glassBody, (int) (p.glassBody.getAlpha() * a)));
        g2.fill(shape);
        g2.setPaint(op);
        g2.setClip(old);
    }

    private void drawHighlight(Graphics2D g2, FTabPane p, Shape shape,
                               int x, int y, int w, int h, float a) {
        Shape old = g2.getClip();
        g2.clip(shape);
        int stripeW = Math.max(4, (int) (w * 0.20));
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                x, 0, FTabPane.withAlpha(p.glassHighlight, (int) (p.glassHighlight.getAlpha() * a)),
                x + stripeW, 0, FTabPane.withAlpha(p.glassHighlight, 0)));
        g2.fillRect(x, y, stripeW, h);
        g2.setPaint(op);
        g2.setClip(old);
    }

    private void drawGlow(Graphics2D g2, FTabPane p, int x, int y, int w, int h,
                          int arc, float a) {
        Composite oc = g2.getComposite();
        for (int i = 3; i >= 1; i--) {
            float al = 0.10f * a / i;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, FTabPane.clampF(al)));
            g2.setColor(p.liquidColorTop);
            int gw = i * 3;
            g2.fill(new RoundRectangle2D.Float(
                    x + 4 - gw, y + 4 - gw, w - 8 + 2 * gw, h - 8 + 2 * gw, arc + gw, arc + gw));
        }
        g2.setComposite(oc);
    }

    private void drawRim(Graphics2D g2, FTabPane p, Shape shape, float a) {
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(p.rimStrokeWidth));
        g2.setColor(FTabPane.withAlpha(p.glassRim, (int) (p.glassRim.getAlpha() * a)));
        g2.draw(shape);
        g2.setStroke(os);
    }

    private void drawRipples(Graphics2D g2, FTabPane p, int tabIndex, Shape shape) {
        if (p.ripples.isEmpty()) return;
        Shape old = g2.getClip();
        g2.clip(shape);
        Composite oc = g2.getComposite();
        for (FTabPane.Ripple r : p.ripples) {
            if (r.tab != tabIndex) continue;
            float al = FTabPane.clampF(r.alpha * (p.rippleColor.getAlpha() / 255f));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, al));
            g2.setColor(p.rippleColor);
            float d = r.radius * 2f;
            g2.fillOval((int) (r.x - r.radius), (int) (r.y - r.radius), (int) d, (int) d);
        }
        g2.setComposite(oc);
        g2.setClip(old);
    }

    // ---------------------------------------------------------- Text & Close

    @Override
    protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                             int tabIndex, String title, Rectangle textRect, boolean isSelected) {
        FTabPane p = pane();
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(font);

            float hp = 0f;
            if (p.hoverProgress != null && tabIndex < p.hoverProgress.length) {
                hp = (float) FTabPane.clamp(p.hoverProgress[tabIndex], 0, 1);
            }
            Color c;
            if (isSelected) {
                c = p.selectedTextColor;
            } else {
                c = blend(p.tabTextColor, p.hoverTextColor, p.hoverEnabled ? hp : 0f);
            }
            g2.setColor(c);
            int tx = textRect.x;
            int ty = textRect.y + metrics.getAscent();
            g2.drawString(title, tx, ty);
        } finally {
            g2.dispose();
        }
    }

    @Override
    protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects,
                                       int tabIndex, Rectangle iconRect, Rectangle textRect,
                                       boolean isSelected) {
        // Eigener Unterstrich ersetzt den Fokus-Rahmen.
    }

    @Override
    protected void paintTab(Graphics g, int tabPlacement, Rectangle[] rects, int tabIndex,
                            Rectangle iconRect, Rectangle textRect) {
        super.paintTab(g, tabPlacement, rects, tabIndex, iconRect, textRect);
        FTabPane p = pane();
        if (!p.isCloseableAt(tabIndex)) return;

        Rectangle cb = p.closeBounds(tabIndex);
        if (cb == null) return;

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean hot = (p.hoverCloseTab == tabIndex);
            if (hot) {
                g2.setColor(FTabPane.withAlpha(p.liquidColorBottom, 200));
                g2.fillOval(cb.x, cb.y, cb.width, cb.height);
            }
            g2.setColor(hot ? Color.WHITE : FTabPane.withAlpha(p.tabTextColor, 200));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int pad = Math.max(3, cb.width / 4);
            int x1 = cb.x + pad, y1 = cb.y + pad;
            int x2 = cb.x + cb.width - pad, y2 = cb.y + cb.height - pad;
            g2.drawLine(x1, y1, x2, y2);
            g2.drawLine(x1, y2, x2, y1);
        } finally {
            g2.dispose();
        }
    }

    // ---------------------------------------------------------- Content-Rahmen

    @Override
    protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
        FTabPane p = pane();
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = tabPane.getWidth();
            int h = tabPane.getHeight();
            int top = tabAreaTop();
            int arc = safe(p.arc, 14);

            RoundRectangle2D content = new RoundRectangle2D.Float(
                    1, top, w - 2, h - top - 1, arc, arc);

            // dezenter Glasrand um den Inhalt
            g2.setColor(FTabPane.withAlpha(p.glassRim, 90));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(content);

            // Aktiv-Unterstrich (gleitend)
            if (selectedIndex >= 0 && p.underlineHeight > 0 && p.underlineInit) {
                Shape oldClip = g2.getClip();
                int ux = (int) Math.round(p.underlineX);
                int uw = (int) Math.round(p.underlineW);
                int uy = top - p.underlineHeight;
                float wob = 0f;
                if (p.animated) wob = (float) Math.sin(p.waveOffset) * 1.2f;
                RoundRectangle2D bar = new RoundRectangle2D.Float(
                        ux, uy, Math.max(0, uw + wob), p.underlineHeight,
                        p.underlineHeight, p.underlineHeight);
                Paint op = g2.getPaint();
                g2.setPaint(new GradientPaint(ux, 0, p.liquidColorBottom,
                        ux + Math.max(1, uw), 0, p.liquidColorTop));
                g2.fill(bar);
                g2.setColor(new Color(255, 255, 255, 90));
                g2.fill(new RoundRectangle2D.Float(ux, uy, Math.max(0, uw + wob),
                        Math.max(1, p.underlineHeight / 2f),
                        p.underlineHeight, p.underlineHeight));
                g2.setPaint(op);
                g2.setClip(oldClip);
            }

            // Content-Fade-Schleier
            if (p.contentFade > 0.001) {
                Composite oc = g2.getComposite();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        FTabPane.clampF((float) p.contentFade * 0.6f)));
                g2.setColor(p.contentColor);
                g2.fill(new RoundRectangle2D.Float(2, top + 1, w - 4, h - top - 3, arc, arc));
                g2.setComposite(oc);
            }
        } finally {
            g2.dispose();
        }
    }

    /** Untere Kante der Tab-Leiste (für TOP-Placement). */
    private int tabAreaTop() {
        int run = Math.max(1, tabPane.getTabRunCount());
        int maxH = calculateMaxTabHeight(tabPane.getTabPlacement());
        return calculateTabAreaHeight(tabPane.getTabPlacement(), run, maxH);
    }

    // ---------------------------------------------------------- Utils

    private static Color blend(Color a, Color b, float t) {
        t = t < 0f ? 0f : (t > 1f ? 1f : t);
        return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t),
                (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }
}
