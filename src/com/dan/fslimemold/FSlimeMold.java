package com.dan.fslimemold;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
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
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Physarum-Kultur als lebende Netzwerk-Visualisierung.
 *
 * <p>Tausende Agenten kriechen über ein Pheromon-Gitter: jeder legt eine Spur,
 * riecht mit drei Sensoren nach vorn und dreht auf die stärkste Spur zu. Die
 * Spur diffundiert und verdunstet. Aus dieser reinen Rückkopplung &mdash; ohne
 * jede zentrale Planung &mdash; wächst zwischen den {@link FSlimeNode Knoten}
 * ein Adernetz, das sich im Lauf der Zeit auf kurze, tragfähige Verbindungen
 * zusammenzieht. Genau das Experiment, mit dem <i>Physarum polycephalum</i>
 * einmal das Tokioter Schienennetz nachgebaut hat.</p>
 *
 * <p>Die Komponente liest das Ergebnis wieder aus: entlang jeder
 * Knotenverbindung prüft sie, ob die Spur durchgehend trägt, und meldet das
 * gefundene Netz über {@link FSlimeMoldListener#networkChanged}.</p>
 *
 * <p>Rechenmodell: ein {@code float}-Gitter in {@link #setGridScale(int)
 * gridScale}-Auflösung (Standard: halbe Pixelauflösung), pro Schritt
 * Deposit &rarr; Sensorik &rarr; Bewegung &rarr; 3&times;3-Diffusion &rarr;
 * Zerfall. Gezeichnet wird das Gitter über eine Farbtabelle direkt in ein
 * {@code int[]}-Pixelfeld und bilinear hochskaliert &mdash; kein
 * {@code Graphics2D}-Aufruf pro Agent.</p>
 *
 * <pre>{@code
 * DefaultFSlimeMoldModel m = new DefaultFSlimeMoldModel();
 * m.addNode("Zentrale", 0.5, 0.5, 3.0, FSlimeNodeType.HUB);
 * m.addNode("Nord", 0.5, 0.15, 1.5);
 *
 * FSlimeMold mold = new FSlimeMold(m);
 * FSlimeMoldStyler.petriDish().apply(mold);
 * }</pre>
 *
 * @author com.dan
 */
public class FSlimeMold extends JComponent {

    // ================================================================= Farben

    private Color dishColor      = new Color(0x0B, 0x10, 0x18);
    private Color dishRimColor   = new Color(140, 200, 255, 150);
    private Color nodeColor      = null;                            // null -> Palette
    private Color nodeRimColor   = new Color(0xEA, 0xFB, 0xFF);
    private Color linkColor      = null;                            // null -> Palette
    private Color agentColor     = new Color(0xEA, 0xFB, 0xFF);
    private Color labelColor     = new Color(0xC8, 0xD8, 0xE6);
    private Color statusColor    = new Color(0x8F, 0xA9, 0xB6);
    private Color selectionColor = new Color(0x00, 0xE0, 0xD4);
    private Color glassHighlight = new Color(255, 255, 255, 110);
    private Color shadowColor    = new Color(0, 0, 0, 90);

    // ============================================================= Geometrie

    private int    padding        = 14;
    private int    statusHeight   = 18;
    private int    dishArc        = 18;
    private double nodeRadius     = 9.0;
    private int    labelGap       = 7;
    private float  rimStrokeWidth = 1.6f;

    // ============================================================ Simulation

    private int    agentCount      = 3500;
    private int    gridScale       = 2;
    private double sensorAngle     = 0.42;
    private double sensorDistance  = 9.0;
    private double turnAngle       = 0.36;
    private double moveSpeed       = 1.0;
    private double depositAmount   = 0.85;
    private double decayRate       = 0.055;
    private double diffuseRate     = 0.55;
    private double wanderJitter    = 0.12;
    private double nodeAttraction  = 1.40;
    private double attractionRadius = 6.0;
    private double spawnRadius     = 5.0;
    private double respawnRate     = 0.0015;
    private double trailScale      = 4.0;
    private double trailOpacity    = 1.0;
    private int    stepsPerFrame   = 1;
    private int    warmupSteps     = 40;

    // ================================================================== Netz

    private int    networkInterval = 24;
    private double linkThreshold   = 0.16;
    private int    linkSamples     = 28;
    private double linkEase        = 0.12;

    // ================================================================= Flags

    private boolean animated      = true;
    private boolean paused        = false;
    private boolean showTrail     = true;
    private boolean showAgents    = true;
    private boolean showLinks     = true;
    private boolean showNodes     = true;
    private boolean showLabels    = true;
    private boolean showStatus    = true;
    private boolean glassEffects  = true;
    private boolean interactive   = true;
    private boolean nodesDraggable = true;

    private FSlimeViewMode  viewMode  = FSlimeViewMode.COMBINED;
    private FSlimePalette   palette   = FSlimePalette.F_STYLE;
    private FSlimeDishShape dishShape = FSlimeDishShape.CIRCLE;

    // ================================================================= Daten

    private FSlimeMoldModel model;

    private final CopyOnWriteArrayList<FSlimeMoldListener> listeners =
            new CopyOnWriteArrayList<FSlimeMoldListener>();

    // =============================================================== Zustand

    private float[] trail;
    private float[] blur;
    private int     cols, rows;
    private BufferedImage trailImg;
    private int[]   px;
    private int[]   lut;
    private boolean lutDirty = true;

    private double[] ax, ay, ah, aspd;
    private int      agentsAlive;

    private double[] linkNow;      // gemessene Stärke, n*n
    private double[] linkAnim;     // eingeschwungene Stärke, n*n
    private int      linkNodes;    // Kantenlänge der Matrix
    private int      lastLinkCount = -1;

    private long   stepCount;
    private int    frame;
    private double popupAnim;
    private int    hoverIndex = -1;
    private int    selIndex   = -1;
    private int    dragIndex  = -1;

    private final FNodePopup popup = new FNodePopup();
    private final Random rnd = new Random(20260730L);
    private final ModelBridge bridge = new ModelBridge();

    // gecachte Geometrie
    private int dishX, dishY, dishW, dishH;
    private double cellW = 1, cellH = 1;
    private int lastW = -1, lastH = -1, lastScale = -1;
    private FSlimeDishShape lastShape;

    private Timer timer;

    // ================================================================ Aufbau

    public FSlimeMold() {
        setOpaque(false);
        setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        setPreferredSize(new Dimension(560, 460));
        setModel(DefaultFSlimeMoldModel.sample());
        installInput();
    }

    public FSlimeMold(FSlimeMoldModel model) {
        this();
        setModel(model);
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }

            @Override public void mouseExited(MouseEvent e) {
                if (hoverIndex >= 0) {
                    hoverIndex = -1;
                    setCursor(Cursor.getDefaultCursor());
                    repaint();
                }
            }

            @Override public void mousePressed(MouseEvent e) {
                if (!interactive) return;
                updateHover(e.getX(), e.getY());
                if (hoverIndex >= 0) {
                    select(hoverIndex);
                    if (nodesDraggable) dragIndex = hoverIndex;
                } else if (selIndex >= 0) {
                    clearSelection();
                }
            }

            @Override public void mouseDragged(MouseEvent e) {
                if (dragIndex < 0 || !nodesDraggable) return;
                moveNodeTo(dragIndex, e.getX(), e.getY());
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (dragIndex >= 0) {
                    int i = dragIndex;
                    dragIndex = -1;
                    fireNodeMoved(i, nodeAt(i));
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
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    // ================================================================= Model

    public FSlimeMoldModel getModel() { return model; }

    public void setModel(FSlimeMoldModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(bridge);
        this.model = m;
        if (this.model != null) this.model.addPropertyChangeListener(bridge);
        hoverIndex = selIndex = dragIndex = -1;
        allocateLinks();
        reset();
        repaint();
    }

    private class ModelBridge implements PropertyChangeListener {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            if ("structure".equals(evt.getPropertyName())) {
                allocateLinks();
                reset();
            }
            ensureRunning();
            repaint();
        }
    }

    private int nodeCount() { return model == null ? 0 : model.getNodeCount(); }

    private FSlimeNode nodeAt(int i) {
        if (model == null || i < 0 || i >= model.getNodeCount()) return null;
        return model.getNode(i);
    }

    // ============================================================ Simulation

    /** Löscht die Spur, sät die Agenten neu aus und wärmt die Kultur an. */
    public void reset() {
        if (trail != null) {
            java.util.Arrays.fill(trail, 0f);
            if (blur != null) java.util.Arrays.fill(blur, 0f);
        }
        if (linkAnim != null) java.util.Arrays.fill(linkAnim, 0.0);
        if (linkNow != null) java.util.Arrays.fill(linkNow, 0.0);
        stepCount = 0;
        lastLinkCount = -1;
        seedAgents();
        if (trail != null && warmupSteps > 0) warmUp(warmupSteps);
        fireSimulationReset();
        ensureRunning();
        repaint();
    }

    /** Führt {@code steps} Simulationsschritte am Stück aus. */
    public void warmUp(int steps) {
        if (trail == null) return;
        for (int i = 0; i < steps; i++) simulate();
        recomputeNetwork();
        repaint();
    }

    /** Ein einzelner Simulationsschritt &mdash; auch bei {@code paused}. */
    public void step() {
        if (trail == null) return;
        simulate();
        if (stepCount % Math.max(1, networkInterval) == 0) recomputeNetwork();
        repaint();
    }

    private void ensureGrid() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        boolean changed = (w != lastW || h != lastH
                || gridScale != lastScale || dishShape != lastShape);
        if (!changed && trail != null) return;

        lastW = w; lastH = h; lastScale = gridScale; lastShape = dishShape;
        layoutGeometry();
        if (dishW < 16 || dishH < 16) { trail = null; return; }

        int sc = Math.max(1, gridScale);
        cols = Math.max(24, (int) Math.ceil(dishW / (double) sc));
        rows = Math.max(24, (int) Math.ceil(dishH / (double) sc));
        cellW = dishW / (double) cols;
        cellH = dishH / (double) rows;

        trail = new float[cols * rows];
        blur  = new float[cols * rows];
        trailImg = new BufferedImage(cols, rows, BufferedImage.TYPE_INT_ARGB);
        px = ((DataBufferInt) trailImg.getRaster().getDataBuffer()).getData();

        seedAgents();
        if (warmupSteps > 0) warmUp(warmupSteps);
    }

    private void seedAgents() {
        int n = Math.max(0, agentCount);
        if (ax == null || ax.length != n) {
            ax = new double[n];
            ay = new double[n];
            ah = new double[n];
            aspd = new double[n];
        }
        agentsAlive = n;
        if (n == 0 || cols <= 0) return;
        for (int i = 0; i < n; i++) {
            spawnAgent(i);
            aspd[i] = 0.75 + rnd.nextDouble() * 0.55;
        }
    }

    /** Setzt einen Agenten an einen zufälligen, nach Gewicht gewählten Knoten. */
    private void spawnAgent(int i) {
        double totalW = 0;
        int nc = nodeCount();
        for (int k = 0; k < nc; k++) {
            FSlimeNode nd = model.getNode(k);
            if (nd != null && nd.getType().isSpawning()) totalW += Math.max(0.05, nd.getValue());
        }
        if (totalW <= 0) {
            // keine Quelle: irgendwo im Feld starten
            do {
                ax[i] = rnd.nextDouble() * cols;
                ay[i] = rnd.nextDouble() * rows;
            } while (!insideGrid(ax[i], ay[i]));
            ah[i] = rnd.nextDouble() * Math.PI * 2;
            return;
        }
        double pick = rnd.nextDouble() * totalW;
        for (int k = 0; k < nc; k++) {
            FSlimeNode nd = model.getNode(k);
            if (nd == null || !nd.getType().isSpawning()) continue;
            pick -= Math.max(0.05, nd.getValue());
            if (pick <= 0) {
                double a = rnd.nextDouble() * Math.PI * 2;
                double d = rnd.nextDouble() * spawnRadius;
                double gx = nodeGridX(nd) + Math.cos(a) * d;
                double gy = nodeGridY(nd) + Math.sin(a) * d;
                if (!insideGrid(gx, gy)) { gx = nodeGridX(nd); gy = nodeGridY(nd); }
                ax[i] = gx;
                ay[i] = gy;
                ah[i] = a;
                return;
            }
        }
        ax[i] = cols * 0.5;
        ay[i] = rows * 0.5;
        ah[i] = rnd.nextDouble() * Math.PI * 2;
    }

    private void simulate() {
        depositNodes();
        moveAgents();
        diffuseAndDecay();
        stepCount++;
    }

    private void depositNodes() {
        int nc = nodeCount();
        if (nc == 0 || nodeAttraction <= 0) return;
        double rad = Math.max(1.0, attractionRadius);
        for (int k = 0; k < nc; k++) {
            FSlimeNode nd = model.getNode(k);
            if (nd == null) continue;
            double f = nd.getType().getAttractionFactor();
            if (f <= 0) continue;
            double amount = nodeAttraction * f * Math.max(0.1, nd.getValue()) * 0.25;
            double cx = nodeGridX(nd), cy = nodeGridY(nd);
            int x0 = (int) Math.floor(cx - rad), x1 = (int) Math.ceil(cx + rad);
            int y0 = (int) Math.floor(cy - rad), y1 = (int) Math.ceil(cy + rad);
            for (int y = y0; y <= y1; y++) {
                if (y < 0 || y >= rows) continue;
                int off = y * cols;
                for (int x = x0; x <= x1; x++) {
                    if (x < 0 || x >= cols) continue;
                    double dx = x - cx, dy = y - cy;
                    double d = Math.sqrt(dx * dx + dy * dy);
                    if (d > rad) continue;
                    double falloff = 1.0 - d / rad;
                    trail[off + x] += (float) (amount * falloff * falloff);
                }
            }
        }
    }

    private void moveAgents() {
        int n = agentsAlive;
        double sd = sensorDistance;
        double sa = sensorAngle;
        double ta = turnAngle;
        for (int i = 0; i < n; i++) {
            double x = ax[i], y = ay[i], h = ah[i];

            double f = senseAt(x + Math.cos(h) * sd, y + Math.sin(h) * sd);
            double l = senseAt(x + Math.cos(h - sa) * sd, y + Math.sin(h - sa) * sd);
            double r = senseAt(x + Math.cos(h + sa) * sd, y + Math.sin(h + sa) * sd);

            if (f > l && f > r) {
                // geradeaus
            } else if (f < l && f < r) {
                h += rnd.nextBoolean() ? ta : -ta;
            } else if (l > r) {
                h -= ta;
            } else if (r > l) {
                h += ta;
            }
            h += (rnd.nextDouble() - 0.5) * wanderJitter;

            double sp = moveSpeed * aspd[i];
            double nx = x + Math.cos(h) * sp;
            double ny = y + Math.sin(h) * sp;

            if (!insideGrid(nx, ny)) {
                // an der Wand zur Mitte hin abprallen, mit etwas Streuung
                double toCenter = Math.atan2(rows * 0.5 - y, cols * 0.5 - x);
                h = toCenter + (rnd.nextDouble() - 0.5) * 1.2;
                nx = x + Math.cos(h) * sp;
                ny = y + Math.sin(h) * sp;
                if (!insideGrid(nx, ny)) { nx = x; ny = y; }
            }

            ax[i] = nx;
            ay[i] = ny;
            ah[i] = h;

            int gx = (int) nx, gy = (int) ny;
            if (gx >= 0 && gx < cols && gy >= 0 && gy < rows) {
                trail[gy * cols + gx] += (float) depositAmount;
            }

            if (respawnRate > 0 && rnd.nextDouble() < respawnRate) spawnAgent(i);
        }
    }

    private double senseAt(double x, double y) {
        int gx = (int) x, gy = (int) y;
        if (gx < 0) gx = 0; else if (gx >= cols) gx = cols - 1;
        if (gy < 0) gy = 0; else if (gy >= rows) gy = rows - 1;
        return trail[gy * cols + gx];
    }

    private void diffuseAndDecay() {
        float mix = (float) clamp(diffuseRate, 0, 1);
        float keep = (float) (1.0 - clamp(decayRate, 0, 1));

        // waagerechter Kasten-Weichzeichner
        for (int r = 0; r < rows; r++) {
            int o = r * cols;
            for (int c = 0; c < cols; c++) {
                float s = trail[o + c];
                s += (c > 0) ? trail[o + c - 1] : trail[o + c];
                s += (c < cols - 1) ? trail[o + c + 1] : trail[o + c];
                blur[o + c] = s / 3f;
            }
        }
        // senkrechter Durchgang, mischen und verdunsten
        for (int r = 0; r < rows; r++) {
            int o = r * cols;
            int up = (r > 0) ? o - cols : o;
            int dn = (r < rows - 1) ? o + cols : o;
            for (int c = 0; c < cols; c++) {
                float s = (blur[o + c] + blur[up + c] + blur[dn + c]) / 3f;
                float v = trail[o + c];
                v += (s - v) * mix;
                v *= keep;
                trail[o + c] = (v < 0.0004f) ? 0f : v;
            }
        }
    }

    // ================================================================== Netz

    private void allocateLinks() {
        int n = nodeCount();
        linkNodes = n;
        linkNow  = new double[n * n];
        linkAnim = new double[n * n];
    }

    private void recomputeNetwork() {
        int n = nodeCount();
        if (n != linkNodes) allocateLinks();
        if (n < 2 || trail == null) return;

        int samples = Math.max(6, linkSamples);
        for (int i = 0; i < n; i++) {
            FSlimeNode a = model.getNode(i);
            if (a == null) continue;
            double ax0 = nodeGridX(a), ay0 = nodeGridY(a);
            for (int j = i + 1; j < n; j++) {
                FSlimeNode b = model.getNode(j);
                if (b == null) continue;
                double bx = nodeGridX(b), by = nodeGridY(b);

                // schwächste Stelle auf der Verbindungslinie entscheidet:
                // nur eine durchgehend tragende Ader zählt als Verbindung
                double weakest = Double.MAX_VALUE;
                for (int s = 1; s < samples; s++) {
                    double t = s / (double) samples;
                    double v = sampleTrail(ax0 + (bx - ax0) * t, ay0 + (by - ay0) * t);
                    if (v < weakest) weakest = v;
                }
                double strength = clamp(weakest / Math.max(0.001, trailScale), 0, 1);
                linkNow[i * n + j] = strength;
                linkNow[j * n + i] = strength;
            }
        }

        int count = 0;
        double total = 0;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                double s = linkNow[i * n + j];
                if (s >= linkThreshold) { count++; total += s; }
            }
        }
        if (count != lastLinkCount) {
            lastLinkCount = count;
            fireNetworkChanged(count, total);
        }
    }

    /** Bilinear abgetasteter Spurwert an einer Gitterposition. */
    private double sampleTrail(double x, double y) {
        if (trail == null) return 0;
        double cx = x < 0 ? 0 : (x > cols - 1.001 ? cols - 1.001 : x);
        double cy = y < 0 ? 0 : (y > rows - 1.001 ? rows - 1.001 : y);
        int x0 = (int) cx, y0 = (int) cy;
        int x1 = Math.min(cols - 1, x0 + 1), y1 = Math.min(rows - 1, y0 + 1);
        double fx = cx - x0, fy = cy - y0;
        double v00 = trail[y0 * cols + x0], v10 = trail[y0 * cols + x1];
        double v01 = trail[y1 * cols + x0], v11 = trail[y1 * cols + x1];
        return (v00 * (1 - fx) + v10 * fx) * (1 - fy)
             + (v01 * (1 - fx) + v11 * fx) * fy;
    }

    /** Anzahl der aktuell erkannten Verbindungen. */
    public int getLinkCount() {
        int n = linkNodes, c = 0;
        if (linkNow == null) return 0;
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++)
                if (linkNow[i * n + j] >= linkThreshold) c++;
        return c;
    }

    /** Summe der Stärken aller erkannten Verbindungen. */
    public double getTotalStrength() {
        int n = linkNodes;
        double t = 0;
        if (linkNow == null) return 0;
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++)
                if (linkNow[i * n + j] >= linkThreshold) t += linkNow[i * n + j];
        return t;
    }

    /** Stärke einer Verbindung 0..1, unabhängig vom Schwellwert. */
    public double getLinkStrength(int i, int j) {
        if (linkNow == null || i < 0 || j < 0
                || i >= linkNodes || j >= linkNodes) return 0;
        return linkNow[i * linkNodes + j];
    }

    /** {@code true}, wenn die Verbindung den Schwellwert überschreitet. */
    public boolean isLinked(int i, int j) {
        return getLinkStrength(i, j) >= linkThreshold;
    }

    /** Anzahl der bisher gerechneten Simulationsschritte. */
    public long getStepCount() { return stepCount; }

    // ============================================================ Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (animated && !paused) return true;
        return Math.abs(popupAnim - (hoverIndex >= 0 ? 1 : 0)) > 0.01;
    }

    private void tick() {
        frame++;
        if (animated && !paused && trail != null) {
            int steps = Math.max(1, stepsPerFrame);
            for (int s = 0; s < steps; s++) simulate();
            if (frame % Math.max(1, networkInterval) == 0) recomputeNetwork();
        }
        popupAnim += ((hoverIndex >= 0 ? 1.0 : 0.0) - popupAnim) * 0.22;

        if (linkAnim != null && linkNow != null) {
            for (int i = 0; i < linkAnim.length; i++) {
                linkAnim[i] += (linkNow[i] - linkAnim[i]) * linkEase;
            }
        }

        repaint();
        if (!needsAnimation() && timer != null) timer.stop();
    }

    // ============================================================ Geometrie

    private void layoutGeometry() {
        int w = getWidth(), h = getHeight();
        int top = padding;
        int bottom = h - padding - (showStatus ? statusHeight : 0);
        int availW = w - 2 * padding;
        int availH = bottom - top;

        if (dishShape == FSlimeDishShape.CIRCLE) {
            int d = Math.min(availW, availH);
            dishW = dishH = Math.max(0, d);
            dishX = padding + (availW - d) / 2;
            dishY = top + (availH - d) / 2;
        } else {
            dishX = padding;
            dishY = top;
            dishW = Math.max(0, availW);
            dishH = Math.max(0, availH);
        }
    }

    private Shape buildDish() {
        if (dishShape == FSlimeDishShape.CIRCLE) {
            return new Ellipse2D.Double(dishX, dishY, dishW, dishH);
        }
        return new RoundRectangle2D.Double(dishX, dishY, dishW, dishH, dishArc, dishArc);
    }

    /** {@code true}, wenn eine Gitterposition innerhalb des Substrats liegt. */
    private boolean insideGrid(double x, double y) {
        if (x < 1 || y < 1 || x > cols - 1.001 || y > rows - 1.001) return false;
        if (dishShape == FSlimeDishShape.CIRCLE) {
            double rx = cols * 0.5 - 1.5, ry = rows * 0.5 - 1.5;
            if (rx <= 0 || ry <= 0) return false;
            double dx = (x - cols * 0.5) / rx, dy = (y - rows * 0.5) / ry;
            return dx * dx + dy * dy <= 1.0;
        }
        return true;
    }

    private double nodeGridX(FSlimeNode n) { return n.getX() * cols; }

    private double nodeGridY(FSlimeNode n) { return n.getY() * rows; }

    private double nodeScreenX(FSlimeNode n) { return dishX + n.getX() * dishW; }

    private double nodeScreenY(FSlimeNode n) { return dishY + n.getY() * dishH; }

    private double radiusOf(FSlimeNode n) {
        double v = Math.sqrt(Math.max(0.15, n.getValue()));
        return Math.max(3.0, nodeRadius * n.getType().getSizeFactor() * (0.55 + 0.45 * v));
    }

    private void moveNodeTo(int index, int mx, int my) {
        FSlimeNode n = nodeAt(index);
        if (n == null || dishW <= 0 || dishH <= 0) return;
        double nx = clamp((mx - dishX) / (double) dishW, 0.02, 0.98);
        double ny = clamp((my - dishY) / (double) dishH, 0.02, 0.98);
        if (model instanceof DefaultFSlimeMoldModel) {
            ((DefaultFSlimeMoldModel) model).setNodePosition(index, nx, ny);
        } else {
            n.setX(nx);
            n.setY(ny);
        }
        ensureRunning();
        repaint();
    }

    private void updateHover(int mx, int my) {
        if (!interactive || model == null) return;
        layoutGeometry();
        int found = -1;
        for (int i = 0; i < model.getNodeCount(); i++) {
            FSlimeNode n = model.getNode(i);
            if (n == null) continue;
            double dx = mx - nodeScreenX(n), dy = my - nodeScreenY(n);
            double r = radiusOf(n) * 1.9;
            if (dx * dx + dy * dy <= r * r) { found = i; break; }
        }
        if (found != hoverIndex) {
            hoverIndex = found;
            setCursor(found >= 0
                    ? Cursor.getPredefinedCursor(nodesDraggable
                        ? Cursor.MOVE_CURSOR : Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
            ensureRunning();
            repaint();
        }
    }

    // ============================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        if (getWidth() <= 0 || getHeight() <= 0) return;
        layoutGeometry();
        ensureGrid();
        if (dishW < 16 || dishH < 16) return;

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Shape dish = buildDish();

            paintDishShadow(g2);
            paintSubstrate(g2, dish);

            boolean drawTrail  = showTrail  && viewMode.showsTrail();
            boolean drawAgents = showAgents && viewMode.showsAgents();

            Shape oldClip = g2.getClip();
            g2.clip(dish);
            if ((drawTrail || drawAgents) && trail != null) {
                paintField(g2, drawTrail, drawAgents);
            }
            if (showLinks && viewMode.showsLinks()) paintLinks(g2);
            g2.setClip(oldClip);

            if (glassEffects) paintGlass(g2, dish);
            if (showNodes) paintNodes(g2);
            if (showStatus) paintStatus(g2);
            paintPopup(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintDishShadow(Graphics2D g2) {
        for (int i = 4; i >= 1; i--) {
            g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(),
                    shadowColor.getBlue(), Math.max(8, shadowColor.getAlpha() / (i + 2))));
            if (dishShape == FSlimeDishShape.CIRCLE) {
                g2.fill(new Ellipse2D.Double(dishX + i * 0.5, dishY + i, dishW, dishH));
            } else {
                g2.fill(new RoundRectangle2D.Double(dishX + i * 0.5, dishY + i,
                        dishW, dishH, dishArc, dishArc));
            }
        }
    }

    private void paintSubstrate(Graphics2D g2, Shape dish) {
        Color base = FColors.blend(dishColor, palette.getStop(0), 0.5f);
        g2.setPaint(new GradientPaint(0, dishY, FColors.lighten(base, 0.05f),
                                      0, dishY + dishH, FColors.darken(base, 0.25f)));
        g2.fill(dish);
        g2.setColor(new Color(180, 220, 255, 16));
        g2.fill(dish);
    }

    /**
     * Malt Pheromonfeld und Agenten in einem Durchgang: beide landen im selben
     * {@code int[]}-Pixelfeld und werden gemeinsam hochskaliert.
     */
    private void paintField(Graphics2D g2, boolean drawTrail, boolean drawAgents) {
        if (lutDirty || lut == null) buildLut();

        int n = cols * rows;
        if (drawTrail) {
            double scale = Math.max(0.001, trailScale);
            for (int i = 0; i < n; i++) {
                double t = trail[i] / scale;
                int idx = (int) (t * 255.0);
                if (idx < 0) idx = 0; else if (idx > 255) idx = 255;
                px[i] = lut[idx];
            }
        } else {
            java.util.Arrays.fill(px, 0);
        }

        if (drawAgents && ax != null) {
            int argb = 0xFF000000
                    | (agentColor.getRed() << 16)
                    | (agentColor.getGreen() << 8)
                    | agentColor.getBlue();
            for (int i = 0; i < agentsAlive; i++) {
                int gx = (int) ax[i], gy = (int) ay[i];
                if (gx < 0 || gy < 0 || gx >= cols || gy >= rows) continue;
                px[gy * cols + gx] = argb;
            }
        }

        Object oldInterp = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(trailImg, dishX, dishY, dishW, dishH, null);
        if (oldInterp != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
        }
    }

    private void buildLut() {
        lut = new int[256];
        double op = clamp(trailOpacity, 0, 1);
        for (int i = 0; i < 256; i++) {
            double t = i / 255.0;
            Color c = palette.colorAt(t);
            int a = (int) (255 * Math.min(1.0, t * 1.6) * op);
            if (a < 0) a = 0; else if (a > 255) a = 255;
            lut[i] = (a << 24) | (c.getRed() << 16) | (c.getGreen() << 8) | c.getBlue();
        }
        lutDirty = false;
    }

    private void paintLinks(Graphics2D g2) {
        int n = nodeCount();
        if (n < 2 || linkAnim == null || linkAnim.length < n * n) return;
        Color base = linkColor != null ? linkColor : palette.getAccent();
        Stroke os = g2.getStroke();

        for (int i = 0; i < n; i++) {
            FSlimeNode a = model.getNode(i);
            if (a == null) continue;
            for (int j = i + 1; j < n; j++) {
                FSlimeNode b = model.getNode(j);
                if (b == null) continue;
                double s = linkAnim[i * n + j];
                if (s < linkThreshold * 0.5) continue;

                double t = clamp((s - linkThreshold * 0.5) / Math.max(0.01, 1 - linkThreshold), 0, 1);
                double x1 = nodeScreenX(a), y1 = nodeScreenY(a);
                double x2 = nodeScreenX(b), y2 = nodeScreenY(b);
                boolean hot = (i == selIndex || j == selIndex
                        || i == hoverIndex || j == hoverIndex);

                Line2D.Double line = new Line2D.Double(x1, y1, x2, y2);
                float w = (float) (1.0 + 5.5 * t);

                for (int k = 3; k >= 1; k--) {
                    g2.setStroke(new BasicStroke(w + k * 3f, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    g2.setColor(FColors.withAlpha(base, (float) (0.09 * t / k)));
                    g2.draw(line);
                }
                g2.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(FColors.withAlpha(hot ? FColors.lighten(base, 0.35f) : base,
                        (float) (0.30 + 0.55 * t)));
                g2.draw(line);

                // Fluss entlang starker Adern
                if (t > 0.45) {
                    float phase = (frame * 0.9f) % 18f;
                    g2.setStroke(new BasicStroke(Math.max(1f, w * 0.45f),
                            BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                            10f, new float[]{3f, 15f}, phase));
                    g2.setColor(FColors.withAlpha(Color.WHITE, (float) (0.16 * t)));
                    g2.draw(line);
                }
            }
        }
        g2.setStroke(os);
    }

    private void paintNodes(Graphics2D g2) {
        int n = nodeCount();
        if (n == 0) return;
        Color accent = palette.getAccent();
        Font labelFont = FTheme.getInstance().getFont(FFontRole.CAPTION);
        g2.setFont(labelFont);
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < n; i++) {
            FSlimeNode nd = model.getNode(i);
            if (nd == null) continue;

            double x = nodeScreenX(nd), y = nodeScreenY(nd);
            double r = radiusOf(nd);
            Color c = nd.getColor() != null ? nd.getColor()
                    : (nodeColor != null ? nodeColor : accent);
            boolean hot = (i == hoverIndex || i == selIndex);
            double pulse = 0.5 + 0.5 * Math.sin(frame * 0.055 + i * 0.9);

            // Lockstoff-Hof
            double hr = r * (2.6 + 0.5 * pulse) * (hot ? 1.25 : 1.0);
            if (hr > 1) {
                g2.setPaint(new RadialGradientPaint(
                        new Point2D.Double(x, y), (float) hr,
                        new float[]{0f, 0.45f, 1f},
                        new Color[]{FColors.withAlpha(c, (float) (0.30 + 0.12 * pulse)),
                                    FColors.withAlpha(c, 0.10f),
                                    FColors.withAlpha(c, 0f)}));
                g2.fill(new Ellipse2D.Double(x - hr, y - hr, hr * 2, hr * 2));
            }

            // Körper
            g2.setPaint(new GradientPaint((float) (x - r), (float) (y - r),
                    FColors.lighten(c, 0.35f),
                    (float) (x + r), (float) (y + r), FColors.darken(c, 0.35f)));
            g2.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));

            // Glanzpunkt
            g2.setColor(FColors.withAlpha(Color.WHITE, 0.45f));
            g2.fill(new Ellipse2D.Double(x - r * 0.45, y - r * 0.55, r * 0.5, r * 0.42));

            g2.setStroke(new BasicStroke(hot ? 2f : 1.3f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(nodeRimColor, hot ? 0.95f : 0.55f));
            g2.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));

            // Knotenpunkte bekommen einen zweiten Ring
            if (nd.getType() == FSlimeNodeType.HUB) {
                g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(FColors.withAlpha(nodeRimColor, 0.35f));
                double r2 = r + 4;
                g2.draw(new Ellipse2D.Double(x - r2, y - r2, r2 * 2, r2 * 2));
            }

            if (i == selIndex) {
                double sr = r + 7 + pulse * 2.5;
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(FColors.withAlpha(selectionColor, (float) (0.45 + 0.35 * pulse)));
                g2.draw(new Ellipse2D.Double(x - sr, y - sr, sr * 2, sr * 2));
                double k = 4.5;
                g2.setColor(selectionColor);
                g2.draw(new Line2D.Double(x - sr - k, y, x - sr + k * 0.4, y));
                g2.draw(new Line2D.Double(x + sr - k * 0.4, y, x + sr + k, y));
                g2.draw(new Line2D.Double(x, y - sr - k, x, y - sr + k * 0.4));
                g2.draw(new Line2D.Double(x, y + sr - k * 0.4, x, y + sr + k));
            }

            if (showLabels && nd.getLabel().length() > 0) {
                String t = nd.getLabel();
                float tx = (float) (x + r + labelGap);
                float ty = (float) (y + fm.getAscent() * 0.36);
                if (tx + fm.stringWidth(t) > getWidth() - 4) {
                    tx = (float) (x - r - labelGap - fm.stringWidth(t));
                }
                g2.setColor(FColors.withAlpha(Color.BLACK, 0.55f));
                g2.drawString(t, tx + 0.8f, ty + 0.8f);
                g2.setColor(hot ? FColors.lighten(labelColor, 0.3f)
                                : FColors.withAlpha(labelColor, 0.85f));
                g2.drawString(t, tx, ty);
            }
        }
    }

    private void paintGlass(Graphics2D g2, Shape dish) {
        Shape oc = g2.getClip();
        g2.clip(dish);

        double sw = dishW * 0.26;
        g2.setPaint(new GradientPaint((float) dishX, 0,
                FColors.withAlpha(glassHighlight, 0.13f),
                (float) (dishX + sw), 0, FColors.withAlpha(glassHighlight, 0f)));
        g2.fill(dish);

        g2.setPaint(new GradientPaint((float) (dishX + dishW - sw), 0, new Color(0, 0, 0, 0),
                (float) (dishX + dishW), 0, new Color(0, 0, 0, 60)));
        g2.fill(dish);

        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(Math.max(5f, dishW * 0.03f),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(glassHighlight, 0.05f));
        g2.draw(new Line2D.Double(dishX + dishW * 0.12, dishY + dishH * 0.92,
                dishX + dishW * 0.42, dishY + dishH * 0.08));
        g2.setColor(FColors.withAlpha(glassHighlight, 0.03f));
        g2.draw(new Line2D.Double(dishX + dishW * 0.56, dishY + dishH * 0.95,
                dishX + dishW * 0.76, dishY + dishH * 0.12));
        g2.setStroke(os);
        g2.setClip(oc);

        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.blend(dishRimColor, palette.getAccent(), 0.35f));
        g2.draw(dish);
    }

    private void paintStatus(Graphics2D g2) {
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int y = getHeight() - padding - (statusHeight - fm.getAscent()) / 2;

        StringBuilder sb = new StringBuilder();
        sb.append(agentsAlive).append(" Agenten");
        sb.append("  ·  ").append(cols).append("×").append(rows).append(" Gitter");
        sb.append("  ·  ").append(getLinkCount()).append(" Verbindungen");
        sb.append("  ·  Schritt ").append(stepCount);
        if (paused) sb.append("  ·  pausiert");

        g2.setColor(FColors.withAlpha(statusColor, 0.85f));
        g2.drawString(sb.toString(), padding, y);

        String right = palette.getDisplayName() + " · " + viewMode.getDisplayName();
        int rw = fm.stringWidth(right);
        g2.setColor(FColors.withAlpha(statusColor, 0.55f));
        g2.drawString(right, getWidth() - padding - rw, y);
    }

    private void paintPopup(Graphics2D g2) {
        if (popupAnim < 0.02 || hoverIndex < 0) return;
        FSlimeNode nd = nodeAt(hoverIndex);
        if (nd == null) return;

        int n = nodeCount();
        int degree = 0;
        double strength = 0;
        for (int j = 0; j < n; j++) {
            if (j == hoverIndex) continue;
            double s = getLinkStrength(hoverIndex, j);
            if (s >= linkThreshold) { degree++; strength += s; }
        }

        String[] lines = new String[4];
        lines[0] = nd.getType().getDisplayName()
                + "  ·  Gewicht " + String.format("%.2f", Double.valueOf(nd.getValue()));
        lines[1] = degree + " Verbindungen  ·  Stärke "
                + String.format("%.2f", Double.valueOf(strength));
        lines[2] = "Position " + String.format("%.2f", Double.valueOf(nd.getX()))
                + " / " + String.format("%.2f", Double.valueOf(nd.getY()));
        lines[3] = nd.getAnnotation();

        Color accent = nd.getColor() != null ? nd.getColor()
                : (nodeColor != null ? nodeColor : palette.getAccent());
        Font tf = FTheme.getInstance().getFont(FFontRole.LABEL);
        Font lf = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10.5f);

        double r = radiusOf(nd);
        popup.paint(g2, nodeScreenX(nd) + r, nodeScreenY(nd), getWidth(), getHeight(),
                nd.getLabel().length() == 0 ? "Knoten " + hoverIndex : nd.getLabel(),
                lines, accent, (float) popupAnim, tf, lf);
    }

    // ============================================================== Auswahl

    /** Wählt einen Knoten aus und meldet die Auswahl. */
    public void select(int index) {
        FSlimeNode n = nodeAt(index);
        selIndex = n == null ? -1 : index;
        fireNodeSelected(selIndex, n);
        repaint();
    }

    public void clearSelection() {
        if (selIndex < 0) return;
        selIndex = -1;
        fireNodeSelected(-1, null);
        repaint();
    }

    public int getSelectedIndex() { return selIndex; }

    public FSlimeNode getSelectedNode() { return nodeAt(selIndex); }

    // ============================================================ Properties

    public Color getDishColor() { return dishColor; }
    public void setDishColor(Color c) { this.dishColor = c; repaint(); }

    public Color getDishRimColor() { return dishRimColor; }
    public void setDishRimColor(Color c) { this.dishRimColor = c; repaint(); }

    public Color getNodeColor() { return nodeColor; }
    public void setNodeColor(Color c) { this.nodeColor = c; repaint(); }

    public Color getNodeRimColor() { return nodeRimColor; }
    public void setNodeRimColor(Color c) { this.nodeRimColor = c; repaint(); }

    public Color getLinkColor() { return linkColor; }
    public void setLinkColor(Color c) { this.linkColor = c; repaint(); }

    public Color getAgentColor() { return agentColor; }
    public void setAgentColor(Color c) { this.agentColor = c; repaint(); }

    public Color getLabelColor() { return labelColor; }
    public void setLabelColor(Color c) { this.labelColor = c; repaint(); }

    public Color getStatusColor() { return statusColor; }
    public void setStatusColor(Color c) { this.statusColor = c; repaint(); }

    public Color getSelectionColor() { return selectionColor; }
    public void setSelectionColor(Color c) { this.selectionColor = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public int getPadding() { return padding; }
    public void setPadding(int v) { this.padding = Math.max(0, v); invalidateGrid(); }

    public int getDishArc() { return dishArc; }
    public void setDishArc(int v) { this.dishArc = Math.max(0, v); repaint(); }

    public double getNodeRadius() { return nodeRadius; }
    public void setNodeRadius(double v) { this.nodeRadius = Math.max(1, v); repaint(); }

    public int getLabelGap() { return labelGap; }
    public void setLabelGap(int v) { this.labelGap = Math.max(0, v); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = Math.max(0.2f, v); repaint(); }

    /** Anzahl der Agenten &mdash; Änderung sät die Population neu aus. */
    public int getAgentCount() { return agentCount; }
    public void setAgentCount(int v) {
        int n = Math.max(0, Math.min(200000, v));
        if (n == agentCount) return;
        agentCount = n;
        seedAgents();
        ensureRunning();
        repaint();
    }

    /** Pixel je Gitterzelle &mdash; größer heißt gröber und schneller. */
    public int getGridScale() { return gridScale; }
    public void setGridScale(int v) {
        int n = Math.max(1, Math.min(8, v));
        if (n == gridScale) return;
        gridScale = n;
        invalidateGrid();
    }

    /** Öffnungswinkel der beiden seitlichen Sensoren in Radiant. */
    public double getSensorAngle() { return sensorAngle; }
    public void setSensorAngle(double v) { this.sensorAngle = clamp(v, 0.02, 1.5); }

    /** Wie weit die Agenten vorausriechen, in Gitterzellen. */
    public double getSensorDistance() { return sensorDistance; }
    public void setSensorDistance(double v) { this.sensorDistance = clamp(v, 1, 60); }

    /** Drehwinkel pro Schritt in Radiant. */
    public double getTurnAngle() { return turnAngle; }
    public void setTurnAngle(double v) { this.turnAngle = clamp(v, 0.01, 1.5); }

    /** Schrittweite in Gitterzellen. */
    public double getMoveSpeed() { return moveSpeed; }
    public void setMoveSpeed(double v) { this.moveSpeed = clamp(v, 0.05, 8); }

    /** Spurmenge, die ein Agent pro Schritt hinterlässt. */
    public double getDepositAmount() { return depositAmount; }
    public void setDepositAmount(double v) { this.depositAmount = clamp(v, 0, 10); }

    /** Verdunstung pro Schritt 0..1 &mdash; höher heißt kurzlebigere Adern. */
    public double getDecayRate() { return decayRate; }
    public void setDecayRate(double v) { this.decayRate = clamp(v, 0.0005, 0.5); }

    /** Anteil der 3&times;3-Diffusion pro Schritt 0..1. */
    public double getDiffuseRate() { return diffuseRate; }
    public void setDiffuseRate(double v) { this.diffuseRate = clamp(v, 0, 1); }

    /** Zufällige Richtungsstreuung pro Schritt. */
    public double getWanderJitter() { return wanderJitter; }
    public void setWanderJitter(double v) { this.wanderJitter = clamp(v, 0, 2); }

    /** Stärke des Lockstoffs, den die Knoten abgeben. */
    public double getNodeAttraction() { return nodeAttraction; }
    public void setNodeAttraction(double v) { this.nodeAttraction = clamp(v, 0, 20); }

    /** Reichweite des Lockstoffs in Gitterzellen. */
    public double getAttractionRadius() { return attractionRadius; }
    public void setAttractionRadius(double v) { this.attractionRadius = clamp(v, 1, 60); }

    /** Streuradius beim Aussäen der Agenten. */
    public double getSpawnRadius() { return spawnRadius; }
    public void setSpawnRadius(double v) { this.spawnRadius = clamp(v, 0, 60); }

    /** Anteil der Agenten, die pro Schritt an einen Knoten zurückgesetzt werden. */
    public double getRespawnRate() { return respawnRate; }
    public void setRespawnRate(double v) { this.respawnRate = clamp(v, 0, 0.2); }

    /** Spurwert, der als volle Farbsättigung gilt. */
    public double getTrailScale() { return trailScale; }
    public void setTrailScale(double v) { this.trailScale = clamp(v, 0.05, 200); repaint(); }

    /** Deckkraft der Pheromonspur 0..1. */
    public double getTrailOpacity() { return trailOpacity; }
    public void setTrailOpacity(double v) {
        this.trailOpacity = clamp(v, 0, 1);
        lutDirty = true;
        repaint();
    }

    /** Simulationsschritte je Frame &mdash; höher heißt schnelleres Wachstum. */
    public int getStepsPerFrame() { return stepsPerFrame; }
    public void setStepsPerFrame(int v) { this.stepsPerFrame = Math.max(1, Math.min(20, v)); }

    /** Schritte, die beim Aufbau vorab gerechnet werden. */
    public int getWarmupSteps() { return warmupSteps; }
    public void setWarmupSteps(int v) { this.warmupSteps = Math.max(0, Math.min(4000, v)); }

    /** Frames zwischen zwei Netz-Auswertungen. */
    public int getNetworkInterval() { return networkInterval; }
    public void setNetworkInterval(int v) { this.networkInterval = Math.max(1, v); }

    /** Ab welcher Spurstärke eine Verbindung als bestehend gilt. */
    public double getLinkThreshold() { return linkThreshold; }
    public void setLinkThreshold(double v) { this.linkThreshold = clamp(v, 0.001, 1); repaint(); }

    /** Abtastpunkte je Knotenpaar. */
    public int getLinkSamples() { return linkSamples; }
    public void setLinkSamples(int v) { this.linkSamples = Math.max(6, Math.min(400, v)); }

    /** Trägheit, mit der Kanten ein- und ausblenden. */
    public double getLinkEase() { return linkEase; }
    public void setLinkEase(double v) { this.linkEase = clamp(v, 0.01, 1); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { this.animated = b; ensureRunning(); repaint(); }

    /** Hält die Simulation an; {@link #step()} funktioniert weiterhin. */
    public boolean isPaused() { return paused; }
    public void setPaused(boolean b) { this.paused = b; ensureRunning(); repaint(); }

    public boolean isShowTrail() { return showTrail; }
    public void setShowTrail(boolean b) { this.showTrail = b; repaint(); }

    public boolean isShowAgents() { return showAgents; }
    public void setShowAgents(boolean b) { this.showAgents = b; repaint(); }

    public boolean isShowLinks() { return showLinks; }
    public void setShowLinks(boolean b) { this.showLinks = b; repaint(); }

    public boolean isShowNodes() { return showNodes; }
    public void setShowNodes(boolean b) { this.showNodes = b; repaint(); }

    public boolean isShowLabels() { return showLabels; }
    public void setShowLabels(boolean b) { this.showLabels = b; repaint(); }

    public boolean isShowStatus() { return showStatus; }
    public void setShowStatus(boolean b) { this.showStatus = b; invalidateGrid(); }

    public boolean isGlassEffects() { return glassEffects; }
    public void setGlassEffects(boolean b) { this.glassEffects = b; repaint(); }

    public boolean isInteractive() { return interactive; }
    public void setInteractive(boolean b) {
        this.interactive = b;
        if (!b) { hoverIndex = -1; dragIndex = -1; setCursor(Cursor.getDefaultCursor()); }
        repaint();
    }

    /** Knoten lassen sich mit der Maus verschieben, das Netz baut sich um. */
    public boolean isNodesDraggable() { return nodesDraggable; }
    public void setNodesDraggable(boolean b) {
        this.nodesDraggable = b;
        if (!b) dragIndex = -1;
    }

    public FSlimeViewMode getViewMode() { return viewMode; }
    public void setViewMode(FSlimeViewMode m) {
        this.viewMode = m == null ? FSlimeViewMode.COMBINED : m;
        repaint();
    }

    public FSlimePalette getPalette() { return palette; }
    public void setPalette(FSlimePalette p) {
        this.palette = p == null ? FSlimePalette.F_STYLE : p;
        lutDirty = true;
        repaint();
    }

    public FSlimeDishShape getDishShape() { return dishShape; }
    public void setDishShape(FSlimeDishShape s) {
        FSlimeDishShape n = s == null ? FSlimeDishShape.CIRCLE : s;
        if (n == dishShape) return;
        dishShape = n;
        invalidateGrid();
    }

    /** Zugriff auf das Popup-Preset (Farben, Abstände). */
    public FNodePopup getPopup() { return popup; }

    private void invalidateGrid() {
        lastW = -1;
        trail = null;
        revalidate();
        repaint();
    }

    // ============================================================= Listener

    public void addSlimeMoldListener(FSlimeMoldListener l) {
        if (l != null) listeners.add(l);
    }

    public void removeSlimeMoldListener(FSlimeMoldListener l) {
        listeners.remove(l);
    }

    private void fireSimulationReset() {
        for (FSlimeMoldListener l : listeners) l.simulationReset(this);
    }

    private void fireNetworkChanged(int count, double total) {
        for (FSlimeMoldListener l : listeners) l.networkChanged(this, count, total);
    }

    private void fireNodeSelected(int index, FSlimeNode node) {
        for (FSlimeMoldListener l : listeners) l.nodeSelected(this, index, node);
    }

    private void fireNodeMoved(int index, FSlimeNode node) {
        for (FSlimeMoldListener l : listeners) l.nodeMoved(this, index, node);
    }

    // =============================================================== Helfer

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
