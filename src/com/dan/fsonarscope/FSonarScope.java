package com.dan.fsonarscope;

import com.dan.fstyle.FGlowBuffer;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Echolot-Scope mit 3D-Meeresboden im ReagenzglasBar-Stil.
 *
 * <p>Ein rotierender Sonarkegel tastet den Kreis ab. Jeder Sweep enthuellt sektorweise ein
 * Phong-geschattetes Bathymetrie-Mesh, das aus dem Tiefenraster des {@link FSonarScopeModel}
 * gebaut und einmal per {@link Rasterizer} in einen Cache gerendert wird. Bereits erfasste
 * Sektoren verblassen exponentiell wie ein echter Nachleuchtschirm. Kontakte flammen beim
 * Ueberstreichen als Blips auf und klingen ab; ein Klick oeffnet die Detailkarte.</p>
 *
 * <p>Java 8 kompatibel. Genau ein 16&nbsp;ms {@link Timer} treibt alle Animationen.</p>
 */
public class FSonarScope extends JPanel {

    private static final int SECTOR_COUNT = 240;
    private static final float SECTOR_ARC = 360f / SECTOR_COUNT;
    private static final int MAX_RENDER_SIZE = 900;
    private static final int DEPTH_BANDS = 24;
    private static final float RELIEF_AMPLITUDE = 0.34f;

    // ------------------------------------------------------------------
    // Properties
    // ------------------------------------------------------------------

    private FSonarScopeModel model;
    private FSonarPalette palette = FSonarPalette.TURQUOISE;

    private int sweepPeriodMs = 4200;
    private float afterglowSeconds = 7.0f;
    private double beamWidthDeg = 26.0;
    private float reliefStrength = 1.0f;
    private int meshResolution = 96;
    private boolean animated = true;

    private boolean showRangeRings = true;
    private int ringCount = 4;
    private boolean showBearingScale = true;
    private boolean showDepthContours = true;
    private double contourIntervalMeters = 25.0;
    private boolean showDetailCard = true;
    private boolean showReadout = true;
    private float glowStrength = 1.0f;
    private String title = "FSONARSCOPE";

    // ------------------------------------------------------------------
    // Laufzeitzustand
    // ------------------------------------------------------------------

    private final Timer timer;
    private long lastTickNanos;
    private double sweepAngleDeg;

    private final float[] sectorLevel = new float[SECTOR_COUNT];
    private float[] contactFlash = new float[0];

    private FSonarContact selectedContact;
    private FSonarContact hoveredContact;
    private float cardProgress;

