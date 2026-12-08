package com.dan.ftextarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * FScrollPane — eine eigene {@link JScrollPane}-Variante im ReagenzglasBar-Stil.
 *
 * <p>Sie zeichnet eine abgerundete Glas-Umrandung mit Schatten, hellblauem
 * Rand und weichem Hover/Focus-Glow (Türkis→Weinrot) und ersetzt die
 * Standard-Scrollbars durch schlanke, abgerundete Thumbs ohne Pfeil-Buttons.</p>
 *
 * <p>Wird ein {@link FTextArea} als View gesetzt, schaltet das ScrollPane dessen
 * eigenen Rahmen automatisch ab ({@code paintOwnFrame=false}), damit nur ein
 * einziger Glas-Rahmen sichtbar ist. Der Glow reagiert dann auf den Fokus der
 * Textarea.</p>
 *
 * @author com.dan
 */
public class FScrollPane extends JScrollPane {

    // ---- Farben ----------------------------------------------------------
    public Color glassBody = new Color(180, 220, 255, 28);
    public Color glassRim = new Color(140, 200, 255, 150);
    public Color glassHighlight = new Color(255, 255, 255, 60);
    public Color shadowColor = new Color(0, 0, 0, 70);
    public Color glowTop = new Color(0x00, 0xB5, 0xAD);
    public Color glowBottom = new Color(0x8B, 0x00, 0x24);
    public Color thumbTop = new Color(0x00, 0xB5, 0xAD);
    public Color thumbBottom = new Color(0x8B, 0x00, 0x24);

    // ---- Geometrie -------------------------------------------------------
    public int arc = 16;
    public float rimStrokeWidth = 2.0f;
    public int scrollBarThickness = 10;
    public int thumbArc = 10;
    public int glowLayers = 6;
    public int glowMaxAlpha = 150;

    // ---- Animation -------------------------------------------------------
    public boolean animated = true;
    public double hoverEasing = 0.18;
    public double focusEasing = 0.22;

    /** Abstand des Glaskoerpers zum Komponentenrand (Platz fuer Schatten/Glow). */
    private static final int PAD = 4;

    private double hover, focusF;
    private boolean hoverTarget, focusTarget;
    private final Timer animTimer;

    public FScrollPane() {
        this(null);
    }

    public FScrollPane(JComponent view) {
        super(view);
        setOpaque(false);
        getViewport().setOpaque(false);
        updateContentBorder();
        setViewportBorder(null);
        setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_AS_NEEDED);
        setVerticalScrollBarPolicy(VERTICAL_SCROLLBAR_AS_NEEDED);

