package com.dan.fcradle;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.swing.*;

/**
 * FNewtonCradle — Kugelstoßpendel („Newton-Wiege") im F-Style (Laboratory Dark Look).
 * <p>
 * Eine Reihe an Fäden aufgehängter Glaskugeln. Kugeln lassen sich mit der Maus
 * anheben und loslassen; der Impuls läuft durch die ruhende Reihe und hebt am
 * anderen Ende ebenso viele Kugeln an. Jeder Aufprall erzeugt einen kurzen
 * Glow-Blitz und einen ausbreitenden Ripple-Ring.
 *
 * <h3>Physik</h3>
 * Jede Kugel ist ein mathematisches Pendel; integriert wird die exakte
 * Bewegungsgleichung <code>θ'' = −(g/L)·sin θ</code> (keine Kleinwinkelnäherung)
 * mit einem semi-impliziten Euler-Verfahren in mehreren Teilschritten pro Frame.
 * Kollisionen zwischen Nachbarkugeln werden als elastischer Stoß gleicher Massen
 * aufgelöst — bei {@code restitution == 1} bleibt die Energie exakt erhalten,
 * darunter klingt die Bewegung langsam ab. Zusätzlich wirkt eine schwache
 * Luftreibung ({@code damping}).
 *
 * <h3>Bedienung</h3>
 * <ul>
 *   <li><b>Ziehen nach links</b> auf Kugel <i>i</i> hebt die Kugeln 0..<i>i</i> an,</li>
 *   <li><b>Ziehen nach rechts</b> hebt die Kugeln <i>i</i>..<i>n−1</i> an,</li>
 *   <li><b>Loslassen</b> startet den Stoß.</li>
 * </ul>
 *
 * Alle Grafiken sind programmatisch gemalt (keine Bild-Assets). Ein einziger
 * 16&nbsp;ms-{@link javax.swing.Timer} treibt die Simulation und stoppt
 * automatisch, sobald die Reihe zur Ruhe gekommen ist.
 * Zielkompatibilität: Java&nbsp;8 ({@code --release 8}).
 *
 * @author com.dan
 */
public class FNewtonCradle extends JComponent {

    // ── Glas-Identität (F-Style) ────────────────────────────────────────
    private static final Color GLASS_RIM       = new Color(140, 200, 255, 150);
    private static final Color GLASS_HIGHLIGHT = new Color(255, 255, 255, 210);

    /** Fester Simulations-Teilschritt (s) — 4 Teilschritte je 16-ms-Frame. */
    private static final double SUB_DT = 0.004;
    private static final int    SUB_STEPS = 4;

    // ── Bean-Properties ─────────────────────────────────────────────────
    private FNewtonCradleModel model;
    private FCradlePreset preset      = FCradlePreset.LABORATORY_DARK;
    private double  gravity           = 2000.0;   // px/s²
    private double  damping           = 0.99995;  // Luftreibung je Teilschritt
    private double  restitution       = 0.999;    // Stoßzahl (1 = ideal elastisch)
    private double  maxDragAngle      = Math.toRadians(72);
    private float   ballShine         = 1.0f;     // Glanzstärke 0..2
    private float   rimStrokeWidth    = 1.6f;
    private boolean rigVisible        = true;     // Gestell zeichnen
    private boolean shadowsVisible    = true;     // Bodenschatten
    private boolean impactEffects     = true;     // Blitz + Ripple
    private boolean energyMeterVisible = false;   // Energie-Anzeige
    private boolean animated          = true;

    // ── Layout (aus der Komponentengröße abgeleitet) ────────────────────
    private double ballRadius;      // r
    private double spacing;         // 2r — Abstand der Aufhängepunkte
    private double firstPivotX;     // x der ersten Aufhängung
    private double anchorY;         // y der Aufhängelinie (Unterkante Querbalken)
    private double stringLength;    // L
    private double floorY;          // Bodenlinie für Schatten
    private double rigLeft;         // Außenkante linker Pfosten
    private double rigRight;        // Außenkante rechter Pfosten
    private double barH;            // Höhe des Querbalkens
    private double plateH;          // Höhe der Bodenplatte

