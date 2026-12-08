package com.dan.fcolorchooser;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.ficons.FIconPaint;

/**
 * FColorChooser — ein animierter Palette-Farbwähler im "ReagenzglasBar"-Stil
 * (Labor-Dark-Look), identisch mit dem Mal-Stack von {@code FLabel}/{@code FButton}.
 *
 * <p>Aufbau:</p>
 * <ul>
 *   <li><b>Swatch-Grid</b>: Farbfelder aus {@link FColorChooserModel},
 *       Spaltenzahl konfigurierbar, Form über {@link FSwatchShape}.</li>
 *   <li><b>Hover</b>: Glas-Overlay (Rim + Shine aus {@code FIconPaint}) und
 *       sanftes Anheben des Swatches, weich geeased.</li>
 *   <li><b>Selection</b>: animierter Glasring mit gemaltem Haken-Glyph,
 *       Haken-Farbe automatisch nach Luminanz des Swatches.</li>
 *   <li><b>Ripple</b>: Welle vom Klickpunkt, auf das Swatch geclippt.</li>
 *   <li><b>Preview-Leiste</b>: unten, zeigt gewählte Farbe + Hex-Wert
 *       ({@code FColors.toHex}); abschaltbar.</li>
 *   <li><b>FTheme-Live-Binding</b>: {@code setThemeBound(true)} verdrahtet die
 *       Komponente mit dem {@code FTheme}-Singleton aus {@code com.dan.fstyle}
 *       über dessen {@code ThemeListener}; Listener wird in
 *       {@code removeNotify()} sauber gelöst (kein Leak).</li>
 * </ul>
 *
 * <p>Voll JavaBean-konform (NetBeans-Palette-tauglich).</p>
 *
 * @author com.dan
 */
public class FColorChooser extends JPanel {

    // ---- ReagenzglasBar-Farbidentität (öffentlich für Palette/JAR-Zugriff) ----
    public Color liquidColorTop    = FIconPaint.TURQUOISE;
    public Color liquidColorBottom = FIconPaint.WINE_RED;
    public Color glassRim          = FIconPaint.GLASS_RIM;
    public Color glassBody         = FIconPaint.GLASS_BODY;
    public Color glassHighlight    = FIconPaint.HIGHLIGHT;
    public Color shadowColor       = new Color(0, 0, 0, 70);
    public Color rippleColor       = new Color(200, 240, 255, 200);
    public Color previewTextColor  = new Color(0xCF, 0xE9, 0xF2);

    // ---- Verhalten ----
    public boolean hoverEnabled   = true;
    public boolean rippleEnabled  = true;
    public boolean animated       = true;
    public boolean previewVisible = true;

    // ---- Geometrie ----
    public int   columns        = 6;
    public int   swatchSize     = 34;
    public int   swatchGap      = 8;
    public int   swatchArc      = 10;
    public int   padX           = 10;
    public int   padY           = 10;
    public int   previewHeight  = 40;
    public int   previewGap     = 10;
    public float rimStrokeWidth = 1.6f;

    // ---- Form ----
    private FSwatchShape swatchShape = FSwatchShape.ROUNDED;

    // ---- Animations-Tuning ----
    public double hoverEaseIn   = 0.20;
    public double hoverEaseOut  = 0.14;
    public double selectEase    = 0.22;
    public double rippleSpeed   = 0.14;
    public double rippleFade    = 0.045;
    /** Anhebung des Swatches beim Hover in px. */
    public int    hoverLift     = 2;