        styleBar(getVerticalScrollBar());
        styleBar(getHorizontalScrollBar());

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hoverTarget = true; kick(); }
            @Override public void mouseExited(MouseEvent e)  { hoverTarget = false; kick(); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { focusTarget = true; kick(); }
            @Override public void focusLost(FocusEvent e)   { focusTarget = false; kick(); }
        });

        animTimer = new Timer(16, e -> tick());
        // attachView() lief bereits ueber super(view) -> setViewportView().
    }

    /**
     * Haelt Viewport und Scrollbalken innerhalb des abgerundeten Glaskoerpers:
     * {@link #PAD} fuer den Koerper selbst plus ein Stueck, das von den Ecken
     * freihaelt. Sonst schiebt sich der rechteckige Viewport in die Rundungen.
     */
    private void updateContentBorder() {
        int inset = PAD + Math.max(3, Math.round(arc / 4f));
        setBorder(BorderFactory.createEmptyBorder(inset, inset, inset, inset));
    }

    private void styleBar(JScrollBar bar) {
        bar.setOpaque(false);
        bar.setUnitIncrement(16);
        bar.setUI(new FScrollBarUI());
        bar.setPreferredSize(new Dimension(scrollBarThickness, scrollBarThickness));
    }

    @Override
    public void setViewportView(java.awt.Component view) {
        super.setViewportView(view);
        attachView(view);
    }

    /** Zuletzt verbundene View — verhindert doppelt registrierte Listener. */
    private java.awt.Component attachedView;

    /** Wenn die View eine FTextArea ist, deren Eigenrahmen abschalten und
     *  Fokus-Reaktion durchreichen. */
    private void attachView(java.awt.Component view) {
        if (view == attachedView) return;
        attachedView = view;
        if (view instanceof FTextArea) {
            final FTextArea ta = (FTextArea) view;
            ta.setPaintOwnFrame(false);
            ta.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focusTarget = true; kick(); }
                @Override public void focusLost(FocusEvent e)   { focusTarget = false; kick(); }
            });
            ta.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hoverTarget = true; kick(); }
                @Override public void mouseExited(MouseEvent e)  { hoverTarget = false; kick(); }
            });
        }
    }

    // ---- Animation -------------------------------------------------------

    private void kick() {
        if (animated && !animTimer.isRunning()) {
            animTimer.start();
        } else if (!animated) {
            hover = hoverTarget ? 1.0 : 0.0;
            focusF = focusTarget ? 1.0 : 0.0;
            repaint();
        }
    }

    private void tick() {
        double ht = hoverTarget ? 1.0 : 0.0;
        double ft = focusTarget ? 1.0 : 0.0;
        hover += (ht - hover) * hoverEasing;
        focusF += (ft - focusF) * focusEasing;
        if (Math.abs(ht - hover) < 0.002) hover = ht;
        if (Math.abs(ft - focusF) < 0.002) focusF = ft;
        repaint();
        if (hover == ht && focusF == ft) animTimer.stop();
    }

    // ---- Painting (Glas-Rahmen hinter dem Inhalt) ------------------------

    /** Der abgerundete Glaskoerper, optional um {@code shrink} eingerueckt. */
    private RoundRectangle2D body(double shrink) {
        double rx = PAD + shrink, ry = PAD + shrink;
        double rw = getWidth() - 2 * (PAD + shrink);
        double rh = getHeight() - 2 * (PAD + shrink);
        if (rw < 1 || rh < 1) return null;
        return new RoundRectangle2D.Double(rx, ry, rw, rh,
                Math.max(0, arc - 2 * shrink), Math.max(0, arc - 2 * shrink));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D body = body(0);
            if (body == null) { super.paintComponent(g); return; }
            double rx = body.getX(), ry = body.getY();
            double rw = body.getWidth(), rh = body.getHeight();

            // Schatten
            for (int i = 1; i <= 4; i++) {
                int a = 14 + i * 10;
                g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(),
                        shadowColor.getBlue(), Math.min(255, a)));
                g2.fill(new RoundRectangle2D.Double(rx - i * 0.5, ry + i, rw + i, rh, arc, arc));
            }

            // Glow
            double glow = Math.max(hover, focusF);
            if (glow > 0.01) paintGlow(g2, rx, ry, rw, rh, glow);

            // Glasfüllung
            g2.setColor(glassBody);
            g2.fill(body);

            // linker Glanz
            Shape oldClip = g2.getClip();
            g2.clip(body);
            double stripeW = rw * 0.22;
            g2.setPaint(new GradientPaint((float) rx, 0, glassHighlight,
                    (float) (rx + stripeW), 0, new Color(255, 255, 255, 0)));
            g2.fill(new RoundRectangle2D.Double(rx, ry, stripeW + arc, rh, arc, arc));
            g2.setClip(oldClip);
        } finally {
            g2.dispose();
        }
        // Inhalt (Viewport, Scrollbars) darüber
        super.paintComponent(g);
    }

    /**
     * Haelt Viewport und Scrollbalken innerhalb des Glaskoerpers. Swing malt
     * Kinder nach {@code paintComponent}/{@code paintBorder} — ohne diesen Clip
     * legt sich die rechteckige View ueber die Rundungen und den Rand.
     */
    @Override
    protected void paintChildren(Graphics g) {
        RoundRectangle2D inner = body(rimStrokeWidth * 0.5);
        if (inner == null) {
            super.paintChildren(g);
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.clip(inner);
            super.paintChildren(g2);
        } finally {
            g2.dispose();
        }
    }

    /**
     * Zeichnet den Glas-Rand ganz zum Schluss — also ueber Viewport und
     * Scrollbalken statt darunter, wie es {@code paintBorder} tun wuerde.
     */
    @Override
    public void paint(Graphics g) {
        super.paint(g);
        RoundRectangle2D body = body(0);
        if (body == null) return;
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double glow = Math.max(hover, focusF);
            if (glow > 0.01) {
                g2.setPaint(new GradientPaint(0, (float) body.getY(),
                        FTextArea.blend(glassRim, glowTop, (float) glow),
                        0, (float) (body.getY() + body.getHeight()),
                        FTextArea.blend(glassRim, glowBottom, (float) (glow * 0.6))));
            } else {
                g2.setColor(glassRim);
            }
            g2.draw(body);
        } finally {
            g2.dispose();
        }
    }

    private void paintGlow(Graphics2D g2, double x, double y, double w, double h, double glow) {
        Stroke oldStroke = g2.getStroke();
        Paint grad = new GradientPaint(0, (float) y, glowTop, 0, (float) (y + h), glowBottom);
        for (int i = glowLayers; i >= 1; i--) {
            float spread = i * 2.2f;
            int alpha = (int) (glowMaxAlpha * glow * (1.0 - (double) i / (glowLayers + 1)));
            if (alpha <= 0) continue;
            Composite oldC = g2.getComposite();
            g2.setComposite(java.awt.AlphaComposite.getInstance(
                    java.awt.AlphaComposite.SRC_OVER, Math.min(1f, alpha / 255f)));
            g2.setPaint(grad);
            g2.setStroke(new BasicStroke(spread, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
            g2.setComposite(oldC);
        }
        g2.setStroke(oldStroke);
    }

    // ---- Custom ScrollBar UI --------------------------------------------

    /** Schlanke, abgerundete Scrollbar im Türkis→Weinrot-Verlauf,
     *  ohne Pfeil-Buttons, mit transparentem Track. */
    private class FScrollBarUI extends BasicScrollBarUI {

        @Override
        protected void configureScrollBarColors() {
            this.thumbColor = thumbTop;
            this.trackColor = new Color(0, 0, 0, 0);
        }

        @Override
        protected JButton createDecreaseButton(int orientation) { return zeroButton(); }

        @Override
        protected JButton createIncreaseButton(int orientation) { return zeroButton(); }

        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            b.setVisible(false);
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            // bewusst leer — transparenter Track
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int inset = 2;
                int x = r.x + inset;
                int y = r.y + inset;
                int w = r.width - inset * 2;
                int hgt = r.height - inset * 2;
                if (w <= 0 || hgt <= 0) return;

                boolean vertical = scrollbar.getOrientation() == JScrollBar.VERTICAL;
                Paint p = vertical
                        ? new GradientPaint(0, y, thumbTop, 0, y + hgt, thumbBottom)
                        : new GradientPaint(x, 0, thumbTop, x + w, 0, thumbBottom);

                boolean active = isThumbRollover() || isDragging;
                Composite oldC = g2.getComposite();
                g2.setComposite(java.awt.AlphaComposite.getInstance(
                        java.awt.AlphaComposite.SRC_OVER, active ? 1f : 0.78f));
                g2.setPaint(p);
                g2.fillRoundRect(x, y, w, hgt, thumbArc, thumbArc);

                // dezenter heller Rand
                g2.setComposite(oldC);
                g2.setColor(new Color(255, 255, 255, active ? 90 : 55));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(x, y, w - 1, hgt - 1, thumbArc, thumbArc);
            } finally {
                g2.dispose();
            }
        }
    }

    // ---- JavaBean Properties --------------------------------------------

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { this.glassBody = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public Color getGlowTop() { return glowTop; }
    public void setGlowTop(Color c) { this.glowTop = c; repaint(); }

    public Color getGlowBottom() { return glowBottom; }
    public void setGlowBottom(Color c) { this.glowBottom = c; repaint(); }

    public Color getThumbTop() { return thumbTop; }
    public void setThumbTop(Color c) { this.thumbTop = c; repaint(); }

    public Color getThumbBottom() { return thumbBottom; }
    public void setThumbBottom(Color c) { this.thumbBottom = c; repaint(); }

    public int getArc() { return arc; }
    public void setArc(int a) {
        this.arc = Math.max(0, a);
        updateContentBorder();
        revalidate();
        repaint();
    }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float f) { this.rimStrokeWidth = Math.max(0.5f, f); repaint(); }

    public int getScrollBarThickness() { return scrollBarThickness; }
    public void setScrollBarThickness(int t) {
        this.scrollBarThickness = Math.max(6, Math.min(28, t));
        getVerticalScrollBar().setPreferredSize(new Dimension(scrollBarThickness, scrollBarThickness));
        getHorizontalScrollBar().setPreferredSize(new Dimension(scrollBarThickness, scrollBarThickness));
        revalidate();
        repaint();
    }

    public int getThumbArc() { return thumbArc; }
    public void setThumbArc(int a) { this.thumbArc = Math.max(0, a); repaint(); }

    public int getGlowLayers() { return glowLayers; }
    public void setGlowLayers(int n) { this.glowLayers = Math.max(1, Math.min(12, n)); repaint(); }

    public int getGlowMaxAlpha() { return glowMaxAlpha; }
    public void setGlowMaxAlpha(int a) { this.glowMaxAlpha = Math.max(0, Math.min(255, a)); repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (!b && animTimer.isRunning()) animTimer.stop();
    }

    public double getHoverEasing() { return hoverEasing; }
    public void setHoverEasing(double d) { this.hoverEasing = clamp(d); }

    public double getFocusEasing() { return focusEasing; }
    public void setFocusEasing(double d) { this.focusEasing = clamp(d); }

    private static double clamp(double d) {
        if (d < 0.02) return 0.02;
        if (d > 1.0) return 1.0;
        return d;
    }
}
