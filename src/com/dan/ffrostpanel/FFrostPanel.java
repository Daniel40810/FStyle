package com.dan.ffrostpanel;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Composite;
import java.awt.Container;
import java.awt.Cursor;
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
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Ein Panel, das zufrieren kann.
 *
 * <p>{@code FFrostPanel} ist ein gewöhnlicher Container &mdash; Komponenten
 * werden hineingelegt wie in jedes {@link JPanel}. Auf Kommando wächst
 * Eis über die Fläche, sperrt den Inhalt und gibt ihn beim Auftauen wieder
 * frei. Damit ist es der gesperrte Zustand für ganze Formulare, Karten oder
 * Diagramme, ohne dass jede einzelne Komponente davon wissen muss.</p>
 *
 * <p>Die Kristalle entstehen nicht aus einer Textur, sondern wachsen wirklich:
 * <b>diffusionsbegrenzte Anlagerung</b>. Ein Teilchen taumelt zufällig über die
 * Fläche, bis es an bestehendes Eis stößt, und friert genau dort fest. Weil
 * hervorstehende Spitzen ein taumelndes Teilchen zuerst einfangen, wachsen sie
 * schneller weiter als die Buchten &mdash; aus dieser einen Regel entstehen die
 * Verästelungen von selbst. Über {@link FFrostPattern} lässt sich die Form von
 * feinen Farnen bis zu kompaktem Raureif verschieben.</p>
 *
 * <p>Was dabei animiert wird:</p>
 * <ul>
 *   <li><b>Anfrieren</b> &mdash; Äste wachsen vom {@link FFrostSeed Startpunkt}
 *       her über die Scheibe, der Beschlag zieht mit der Deckung auf.</li>
 *   <li><b>Funkeln</b> &mdash; einzelne Facetten blitzen kurz auf.</li>
 *   <li><b>Auftauen</b> &mdash; ein Loch frisst sich mit weicher Kante von der
 *       Klickstelle nach außen, am Rand laufen Schmelztropfen ab.</li>
 *   <li><b>Handwärme</b> &mdash; mit {@link #setMeltOnHover(boolean)} taut die
 *       Scheibe unter dem Zeiger auf und friert danach wieder zu.</li>
 * </ul>
 *
 * <pre>{@code
 * FFrostPanel p = new FFrostPanel();
 * p.setLayout(new GridLayout(3, 2, 8, 8));
 * p.add(new FButton("Speichern"));
 * p.setFrostText("Gesperrt");
 * p.freeze();
 * }</pre>
 *
 * @author com.dan
 */
public class FFrostPanel extends JPanel {

    // ================================================================= Farben

    private FFrostPalette palette   = FFrostPalette.GLACIER;
    private Color rimColor          = new Color(140, 200, 255, 150);
    private Color textColor         = new Color(0xEA, 0xFB, 0xFF);
    private Color subTextColor      = new Color(0xC8, 0xD8, 0xE6);
    private Color shadowColor       = new Color(0, 0, 0, 90);
    private Color glassHighlight    = new Color(255, 255, 255, 110);

    // ============================================================= Geometrie

    private int    gridScale     = 3;
    private double crystalWidth  = 1.7;
    private double glowWidth     = 4.4;
    private int    cornerArc     = 0;
    private int    rimThickness  = 10;
    private float  rimStrokeWidth = 1.6f;

    // ============================================================== Wachstum

    private FFrostPattern pattern = FFrostPattern.DENDRITE;
    private FFrostSeed    seed    = FFrostSeed.EDGES;

    private int    walkersPerFrame = 90;
    private int    maxSteps        = 46;
    private double spawnRingMin    = 3;
    private double spawnRingMax    = 12;
    private double targetCoverage  = 0.34;
    private int    randomSeeds     = 7;

    // ============================================================== Auftauen

    private double thawSpeed    = 9.0;
    private double warmRadius   = 46;
    private double refreezeDelay = 40;

    // ================================================================ Optik

    private double veilOpacity  = 0.30;
    private double frostOpacity = 0.92;
    private int    sparkleCount = 26;
    private double dripRate     = 0.20;

    // ================================================================= Flags

    private boolean animated       = true;
    private boolean blockInput     = true;
    private boolean thawOnClick    = true;
    private boolean meltOnHover    = false;
    private boolean sparkleEnabled = true;
    private boolean veilEnabled    = true;
    private boolean rimVisible     = true;
    private boolean glassEffects   = true;
    private boolean dripEnabled    = true;
    private boolean textVisible    = true;
    private boolean snowflakeVisible = true;
    private boolean autoFreeze     = false;

    private String frostText    = "Gesperrt";
    private String frostSubText = "Zum Auftauen klicken";

    // =============================================================== Zustand

    private FFrostState state = FFrostState.CLEAR;

    private byte[] ice;
    private int[]  iceList;
    private int    iceListSize;
    private int    iceCount;
    private int    cols, rows;

    private BufferedImage frostImg;
    private int lastW = -1, lastH = -1, lastScale = -1;

    private double coverage;
    private double veilAnim;
    private double textAnim;

    private double thawX, thawY, thawRadius;
    private double warmX = -1, warmY = -1;
    private boolean warmActive;
    private int     warmCooldown;

    private int[]   sparkleCells;
    private double[] sparklePhase;
    private int      sparkleAge;

    private final List<Drop> drops = new ArrayList<Drop>();
    private final List<Component> blocked = new ArrayList<Component>();

    private int frame;

    private final Random rnd = new Random(20260730L);
    private final CopyOnWriteArrayList<FFrostPanelListener> listeners =
            new CopyOnWriteArrayList<FFrostPanelListener>();

    private Timer timer;

    // ================================================================ Aufbau

    public FFrostPanel() {
        setOpaque(false);
        setFont(FTheme.getInstance().getFont(FFontRole.LABEL));
        installInput();
    }

    /** Legt das Panel an und friert es sofort ein. */
    public FFrostPanel(boolean frozen) {
        this();
        if (frozen) {
            autoFreeze = true;
        }
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (!state.hasIce()) return;
                fireIceClicked(e.getX(), e.getY());
                if (thawOnClick) thawFrom(e.getX(), e.getY());
            }

            @Override public void mouseMoved(MouseEvent e) {
                warmX = e.getX();
                warmY = e.getY();
                if (meltOnHover && state.hasIce()) {
                    warmActive = true;
                    warmCooldown = (int) refreezeDelay;
                    ensureRunning();
                }
            }

            @Override public void mouseExited(MouseEvent e) {
                warmActive = false;
            }

            @Override public void mouseDragged(MouseEvent e) {
                warmX = e.getX();
                warmY = e.getY();
                if (meltOnHover && state.hasIce()) {
                    warmActive = true;
                    warmCooldown = (int) refreezeDelay;
                    ensureRunning();
                }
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
        if (autoFreeze && state == FFrostState.CLEAR) freeze();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    /**
     * Solange Eis liegt, überlappt das Overlay die Kinder &mdash; Swing darf
     * dann nicht davon ausgehen, dass sich Kinder unabhängig neu zeichnen
     * dürfen.
     */
    @Override
    public boolean isOptimizedDrawingEnabled() {
        return !state.hasIce();
    }

    // ============================================================= Steuerung

    /** Lässt die Scheibe zufrieren. */
    public void freeze() {
        ensureGrid(true);
        setState(FFrostState.FREEZING);
        applyInputBlock();
        ensureRunning();
        repaint();
    }

    /** Friert ohne Animation sofort vollständig zu. */
    public void freezeInstantly() {
        ensureGrid(true);
        setState(FFrostState.FREEZING);
        growUntilTarget(400);
        coverage = targetCoverage;
        veilAnim = 1;
        textAnim = 1;
        setState(FFrostState.FROZEN);
        applyInputBlock();
        fireFrozen();
        repaint();
    }

    /** Taut von der Mitte her auf. */
    public void thaw() {
        thawFrom(getWidth() / 2, getHeight() / 2);
    }

    /** Taut von einer Stelle aus auf. */
    public void thawFrom(int x, int y) {
        if (!state.hasIce()) return;
        thawX = x;
        thawY = y;
        thawRadius = 0;
        setState(FFrostState.THAWING);
        ensureRunning();
        repaint();
    }

    /** Kurzform für {@link #freeze()} beziehungsweise {@link #thaw()}. */
    public void setFrozen(boolean b) {
        if (b && !state.hasIce()) freeze();
        else if (!b && state.hasIce()) thaw();
    }

    /** {@code true}, wenn Eis auf der Scheibe liegt. */
    public boolean isFrozen() { return state.hasIce(); }

    /** Räumt das Eis ohne Animation weg. */
    public void clearIce() {
        boolean had = state.hasIce();
        thawRadius = 0;
        drops.clear();
        coverage = 0;
        veilAnim = 0;
        textAnim = 0;
        if (ice != null) java.util.Arrays.fill(ice, (byte) 0);
        iceCount = 0;
        iceListSize = 0;
        if (frostImg != null) {
            Graphics2D ig = frostImg.createGraphics();
            try {
                ig.setComposite(AlphaComposite.Clear);
                ig.fillRect(0, 0, frostImg.getWidth(), frostImg.getHeight());
            } finally {
                ig.dispose();
            }
        }
        setState(FFrostState.CLEAR);
        applyInputBlock();
        if (had) fireCleared();
        repaint();
    }

    /**
     * Rechnet {@code frames} Animationsschritte am Stück &mdash; für Tests und
     * für Abläufe, die den Zustand ohne laufenden Timer weiterdrehen wollen.
     */
    public void advance(int frames) {
        for (int i = 0; i < Math.max(0, frames); i++) tick();
    }

    public FFrostState getState() { return state; }

    /** Anteil der vereisten Fläche 0..1. */
    public double getCoverage() { return coverage; }

    private void setState(FFrostState next) {
        if (next == state) return;
        FFrostState old = state;
        state = next;
        fireStateChanged(old, next);
        ensureRunning();
    }

    // ====================================================== Eingabesperre

    private void applyInputBlock() {
        boolean lock = blockInput && state.hasIce() && state != FFrostState.THAWING;
        if (lock) {
            if (blocked.isEmpty()) collectAndDisable(this);
        } else if (!blocked.isEmpty()) {
            for (int i = 0; i < blocked.size(); i++) blocked.get(i).setEnabled(true);
            blocked.clear();
        }
    }

    private void collectAndDisable(Container c) {
        Component[] kids = c.getComponents();
        for (int i = 0; i < kids.length; i++) {
            Component k = kids[i];
            if (k.isEnabled()) {
                k.setEnabled(false);
                blocked.add(k);
            }
            if (k instanceof Container) collectAndDisable((Container) k);
        }
    }

    // ============================================================== Gitter

    private void ensureGrid(boolean reseed) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        boolean sizeChanged = (w != lastW || h != lastH || gridScale != lastScale);
        if (sizeChanged) {
            lastW = w; lastH = h; lastScale = gridScale;
            int sc = Math.max(1, gridScale);
            cols = Math.max(8, (int) Math.ceil(w / (double) sc));
            rows = Math.max(8, (int) Math.ceil(h / (double) sc));
            ice = new byte[cols * rows];
            iceList = new int[cols * rows];
            iceListSize = 0;
            iceCount = 0;
            frostImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            reseed = true;
        }
        if (reseed || ice == null) {
            if (ice == null) return;
            java.util.Arrays.fill(ice, (byte) 0);
            iceListSize = 0;
            iceCount = 0;
            drops.clear();
            thawRadius = 0;
            coverage = 0;
            if (frostImg != null) {
                Graphics2D ig = frostImg.createGraphics();
                try {
                    ig.setComposite(AlphaComposite.Clear);
                    ig.fillRect(0, 0, frostImg.getWidth(), frostImg.getHeight());
                } finally {
                    ig.dispose();
                }
            }
            plantSeeds();
        }
    }

    private void plantSeeds() {
        switch (seed) {
            case EDGES:
                for (int x = 0; x < cols; x++) { addIce(x, 0); addIce(x, rows - 1); }
                for (int y = 0; y < rows; y++) { addIce(0, y); addIce(cols - 1, y); }
                break;
            case CORNERS:
                addIce(0, 0); addIce(cols - 1, 0);
                addIce(0, rows - 1); addIce(cols - 1, rows - 1);
                break;
            case CENTER:
                addIce(cols / 2, rows / 2);
                break;
            case RANDOM:
                for (int i = 0; i < Math.max(1, randomSeeds); i++) {
                    addIce(rnd.nextInt(cols), rnd.nextInt(rows));
                }
                break;
            case POINTER:
            default:
                int px = warmX >= 0 ? (int) (warmX / Math.max(1, gridScale)) : cols / 2;
                int py = warmY >= 0 ? (int) (warmY / Math.max(1, gridScale)) : rows / 2;
                addIce(clampInt(px, 0, cols - 1), clampInt(py, 0, rows - 1));
                break;
        }
    }

    private boolean addIce(int x, int y) {
        if (x < 0 || y < 0 || x >= cols || y >= rows) return false;
        int i = y * cols + x;
        if (ice[i] != 0) return false;
        ice[i] = 1;
        iceCount++;
        if (iceListSize < iceList.length) iceList[iceListSize++] = i;
        return true;
    }

    private boolean hasIce(int x, int y) {
        if (x < 0 || y < 0 || x >= cols || y >= rows) return false;
        return ice[y * cols + x] != 0;
    }

    // ============================================================ Wachstum

    private void growStep(int walkers) {
        if (ice == null || iceCount == 0) return;
        int sc = Math.max(1, gridScale);
        double drift = pattern.getDrift();
        double stick = pattern.getStickiness();
        double step = Math.max(0.4, pattern.getStepLength());

        Graphics2D ig = frostImg.createGraphics();
        try {
            ig.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            ig.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            for (int w = 0; w < walkers; w++) {
                if (coverage >= targetCoverage) break;

                int anchor = pickIceCell();
                if (anchor < 0) break;
                int ax = anchor % cols, ay = anchor / cols;

                double a = rnd.nextDouble() * Math.PI * 2;
                double r = spawnRingMin + rnd.nextDouble() * Math.max(0.5,
                        spawnRingMax - spawnRingMin);
                double px = ax + Math.cos(a) * r;
                double py = ay + Math.sin(a) * r;
                if (px < 0 || py < 0 || px > cols - 1 || py > rows - 1) continue;
                if (hasIce((int) px, (int) py)) continue;

                // Driftrichtung: vom Ankerpunkt weg nach außen
                double dxDrift = Math.cos(a), dyDrift = Math.sin(a);

                for (int s = 0; s < maxSteps; s++) {
                    double ang = rnd.nextDouble() * Math.PI * 2;
                    double mx = Math.cos(ang) * (1 - drift) + dxDrift * drift;
                    double my = Math.sin(ang) * (1 - drift) + dyDrift * drift;
                    px += mx * step;
                    py += my * step;

                    if (px < 0 || py < 0 || px > cols - 1 || py > rows - 1) break;

                    int cx = (int) px, cy = (int) py;
                    int nb = neighbourIce(cx, cy);
                    if (nb >= 0) {
                        if (rnd.nextDouble() > stick) continue;
                        if (addIce(cx, cy)) {
                            drawBranch(ig, cx, cy, nb % cols, nb / cols, sc);
                        }
                        break;
                    }
                }
            }
        } finally {
            ig.dispose();
        }
        coverage = iceCount / (double) Math.max(1, cols * rows);
    }

    /** Index einer benachbarten Eiszelle oder {@code -1}. */
    private int neighbourIce(int x, int y) {
        if (hasIce(x - 1, y)) return y * cols + (x - 1);
        if (hasIce(x + 1, y)) return y * cols + (x + 1);
        if (hasIce(x, y - 1)) return (y - 1) * cols + x;
        if (hasIce(x, y + 1)) return (y + 1) * cols + x;
        return -1;
    }

    private int pickIceCell() {
        if (iceListSize == 0) return -1;
        for (int t = 0; t < 12; t++) {
            int i = iceList[rnd.nextInt(iceListSize)];
            if (ice[i] != 0) return i;
        }
        compactIceList();
        return iceListSize > 0 ? iceList[rnd.nextInt(iceListSize)] : -1;
    }

    private void compactIceList() {
        int n = 0;
        for (int i = 0; i < ice.length && n < iceList.length; i++) {
            if (ice[i] != 0) iceList[n++] = i;
        }
        iceListSize = n;
        iceCount = n;
    }

    /** Zeichnet den neu gewachsenen Ast in den Sammelpuffer. */
    private void drawBranch(Graphics2D ig, int x1, int y1, int x2, int y2, int sc) {
        double px1 = (x1 + 0.5) * sc, py1 = (y1 + 0.5) * sc;
        double px2 = (x2 + 0.5) * sc, py2 = (y2 + 0.5) * sc;
        Line2D.Double seg = new Line2D.Double(px1, py1, px2, py2);

        double age = Math.min(1.0, coverage / Math.max(0.01, targetCoverage));
        Color core = palette.iceAt(age * 0.35);
        Color edge = palette.getEdge();
        double wf = pattern.getWidthFactor();

        ig.setStroke(new BasicStroke((float) (glowWidth * wf),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        ig.setColor(FColors.withAlpha(edge, 0.11f));
        ig.draw(seg);

        ig.setStroke(new BasicStroke((float) (crystalWidth * wf * 1.9),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        ig.setColor(FColors.withAlpha(edge, 0.30f));
        ig.draw(seg);

        ig.setStroke(new BasicStroke((float) (crystalWidth * wf),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        ig.setColor(FColors.withAlpha(core, 0.85f));
        ig.draw(seg);
    }

    private void growUntilTarget(int maxRounds) {
        for (int i = 0; i < maxRounds && coverage < targetCoverage; i++) {
            growStep(Math.max(1, walkersPerFrame) * 4);
        }
    }

    // ============================================================ Schmelzen

    /** Radiert weich in den Sammelpuffer und räumt die Zellen frei. */
    private void melt(double cx, double cy, double r) {
        if (frostImg == null || r <= 0.5) return;

        Graphics2D ig = frostImg.createGraphics();
        try {
            ig.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            ig.setComposite(AlphaComposite.DstOut);
            ig.setPaint(new RadialGradientPaint(
                    new Point2D.Double(cx, cy), (float) r,
                    new float[]{0f, 0.70f, 1f},
                    new Color[]{new Color(0, 0, 0, 255),
                                new Color(0, 0, 0, 200),
                                new Color(0, 0, 0, 0)}));
            ig.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        } finally {
            ig.dispose();
        }

        if (ice == null) return;
        int sc = Math.max(1, gridScale);
        double gr = r / sc;
        int gx = (int) (cx / sc), gy = (int) (cy / sc);
        int x0 = (int) Math.floor(gx - gr), x1 = (int) Math.ceil(gx + gr);
        int y0 = (int) Math.floor(gy - gr), y1 = (int) Math.ceil(gy + gr);
        for (int y = y0; y <= y1; y++) {
            if (y < 0 || y >= rows) continue;
            for (int x = x0; x <= x1; x++) {
                if (x < 0 || x >= cols) continue;
                double dx = x - gx, dy = y - gy;
                if (dx * dx + dy * dy > gr * gr) continue;
                int i = y * cols + x;
                if (ice[i] != 0) { ice[i] = 0; iceCount--; }
            }
        }
        if (iceCount < 0) iceCount = 0;
        coverage = iceCount / (double) Math.max(1, cols * rows);
    }

    // ============================================================ Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (state.isTransition()) return true;
        if (state == FFrostState.FROZEN && animated) return true;
        return !drops.isEmpty() || warmActive || warmCooldown > 0;
    }

    private void tick() {
        frame++;

        if (state == FFrostState.FREEZING) {
            ensureGrid(false);
            growStep(Math.max(1, walkersPerFrame));
            veilAnim += (1.0 - veilAnim) * 0.05;
            textAnim += (1.0 - textAnim) * 0.04;
            if (coverage >= targetCoverage) {
                setState(FFrostState.FROZEN);
                applyInputBlock();
                fireFrozen();
            }
        } else if (state == FFrostState.FROZEN) {
            veilAnim += (1.0 - veilAnim) * 0.06;
            textAnim += (1.0 - textAnim) * 0.05;
            // Nachwachsen an aufgetauten Stellen
            if (warmCooldown <= 0 && coverage < targetCoverage) {
                growStep(Math.max(1, walkersPerFrame / 3));
            }
        } else if (state == FFrostState.THAWING) {
            thawRadius += thawSpeed;
            melt(thawX, thawY, thawRadius);
            veilAnim *= 0.965;
            textAnim *= 0.90;
            spawnMeltDrops();
            if (thawRadius > diagonal()) {
                clearIce();
            }
        }

        if (warmCooldown > 0) warmCooldown--;
        if (meltOnHover && warmActive && state.hasIce() && warmX >= 0) {
            melt(warmX, warmY, warmRadius * 0.35);
        }

        updateDrops();

        repaint();
        if (!needsAnimation() && timer != null) timer.stop();
    }

    private double diagonal() {
        double w = Math.max(getWidth(), 1), h = Math.max(getHeight(), 1);
        double dx = Math.max(thawX, w - thawX);
        double dy = Math.max(thawY, h - thawY);
        return Math.sqrt(dx * dx + dy * dy) + 8;
    }

    private static class Drop {
        double x, y, vy, r, life, wobble;
    }

    private void spawnMeltDrops() {
        if (!dripEnabled || drops.size() > 60) return;
        if (rnd.nextDouble() > dripRate) return;
        double a = rnd.nextDouble() * Math.PI * 2;
        Drop d = new Drop();
        d.x = thawX + Math.cos(a) * thawRadius;
        d.y = thawY + Math.sin(a) * thawRadius;
        if (d.x < 0 || d.y < 0 || d.x > getWidth() || d.y > getHeight()) return;
        d.vy = 0.4 + rnd.nextDouble() * 0.8;
        d.r = 1.1 + rnd.nextDouble() * 1.9;
        d.life = 1.0;
        d.wobble = rnd.nextDouble() * Math.PI * 2;
        drops.add(d);
    }

    private void updateDrops() {
        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop d = drops.get(i);
            d.vy += 0.05;
            d.y += d.vy;
            d.wobble += 0.18;
            d.x += Math.sin(d.wobble) * 0.35;
            d.life -= 0.012;
            if (d.life <= 0 || d.y > getHeight() + 6) drops.remove(i);
        }
    }

    // ============================================================== Painting

    @Override
    protected void paintChildren(Graphics g) {
        super.paintChildren(g);
        if (!state.hasIce() || getWidth() <= 0 || getHeight() <= 0) return;

        ensureGrid(false);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Shape pane = paneShape();
            Shape oc = g2.getClip();
            g2.clip(pane);

            if (veilEnabled) paintVeil(g2, pane);
            paintFrostImage(g2);
            if (sparkleEnabled) paintSparkles(g2);
            if (state == FFrostState.THAWING) paintMeltRing(g2);
            paintDrops(g2);
            if (glassEffects) paintGlass(g2, pane);
            if (textVisible || snowflakeVisible) paintLegend(g2);

            g2.setClip(oc);
            if (rimVisible) paintRim(g2, pane);
        } finally {
            g2.dispose();
        }
    }

    private Shape paneShape() {
        if (cornerArc > 0) {
            return new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(),
                    cornerArc, cornerArc);
        }
        return new Rectangle2D.Double(0, 0, getWidth(), getHeight());
    }

    /** Der Beschlag &mdash; ausgespart an der aufgetauten Stelle. */
    private void paintVeil(Graphics2D g2, Shape pane) {
        double a = veilOpacity * clamp(veilAnim, 0, 1)
                * clamp(coverage / Math.max(0.01, targetCoverage), 0, 1);
        if (a < 0.005) return;

        Area area = new Area(pane);
        if (thawRadius > 0) {
            area.subtract(new Area(new Ellipse2D.Double(
                    thawX - thawRadius, thawY - thawRadius,
                    thawRadius * 2, thawRadius * 2)));
        }
        if (meltOnHover && warmActive && warmX >= 0) {
            area.subtract(new Area(new Ellipse2D.Double(
                    warmX - warmRadius, warmY - warmRadius,
                    warmRadius * 2, warmRadius * 2)));
        }
        g2.setColor(FColors.withAlpha(palette.getVeil(), (float) a));
        g2.fill(area);
    }

    private void paintFrostImage(Graphics2D g2) {
        if (frostImg == null) return;
        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                (float) clamp(frostOpacity, 0, 1)));
        g2.drawImage(frostImg, 0, 0, null);
        g2.setComposite(oc);
    }

    private void paintSparkles(Graphics2D g2) {
        if (ice == null || iceCount == 0 || sparkleCount <= 0) return;
        if (sparkleCells == null || sparkleCells.length != sparkleCount
                || ++sparkleAge > 40) {
            sparkleAge = 0;
            sparkleCells = new int[sparkleCount];
            sparklePhase = new double[sparkleCount];
            for (int i = 0; i < sparkleCount; i++) {
                sparkleCells[i] = pickIceCell();
                sparklePhase[i] = rnd.nextDouble() * Math.PI * 2;
            }
        }
        int sc = Math.max(1, gridScale);
        for (int i = 0; i < sparkleCells.length; i++) {
            int idx = sparkleCells[i];
            if (idx < 0 || idx >= ice.length || ice[idx] == 0) continue;
            double x = (idx % cols + 0.5) * sc;
            double y = (idx / cols + 0.5) * sc;
            if (isMelted(x, y)) continue;
            double t = Math.sin(frame * 0.09 + sparklePhase[i]);
            if (t <= 0.55) continue;
            double a = (t - 0.55) / 0.45;
            double r = 1.2 + 2.6 * a;
            g2.setColor(FColors.withAlpha(palette.getSparkle(), (float) (0.85 * a)));
            g2.fill(new Ellipse2D.Double(x - r * 0.35, y - r, r * 0.7, r * 2));
            g2.fill(new Ellipse2D.Double(x - r, y - r * 0.35, r * 2, r * 0.7));
        }
    }

    private boolean isMelted(double x, double y) {
        if (thawRadius > 0) {
            double dx = x - thawX, dy = y - thawY;
            if (dx * dx + dy * dy < thawRadius * thawRadius) return true;
        }
        if (meltOnHover && warmActive && warmX >= 0) {
            double dx = x - warmX, dy = y - warmY;
            if (dx * dx + dy * dy < warmRadius * warmRadius) return true;
        }
        return false;
    }

    private void paintMeltRing(Graphics2D g2) {
        double r = thawRadius;
        if (r <= 1) return;
        Stroke os = g2.getStroke();
        for (int i = 3; i >= 1; i--) {
            g2.setStroke(new BasicStroke(i * 2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(palette.getCore(), (float) (0.10 / i)));
            g2.draw(new Ellipse2D.Double(thawX - r, thawY - r, r * 2, r * 2));
        }
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(palette.getCore(), 0.55f));
        g2.draw(new Ellipse2D.Double(thawX - r, thawY - r, r * 2, r * 2));
        g2.setStroke(os);
    }

    private void paintDrops(Graphics2D g2) {
        for (int i = 0; i < drops.size(); i++) {
            Drop d = drops.get(i);
            float a = (float) clamp(d.life, 0, 1);
            g2.setColor(FColors.withAlpha(palette.getCore(), a * 0.28f));
            g2.setStroke(new BasicStroke((float) d.r * 0.7f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(d.x, d.y - d.r * 5, d.x, d.y));
            g2.setColor(FColors.withAlpha(palette.getCore(), a * 0.85f));
            g2.fill(new Ellipse2D.Double(d.x - d.r, d.y - d.r, d.r * 2, d.r * 2.4));
            g2.setColor(FColors.withAlpha(Color.WHITE, a * 0.55f));
            g2.fill(new Ellipse2D.Double(d.x - d.r * 0.35, d.y - d.r * 0.5,
                    d.r * 0.5, d.r * 0.5));
        }
    }

    private void paintGlass(Graphics2D g2, Shape pane) {
        double w = getWidth(), h = getHeight();
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(6, w * 0.03),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(glassHighlight, (float) (0.05 * veilAnim)));
        g2.draw(new Line2D.Double(w * 0.10, h, w * 0.42, 0));
        g2.setColor(FColors.withAlpha(glassHighlight, (float) (0.03 * veilAnim)));
        g2.draw(new Line2D.Double(w * 0.58, h, w * 0.80, 0));
        g2.setStroke(os);
    }

    private void paintRim(Graphics2D g2, Shape pane) {
        if (rimThickness > 0) {
            double a = 0.16 * clamp(veilAnim, 0, 1);
            Area ring = new Area(pane);
            Shape inner = cornerArc > 0
                    ? new RoundRectangle2D.Double(rimThickness, rimThickness,
                        Math.max(0, getWidth() - 2 * rimThickness),
                        Math.max(0, getHeight() - 2 * rimThickness), cornerArc, cornerArc)
                    : new Rectangle2D.Double(rimThickness, rimThickness,
                        Math.max(0, getWidth() - 2 * rimThickness),
                        Math.max(0, getHeight() - 2 * rimThickness));
            ring.subtract(new Area(inner));
            g2.setColor(FColors.withAlpha(palette.getVeil(), (float) a));
            g2.fill(ring);
        }
        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.blend(rimColor, palette.getEdge(), 0.35f));
        g2.draw(pane);
    }

    private void paintLegend(Graphics2D g2) {
        double a = clamp(textAnim, 0, 1);
        if (a < 0.02) return;

        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        if (isMelted(cx, cy)) return;

        double flakeR = Math.min(getWidth(), getHeight()) * 0.09;
        if (snowflakeVisible && flakeR > 6) {
            paintSnowflake(g2, cx, cy - flakeR * 0.55, flakeR, a);
        }

        if (!textVisible) return;
        Font tf = FTheme.getInstance().getFont(FFontRole.TITLE);
        Font sf = FTheme.getInstance().getFont(FFontRole.CAPTION);

        if (frostText != null && frostText.length() > 0) {
            g2.setFont(tf);
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(frostText);
            float tx = (float) (cx - tw / 2.0);
            float ty = (float) (cy + flakeR * 0.85 + fm.getAscent());
            g2.setColor(FColors.withAlpha(shadowColor, (float) (0.75 * a)));
            g2.drawString(frostText, tx + 1f, ty + 1f);
            g2.setColor(FColors.withAlpha(textColor, (float) a));
            g2.drawString(frostText, tx, ty);

            if (frostSubText != null && frostSubText.length() > 0) {
                g2.setFont(sf);
                FontMetrics sm = g2.getFontMetrics();
                int sw = sm.stringWidth(frostSubText);
                g2.setColor(FColors.withAlpha(subTextColor, (float) (0.80 * a)));
                g2.drawString(frostSubText, (float) (cx - sw / 2.0),
                        ty + sm.getHeight() + 4f);
            }
        }
    }

    /** Sechszählige Schneeflocke, komplett gerechnet &mdash; kein Bild-Asset. */
    private void paintSnowflake(Graphics2D g2, double cx, double cy, double r, double alpha) {
        Stroke os = g2.getStroke();
        double spin = frame * 0.004;

        for (int pass = 0; pass < 2; pass++) {
            boolean halo = (pass == 0);
            g2.setStroke(new BasicStroke(halo ? (float) (r * 0.16) : (float) (r * 0.07),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(halo ? palette.getEdge() : palette.getCore(),
                    (float) (alpha * (halo ? 0.20 : 0.92))));

            for (int i = 0; i < 6; i++) {
                double a = spin + i * Math.PI / 3.0;
                double ex = cx + Math.cos(a) * r;
                double ey = cy + Math.sin(a) * r;
                g2.draw(new Line2D.Double(cx, cy, ex, ey));

                for (int k = 1; k <= 3; k++) {
                    double t = k / 4.0;
                    double bx = cx + Math.cos(a) * r * t;
                    double by = cy + Math.sin(a) * r * t;
                    double bl = r * 0.30 * (1.05 - t);
                    for (int sgn = -1; sgn <= 1; sgn += 2) {
                        double ba = a + sgn * Math.PI / 3.0;
                        g2.draw(new Line2D.Double(bx, by,
                                bx + Math.cos(ba) * bl, by + Math.sin(ba) * bl));
                    }
                }
            }
        }
        g2.setStroke(os);
    }

    // ============================================================ Properties

    public FFrostPalette getPalette() { return palette; }
    public void setPalette(FFrostPalette p) {
        this.palette = p == null ? FFrostPalette.GLACIER : p;
        repaint();
    }

    public FFrostPattern getPattern() { return pattern; }
    public void setPattern(FFrostPattern p) {
        this.pattern = p == null ? FFrostPattern.DENDRITE : p;
    }

    public FFrostSeed getSeed() { return seed; }
    public void setSeed(FFrostSeed s) { this.seed = s == null ? FFrostSeed.EDGES : s; }

    public Color getRimColor() { return rimColor; }
    public void setRimColor(Color c) { this.rimColor = c; repaint(); }

    public Color getTextColor() { return textColor; }
    public void setTextColor(Color c) { this.textColor = c; repaint(); }

    public Color getSubTextColor() { return subTextColor; }
    public void setSubTextColor(Color c) { this.subTextColor = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    /** Pixel je Gitterzelle &mdash; größer heißt gröbere, schnellere Kristalle. */
    public int getGridScale() { return gridScale; }
    public void setGridScale(int v) {
        int n = Math.max(1, Math.min(12, v));
        if (n == gridScale) return;
        gridScale = n;
        lastW = -1;
        repaint();
    }

    public double getCrystalWidth() { return crystalWidth; }
    public void setCrystalWidth(double v) { this.crystalWidth = clamp(v, 0.2, 12); }

    public double getGlowWidth() { return glowWidth; }
    public void setGlowWidth(double v) { this.glowWidth = clamp(v, 0.2, 40); }

    public int getCornerArc() { return cornerArc; }
    public void setCornerArc(int v) { this.cornerArc = Math.max(0, v); repaint(); }

    public int getRimThickness() { return rimThickness; }
    public void setRimThickness(int v) { this.rimThickness = Math.max(0, v); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = Math.max(0.2f, v); repaint(); }

    /** Teilchen, die pro Frame losgeschickt werden. */
    public int getWalkersPerFrame() { return walkersPerFrame; }
    public void setWalkersPerFrame(int v) { this.walkersPerFrame = Math.max(1, Math.min(4000, v)); }

    public int getMaxSteps() { return maxSteps; }
    public void setMaxSteps(int v) { this.maxSteps = Math.max(4, Math.min(500, v)); }

    public double getSpawnRingMin() { return spawnRingMin; }
    public void setSpawnRingMin(double v) { this.spawnRingMin = clamp(v, 1, 200); }

    public double getSpawnRingMax() { return spawnRingMax; }
    public void setSpawnRingMax(double v) { this.spawnRingMax = clamp(v, 1, 400); }

    /** Anteil der Fläche, ab dem die Scheibe als zugefroren gilt. */
    public double getTargetCoverage() { return targetCoverage; }
    public void setTargetCoverage(double v) { this.targetCoverage = clamp(v, 0.01, 0.95); }

    public int getRandomSeeds() { return randomSeeds; }
    public void setRandomSeeds(int v) { this.randomSeeds = Math.max(1, Math.min(500, v)); }

    /** Wachstum des Auftauloches in Pixeln pro Frame. */
    public double getThawSpeed() { return thawSpeed; }
    public void setThawSpeed(double v) { this.thawSpeed = clamp(v, 0.2, 200); }

    /** Radius der Handwärme unter dem Zeiger. */
    public double getWarmRadius() { return warmRadius; }
    public void setWarmRadius(double v) { this.warmRadius = clamp(v, 4, 400); }

    /** Frames, die nach dem letzten Wärmekontakt bis zum Nachfrieren vergehen. */
    public double getRefreezeDelay() { return refreezeDelay; }
    public void setRefreezeDelay(double v) { this.refreezeDelay = clamp(v, 0, 2000); }

    public double getVeilOpacity() { return veilOpacity; }
    public void setVeilOpacity(double v) { this.veilOpacity = clamp(v, 0, 1); repaint(); }

    public double getFrostOpacity() { return frostOpacity; }
    public void setFrostOpacity(double v) { this.frostOpacity = clamp(v, 0, 1); repaint(); }

    public int getSparkleCount() { return sparkleCount; }
    public void setSparkleCount(int v) {
        this.sparkleCount = Math.max(0, Math.min(400, v));
        sparkleCells = null;
    }

    public double getDripRate() { return dripRate; }
    public void setDripRate(double v) { this.dripRate = clamp(v, 0, 1); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { this.animated = b; ensureRunning(); repaint(); }

    /** Sperrt die Kinder, solange Eis liegt. */
    public boolean isBlockInput() { return blockInput; }
    public void setBlockInput(boolean b) { this.blockInput = b; applyInputBlock(); }

    public boolean isThawOnClick() { return thawOnClick; }
    public void setThawOnClick(boolean b) { this.thawOnClick = b; }

    /** Taut unter dem Mauszeiger auf und friert danach wieder zu. */
    public boolean isMeltOnHover() { return meltOnHover; }
    public void setMeltOnHover(boolean b) {
        this.meltOnHover = b;
        if (!b) warmActive = false;
        setCursor(b && state.hasIce()
                ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                : Cursor.getDefaultCursor());
    }

    public boolean isSparkleEnabled() { return sparkleEnabled; }
    public void setSparkleEnabled(boolean b) { this.sparkleEnabled = b; repaint(); }

    public boolean isVeilEnabled() { return veilEnabled; }
    public void setVeilEnabled(boolean b) { this.veilEnabled = b; repaint(); }

    public boolean isRimVisible() { return rimVisible; }
    public void setRimVisible(boolean b) { this.rimVisible = b; repaint(); }

    public boolean isGlassEffects() { return glassEffects; }
    public void setGlassEffects(boolean b) { this.glassEffects = b; repaint(); }

    public boolean isDripEnabled() { return dripEnabled; }
    public void setDripEnabled(boolean b) { this.dripEnabled = b; }

    public boolean isTextVisible() { return textVisible; }
    public void setTextVisible(boolean b) { this.textVisible = b; repaint(); }

    public boolean isSnowflakeVisible() { return snowflakeVisible; }
    public void setSnowflakeVisible(boolean b) { this.snowflakeVisible = b; repaint(); }

    /** Friert automatisch ein, sobald das Panel angezeigt wird. */
    public boolean isAutoFreeze() { return autoFreeze; }
    public void setAutoFreeze(boolean b) { this.autoFreeze = b; }

    public String getFrostText() { return frostText; }
    public void setFrostText(String s) { this.frostText = s; repaint(); }

    public String getFrostSubText() { return frostSubText; }
    public void setFrostSubText(String s) { this.frostSubText = s; repaint(); }

    // ============================================================= Listener

    public void addFrostPanelListener(FFrostPanelListener l) {
        if (l != null) listeners.add(l);
    }

    public void removeFrostPanelListener(FFrostPanelListener l) {
        listeners.remove(l);
    }

    private void fireStateChanged(FFrostState from, FFrostState to) {
        for (FFrostPanelListener l : listeners) l.stateChanged(this, from, to);
    }

    private void fireFrozen() {
        for (FFrostPanelListener l : listeners) l.frozen(this);
    }

    private void fireCleared() {
        for (FFrostPanelListener l : listeners) l.cleared(this);
    }

    private void fireIceClicked(int x, int y) {
        for (FFrostPanelListener l : listeners) l.iceClicked(this, x, y);
    }

    // =============================================================== Helfer

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static int clampInt(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