    // ---- Model ----
    private FColorChooserModel model;
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent e) {
            if ("colors".equals(e.getPropertyName())) {
                revalidate();
                repaint();
            } else if ("selectedColor".equals(e.getPropertyName())) {
                selectProgress = 0.0;   // Ring wächst neu ein
                ensureRunning();
                // Auswahl als eigenes Bean-Event nach außen spiegeln
                firePropertyChange("selectedColor", e.getOldValue(), e.getNewValue());
            }
        }
    };

    // ---- Theme-Binding ----
    private boolean themeBound = false;
    private FTheme.ThemeListener themeListener = null;

    // ---- interner Zustand ----
    private int    hoverIndex     = -1;
    private double hoverProgress  = 0.0;
    private double selectProgress = 1.0;
    private final List<Ripple> ripples = new ArrayList<Ripple>();

    private final Timer effectTimer = new Timer(16, e -> tick());

    // ============================================================= Konstruktoren

    public FColorChooser() {
        this(new DefaultFColorChooserModel());
    }

    public FColorChooser(FColorChooserModel model) {
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(new Font("Segoe UI", Font.BOLD, 13));
        setBorder(new EmptyBorder(padY, padX, padY, padX));
        setModel(model);

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                if (!hoverEnabled) return;
                int idx = swatchAt(e.getX(), e.getY());
                if (idx != hoverIndex) {
                    hoverIndex = idx;
                    hoverProgress = 0.0;   // Glas blendet pro Swatch neu ein
                }
                ensureRunning();
            }
            @Override public void mouseExited(MouseEvent e) {
                hoverIndex = -1;
                ensureRunning();
            }
            @Override public void mousePressed(MouseEvent e) {
                if (!isEnabled()) return;
                int idx = swatchAt(e.getX(), e.getY());
                if (idx < 0) return;
                if (rippleEnabled) spawnRipple(idx, e.getX(), e.getY());
                if (FColorChooser.this.model != null) {
                    FColorChooser.this.model.setSelectedIndex(idx);
                }
                ensureRunning();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    // ============================================================= Animations-Loop

    private void ensureRunning() {
        if (!effectTimer.isRunning()) effectTimer.start();
    }

    private void tick() {
        boolean busy = false;

        // Hover-Easing
        double htarget = (hoverIndex >= 0) ? 1.0 : 0.0;
        double hease   = (hoverIndex >= 0) ? hoverEaseIn : hoverEaseOut;
        double hdiff   = htarget - hoverProgress;
        if (Math.abs(hdiff) > 0.004) {
            hoverProgress += hdiff * hease;
            busy = true;
        } else {
            hoverProgress = htarget;
        }

        // Selection-Ring wächst ein
        if (selectProgress < 1.0) {
            selectProgress += (1.0 - selectProgress) * selectEase;
            if (1.0 - selectProgress < 0.004) selectProgress = 1.0;
            busy = true;
        }

        // Ripples
        if (!ripples.isEmpty()) {
            for (Iterator<Ripple> it = ripples.iterator(); it.hasNext();) {
                Ripple r = it.next();
                r.radius += (r.maxRadius - r.radius) * rippleSpeed;
                r.alpha  -= (float) rippleFade;
                if (r.alpha <= 0f) it.remove();
            }
            busy = true;
        }

        repaint();
        if (!busy) effectTimer.stop();
    }

    private void spawnRipple(int swatchIndex, int mx, int my) {
        Rectangle2D b = swatchBounds(swatchIndex);
        if (b == null) return;
        Ripple r = new Ripple();
        r.swatchIndex = swatchIndex;
        r.x = mx;
        r.y = my;
        r.radius = (float) (Math.min(b.getWidth(), b.getHeight()) * 0.15);
        r.maxRadius = (float) Math.hypot(b.getWidth(), b.getHeight());
        r.alpha = 1.0f;
        ripples.add(r);
    }

    // ============================================================= Layout-Mathe

    private int rowCount() {
        int n = (model == null) ? 0 : model.getColorCount();
        return (n + columns - 1) / Math.max(1, columns);
    }

    /** Pixel-Bounds des Swatches {@code index} oder {@code null}. */
    private Rectangle2D swatchBounds(int index) {
        if (model == null || index < 0 || index >= model.getColorCount()) return null;
        int col = index % columns;
        int row = index / columns;
        int x = padX + col * (swatchSize + swatchGap);
        int y = padY + row * (swatchSize + swatchGap);
        return new Rectangle2D.Float(x, y, swatchSize, swatchSize);
    }

    /** Trefferprüfung: Swatch-Index unter (px,py) oder -1. Gaps zählen nicht. */
    private int swatchAt(int px, int py) {
        if (model == null) return -1;
        int cell = swatchSize + swatchGap;
        int cx = px - padX;
        int cy = py - padY;
        if (cx < 0 || cy < 0) return -1;
        int col = cx / cell;
        int row = cy / cell;
        if (col >= columns) return -1;
        if (cx % cell >= swatchSize || cy % cell >= swatchSize) return -1;
        int idx = row * columns + col;
        return (idx < model.getColorCount()) ? idx : -1;
    }

    private Shape swatchShapeFor(Rectangle2D b, float lift) {
        double x = b.getX(), y = b.getY() - lift, w = b.getWidth(), h = b.getHeight();
        switch (swatchShape) {
            case SQUARE: return new Rectangle2D.Double(x, y, w, h);
            case CIRCLE: return new Ellipse2D.Double(x, y, w, h);
            case ROUNDED:
            default:     return new RoundRectangle2D.Double(x, y, w, h, swatchArc, swatchArc);
        }
    }

    // ============================================================= Painting

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (model == null) return;

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            FIconPaint.hints(g2);   // AA + Stroke-Hints aus com.dan.ficons

            int n = model.getColorCount();
            int selIdx = model.getSelectedIndex();
            float hp = (float) clamp(hoverProgress, 0.0, 1.0);
            float sp = (float) clamp(selectProgress, 0.0, 1.0);

            for (int i = 0; i < n; i++) {
                Rectangle2D b = swatchBounds(i);
                boolean hov = (i == hoverIndex);
                float lift = hov ? hp * hoverLift : 0f;
                Shape shape = swatchShapeFor(b, lift);

                // 1 · Schatten unter angehobenem Swatch
                if (hov && hp > 0.01f) drawShadow(g2, b, lift, hp);

                // 2 · Farbfläche
                g2.setColor(model.getColor(i));
                g2.fill(shape);

                // 3 · dünne Glasfüllung darüber (immer, sehr subtil)
                g2.setColor(withAlpha(glassBody, glassBody.getAlpha() / 3));
                g2.fill(shape);

                // 4 · Ripples dieses Swatches — geclippt
                drawRipples(g2, shape, i);

                // 5 · Hover: Shine + kräftiger Rim
                if (hov && hp > 0.01f) {
                    drawHoverGlass(g2, shape, b, lift, hp);
                }

                // 6 · Ruhe-Rim (dezent), Hover-Rim übernimmt sonst
                if (!hov) {
                    drawRim(g2, shape, 0.35f);
                }

                // 7 · Selection: Glasring + Haken
                if (i == selIdx) {
                    drawSelection(g2, shape, b, lift, sp, model.getColor(i));
                }
            }

            // 8 · Preview-Leiste unten
            if (previewVisible) drawPreview(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawShadow(Graphics2D g2, Rectangle2D b, float lift, float hp) {
        Composite oc = g2.getComposite();
        for (int i = 1; i <= 3; i++) {
            float a = (0.05f + i * 0.02f) * hp;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clampF(a)));
            g2.setColor(shadowColor);
            g2.fill(new RoundRectangle2D.Double(
                    b.getX() + i * 0.6, b.getY() - lift + i + 1,
                    b.getWidth(), b.getHeight(), swatchArc, swatchArc));
        }
        g2.setComposite(oc);
    }

    private void drawHoverGlass(Graphics2D g2, Shape shape, Rectangle2D b, float lift, float hp) {
        Shape oldClip = g2.getClip();
        g2.clip(shape);

        // Glas-Schleier (Türkis→Wein, sehr transparent) über der Farbe
        Paint op = g2.getPaint();
        int a = (int) (36 * hp);
        g2.setPaint(new GradientPaint(
                0, (float) (b.getY() - lift), withAlpha(liquidColorTop, a),
                0, (float) (b.getY() - lift + b.getHeight()), withAlpha(liquidColorBottom, a)));
        g2.fill(shape);
        g2.setPaint(op);

        // Shine-Streifen links (FIconPaint)
        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clampF(hp)));
        FIconPaint.shine(g2,
                (float) b.getX() + 2f, (float) (b.getY() - lift) + 2f,
                (float) b.getWidth() * 0.30f, (float) b.getHeight() - 4f);
        g2.setComposite(oc);
        g2.setClip(oldClip);

        // Rim voll sichtbar
        drawRim(g2, shape, hp);
    }

    private void drawRim(Graphics2D g2, Shape shape, float alphaScale) {
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.setColor(withAlpha(glassRim, (int) (glassRim.getAlpha() * clampF(alphaScale))));
        g2.draw(shape);
        g2.setStroke(os);
    }

    private void drawRipples(Graphics2D g2, Shape shape, int swatchIndex) {
        if (ripples.isEmpty()) return;
        Shape oldClip = g2.getClip();
        g2.clip(shape);
        Composite oc = g2.getComposite();
        for (Ripple r : ripples) {
            if (r.swatchIndex != swatchIndex) continue;
            float a = clampF(r.alpha * (rippleColor.getAlpha() / 255f));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(rippleColor);
            float d = r.radius * 2f;
            g2.fillOval((int) (r.x - r.radius), (int) (r.y - r.radius), (int) d, (int) d);
        }
        g2.setComposite(oc);
        g2.setClip(oldClip);
    }

    private void drawSelection(Graphics2D g2, Shape shape, Rectangle2D b,
                               float lift, float sp, Color swatchColor) {
        // Ring: wächst mit selectProgress ein
        Stroke os = g2.getStroke();
        float ringW = (rimStrokeWidth + 1.4f) * sp;
        g2.setStroke(new BasicStroke(Math.max(1f, ringW)));
        g2.setColor(withAlpha(glassRim, (int) (255 * (0.35f + 0.65f * sp))));
        g2.draw(shape);
        g2.setStroke(os);

        // Haken-Glyph, Farbe nach Luminanz des Swatches (dunkel auf hell u.u.)
        Color check = luminance(swatchColor) > 0.55 ? FIconPaint.INK : Color.WHITE;
        double cx = b.getCenterX();
        double cy = b.getCenterY() - lift;
        double s = b.getWidth() * 0.42 * sp;

        Path2D p = new Path2D.Double();
        p.moveTo(cx - s * 0.5, cy + s * 0.05);
        p.lineTo(cx - s * 0.12, cy + s * 0.42);
        p.lineTo(cx + s * 0.55, cy - s * 0.38);

        g2.setStroke(new BasicStroke(Math.max(1.6f, swatchSize * 0.09f),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(withAlpha(check, (int) (230 * sp)));
        g2.draw(p);
        g2.setStroke(os);
    }

    private void drawPreview(Graphics2D g2) {
        int w = getWidth();
        int gridH = padY + rowCount() * (swatchSize + swatchGap) - swatchGap;
        float x = padX;
        float y = gridH + previewGap;
        float pw = w - 2f * padX;
        float ph = previewHeight;

        RoundRectangle2D box = new RoundRectangle2D.Float(x, y, pw, ph, swatchArc, swatchArc);
        Color sel = (model != null) ? model.getSelectedColor() : null;

        // Fläche: gewählte Farbe oder Liquid-Gradient als Platzhalter
        Paint op = g2.getPaint();
        if (sel != null) {
            g2.setColor(sel);
            g2.fill(box);
        } else {
            g2.setPaint(new GradientPaint(x, y, withAlpha(liquidColorTop, 60),
                                          x, y + ph, withAlpha(liquidColorBottom, 60)));
            g2.fill(box);
        }
        g2.setPaint(op);

        // Glas darüber: Body + Shine + Rim
        g2.setColor(withAlpha(glassBody, glassBody.getAlpha() / 2));
        g2.fill(box);
        Shape oldClip = g2.getClip();
        g2.clip(box);
        FIconPaint.shine(g2, x + 3, y + 3, pw * 0.18f, ph - 6);
        g2.setClip(oldClip);
        drawRim(g2, box, 0.9f);

        // Hex-Text (FColors.toHex), Farbe nach Luminanz
        String text = (sel != null) ? FColors.toHex(sel) : "— keine Auswahl —";
        Color tc = (sel != null && luminance(sel) > 0.55) ? FIconPaint.INK : previewTextColor;
        g2.setFont(getFont());
        g2.setColor(tc);
        java.awt.FontMetrics fm = g2.getFontMetrics();
        float tx = x + (pw - fm.stringWidth(text)) / 2f;
        float ty = y + (ph + fm.getAscent() - fm.getDescent()) / 2f;
        g2.drawString(text, tx, ty);
    }

    // ============================================================= Größe

    @Override
    public Dimension getPreferredSize() {
        int rows = Math.max(1, rowCount());
        int w = 2 * padX + columns * swatchSize + (columns - 1) * swatchGap;
        int h = 2 * padY + rows * swatchSize + (rows - 1) * swatchGap;
        if (previewVisible) h += previewGap + previewHeight;
        return new Dimension(w + 4, h + 4);   // Luft für Rim/Schatten
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    // ============================================================= FTheme-Binding

    /**
     * Verbindet die Komponente live mit {@code FTheme.getInstance()}.
     * Glas-, Schatten-, Ripple- und Textfarben folgen dann jedem
     * Theme-/Preset-Wechsel automatisch.
     */
    public boolean isThemeBound() { return themeBound; }

    public void setThemeBound(boolean bound) {
        if (bound == themeBound) return;
        themeBound = bound;
        if (bound) attachTheme(); else detachTheme();
    }

    private void attachTheme() {
        if (themeListener != null) return;
        final FTheme theme = FTheme.getInstance();
        themeListener = new FTheme.ThemeListener() {
            @Override public void themeChanged(FTheme t) { applyTheme(t); }
        };
        theme.addThemeListener(themeListener);
        applyTheme(theme);
    }

    private void detachTheme() {
        if (themeListener == null) return;
        FTheme.getInstance().removeThemeListener(themeListener);
        themeListener = null;
    }

    /** Überträgt die relevanten FTheme-Farben auf diese Komponente. */
    public void applyTheme(FTheme t) {
        if (t == null) return;
        liquidColorTop    = t.getPrimary();
        liquidColorBottom = t.getAccent();
        glassRim          = t.getGlassRim();
        glassBody         = t.getGlassBody();
        glassHighlight    = t.getGlassHighlight();
        shadowColor       = t.getShadow();
        rippleColor       = t.getRipple();
        previewTextColor  = t.getText();
        Font f = t.getFont(FFontRole.LABEL);
        if (f != null) setFont(f);
        repaint();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (themeBound && themeListener == null) attachTheme();
    }

    @Override
    public void removeNotify() {
        detachTheme();              // kein Listener-Leak am Singleton
        effectTimer.stop();
        super.removeNotify();
    }

    // ============================================================= Model

    public FColorChooserModel getModel() { return model; }

    public void setModel(FColorChooserModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(modelListener);
        this.model = m;
        if (m != null) m.addPropertyChangeListener(modelListener);
        revalidate();
        repaint();
    }

    /** Bequemer Direktzugriff auf die aktuelle Auswahl. */
    public Color getSelectedColor() {
        return (model != null) ? model.getSelectedColor() : null;
    }

    public void setSelectedColor(Color c) {
        if (model != null) model.setSelectedColor(c);
    }

    // ============================================================= Helpers

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static float clampF(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static Color withAlpha(Color c, int a) {
        return FColors.withAlpha(c, a);
    }

    private static double luminance(Color c) {
        return (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
    }

    // ============================================================= Ripple

    static final class Ripple {
        int swatchIndex;
        float x, y, radius, maxRadius, alpha;
    }

    // ============================================================= JavaBean API

    public FSwatchShape getSwatchShape() { return swatchShape; }
    public void setSwatchShape(FSwatchShape s) {
        if (s == null) return;
        this.swatchShape = s;
        repaint();
    }

    public Color getLiquidColorTop() { return liquidColorTop; }
    public void setLiquidColorTop(Color c) { this.liquidColorTop = c; repaint(); }

    public Color getLiquidColorBottom() { return liquidColorBottom; }
    public void setLiquidColorBottom(Color c) { this.liquidColorBottom = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { this.glassBody = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public Color getRippleColor() { return rippleColor; }
    public void setRippleColor(Color c) { this.rippleColor = c; repaint(); }

    public Color getPreviewTextColor() { return previewTextColor; }
    public void setPreviewTextColor(Color c) { this.previewTextColor = c; repaint(); }

    public boolean isHoverEnabled() { return hoverEnabled; }
    public void setHoverEnabled(boolean b) { this.hoverEnabled = b; if (!b) hoverIndex = -1; repaint(); }

    public boolean isRippleEnabled() { return rippleEnabled; }
    public void setRippleEnabled(boolean b) { this.rippleEnabled = b; }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { this.animated = b; }

    public boolean isPreviewVisible() { return previewVisible; }
    public void setPreviewVisible(boolean b) { this.previewVisible = b; revalidate(); repaint(); }

    public int getColumns() { return columns; }
    public void setColumns(int v) { this.columns = Math.max(1, v); revalidate(); repaint(); }

    public int getSwatchSize() { return swatchSize; }
    public void setSwatchSize(int v) { this.swatchSize = Math.max(12, v); revalidate(); repaint(); }

    public int getSwatchGap() { return swatchGap; }
    public void setSwatchGap(int v) { this.swatchGap = Math.max(0, v); revalidate(); repaint(); }

    public int getSwatchArc() { return swatchArc; }
    public void setSwatchArc(int v) { this.swatchArc = Math.max(0, v); repaint(); }

    public int getPadX() { return padX; }
    public void setPadX(int v) { this.padX = Math.max(0, v); setBorder(new EmptyBorder(padY, padX, padY, padX)); revalidate(); repaint(); }

    public int getPadY() { return padY; }
    public void setPadY(int v) { this.padY = Math.max(0, v); setBorder(new EmptyBorder(padY, padX, padY, padX)); revalidate(); repaint(); }

    public int getPreviewHeight() { return previewHeight; }
    public void setPreviewHeight(int v) { this.previewHeight = Math.max(16, v); revalidate(); repaint(); }

    public int getPreviewGap() { return previewGap; }
    public void setPreviewGap(int v) { this.previewGap = Math.max(0, v); revalidate(); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = Math.max(0.5f, v); repaint(); }

    public int getHoverLift() { return hoverLift; }
    public void setHoverLift(int v) { this.hoverLift = Math.max(0, v); repaint(); }

    public double getHoverEaseIn() { return hoverEaseIn; }
    public void setHoverEaseIn(double v) { this.hoverEaseIn = clamp(v, 0.02, 1.0); }

    public double getHoverEaseOut() { return hoverEaseOut; }
    public void setHoverEaseOut(double v) { this.hoverEaseOut = clamp(v, 0.02, 1.0); }

    public double getSelectEase() { return selectEase; }
    public void setSelectEase(double v) { this.selectEase = clamp(v, 0.02, 1.0); }

    public double getRippleSpeed() { return rippleSpeed; }
    public void setRippleSpeed(double v) { this.rippleSpeed = clamp(v, 0.02, 0.5); }

    public double getRippleFade() { return rippleFade; }
    public void setRippleFade(double v) { this.rippleFade = clamp(v, 0.005, 0.2); }
}
