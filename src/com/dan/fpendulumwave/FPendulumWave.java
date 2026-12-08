package com.dan.fpendulumwave;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.*;

/**
 * FPendulumWave — Pendelwelle im F-Style (Laboratory Dark Look).
 * <p>
 * Eine Reihe an Fäden aufgehängter Glaskugeln, deren Seillängen so abgestuft
 * sind, dass ihre Schwingungszahlen je Zyklus aufeinanderfolgende ganze Zahlen
 * bilden. Dadurch durchläuft die Reihe hypnotische Phasen — alle synchron, dann
 * eine wandernde Welle, eine Schlange, scheinbares Chaos und schließlich wieder
 * synchron. Nach der Zykluszeit wiederholt sich alles exakt.
 *
 * <h3>Physik</h3>
 * Jedes Pendel schwingt harmonisch: {@code θ(t) = A·cos(2π·f·t)}. Die
 * Frequenzen {@code f_i} stammen aus dem Model (siehe
 * {@link DefaultFPendulumWaveModel}) und sind so gewählt, dass sich das Muster
 * periodisch schließt. Die Seillängen aus dem Model werden hier linear auf den
 * verfügbaren vertikalen Platz skaliert; die für das Muster entscheidenden
 * <i>Längenverhältnisse</i> bleiben dabei erhalten.
 *
 * <h3>Bedienung</h3>
 * <b>Klick</b> setzt die Welle auf {@code t = 0} zurück (alle Pendel maximal
 * ausgelenkt, Startphase) und startet sie neu.
 *
 * Alle Grafiken sind programmatisch gemalt (keine Bild-Assets). Ein einziger
 * 16&nbsp;ms-{@link javax.swing.Timer} treibt die Animation.
 * Zielkompatibilität: Java&nbsp;8 ({@code --release 8}).
 *
 * @author com.dan
 */
public class FPendulumWave extends JComponent {

    // ── Glas-Identität (F-Style) ────────────────────────────────────────
    private static final Color GLASS_RIM       = new Color(140, 200, 255, 150);
    private static final Color GLASS_HIGHLIGHT = new Color(255, 255, 255, 210);

    // ── Bean-Properties ─────────────────────────────────────────────────
    private FPendulumWaveModel model;
    private FPendulumWavePreset preset = FPendulumWavePreset.LABORATORY_DARK;
    private double  amplitudeDeg    = 26.0;    // maximale Auslenkung in Grad
    private double  timeScale       = 1.0;     // Zeitraffer/-lupe
    private float   ballRadiusScale = 1.0f;    // Kugelgröße relativ zum Automatikwert
    private float   ballShine       = 1.0f;    // Glanzstärke 0..2
    private float   rimStrokeWidth  = 1.4f;
    private boolean stringsVisible  = true;    // Fäden zeichnen
    private boolean pivotBarVisible = true;    // Aufhängebalken zeichnen
    private boolean glowTrails      = true;    // Puls-Glow beim Nulldurchgang
    private boolean phaseLabelVisible = false; // Zyklus-Fortschritt einblenden
    private boolean animated        = true;

    // ── Laufzeit ────────────────────────────────────────────────────────
    private double elapsed = 0.0;              // Sekunden seit Start
    private long   lastNanos = 0L;             // für echte Delta-Zeit
    private Timer  timer;

