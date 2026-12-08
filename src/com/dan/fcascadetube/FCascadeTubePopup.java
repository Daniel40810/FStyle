package com.dan.fcascadetube;

import com.dan.ficons.FIcon;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGlowBuffer;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Das Kaskaden-Overlay der {@link FCascadeTube}.
 *
 * <p>Hängt sich in die {@link JLayeredPane} des Fensters (kein {@code JWindow},
 * daher kein Fokus- oder Z-Order-Flackern) und malt Schleier, Kammer,
 * Glasröhrchen, geschichtete Flüssigkeit, Rohrleitung, Tropfen, Bläschen,
 * Pfadleitung und Readout selbst.</p>
 *
 * <p>Alle Bewegungen laufen über <b>einen</b> 16&nbsp;ms-Timer. Jedes Röhrchen
 * hat eine eigene Feder für seinen Füllstand (mit Überschwingen &mdash; die
 * Flüssigkeit schwappt beim Einlaufen kurz über), der Tropfen läuft zeitbasiert
 * über eine kubische Bézierkurve. Alle übrigen Übergänge nutzen das
 * F-Stil-Easing {@code progress += (target - progress) * speed}.</p>
 *
 * <p>Paketprivat &mdash; Instanzen entstehen ausschließlich über
 * {@link FCascadeTube#openCascade()}.</p>
 *
 * @author com.dan
 */
class FCascadeTubePopup extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final int PAD      = 24;
    private static final int HEADER   = 30;
    private static final int PIPELINE = 40;
    private static final int READOUT  = 46;
    /** Bläschen je Röhrchen. */
    private static final int BUBBLES  = 5;

    // ============================================================ Ebene

    /** Zustand eines Röhrchens: Inhalt, Füllstand, Hover- und Wahlzustand. */
    private static final class Level {
        final FCascadeNode parent;                 // null auf der ersten Ebene
        final List<FCascadeNode> items;
        double fill;
        double fillVel;
        double[] hoverAmt;
        boolean[] match;
        int chosen = -1;
        int hover  = -1;

        Level(FCascadeNode parent, List<FCascadeNode> items) {
            this.parent = parent;
            this.items = items;
            int n = items.size();
            hoverAmt = new double[n];
            match = new boolean[n];
            for (int i = 0; i < n; i++) match[i] = true;
        }

        int size() { return items.size(); }

        FCascadeNode item(int i) {
            return (i < 0 || i >= items.size()) ? null : items.get(i);
        }
    }

    private final FCascadeTube owner;

    private JLayeredPane host;
    private Timer timer;
    private FCascadePhase phase = FCascadePhase.CLOSED;

    // ---- Animationszustand ----
    private double open;
    private double openVel;
    private double veil;
    private double veilTarget = 1.0;
    private double clock;

    private double dropProg;
    /** Zielanzahl Ebenen beim Zurücklaufen; {@code -1} = kein Rücklauf aktiv. */
    private int    drainTarget = -1;
    private double commitProg;
    private double flash;

    private final List<Level> levels = new ArrayList<Level>();
    private String filter = "";

    // ---- Geometrie ----
    private int panelX, panelY, panelW, panelH;
    private int tubeTop, tubeH, tubesX, tubeW, tubeStride;
    private int visibleCount, firstVisible;
    private int pipelineY, readoutY;

    private transient FGlowBuffer glow;

    FCascadeTubePopup(FCascadeTube owner) {
        this.owner = owner;
        setOpaque(false);
        setFocusable(true);
        setDoubleBuffered(true);
        installHandlers();
    }

    // ============================================================ Lebenszyklus

    /** Hängt das Overlay ein und füllt das erste Röhrchen. {@code false} ohne RootPane. */
    boolean attach() {
        JRootPane root = SwingUtilities.getRootPane(owner);
        if (root == null) return false;
        FCascadeNode modelRoot = owner.getModel() == null ? null : owner.getModel().getRoot();
        if (modelRoot == null || modelRoot.getChildCount() == 0) return false;

        host = root.getLayeredPane();
        host.add(this, JLayeredPane.POPUP_LAYER);
        setBounds(0, 0, host.getWidth(), host.getHeight());

        levels.clear();
        levels.add(new Level(null, new ArrayList<FCascadeNode>(modelRoot.getChildren())));

        phase      = FCascadePhase.OPENING;
        open       = 0.04;
        openVel    = 0.0;
        veil       = 0.0;
        veilTarget = 1.0;
        clock      = 0.0;
        dropProg   = 0.0;
        drainTarget = -1;
        commitProg = 0.0;
        flash      = 0.0;
        filter     = "";

        computeLayout();
        requestFocusInWindow();
        startTimer();
        host.repaint();
        return true;
    }

    /** Leitet das Schließen ein (Abbruch ohne Auswahl). */
    void beginClose() {
        if (phase == FCascadePhase.CLOSING || phase == FCascadePhase.CLOSED) return;
        phase = FCascadePhase.CLOSING;
        veilTarget = 0.0;
        ensureRunning();
    }

    /** Sofortiges Aushängen ohne Animation. */
    void detachNow() {
        if (timer != null) timer.stop();
        phase = FCascadePhase.CLOSED;
        if (host != null) {
            Rectangle r = getBounds();
            host.remove(this);
            host.repaint(r);
            host = null;
        }
        glow = null;
        owner.popupDetached(this);
    }

    boolean isLive() { return phase != FCascadePhase.CLOSED && host != null; }

    FCascadePhase getPhase() { return phase; }

    /** Zeichnet die Kammer neu (bzw. alles, wenn Schleier oder Auffahrt animieren). */
    void repaintPanel() {
        if (host == null) return;
        if (phase == FCascadePhase.CLOSING || open < 0.99) {
            repaint();
        } else {
            repaint(panelX - 24, panelY - 24, panelW + 48, panelH + 48);
        }
    }

    /** Index des aktiven (letzten) Röhrchens. */
    private int activeLevel() { return levels.size() - 1; }

    private Level active() {
        return levels.isEmpty() ? null : levels.get(levels.size() - 1);
    }

    // ============================================================ Timer

    private void startTimer() {
        int interval = FTheme.getInstance().getAnimationConfig().timerIntervalMs;
        timer = new Timer(interval, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
        timer.setCoalesce(true);
        timer.start();
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning()) timer.start();
    }

    private void tick() {
        double thr = FTheme.getInstance().getAnimationConfig().settleThreshold;
        double dt  = Math.max(0.008, FTheme.getInstance().getAnimationConfig().timerIntervalMs / 1000.0);
        clock += dt;

        veil += (veilTarget - veil) * 0.20;
        if (Math.abs(veilTarget - veil) < thr) veil = veilTarget;

        switch (phase) {
            case OPENING: {
                springOpen(thr);
                stepFills(dt, thr, 1.0);
                if (open >= 1.0 && allSettled(thr)) phase = FCascadePhase.READY;
                break;
            }
            case READY: {
                springOpen(thr);
                stepFills(dt, thr, 1.0);
                break;
            }
            case POURING: {
                springOpen(thr);
                if (owner.isAnimated()) {
                    dropProg += dt / Math.max(0.05, owner.getDropSeconds());
                } else {
                    dropProg = 1.0;
                }
                if (dropProg > 1.0) dropProg = 1.0;
                // Das Zielröhrchen beginnt zu laufen, sobald der Tropfen halb da ist
                stepFills(dt, thr, dropProg > 0.5 ? 1.0 : 0.0);
                if (dropProg >= 1.0 && allSettled(thr)) {
                    dropProg = 0.0;
                    phase = FCascadePhase.READY;
                }
                break;
            }
            case DRAINING: {
                springOpen(thr);
                stepFills(dt, thr, 1.0);
                if (drainTarget >= 0 && levels.size() > drainTarget) {
                    Level last = levels.get(levels.size() - 1);
                    if (last.fill < 0.02) {
                        levels.remove(levels.size() - 1);
                        owner.fireLevelLeft(levels.size() - 1);
                    }
                }
                if (drainTarget < 0 || levels.size() <= drainTarget) {
                    drainTarget = -1;
                    phase = FCascadePhase.READY;
                }
                break;
            }
            case COMMITTING: {
                commitProg += (1.06 - commitProg) * 0.12;
                stepFills(dt, thr, 1.0);
                if (commitProg >= 0.985) {
                    commitProg = 1.0;
                    if (flash <= 0.0) flash = 1.0;
                }
                if (flash > 0.0) {
                    flash -= 0.055;
                    if (flash <= 0.0) {
                        flash = 0.0;
                        phase = FCascadePhase.CLOSING;
                        veilTarget = 0.0;
                    }
                }
                break;
            }
            case CLOSING: {
                open += (0.0 - open) * 0.26;
                if (open < 0.015 && veil < 0.02) {
                    detachNow();
                    return;
                }
                break;
            }
            default:
                break;
        }

        stepHovers(thr);
        repaint();
    }

    private void springOpen(double thr) {
        openVel += (1.0 - open) * 0.075 - openVel * 0.225;
        open    += openVel;
        if (Math.abs(1.0 - open) < thr && Math.abs(openVel) < thr) {
            open = 1.0;
            openVel = 0.0;
        }
    }

    /**
     * Federt die Füllstände. Das jüngste Röhrchen wird nur gefüllt, wenn
     * {@code newestTarget} 1 ist &mdash; so wartet es beim Eingießen, bis der
     * Tropfen angekommen ist.
     */
    private void stepFills(double dt, double thr, double newestTarget) {
        // Zeitkonstante aus fillSeconds: kürzere Zeit = steifere Feder
        double k = 0.10 * Math.max(0.20, 0.55 / Math.max(0.05, owner.getFillSeconds()));
        if (k > 0.45) k = 0.45;

        for (int i = 0; i < levels.size(); i++) {
            Level l = levels.get(i);
            double target;
            if (phase == FCascadePhase.COMMITTING) {
                target = 0.0;
            } else if (drainTarget >= 0 && i >= drainTarget) {
                target = 0.0;
            } else if (i == levels.size() - 1 && phase == FCascadePhase.POURING) {
                target = newestTarget;
            } else {
                target = 1.0;
            }

            if (!owner.isAnimated()) {
                l.fill = target;
                l.fillVel = 0.0;
                continue;
            }

            if (target >= 1.0) {
                // Feder mit Überschwingen – die Flüssigkeit schwappt kurz über
                l.fillVel += (1.0 - l.fill) * k - l.fillVel * 0.22;
                l.fill    += l.fillVel;
                if (Math.abs(1.0 - l.fill) < thr && Math.abs(l.fillVel) < thr) {
                    l.fill = 1.0;
                    l.fillVel = 0.0;
                }
            } else {
                l.fillVel = 0.0;
                l.fill += (target - l.fill) * 0.24;
                if (Math.abs(target - l.fill) < thr) l.fill = target;
            }
        }
    }

    private boolean allSettled(double thr) {
        for (int i = 0; i < levels.size(); i++) {
            Level l = levels.get(i);
            if (Math.abs(l.fillVel) > thr) return false;
            boolean draining = drainTarget >= 0 && i >= drainTarget;
            if (!draining && Math.abs(1.0 - l.fill) > thr) return false;
        }
        return true;
    }

    private void stepHovers(double thr) {
        for (int i = 0; i < levels.size(); i++) {
            Level l = levels.get(i);
            for (int k = 0; k < l.hoverAmt.length; k++) {
                double t = (k == l.hover && l.match[k]) ? 1.0 : 0.0;
                l.hoverAmt[k] += (t - l.hoverAmt[k]) * (t > l.hoverAmt[k] ? 0.26 : 0.16);
                if (Math.abs(t - l.hoverAmt[k]) < thr) l.hoverAmt[k] = t;
            }
        }
    }

    // ============================================================ Layout

    private void computeLayout() {
        int w = Math.max(160, getWidth());
        int h = Math.max(160, getHeight());

        panelW = Math.min(owner.getPanelWidth(), w - 48);
        if (panelW < 240) panelW = Math.max(140, w - 24);

        int pipeH = owner.isPipelineVisible() ? PIPELINE : 8;
        tubeH = owner.getTubeHeight();
        panelH = PAD + HEADER + tubeH + pipeH + READOUT + PAD;
        if (panelH > h - 24) {
            tubeH = Math.max(80, tubeH - (panelH - (h - 24)));
            panelH = PAD + HEADER + tubeH + pipeH + READOUT + PAD;
        }

        panelX = (w - panelW) / 2;
        panelY = (h - panelH) / 2;
        tubeTop = panelY + PAD + HEADER;

        int total = levels.size();
        visibleCount = Math.min(total, Math.max(1, owner.getMaxTubes()));
        firstVisible = total - visibleCount;

        int availW = panelW - 2 * PAD;
        int gap = owner.getTubeGap();
        int tw = (availW - gap * (visibleCount - 1)) / Math.max(1, visibleCount);
        tubeW = Math.max(30, Math.min(owner.getTubeWidth(), tw));
        tubeStride = tubeW + gap;

        int used = visibleCount * tubeW + gap * (visibleCount - 1);
        tubesX = panelX + PAD + Math.max(0, (availW - used) / 2);

        pipelineY = tubeTop + tubeH + (owner.isPipelineVisible() ? 20 : 4);
        readoutY = tubeTop + tubeH + pipeH + 4;
    }

    /** Linke Kante des Röhrchens für Ebene {@code level}; {@code -1} wenn unsichtbar. */
    private int tubeXOf(int level) {
        int p = level - firstVisible;
        if (p < 0 || p >= visibleCount) return -1;
        int slot = owner.getFlow() == FCascadeFlow.LEFT_TO_RIGHT ? p : (visibleCount - 1 - p);
        return tubesX + slot * tubeStride;
    }

    /** Innenbereich der Flüssigkeit (ohne Glaswand). */
    private float innerTop()    { return tubeTop + 6f; }
    private float innerBottom() { return tubeTop + tubeH - tubeW * 0.10f - 4f; }
    private float innerHeight() { return Math.max(10f, innerBottom() - innerTop()); }

    /** Summe aller Volumina einer Ebene (mindestens 1). */
    private double volumeSum(Level l) {
        double s = 0;
        for (int i = 0; i < l.size(); i++) {
            FCascadeNode n = l.item(i);
            s += n == null ? 1.0 : n.getVolume();
        }
        return s <= 0 ? 1.0 : s;
    }

    /** Obere Kante der Schicht {@code idx} (Element 0 liegt oben). */
    private float layerTop(Level l, int idx) {
        double sum = volumeSum(l);
        double acc = 0;
        for (int i = 0; i < idx && i < l.size(); i++) {
            FCascadeNode n = l.item(i);
            acc += n == null ? 1.0 : n.getVolume();
        }
        return (float) (innerTop() + innerHeight() * (acc / sum));
    }

    /** Höhe der Schicht {@code idx}. */
    private float layerHeight(Level l, int idx) {
        FCascadeNode n = l.item(idx);
        double v = n == null ? 1.0 : n.getVolume();
        return (float) (innerHeight() * (v / volumeSum(l)));
    }

    /** Y der Flüssigkeitsoberfläche eines Röhrchens. */
    private float surfaceY(Level l) {
        return (float) (innerBottom() - innerHeight() * clamp01(l.fill));
    }

    /** Umriss eines Reagenzglases: eckig oben, halbrund unten. */
    private Shape tubeShape(int x) {
        float w = tubeW;
        float h = tubeH;
        float y = tubeTop;
        float r = w / 2f;
        float tr = Math.min(8f, w * 0.18f);

        GeneralPath p = new GeneralPath();
        p.moveTo(x, y + tr);
        p.quadTo(x, y, x + tr, y);
        p.lineTo(x + w - tr, y);
        p.quadTo(x + w, y, x + w, y + tr);
        p.lineTo(x + w, y + h - r);
        p.quadTo(x + w, y + h, x + w / 2f, y + h);
        p.quadTo(x, y + h, x, y + h - r);
        p.closePath();
        return p;
    }

    private double panelScale() {
        return 0.80 + 0.20 * Math.min(1.15, open);
    }

    // ============================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        if (levels.isEmpty()) return;
        computeLayout();

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            paintVeil(g2);
            if (open < 0.02) return;

            Graphics2D p = (Graphics2D) g2.create();
            try {
                double sc = panelScale();
                p.translate(0, panelY + panelH / 2.0);
                p.scale(1.0, sc);
                p.translate(0, -(panelY + panelH / 2.0));

                paintPanel(p);
                Shape oldClip = p.getClip();
                p.clip(new RoundRectangle2D.Float(panelX + 1f, panelY + 1f,
                        panelW - 2f, panelH - 2f, owner.getPanelArc(), owner.getPanelArc()));

                paintHeader(p);
                paintBloom(p);
                paintPipes(p);
                paintTubes(p);
                paintDrop(p);
                paintPipeline(p);
                paintCommitFlash(p);
                paintReadout(p);

                p.setClip(oldClip);
                paintChips(p);
            } finally {
                p.dispose();
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintVeil(Graphics2D g2) {
        if (veil <= 0.005) return;
        g2.setColor(FColors.withAlpha(owner.getVeilColor(), (float) (owner.getVeilAlpha() * veil)));
        g2.fillRect(0, 0, getWidth(), getHeight());
    }

    private void paintPanel(Graphics2D g2) {
        FTheme t = FTheme.getInstance();
        int a = owner.getPanelArc();
        float al = (float) clamp01(open);

        Shape panel = new RoundRectangle2D.Float(panelX, panelY, panelW, panelH, a, a);

        g2.setColor(FColors.withAlpha(t.getShadow(), al * 0.55f));
        g2.fill(new RoundRectangle2D.Float(panelX + 2f, panelY + 6f, panelW, panelH, a, a));

        g2.setPaint(new GradientPaint(
                0, panelY, FColors.withAlpha(FColors.lighten(t.getSurface(), 0.06f), al * 0.97f),
                0, panelY + panelH, FColors.withAlpha(FColors.darken(t.getSurface(), 0.18f), al * 0.97f)));
        g2.fill(panel);

        g2.setColor(FColors.withAlpha(t.getGlassRim(), al * 0.9f));
        g2.setStroke(new BasicStroke(t.getGeometryConfig().rimStrokeWidth));
        g2.draw(panel);

        g2.setPaint(new GradientPaint(
                0, panelY, FColors.withAlpha(t.getGlassHighlight(), al * 0.30f),
                0, panelY + panelH * 0.35f, FColors.withAlpha(t.getGlassHighlight(), 0f)));
        g2.fill(new RoundRectangle2D.Float(panelX + 1f, panelY + 1f,
                panelW - 2f, panelH * 0.35f, a, a));
    }

    private void paintHeader(Graphics2D g2) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);

        g2.setFont(t.getFont(FFontRole.TITLE));
        FontMetrics fm = g2.getFontMetrics();
        int y = panelY + PAD + fm.getAscent() - 2;
        g2.setColor(FColors.withAlpha(t.getText(), al));
        g2.drawString("Kaskade", panelX + PAD, y);

        Level act = active();
        StringBuilder sb = new StringBuilder();
        sb.append(owner.getTint().getLabel()).append("  ·  Ebene ")
          .append(levels.size());
        if (firstVisible > 0) sb.append(" (").append(firstVisible).append(" ausgeblendet)");
        if (act != null) sb.append("  ·  ").append(act.size()).append(" Einträge");

        String right = sb.toString();
        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fc = g2.getFontMetrics();
        g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.95f));
        g2.drawString(right, panelX + panelW - PAD - fc.stringWidth(right), y);
    }

    private void paintBloom(Graphics2D g2) {
        if (!owner.isBloomEnabled() || owner.getBloomAlpha() <= 0.01f || open < 0.05) return;
        if (panelW < 4 || panelH < 4) return;

        if (glow == null) glow = new FGlowBuffer(panelW, panelH);
        else glow.resize(panelW, panelH);
        glow.clear();

        for (int i = 0; i < levels.size(); i++) {
            int x = tubeXOf(i);
            if (x < 0) continue;
            Level l = levels.get(i);
            if (l.fill < 0.02) continue;

            // Oberfläche leuchtet
            float sy = surfaceY(l);
            Color hi = owner.getLiquidHighlight();
            int seg = Math.max(2, tubeW / 16);
            for (int k = 0; k <= seg; k++) {
                double px = x - panelX + tubeW * k / (double) seg;
                glow.addDisc(px, sy - panelY, Math.max(5.0, tubeW * 0.16),
                             hi.getRed(), hi.getGreen(), hi.getBlue(), 0.10 * l.fill);
            }

            // Überflogene und gewählte Schicht leuchten
            for (int k = 0; k < l.size(); k++) {
                double amt = l.hoverAmt[k];
                boolean chosen = k == l.chosen;
                if (amt < 0.05 && !chosen) continue;
                float ty = layerTop(l, k);
                float th = layerHeight(l, k);
                if (ty + th < sy) continue;
                Color c = owner.colorOfNode(l.item(k), k, l.size());
                double cy = Math.max(sy, ty) + Math.min(th, ty + th - Math.max(sy, ty)) / 2.0;
                double inten = 0.26 * amt + (chosen ? 0.16 : 0.0);
                for (int s = 0; s <= seg; s++) {
                    double px = x - panelX + tubeW * s / (double) seg;
                    glow.addDisc(px, cy - panelY, Math.max(6.0, th * 0.7),
                                 c.getRed(), c.getGreen(), c.getBlue(), inten);
                }
            }
        }

        if (flash > 0.0) {
            Color c = owner.getCommitColor();
            int x = tubeXOf(levels.size() - 1);
            if (x >= 0) {
                glow.addDisc(x + tubeW / 2.0 - panelX,
                             (tubeTop + tubeH * 0.5) - panelY,
                             20 + 90 * (1.0 - flash),
                             c.getRed(), c.getGreen(), c.getBlue(), 0.7 * flash);
            }
        }

        java.awt.Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                clamp01f((float) (owner.getBloomAlpha() * clamp01(open)))));
        g2.translate(panelX, panelY);
        glow.drawTo(g2);
        g2.translate(-panelX, -panelY);
        g2.setComposite(old);
    }

    /** Kubische Bézierkurve von der gewählten Schicht zum nächsten Röhrchen. */
    private CubicCurve2D pipeCurve(int level) {
        int x0 = tubeXOf(level);
        int x1 = tubeXOf(level + 1);
        if (x0 < 0 || x1 < 0) return null;
        Level l = levels.get(level);
        int idx = l.chosen;
        if (idx < 0) return null;

        boolean ltr = owner.getFlow() == FCascadeFlow.LEFT_TO_RIGHT;
        float sy = surfaceY(l);
        float ty = Math.max(sy, layerTop(l, idx));
        float th = layerHeight(l, idx);
        float py0 = Math.min(ty + th / 2f, innerBottom());

        float px0 = ltr ? x0 + tubeW : x0;
        float px1 = x1 + tubeW / 2f;
        float py1 = tubeTop + 2f;

        float mid = (px0 + px1) / 2f;
        return new CubicCurve2D.Float(px0, py0, mid, py0, px1, py0 + (py1 - py0) * 0.15f, px1, py1);
    }

    /** Punkt auf einer kubischen Bézierkurve bei Parameter {@code t}. */
    private static Point2D pointOn(CubicCurve2D c, double t) {
        double u = 1 - t;
        double x = u * u * u * c.getX1() + 3 * u * u * t * c.getCtrlX1()
                 + 3 * u * t * t * c.getCtrlX2() + t * t * t * c.getX2();
        double y = u * u * u * c.getY1() + 3 * u * u * t * c.getCtrlY1()
                 + 3 * u * t * t * c.getCtrlY2() + t * t * t * c.getY2();
        return new Point2D.Double(x, y);
    }

    private void paintPipes(Graphics2D g2) {
        float al = (float) clamp01(open);
        for (int i = 0; i < levels.size() - 1; i++) {
            CubicCurve2D c = pipeCurve(i);
            if (c == null) continue;

            g2.setColor(FColors.withAlpha(FColors.darken(owner.getPipeColor(), 0.55f), al * 0.85f));
            g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(c);

            g2.setColor(FColors.withAlpha(owner.getPipeColor(), al * 0.55f));
            g2.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(c);

            g2.setColor(FColors.withAlpha(owner.getLiquidHighlight(), al * 0.35f));
            g2.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(c);
        }
    }

    private void paintTubes(Graphics2D g2) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);

        for (int i = 0; i < levels.size(); i++) {
            int x = tubeXOf(i);
            if (x < 0) continue;
            Level l = levels.get(i);
            Shape tube = tubeShape(x);
            boolean isActive = i == activeLevel();

            // ---- Glaskörper ----
            g2.setPaint(new GradientPaint(x, 0, FColors.withAlpha(owner.getGlassColor(),
                            owner.getGlassAlpha() * al),
                    x + tubeW, 0, FColors.withAlpha(owner.getGlassColor(),
                            owner.getGlassAlpha() * al * 0.35f)));
            g2.fill(tube);

            Shape oldClip = g2.getClip();
            g2.clip(tube);

            float sy = surfaceY(l);
            // ---- Schichten unterhalb der Oberfläche ----
            for (int k = 0; k < l.size(); k++) {
                paintLayer(g2, l, i, k, x, sy, al, isActive);
            }

            // ---- Meniskus mit Welle ----
            if (l.fill > 0.01 && l.fill < 1.35) {
                paintMeniscus(g2, x, sy, al, i);
            }

            // ---- Bläschen ----
            if (owner.isBubblesVisible() && owner.isAnimated() && l.fill > 0.05) {
                paintBubbles(g2, i, x, sy, al);
            }

            g2.setClip(oldClip);

            // ---- Glanzstreifen ----
            float shw = Math.max(2f, tubeW * 0.13f);
            g2.setPaint(new GradientPaint(
                    x + tubeW * 0.16f, 0, FColors.withAlpha(Color.WHITE, al * 0.22f),
                    x + tubeW * 0.16f + shw, 0, FColors.withAlpha(Color.WHITE, 0f)));
            Shape sc = g2.getClip();
            g2.clip(tube);
            g2.fill(new Rectangle2D.Float(x + tubeW * 0.16f, tubeTop + 2, shw, tubeH - 4));
            g2.setClip(sc);

            // ---- Rohrwand ----
            g2.setColor(FColors.withAlpha(t.getGlassRim(),
                    al * (isActive ? 0.95f : 0.60f)));
            g2.setStroke(new BasicStroke(isActive ? 1.7f : 1.2f));
            g2.draw(tube);

            // ---- Kopfbeschriftung: Name der Ebene ----
            String head = i == 0 ? "Start"
                        : (l.parent != null ? l.parent.getLabel() : "Ebene " + (i + 1));
            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fc = g2.getFontMetrics();
            String shown = clip(head, fc, tubeW);
            g2.setColor(FColors.withAlpha(isActive ? t.getText() : t.getTextMuted(),
                        al * (isActive ? 1.0f : 0.75f)));
            g2.drawString(shown, x + (tubeW - fc.stringWidth(shown)) / 2f, tubeTop - 7);
        }
    }

    private void paintLayer(Graphics2D g2, Level l, int level, int idx,
                            int x, float sy, float al, boolean isActive) {
        FCascadeNode n = l.item(idx);
        if (n == null) return;

        float ty = layerTop(l, idx);
        float th = layerHeight(l, idx);
        float bottom = ty + th;
        if (bottom <= sy) return;                      // noch nicht "eingefüllt"

        float top = Math.max(ty, sy);
        float hh = bottom - top;
        if (hh < 0.6f) return;

        double hov = l.hoverAmt[idx];
        boolean chosen = idx == l.chosen;
        boolean matched = l.match[idx];

        Color c = owner.colorOfNode(n, idx, l.size());
        float a = owner.getLiquidAlpha() * al;
        if (!matched) a = owner.getClearAlpha() * al;
        if (!n.isEnabled()) a *= 0.5f;
        a *= (float) (0.88 + 0.12 * hov);
        if (phase == FCascadePhase.COMMITTING && !chosen) a *= (float) Math.max(0.0, 1.0 - commitProg);

        g2.setPaint(new GradientPaint(x, top, FColors.withAlpha(FColors.lighten(c, 0.22f), a),
                                      x, bottom, FColors.withAlpha(FColors.darken(c, 0.22f), a)));
        g2.fill(new Rectangle2D.Float(x, top, tubeW, hh));

        // Trennlinie zwischen den Schichten
        if (ty > sy) {
            g2.setColor(FColors.withAlpha(FColors.lighten(c, 0.55f), a * 0.55f));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new Line2D.Float(x, ty, x + tubeW, ty));
        }

        // Hover-Aufhellung
        if (hov > 0.01) {
            g2.setColor(FColors.withAlpha(Color.WHITE, (float) (0.14 * hov) * al));
            g2.fill(new Rectangle2D.Float(x, top, tubeW, hh));
        }

        // Marker der gewählten Schicht
        if (chosen) {
            g2.setColor(FColors.withAlpha(owner.getCommitColor(), al * 0.9f));
            g2.fill(new Rectangle2D.Float(x, top, 3.2f, hh));
        }

        // Beschriftung
        if (owner.isLayerLabelsVisible() && hh >= 14f && matched) {
            FTheme t = FTheme.getInstance();
            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fm = g2.getFontMetrics();
            String s = clip(n.getLabel(), fm, tubeW - 14);
            float tx = x + (tubeW - fm.stringWidth(s)) / 2f;
            float tyy = top + hh / 2f + fm.getAscent() / 2f - 2f;

            g2.setColor(FColors.withAlpha(Color.BLACK, a * 0.45f));
            g2.drawString(s, tx + 0.8f, tyy + 0.8f);
            g2.setColor(FColors.withAlpha(Color.WHITE, Math.min(1f, a * 1.05f)));
            g2.drawString(s, tx, tyy);

            // Hinweis auf Kinder
            if (!n.isLeaf()) {
                float cxp = x + tubeW - 9f;
                g2.setColor(FColors.withAlpha(Color.WHITE, a * 0.75f));
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                float cy = top + hh / 2f;
                g2.draw(new Line2D.Float(cxp - 3f, cy - 3.5f, cxp + 1f, cy));
                g2.draw(new Line2D.Float(cxp + 1f, cy, cxp - 3f, cy + 3.5f));
            }

            // Glyph
            if (n.getIcon() != null && hh >= 24f && hov > 0.15) {
                int dim = 14;
                Graphics2D ig = (Graphics2D) g2.create();
                ig.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                ig.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        clamp01f((float) (a * hov))));
                ig.translate(x + 5, top + hh / 2f - dim / 2.0);
                try {
                    ((FIcon) n.getIcon()).paintGlyph(ig, dim);
                } catch (RuntimeException ignore) {
                    // defektes Fremd-Glyph darf den Paint-Pfad nicht abbrechen
                }
                ig.dispose();
            }
        }
    }

    private void paintMeniscus(Graphics2D g2, int x, float sy, float al, int level) {
        Color hi = owner.getLiquidHighlight();
        if (!owner.isWavesVisible() || !owner.isAnimated()) {
            g2.setColor(FColors.withAlpha(hi, al * 0.75f));
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new Line2D.Float(x, sy, x + tubeW, sy));
            return;
        }

        GeneralPath wave = new GeneralPath();
        int steps = Math.max(6, tubeW / 6);
        double amp = Math.min(3.2, tubeW * 0.035);
        for (int k = 0; k <= steps; k++) {
            double t = k / (double) steps;
            double px = x + t * tubeW;
            double py = sy + Math.sin(t * Math.PI * 2.2 + clock * 3.4 + level * 1.7) * amp;
            if (k == 0) wave.moveTo(px, py); else wave.lineTo(px, py);
        }
        g2.setColor(FColors.withAlpha(hi, al * 0.80f));
        g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(wave);

        g2.setColor(FColors.withAlpha(hi, al * 0.20f));
        g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(wave);
    }

    private void paintBubbles(Graphics2D g2, int level, int x, float sy, float al) {
        float bottom = innerBottom();
        float span = bottom - sy;
        if (span < 8f) return;

        for (int k = 0; k < BUBBLES; k++) {
            double seed = level * 5.13 + k * 3.717;
            double speed = 0.30 + 0.26 * frac(Math.sin(seed) * 43758.5453);
            double ph = frac(clock * speed + frac(Math.cos(seed) * 12345.6789));
            double xr = 0.16 + 0.68 * frac(Math.sin(seed * 1.7) * 9871.123);
            double r = 1.3 + 1.8 * frac(Math.cos(seed * 2.3) * 5127.77);

            float by = (float) (bottom - span * ph);
            float bx = (float) (x + tubeW * xr);
            float a = (float) (0.32 * Math.sin(ph * Math.PI)) * al;
            if (a <= 0.01f) continue;

            g2.setColor(FColors.withAlpha(owner.getLiquidHighlight(), a));
            g2.fill(new Ellipse2D.Double(bx - r, by - r, 2 * r, 2 * r));
        }
    }

    /** Der Tropfen, der während {@link FCascadePhase#POURING} durch das Rohr läuft. */
    private void paintDrop(Graphics2D g2) {
        if (phase != FCascadePhase.POURING || levels.size() < 2) return;
        CubicCurve2D c = pipeCurve(levels.size() - 2);
        if (c == null) return;

        float al = (float) clamp01(open);
        Color dc = owner.getTint().dropColor();
        Level src = levels.get(levels.size() - 2);
        if (src.chosen >= 0) dc = owner.colorOfNode(src.item(src.chosen), src.chosen, src.size());

        // Schweif aus mehreren kleineren Tropfen
        for (int k = 4; k >= 0; k--) {
            double t = dropProg - k * 0.055;
            if (t < 0 || t > 1) continue;
            Point2D p = pointOn(c, t);
            double r = (5.2 - k * 0.75) * (0.75 + 0.25 * Math.sin(t * Math.PI));
            if (r < 0.5) continue;
            float a = al * (float) (0.95 - k * 0.17);
            g2.setColor(FColors.withAlpha(dc, a));
            g2.fill(new Ellipse2D.Double(p.getX() - r, p.getY() - r, 2 * r, 2 * r));
        }

        Point2D head = pointOn(c, dropProg);
        g2.setColor(FColors.withAlpha(owner.getLiquidHighlight(), al * 0.8f));
        g2.fill(new Ellipse2D.Double(head.getX() - 1.6, head.getY() - 2.4, 3.2, 3.2));
    }

    /** Rohrleitung unter den Röhrchen: der Pfad als verbundene Leitung. */
    private void paintPipeline(Graphics2D g2) {
        if (!owner.isPipelineVisible()) return;
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);

        List<String> names = new ArrayList<String>();
        names.add("Start");
        for (int i = 0; i < levels.size(); i++) {
            Level l = levels.get(i);
            if (l.chosen >= 0 && l.item(l.chosen) != null) names.add(l.item(l.chosen).getLabel());
        }

        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        int gap = 26;
        int total = 0;
        for (int i = 0; i < names.size(); i++) {
            total += fm.stringWidth(names.get(i));
            if (i > 0) total += gap;
        }
        int x = panelX + PAD;
        int avail = panelW - 2 * PAD;
        if (total < avail) x += (avail - total) / 2;

        float y = pipelineY;
        int prevEnd = -1;
        for (int i = 0; i < names.size(); i++) {
            String s = names.get(i);
            int sw = fm.stringWidth(s);
            if (x + sw > panelX + panelW - PAD) break;

            if (prevEnd >= 0) {
                // Leitungsstück mit Verbindungsstück in der Mitte
                g2.setColor(FColors.withAlpha(FColors.darken(owner.getPipeColor(), 0.5f), al * 0.9f));
                g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Float(prevEnd + 6, y - 4, x - 6, y - 4));
                g2.setColor(FColors.withAlpha(owner.getPipeColor(), al * 0.7f));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Float(prevEnd + 6, y - 4, x - 6, y - 4));

                float mx = (prevEnd + 6 + x - 6) / 2f;
                g2.setColor(FColors.withAlpha(owner.getPipeColor(), al * 0.85f));
                g2.fill(new Ellipse2D.Float(mx - 2.6f, y - 6.6f, 5.2f, 5.2f));
            }

            boolean last = i == names.size() - 1;
            g2.setColor(FColors.withAlpha(last ? t.getText() : t.getTextMuted(),
                        al * (last ? 1.0f : 0.85f)));
            g2.drawString(s, x, y);
            prevEnd = x + sw;
            x = prevEnd + gap;
        }
    }

    private void paintCommitFlash(Graphics2D g2) {
        if (flash <= 0.0) return;
        int x = tubeXOf(levels.size() - 1);
        if (x < 0) return;
        double cx = x + tubeW / 2.0;
        double cy = tubeTop + tubeH * 0.55;
        double r = 14 + 80 * (1.0 - flash);

        g2.setColor(FColors.withAlpha(owner.getCommitColor(), (float) (0.8 * flash)));
        g2.setStroke(new BasicStroke((float) Math.max(1.0, 5.0 * flash)));
        g2.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));

        double r2 = r * 0.6;
        g2.setColor(FColors.withAlpha(Color.WHITE, (float) (0.45 * flash)));
        g2.setStroke(new BasicStroke((float) Math.max(0.8, 3.0 * flash)));
        g2.draw(new Ellipse2D.Double(cx - r2, cy - r2, 2 * r2, 2 * r2));
    }

    private void paintReadout(Graphics2D g2) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        Level act = active();
        FCascadeNode n = act == null ? null : act.item(act.hover);

        int x0 = panelX + PAD;
        int wAll = panelW - 2 * PAD;
        float y = readoutY;

        g2.setColor(FColors.withAlpha(t.getGlassRim(), al * 0.25f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Line2D.Float(x0, y, x0 + wAll, y));

        g2.setFont(t.getFont(FFontRole.LABEL));
        FontMetrics fm = g2.getFontMetrics();
        int baseline = (int) (y + 12 + fm.getAscent());

        if (n != null && act != null) {
            g2.setColor(FColors.withAlpha(owner.colorOfNode(n, act.hover, act.size()), al));
            g2.fill(new Ellipse2D.Float(x0, baseline - 8, 8, 8));

            g2.setColor(FColors.withAlpha(t.getText(), al));
            g2.drawString(n.getLabel(), x0 + 15, baseline);
            int x = x0 + 15 + fm.stringWidth(n.getLabel()) + 14;

            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fc = g2.getFontMetrics();

            String kind = n.isLeaf() ? "Blatt"
                        : (n.getChildCount() + (n.getChildCount() == 1 ? " Eintrag" : " Einträge"));
            g2.setColor(FColors.withAlpha(owner.getPipeColor(), al * 0.95f));
            g2.drawString(kind, x, baseline);
            x += fc.stringWidth(kind) + 14;

            if (n.getDetail() != null && n.getDetail().length() > 0
                    && x + fc.stringWidth(n.getDetail()) < x0 + wAll) {
                g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.95f));
                g2.drawString(n.getDetail(), x, baseline);
            }
            if (!n.isEnabled()) {
                String off = "gesperrt";
                g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.8f));
                g2.drawString(off, x0 + wAll - fc.stringWidth(off), baseline);
            }
        } else {
            g2.setFont(t.getFont(FFontRole.CAPTION));
            g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.9f));
            g2.drawString(hintText(), x0, baseline);
        }

        if (filter.length() > 0 && act != null) {
            int hits = 0;
            for (int i = 0; i < act.match.length; i++) if (act.match[i]) hits++;
            String f = "Filter: " + filter + "   (" + hits + "/" + act.size() + ")";
            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fc = g2.getFontMetrics();
            g2.setColor(FColors.withAlpha(t.getText(), al));
            g2.drawString(f, x0 + wAll - fc.stringWidth(f), (int) (y + 12 + fc.getAscent()) + 18);
        }
    }

    private String hintText() {
        if (phase == FCascadePhase.POURING)  return "Läuft ein …";
        if (phase == FCascadePhase.DRAINING) return "Läuft zurück …";
        if (owner.isTypeAheadEnabled()) {
            return "Tippen filtert  ·  ↑↓ Schicht  ·  → tiefer  ·  ← zurück  ·  ENTER wählt  ·  ESC schließt";
        }
        return "↑↓ Schicht  ·  → tiefer  ·  ← zurück  ·  ENTER wählt  ·  ESC schließt";
    }

    private void paintChips(Graphics2D g2) {
        if (!owner.isHoverChipVisible()) return;
        if (phase == FCascadePhase.COMMITTING) return;
        FTheme t = FTheme.getInstance();

        for (int i = 0; i < levels.size(); i++) {
            int x = tubeXOf(i);
            if (x < 0) continue;
            Level l = levels.get(i);
            float sy = surfaceY(l);
            for (int k = 0; k < l.size(); k++) {
                double vis = l.hoverAmt[k];
                if (vis < 0.05) continue;
                FCascadeNode n = l.item(k);
                if (n == null) continue;
                float ty = Math.max(sy, layerTop(l, k));
                float th = layerHeight(l, k);
                paintChip(g2, t, n, x, ty + th / 2f, (float) (vis * clamp01(open)));
            }
        }
    }

    private void paintChip(Graphics2D g2, FTheme t, FCascadeNode n,
                           int tubeX, float cy, float a) {
        Font fLabel = t.getFont(FFontRole.LABEL);
        Font fSub   = t.getFont(FFontRole.CAPTION);

        g2.setFont(fLabel);
        FontMetrics fm = g2.getFontMetrics();
        String label = n.getLabel();
        String sub = n.getDetail() != null && n.getDetail().length() > 0
                   ? n.getDetail()
                   : (n.isLeaf() ? "Blatt" : n.getChildCount() + " Einträge");

        int tw = fm.stringWidth(label);
        int th = fm.getHeight();
        FontMetrics fc = g2.getFontMetrics(fSub);
        int sw = fc.stringWidth(sub);
        int sh = fc.getHeight();

        int padX = 9, padY = 5;
        int w = Math.max(tw, sw) + 2 * padX;
        int h = th + sh + 2 * padY;

        boolean ltr = owner.getFlow() == FCascadeFlow.LEFT_TO_RIGHT;
        int bx = ltr ? tubeX + tubeW + 12 : tubeX - w - 12;
        if (bx + w > panelX + panelW - 6) bx = tubeX - w - 12;
        if (bx < panelX + 6) bx = tubeX + tubeW + 12;
        bx = clamp(bx, panelX + 4, Math.max(panelX + 4, panelX + panelW - w - 4));
        int by = clamp((int) Math.round(cy - h / 2.0),
                       panelY + 4, Math.max(panelY + 4, panelY + panelH - h - 4));

        Shape box = new RoundRectangle2D.Float(bx, by, w, h, 12, 12);

        g2.setColor(FColors.withAlpha(t.getShadow(), a * 0.5f));
        g2.fill(new RoundRectangle2D.Float(bx + 1.5f, by + 2.5f, w, h, 12, 12));
        g2.setColor(FColors.withAlpha(FColors.darken(t.getSurface(), 0.14f), a * 0.94f));
        g2.fill(box);
        g2.setColor(FColors.withAlpha(owner.getPipeColor(), a * 0.85f));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(box);

        g2.setColor(FColors.withAlpha(t.getGlassHighlight(), a * 0.26f));
        g2.fill(new RoundRectangle2D.Float(bx + 1f, by + 1f, w - 2f, h * 0.45f, 11, 11));

        g2.setFont(fLabel);
        g2.setColor(FColors.withAlpha(t.getText(), a));
        g2.drawString(label, bx + padX, by + padY + fm.getAscent());

        g2.setFont(fSub);
        g2.setColor(FColors.withAlpha(t.getTextMuted(), a * 0.9f));
        g2.drawString(sub, bx + padX, by + padY + th + fc.getAscent() - 1);
    }

    private static String clip(String s, FontMetrics fm, float maxW) {
        if (s == null) return "";
        if (maxW <= 0) return "";
        if (fm.stringWidth(s) <= maxW) return s;
        String ell = "…";
        int i = s.length();
        while (i > 0 && fm.stringWidth(s.substring(0, i) + ell) > maxW) i--;
        return s.substring(0, Math.max(0, i)) + ell;
    }

    // ============================================================ Navigation

    /** Steigt in die Schicht {@code idx} der aktiven Ebene ab. */
    private void descend(int idx) {
        Level l = active();
        if (l == null) return;
        FCascadeNode n = l.item(idx);
        if (n == null || !n.isEnabled() || !l.match[idx]) return;

        if (n.isLeaf()) {
            commit(idx);
            return;
        }
        l.chosen = idx;
        l.hover = -1;
        // Filter gilt immer nur für die aktive Ebene – die verlassene wird
        // zurückgesetzt, damit sie beim Zurücklaufen wieder vollständig ist.
        clearMatches(l);
        levels.add(new Level(n, new ArrayList<FCascadeNode>(n.getChildren())));
        filter = "";
        dropProg = 0.0;
        phase = FCascadePhase.POURING;
        owner.fireLevelEntered(n, levels.size() - 1);
        ensureRunning();
        repaint();
    }

    /** Läuft auf {@code count} Ebenen zurück (mindestens 1). */
    private void goBackTo(int count) {
        if (count < 1) count = 1;
        if (count >= levels.size()) return;
        drainTarget = count;
        filter = "";
        for (int i = count - 1; i < levels.size(); i++) {
            if (i >= 0 && i < levels.size()) levels.get(i).hover = -1;
        }
        if (count - 1 >= 0 && count - 1 < levels.size()) {
            Level target = levels.get(count - 1);
            target.chosen = -1;
            clearMatches(target);          // Ebene kommt ungefiltert zurück
        }
        phase = FCascadePhase.DRAINING;
        ensureRunning();
        repaint();
    }

    /** Schließt die Auswahl mit der Schicht {@code idx} der aktiven Ebene ab. */
    private void commit(int idx) {
        Level l = active();
        if (l == null) return;
        FCascadeNode n = l.item(idx);
        if (n == null || !n.isEnabled() || !l.match[idx]) return;

        l.chosen = idx;
        l.hover = -1;

        List<FCascadeNode> path = new ArrayList<FCascadeNode>();
        for (int i = 0; i < levels.size() - 1; i++) {
            Level p = levels.get(i);
            FCascadeNode c = p.item(p.chosen);
            if (c != null) path.add(c);
        }
        path.add(n);
        owner.commitSelection(path);

        commitProg = 0.0;
        flash = 0.0;
        phase = FCascadePhase.COMMITTING;
        ensureRunning();
        repaint();
    }

    // ============================================================ Interaktion

    private void installHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)   { updateHover(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); }

            @Override public void mouseReleased(MouseEvent e) {
                if (phase != FCascadePhase.READY) return;
                if (!inPanel(e.getX(), e.getY())) { beginClose(); return; }

                int lvl = tubeAt(e.getX());
                if (lvl < 0) return;
                int idx = layerAt(lvl, e.getY());
                if (idx < 0) return;

                if (lvl < activeLevel()) {
                    // Klick auf ein früheres Röhrchen: erst dorthin zurücklaufen
                    goBackTo(lvl + 1);
                    Level l = levels.get(lvl);
                    if (l.match[idx]) l.hover = idx;
                    return;
                }
                descend(idx);
            }

            @Override public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
                step(e.getWheelRotation() > 0 ? 1 : -1);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { handleKeyPressed(e); }
            @Override public void keyTyped(KeyEvent e)   { handleKeyTyped(e); }
        });
    }

    private void handleKeyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_ESCAPE) {
            if (filter.length() > 0) { filter = ""; syncFilter(); }
            else beginClose();
            e.consume();
            return;
        }
        if (phase != FCascadePhase.READY) { e.consume(); return; }

        Level l = active();
        if (l == null) return;

        if (k == KeyEvent.VK_DOWN) {
            step(1);
            e.consume();
        } else if (k == KeyEvent.VK_UP) {
            step(-1);
            e.consume();
        } else if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_ENTER) {
            int idx = l.hover >= 0 ? l.hover : firstMatch(l);
            if (idx >= 0) descend(idx);
            e.consume();
        } else if (k == KeyEvent.VK_LEFT) {
            if (levels.size() > 1) goBackTo(levels.size() - 1);
            e.consume();
        } else if (k == KeyEvent.VK_SPACE) {
            int idx = l.hover >= 0 ? l.hover : firstMatch(l);
            if (idx >= 0) commit(idx);
            e.consume();
        } else if (k == KeyEvent.VK_BACK_SPACE) {
            if (owner.isTypeAheadEnabled() && filter.length() > 0) {
                filter = filter.substring(0, filter.length() - 1);
                syncFilter();
            } else if (levels.size() > 1) {
                goBackTo(levels.size() - 1);
            }
            e.consume();
        }
    }

    private void handleKeyTyped(KeyEvent e) {
        if (!owner.isTypeAheadEnabled() || phase != FCascadePhase.READY) return;
        char c = e.getKeyChar();
        if (c < ' ' || c == KeyEvent.CHAR_UNDEFINED) return;
        if (filter.length() >= 24) return;
        filter += c;
        syncFilter();
    }

    /** Aktualisiert die Trefferflags der aktiven Ebene. */
    private void syncFilter() {
        Level l = active();
        if (l == null) return;
        String needle = filter.toLowerCase();
        for (int i = 0; i < l.size(); i++) {
            FCascadeNode n = l.item(i);
            l.match[i] = n != null && n.matches(needle);
        }
        if (l.hover >= 0 && l.hover < l.match.length && !l.match[l.hover]) setHover(l, -1);
        if (l.hover < 0 && filter.length() > 0) setHover(l, firstMatch(l));
        ensureRunning();
        repaintPanel();
    }

    /** Verschiebt den Hover in der aktiven Ebene um {@code dir} Treffer. */
    private void step(int dir) {
        if (phase != FCascadePhase.READY) return;
        Level l = active();
        if (l == null || l.size() == 0) return;

        int start = l.hover < 0 ? (dir > 0 ? -1 : 0) : l.hover;
        int n = l.size();
        for (int s = 1; s <= n; s++) {
            int i = ((start + dir * s) % n + n) % n;
            FCascadeNode node = l.item(i);
            if (l.match[i] && node != null && node.isEnabled()) {
                setHover(l, i);
                return;
            }
        }
    }

    /** Hebt einen Filter auf einer Ebene wieder auf. */
    private static void clearMatches(Level l) {
        if (l == null) return;
        for (int i = 0; i < l.match.length; i++) l.match[i] = true;
    }

    private int firstMatch(Level l) {
        for (int i = 0; i < l.size(); i++) {
            FCascadeNode n = l.item(i);
            if (l.match[i] && n != null && n.isEnabled()) return i;
        }
        return -1;
    }

    private void updateHover(int mx, int my) {
        int lvl = tubeAt(mx);
        if (lvl < 0) {
            Level a = active();
            if (a != null && a.hover >= 0) setHover(a, -1);
            return;
        }
        Level l = levels.get(lvl);
        int idx = layerAt(lvl, my);
        // Hover in anderen Röhrchen löschen
        for (int i = 0; i < levels.size(); i++) {
            if (i != lvl && levels.get(i).hover >= 0) levels.get(i).hover = -1;
        }
        setHover(l, idx);
    }

    private void setHover(Level l, int idx) {
        if (idx >= 0 && (idx >= l.size() || !l.match[idx])) idx = -1;
        if (l.hover == idx) return;
        l.hover = idx;
        owner.fireHover(l.item(idx));
        ensureRunning();
        repaintPanel();
    }

    private boolean inPanel(int x, int y) {
        return x >= panelX && x <= panelX + panelW && y >= panelY && y <= panelY + panelH;
    }

    /** Ebenenindex des Röhrchens unter {@code mx} oder {@code -1}. */
    private int tubeAt(int mx) {
        if (tubeStride <= 0 || visibleCount <= 0) return -1;
        int rel = mx - tubesX;
        if (rel < 0) return -1;
        int slot = rel / tubeStride;
        if (slot < 0 || slot >= visibleCount) return -1;
        if (rel - slot * tubeStride > tubeW + 4) return -1;
        int p = owner.getFlow() == FCascadeFlow.LEFT_TO_RIGHT ? slot : (visibleCount - 1 - slot);
        int level = firstVisible + p;
        return (level < 0 || level >= levels.size()) ? -1 : level;
    }

    /** Schichtindex in Ebene {@code level} unter {@code my} oder {@code -1}. */
    private int layerAt(int level, int my) {
        if (level < 0 || level >= levels.size()) return -1;
        Level l = levels.get(level);
        float sy = surfaceY(l);
        if (my < sy - 2 || my > innerBottom() + 2) return -1;

        for (int i = 0; i < l.size(); i++) {
            float ty = layerTop(l, i);
            float th = layerHeight(l, i);
            if (ty + th <= sy) continue;                    // noch nicht eingefüllt
            float top = Math.max(ty, sy);
            if (my >= top && my <= ty + th) {
                FCascadeNode n = l.item(i);
                if (n == null || !n.isEnabled() || !l.match[i]) return -1;
                return i;
            }
        }
        return -1;
    }

    // ============================================================ Hilfen

    /** Nachkommaanteil &mdash; Basis des deterministischen Pseudo-Zufalls. */
    private static double frac(double v) {
        double f = v - Math.floor(v);
        return f < 0 ? f + 1.0 : f;
    }

    private static int clamp(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    private static float clamp01f(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