    // ── Interaktion ─────────────────────────────────────────────────────
    private int dragIndex = -1;     // angefasste Kugel, -1 = keine
    private int dragFrom  = -1;     // erster Index der gezogenen Gruppe
    private int dragTo    = -1;     // letzter Index der gezogenen Gruppe

    // ── Effekte ─────────────────────────────────────────────────────────
    private final List<Impact> impacts = new ArrayList<Impact>();

    private Timer timer;
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            revalidate();
            repaint();
        }
    };

    // ── Konstruktoren ───────────────────────────────────────────────────

    /** Erstellt ein Kugelstoßpendel mit fünf Kugeln im Standard-Farbschema. */
    public FNewtonCradle() {
        this(5);
    }

    /**
     * @param ballCount gewünschte Kugelanzahl (wird auf 2..12 begrenzt)
     */
    public FNewtonCradle(int ballCount) {
        setOpaque(false);
        setPreferredSize(new Dimension(560, 380));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        DefaultFNewtonCradleModel m = new DefaultFNewtonCradleModel(ballCount);
        m.applyPreset(preset);
        setModel(m);

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { onPress(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e)  { onDrag(e.getX(), e.getY()); }
            @Override public void mouseReleased(MouseEvent e) { onRelease(); }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { step(); }
        });
        timer.setCoalesce(true);
    }

    // ── Layout ──────────────────────────────────────────────────────────

    /**
     * Berechnet Kugelradius, Aufhängepunkte und Pendellänge aus der aktuellen
     * Komponentengröße. Reine Berechnung — löst kein Repaint aus.
     * <p>
     * Die Pendellänge wird von <b>zwei</b> Seiten begrenzt: vom vertikalen Platz
     * und vom seitlichen Schwingraum. Eine bei {@code maxDragAngle} ausgelenkte
     * Randkugel legt horizontal {@code L·sin(θmax)} zurück — ohne diese Schranke
     * würde sie aus der Komponente herauswandern. Die fertige Baugruppe wird
     * anschließend vertikal zentriert.
     */
    private void computeLayout() {
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        int n = getBallCount();

        // Kugelreihe belegt nur einen Teil der Breite — seitlich bleibt
        // bewusst Raum zum Ausschwingen
        double byWidth  = (w * 0.55) / (2.0 * n);
        double byHeight = h * 0.105;
        ballRadius = Math.max(2.0, Math.min(byWidth, byHeight));

        spacing = 2.0 * ballRadius;               // Ruhelage: Kugeln berühren sich
        double rowWidth = n * spacing;
        firstPivotX = (w - rowWidth) / 2.0 + ballRadius;

        barH   = ballRadius * 0.55;
        plateH = ballRadius * 0.34;

        rigLeft  = w * 0.035;
        rigRight = w - w * 0.035;

        // Schranke 1: seitlicher Schwingraum. Der Kugel*mittelpunkt* darf höchstens
        // bis auf einen Radius (plus Sicherheitsrand) an die Kante heranwandern.
        // Wegen der zentrierten Reihe gilt links wie rechts derselbe Wert.
        double margin   = 2.0;
        double sideRoom = Math.max(1.0, firstPivotX - ballRadius - margin);
        double lMaxSide = sideRoom / Math.max(0.2, Math.sin(maxDragAngle));

        // Schranke 2: vertikaler Platz
        double lMaxVert = h * 0.90 - barH - plateH - 2.0 * ballRadius;

        stringLength = Math.max(ballRadius * 1.6, Math.min(lMaxSide, lMaxVert));

        // Baugruppe (Balken + Faden + Kugel + Platte) vertikal zentrieren
        double assembly = barH + stringLength + 2.0 * ballRadius + plateH;
        double topY = Math.max(h * 0.03, (h - assembly) / 2.0);
        anchorY = topY + barH;

        // Absichern, dass auch die maximal angehobene Kugel oben nicht anstößt
        // (bei sehr großem maxDragAngle steigt sie fast bis auf Aufhängehöhe)
        double liftedTop = anchorY + stringLength * Math.cos(maxDragAngle) - ballRadius;
        if (liftedTop < margin) {
            anchorY += (margin - liftedTop);
        }

        floorY = anchorY + stringLength + ballRadius + Math.max(3.0, h * 0.014);
    }

    /** x-Koordinate der Aufhängung von Kugel {@code i}. */
    private double pivotX(int i) {
        return firstPivotX + i * spacing;
    }

    /** Mittelpunkt-x der ausgelenkten Kugel {@code i}. */
    private double ballX(int i) {
        return pivotX(i) + stringLength * Math.sin(getBall(i).theta);
    }

    /** Mittelpunkt-y der ausgelenkten Kugel {@code i}. */
    private double ballY(int i) {
        return anchorY + stringLength * Math.cos(getBall(i).theta);
    }

    // ── Interaktion ─────────────────────────────────────────────────────

    private void onPress(int mx, int my) {
        computeLayout();
        int hit = -1;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < getBallCount(); i++) {
            double dx = mx - ballX(i);
            double dy = my - ballY(i);
            double d2 = dx * dx + dy * dy;
            double reach = ballRadius * 1.35;
            if (d2 <= reach * reach && d2 < best) {
                best = d2;
                hit = i;
            }
        }
        dragIndex = hit;
        dragFrom = dragTo = hit;
        if (hit >= 0) {
            // Beim Anfassen ruht die gesamte Reihe an ihrer aktuellen Position
            for (int i = 0; i < getBallCount(); i++) {
                getBall(i).omega = 0.0;
            }
            ensureRunning();
        }
    }

    private void onDrag(int mx, int my) {
        if (dragIndex < 0) return;
        computeLayout();

        double dx = mx - pivotX(dragIndex);
        double dy = my - anchorY;
        double theta = Math.atan2(dx, Math.max(1.0, dy));
        theta = Math.max(-maxDragAngle, Math.min(maxDragAngle, theta));

        // Gruppe aus der Zugrichtung bestimmen: nach links hängen die Kugeln
        // links davon mit, nach rechts die rechts davon.
        int n = getBallCount();
        if (theta < 0) { dragFrom = 0;          dragTo = dragIndex; }
        else           { dragFrom = dragIndex;  dragTo = n - 1; }

        for (int i = 0; i < n; i++) {
            FCradleBall b = getBall(i);
            boolean inGroup = (i >= dragFrom && i <= dragTo);
            b.dragged = inGroup;
            if (inGroup) {
                b.theta = theta;
                b.omega = 0.0;
            }
        }
        ensureRunning();
        repaint();
    }

    private void onRelease() {
        for (int i = 0; i < getBallCount(); i++) {
            getBall(i).dragged = false;
        }
        dragIndex = dragFrom = dragTo = -1;
        ensureRunning();
    }

    // ── Simulation ──────────────────────────────────────────────────────

    private void step() {
        computeLayout();
        int n = getBallCount();

        for (int s = 0; s < SUB_STEPS; s++) {
            integrate(n);
            resolveCollisions(n);
        }

        // Aufprall-Leuchten und Ripples abklingen lassen
        for (int i = 0; i < n; i++) {
            FCradleBall b = getBall(i);
            if (b.impactGlow > 0f) {
                b.impactGlow = Math.max(0f, b.impactGlow - 0.055f);
            }
        }
        Iterator<Impact> it = impacts.iterator();
        while (it.hasNext()) {
            Impact im = it.next();
            im.life -= 0.045f;
            if (im.life <= 0f) it.remove();
        }

        repaint();
        stopIfIdle(n);
    }

    /** Ein Integrationsschritt der Pendelgleichung θ'' = −(g/L)·sin θ. */
    private void integrate(int n) {
        double k = gravity / stringLength;
        for (int i = 0; i < n; i++) {
            FCradleBall b = getBall(i);
            if (b.dragged) continue;                      // gehaltene Kugeln ruhen
            b.omega += -k * Math.sin(b.theta) * SUB_DT;   // semi-implizit:
            b.omega *= damping;                           // erst v, dann x
            b.theta += b.omega * SUB_DT;
        }
    }

    /**
     * Kollisionsauflösung für benachbarte Kugeln.
     * <p>
     * In Ruhelage berühren sich die Kugeln gerade (Abstand der Aufhängungen
     * = 2r). Eine Überlappung liegt daher genau dann vor, wenn die linke Kugel
     * einen größeren Winkel hat als ihre rechte Nachbarin. Aufgelöst wird als
     * elastischer Stoß gleicher Massen: die Relativgeschwindigkeit wird
     * umgekehrt (mit {@code restitution} skaliert), der Schwerpunktsimpuls
     * bleibt erhalten.
     */
    private void resolveCollisions(int n) {
        for (int i = 0; i < n - 1; i++) {
            FCradleBall a = getBall(i);
            FCradleBall b = getBall(i + 1);

            double overlap = a.theta - b.theta;
            if (overlap <= 0) continue;                   // kein Kontakt

            // 1) Durchdringung auflösen — gehaltene Kugeln bleiben stehen
            if (a.dragged && !b.dragged) {
                b.theta = a.theta;
            } else if (!a.dragged && b.dragged) {
                a.theta = b.theta;
            } else if (!a.dragged) {
                a.theta -= overlap * 0.5;
                b.theta += overlap * 0.5;
            }

            // 2) Impulsaustausch nur, wenn sie sich aufeinander zu bewegen
            double rel = a.omega - b.omega;
            if (rel <= 0) continue;

            double centre = (a.omega + b.omega) * 0.5;
            double half   = rel * 0.5 * restitution;
            if (!a.dragged) a.omega = centre - half;
            if (!b.dragged) b.omega = centre + half;

            // 3) Aufprall-Effekt proportional zur Stoßstärke
            if (impactEffects) {
                float strength = (float) Math.min(1.0, Math.abs(rel) / 6.0);
                if (strength > 0.03f) {
                    a.impactGlow = Math.max(a.impactGlow, strength);
                    b.impactGlow = Math.max(b.impactGlow, strength);
                    spawnImpact(i, strength);
                }
            }
        }
    }

    private void spawnImpact(int leftIndex, float strength) {
        Impact im = new Impact();
        im.x = (ballX(leftIndex) + ballX(leftIndex + 1)) * 0.5;
        im.y = (ballY(leftIndex) + ballY(leftIndex + 1)) * 0.5;
        im.strength = strength;
        im.life = 1.0f;
        impacts.add(im);
        if (impacts.size() > 24) impacts.remove(0);
    }

    private void ensureRunning() {
        if (timer != null && animated && !timer.isRunning()) {
            timer.start();
        }
    }

    /** Stoppt den Timer, sobald Reihe und Effekte zur Ruhe gekommen sind. */
    private void stopIfIdle(int n) {
        if (dragIndex >= 0 || !impacts.isEmpty()) return;
        for (int i = 0; i < n; i++) {
            FCradleBall b = getBall(i);
            if (Math.abs(b.omega) > 0.004 || Math.abs(b.theta) > 0.004
                    || b.impactGlow > 0f) {
                return;
            }
        }
        for (int i = 0; i < n; i++) {
            getBall(i).rest();
        }
        if (timer != null) timer.stop();
        repaint();
    }

    // ── Öffentliche Steuerung ───────────────────────────────────────────

    /**
     * Hebt die äußersten Kugeln an und lässt sie los.
     *
     * @param count    Anzahl anzuhebender Kugeln (positiv = von links, negativ = von rechts)
     * @param angleDeg Auslenkung in Grad
     */
    public void pullBack(int count, double angleDeg) {
        int n = getBallCount();
        int c = Math.max(1, Math.min(n - 1, Math.abs(count)));
        double theta = Math.toRadians(Math.abs(angleDeg));
        theta = Math.min(theta, maxDragAngle);
        if (count < 0) theta = -theta;   // Vorzeichenlogik unten spiegelt

        for (int i = 0; i < n; i++) getBall(i).rest();

        if (count >= 0) {
            for (int i = 0; i < c; i++) {          // links anheben → nach links
                getBall(i).theta = -Math.abs(theta);
            }
        } else {
            for (int i = n - c; i < n; i++) {      // rechts anheben → nach rechts
                getBall(i).theta = Math.abs(theta);
            }
        }
        ensureRunning();
        repaint();
    }

    /** Setzt alle Kugeln in die Ruhelage und löscht laufende Effekte. */
    public void reset() {
        if (model != null) model.resetAll();
        impacts.clear();
        dragIndex = dragFrom = dragTo = -1;
        repaint();
    }

    /**
     * Liefert die aktuelle Bildschirmgeometrie einer Kugel — nützlich für
     * eigene Overlays, Tooltips oder Treffertests.
     *
     * @param index Kugelindex, 0 = ganz links
     * @return umschließendes Rechteck der Kugel in Komponentenkoordinaten
     */
    public Rectangle2D getBallBounds(int index) {
        computeLayout();
        double r = ballRadius;
        return new Rectangle2D.Double(ballX(index) - r, ballY(index) - r, r * 2, r * 2);
    }

    /** @return der aktuelle Kugelradius in Pixeln (aus dem Layout abgeleitet). */
    public double getBallRadius() {
        computeLayout();
        return ballRadius;
    }

    /** @return die aktuelle Pendellänge in Pixeln (aus dem Layout abgeleitet). */
    public double getStringLength() {
        computeLayout();
        return stringLength;
    }

    /**
     * @return mechanische Gesamtenergie des Systems (Einheitsmassen) —
     *         bei {@code restitution == 1} und {@code damping == 1} konstant
     */
    public double getTotalEnergy() {
        computeLayout();
        double sum = 0;
        for (int i = 0; i < getBallCount(); i++) {
            sum += getBall(i).energy(stringLength, gravity);
        }
        return sum;
    }

    // ── Painting ────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,      RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        computeLayout();
        int n = getBallCount();

        if (rigVisible)     drawRig(g2, n);          // 1. Gestell hinter allem
        if (shadowsVisible) drawShadows(g2, n);      // 2. Bodenschatten
        drawStrings(g2, n);                          // 3. Fäden
        for (int i = 0; i < n; i++) {                // 4. Glaskugeln
            drawBall(g2, i);
        }
        if (impactEffects)      drawImpacts(g2);     // 5. Blitz + Ripple
        if (energyMeterVisible) drawEnergyMeter(g2); // 6. Energie-Anzeige

        g2.dispose();
    }

    // 1. Gestell: zwei Seitenpfosten + Querbalken, Glas-Look
    private void drawRig(Graphics2D g2, int n) {
        double barY  = anchorY - barH;
        double left  = rigLeft;
        double right = rigRight;
        double barW  = right - left;

        // Seitenpfosten (bis zur Bodenplatte)
        double postW = Math.max(2.0, ballRadius * 0.30);
        for (int s = 0; s < 2; s++) {
            double px = (s == 0) ? left : right - postW;
            RoundRectangle2D post = new RoundRectangle2D.Double(
                    px, barY, postW, floorY - barY, postW * 0.6, postW * 0.6);
            g2.setPaint(new GradientPaint(
                    (float) px, 0, preset.getRigColorTop(),
                    (float) (px + postW), 0, preset.getRigColorBottom()));
            g2.fill(post);
            g2.setStroke(new BasicStroke(1.0f));
            g2.setColor(alpha(GLASS_RIM, 60));
            g2.draw(post);
        }

        // Bodenplatte
        RoundRectangle2D plate = new RoundRectangle2D.Double(
                left - ballRadius * 0.25, floorY, barW + ballRadius * 0.5, plateH,
                plateH * 0.7, plateH * 0.7);
        g2.setPaint(new GradientPaint(
                0, (float) floorY,            preset.getRigColorTop(),
                0, (float) (floorY + plateH), preset.getRigColorBottom()));
        g2.fill(plate);
        g2.setColor(alpha(GLASS_RIM, 70));
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(plate);

        // Querbalken oben
        RoundRectangle2D bar = new RoundRectangle2D.Double(
                left, barY, barW, barH, barH * 0.55, barH * 0.55);
        g2.setPaint(new GradientPaint(
                0, (float) barY,          preset.getRigColorTop(),
                0, (float) (barY + barH), preset.getRigColorBottom()));
        g2.fill(bar);
        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(alpha(GLASS_RIM, 90));
        g2.draw(bar);

        // Glanzkante auf dem Querbalken
        g2.setStroke(new BasicStroke(1.0f));
        g2.setColor(new Color(255, 255, 255, 40));
        g2.draw(new Line2D.Double(left + barH * 0.5, barY + 1.5,
                                  right - barH * 0.5, barY + 1.5));

        // Aufhängeknöpfe
        for (int i = 0; i < n; i++) {
            double kx = pivotX(i);
            double kr = Math.max(0.8, ballRadius * 0.10);
            g2.setColor(alpha(preset.getStringColor(), 200));
            g2.fill(new Ellipse2D.Double(kx - kr, anchorY - kr, kr * 2, kr * 2));
        }
    }

    // 2. Bodenschatten — weicher, je nach Aushebung schwächer
    private void drawShadows(Graphics2D g2, int n) {
        for (int i = 0; i < n; i++) {
            FCradleBall b = getBall(i);
            double bx = ballX(i);
            double lift = 1.0 - Math.cos(b.theta);          // 0 in Ruhe
            double fade = Math.max(0.15, 1.0 - lift * 2.2);

            double sw = ballRadius * 1.7 * fade;
            double sh = ballRadius * 0.38 * fade;
            double sy = floorY - sh * 0.5;

            RadialGradientPaint shadow = new RadialGradientPaint(
                new Point2D.Double(bx, sy), (float) Math.max(1.0, sw / 2),
                new float[]{ 0f, 1f },
                new Color[]{ new Color(0, 0, 0, (int) (110 * fade)),
                             new Color(0, 0, 0, 0) });
            g2.setPaint(shadow);
            g2.fill(new Ellipse2D.Double(bx - sw / 2, sy - sh / 2, sw, sh));
        }
    }

    // 3. Fäden — V-Aufhängung, zwei Stränge je Kugel
    private void drawStrings(Graphics2D g2, int n) {
        double spread = ballRadius * 0.42;
        g2.setStroke(new BasicStroke(Math.max(0.8f, (float) (ballRadius * 0.045)),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < n; i++) {
            double bx = ballX(i);
            double by = ballY(i);
            double px = pivotX(i);
            g2.setColor(preset.getStringColor());
            g2.draw(new Line2D.Double(px - spread, anchorY, bx, by));
            g2.draw(new Line2D.Double(px + spread, anchorY, bx, by));
        }
    }

    // 4. Glaskugel — radialer Gradient, Rim, Glanz, Aufprall-Glow
    private void drawBall(Graphics2D g2, int index) {
        FCradleBall b = getBall(index);
        double cx = ballX(index);
        double cy = ballY(index);
        double r  = ballRadius;
        Color base = b.color != null ? b.color : Color.GRAY;

        // Aufprall-Glow als Halo hinter der Kugel
        if (b.impactGlow > 0.01f) {
            Color glow = preset.getImpactColor();
            double gr = r * (1.35 + b.impactGlow * 0.55);
            RadialGradientPaint halo = new RadialGradientPaint(
                new Point2D.Double(cx, cy), (float) gr,
                new float[]{ 0.55f, 0.75f, 1f },
                new Color[]{ alpha(glow, (int) (150 * b.impactGlow)),
                             alpha(glow, (int) (70 * b.impactGlow)),
                             alpha(glow, 0) });
            g2.setPaint(halo);
            g2.fill(new Ellipse2D.Double(cx - gr, cy - gr, gr * 2, gr * 2));
        }

        Ellipse2D sphere = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);

        // Kugelkörper: Licht von oben links, Abdunklung zur Silhouette
        Color lit  = lighten(base, 0.70f);
        Color mid  = base;
        Color dark = darken(base, 0.55f);
        Color edge = darken(base, 0.72f);
        RadialGradientPaint body = new RadialGradientPaint(
            new Point2D.Double(cx, cy), (float) r,
            new Point2D.Double(cx - r * 0.32, cy - r * 0.36),
            new float[]{ 0f, 0.42f, 0.84f, 1f },
            new Color[]{ lit, mid, dark, edge },
            MultipleGradientPaint.CycleMethod.NO_CYCLE);
        g2.setPaint(body);
        g2.fill(sphere);

        // Reflexlicht am unteren rechten Rand (Umgebungslicht)
        Shape oldClip = g2.getClip();
        g2.clip(sphere);
        RadialGradientPaint bounce = new RadialGradientPaint(
            new Point2D.Double(cx + r * 0.45, cy + r * 0.55), (float) (r * 0.85),
            new float[]{ 0f, 1f },
            new Color[]{ alpha(lighten(base, 0.55f), (int) (110 * ballShine)),
                         alpha(base, 0) });
        g2.setPaint(bounce);
        g2.fill(sphere);
        g2.setClip(oldClip);

        // Glasrand
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.setColor(GLASS_RIM);
        g2.draw(sphere);

        // Glanzlicht oben links (gedrehte Ellipse mit weichem Abfall)
        if (ballShine > 0f) {
            double hw = r * 0.52, hh = r * 0.34;
            double hx = cx - r * 0.34, hy = cy - r * 0.46;
            AffineTransform old = g2.getTransform();
            g2.rotate(Math.toRadians(-28), hx, hy);
            RadialGradientPaint shine = new RadialGradientPaint(
                new Point2D.Double(hx, hy), (float) Math.max(1.0, hw / 2),
                new float[]{ 0f, 0.55f, 1f },
                new Color[]{ alpha(GLASS_HIGHLIGHT, (int) (190 * ballShine)),
                             alpha(GLASS_HIGHLIGHT, (int) (70 * ballShine)),
                             alpha(GLASS_HIGHLIGHT, 0) });
            g2.setPaint(shine);
            g2.fill(new Ellipse2D.Double(hx - hw / 2, hy - hh / 2, hw, hh));
            g2.setTransform(old);

            // kleiner harter Glanzpunkt
            double dr = r * 0.11;
            double dx = cx - r * 0.42, dy = cy - r * 0.44;
            g2.setColor(alpha(Color.WHITE, (int) (215 * ballShine)));
            g2.fill(new Ellipse2D.Double(dx - dr, dy - dr, dr * 2, dr * 2));
        }
    }

    // 5. Aufprall-Effekte: Blitz + ausbreitender Ripple-Ring
    private void drawImpacts(Graphics2D g2) {
        Color ic = preset.getImpactColor();
        for (int k = 0; k < impacts.size(); k++) {
            Impact im = impacts.get(k);
            float life = Math.max(0f, im.life);

            // Blitz — kurzer, heller Kern
            double fr = ballRadius * (0.55 + (1.0 - life) * 0.7) * im.strength;
            if (fr > 0.5) {
                RadialGradientPaint flash = new RadialGradientPaint(
                    new Point2D.Double(im.x, im.y), (float) fr,
                    new float[]{ 0f, 0.35f, 1f },
                    new Color[]{ alpha(Color.WHITE, (int) (230 * life * im.strength)),
                                 alpha(ic,          (int) (150 * life * im.strength)),
                                 alpha(ic, 0) });
                g2.setPaint(flash);
                g2.fill(new Ellipse2D.Double(im.x - fr, im.y - fr, fr * 2, fr * 2));
            }

            // Ripple — dünner Ring, der aufgeht und ausblendet
            double rr = ballRadius * (0.7 + (1.0 - life) * 2.0);
            int ringAlpha = (int) (120 * life * im.strength);
            if (ringAlpha > 3) {
                g2.setStroke(new BasicStroke((float) Math.max(0.6, ballRadius * 0.05 * life)));
                g2.setColor(alpha(ic, ringAlpha));
                g2.draw(new Ellipse2D.Double(im.x - rr, im.y - rr, rr * 2, rr * 2));
            }
        }
    }

    // 6. Energie-Anzeige — belegt die Energieerhaltung sichtbar
    private void drawEnergyMeter(Graphics2D g2) {
        int n = getBallCount();
        double e = 0;
        for (int i = 0; i < n; i++) {
            e += getBall(i).energy(stringLength, gravity);
        }
        // Referenz: eine Kugel auf maximalem Ziehwinkel
        double eMax = gravity * stringLength * (1.0 - Math.cos(maxDragAngle)) * 1.05;
        double frac = eMax > 0 ? Math.max(0, Math.min(1.0, e / eMax)) : 0;

        double mw = getWidth() * 0.26;
        double mh = Math.max(4.0, getHeight() * 0.012);
        double mx = getWidth() - mw - 14;
        double my = 14;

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
                (float) mx, 0, preset.getBallColor(0, n),
                (float) (mx + mw), 0, preset.getImpactColor()));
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

    private FCradleBall getBall(int i) { return model.getBall(i); }
    private int getBallCount()         { return model.getBallCount(); }

    public FNewtonCradleModel getModel() { return model; }

    /** Setzt das Datenmodell; das alte wird sauber abgemeldet. */
    public void setModel(FNewtonCradleModel m) {
        if (m == null) return;
        if (model != null) model.removePropertyChangeListener(modelListener);
        model = m;
        model.addPropertyChangeListener(modelListener);
        revalidate();
        repaint();
    }

    // ── JavaBean-Getter/Setter ──────────────────────────────────────────

    public FCradlePreset getPreset() { return preset; }
    public void setPreset(FCradlePreset p) {
        if (p == null) return;
        preset = p;
        if (model != null) model.applyPreset(p);
        repaint();
    }

    public int getBallCountProperty() { return model != null ? model.getBallCount() : 0; }
    public void setBallCountProperty(int n) {
        if (model != null) model.setBallCount(n);
        repaint();
    }

    public double getGravity()             { return gravity; }
    public void setGravity(double v)       { gravity = Math.max(100.0, Math.min(20000.0, v)); }

    public double getDamping()             { return damping; }
    /**
     * Setzt die Luftreibung. Der Faktor wirkt <b>je Teilschritt</b> — bei 4
     * Teilschritten pro 16-ms-Frame also rund 250-mal pro Sekunde. {@code 0.99995}
     * entspricht damit etwa 1,2&nbsp;% Energieverlust je Sekunde, {@code 1.0}
     * ist verlustfrei.
     */
    public void setDamping(double v)       { damping = Math.max(0.99, Math.min(1.0, v)); }

    public double getRestitution()         { return restitution; }
    public void setRestitution(double v)   { restitution = Math.max(0.5, Math.min(1.0, v)); }

    public double getMaxDragAngle()        { return maxDragAngle; }
    /**
     * Begrenzt den Ziehwinkel. Da die Pendellänge aus dem seitlichen Schwingraum
     * für genau diesen Winkel abgeleitet wird, ändert sich damit auch das Layout.
     */
    public void setMaxDragAngle(double rad) {
        maxDragAngle = Math.max(0.1, Math.min(Math.PI / 2, rad));
        repaint();
    }

    public float getBallShine()            { return ballShine; }
    public void setBallShine(float v)      { ballShine = Math.max(0f, Math.min(2f, v)); repaint(); }

    public float getRimStrokeWidth()       { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { rimStrokeWidth = Math.max(0.2f, Math.min(6f, v)); repaint(); }

    public boolean isRigVisible()          { return rigVisible; }
    public void setRigVisible(boolean b)   { rigVisible = b; repaint(); }

    public boolean isShadowsVisible()        { return shadowsVisible; }
    public void setShadowsVisible(boolean b) { shadowsVisible = b; repaint(); }

    public boolean isImpactEffects()         { return impactEffects; }
    public void setImpactEffects(boolean b)  { impactEffects = b; if (!b) impacts.clear(); repaint(); }

    public boolean isEnergyMeterVisible()        { return energyMeterVisible; }
    public void setEnergyMeterVisible(boolean b) { energyMeterVisible = b; repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (b) ensureRunning();
        else if (timer != null) timer.stop();
    }

    // ── Innere Klassen ──────────────────────────────────────────────────

    /** Ein Aufprall-Effekt (Blitz + Ripple) an einer Kontaktstelle. */
    private static class Impact {
        double x, y;
        float  strength;   // 0..1, aus der Stoßgeschwindigkeit
        float  life;       // 1.0 → 0.0
    }
}