    private final List<FSonarScopeListener> listeners = new ArrayList<FSonarScopeListener>();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            terrainDirty = true;
            syncContactState();
            repaint();
        }
    };

    // ------------------------------------------------------------------
    // Render-Cache
    // ------------------------------------------------------------------

    private boolean terrainDirty = true;
    private int cacheSize;
    private int[] terrainArgb;      // Meeresboden, RGB (Alpha unbenutzt), 0 ausserhalb des Kreises
    private int[] contourMask;      // 0..255 Deckkraft der Tiefenlinien
    private int[] pixelSector;      // Sektorindex je Pixel, -1 ausserhalb
    private BufferedImage frameImage;
    private int[] frameArgb;

    private FGlowBuffer glow = new FGlowBuffer();

    // ------------------------------------------------------------------
    // Konstruktion
    // ------------------------------------------------------------------

    public FSonarScope() {
        setOpaque(false);
        setPreferredSize(new Dimension(520, 520));
        setBackground(palette.background);

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
        timer.setCoalesce(true);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                FSonarContact c = contactAt(e.getX(), e.getY());
                if (c != hoveredContact) {
                    hoveredContact = c;
                    setCursor(Cursor.getPredefinedCursor(
                            c != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoveredContact != null) {
                    hoveredContact = null;
                    setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                setSelectedContact(contactAt(e.getX(), e.getY()));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        lastTickNanos = System.nanoTime();
        ensureRunning();
    }

    public FSonarScope(FSonarScopeModel model) {
        this();
        setModel(model);
    }

    // ------------------------------------------------------------------
    // Model / Listener
    // ------------------------------------------------------------------

    public FSonarScopeModel getModel() {
        return model;
    }

    public final void setModel(FSonarScopeModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (model != null) {
            model.addPropertyChangeListener(modelListener);
        }
        selectedContact = null;
        hoveredContact = null;
        cardProgress = 0f;
        syncContactState();
        terrainDirty = true;
        ensureRunning();
        repaint();
    }

    public void addSonarScopeListener(FSonarScopeListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeSonarScopeListener(FSonarScopeListener l) {
        listeners.remove(l);
    }

    private void syncContactState() {
        int n = model == null ? 0 : model.getContactCount();
        if (contactFlash.length != n) {
            contactFlash = new float[n];
        }
    }

    // ------------------------------------------------------------------
    // Animation
    // ------------------------------------------------------------------

    private void ensureRunning() {
        if (timer != null && animated && !timer.isRunning()) {
            lastTickNanos = System.nanoTime();
            timer.start();
        }
    }

    private void tick() {
        long now = System.nanoTime();
        float dt = (float) ((now - lastTickNanos) / 1_000_000_000.0);
        lastTickNanos = now;
        if (dt <= 0f) {
            return;
        }
        if (dt > 0.25f) {
            dt = 0.25f; // nach Pause nicht springen
        }

        double prev = sweepAngleDeg;
        sweepAngleDeg += 360.0 * (dt * 1000.0) / Math.max(200, sweepPeriodMs);
        boolean wrapped = sweepAngleDeg >= 360.0;
        if (wrapped) {
            sweepAngleDeg -= 360.0;
        }

        // Nachleuchten
        float decay = (float) Math.exp(-dt / Math.max(0.2f, afterglowSeconds));
        for (int i = 0; i < SECTOR_COUNT; i++) {
            sectorLevel[i] *= decay;
        }
        illuminate(prev, wrapped ? sweepAngleDeg + 360.0 : sweepAngleDeg);

        // Kontakte: Blip beim Ueberstreichen zuenden, danach abklingen
        float blipDecay = (float) Math.exp(-dt / Math.max(0.15f, afterglowSeconds * 0.42f));
        if (model != null) {
            syncContactState();
            for (int i = 0; i < contactFlash.length; i++) {
                contactFlash[i] *= blipDecay;
                FSonarContact c = model.getContact(i);
                if (crossed(prev, wrapped ? sweepAngleDeg + 360.0 : sweepAngleDeg, c.getBearingDeg())) {
                    contactFlash[i] = 1f;
                    fireContactPainted(c);
                }
            }
        }

        // Detailkarte einblenden
        float cardTarget = (showDetailCard && selectedContact != null) ? 1f : 0f;
        cardProgress += (cardTarget - cardProgress) * 0.22f;
        if (Math.abs(cardTarget - cardProgress) < 0.004f) {
            cardProgress = cardTarget;
        }

        if (wrapped) {
            fireSweepCompleted();
        }
        repaint();
    }

    private void illuminate(double fromDeg, double toDeg) {
        int from = (int) Math.floor(fromDeg / SECTOR_ARC);
        int to = (int) Math.ceil(toDeg / SECTOR_ARC);
        for (int s = from; s <= to; s++) {
            int idx = ((s % SECTOR_COUNT) + SECTOR_COUNT) % SECTOR_COUNT;
            sectorLevel[idx] = 1f;
        }
    }

    private static boolean crossed(double fromDeg, double toDeg, double bearing) {
        double b = bearing;
        if (b < fromDeg) {
            b += 360.0;
        }
        return b >= fromDeg && b <= toDeg;
    }

    private void fireContactPainted(FSonarContact c) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).contactPainted(this, c);
        }
    }

    private void fireSweepCompleted() {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).sweepCompleted(this);
        }
    }

    private void fireContactSelected(FSonarContact c) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).contactSelected(this, c);
        }
    }

    // ------------------------------------------------------------------
    // Geometrie / Treffertest
    // ------------------------------------------------------------------

    private double radiusPx() {
        return Math.max(20, Math.min(getWidth(), getHeight()) / 2.0 - 14);
    }

    private Point2D.Double screenPos(FSonarContact c) {
        double r = radiusPx() * c.getRange();
        double a = Math.toRadians(c.getBearingDeg());
        return new Point2D.Double(getWidth() / 2.0 + r * Math.sin(a),
                getHeight() / 2.0 - r * Math.cos(a));
    }

    /** Kontakt unter dem Punkt oder {@code null}. */
    public FSonarContact contactAt(int x, int y) {
        if (model == null) {
            return null;
        }
        FSonarContact best = null;
        double bestDist = 14;
        for (int i = 0; i < model.getContactCount(); i++) {
            FSonarContact c = model.getContact(i);
            Point2D.Double p = screenPos(c);
            double d = Math.hypot(p.x - x, p.y - y);
            if (d < bestDist) {
                bestDist = d;
                best = c;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------
    // Terrain-Cache
    // ------------------------------------------------------------------

    private void ensureCache(int size) {
        if (size < 32) {
            size = 32;
        }
        if (size > MAX_RENDER_SIZE) {
            size = MAX_RENDER_SIZE;
        }
        if (!terrainDirty && size == cacheSize && terrainArgb != null) {
            return;
        }
        cacheSize = size;
        buildSectorMap(size);
        buildTerrain(size);
        frameImage = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        frameArgb = ((DataBufferInt) frameImage.getRaster().getDataBuffer()).getData();
        terrainDirty = false;
    }

    private void buildSectorMap(int size) {
        pixelSector = new int[size * size];
        double half = size / 2.0;
        double rad2 = (half - 0.5) * (half - 0.5);
        for (int y = 0; y < size; y++) {
            double dy = (y + 0.5) - half;
            for (int x = 0; x < size; x++) {
                double dx = (x + 0.5) - half;
                int idx = y * size + x;
                if (dx * dx + dy * dy > rad2) {
                    pixelSector[idx] = -1;
                    continue;
                }
                double bearing = Math.toDegrees(Math.atan2(dx, -dy));
                if (bearing < 0) {
                    bearing += 360.0;
                }
                int s = (int) (bearing / SECTOR_ARC);
                if (s >= SECTOR_COUNT) {
                    s = SECTOR_COUNT - 1;
                }
                pixelSector[idx] = s;
            }
        }
    }

    private void buildTerrain(int size) {
        terrainArgb = new int[size * size];
        contourMask = new int[size * size];

        if (model == null || model.getRowCount() < 2 || model.getColumnCount() < 2) {
            return;
        }

        // --- Tiefenspanne bestimmen ---
        double minD = Double.MAX_VALUE;
        double maxD = -Double.MAX_VALUE;
        for (int r = 0; r < model.getRowCount(); r++) {
            for (int c = 0; c < model.getColumnCount(); c++) {
                double d = model.getDepth(r, c);
                if (d < minD) minD = d;
                if (d > maxD) maxD = d;
            }
        }
        double span = Math.max(1e-6, maxD - minD);
        float amp = RELIEF_AMPLITUDE * Math.max(0f, reliefStrength);

        // --- Mesh aus dem Tiefenraster ---
        Mesh mesh = buildMesh(minD, span, amp);

        // --- Top-Down-Orthokamera: Weltquadrat [-1,1] deckt exakt den Scope-Kreis ab ---
        Vec3 eye = new Vec3(0f, 4f, 0f);
        Mat4 view = Mat4.lookAt(eye, Vec3.ZERO, new Vec3(0, 0, -1));
        Mat4 projection = Mat4.orthographic(-1f, 1f, -1f, 1f, 0.5f, 12f);

        List<PointLight> lights = new ArrayList<PointLight>();
        lights.add(new PointLight(new Vec3(-2.1f, 2.4f, -1.7f),
                palette.terrainShallow, 1.75f));
        lights.add(new PointLight(new Vec3(1.9f, 1.5f, 2.2f),
                palette.sweep, 0.45f));

        Color ambient = palette.terrainDeep;
        Rasterizer.FragmentShader shader = new BandShader(lights, eye, ambient, amp);

        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        float[] zBuffer = new float[size * size];
        Rasterizer.clearZBuffer(zBuffer);
        Rasterizer.render(mesh, Mat4.identity(), view, projection, img, zBuffer, shader);

        int[] rendered = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();

        // --- Maskieren + Tiefenlinien im selben Durchlauf ---
        double interval = Math.max(1.0, contourIntervalMeters);
        double stepWorld = 2.0 / size;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int i = y * size + x;
                if (pixelSector[i] < 0) {
                    terrainArgb[i] = 0;
                    continue;
                }
                terrainArgb[i] = rendered[i] | 0xFF000000;

                if (!showDepthContours) {
                    continue;
                }
                double u = (x + 0.5) / size;
                double v = (y + 0.5) / size;
                double d = depthAt(u, v);
                double dxD = Math.abs(depthAt(u + stepWorld * 0.5, v) - depthAt(u - stepWorld * 0.5, v));
                double dyD = Math.abs(depthAt(u, v + stepWorld * 0.5) - depthAt(u, v - stepWorld * 0.5));
                double gradient = Math.max(1e-4, Math.hypot(dxD, dyD));

                double t = d / interval;
                double dist = Math.abs(t - Math.floor(t + 0.5)) * interval; // Abstand zur naechsten Isolinie
                double lineWidth = gradient * 0.9;
                if (dist < lineWidth) {
                    double a = 1.0 - dist / lineWidth;
                    contourMask[i] = (int) (a * a * 150);
                }
            }
        }
    }

    /** Bilinear interpolierte Tiefe an normierten Bildkoordinaten (0..1, v=0 ist Norden). */
    private double depthAt(double u, double v) {
        int rows = model.getRowCount();
        int cols = model.getColumnCount();
        double fx = clamp01(u) * (cols - 1);
        double fy = clamp01(v) * (rows - 1);
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        int x1 = Math.min(x0 + 1, cols - 1);
        int y1 = Math.min(y0 + 1, rows - 1);
        double tx = fx - x0;
        double ty = fy - y0;
        tx = tx * tx * (3 - 2 * tx);
        ty = ty * ty * (3 - 2 * ty);
        double a = model.getDepth(y0, x0) + (model.getDepth(y0, x1) - model.getDepth(y0, x0)) * tx;
        double b = model.getDepth(y1, x0) + (model.getDepth(y1, x1) - model.getDepth(y1, x0)) * tx;
        return a + (b - a) * ty;
    }

    private Mesh buildMesh(double minD, double span, float amp) {
        int res = Math.max(16, Math.min(200, meshResolution));
        Vec3[] positions = new Vec3[res * res];
        Vec3[] normals = new Vec3[res * res];
        Vec2[] uvs = new Vec2[res * res];
        float[] heights = new float[res * res];

        for (int j = 0; j < res; j++) {
            double v = j / (double) (res - 1);
            for (int i = 0; i < res; i++) {
                double u = i / (double) (res - 1);
                double nd = (depthAt(u, v) - minD) / span;   // 0 = flach, 1 = tief
                float h = (float) (-nd * amp);
                heights[j * res + i] = h;
                positions[j * res + i] = new Vec3(
                        (float) (u * 2.0 - 1.0), h, (float) (v * 2.0 - 1.0));
                uvs[j * res + i] = new Vec2((float) u, (float) v);
            }
        }

        float step = 2f / (res - 1);
        for (int j = 0; j < res; j++) {
            for (int i = 0; i < res; i++) {
                int i0 = Math.max(0, i - 1);
                int i1 = Math.min(res - 1, i + 1);
                int j0 = Math.max(0, j - 1);
                int j1 = Math.min(res - 1, j + 1);
                float dhdx = (heights[j * res + i1] - heights[j * res + i0]) / ((i1 - i0) * step);
                float dhdz = (heights[j1 * res + i] - heights[j0 * res + i]) / ((j1 - j0) * step);
                normals[j * res + i] = new Vec3(-dhdx, 1f, -dhdz).normalize();
            }
        }

        int[] faces = new int[(res - 1) * (res - 1) * 6];
        int f = 0;
        for (int j = 0; j < res - 1; j++) {
            for (int i = 0; i < res - 1; i++) {
                int a = j * res + i;
                int b = j * res + i + 1;
                int c = (j + 1) * res + i;
                int d = (j + 1) * res + i + 1;
                faces[f++] = a; faces[f++] = c; faces[f++] = b;
                faces[f++] = b; faces[f++] = c; faces[f++] = d;
            }
        }
        return new Mesh(positions, normals, uvs, faces);
    }

    /** Waehlt anhand der Hoehe (= Tiefe) einen von {@value #DEPTH_BANDS} Phong-Shadern. */
    private final class BandShader implements Rasterizer.FragmentShader {

        private final PhongShader[] bands = new PhongShader[DEPTH_BANDS];
        private final float amp;

        BandShader(List<PointLight> lights, Vec3 eye, Color ambient, float amp) {
            this.amp = amp <= 0 ? 1e-4f : amp;
            for (int i = 0; i < DEPTH_BANDS; i++) {
                float t = i / (float) (DEPTH_BANDS - 1);
                Color base = palette.terrainColor(t);
                PhongMaterial mat = new PhongMaterial(base, palette.sweep,
                        0.34f, 0.92f, 0.16f, 42f);
                bands[i] = new PhongShader(mat, eye, lights, ambient, 0.20f);
            }
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal) {
            float nd = -worldPos.y / amp;
            int idx = (int) (nd * (DEPTH_BANDS - 1) + 0.5f);
            if (idx < 0) idx = 0;
            if (idx >= DEPTH_BANDS) idx = DEPTH_BANDS - 1;
            return bands[idx].shade(worldPos, worldNormal);
        }
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = getWidth();
            int h = getHeight();
            double cx = w / 2.0;
            double cy = h / 2.0;
            double radius = radiusPx();

            paintBackdrop(g2, cx, cy, radius);
            paintTerrain(g2, cx, cy, radius);
            paintGrid(g2, cx, cy, radius);
            paintSweep(g2, cx, cy, radius);
            paintBlips(g2, w, h);
            paintMarkers(g2);
            paintRim(g2, cx, cy, radius);
            if (showReadout) {
                paintReadout(g2, cx, cy, radius);
            }
            if (cardProgress > 0.01f && selectedContact != null) {
                paintDetailCard(g2, selectedContact, cardProgress);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintBackdrop(Graphics2D g2, double cx, double cy, double radius) {
        Shape disc = new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2);
        // Aussenschatten
        for (int i = 6; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, 14));
            double r = radius + i * 2.0;
            g2.fill(new Ellipse2D.Double(cx - r, cy - r + 2, r * 2, r * 2));
        }
        Paint p = new RadialGradientPaint(
                new Point2D.Double(cx, cy), (float) radius,
                new float[]{0f, 0.72f, 1f},
                new Color[]{
                        lighten(palette.background),
                        palette.background,
                        palette.vignette},
                MultipleGradientPaint.CycleMethod.NO_CYCLE);
        g2.setPaint(p);
        g2.fill(disc);
    }

    private void paintTerrain(Graphics2D g2, double cx, double cy, double radius) {
        int size = (int) Math.round(radius * 2);
        ensureCache(size);
        if (terrainArgb == null || frameArgb == null) {
            return;
        }

        // Pro Sektor Deckkraft und Sweep-Boost vorberechnen
        int[] alpha = new int[SECTOR_COUNT];
        int[] boost = new int[SECTOR_COUNT];   // 256 = neutral
        int[] beamMix = new int[SECTOR_COUNT]; // 0..256 Anteil der Sweep-Farbe
        float gs = Math.max(0f, Math.min(1.5f, glowStrength));
        for (int s = 0; s < SECTOR_COUNT; s++) {
            float lv = sectorLevel[s];
            double sectorAngle = (s + 0.5) * SECTOR_ARC;
            double behind = sweepAngleDeg - sectorAngle;
            while (behind < 0) behind += 360.0;
            double bw = Math.max(2.0, beamWidthDeg);
            float b = behind < bw ? (float) (1.0 - behind / bw) : 0f;
            b = b * b;
            alpha[s] = lv <= 0.004f && b <= 0.004f
                    ? 0
                    : (int) (Math.min(1f, Math.max(lv, b * 0.9f)) * 255);
            boost[s] = 256 + (int) (b * 210 * gs);
            beamMix[s] = (int) (b * 150 * gs);
        }
        int sweepR = palette.sweep.getRed();
        int sweepG = palette.sweep.getGreen();
        int sweepB = palette.sweep.getBlue();

        int contourRgb = palette.contour.getRGB() & 0xFFFFFF;
        int cr = (contourRgb >> 16) & 0xFF;
        int cg = (contourRgb >> 8) & 0xFF;
        int cb = contourRgb & 0xFF;
        boolean contours = showDepthContours && contourMask != null;

        for (int i = 0; i < frameArgb.length; i++) {
            int s = pixelSector[i];
            if (s < 0) {
                frameArgb[i] = 0;
                continue;
            }
            int a = alpha[s];
            if (a == 0) {
                frameArgb[i] = 0;
                continue;
            }
            int src = terrainArgb[i];
            int m = boost[s];
            int r = (((src >> 16) & 0xFF) * m) >> 8;
            int gg = (((src >> 8) & 0xFF) * m) >> 8;
            int b = ((src & 0xFF) * m) >> 8;

            if (contours) {
                int cm = contourMask[i];
                if (cm > 0) {
                    r = r + (((cr - r) * cm) >> 8);
                    gg = gg + (((cg - gg) * cm) >> 8);
                    b = b + (((cb - b) * cm) >> 8);
                }
            }

            int mix = beamMix[s];
            if (mix > 0) {
                r = r + (((sweepR - r) * mix) >> 8);
                gg = gg + (((sweepG - gg) * mix) >> 8);
                b = b + (((sweepB - b) * mix) >> 8);
            }

            if (r > 255) r = 255;
            if (gg > 255) gg = 255;
            if (b > 255) b = 255;
            frameArgb[i] = (a << 24) | (r << 16) | (gg << 8) | b;
        }

        Shape oldClip = g2.getClip();
        g2.clip(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));
        g2.drawImage(frameImage, (int) Math.round(cx - radius), (int) Math.round(cy - radius),
                (int) Math.round(radius * 2), (int) Math.round(radius * 2), null);
        g2.setClip(oldClip);
    }

    private void paintGrid(Graphics2D g2, double cx, double cy, double radius) {
        Stroke old = g2.getStroke();
        if (showRangeRings) {
            g2.setStroke(new BasicStroke(1f));
            for (int i = 1; i <= Math.max(1, ringCount); i++) {
                double r = radius * i / (double) Math.max(1, ringCount);
                g2.setColor(withAlpha(palette.grid, i == ringCount ? 130 : 90));
                g2.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
            }
        }
        if (showBearingScale) {
            g2.setStroke(new BasicStroke(1f));
            for (int deg = 0; deg < 360; deg += 15) {
                boolean major = deg % 45 == 0;
                double a = Math.toRadians(deg);
                double inner = major ? radius * 0.0 : radius * 0.93;
                double sin = Math.sin(a);
                double cos = Math.cos(a);
                g2.setColor(withAlpha(palette.grid, major ? 80 : 120));
                g2.draw(new Line2D.Double(cx + inner * sin, cy - inner * cos,
                        cx + radius * sin, cy - radius * cos));
            }
            g2.setFont(getFont().deriveFont(Font.BOLD, 10f));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(withAlpha(palette.textMuted, 210));
            for (int deg = 0; deg < 360; deg += 45) {
                String s = String.format("%03d", deg);
                double a = Math.toRadians(deg);
                double r = radius - 12;
                float tx = (float) (cx + r * Math.sin(a) - fm.stringWidth(s) / 2.0);
                float ty = (float) (cy - r * Math.cos(a) + fm.getAscent() / 2.0 - 1);
                g2.drawString(s, tx, ty);
            }
        }
        g2.setStroke(old);
    }

    private void paintSweep(Graphics2D g2, double cx, double cy, double radius) {
        // Der nachlaufende Keil wird bereits pixelgenau in paintTerrain() eingerechnet
        // (Sektor-Boost + Sweep-Farbanteil, 1,5-Grad-Aufloesung, keine Banding-Kanten).
        // Hier bleiben nur Vorderkante und Nabe.
        Shape oldClip = g2.getClip();
        g2.clip(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));

        // Vorderkante
        double a = Math.toRadians(sweepAngleDeg);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(withAlpha(palette.sweep, 210));
        g2.draw(new Line2D.Double(cx, cy, cx + radius * Math.sin(a), cy - radius * Math.cos(a)));
        g2.setClip(oldClip);

        // Nabe
        Paint hub = new RadialGradientPaint(new Point2D.Double(cx, cy), 12f,
                new float[]{0f, 1f},
                new Color[]{withAlpha(palette.sweep, 200), withAlpha(palette.sweep, 0)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE);
        g2.setPaint(hub);
        g2.fill(new Ellipse2D.Double(cx - 12, cy - 12, 24, 24));
    }

    private void paintBlips(Graphics2D g2, int w, int h) {
        if (model == null || model.getContactCount() == 0 || glowStrength <= 0.01f) {
            return;
        }
        if (glow.getWidth() != w || glow.getHeight() != h) {
            glow.resize(w, h);
        }
        glow.clear();

        for (int i = 0; i < model.getContactCount(); i++) {
            FSonarContact c = model.getContact(i);
            float flash = i < contactFlash.length ? contactFlash[i] : 0f;
            float base = (float) (0.18 + 0.82 * c.getStrength());
            float level = Math.min(1f, flash * base);
            if (c == selectedContact) {
                level = Math.max(level, 0.55f);
            }
            if (level < 0.02f) {
                continue;
            }
            Point2D.Double p = screenPos(c);
            Color col = (c == selectedContact) ? palette.contactSelected : palette.contact;
            double r = (7 + 16 * level) * c.getType().sizeFactor;
            glow.addDisc(p.x, p.y, r * glowStrength,
                    col.getRed(), col.getGreen(), col.getBlue(), level * 0.85);
        }
        Object old = g2.getRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION);
        g2.setComposite(AlphaComposite.SrcOver);
        glow.drawTo(g2);
        if (old != null) {
            g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, old);
        }
    }

    private void paintMarkers(Graphics2D g2) {
        if (model == null) {
            return;
        }
        g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < model.getContactCount(); i++) {
            FSonarContact c = model.getContact(i);
            float flash = i < contactFlash.length ? contactFlash[i] : 0f;
            boolean sel = c == selectedContact;
            boolean hov = c == hoveredContact;
            float level = Math.max(flash, sel ? 0.75f : (hov ? 0.6f : 0f));
            if (level < 0.03f) {
                continue;
            }
            Point2D.Double p = screenPos(c);
            Color col = sel ? palette.contactSelected : palette.contact;
            double s = (4.5 + 3.5 * level) * c.getType().sizeFactor;

            g2.setStroke(new BasicStroke(1.4f));
            g2.setColor(withAlpha(col, (int) (255 * Math.min(1f, level))));
            paintMarkerShape(g2, c.getType(), p.x, p.y, s);

            if (sel || hov) {
                g2.setColor(withAlpha(palette.text, (int) (230 * Math.min(1f, level))));
                g2.drawString(c.getLabel(),
                        (float) (p.x - fm.stringWidth(c.getLabel()) / 2.0),
                        (float) (p.y - s - 6));
            }
        }
    }

    private void paintMarkerShape(Graphics2D g2, FSonarContactType type, double x, double y, double s) {
        switch (type) {
            case VESSEL:
                g2.draw(new Line2D.Double(x, y - s, x + s, y + s));
                g2.draw(new Line2D.Double(x + s, y + s, x - s, y + s));
                g2.draw(new Line2D.Double(x - s, y + s, x, y - s));
                break;
            case WRECK:
                g2.draw(new Line2D.Double(x - s, y - s, x + s, y + s));
                g2.draw(new Line2D.Double(x - s, y + s, x + s, y - s));
                g2.draw(new Ellipse2D.Double(x - s, y - s, s * 2, s * 2));
                break;
            case SHOAL:
                g2.draw(new Arc2D.Double(x - s, y - s * 0.6, s * 2, s * 1.6, 0, 180, Arc2D.OPEN));
                g2.draw(new Line2D.Double(x - s, y + s * 0.5, x + s, y + s * 0.5));
                break;
            case SCHOOL:
                g2.draw(new Ellipse2D.Double(x - s, y - s * 0.55, s * 2, s * 1.1));
                g2.draw(new Line2D.Double(x + s, y, x + s * 1.6, y - s * 0.5));
                g2.draw(new Line2D.Double(x + s, y, x + s * 1.6, y + s * 0.5));
                break;
            case BUOY:
                g2.draw(new Ellipse2D.Double(x - s * 0.6, y - s * 0.6, s * 1.2, s * 1.2));
                g2.draw(new Line2D.Double(x, y - s * 0.6, x, y - s * 1.6));
                break;
            case ANOMALY:
            default:
                g2.draw(new Ellipse2D.Double(x - s, y - s, s * 2, s * 2));
                g2.draw(new Line2D.Double(x - s * 1.7, y, x - s * 0.9, y));
                g2.draw(new Line2D.Double(x + s * 0.9, y, x + s * 1.7, y));
                break;
        }
    }

    private void paintRim(Graphics2D g2, double cx, double cy, double radius) {
        Stroke old = g2.getStroke();
        g2.setStroke(new BasicStroke(2.2f));
        g2.setColor(withAlpha(palette.sweep, 70));
        g2.draw(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(withAlpha(palette.text, 26));
        g2.draw(new Ellipse2D.Double(cx - radius + 3, cy - radius + 3, radius * 2 - 6, radius * 2 - 6));

        // Glasglanz oben links
        Shape oldClip = g2.getClip();
        g2.clip(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));
        Paint shine = new RadialGradientPaint(
                new Point2D.Double(cx - radius * 0.42, cy - radius * 0.55), (float) (radius * 0.9),
                new float[]{0f, 1f},
                new Color[]{withAlpha(Color.WHITE, 22), withAlpha(Color.WHITE, 0)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE);
        g2.setPaint(shine);
        g2.fill(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));
        g2.setClip(oldClip);
        g2.setStroke(old);
    }

    private void paintReadout(Graphics2D g2, double cx, double cy, double radius) {
        g2.setFont(getFont().deriveFont(Font.BOLD, 11f));
        g2.setColor(withAlpha(palette.text, 200));
        g2.drawString(title, 10, 18);

        g2.setFont(getFont().deriveFont(Font.PLAIN, 10f));
        g2.setColor(withAlpha(palette.textMuted, 220));
        double range = model != null ? model.getRangeMeters() : 0;
        g2.drawString(String.format("RNG %.0f m", range), 10, 32);
        g2.drawString(String.format("BRG %03.0f", sweepAngleDeg), 10, 45);
        int contacts = model == null ? 0 : model.getContactCount();
        g2.drawString("CTC " + contacts, 10, 58);
    }

    private void paintDetailCard(Graphics2D g2, FSonarContact c, float progress) {
        g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        FontMetrics fm = g2.getFontMetrics();

        List<String> lines = new ArrayList<String>();
        lines.add(c.getType().displayName);
        lines.addAll(c.getDetails());
        if (c.getDetails().isEmpty()) {
            lines.add(String.format("Peilung %03.0f Grad", c.getBearingDeg()));
            double rng = model != null ? model.getRangeMeters() : 1;
            lines.add(String.format("Entfernung %.0f m", c.getRange() * rng));
            lines.add(String.format("Tiefe %.0f m", c.getDepthMeters()));
        }

        int textW = fm.stringWidth(c.getLabel()) + 20;
        for (int i = 0; i < lines.size(); i++) {
            textW = Math.max(textW, fm.stringWidth(lines.get(i)) + 20);
        }
        int cardW = Math.min(getWidth() - 16, Math.max(150, textW));
        int cardH = 26 + lines.size() * (fm.getHeight() + 1) + 12;

        Point2D.Double p = screenPos(c);
        double x = p.x + 16;
        double y = p.y - cardH / 2.0;
        if (x + cardW > getWidth() - 8) {
            x = p.x - 16 - cardW;
        }
        if (x < 8) {
            x = 8;
        }
        if (y < 8) {
            y = 8;
        }
        if (y + cardH > getHeight() - 8) {
            y = getHeight() - 8 - cardH;
        }

        float a = Math.max(0f, Math.min(1f, progress));
        double lift = (1 - a) * 8;
        y += lift;

        Shape card = new RoundRectangle2D.Double(x, y, cardW, cardH, 14, 14);

        // Schatten
        for (int i = 5; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, (int) (12 * a)));
            g2.fill(new RoundRectangle2D.Double(x - i, y - i + 2, cardW + i * 2, cardH + i * 2, 16, 16));
        }
        // Glasfuellung
        g2.setPaint(new java.awt.GradientPaint(
                (float) x, (float) y, withAlpha(lighten(palette.background), (int) (238 * a)),
                (float) x, (float) (y + cardH), withAlpha(palette.background, (int) (245 * a))));
        g2.fill(card);
        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(withAlpha(palette.sweep, (int) (120 * a)));
        g2.draw(card);

        // Akzentstreifen
        g2.setColor(withAlpha(palette.contactSelected, (int) (220 * a)));
        g2.fill(new RoundRectangle2D.Double(x + 8, y + 10, 3, cardH - 20, 3, 3));

        g2.setFont(getFont().deriveFont(Font.BOLD, 12f));
        g2.setColor(withAlpha(palette.text, (int) (255 * a)));
        g2.drawString(c.getLabel(), (float) (x + 18), (float) (y + 22));

        g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        g2.setColor(withAlpha(palette.textMuted, (int) (240 * a)));
        float ty = (float) (y + 22 + fm.getHeight());
        for (int i = 0; i < lines.size(); i++) {
            g2.drawString(lines.get(i), (float) (x + 18), ty);
            ty += fm.getHeight() + 1;
        }
    }

    // ------------------------------------------------------------------
    // Hilfen
    // ------------------------------------------------------------------

    private static Color withAlpha(Color c, int a) {
        int alpha = a < 0 ? 0 : (a > 255 ? 255 : a);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    private static Color lighten(Color c) {
        return new Color(Math.min(255, c.getRed() + 18),
                Math.min(255, c.getGreen() + 22),
                Math.min(255, c.getBlue() + 26));
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    // ------------------------------------------------------------------
    // JavaBean-Properties
    // ------------------------------------------------------------------

    public FSonarPalette getPalette() {
        return palette;
    }

    public void setPalette(FSonarPalette palette) {
        if (palette == null) {
            return;
        }
        this.palette = palette;
        setBackground(palette.background);
        terrainDirty = true;
        repaint();
    }

    public int getSweepPeriodMs() {
        return sweepPeriodMs;
    }

    public void setSweepPeriodMs(int sweepPeriodMs) {
        this.sweepPeriodMs = Math.max(200, sweepPeriodMs);
        repaint();
    }

    public float getAfterglowSeconds() {
        return afterglowSeconds;
    }

    public void setAfterglowSeconds(float afterglowSeconds) {
        this.afterglowSeconds = Math.max(0.2f, afterglowSeconds);
        repaint();
    }

    public double getBeamWidthDeg() {
        return beamWidthDeg;
    }

    public void setBeamWidthDeg(double beamWidthDeg) {
        this.beamWidthDeg = Math.max(2, Math.min(180, beamWidthDeg));
        repaint();
    }

    public float getReliefStrength() {
        return reliefStrength;
    }

    public void setReliefStrength(float reliefStrength) {
        this.reliefStrength = Math.max(0f, Math.min(4f, reliefStrength));
        terrainDirty = true;
        repaint();
    }

    public int getMeshResolution() {
        return meshResolution;
    }

    public void setMeshResolution(int meshResolution) {
        this.meshResolution = Math.max(16, Math.min(200, meshResolution));
        terrainDirty = true;
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (animated) {
            ensureRunning();
        } else if (timer != null) {
            timer.stop();
        }
        repaint();
    }

    public boolean isShowRangeRings() {
        return showRangeRings;
    }

    public void setShowRangeRings(boolean b) {
        this.showRangeRings = b;
        repaint();
    }

    public int getRingCount() {
        return ringCount;
    }

    public void setRingCount(int ringCount) {
        this.ringCount = Math.max(1, Math.min(12, ringCount));
        repaint();
    }

    public boolean isShowBearingScale() {
        return showBearingScale;
    }

    public void setShowBearingScale(boolean b) {
        this.showBearingScale = b;
        repaint();
    }

    public boolean isShowDepthContours() {
        return showDepthContours;
    }

    public void setShowDepthContours(boolean b) {
        this.showDepthContours = b;
        terrainDirty = true;
        repaint();
    }

    public double getContourIntervalMeters() {
        return contourIntervalMeters;
    }

    public void setContourIntervalMeters(double contourIntervalMeters) {
        this.contourIntervalMeters = Math.max(1, contourIntervalMeters);
        terrainDirty = true;
        repaint();
    }

    public boolean isShowDetailCard() {
        return showDetailCard;
    }

    public void setShowDetailCard(boolean b) {
        this.showDetailCard = b;
        repaint();
    }

    public boolean isShowReadout() {
        return showReadout;
    }

    public void setShowReadout(boolean b) {
        this.showReadout = b;
        repaint();
    }

    public float getGlowStrength() {
        return glowStrength;
    }

    public void setGlowStrength(float glowStrength) {
        this.glowStrength = Math.max(0f, Math.min(2f, glowStrength));
        repaint();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title == null ? "" : title;
        repaint();
    }

    public double getSweepAngleDeg() {
        return sweepAngleDeg;
    }

    public void setSweepAngleDeg(double deg) {
        double d = deg % 360.0;
        if (d < 0) {
            d += 360.0;
        }
        this.sweepAngleDeg = d;
        repaint();
    }

    public FSonarContact getSelectedContact() {
        return selectedContact;
    }

    public void setSelectedContact(FSonarContact c) {
        if (this.selectedContact == c) {
            return;
        }
        this.selectedContact = c;
        fireContactSelected(c);
        ensureRunning();
        repaint();
    }

    /** Erzwingt einen Neuaufbau des Bathymetrie-Renderings (z. B. nach externer Datenaenderung). */
    public void refreshTerrain() {
        terrainDirty = true;
        repaint();
    }

    /** Setzt alle Sektoren auf dunkel — der naechste Sweep enthuellt den Boden erneut. */
    public void clearAfterglow() {
        Arrays.fill(sectorLevel, 0f);
        Arrays.fill(contactFlash, 0f);
        repaint();
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        boolean sizeChanged = width != getWidth() || height != getHeight();
        super.setBounds(x, y, width, height);
        if (sizeChanged) {
            terrainDirty = true;
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) {
            timer.stop();
        }
        super.removeNotify();
    }

    /** Nur-lesende Sicht auf die aktuellen Nachleucht-Pegel (Diagnose/Test). */
    public List<Float> getSectorLevels() {
        List<Float> out = new ArrayList<Float>(SECTOR_COUNT);
        for (int i = 0; i < SECTOR_COUNT; i++) {
            out.add(sectorLevel[i]);
        }
        return Collections.unmodifiableList(out);
    }
}
