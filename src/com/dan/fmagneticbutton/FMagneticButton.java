package com.dan.fmagneticbutton;

import com.dan.fstyle.FGlowBuffer;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.List;

import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.Timer;

/**
 * FMagneticButton &mdash; eine Schaltfläche ohne feste Kontur.
 *
 * <p>Der Körper ist eine <b>Flüssighülle</b> ({@link FMagneticHull}): 32
 * Kontrollpunkte, jeder eine gedämpfte Feder, alle über eine
 * Oberflächenspannung gekoppelt. Der Cursor wirkt als Magnetfeld entlang der
 * Außennormalen &mdash; die Kapsel wölbt sich ihm entgegen und lehnt sich zu
 * ihm, das Label folgt parallaktisch versetzt. Beim Klick staucht sich der
 * Körper, ein Stoß läuft als Welle um die Kontur, und beim Loslassen löst sich
 * ein <b>Tropfen</b>, der im Bogen zurückfällt und per Metaball-Brücke sichtbar
 * wieder mit dem Körper verschmilzt.</p>
 *
 * <h3>Modi</h3>
 * <ul>
 *   <li>{@link FMagneticMode#ATTRACT} &mdash; die Hülle greift nach dem Cursor.</li>
 *   <li>{@link FMagneticMode#REPEL} &mdash; sie weicht ihm aus.</li>
 *   <li>{@link FMagneticMode#JELLY} &mdash; kein Feld, nur Klick-Wellen und Tropfen.</li>
 * </ul>
 *
 * <p>Erbt von {@link JButton}: {@code Action}-Anbindung, {@code ButtonModel},
 * Tastaturbedienung und Barrierefreiheit bleiben erhalten. Gemalt wird alles
 * selbst &mdash; {@code paintComponent} ruft bewusst kein {@code super}.</p>
 *
 * <p>Der Timer läuft nur, solange sich etwas bewegt: sobald die Hülle
 * eingeschwungen ist und kein Tropfen mehr fliegt, stoppt er von selbst.</p>
 *
 * <p>Voll JavaBean-konform (NetBeans-Palette-tauglich).</p>
 *
 * @author com.dan
 */
public class FMagneticButton extends JButton {

    // ============================================================== Farben

    public Color glassRim       = new Color(140, 200, 255, 175);
    public Color glassBody      = new Color(180, 220, 255, 40);
    public Color glassHighlight = new Color(255, 255, 255, 120);
    public Color shadowColor    = new Color(0, 0, 0, 85);

    public Color normalTextColor = new Color(0xCF, 0xE9, 0xF2);
    public Color hoverTextColor  = new Color(0xEA, 0xFB, 0xFF);
    public Color pressTextColor  = new Color(0xFF, 0xFF, 0xFF);

    /** Überschreibt {@code variant.halo}, wenn ungleich {@code null}. */
    private Color haloColor = null;

    // ============================================================== Geometrie

    private int arc = 999;          // Kapsel als Standardform
    private int padX = 24;
    private int padY = 11;
    /** Freiraum für die Verformung rund um die Ruhekontur. */
    private int deformMargin = 20;
    private float rimStrokeWidth = 1.7f;
    private int iconGap = 8;

    // ============================================================== Verhalten

    private FMagneticButtonVariant variant = FMagneticButtonVariant.PRIMARY;
    private FMagneticMode mode = FMagneticMode.ATTRACT;

    private boolean animated     = true;
    private boolean hoverEnabled = true;
    private boolean shineVisible = true;
    private boolean haloVisible  = true;
    private boolean dropEnabled  = true;

    /**
     * Stärke des Cursor-Feldes. Die erreichte Ausbeulung ergibt sich aus dem
     * Kräftegleichgewicht mit der Rückstellfeder, also grob
     * {@code magnetStrength / stiffness} Pixel (gedeckelt durch
     * {@link FMagneticHull#maxDeform}).
     */
    private double magnetStrength = 2.2;
    /** Reichweite des Cursor-Feldes in Pixeln. */
    private double magnetRadius = 70.0;
    /** Stauchung beim Drücken (0 = keine). */
    private double squashAmount = 0.55;
    /** Wucht der Klick-Welle. */
    private double clickImpulse = 3.2;
    /** Versatz des Labels zum Cursor (0..1). */
    private double parallax = 0.45;
    /** Straffung der Kontur-Tangenten. */
    private double smoothing = 1.0;
    /** Grundhelligkeit des Feldleuchtens. */
    private double glowIntensity = 0.85;

