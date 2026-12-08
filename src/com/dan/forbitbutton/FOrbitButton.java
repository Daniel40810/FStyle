package com.dan.forbitbutton;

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
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.FlatteningPathIterator;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;

/**
 * FOrbitButton &mdash; eine Schaltfläche im ReagenzglasBar-Stil, die von
 * leuchtenden Satelliten <b>umkreist</b> wird.
 *
 * <p>Kernidee: Die Partikel laufen auf einer echten 3D-anmutenden Bahn um den
 * Glaskörper. Die hintere Bahnhälfte wird <i>vor</i> dem Körper gerendert, die
 * vordere <i>danach</i> &mdash; dadurch verschwinden die Satelliten sichtbar
 * hinter dem Button und tauchen davor wieder auf. Größe und Helligkeit werden
 * über die Tiefe perspektivisch moduliert.</p>
 *
 * <h3>Zustände</h3>
 * <ul>
 *   <li><b>Idle</b> &mdash; langsamer, gedimmter Orbit.</li>
 *   <li><b>Hover</b> &mdash; der Ring zieht sich enger, die Satelliten
 *       beschleunigen, Glasfläche und Glanz bauen sich auf.</li>
 *   <li><b>Press</b> &mdash; Press-Sink, Farbwechsel, Funkenausbruch am
 *       Klickpunkt.</li>
 *   <li><b>Charge</b> (optional, {@link #setChargeRequired(boolean)}) &mdash;
 *       Gedrückthalten lädt einen Leuchtbogen entlang der Kontur auf, Funken
 *       werden angesaugt. Erst bei 100&nbsp;% zündet der Button mit Schockwelle
 *       und feuert sein {@code ActionEvent}. Zu früh losgelassen fließt die
 *       Ladung zurück &mdash; <b>ohne</b> Event.</li>
 *   <li><b>Disabled</b> &mdash; Orbit friert ein, alles entsättigt.</li>
 * </ul>
 *
 * <p>Erbt von {@link JButton} und behält damit {@code Action}-Anbindung,
 * {@code ButtonModel}, Tastaturbedienung (Leertaste, auch im Charge-Modus) und
 * Barrierefreiheit. Gemalt wird jedoch alles selbst: {@code paintComponent}
 * ruft bewusst <b>kein</b> {@code super}, damit Text, Icon und Parallaxe
 * vollständig kontrollierbar bleiben.</p>
 *
 * <p>Voll JavaBean-konform (NetBeans-Palette-tauglich, public no-arg Konstruktor).</p>
 *
 * @author com.dan
 */
public class FOrbitButton extends JButton {

    // ============================================================== Farben

    public Color glassRim       = new Color(140, 200, 255, 170);
    public Color glassBody      = new Color(180, 220, 255, 38);
    public Color glassHighlight = new Color(255, 255, 255, 115);
    public Color shadowColor    = new Color(0, 0, 0, 80);

    public Color normalTextColor = new Color(0xCF, 0xE9, 0xF2);
    public Color hoverTextColor  = new Color(0xEA, 0xFB, 0xFF);
    public Color pressTextColor  = new Color(0xFF, 0xFF, 0xFF);

    /** Überschreibt {@code variant.particleA}, wenn ungleich {@code null}. */
    private Color particleColorA = null;
    /** Überschreibt {@code variant.particleB}, wenn ungleich {@code null}. */
    private Color particleColorB = null;
    /** Farbe des Ladebogens; {@code null} = aus den Partikelfarben abgeleitet. */
    private Color chargeColor = null;

    // ============================================================== Geometrie

    /** Eckenradius des Glaskörpers. {@code 999} ergibt eine Kapsel. */
    private int arc = 18;
    /** Horizontaler Innenabstand im Körper. */
    private int padX = 20;
    /** Vertikaler Innenabstand im Körper. */
    private int padY = 9;
    /** Reservierter Rand außerhalb des Körpers &mdash; der Laufraum des Orbits. */
    private int orbitMargin = 16;
    /** Abstand Bahn &harr; Körperkante im Ruhezustand. */
    private int ringGap = 8;
    /** Strichbreite des Glasrands. */
    private float rimStrokeWidth = 1.6f;
    /** Abstand Icon &rarr; Text. */
    private int iconGap = 8;

    // ============================================================== Verhalten

    private FOrbitButtonVariant variant = FOrbitButtonVariant.PRIMARY;
    private FOrbitTrajectory trajectory = FOrbitTrajectory.ELLIPSE;

    private boolean animated     = true;
    private boolean orbitVisible = true;
    private boolean hoverEnabled = true;
    private boolean burstEnabled = true;
    private boolean shineVisible = true;