    // ── Layout (aus Komponentengröße abgeleitet) ────────────────────────
    private double pivotY;        // y der Aufhängelinie
    private double rowLeft;       // x des ersten Aufhängepunkts
    private double rowStep;       // horizontaler Abstand der Aufhängepunkte
    private double maxRenderLen;  // längster Faden in Pixeln
    private double minRenderLen;  // kürzester Faden in Pixeln
    private double ballRadius;    // Kugelradius in Pixeln

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            revalidate();
            repaint();
        }
    };

    // ── Konstruktoren ───────────────────────────────────────────────────

    /** Erstellt eine Pendelwelle mit 15 Pendeln im Standard-Farbschema. */
    public FPendulumWave() {
        this(15);
    }

    /**
     * @param pendulumCount gewünschte Pendelanzahl (wird auf 2..40 begrenzt)
     */
    public FPendulumWave(int pendulumCount) {
        setOpaque(false);
        setPreferredSize(new Dimension(640, 420));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        DefaultFPendulumWaveModel m = new DefaultFPendulumWaveModel(pendulumCount);
        m.applyPreset(preset);
        setModel(m);

        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { restart(); }
        });

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { step(); }
        });
        timer.setCoalesce(true);

        restart();
        if (animated) {
            timer.start();
        }
    }

    // ── Steuerung ───────────────────────────────────────────────────────

    /** Setzt die Welle auf {@code t = 0} zurück und startet sie neu. */
    public final void restart() {
        seek(0.0);
        ensureRunning();
    }

    /**
     * Setzt die Welle deterministisch auf den Zeitpunkt {@code seconds} seit
     * Zyklusbeginn — ohne den Animations-Timer. Nützlich für Standbilder, zum
     * Anspringen einer bestimmten Phase oder für Tests. Die Auslenkung jedes
     * Pendels wird gemäß {@code θ(t) = A·cos(2π·f·t)} gesetzt.
     *
     * @param seconds Zeit seit Zyklusbeginn (darf beliebig groß sein)
     */
    public final void seek(double seconds) {
        elapsed = seconds;
        lastNanos = 0L;
        double amp = Math.toRadians(amplitudeDeg);
        int n = getCount();
        for (int i = 0; i < n; i++) {
            FWavePendulum p = model.getPendulum(i);
            p.theta = amp * Math.cos(2.0 * Math.PI * p.frequency * seconds);
            p.swingGlow = 0f;
            p.lastSign = p.theta > 0 ? 1 : (p.theta < 0 ? -1 : 0);
        }
        repaint();
    }

    private void ensureRunning() {
        if (timer != null && animated && !timer.isRunning()) {
            lastNanos = 0L;
            timer.start();
        }
    }

    // ── Animations-Schritt ──────────────────────────────────────────────

    private void step() {
        long now = System.nanoTime();
        double dt;
        if (lastNanos == 0L) {
            dt = 0.016;                       // erster Frame
        } else {
            dt = (now - lastNanos) / 1.0e9;
            if (dt > 0.1) dt = 0.1;           // Sprünge (z. B. nach Pause) begrenzen
        }
        lastNanos = now;

        elapsed += dt * timeScale;

        double amp = Math.toRadians(amplitudeDeg);
        int n = getCount();
        for (int i = 0; i < n; i++) {
            FWavePendulum p = model.getPendulum(i);
            double phase = 2.0 * Math.PI * p.frequency * elapsed;
            double newTheta = amp * Math.cos(phase);

            // Nulldurchgang erkennen -> Puls-Glow setzen
            if (glowTrails) {
                int sign = newTheta > 0 ? 1 : (newTheta < 0 ? -1 : 0);
                if (sign != 0 && p.lastSign != 0 && sign != p.lastSign) {
                    p.swingGlow = 1.0f;       // beim Durchschwingen (schnellster Punkt)
                }
                if (sign != 0) p.lastSign = sign;
                if (p.swingGlow > 0f) {
                    p.swingGlow = Math.max(0f, p.swingGlow - (float) (dt * 2.6));
                }
            } else {
                p.swingGlow = 0f;
            }

            p.theta = newTheta;
        }

        repaint();
    }

    // ── Layout ──────────────────────────────────────────────────────────

    /**
     * Berechnet Aufhängelinie, horizontale Abstände, Fadenlängen (skaliert) und
     * Kugelradius aus der aktuellen Komponentengröße. Reine Berechnung — löst
     * kein Repaint aus.
     */
    private void computeLayout() {
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        int n = getCount();

        double padX = w * 0.06;
        pivotY = h * 0.10;

        rowLeft = padX;
        rowStep = n > 1 ? (w - 2 * padX) / (n - 1) : 0;

        // Kugelradius: passt zwischen die Aufhängepunkte, aber gedeckelt
        double byStep = rowStep * 0.42;
        double byHeight = h * 0.030;
        ballRadius = Math.max(2.0, Math.min(byStep, Math.max(byHeight, h * 0.022)))
                     * ballRadiusScale;
        ballRadius = Math.max(2.0, ballRadius);

        // Fadenlängen aus dem Model (physikalische Verhältnisse) auf den
        // verfügbaren vertikalen Raum skalieren
        double physMin = Double.MAX_VALUE, physMax = -Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            double L = model.getPendulum(i).length;
            physMin = Math.min(physMin, L);
            physMax = Math.max(physMax, L);
        }
        if (physMax <= 0) { physMax = 1; physMin = 0; }

        double bottomMargin = ballRadius + h * 0.04;
        maxRenderLen = h - pivotY - bottomMargin;
        if (maxRenderLen < ballRadius * 3) maxRenderLen = ballRadius * 3;
        // kürzester Faden bekommt einen Mindestanteil, damit die kurzen Pendel
        // nicht auf dem Balken kleben
        minRenderLen = maxRenderLen * 0.45;
    }

    /** Skaliert die physikalische Länge von Pendel {@code i} auf Render-Pixel. */
    private double renderLength(int i, int n) {
        double L = model.getPendulum(i).length;
        double physMin = model.getPendulum(n - 1).length;   // kürzestes (schnellstes)
        double physMax = model.getPendulum(0).length;       // längstes (langsamstes)
        if (physMax <= physMin) return maxRenderLen;
        double t = (L - physMin) / (physMax - physMin);      // 0..1
        return minRenderLen + t * (maxRenderLen - minRenderLen);
    }

    private double pivotX(int i) { return rowLeft + i * rowStep; }

    /**
     * @param index Pendelindex
     * @return die aktuell gerenderte (auf den Platz skalierte) Fadenlänge in Pixeln
     */
    public double getStringLengthPixels(int index) {
        computeLayout();
        return renderLength(index, getCount());
    }

    /** @return der aktuelle Kugelradius in Pixeln (aus dem Layout abgeleitet). */
    public double getBallRadiusPixels() {
        computeLayout();
        return ballRadius;
    }

    // ── Painting ────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,      RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        computeLayout();
        int n = getCount();

        if (pivotBarVisible) drawPivotBar(g2, n);   // 1. Aufhängebalken
        if (stringsVisible)  drawStrings(g2, n);    // 2. Fäden
        for (int i = 0; i < n; i++) {               // 3. Glaskugeln
            drawBall(g2, i, n);
        }
        if (phaseLabelVisible) drawPhaseLabel(g2);  // 4. Zyklus-Fortschritt

        g2.dispose();
    }

    // 1. Aufhängebalken mit Pivot-Knöpfen
    private void drawPivotBar(Graphics2D g2, int n) {
        double barH = Math.max(4.0, ballRadius * 0.8);
        double barY = pivotY - barH;
        double left = rowLeft - ballRadius;
        double right = pivotX(n - 1) + ballRadius;
        double barW = right - left;

        RoundRectangle2D bar = new RoundRectangle2D.Double(
                left, barY, barW, barH, barH * 0.5, barH * 0.5);
        g2.setPaint(new GradientPaint(
                0, (float) barY,          preset.getRigColorTop(),
                0, (float) (barY + barH), preset.getRigColorBottom()));
        g2.fill(bar);
        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(alpha(GLASS_RIM, 90));
        g2.draw(bar);

        // Glanzkante
        g2.setStroke(new BasicStroke(1.0f));
        g2.setColor(new Color(255, 255, 255, 40));
        g2.draw(new Line2D.Double(left + barH * 0.5, barY + 1.5,
                                  right - barH * 0.5, barY + 1.5));

        // Aufhängeknöpfe
        for (int i = 0; i < n; i++) {
            double kx = pivotX(i);
            double kr = Math.max(0.8, ballRadius * 0.14);
            g2.setColor(alpha(preset.getStringColor(), 210));
            g2.fill(new Ellipse2D.Double(kx - kr, pivotY - kr, kr * 2, kr * 2));
        }
    }

    // 2. Fäden — dünne Glasfäden vom Pivot zur Kugel
    private void drawStrings(Graphics2D g2, int n) {
        g2.setStroke(new BasicStroke(Math.max(0.6f, (float) (ballRadius * 0.06)),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < n; i++) {
            FWavePendulum p = model.getPendulum(i);
            double L = renderLength(i, n);
            double px = pivotX(i);
            double bx = px + L * Math.sin(p.theta);
            double by = pivotY + L * Math.cos(p.theta);
            g2.setColor(preset.getStringColor());
            g2.draw(new Line2D.Double(px, pivotY, bx, by));
        }
    }

    // 3. Glaskugel — radialer Gradient, Rim, Glanz, Puls-Glow
    private void drawBall(Graphics2D g2, int index, int n) {
        FWavePendulum p = model.getPendulum(index);
        double L = renderLength(index, n);
        double px = pivotX(index);
        double cx = px + L * Math.sin(p.theta);
        double cy = pivotY + L * Math.cos(p.theta);
        double r  = ballRadius;
        Color base = p.color != null ? p.color : Color.GRAY;

        // Puls-Glow beim Nulldurchgang (Halo hinter der Kugel)
        if (glowTrails && p.swingGlow > 0.01f) {
            Color glow = preset.getGlowColor();
            double gr = r * (1.5 + p.swingGlow * 0.8);
            RadialGradientPaint halo = new RadialGradientPaint(
                new Point2D.Double(cx, cy), (float) gr,
                new float[]{ 0.45f, 0.75f, 1f },
                new Color[]{ alpha(glow, (int) (130 * p.swingGlow)),
                             alpha(glow, (int) (55 * p.swingGlow)),
                             alpha(glow, 0) });
            g2.setPaint(halo);
            g2.fill(new Ellipse2D.Double(cx - gr, cy - gr, gr * 2, gr * 2));
        }

        Ellipse2D sphere = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);

        // Kugelkörper: Licht von oben links, Abdunklung zur Silhouette
        Color lit  = lighten(base, 0.72f);
        Color mid  = base;
        Color dark = darken(base, 0.55f);
        Color edge = darken(base, 0.72f);
        RadialGradientPaint body = new RadialGradientPaint(
            new Point2D.Double(cx, cy), (float) r,
            new Point2D.Double(cx - r * 0.34, cy - r * 0.38),
            new float[]{ 0f, 0.42f, 0.84f, 1f },
            new Color[]{ lit, mid, dark, edge },
            MultipleGradientPaint.CycleMethod.NO_CYCLE);
        g2.setPaint(body);
        g2.fill(sphere);

        // Umgebungs-Reflex unten rechts
        Shape oldClip = g2.getClip();
        g2.clip(sphere);
        RadialGradientPaint bounce = new RadialGradientPaint(
            new Point2D.Double(cx + r * 0.45, cy + r * 0.55), (float) (r * 0.9),
            new float[]{ 0f, 1f },
            new Color[]{ alpha(lighten(base, 0.5f), (int) (100 * ballShine)),
                         alpha(base, 0) });
        g2.setPaint(bounce);
        g2.fill(sphere);
        g2.setClip(oldClip);

        // Glasrand
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.setColor(GLASS_RIM);
        g2.draw(sphere);

        // Glanzlicht oben links
        if (ballShine > 0f && r > 3) {
            double hw = r * 0.5, hh = r * 0.34;
            double hx = cx - r * 0.32, hy = cy - r * 0.44;
            AffineTransform old = g2.getTransform();
            g2.rotate(Math.toRadians(-28), hx, hy);
            RadialGradientPaint shine = new RadialGradientPaint(
                new Point2D.Double(hx, hy), (float) Math.max(1.0, hw / 2),
                new float[]{ 0f, 0.55f, 1f },
                new Color[]{ alpha(GLASS_HIGHLIGHT, (int) (200 * ballShine)),
                             alpha(GLASS_HIGHLIGHT, (int) (70 * ballShine)),
                             alpha(GLASS_HIGHLIGHT, 0) });
            g2.setPaint(shine);
            g2.fill(new Ellipse2D.Double(hx - hw / 2, hy - hh / 2, hw, hh));
            g2.setTransform(old);

            // harter Glanzpunkt
            double dr = r * 0.12;
            double dx = cx - r * 0.4, dy = cy - r * 0.42;
            g2.setColor(alpha(Color.WHITE, (int) (215 * ballShine)));
            g2.fill(new Ellipse2D.Double(dx - dr, dy - dr, dr * 2, dr * 2));
        }
    }

    // 4. Zyklus-Fortschritt (kleine Leiste oben rechts)
    private void drawPhaseLabel(Graphics2D g2) {
        double cyc = model.getCycleSeconds();
        double frac = cyc > 0 ? (elapsed % cyc) / cyc : 0;

        double mw = getWidth() * 0.22;
        double mh = Math.max(4.0, getHeight() * 0.012);
        double mx = getWidth() - mw - 14;
        double my = 12;

        RoundRectangle2D track = new RoundRectangle2D.Double(mx, my, mw, mh, mh, mh);
        g2.setColor(new Color(0, 0, 0, 90));
        g2.fill(track);
        g2.setStroke(new BasicStroke(1.0f));
        g2.setColor(alpha(GLASS_RIM, 70));
        g2.draw(track);

        if (frac > 0.001) {
            Shape oldClip = g2.getClip();
            g2.clip(track);
            g2.setPaint(new GradientPaint(
                (float) mx, 0, preset.getBallColor(0, getCount()),
                (float) (mx + mw), 0, preset.getGlowColor()));
            g2.fill(new RoundRectangle2D.Double(mx, my, mw * frac, mh, mh, mh));
            g2.setClip(oldClip);
        }
    }

    // ── Farbhelfer ──────────────────────────────────────────────────────

    private static Color alpha(Color c, int a) {
        int v = Math.max(0, Math.min(255, a));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), v);
    }

    private static Color lighten(Color c, float amt) {
        float t = Math.max(0f, Math.min(1f, amt));
        return new Color(
            (int) (c.getRed()   + (255 - c.getRed())   * t),
            (int) (c.getGreen() + (255 - c.getGreen()) * t),
            (int) (c.getBlue()  + (255 - c.getBlue())  * t),
            c.getAlpha());
    }

    private static Color darken(Color c, float amt) {
        float t = Math.max(0f, Math.min(1f, amt));
        return new Color(
            (int) (c.getRed()   * (1 - t)),
            (int) (c.getGreen() * (1 - t)),
            (int) (c.getBlue()  * (1 - t)),
            c.getAlpha());
    }

    // ── Model-Zugriff ───────────────────────────────────────────────────

    private int getCount() { return model.getPendulumCount(); }

    public FPendulumWaveModel getModel() { return model; }

    /** Setzt das Datenmodell; das alte wird sauber abgemeldet. */
    public void setModel(FPendulumWaveModel m) {
        if (m == null) return;
        if (model != null) model.removePropertyChangeListener(modelListener);
        model = m;
        model.addPropertyChangeListener(modelListener);
        revalidate();
        repaint();
    }

    /** @return aktuell verstrichene Zeit seit dem letzten Start (Sekunden). */
    public double getElapsedSeconds() { return elapsed; }

    /** @return Zyklus-Fortschritt 0..1 (0 = synchroner Start). */
    public double getCycleFraction() {
        double cyc = model.getCycleSeconds();
        return cyc > 0 ? (elapsed % cyc) / cyc : 0;
    }

    // ── JavaBean-Getter/Setter ──────────────────────────────────────────

    public FPendulumWavePreset getPreset() { return preset; }
    public void setPreset(FPendulumWavePreset p) {
        if (p == null) return;
        preset = p;
        if (model != null) model.applyPreset(p);
        repaint();
    }

    public int getPendulumCount() { return model != null ? model.getPendulumCount() : 0; }
    public void setPendulumCount(int n) {
        if (model != null) model.setPendulumCount(n);
        restart();
    }

    public double getCycleSeconds() { return model != null ? model.getCycleSeconds() : 0; }
    public void setCycleSeconds(double s) {
        if (model != null) model.setCycleSeconds(s);
        restart();
    }

    public int getBaseOscillations() { return model != null ? model.getBaseOscillations() : 0; }
    public void setBaseOscillations(int o) {
        if (model != null) model.setBaseOscillations(o);
        restart();
    }

    public double getAmplitudeDeg()          { return amplitudeDeg; }
    public void setAmplitudeDeg(double d)     { amplitudeDeg = Math.max(2.0, Math.min(80.0, d)); repaint(); }

    public double getTimeScale()             { return timeScale; }
    public void setTimeScale(double v)        { timeScale = Math.max(0.05, Math.min(10.0, v)); }

    public float getBallRadiusScale()        { return ballRadiusScale; }
    public void setBallRadiusScale(float v)   { ballRadiusScale = Math.max(0.2f, Math.min(3.0f, v)); repaint(); }

    public float getBallShine()              { return ballShine; }
    public void setBallShine(float v)         { ballShine = Math.max(0f, Math.min(2f, v)); repaint(); }

    public float getRimStrokeWidth()         { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v)    { rimStrokeWidth = Math.max(0.2f, Math.min(6f, v)); repaint(); }

    public boolean isStringsVisible()        { return stringsVisible; }
    public void setStringsVisible(boolean b)  { stringsVisible = b; repaint(); }

    public boolean isPivotBarVisible()       { return pivotBarVisible; }
    public void setPivotBarVisible(boolean b) { pivotBarVisible = b; repaint(); }

    public boolean isGlowTrails()            { return glowTrails; }
    public void setGlowTrails(boolean b)      { glowTrails = b; repaint(); }

    public boolean isPhaseLabelVisible()       { return phaseLabelVisible; }
    public void setPhaseLabelVisible(boolean b) { phaseLabelVisible = b; repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (b) ensureRunning();
        else if (timer != null) timer.stop();
    }
}
