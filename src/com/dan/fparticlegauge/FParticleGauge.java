package com.dan.fparticlegauge;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGlowBuffer;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Rundinstrument im F-Stil, dessen Füllstand aus einem <b>Strom leuchtender
 * Partikel</b> besteht.
 *
 * <p>Statt eines Balkens zirkulieren tausende Partikel in einem Glaskanal.
 * {@link FParticleGaugeModel#getValue() value} bestimmt, wie weit der Bogen
 * belegt ist und wie viele Partikel leuchten;
 * {@link FParticleGaugeModel#getFlowRate() flowRate} unabhängig davon, wie
 * schnell und unruhig sie strömen. Mit steigender &bdquo;Hitze&ldquo; aus beidem
 * werden sie heller, größer und wandern turbulenter durch den Kanal, während
 * ihre Farbe von kühl nach warm kippt.</p>
 *
 * <p>Der Füllstand hängt an einer Feder: springt der Wert, schwappt der
 * Meniskus über das Ziel hinaus und die Partikel bekommen einen
 * Geschwindigkeitsstoß. Beim Wechsel in eine Alarmzone läuft eine Schockwelle
 * durch den Ring.</p>
 *
 * <p>Gerendert werden die Partikel nicht einzeln über {@code Graphics2D},
 * sondern additiv in einen {@link FGlowBuffer} &mdash; siehe dort zur
 * Begründung.</p>
 *
 * <pre>{@code
 * DefaultFParticleGaugeModel m = new DefaultFParticleGaugeModel(0, 250, 148);
 * m.setUnit("bar");
 * m.addZone(FGaugeZone.normal(0, 170));
 * m.addZone(FGaugeZone.alarm(215, 250));
 *
 * FParticleGauge g = new FParticleGauge(m);
 * FParticleGaugeStyler.reactor().apply(g);
 * }</pre>
 *
 * @author com.dan
 */
public class FParticleGauge extends JComponent {

    // ================================================================= Farben

    private Color trackColor      = new Color(0x0E, 0x16, 0x1F);
    private Color trackRimColor   = new Color(140, 200, 255, 90);
    private Color coolColor       = new Color(0x00, 0xB5, 0xAD);
    private Color hotColor        = new Color(0xFF, 0xE9, 0xC2);
    private Color glowColor       = new Color(0x00, 0xB5, 0xAD, 120);
    private Color meniscusColor   = new Color(0xEA, 0xFB, 0xFF);
    private Color tickColor       = new Color(140, 200, 255, 120);
    private Color tickLabelColor  = new Color(0x8F, 0xA9, 0xB6);
    private Color valueTextColor  = new Color(0xEA, 0xFB, 0xFF);
    private Color unitTextColor   = new Color(0x8F, 0xA9, 0xB6);
    private Color glassHighlight  = new Color(255, 255, 255, 110);
    private Color shadowColor     = new Color(0, 0, 0, 90);

    // ============================================================= Geometrie

    private int   padding           = 18;
    private int   bandThickness     = 26;
    private int   tickLength        = 7;
    private int   tickLabelGap      = 6;
    private int   majorTicks        = 8;
    private int   minorTicksPerMajor = 4;
    private int   zoneRingThickness = 5;
    private int   zoneRingGap       = 5;
    private float rimStrokeWidth    = 1.6f;

    // ============================================================= Animation

    private double valueStiffness = 0.115;
    private double valueDamping   = 0.360;
    private double flowEase       = 0.060;
    private int    particleCount  = 1200;
    private double particleSpeed  = 0.0016;
    private double particleSize   = 2.0;
    private double glowSpread     = 3.2;
    private double glowIntensity  = 0.55;
    private double turbulence     = 0.22;
    private double edgeSoftness   = 0.035;
    private double edgeJitter     = 0.016;
    private double sloshFactor    = 9.0;
    private double wobbleFreq     = 26.0;

    // ================================================================= Flags

    private boolean animated         = true;
    private boolean glowEnabled      = true;
    private boolean ticksVisible     = true;
    private boolean tickLabelsVisible = true;
    private boolean readoutVisible   = true;
    private boolean zoneRingVisible  = true;
    private boolean trackVisible     = true;
    private boolean meniscusVisible  = true;
    private boolean interactive      = false;

    private FGaugeShape shape = FGaugeShape.ARC_270;
    private FGaugeLabelFormatter labelFormatter = new FDecimalGaugeFormatter();

    // ================================================================= Daten

    private FParticleGaugeModel model;

    private final CopyOnWriteArrayList<FParticleGaugeListener> listeners =
            new CopyOnWriteArrayList<FParticleGaugeListener>();

    // ================================================================ Zustand

    // Partikel als parallele Arrays — kein Objekt-Overhead bei >1000 Stück
    private double[] pt;      // Position entlang des Bogens, 0..1
    private double[] pu;      // radiale Lage im Kanal, 0..1
    private double[] pSpeed;  // individueller Geschwindigkeitsfaktor
    private double[] pPhase;  // Phase der radialen Schwingung
    private double[] pSize;   // individueller Größenfaktor
    private double[] pTint;   // Farbjitter
    private double[] pEdge;   // Versatz am Meniskus

    private double fillAnim, fillVel;
    private double flowAnim;
    private double zoneHeat;
    private double heat;
    private double slosh;
    private int    frame;
    private boolean settledFired = true;

    private FGaugeZone currentZone;
    private double shockR, shockLife;

    private final FGlowBuffer glow = new FGlowBuffer();

    // gecachte Bogen-Geometrie
    private double cx, cy, rOuter, rInner;
    private Path2D.Double trackBand;
    private int lastW = -1, lastH = -1;
    private FGaugeShape lastShape;

    private Timer timer;
    private final Random rnd = new Random(20260729L);
    private final ModelBridge bridge = new ModelBridge();

    // ================================================================ Aufbau

    public FParticleGauge() {
        setOpaque(false);
        setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        setModel(DefaultFParticleGaugeModel.sample());
        seedParticles();
        installInput();
        fillAnim = normalizedValue();
        flowAnim = model == null ? 0 : model.getFlowRate();
    }

    public FParticleGauge(FParticleGaugeModel model) {
        this();
        setModel(model);
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { dragTo(e); }
            @Override public void mouseDragged(MouseEvent e)  { dragTo(e); }

            private void dragTo(MouseEvent e) {
                if (!interactive || model == null) return;
                double t = tAt(e.getX(), e.getY());
                if (t < 0) return;
                setValue(model.getMinimum()
                        + t * (model.getMaximum() - model.getMinimum()));
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
    }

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

    // ================================================================= Model

    public FParticleGaugeModel getModel() { return model; }

    public void setModel(FParticleGaugeModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(bridge);
        this.model = m;
        if (this.model != null) this.model.addPropertyChangeListener(bridge);
        currentZone = m == null ? null : m.getZoneFor(m.getValue());
        settledFired = false;
        ensureRunning();
        repaint();
    }

    private class ModelBridge implements PropertyChangeListener {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            settledFired = false;
            ensureRunning();
            repaint();
        }
    }

    /** Kurzweg: setzt den Wert im Model (nur bei {@link DefaultFParticleGaugeModel}). */
    public void setValue(double v) {
        if (model instanceof DefaultFParticleGaugeModel) {
            double old = model.getValue();
            ((DefaultFParticleGaugeModel) model).setValue(v);
            double now = model.getValue();
            if (old != now) fireValueChanged(old, now);
        }
    }

    public double getValue() { return model == null ? 0 : model.getValue(); }

    /** Kurzweg: setzt den Durchsatz im Model. */
    public void setFlowRate(double f) {
        if (model instanceof DefaultFParticleGaugeModel) {
            ((DefaultFParticleGaugeModel) model).setFlowRate(f);
            ensureRunning();
        }
    }

    public double getFlowRate() { return model == null ? 0 : model.getFlowRate(); }

    /** Der animierte Anzeigewert &mdash; folgt dem Ziel mit Federverzögerung. */
    public double getDisplayValue() {
        if (model == null) return 0;
        return model.getMinimum() + fillAnim * (model.getMaximum() - model.getMinimum());
    }

    /** Aktuell aktive Zone oder {@code null}. */
    public FGaugeZone getCurrentZone() { return currentZone; }

    private double normalizedValue() {
        if (model == null) return 0;
        double span = model.getMaximum() - model.getMinimum();
        if (Math.abs(span) < 1e-9) return 0;
        return clamp((model.getValue() - model.getMinimum()) / span, 0, 1);
    }

    // ============================================================== Partikel

    private void seedParticles() {
        int n = Math.max(0, particleCount);
        pt = new double[n];
        pu = new double[n];
        pSpeed = new double[n];
        pPhase = new double[n];
        pSize = new double[n];
        pTint = new double[n];
        pEdge = new double[n];
        for (int i = 0; i < n; i++) {
            pt[i] = rnd.nextDouble();
            // zur Kanalmitte hin verdichtet: Mittelwert zweier Zufallszahlen
            pu[i] = (rnd.nextDouble() + rnd.nextDouble()) * 0.5;
            pSpeed[i] = 0.55 + rnd.nextDouble() * 0.90;
            pPhase[i] = rnd.nextDouble() * Math.PI * 2;
            pSize[i] = 0.55 + rnd.nextDouble() * 0.85;
            pTint[i] = rnd.nextDouble();
            pEdge[i] = rnd.nextDouble() - 0.5;
        }
    }

    // ============================================================== Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (!animated) {
            return Math.abs(normalizedValue() - fillAnim) > 0.002
                    || Math.abs(fillVel) > 0.002;
        }
        return true;   // Partikel strömen dauerhaft
    }

    private void tick() {
        frame++;

        // --- Füllstand: Feder mit Überschwingen ---
        double target = normalizedValue();
        fillVel += (target - fillAnim) * valueStiffness - fillVel * valueDamping;
        fillAnim += fillVel;
        if (Math.abs(target - fillAnim) < 0.0012 && Math.abs(fillVel) < 0.0012) {
            fillAnim = target;
            fillVel = 0;
            if (!settledFired) {
                settledFired = true;
                fireSettled(getValue());
            }
        } else {
            settledFired = false;
        }
        fillAnim = clamp(fillAnim, -0.05, 1.08);
        slosh = clamp(fillVel * sloshFactor, -1.2, 1.2);

        // --- Durchsatz ---
        double flowTarget = model == null ? 0 : model.getFlowRate();
        flowAnim += (flowTarget - flowAnim) * flowEase;

        // --- Zone ---
        FGaugeZone z = model == null ? null : model.getZoneFor(getValue());
        if (z != currentZone) {
            FGaugeZone old = currentZone;
            currentZone = z;
            fireZoneChanged(old, z);
            if (z != null && z.isAlarm()) {
                shockR = rInner > 0 ? rInner * 0.55 : 10;
                shockLife = 1.0;
            }
        }
        double zh = currentZone == null ? 0.0 : currentZone.getHeat();
        zoneHeat += (zh - zoneHeat) * 0.06;

        heat = clamp(0.28 * clamp(fillAnim, 0, 1) + 0.42 * flowAnim + zoneHeat, 0, 1);

        // --- Partikel weiterschieben ---
        if (animated && pt != null) {
            double base = particleSpeed * (0.28 + 0.72 * flowAnim)
                    * (1.0 + Math.abs(slosh) * 0.85);
            for (int i = 0; i < pt.length; i++) {
                pt[i] += base * pSpeed[i];
                if (pt[i] >= 1.0) pt[i] -= 1.0;
                else if (pt[i] < 0.0) pt[i] += 1.0;
            }
        }

        // --- Schockwelle ---
        if (shockLife > 0) {
            shockR += Math.max(1.5, (rOuter - rInner) * 0.14);
            shockLife -= 0.035;
            if (shockLife < 0) shockLife = 0;
        }

        repaint();
        if (!needsAnimation()) timer.stop();
    }

    // =============================================================== Geometrie

    private void ensureGeometry() {
        int w = getWidth(), h = getHeight();
        if (w == lastW && h == lastH && shape == lastShape) return;
        lastW = w; lastH = h; lastShape = shape;

        double[] bb = unitBounds(shape);
        double bw = Math.max(1e-6, bb[2] - bb[0]);
        double bh = Math.max(1e-6, bb[3] - bb[1]);

        double availW = Math.max(1, w - 2.0 * padding);
        double availH = Math.max(1, h - 2.0 * padding);

        rOuter = Math.max(6.0, Math.min(availW / bw, availH / bh));
        cx = padding + (availW - bw * rOuter) / 2.0 - bb[0] * rOuter;
        cy = padding + (availH - bh * rOuter) / 2.0 - bb[1] * rOuter;

        // Platz für den Zonenring nach außen freihalten
        double ringRoom = zoneRingVisible ? zoneRingThickness + zoneRingGap : 0;
        rOuter = Math.max(6.0, rOuter - ringRoom);

        // Kanalbreite mitskalieren, damit auch winzige Instrumente lesbar bleiben
        double band = Math.min(bandThickness, rOuter * 0.42);
        rInner = Math.max(3.0, rOuter - band);

        trackBand = arcBand(rInner, rOuter, 0, 1);
        glow.resize(Math.max(1, w), Math.max(1, h));
    }

    /** Hüllrechteck des Einheitsbogens (Radius 1) in Bildschirm-Konvention. */
    private static double[] unitBounds(FGaugeShape s) {
        double a0 = s.startRad();
        double a1 = a0 + s.sweepRad();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        int steps = 360;
        for (int i = 0; i <= steps; i++) {
            double a = a0 + (a1 - a0) * i / steps;
            double x = Math.cos(a), y = Math.sin(a);
            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
        }
        return new double[]{minX, minY, maxX, maxY};
    }

    private double angleAt(double t) {
        return shape.startRad() + shape.sweepRad() * t;
    }

    /** Normierte Bogenposition unter dem Mauszeiger, oder {@code -1}. */
    private double tAt(int mx, int my) {
        ensureGeometry();
        double dx = mx - cx, dy = my - cy;
        double d = Math.sqrt(dx * dx + dy * dy);
        if (d < rInner * 0.55 || d > rOuter * 1.45) return -1;
        double a = Math.atan2(dy, dx);
        double a0 = shape.startRad();
        double sweep = shape.sweepRad();
        double rel = a - a0;
        while (rel < 0) rel += Math.PI * 2;
        while (rel > Math.PI * 2) rel -= Math.PI * 2;
        if (rel > sweep) {
            // außerhalb der Lücke: auf das nähere Ende schnappen
            double overshoot = rel - sweep;
            return overshoot < (Math.PI * 2 - sweep) / 2.0 ? 1.0 : 0.0;
        }
        return clamp(rel / sweep, 0, 1);
    }

    /** Ringsegment zwischen zwei Radien als geschlossener Pfad. */
    private Path2D.Double arcBand(double rIn, double rOut, double t0, double t1) {
        Path2D.Double p = new Path2D.Double();
        int steps = Math.max(6, (int) (Math.abs(t1 - t0) * 120));
        for (int i = 0; i <= steps; i++) {
            double t = t0 + (t1 - t0) * i / steps;
            double a = angleAt(t);
            double x = cx + Math.cos(a) * rOut, y = cy + Math.sin(a) * rOut;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        for (int i = steps; i >= 0; i--) {
            double t = t0 + (t1 - t0) * i / steps;
            double a = angleAt(t);
            p.lineTo(cx + Math.cos(a) * rIn, cy + Math.sin(a) * rIn);
        }
        p.closePath();
        return p;
    }

    // ================================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        ensureGeometry();
        if (getWidth() <= 0 || getHeight() <= 0) return;

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            paintTrack(g2);
            paintZoneRing(g2);
            paintParticles(g2);
            paintMeniscus(g2);
            paintShock(g2);
            paintTicks(g2);
            paintReadout(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintTrack(Graphics2D g2) {
        if (!trackVisible || trackBand == null) return;
        Shape band = trackBand;

        g2.setColor(shadowColor);
        Graphics2D gs = (Graphics2D) g2.create();
        gs.translate(0, 2);
        gs.fill(band);
        gs.dispose();

        g2.setColor(trackColor);
        g2.fill(band);

        // Innenschatten: dunkler Verlauf von der Kanalwand nach innen
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(cx, cy), (float) rOuter,
                new float[]{(float) clamp(rInner / rOuter, 0.01, 0.98), 1f},
                new Color[]{FColors.withAlpha(Color.BLACK, 0.45f),
                            FColors.withAlpha(Color.BLACK, 0f)}));
        g2.fill(band);

        // Glanz auf der oberen Kanalwand: schmaler Lichtbogen, auf den Kanal geclippt
        Shape oc = g2.getClip();
        g2.clip(band);
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(1.0, (rOuter - rInner) * 0.30),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(glassHighlight, 0.20f));
        double rs = rOuter - (rOuter - rInner) * 0.18;
        g2.draw(new Ellipse2D.Double(cx - rs, cy - rs, rs * 2, rs * 2));
        g2.setClip(oc);

        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(trackRimColor);
        g2.draw(band);
        g2.setStroke(os);
    }

    private void paintZoneRing(Graphics2D g2) {
        if (!zoneRingVisible || model == null) return;
        double span = model.getMaximum() - model.getMinimum();
        if (Math.abs(span) < 1e-9) return;

        double r0 = rOuter + zoneRingGap;
        double r1 = r0 + zoneRingThickness;

        for (int i = 0; i < model.getZones().size(); i++) {
            FGaugeZone z = model.getZones().get(i);
            double t0 = clamp((z.getFrom() - model.getMinimum()) / span, 0, 1);
            double t1 = clamp((z.getTo() - model.getMinimum()) / span, 0, 1);
            if (t1 - t0 < 1e-4) continue;

            boolean active = z == currentZone;
            float a = active ? 0.95f : 0.45f;
            // aktive Alarmzone pulsiert
            if (active && z.isAlarm()) {
                a = (float) (0.65 + 0.35 * Math.sin(frame * 0.12));
            }
            g2.setColor(FColors.withAlpha(z.getColor(), a));
            g2.fill(arcBand(r0, r1, t0, t1));
        }
    }

    private void paintParticles(Graphics2D g2) {
        if (pt == null || pt.length == 0) return;

        double band = rOuter - rInner;
        if (band < 0.5) return;

        glow.clear();

        // Auslenkung direkt in u-Einheiten (0..1 quer durch den Kanal)
        double turbU = turbulence * (0.22 + 0.78 * heat) * 0.5;
        double time = frame * 0.045;

        Color zoneCol = currentZone == null ? null : currentZone.getColor();
        double zoneMix = zoneHeat * 0.65;

        double edgeBase = fillAnim;
        double sizeHeat = 0.72 + 0.60 * heat;
        double intensity = glowIntensity;

        for (int i = 0; i < pt.length; i++) {
            double t = pt[i];

            // Sichtbarkeit: nur unterhalb des Meniskus, mit weicher Kante
            double edge = edgeBase + pEdge[i] * edgeJitter;
            double a = (edge - t) / edgeSoftness;
            if (a <= 0.0) continue;
            if (a > 1.0) a = 1.0;

            double u = pu[i] + Math.sin(pPhase[i] + t * wobbleFreq + time) * turbU;
            if (u < 0.02) u = 0.02;
            else if (u > 0.98) u = 0.98;

            double ang = angleAt(t);
            double r = rInner + band * u;
            double x = cx + Math.cos(ang) * r;
            double y = cy + Math.sin(ang) * r;

            double h = clamp(heat + (pTint[i] - 0.5) * 0.32, 0, 1);
            Color c = FColors.blend(coolColor, hotColor, (float) h);
            if (zoneCol != null && zoneMix > 0.01) {
                c = FColors.blend(c, zoneCol, (float) zoneMix);
            }
            int cr = c.getRed(), cg = c.getGreen(), cb = c.getBlue();

            double size = particleSize * pSize[i] * sizeHeat * (0.62 + 0.38 * a);

            if (glowEnabled) {
                glow.addDisc(x, y, size * glowSpread, cr, cg, cb, intensity * a * 0.20);
            }
            glow.addDisc(x, y, size, cr, cg, cb, intensity * a);
        }

        glow.drawTo(g2);
    }

    private void paintMeniscus(Graphics2D g2) {
        if (!meniscusVisible) return;
        double t = clamp(fillAnim, 0, 1);
        if (t <= 0.001) return;

        double ang = angleAt(t);
        double ca = Math.cos(ang), sa = Math.sin(ang);
        double x0 = cx + ca * rInner, y0 = cy + sa * rInner;
        double x1 = cx + ca * rOuter, y1 = cy + sa * rOuter;

        Stroke os = g2.getStroke();
        // weicher Lichtsaum
        g2.setStroke(new BasicStroke((float) Math.max(2f, (rOuter - rInner) * 0.16),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(meniscusColor, 0.22f));
        g2.draw(new Line2D.Double(x0, y0, x1, y1));

        // scharfe Kante
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(meniscusColor,
                (float) clamp(0.65 + 0.35 * Math.abs(slosh), 0, 1)));
        g2.draw(new Line2D.Double(x0, y0, x1, y1));
        g2.setStroke(os);

        // Leuchtpunkt in der Kanalmitte
        double mr = (rInner + rOuter) / 2.0;
        double mx = cx + ca * mr, my = cy + sa * mr;
        double gr = (rOuter - rInner) * 0.75;
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(mx, my), (float) Math.max(2, gr),
                new float[]{0f, 1f},
                new Color[]{FColors.withAlpha(meniscusColor, 0.55f),
                            FColors.withAlpha(meniscusColor, 0f)}));
        g2.fill(new Ellipse2D.Double(mx - gr, my - gr, gr * 2, gr * 2));
    }

    private void paintShock(Graphics2D g2) {
        if (shockLife <= 0) return;
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(1f, 4f * shockLife)));
        Color c = currentZone != null ? currentZone.getColor() : hotColor;
        g2.setColor(FColors.withAlpha(c, (float) (shockLife * 0.55)));
        g2.draw(new Ellipse2D.Double(cx - shockR, cy - shockR, shockR * 2, shockR * 2));
        g2.setStroke(os);
    }

    private void paintTicks(Graphics2D g2) {
        if (!ticksVisible || model == null || majorTicks <= 0) return;
        double span = model.getMaximum() - model.getMinimum();

        Stroke os = g2.getStroke();
        Font tickFont = getFont();
        FontMetrics fm = g2.getFontMetrics(tickFont);
        g2.setFont(tickFont);

        int total = majorTicks * Math.max(1, minorTicksPerMajor);
        for (int i = 0; i <= total; i++) {
            boolean major = i % Math.max(1, minorTicksPerMajor) == 0;
            double t = (double) i / total;
            if (shape.isClosed() && i == total) break;   // Ende = Anfang

            double ang = angleAt(t);
            double ca = Math.cos(ang), sa = Math.sin(ang);
            double len = major ? tickLength : tickLength * 0.5;
            double r0 = rInner - 3;
            double r1 = r0 - len;

            g2.setStroke(new BasicStroke(major ? 1.7f : 1.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(tickColor, major ? 1f : 0.55f));
            g2.draw(new Line2D.Double(cx + ca * r0, cy + sa * r0,
                                      cx + ca * r1, cy + sa * r1));

            if (major && tickLabelsVisible) {
                String s = labelFormatter.format(this,
                        model.getMinimum() + span * t, true);
                double lr = r1 - tickLabelGap;
                double lx = cx + ca * lr;
                double ly = cy + sa * lr;
                g2.setColor(tickLabelColor);
                g2.drawString(s,
                        (float) (lx - fm.stringWidth(s) / 2.0),
                        (float) (ly + fm.getAscent() * 0.36));
            }
        }
        g2.setStroke(os);
    }

    private void paintReadout(Graphics2D g2) {
        if (!readoutVisible || model == null) return;

        String val = labelFormatter.format(this, getDisplayValue(), false);
        String unit = model.getUnit();

        FTheme th = FTheme.getInstance();
        Font big = th.getFont(FFontRole.DISPLAY)
                .deriveFont(Font.BOLD, (float) Math.max(14.0, rInner * 0.46));
        FontMetrics fmBig = g2.getFontMetrics(big);

        double baseY;
        if (shape == FGaugeShape.ARC_180) {
            baseY = cy - rInner * 0.22;              // Mitte liegt am unteren Rand
        } else if (shape.hasBottomGap()) {
            baseY = cy + rInner * 0.10;
        } else {
            baseY = cy + fmBig.getAscent() * 0.34;
        }

        // Leuchthof hinter der Zahl, Intensität folgt der Hitze
        double gr = fmBig.getHeight() * 1.15;
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(cx, baseY - fmBig.getAscent() * 0.32), (float) gr,
                new float[]{0f, 1f},
                new Color[]{FColors.withAlpha(glowColor, (float) (0.25 + 0.35 * heat)),
                            FColors.withAlpha(glowColor, 0f)}));
        g2.fill(new Ellipse2D.Double(cx - gr, baseY - fmBig.getAscent() * 0.32 - gr,
                gr * 2, gr * 2));

        g2.setFont(big);
        g2.setColor(valueTextColor);
        g2.drawString(val, (float) (cx - fmBig.stringWidth(val) / 2.0), (float) baseY);

        if (unit != null && unit.length() > 0) {
            Font small = th.getFont(FFontRole.LABEL);
            FontMetrics fmS = g2.getFontMetrics(small);
            g2.setFont(small);
            g2.setColor(unitTextColor);
            g2.drawString(unit, (float) (cx - fmS.stringWidth(unit) / 2.0),
                    (float) (baseY + fmS.getHeight() * 0.95));
        }

        // Zonenname unter der Einheit
        if (currentZone != null && currentZone.getLabel().length() > 0) {
            Font small = th.getFont(FFontRole.CAPTION);
            FontMetrics fmS = g2.getFontMetrics(small);
            g2.setFont(small);
            g2.setColor(FColors.withAlpha(currentZone.getColor(), 0.95f));
            String s = currentZone.getLabel();
            g2.drawString(s, (float) (cx - fmS.stringWidth(s) / 2.0),
                    (float) (baseY + fmS.getHeight() * 2.15));
        }
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // =============================================================== Maße

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        int d = 260;
        return new Dimension(d, shape == FGaugeShape.ARC_180 ? d / 2 + 40 : d);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(90, 70);
    }

    // ================================================================ Listener

    public void addParticleGaugeListener(FParticleGaugeListener l) {
        if (l != null) listeners.addIfAbsent(l);
    }

    public void removeParticleGaugeListener(FParticleGaugeListener l) {
        listeners.remove(l);
    }

    private void fireValueChanged(double o, double n) {
        for (FParticleGaugeListener l : listeners) l.valueChanged(this, o, n);
    }

    private void fireZoneChanged(FGaugeZone f, FGaugeZone t) {
        for (FParticleGaugeListener l : listeners) l.zoneChanged(this, f, t);
    }

    private void fireSettled(double v) {
        for (FParticleGaugeListener l : listeners) l.settled(this, v);
    }

    // ============================================================== Properties

    public FGaugeShape getShape() { return shape; }
    public void setShape(FGaugeShape s) {
        if (s == null) return;
        this.shape = s;
        lastShape = null;
        revalidate();
        repaint();
    }

    public FGaugeLabelFormatter getLabelFormatter() { return labelFormatter; }
    public void setLabelFormatter(FGaugeLabelFormatter f) {
        if (f != null) { this.labelFormatter = f; repaint(); }
    }

    public Color getTrackColor() { return trackColor; }
    public void setTrackColor(Color c) { this.trackColor = c; repaint(); }

    public Color getTrackRimColor() { return trackRimColor; }
    public void setTrackRimColor(Color c) { this.trackRimColor = c; repaint(); }

    public Color getCoolColor() { return coolColor; }
    public void setCoolColor(Color c) { this.coolColor = c; repaint(); }

    public Color getHotColor() { return hotColor; }
    public void setHotColor(Color c) { this.hotColor = c; repaint(); }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { this.glowColor = c; repaint(); }

    public Color getMeniscusColor() { return meniscusColor; }
    public void setMeniscusColor(Color c) { this.meniscusColor = c; repaint(); }

    public Color getTickColor() { return tickColor; }
    public void setTickColor(Color c) { this.tickColor = c; repaint(); }

    public Color getTickLabelColor() { return tickLabelColor; }
    public void setTickLabelColor(Color c) { this.tickLabelColor = c; repaint(); }

    public Color getValueTextColor() { return valueTextColor; }
    public void setValueTextColor(Color c) { this.valueTextColor = c; repaint(); }

    public Color getUnitTextColor() { return unitTextColor; }
    public void setUnitTextColor(Color c) { this.unitTextColor = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public int getPadding() { return padding; }
    public void setPadding(int v) { this.padding = Math.max(0, v); lastW = -1; repaint(); }

    public int getBandThickness() { return bandThickness; }
    public void setBandThickness(int v) { this.bandThickness = Math.max(4, v); lastW = -1; repaint(); }

    public int getTickLength() { return tickLength; }
    public void setTickLength(int v) { this.tickLength = Math.max(0, v); repaint(); }

    public int getTickLabelGap() { return tickLabelGap; }
    public void setTickLabelGap(int v) { this.tickLabelGap = Math.max(0, v); repaint(); }

    public int getMajorTicks() { return majorTicks; }
    public void setMajorTicks(int v) { this.majorTicks = Math.max(0, v); repaint(); }

    public int getMinorTicksPerMajor() { return minorTicksPerMajor; }
    public void setMinorTicksPerMajor(int v) { this.minorTicksPerMajor = Math.max(1, v); repaint(); }

    public int getZoneRingThickness() { return zoneRingThickness; }
    public void setZoneRingThickness(int v) { this.zoneRingThickness = Math.max(0, v); lastW = -1; repaint(); }

    public int getZoneRingGap() { return zoneRingGap; }
    public void setZoneRingGap(int v) { this.zoneRingGap = Math.max(0, v); lastW = -1; repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = v; repaint(); }

    public double getValueStiffness() { return valueStiffness; }
    public void setValueStiffness(double v) { this.valueStiffness = clamp(v, 0.005, 1.0); }

    public double getValueDamping() { return valueDamping; }
    public void setValueDamping(double v) { this.valueDamping = clamp(v, 0.01, 1.6); }

    public double getFlowEase() { return flowEase; }
    public void setFlowEase(double v) { this.flowEase = clamp(v, 0.005, 1.0); }

    public int getParticleCount() { return particleCount; }
    public void setParticleCount(int v) {
        int n = Math.max(0, Math.min(20000, v));
        if (n == particleCount) return;
        this.particleCount = n;
        seedParticles();
        repaint();
    }

    public double getParticleSpeed() { return particleSpeed; }
    public void setParticleSpeed(double v) { this.particleSpeed = clamp(v, 0.0, 0.05); }

    public double getParticleSize() { return particleSize; }
    public void setParticleSize(double v) { this.particleSize = clamp(v, 0.3, 12.0); repaint(); }

    public double getGlowSpread() { return glowSpread; }
    public void setGlowSpread(double v) { this.glowSpread = clamp(v, 1.0, 8.0); repaint(); }

    public double getGlowIntensity() { return glowIntensity; }
    public void setGlowIntensity(double v) { this.glowIntensity = clamp(v, 0.0, 1.0); repaint(); }

    public double getTurbulence() { return turbulence; }
    public void setTurbulence(double v) { this.turbulence = clamp(v, 0.0, 1.5); repaint(); }

    /** Weichheit der Meniskus-Kante als Anteil des Bogens. */
    public double getEdgeSoftness() { return edgeSoftness; }
    public void setEdgeSoftness(double v) { this.edgeSoftness = clamp(v, 0.002, 0.5); repaint(); }

    public double getEdgeJitter() { return edgeJitter; }
    public void setEdgeJitter(double v) { this.edgeJitter = clamp(v, 0.0, 0.2); repaint(); }

    /** Wie stark ein Wertsprung die Partikel beschleunigt. */
    public double getSloshFactor() { return sloshFactor; }
    public void setSloshFactor(double v) { this.sloshFactor = clamp(v, 0.0, 40.0); }

    public double getWobbleFreq() { return wobbleFreq; }
    public void setWobbleFreq(double v) { this.wobbleFreq = clamp(v, 0.0, 200.0); repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (b) ensureRunning();
        repaint();
    }

    public boolean isGlowEnabled() { return glowEnabled; }
    public void setGlowEnabled(boolean b) { this.glowEnabled = b; repaint(); }

    public boolean isTicksVisible() { return ticksVisible; }
    public void setTicksVisible(boolean b) { this.ticksVisible = b; lastW = -1; repaint(); }

    public boolean isTickLabelsVisible() { return tickLabelsVisible; }
    public void setTickLabelsVisible(boolean b) { this.tickLabelsVisible = b; repaint(); }

    public boolean isReadoutVisible() { return readoutVisible; }
    public void setReadoutVisible(boolean b) { this.readoutVisible = b; repaint(); }

    public boolean isZoneRingVisible() { return zoneRingVisible; }
    public void setZoneRingVisible(boolean b) { this.zoneRingVisible = b; lastW = -1; repaint(); }

    public boolean isTrackVisible() { return trackVisible; }
    public void setTrackVisible(boolean b) { this.trackVisible = b; repaint(); }

    public boolean isMeniscusVisible() { return meniscusVisible; }
    public void setMeniscusVisible(boolean b) { this.meniscusVisible = b; repaint(); }

    /** Erlaubt das Setzen des Werts durch Ziehen auf dem Bogen. */
    public boolean isInteractive() { return interactive; }
    public void setInteractive(boolean b) {
        this.interactive = b;
        setCursor(Cursor.getPredefinedCursor(
                b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }
}