    /** Phasenzuwachs pro Frame; negativ = Gegenlauf. */
    private double orbitSpeed = 0.0055;
    /** Zusatzfaktor der Bahngeschwindigkeit bei vollem Hover. */
    private double hoverSpeedBoost = 2.6;
    /** Basisradius eines Satelliten in Pixeln. */
    private double particleSize = 3.2;
    /** Grundhelligkeit des Leuchtens (0..1). */
    private double glowIntensity = 0.90;
    /** Anzahl Schweif-Stützpunkte pro Satellit. */
    private int trailLength = 8;
    /** Parallaxe des Labels beim Hover (0 = aus, 1 = kräftig). */
    private double parallax = 0.35;

    private float restAlpha  = -1f;   // <0 => aus der Variante ableiten
    private float hoverAlpha = -1f;
    private float pressAlpha = 120f;

    private double hoverEaseIn  = 0.18;
    private double hoverEaseOut = 0.13;
    private double pressEase    = 0.30;
    private double focusEase    = 0.20;

    // ============================================================== Charge-Modus

    private boolean chargeRequired  = false;
    private int     chargeDurationMs = 900;
    private double  chargeReleaseSpeed = 0.055;
    private float   chargeArcWidth  = 3.2f;
    /** Funken pro Frame während des Ladens. */
    private int     chargeInflowRate = 2;

    private double  chargeProgress = 0.0;
    private boolean charging       = false;
    private boolean chargeConsumed = false;
    private boolean igniting       = false;

    // ============================================================== Icon

    private Icon fIcon = null;

    // ============================================================== Interner Zustand

    private double hoverP = 0.0;
    private double pressP = 0.0;
    private double focusP = 0.0;
    private double igniteP = 0.0;

    private boolean prevPressed = false;
    private int mouseX = -1;
    private int mouseY = -1;

    private final FOrbitParticleSystem particles = new FOrbitParticleSystem();
    private final FGlowBuffer glow = new FGlowBuffer();
    private final List<Shockwave> shockwaves = new ArrayList<Shockwave>();
    private final EventListenerList chargeListeners = new EventListenerList();

    private Timer timer;

    // Geometrie-Cache (Körper + abgetastete Kontur für den Ladebogen)
    private RoundRectangle2D.Double body = new RoundRectangle2D.Double();
    private double[] outlineX = new double[0];
    private double[] outlineY = new double[0];
    private double   outlineTotal = 0.0;
    private int      outlineStart = 0;
    private int      cacheW = -1, cacheH = -1, cacheArc = -1, cacheSink = -1;
    private double   headX, headY;   // Kopf des Ladebogens

    // ============================================================== Konstruktoren

    public FOrbitButton() {
        this("FOrbitButton");
    }

    public FOrbitButton(String text) {
        super(text);
        init();
    }