    /** Radius des abgelösten Tropfens in Pixeln. */
    private double dropRadius = 6.5;
    /** Anfangsgeschwindigkeit des Tropfens. */
    private double dropSpeed = 4.2;

    private float restAlpha  = -1f;
    private float hoverAlpha = -1f;
    private float pressAlpha = 130f;

    private double hoverEaseIn  = 0.18;
    private double hoverEaseOut = 0.12;
    private double pressEase    = 0.32;
    private double focusEase    = 0.20;

    // ============================================================== Icon

    private Icon fIcon = null;

    // ============================================================== Zustand

    private double hoverP = 0.0;
    private double pressP = 0.0;
    private double focusP = 0.0;

    private boolean prevPressed = false;
    private int mouseX = -1, mouseY = -1;
    private int pressX = -1, pressY = -1;

    private final FMagneticHull hull = new FMagneticHull();
    private final FGlowBuffer glow = new FGlowBuffer();
    private Timer timer;

    private int cacheW = -1, cacheH = -1, cacheArc = -1, cacheMargin = -1, cacheCount = -1;

    // ============================================================== Konstruktoren

    public FMagneticButton() {
        this("FMagneticButton");
    }

    public FMagneticButton(String text) {
        super(text);
        init();
    }

    public FMagneticButton(String text, FMagneticButtonVariant variant) {
        super(text);
        if (variant != null) this.variant = variant;
        init();
    }