    public FOrbitButton(String text, FOrbitButtonVariant variant) {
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

        particles.setCount(3);

        timer = new Timer(16, e -> tick());

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY();
            }
            @Override public void mouseExited(MouseEvent e) {
                mouseX = -1; mouseY = -1;
            }
            @Override public void mousePressed(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY();
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY();
            }
            @Override public void mouseDragged(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY();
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
     * Ein Animationsschritt. Paket-sichtbar, damit ein headless Smoke-Test die
     * Zustandsmaschine (insbesondere den Charge-Zyklus) ohne laufenden Timer
     * durchspielen kann.
     */
    void tick() {
        ButtonModel m = getModel();
        boolean enabled = isEnabled();
        boolean hov = enabled && hoverEnabled && (m.isRollover() || m.isArmed());
        boolean prs = enabled && m.isPressed() && m.isArmed();
        boolean foc = isFocusOwner();

        boolean busy = false;

        // ---- Hover ----
        busy |= ease(HOVER, hov ? 1.0 : 0.0, hov ? hoverEaseIn : hoverEaseOut);
        // ---- Press ----
        busy |= ease(PRESS, prs ? 1.0 : 0.0, pressEase);
        // ---- Focus ----
        busy |= ease(FOCUS, foc ? 1.0 : 0.0, focusEase);

        // ---- Zünd-Nachglühen ----
        if (igniteP > 0.0) {
            igniteP = Math.max(0.0, igniteP - 0.045);
            busy = true;
        }

        // ---- Charge ----
        if (chargeRequired) {
            busy |= tickCharge(prs, enabled);
        } else if (prs && !prevPressed && burstEnabled) {
            // Normalmodus: Funkenausbruch am Klickpunkt
            int bx = mouseX >= 0 ? mouseX : getWidth() / 2;
            int by = mouseY >= 0 ? mouseY : getHeight() / 2;
            particles.burstAt(bx, by, 14, 2.2, particleA(), particleB());
            busy = true;
        }
        prevPressed = prs;

        // ---- Schockwellen ----
        if (!shockwaves.isEmpty()) {
            for (Iterator<Shockwave> it = shockwaves.iterator(); it.hasNext(); ) {
                Shockwave s = it.next();
                s.radius += (s.maxRadius - s.radius) * 0.16;
                s.alpha  -= 0.038f;
                if (s.alpha <= 0f) it.remove();
            }
            busy = true;
        }

        // ---- Partikel ----
        if (orbitVisible) {
            double speed = animated && enabled ? orbitSpeed : 0.0;
            double boost = 1.0 + (hoverSpeedBoost - 1.0) * hoverP
                               + 2.4 * chargeProgress;
            if (particles.advance(speed, boost)) busy = true;
        }

        // ---- Textfarbe weich überblenden ----
        double mix = Math.max(pressP, Math.max(hoverP, chargeProgress));
        setForeground(blend(normalTextColor,
                pressP > 0.02 || chargeProgress > 0.02 ? pressTextColor : hoverTextColor,
                (float) mix));

        repaint();

        // Der Orbit ist Dauerbewegung: nur anhalten, wenn wirklich nichts lebt.
        boolean orbitLives = orbitVisible && animated && enabled && particles.getCount() > 0;
        if (!busy && !orbitLives) timer.stop();
    }

    private boolean tickCharge(boolean pressed, boolean enabled) {
        boolean busy = false;

        if (pressed && enabled && !chargeConsumed) {
            if (!charging) {
                charging = true;
                fireChargeStarted();
            }
            double step = 16.0 / Math.max(60, chargeDurationMs);
            chargeProgress += step;

            if (chargeProgress >= 1.0) {
                chargeProgress = 1.0;
                charging       = false;
                chargeConsumed = true;
                ignite();
            } else {
                fireChargeProgress(chargeProgress);
                if (chargeInflowRate > 0 && animated) {
                    particles.inflow(chargeInflowRate,
                            1.35 + 0.55 * (1.0 - chargeProgress),
                            0.9 + 1.6 * chargeProgress,
                            particleA(), particleB());
                }
            }
            busy = true;
        } else {
            if (charging) {
                charging = false;
                fireChargeAborted(chargeProgress);
            }
            if (!pressed) chargeConsumed = false;
            if (chargeProgress > 0.0) {
                chargeProgress = Math.max(0.0, chargeProgress - chargeReleaseSpeed);
                busy = true;
            }
        }
        return busy;
    }

    /** Zündung: Schockwelle, Funkenausbruch, danach das reguläre ActionEvent. */
    private void ignite() {
        igniteP = 1.0;
        addShockwave();
        if (burstEnabled) {
            particles.burstFromOrbiters(9, 3.4, particleA(), particleB());
        }
        fireChargeCompleted();

        igniting = true;
        try {
            fireActionPerformed(new ActionEvent(this,
                    ActionEvent.ACTION_PERFORMED,
                    getActionCommand(),
                    System.currentTimeMillis(),
                    0));
        } finally {
            igniting = false;
        }
    }

    private void addShockwave() {
        Shockwave s = new Shockwave();
        s.radius    = Math.max(6.0, Math.min(body.width, body.height) * 0.35);
        s.maxRadius = Math.max(body.width, body.height) * 0.95;
        s.alpha     = 1.0f;
        shockwaves.add(s);
    }

    /**
     * Im Charge-Modus feuert ein bloßer Klick <b>nicht</b> &mdash; nur die
     * Zündung ({@link #ignite()}) darf das Event durchlassen.
     */
    @Override
    protected void fireActionPerformed(ActionEvent event) {
        if (chargeRequired && !igniting) return;
        super.fireActionPerformed(event);
    }

    // ---- winziger Easing-Dispatcher (ein Timer, mehrere Progress-Felder) ----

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

    // ============================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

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
            float cp = clamp01((float) chargeProgress);

            int sink = (int) Math.round(pp * 2.0);

            updateGeometry(w, h, sink);

            // Bahn-Halbachsen: Hover zieht den Ring enger, Laden noch enger.
            double gap = ringGap * (1.0 - 0.45 * hp - 0.30 * cp);
            double rx  = body.width * 0.5 + gap;
            double ry  = body.height * 0.5 + gap;
            double ccx = body.x + body.width * 0.5;
            double ccy = body.y + body.height * 0.5;
            particles.layout(trajectory, ccx, ccy, rx, ry, enabled ? 1.0 : 0.0);

            double dim = enabled ? 1.0 : 0.35;
            double inten = glowIntensity * dim * (0.55 + 0.45 * hp + 0.55 * cp);
            double psize = particleSize * (1.0 + 0.25 * hp + 0.55 * cp);

            // ---- 1 · hintere Bahnhälfte (hinter dem Körper) ----
            if (orbitVisible) {
                glow.resize(w, h);
                glow.clear();
                particles.paintOrbiters(glow, false, particleA(), particleB(),
                        psize, inten * 0.72, trailLength, 0.014);
                glow.drawTo(g2);
            }

            // ---- 2 · Schatten ----
            if (hp > 0.01f || pp > 0.01f || cp > 0.01f) {
                drawShadow(g2, Math.max(hp, Math.max(pp, cp)) * (float) dim);
            }

            // ---- 3 · Glaskörper ----
            drawGlassFill(g2, hp, pp, cp, (float) dim);

            // ---- 4 · Glanzstreifen ----
            if (shineVisible && (hp > 0.01f || pp > 0.01f)) {
                drawShine(g2, Math.max(hp, pp) * (float) dim);
            }

            // ---- 5 · Ladebogen ----
            if (chargeRequired && cp > 0.001f) {
                drawChargeArc(g2, cp, (float) dim);
            }

            // ---- 6 · Glasrand ----
            drawRim(g2, hp, pp, cp, (float) dim);

            // ---- 7 · Schockwellen ----
            if (!shockwaves.isEmpty()) {
                drawShockwaves(g2, ccx, ccy);
            }

            // ---- 8 · Icon + Text ----
            drawContent(g2, w, h, sink, hp, (float) dim);

            // ---- 9 · Fokusring ----
            if (focusP > 0.01) {
                drawFocusRing(g2, (float) focusP * (float) dim);
            }

            // ---- 10 · vordere Bahnhälfte + Funken (über allem) ----
            if (orbitVisible || particles.getSparkCount() > 0) {
                glow.resize(w, h);
                glow.clear();
                if (orbitVisible) {
                    particles.paintOrbiters(glow, true, particleA(), particleB(),
                            psize, inten, trailLength, 0.014);
                }
                particles.paintSparks(glow, 1.0, glowIntensity * dim);
                if (chargeRequired && cp > 0.02f) {
                    // leuchtender Kopf des Ladebogens
                    Color cc = chargeColorEff();
                    glow.addDisc(headX, headY, 13.0 * (0.55 + 0.85 * cp),
                            cc.getRed(), cc.getGreen(), cc.getBlue(), 0.34 * dim);
                    glow.addDisc(headX, headY, 5.0,
                            cc.getRed(), cc.getGreen(), cc.getBlue(), 0.55 * dim);
                    glow.addDisc(headX, headY, 2.4,
                            255, 255, 255, 1.0 * dim);
                }
                glow.drawTo(g2);
            }

        } finally {
            g2.dispose();
        }
    }

    // ---------------------------------------------------------------- Geometrie

    private void updateGeometry(int w, int h, int sink) {
        int m = Math.max(0, orbitMargin);
        double bw = Math.max(4, w - 2 * m - sink);
        double bh = Math.max(4, h - 2 * m - sink);
        body.setRoundRect(m + sink, m + sink, bw, bh, effArc(bh), effArc(bh));

        if (cacheW != w || cacheH != h || cacheArc != arc || cacheSink != sink) {
            cacheW = w; cacheH = h; cacheArc = arc; cacheSink = sink;
            sampleOutline();
        }
    }

    private double effArc(double bh) {
        return Math.min(arc, bh);   // arc = 999 ergibt eine Kapsel
    }

    /** Tastet die Körperkontur einmal pro Größenänderung als Polylinie ab. */
    private void sampleOutline() {
        List<double[]> pts = new ArrayList<double[]>();
        PathIterator pi = new FlatteningPathIterator(body.getPathIterator(null), 0.35);
        double[] seg = new double[6];
        while (!pi.isDone()) {
            int type = pi.currentSegment(seg);
            if (type == PathIterator.SEG_MOVETO || type == PathIterator.SEG_LINETO) {
                pts.add(new double[] { seg[0], seg[1] });
            }
            pi.next();
        }
        int n = pts.size();
        outlineX = new double[n];
        outlineY = new double[n];
        for (int i = 0; i < n; i++) {
            outlineX[i] = pts.get(i)[0];
            outlineY[i] = pts.get(i)[1];
        }

        outlineTotal = 0.0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            outlineTotal += Math.hypot(outlineX[j] - outlineX[i], outlineY[j] - outlineY[i]);
        }

        // Start des Ladebogens: oben mittig
        double tx = body.x + body.width * 0.5;
        double ty = body.y;
        double best = Double.MAX_VALUE;
        outlineStart = 0;
        for (int i = 0; i < n; i++) {
            double d = Math.hypot(outlineX[i] - tx, outlineY[i] - ty);
            if (d < best) { best = d; outlineStart = i; }
        }
    }

    /** Baut den Teilpfad der Kontur für {@code frac} (0..1) und setzt {@code headX/headY}. */
    private Path2D.Double outlinePath(double frac) {
        int n = outlineX.length;
        if (n < 2 || frac <= 0.0 || outlineTotal <= 0.0) return null;

        double target = outlineTotal * Math.min(1.0, frac);
        Path2D.Double p = new Path2D.Double();
        int i = outlineStart;
        p.moveTo(outlineX[i], outlineY[i]);
        headX = outlineX[i];
        headY = outlineY[i];

        double acc = 0.0;
        for (int steps = 0; steps < n; steps++) {
            int j = (i + 1) % n;
            double dx = outlineX[j] - outlineX[i];
            double dy = outlineY[j] - outlineY[i];
            double d  = Math.hypot(dx, dy);
            if (d <= 0.0) { i = j; continue; }

            if (acc + d >= target) {
                double t = (target - acc) / d;
                headX = outlineX[i] + dx * t;
                headY = outlineY[i] + dy * t;
                p.lineTo(headX, headY);
                return p;
            }
            acc += d;
            p.lineTo(outlineX[j], outlineY[j]);
            headX = outlineX[j];
            headY = outlineY[j];
            i = j;
        }
        return p;
    }

    // ---------------------------------------------------------------- Mal-Helfer

    private void drawShadow(Graphics2D g2, float a) {
        Composite oc = g2.getComposite();
        for (int i = 1; i <= 4; i++) {
            float al = clamp01((0.045f + i * 0.016f) * a);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, al));
            g2.setColor(shadowColor);
            g2.fill(new RoundRectangle2D.Double(
                    body.x + i, body.y + i + 1, body.width, body.height,
                    body.arcwidth, body.archeight));
        }
        g2.setComposite(oc);
    }

    private void drawGlassFill(Graphics2D g2, float hp, float pp, float cp, float dim) {
        float rest  = restAlpha  >= 0f ? restAlpha  : variant.restAlpha;
        float hover = hoverAlpha >= 0f ? hoverAlpha : variant.hoverAlpha;

        float bgA = rest + (hover - rest) * hp + (pressAlpha - hover) * pp;
        bgA += (hover * 0.55f) * cp;                 // Laden hellt zusätzlich auf
        bgA = clamp01(bgA / 255f) * 255f * dim;

        Shape oldClip = g2.getClip();
        g2.clip(body);

        Color top = withAlpha(variant.top,    (int) bgA);
        Color bot = withAlpha(variant.bottom, (int) bgA);
        if (pp > 0.01f) {  // Press invertiert den Verlauf
            Color t2 = withAlpha(variant.bottom, (int) bgA);
            Color b2 = withAlpha(variant.top,    (int) bgA);
            top = blend(top, t2, pp);
            bot = blend(bot, b2, pp);
        }

        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                0, (float) body.y, top,
                0, (float) (body.y + body.height), bot));
        g2.fill(body);

        g2.setColor(withAlpha(glassBody,
                (int) (glassBody.getAlpha() * Math.max(bgA / 255f, 0.10f))));
        g2.fill(body);

        // Zünd-Aufblitzen: kurzer heller Schleier über der Fläche
        if (igniteP > 0.01) {
            g2.setColor(withAlpha(Color.WHITE, (int) (110 * igniteP * dim)));
            g2.fill(body);
        }

        g2.setPaint(op);
        g2.setClip(oldClip);
    }

    private void drawShine(Graphics2D g2, float a) {
        Shape oldClip = g2.getClip();
        g2.clip(body);
        int stripeW = Math.max(5, (int) (body.width * 0.24));
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                (float) body.x, 0,
                withAlpha(glassHighlight, (int) (glassHighlight.getAlpha() * a)),
                (float) body.x + stripeW, 0,
                withAlpha(glassHighlight, 0)));
        g2.fillRect((int) body.x, (int) body.y, stripeW, (int) body.height + 1);
        g2.setPaint(op);
        g2.setClip(oldClip);
    }

    private void drawChargeArc(Graphics2D g2, float cp, float dim) {
        Stroke os = g2.getStroke();
        Color cc = chargeColorEff();

        // Führungsspur (voller Umlauf, schwach)
        g2.setStroke(new BasicStroke(chargeArcWidth,
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(withAlpha(cc, (int) (26 * dim)));
        g2.draw(body);

        // geladener Anteil
        Path2D.Double p = outlinePath(cp);
        if (p != null) {
            g2.setColor(withAlpha(cc, (int) ((150 + 105 * cp) * dim)));
            g2.draw(p);
            // heller Kern auf dem Bogen
            g2.setStroke(new BasicStroke(Math.max(1f, chargeArcWidth * 0.45f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(withAlpha(Color.WHITE, (int) (150 * cp * dim)));
            g2.draw(p);
        }
        g2.setStroke(os);
    }

    private void drawRim(Graphics2D g2, float hp, float pp, float cp, float dim) {
        Stroke os = g2.getStroke();
        float a = Math.max(0.30f, Math.max(hp, Math.max(pp, cp)));
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.setColor(withAlpha(glassRim, (int) (glassRim.getAlpha() * a * dim)));
        g2.draw(body);
        g2.setStroke(os);
    }

    private void drawShockwaves(Graphics2D g2, double ccx, double ccy) {
        Stroke os = g2.getStroke();
        for (int i = 0; i < shockwaves.size(); i++) {
            Shockwave s = shockwaves.get(i);
            float a = clamp01(s.alpha);
            g2.setStroke(new BasicStroke(Math.max(1f, 3.5f * a)));
            g2.setColor(withAlpha(chargeColorEff(), (int) (200 * a)));
            g2.draw(new Ellipse2D.Double(ccx - s.radius, ccy - s.radius * 0.75,
                    s.radius * 2, s.radius * 1.5));
        }
        g2.setStroke(os);
    }

    private void drawContent(Graphics2D g2, int w, int h, int sink, float hp, float dim) {
        String txt = getText();
        boolean hasText = txt != null && txt.length() > 0;
        int iw = fIcon != null ? fIcon.getIconWidth() : 0;
        int ih = fIcon != null ? fIcon.getIconHeight() : 0;

        Font f = getFont();
        FontMetrics fm = g2.getFontMetrics(f);
        int tw = hasText ? fm.stringWidth(txt) : 0;
        int gap = (fIcon != null && hasText) ? iconGap : 0;
        int totalW = iw + gap + tw;

        double ccx = body.x + body.width * 0.5;
        double ccy = body.y + body.height * 0.5;

        // Parallaxe: das Label folgt dem Cursor leicht versetzt
        double ox = 0, oy = 0;
        if (parallax > 0.001 && hp > 0.01 && mouseX >= 0) {
            ox = (mouseX - ccx) / Math.max(1.0, body.width * 0.5) * parallax * 3.2 * hp;
            oy = (mouseY - ccy) / Math.max(1.0, body.height * 0.5) * parallax * 2.0 * hp;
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
            // weicher Textschatten für Lesbarkeit auf dem Glas
            g2.setColor(new Color(0, 0, 0, 90));
            g2.drawString(txt, (float) x, (float) (y + fm.getAscent() / 2.0 - 1 + 1));
            g2.setColor(getForeground());
            g2.drawString(txt, (float) x, (float) (y + fm.getAscent() / 2.0 - 1));
        }
        g2.setComposite(oc);
    }

    private void drawFocusRing(Graphics2D g2, float a) {
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[] { 3f, 4f }, 0f));
        g2.setColor(withAlpha(particleA(), (int) (190 * a)));
        double e = 3.0;
        g2.draw(new RoundRectangle2D.Double(
                body.x - e, body.y - e, body.width + 2 * e, body.height + 2 * e,
                body.arcwidth + e, body.archeight + e));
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

        int w = iw + gap + tw + 2 * padX + 2 * orbitMargin;
        int h = Math.max(th, ih) + 2 * padY + 2 * orbitMargin;
        return new Dimension(w, h);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    // ============================================================== Charge-Listener

    public void addChargeListener(FOrbitChargeListener l) {
        if (l != null) chargeListeners.add(FOrbitChargeListener.class, l);
    }

    public void removeChargeListener(FOrbitChargeListener l) {
        if (l != null) chargeListeners.remove(FOrbitChargeListener.class, l);
    }

    public FOrbitChargeListener[] getChargeListeners() {
        return chargeListeners.getListeners(FOrbitChargeListener.class);
    }

    private void fireChargeStarted() {
        for (FOrbitChargeListener l : getChargeListeners()) l.chargeStarted(this);
    }

    private void fireChargeProgress(double p) {
        for (FOrbitChargeListener l : getChargeListeners()) l.chargeProgress(this, p);
    }

    private void fireChargeCompleted() {
        for (FOrbitChargeListener l : getChargeListeners()) l.chargeCompleted(this);
    }

    private void fireChargeAborted(double p) {
        for (FOrbitChargeListener l : getChargeListeners()) l.chargeAborted(this, p);
    }

    // ============================================================== Aktionen

    /**
     * Löst die Zündung programmatisch aus &mdash; nützlich für Tests,
     * Tastenkürzel oder eine "Bestätigen"-Automatik.
     */
    public void igniteNow() {
        if (!isEnabled()) return;
        chargeProgress = 1.0;
        charging = false;
        chargeConsumed = true;
        ignite();
        ensureRunning();
    }

    /** Bricht einen laufenden Ladevorgang ab (Ladung fließt zurück). */
    public void abortCharge() {
        if (charging) {
            charging = false;
            fireChargeAborted(chargeProgress);
        }
        chargeConsumed = false;
        ensureRunning();
    }

    /** Aktueller Ladestand 0..1 (im Normalmodus stets 0). */
    public double getChargeProgress() {
        return chargeProgress;
    }

    /** {@code true}, solange der Nutzer lädt. */
    public boolean isCharging() {
        return charging;
    }

    /** Direktzugriff auf das Partikelsystem (Feintuning, Tests). */
    public FOrbitParticleSystem getParticleSystem() {
        return particles;
    }

    // ============================================================== JavaBean-API

    public FOrbitButtonVariant getVariant() { return variant; }
    public void setVariant(FOrbitButtonVariant v) {
        if (v == null) return;
        FOrbitButtonVariant old = this.variant;
        this.variant = v;
        firePropertyChange("variant", old, v);
        repaint();
    }

    public FOrbitTrajectory getTrajectory() { return trajectory; }
    public void setTrajectory(FOrbitTrajectory t) {
        if (t == null) return;
        FOrbitTrajectory old = this.trajectory;
        this.trajectory = t;
        firePropertyChange("trajectory", old, t);
        repaint();
    }

    public int getOrbiterCount() { return particles.getCount(); }
    public void setOrbiterCount(int n) {
        int old = particles.getCount();
        particles.setCount(n);
        firePropertyChange("orbiterCount", old, particles.getCount());
        ensureRunning();
        repaint();
    }

    public double getOrbitSpeed() { return orbitSpeed; }
    public void setOrbitSpeed(double v) {
        this.orbitSpeed = Math.max(-0.10, Math.min(0.10, v));
        ensureRunning();
    }

    public double getHoverSpeedBoost() { return hoverSpeedBoost; }
    public void setHoverSpeedBoost(double v) { this.hoverSpeedBoost = Math.max(0.1, v); }

    public double getParticleSize() { return particleSize; }
    public void setParticleSize(double v) { this.particleSize = Math.max(0.4, v); repaint(); }

    public double getGlowIntensity() { return glowIntensity; }
    public void setGlowIntensity(double v) {
        this.glowIntensity = v < 0 ? 0 : (v > 2 ? 2 : v);
        repaint();
    }

    public int getTrailLength() { return trailLength; }
    public void setTrailLength(int v) { this.trailLength = Math.max(0, Math.min(24, v)); repaint(); }

    public double getParallax() { return parallax; }
    public void setParallax(double v) { this.parallax = v < 0 ? 0 : (v > 1 ? 1 : v); repaint(); }

    public boolean isOrbitVisible() { return orbitVisible; }
    public void setOrbitVisible(boolean b) { this.orbitVisible = b; ensureRunning(); repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { this.animated = b; if (b) ensureRunning(); repaint(); }

    public boolean isHoverEnabled() { return hoverEnabled; }
    public void setHoverEnabled(boolean b) { this.hoverEnabled = b; repaint(); }

    public boolean isBurstEnabled() { return burstEnabled; }
    public void setBurstEnabled(boolean b) { this.burstEnabled = b; }

    public boolean isShineVisible() { return shineVisible; }
    public void setShineVisible(boolean b) { this.shineVisible = b; repaint(); }

    // ---- Charge ----

    public boolean isChargeRequired() { return chargeRequired; }
    public void setChargeRequired(boolean b) {
        boolean old = this.chargeRequired;
        this.chargeRequired = b;
        if (!b) {
            charging = false;
            chargeConsumed = false;
            chargeProgress = 0.0;
        }
        firePropertyChange("chargeRequired", old, b);
        repaint();
    }

    public int getChargeDurationMs() { return chargeDurationMs; }
    public void setChargeDurationMs(int ms) { this.chargeDurationMs = Math.max(60, ms); }

    public double getChargeReleaseSpeed() { return chargeReleaseSpeed; }
    public void setChargeReleaseSpeed(double v) {
        this.chargeReleaseSpeed = v < 0.005 ? 0.005 : (v > 1.0 ? 1.0 : v);
    }

    public float getChargeArcWidth() { return chargeArcWidth; }
    public void setChargeArcWidth(float v) { this.chargeArcWidth = Math.max(0.5f, v); repaint(); }

    public int getChargeInflowRate() { return chargeInflowRate; }
    public void setChargeInflowRate(int v) { this.chargeInflowRate = Math.max(0, Math.min(12, v)); }

    public Color getChargeColor() { return chargeColor; }
    public void setChargeColor(Color c) { this.chargeColor = c; repaint(); }

    // ---- Geometrie ----

    public int getArc() { return arc; }
    public void setArc(int v) { this.arc = Math.max(0, v); cacheW = -1; repaint(); }

    public int getPadX() { return padX; }
    public void setPadX(int v) { this.padX = Math.max(0, v); revalidate(); repaint(); }

    public int getPadY() { return padY; }
    public void setPadY(int v) { this.padY = Math.max(0, v); revalidate(); repaint(); }

    public int getOrbitMargin() { return orbitMargin; }
    public void setOrbitMargin(int v) {
        this.orbitMargin = Math.max(0, v); cacheW = -1; revalidate(); repaint();
    }

    public int getRingGap() { return ringGap; }
    public void setRingGap(int v) { this.ringGap = Math.max(0, v); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = Math.max(0.5f, v); repaint(); }

    public int getIconGap() { return iconGap; }
    public void setIconGap(int v) { this.iconGap = Math.max(0, v); revalidate(); repaint(); }

    public Icon getFIcon() { return fIcon; }
    public void setFIcon(Icon icon) { this.fIcon = icon; revalidate(); repaint(); }

    // ---- Farben ----

    public Color getParticleColorA() { return particleColorA; }
    public void setParticleColorA(Color c) { this.particleColorA = c; repaint(); }

    public Color getParticleColorB() { return particleColorB; }
    public void setParticleColorB(Color c) { this.particleColorB = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { if (c != null) { this.glassRim = c; repaint(); } }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { if (c != null) { this.glassBody = c; repaint(); } }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { if (c != null) { this.glassHighlight = c; repaint(); } }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { if (c != null) { this.shadowColor = c; repaint(); } }

    public Color getNormalTextColor() { return normalTextColor; }
    public void setNormalTextColor(Color c) { if (c != null) { this.normalTextColor = c; repaint(); } }

    public Color getHoverTextColor() { return hoverTextColor; }
    public void setHoverTextColor(Color c) { if (c != null) { this.hoverTextColor = c; repaint(); } }

    public Color getPressTextColor() { return pressTextColor; }
    public void setPressTextColor(Color c) { if (c != null) { this.pressTextColor = c; repaint(); } }

    // ---- Alpha / Easing ----

    public float getRestAlpha() { return restAlpha >= 0 ? restAlpha : variant.restAlpha; }
    public void setRestAlpha(float v) { this.restAlpha = v; repaint(); }

    public float getHoverAlpha() { return hoverAlpha >= 0 ? hoverAlpha : variant.hoverAlpha; }
    public void setHoverAlpha(float v) { this.hoverAlpha = v; repaint(); }

    public float getPressAlpha() { return pressAlpha; }
    public void setPressAlpha(float v) { this.pressAlpha = v; repaint(); }

    public double getHoverEaseIn() { return hoverEaseIn; }
    public void setHoverEaseIn(double v) { this.hoverEaseIn = clampEase(v); }

    public double getHoverEaseOut() { return hoverEaseOut; }
    public void setHoverEaseOut(double v) { this.hoverEaseOut = clampEase(v); }

    public double getPressEase() { return pressEase; }
    public void setPressEase(double v) { this.pressEase = clampEase(v); }

    public double getFocusEase() { return focusEase; }
    public void setFocusEase(double v) { this.focusEase = clampEase(v); }

    // ============================================================== Helfer

    private Color particleA() {
        return particleColorA != null ? particleColorA : variant.particleA;
    }

    private Color particleB() {
        return particleColorB != null ? particleColorB : variant.particleB;
    }

    private Color chargeColorEff() {
        return chargeColor != null ? chargeColor : particleA();
    }

    private static double clampEase(double v) {
        return v < 0.02 ? 0.02 : (v > 1.0 ? 1.0 : v);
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

    /** Ausbreitender Ring nach der Zündung. */
    private static final class Shockwave {
        double radius, maxRadius;
        float  alpha;
    }
}