    private void init() {
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setBorder(null);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setForeground(normalTextColor);
        setFont(new Font("Segoe UI", Font.BOLD, 13));

        timer = new Timer(16, e -> tick());

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY(); ensureRunning();
            }
            @Override public void mouseExited(MouseEvent e) {
                mouseX = -1; mouseY = -1; ensureRunning();
            }
            @Override public void mousePressed(MouseEvent e) {
                mouseX = pressX = e.getX();
                mouseY = pressY = e.getY();
                ensureRunning();
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY(); ensureRunning();
            }
            @Override public void mouseDragged(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY(); ensureRunning();
            }
        });
    }

    // ============================================================== Lebenszyklus

    @Override
    public void addNotify() {
        super.addNotify();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    // ============================================================== Animations-Loop

    /**
     * Ein Simulationsschritt. Paket-sichtbar, damit ein headless Smoke-Test die
     * Physik ohne laufenden Timer durchspielen kann.
     */
    void tick() {
        ButtonModel m = getModel();
        boolean enabled = isEnabled();
        boolean hov = enabled && hoverEnabled && (m.isRollover() || m.isArmed());
        boolean prs = enabled && m.isPressed() && m.isArmed();

        boolean busy = false;
        busy |= ease(HOVER, hov ? 1.0 : 0.0, hov ? hoverEaseIn : hoverEaseOut);
        busy |= ease(PRESS, prs ? 1.0 : 0.0, pressEase);
        busy |= ease(FOCUS, isFocusOwner() ? 1.0 : 0.0, focusEase);

        ensureGeometry();

        if (!enabled) {
            hull.relax(0.20);            // erstarrt sichtbar
        } else if (animated) {
            // Cursor-Feld
            if (hoverP > 0.01 && mouseX >= 0 && mode.sign() != 0.0) {
                hull.applyMagnet(mouseX, mouseY,
                        magnetStrength * hoverP, magnetRadius, mode.sign());
                busy = true;
            }

            // Klick-Welle beim Drücken
            if (prs && !prevPressed) {
                int px = pressX >= 0 ? pressX : (int) hull.getCenterX();
                int py = pressY >= 0 ? pressY : (int) hull.getCenterY();
                hull.impulse(px, py, -clickImpulse, magnetRadius * 0.6);
                busy = true;
            }

            // Loslassen: ein Tropfen löst sich
            if (!prs && prevPressed && dropEnabled) {
                int px = pressX >= 0 ? pressX : (int) hull.getCenterX();
                int py = pressY >= 0 ? pressY : (int) hull.getCenterY();
                hull.spawnDrop(hull.nearestIndex(px, py), dropRadius, dropSpeed);
                busy = true;
            }
        }
        prevPressed = prs;

        if (hull.step()) busy = true;
        if (hull.getDropCount() > 0) busy = true;

        double mix = Math.max(pressP, hoverP);
        setForeground(blend(normalTextColor,
                pressP > 0.02 ? pressTextColor : hoverTextColor, (float) mix));

        repaint();
        if (!busy) timer.stop();
    }

    private static final int HOVER = 0, PRESS = 1, FOCUS = 2;

    private boolean ease(int which, double target, double speed) {
        double cur = which == HOVER ? hoverP : (which == PRESS ? pressP : focusP);
        double diff = target - cur;
        boolean busy;
        if (Math.abs(diff) > 0.004) {
            cur += diff * speed;
            busy = true;
        } else {
            cur = target;
            busy = false;
        }
        if (which == HOVER) hoverP = cur;
        else if (which == PRESS) pressP = cur;
        else focusP = cur;
        return busy;
    }

    /** Baut die Ruhekontur neu, wenn sich Größe oder Formparameter geändert haben. */
    private void ensureGeometry() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (cacheW == w && cacheH == h && cacheArc == arc
                && cacheMargin == deformMargin && cacheCount == hull.getCount()) {
            return;
        }
        cacheW = w; cacheH = h; cacheArc = arc;
        cacheMargin = deformMargin; cacheCount = hull.getCount();

        int m = Math.max(0, deformMargin);
        double bw = Math.max(6, w - 2 * m);
        double bh = Math.max(6, h - 2 * m);
        hull.buildRest(m, m, bw, bh, Math.min(arc, Math.min(bw, bh)));
    }

    // ============================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        ensureGeometry();

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);

            boolean enabled = isEnabled();
            float hp = clamp01((float) hoverP);
            float pp = clamp01((float) pressP);
            float dim = enabled ? 1f : 0.38f;

            Shape shape = buildBodyShape(pp);
            Rectangle b = shape.getBounds();

            // ---- 1 · Feldleuchten (Halo) ----
            if (haloVisible && (hp > 0.01f || hull.getDropCount() > 0)) {
                drawHalo(g2, w, h, hp, dim);
            }

            // ---- 2 · Schatten ----
            if (hp > 0.01f || pp > 0.01f) {
                drawShadow(g2, shape, Math.max(hp, pp) * dim);
            }

            // ---- 3 · Glaskörper ----
            drawGlassFill(g2, shape, b, hp, pp, dim);

            // ---- 4 · Glanzstreifen ----
            if (shineVisible && hp > 0.01f) {
                drawShine(g2, shape, b, hp * dim);
            }

            // ---- 5 · Rand ----
            drawRim(g2, shape, hp, pp, dim);

            // ---- 6 · Icon + Text ----
            drawContent(g2, hp, dim);

            // ---- 7 · Fokusring ----
            if (focusP > 0.01) drawFocusRing(g2, shape, (float) focusP * dim);

            // ---- 8 · Kontaktpunkt des Magnetfelds ----
            if (haloVisible && hp > 0.02f && mouseX >= 0 && mode.sign() != 0.0) {
                drawContactGlow(g2, w, h, hp, dim);
            }

        } finally {
            g2.dispose();
        }
    }

    /**
     * Die zu füllende Silhouette: Hülle, gestaucht, vereinigt mit allen
     * Tropfen und ihren Metaball-Brücken.
     */
    private Shape buildBodyShape(float pp) {
        Path2D.Double hullPath = hull.buildPath(smoothing);

        Shape shape = hullPath;
        if (squashAmount > 0.001 && pp > 0.01f) {
            double s = squashAmount * pp;
            AffineTransform at = AffineTransform.getTranslateInstance(
                    hull.getCenterX(), hull.getCenterY());
            at.scale(1.0 + 0.07 * s, 1.0 - 0.11 * s);
            at.translate(-hull.getCenterX(), -hull.getCenterY());
            shape = at.createTransformedShape(hullPath);
        }

        List<FMagneticHull.Drop> drops = hull.getDrops();
        if (drops.isEmpty()) return shape;

        // Nur wenn Tropfen leben, lohnt die teurere Area-Vereinigung
        Area area = new Area(shape);
        for (int i = 0; i < drops.size(); i++) {
            FMagneticHull.Drop d = drops.get(i);
            double r = d.radius * (0.35 + 0.65 * clampD(d.life));
            if (r <= 0.4) continue;

            area.add(new Area(new Ellipse2D.Double(d.x - r, d.y - r, 2 * r, 2 * r)));

            int near = hull.nearestIndex(d.x, d.y);
            double hx = hull.pointX(near), hy = hull.pointY(near);

            // Anker-Kreis der Brücke: knapp unter der Oberfläche, und im
            // Verhältnis zum Tropfen begrenzt — sonst wird der Hals zu einem
            // breiten Rock statt zu einem Faden.
            double R = Math.max(5.0, Math.min(hull.localRadius(near), r * 3.0));
            double ax = hx - hull.normalX(near) * R * 0.62;
            double ay = hy - hull.normalY(near) * R * 0.62;

            Path2D.Double bridge = FMagneticHull.metaball(
                    ax, ay, R, d.x, d.y, r, 0.5, 2.4, R + r * 4.0);
            if (bridge != null) area.add(new Area(bridge));
        }
        return area;
    }

    // ---------------------------------------------------------------- Helfer

    private void drawHalo(Graphics2D g2, int w, int h, float hp, float dim) {
        glow.resize(w, h);
        glow.clear();

        Color c = halo();
        double inten = glowIntensity * dim * (0.25 + 0.75 * hp);
        int n = hull.getCount();
        int stepN = Math.max(1, n / 32);
        for (int i = 0; i < n; i += stepN) {
            glow.addDisc(hull.pointX(i), hull.pointY(i), 11.0 + 7.0 * hp,
                    c.getRed(), c.getGreen(), c.getBlue(), inten * 0.13);
        }
        List<FMagneticHull.Drop> drops = hull.getDrops();
        for (int i = 0; i < drops.size(); i++) {
            FMagneticHull.Drop d = drops.get(i);
            glow.addDisc(d.x, d.y, d.radius * 2.6,
                    c.getRed(), c.getGreen(), c.getBlue(),
                    glowIntensity * dim * 0.30 * clampD(d.life));
        }
        glow.drawTo(g2);
    }

    private void drawContactGlow(Graphics2D g2, int w, int h, float hp, float dim) {
        int i = hull.nearestIndex(mouseX, mouseY);
        glow.resize(w, h);
        glow.clear();
        Color c = halo();
        glow.addDisc(hull.pointX(i), hull.pointY(i), 16.0 * hp,
                c.getRed(), c.getGreen(), c.getBlue(), 0.26 * hp * dim);
        glow.addDisc(hull.pointX(i), hull.pointY(i), 5.0 * hp,
                255, 255, 255, 0.55 * hp * dim);
        glow.drawTo(g2);
    }

    private void drawShadow(Graphics2D g2, Shape shape, float a) {
        Composite oc = g2.getComposite();
        AffineTransform old = g2.getTransform();
        for (int i = 1; i <= 4; i++) {
            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, clamp01((0.045f + i * 0.016f) * a)));
            g2.setColor(shadowColor);
            g2.translate(i, i + 1);
            g2.fill(shape);
            g2.setTransform(old);
        }
        g2.setComposite(oc);
    }

    private void drawGlassFill(Graphics2D g2, Shape shape, Rectangle b,
                               float hp, float pp, float dim) {
        float rest  = restAlpha  >= 0f ? restAlpha  : variant.restAlpha;
        float hover = hoverAlpha >= 0f ? hoverAlpha : variant.hoverAlpha;
        float bgA = rest + (hover - rest) * hp + (pressAlpha - hover) * pp;
        bgA = clamp01(bgA / 255f) * 255f * dim;

        Color top = withAlpha(variant.top, (int) bgA);
        Color bot = withAlpha(variant.bottom, (int) bgA);
        if (pp > 0.01f) {
            top = blend(top, withAlpha(variant.bottom, (int) bgA), pp);
            bot = blend(bot, withAlpha(variant.top, (int) bgA), pp);
        }

        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(0, b.y, top, 0, b.y + Math.max(1, b.height), bot));
        g2.fill(shape);

        g2.setColor(withAlpha(glassBody,
                (int) (glassBody.getAlpha() * Math.max(bgA / 255f, 0.10f))));
        g2.fill(shape);
        g2.setPaint(op);
    }

    private void drawShine(Graphics2D g2, Shape shape, Rectangle b, float a) {
        Shape oldClip = g2.getClip();
        g2.clip(shape);
        int stripeW = Math.max(5, (int) (b.width * 0.26));
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                b.x, 0, withAlpha(glassHighlight, (int) (glassHighlight.getAlpha() * a)),
                b.x + stripeW, 0, withAlpha(glassHighlight, 0)));
        g2.fillRect(b.x, b.y, stripeW, b.height + 1);
        g2.setPaint(op);
        g2.setClip(oldClip);
    }

    private void drawRim(Graphics2D g2, Shape shape, float hp, float pp, float dim) {
        Stroke os = g2.getStroke();
        float a = Math.max(0.32f, Math.max(hp, pp));
        g2.setStroke(new BasicStroke(rimStrokeWidth,
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(withAlpha(glassRim, (int) (glassRim.getAlpha() * a * dim)));
        g2.draw(shape);
        g2.setStroke(os);
    }

    private void drawContent(Graphics2D g2, float hp, float dim) {
        String txt = getText();
        boolean hasText = txt != null && txt.length() > 0;
        int iw = fIcon != null ? fIcon.getIconWidth() : 0;
        int ih = fIcon != null ? fIcon.getIconHeight() : 0;

        Font f = getFont();
        FontMetrics fm = g2.getFontMetrics(f);
        int tw = hasText ? fm.stringWidth(txt) : 0;
        int gap = (fIcon != null && hasText) ? iconGap : 0;
        int totalW = iw + gap + tw;

        double ccx = hull.getCenterX();
        double ccy = hull.getCenterY();

        double ox = 0, oy = 0;
        if (parallax > 0.001 && hp > 0.01 && mouseX >= 0) {
            double sign = mode == FMagneticMode.REPEL ? -1.0 : 1.0;
            ox = (mouseX - ccx) * 0.16 * parallax * hp * sign;
            oy = (mouseY - ccy) * 0.16 * parallax * hp * sign;
        }

        double x = ccx - totalW * 0.5 + ox;
        double y = ccy + oy;

        Composite oc = g2.getComposite();
        if (dim < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, dim));
        }
        if (fIcon != null) {
            fIcon.paintIcon(this, g2, (int) Math.round(x), (int) Math.round(y - ih / 2.0));
            x += iw + gap;
        }
        if (hasText) {
            g2.setFont(f);
            float ty = (float) (y + fm.getAscent() / 2.0 - 1);
            g2.setColor(new Color(0, 0, 0, 95));
            g2.drawString(txt, (float) x, ty + 1);
            g2.setColor(getForeground());
            g2.drawString(txt, (float) x, ty);
        }
        g2.setComposite(oc);
    }

    private void drawFocusRing(Graphics2D g2, Shape shape, float a) {
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[] { 3f, 4f }, 0f));
        g2.setColor(withAlpha(halo(), (int) (190 * a)));
        AffineTransform at = AffineTransform.getTranslateInstance(
                hull.getCenterX(), hull.getCenterY());
        at.scale(1.06, 1.10);
        at.translate(-hull.getCenterX(), -hull.getCenterY());
        g2.draw(at.createTransformedShape(shape));
        g2.setStroke(os);
    }

    // ============================================================== Größe

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        FontMetrics fm = getFontMetrics(getFont());
        String txt = getText();
        int tw = (txt == null) ? 0 : fm.stringWidth(txt);
        int th = fm.getHeight();
        int iw = fIcon != null ? fIcon.getIconWidth() : 0;
        int ih = fIcon != null ? fIcon.getIconHeight() : 0;
        int gap = (fIcon != null && txt != null && txt.length() > 0) ? iconGap : 0;

        return new Dimension(
                iw + gap + tw + 2 * padX + 2 * deformMargin,
                Math.max(th, ih) + 2 * padY + 2 * deformMargin);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    // ============================================================== Aktionen

    /** Direktzugriff auf die Physik (Feintuning, Tests). */
    public FMagneticHull getHull() {
        return hull;
    }

    /** Setzt die Hülle hart in die Ruhelage und entfernt alle Tropfen. */
    public void resetShape() {
        hull.reset();
        repaint();
    }

    /** Stößt die Hülle an einer Stelle an &mdash; z.&nbsp;B. für Validierungsfeedback. */
    public void wobbleAt(int x, int y, double power) {
        ensureGeometry();
        hull.impulse(x, y, power, magnetRadius * 0.6);
        ensureRunning();
    }

    /** Lässt an der aktuellen Cursorposition (oder mittig) einen Tropfen abplatzen. */
    public void spillDrop() {
        ensureGeometry();
        int x = mouseX >= 0 ? mouseX : (int) hull.getCenterX();
        int y = mouseY >= 0 ? mouseY : (int) hull.getCenterY();
        hull.spawnDrop(hull.nearestIndex(x, y), dropRadius, dropSpeed);
        ensureRunning();
    }

    public int getDropCount() {
        return hull.getDropCount();
    }

    // ============================================================== JavaBean-API

    public FMagneticButtonVariant getVariant() { return variant; }
    public void setVariant(FMagneticButtonVariant v) {
        if (v == null) return;
        FMagneticButtonVariant old = variant;
        variant = v;
        firePropertyChange("variant", old, v);
        repaint();
    }

    public FMagneticMode getMode() { return mode; }
    public void setMode(FMagneticMode m) {
        if (m == null) return;
        FMagneticMode old = mode;
        mode = m;
        firePropertyChange("mode", old, m);
        ensureRunning();
    }

    public int getHullPoints() { return hull.getCount(); }
    public void setHullPoints(int n) {
        int old = hull.getCount();
        hull.setCount(n);
        cacheW = -1;
        firePropertyChange("hullPoints", old, hull.getCount());
        ensureRunning();
        repaint();
    }

    public double getMagnetStrength() { return magnetStrength; }
    public void setMagnetStrength(double v) {
        magnetStrength = v < 0 ? 0 : (v > 8 ? 8 : v);
        ensureRunning();
    }

    public double getMagnetRadius() { return magnetRadius; }
    public void setMagnetRadius(double v) { magnetRadius = Math.max(4, v); ensureRunning(); }

    public double getStiffness() { return hull.stiffness; }
    public void setStiffness(double v) {
        hull.stiffness = v < 0.02 ? 0.02 : (v > 0.6 ? 0.6 : v);
        ensureRunning();
    }

    public double getDamping() { return hull.damping; }
    public void setDamping(double v) {
        hull.damping = v < 0.50 ? 0.50 : (v > 0.98 ? 0.98 : v);
        ensureRunning();
    }

    public double getTension() { return hull.tension; }
    public void setTension(double v) {
        hull.tension = v < 0 ? 0 : (v > 0.9 ? 0.9 : v);
        ensureRunning();
    }

    public double getMaxDeform() { return hull.maxDeform; }
    public void setMaxDeform(double v) { hull.maxDeform = Math.max(0, v); repaint(); }

    public double getSquashAmount() { return squashAmount; }
    public void setSquashAmount(double v) { squashAmount = v < 0 ? 0 : (v > 2 ? 2 : v); repaint(); }

    public double getClickImpulse() { return clickImpulse; }
    public void setClickImpulse(double v) { clickImpulse = Math.max(0, v); }

    public double getParallax() { return parallax; }
    public void setParallax(double v) { parallax = v < 0 ? 0 : (v > 1 ? 1 : v); repaint(); }

    public double getSmoothing() { return smoothing; }
    public void setSmoothing(double v) { smoothing = v < 0 ? 0 : (v > 2 ? 2 : v); repaint(); }

    public double getGlowIntensity() { return glowIntensity; }
    public void setGlowIntensity(double v) { glowIntensity = v < 0 ? 0 : (v > 2 ? 2 : v); repaint(); }

    public boolean isDropEnabled() { return dropEnabled; }
    public void setDropEnabled(boolean b) { dropEnabled = b; }

    public double getDropRadius() { return dropRadius; }
    public void setDropRadius(double v) { dropRadius = Math.max(1.5, v); }

    public double getDropSpeed() { return dropSpeed; }
    public void setDropSpeed(double v) { dropSpeed = Math.max(0, v); }

    public double getDropGravity() { return hull.dropGravity; }
    public void setDropGravity(double v) { hull.dropGravity = v; }

    public double getDropReturnPull() { return hull.dropReturnPull; }
    public void setDropReturnPull(double v) { hull.dropReturnPull = Math.max(0, v); }

    public int getMaxDrops() { return hull.getMaxDrops(); }
    public void setMaxDrops(int v) { hull.setMaxDrops(v); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { animated = b; if (b) ensureRunning(); repaint(); }

    public boolean isHoverEnabled() { return hoverEnabled; }
    public void setHoverEnabled(boolean b) { hoverEnabled = b; repaint(); }

    public boolean isShineVisible() { return shineVisible; }
    public void setShineVisible(boolean b) { shineVisible = b; repaint(); }

    public boolean isHaloVisible() { return haloVisible; }
    public void setHaloVisible(boolean b) { haloVisible = b; repaint(); }

    public int getArc() { return arc; }
    public void setArc(int v) { arc = Math.max(0, v); cacheW = -1; repaint(); }

    public int getPadX() { return padX; }
    public void setPadX(int v) { padX = Math.max(0, v); revalidate(); repaint(); }

    public int getPadY() { return padY; }
    public void setPadY(int v) { padY = Math.max(0, v); revalidate(); repaint(); }

    public int getDeformMargin() { return deformMargin; }
    public void setDeformMargin(int v) {
        deformMargin = Math.max(0, v); cacheW = -1; revalidate(); repaint();
    }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { rimStrokeWidth = Math.max(0.5f, v); repaint(); }

    public int getIconGap() { return iconGap; }
    public void setIconGap(int v) { iconGap = Math.max(0, v); revalidate(); repaint(); }

    public Icon getFIcon() { return fIcon; }
    public void setFIcon(Icon icon) { fIcon = icon; revalidate(); repaint(); }

    public Color getHaloColor() { return haloColor; }
    public void setHaloColor(Color c) { haloColor = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { if (c != null) { glassRim = c; repaint(); } }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { if (c != null) { glassBody = c; repaint(); } }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { if (c != null) { glassHighlight = c; repaint(); } }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { if (c != null) { shadowColor = c; repaint(); } }

    public Color getNormalTextColor() { return normalTextColor; }
    public void setNormalTextColor(Color c) { if (c != null) { normalTextColor = c; repaint(); } }

    public Color getHoverTextColor() { return hoverTextColor; }
    public void setHoverTextColor(Color c) { if (c != null) { hoverTextColor = c; repaint(); } }

    public Color getPressTextColor() { return pressTextColor; }
    public void setPressTextColor(Color c) { if (c != null) { pressTextColor = c; repaint(); } }

    public float getRestAlpha() { return restAlpha >= 0 ? restAlpha : variant.restAlpha; }
    public void setRestAlpha(float v) { restAlpha = v; repaint(); }

    public float getHoverAlpha() { return hoverAlpha >= 0 ? hoverAlpha : variant.hoverAlpha; }
    public void setHoverAlpha(float v) { hoverAlpha = v; repaint(); }

    public float getPressAlpha() { return pressAlpha; }
    public void setPressAlpha(float v) { pressAlpha = v; repaint(); }

    public double getHoverEaseIn() { return hoverEaseIn; }
    public void setHoverEaseIn(double v) { hoverEaseIn = clampEase(v); }

    public double getHoverEaseOut() { return hoverEaseOut; }
    public void setHoverEaseOut(double v) { hoverEaseOut = clampEase(v); }

    public double getPressEase() { return pressEase; }
    public void setPressEase(double v) { pressEase = clampEase(v); }

    public double getFocusEase() { return focusEase; }
    public void setFocusEase(double v) { focusEase = clampEase(v); }

    // ============================================================== Helfer

    private Color halo() {
        return haloColor != null ? haloColor : variant.halo;
    }

    private static double clampEase(double v) {
        return v < 0.02 ? 0.02 : (v > 1.0 ? 1.0 : v);
    }

    private static double clampD(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static Color withAlpha(Color c, int a) {
        a = a < 0 ? 0 : (a > 255 ? 255 : a);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private static Color blend(Color a, Color b, float t) {
        t = clamp01(t);
        return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t),
                (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }
}
