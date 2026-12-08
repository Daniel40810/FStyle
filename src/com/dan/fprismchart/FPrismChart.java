package com.dan.fprismchart;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * <h2>FPrismChart — Lichtbrechungs-Prisma</h2>
 *
 * <p>Ein Phong-beleuchteter Glaskörper steht in der Bildmitte. Von links trifft ein Bündel
 * „weißen Lichts“ auf die Eintrittsfläche und wird an der Austrittsfläche in farbige Strahlen
 * aufgefächert. Jeder Strahl steht für eine Datenkategorie, seine <em>Winkelbreite</em> für
 * deren Anteil — funktional ein Pie-/Sunburst-Chart, visuell eine Dispersion.</p>
 *
 * <p>Der Glaskörper wird mit dem projekteigenen Software-Rasterizer
 * ({@link com.dan.rayphong}) gerendert und als halbtransparente Ebene komponiert; die Strahlen
 * werden in Weltkoordinaten aufgebaut, mit derselben View-/Projection-Matrix auf den Bildschirm
 * projiziert und additiv-weich mit {@link Graphics2D} gemalt. Dadurch sitzen Strahlen und
 * Prisma in einem konsistenten 3D-Raum, während die Lichtoptik die Stärken von Java2D nutzt.</p>
 *
 * <h3>Interaktion</h3>
 * <ul>
 *   <li>Ziehen mit der Maus: Orbit-Kamera (Yaw/Pitch)</li>
 *   <li>Mausrad: Zoom (Kameraabstand)</li>
 *   <li>Hover über einen Strahl: Aufhellung, Verbreiterung und Glas-Overlay mit Details</li>
 *   <li>Klick: Auswahl, meldet an {@link FPrismChartListener}</li>
 * </ul>
 *
 * <h3>Architektur</h3>
 * Daten → {@link FPrismChartModel}, feste Auswahlmengen → {@link FSpectrumPreset},
 * {@link FPrismShape}, {@link FRayLabelMode}, Aussehen-Preset → {@link FPrismChartStyler},
 * Live-Zustand (Hover, Reveal, Kamera) → diese Komponente.
 *
 * @author com.dan
 */
public class FPrismChart extends JComponent {

    private static final float FOV_Y_DEG = 42f;
    private static final float NEAR = 0.1f;
    private static final float FAR = 120f;

    private static final int ARC_SAMPLES = 14;
    private static final float MIN_PITCH = -1.30f;
    private static final float MAX_PITCH = 1.30f;

    // ------------------------------------------------------------------ Daten

    private FPrismChartModel model;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            revealProgress = 0f;
            hoverIndex = -1;
            rebuildHoverArray();
            ensureRunning();
            repaint();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            prismDirty = true;
            repaint();
        }
    };

    // -------------------------------------------------------------- Geometrie

    private FPrismShape prismShape = FPrismShape.TRIANGULAR;
    private FSpectrumPreset spectrumPreset = FSpectrumPreset.VISIBLE;
    private FRayLabelMode rayLabelMode = FRayLabelMode.LABEL_PERCENT;

    private float prismRadius = 1.15f;
    private float prismDepth = 1.60f;
    private float rayLength = 4.60f;
    private float rayInnerRadius = 0.10f;
    private float beamLength = 4.20f;
    private float beamHalfWidth = 0.13f;
    private float fanSpreadDeg = 56f;
    private float baseDeviationDeg = -14f;
    private float rayGapDeg = 1.4f;

    // ---------------------------------------------------------------- Kamera

    private float yaw = 0.42f;
    private float pitch = 0.22f;
    private float distance = 8.2f;
    private boolean autoRotate = false;
    private float autoRotateSpeed = 0.006f;

    // ----------------------------------------------------------- Erscheinung

    private boolean autoFit = true;
    private float fitMargin = 0.86f;

    private float glassAlpha = 0.88f;
    private float rayAlpha = 0.92f;
    private float ambientIntensity = 0.38f;
    private Color glassColor = new Color(0xBF, 0xE6, 0xF2);
    private boolean showIncidentBeam = true;
    private boolean showInternalBeam = true;
    private boolean showPrismWireframe = true;
    private boolean showBackdrop = true;
    private boolean showTooltip = true;

    // -------------------------------------------------------------- Animation

    private boolean animated = true;
    private float revealProgress = 0f;
    private float animationSpeed = 0.16f;
    private float[] hoverProgress = new float[0];
    private float shimmer = 0f;

    private Timer timer;

    // ------------------------------------------------------------- Interaktion

    private int hoverIndex = -1;
    private int selectedIndex = -1;
    private Point mousePoint;
    private Point dragStart;
    private final List<Ray> rays = new ArrayList<Ray>();
    private final List<FPrismChartListener> listeners = new ArrayList<FPrismChartListener>();

    // ------------------------------------------------------------ Prisma-Cache

    private BufferedImage prismImage;
    private boolean prismDirty = true;
    private int cachedWidth = -1;
    private int cachedHeight = -1;
    private float cachedDistance = Float.NaN;
    private Vec3 cachedTarget;

    // =====================================================================

    public FPrismChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(720, 420));
        setModel(DefaultFPrismChartModel.sample());

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart = e.getPoint();
                requestFocusInWindow();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragStart = null;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    int hit = rayAt(e.getPoint());
                    setSelectedIndex(hit == selectedIndex ? -1 : hit);
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragStart == null) {
                    return;
                }
                int dx = e.getX() - dragStart.x;
                int dy = e.getY() - dragStart.y;
                dragStart = e.getPoint();
                yaw += dx * 0.0085f;
                pitch = clamp(pitch + dy * 0.0070f, MIN_PITCH, MAX_PITCH);
                prismDirty = true;
                mousePoint = e.getPoint();
                repaint();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mousePoint = e.getPoint();
                updateHover(rayAt(e.getPoint()));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mousePoint = null;
                updateHover(-1);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                setDistance(distance + e.getWheelRotation() * 0.45f);
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                prismDirty = true;
            }
        });
    }

    // ============================================================ Lebenszyklus

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        revealProgress = animated ? 0f : 1f;
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        if (timer != null) {
            timer.stop();
        }
        super.removeNotify();
    }

    // ============================================================== Animation

    private void tick() {
        boolean busy = false;

        if (revealProgress < 1f) {
            revealProgress += (1f - revealProgress) * animationSpeed;
            if (1f - revealProgress < 0.004f) {
                revealProgress = 1f;
            } else {
                busy = true;
            }
        }

        for (int i = 0; i < hoverProgress.length; i++) {
            float target = (i == hoverIndex ? 1f : 0f);
            if (i == selectedIndex) {
                target = Math.max(target, 0.72f);
            }
            float d = target - hoverProgress[i];
            if (Math.abs(d) > 0.004f) {
                hoverProgress[i] += d * 0.22f;
                busy = true;
            } else {
                hoverProgress[i] = target;
            }
        }

        if (autoRotate) {
            yaw += autoRotateSpeed;
            prismDirty = true;
            busy = true;
        }

        if (animated) {
            shimmer += 0.045f;
            if (shimmer > (float) (Math.PI * 2)) {
                shimmer -= (float) (Math.PI * 2);
            }
            busy = true;
        }

        repaint();
        if (!busy) {
            timer.stop();
        }
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) {
            timer.start();
        }
    }

    private void rebuildHoverArray() {
        int n = model == null ? 0 : model.getSegmentCount();
        if (hoverProgress.length != n) {
            hoverProgress = new float[n];
        }
    }

    // ============================================================ Bean-Getter

    public FPrismChartModel getModel() {
        return model;
    }

    public final void setModel(FPrismChartModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (this.model != null) {
            this.model.addPropertyChangeListener(modelListener);
        }
        hoverIndex = -1;
        selectedIndex = -1;
        revealProgress = animated ? 0f : 1f;
        rebuildHoverArray();
        ensureRunning();
        repaint();
    }

    public FPrismShape getPrismShape() {
        return prismShape;
    }

    public void setPrismShape(FPrismShape prismShape) {
        this.prismShape = prismShape == null ? FPrismShape.TRIANGULAR : prismShape;
        prismDirty = true;
        repaint();
    }

    public FSpectrumPreset getSpectrumPreset() {
        return spectrumPreset;
    }

    public void setSpectrumPreset(FSpectrumPreset spectrumPreset) {
        this.spectrumPreset = spectrumPreset == null ? FSpectrumPreset.VISIBLE : spectrumPreset;
        repaint();
    }

    public FRayLabelMode getRayLabelMode() {
        return rayLabelMode;
    }

    public void setRayLabelMode(FRayLabelMode rayLabelMode) {
        this.rayLabelMode = rayLabelMode == null ? FRayLabelMode.NONE : rayLabelMode;
        repaint();
    }

    public float getPrismRadius() {
        return prismRadius;
    }

    public void setPrismRadius(float prismRadius) {
        this.prismRadius = Math.max(0.2f, prismRadius);
        prismDirty = true;
        repaint();
    }

    public float getPrismDepth() {
        return prismDepth;
    }

    public void setPrismDepth(float prismDepth) {
        this.prismDepth = Math.max(0.1f, prismDepth);
        prismDirty = true;
        repaint();
    }

    public float getRayLength() {
        return rayLength;
    }

    public void setRayLength(float rayLength) {
        this.rayLength = Math.max(0.5f, rayLength);
        repaint();
    }

    public float getBeamLength() {
        return beamLength;
    }

    public void setBeamLength(float beamLength) {
        this.beamLength = Math.max(0.2f, beamLength);
        repaint();
    }

    public float getBeamHalfWidth() {
        return beamHalfWidth;
    }

    public void setBeamHalfWidth(float beamHalfWidth) {
        this.beamHalfWidth = Math.max(0.01f, beamHalfWidth);
        repaint();
    }

    public float getFanSpreadDeg() {
        return fanSpreadDeg;
    }

    public void setFanSpreadDeg(float fanSpreadDeg) {
        this.fanSpreadDeg = clamp(fanSpreadDeg, 4f, 170f);
        repaint();
    }

    public float getBaseDeviationDeg() {
        return baseDeviationDeg;
    }

    public void setBaseDeviationDeg(float baseDeviationDeg) {
        this.baseDeviationDeg = baseDeviationDeg;
        repaint();
    }

    public float getRayGapDeg() {
        return rayGapDeg;
    }

    public void setRayGapDeg(float rayGapDeg) {
        this.rayGapDeg = Math.max(0f, rayGapDeg);
        repaint();
    }

    public float getYaw() {
        return yaw;
    }

    public void setYaw(float yaw) {
        this.yaw = yaw;
        prismDirty = true;
        repaint();
    }

    public float getPitch() {
        return pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = clamp(pitch, MIN_PITCH, MAX_PITCH);
        prismDirty = true;
        repaint();
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = clamp(distance, 3.0f, 26f);
        prismDirty = true;
        repaint();
    }

    public boolean isAutoFit() {
        return autoFit;
    }

    public void setAutoFit(boolean autoFit) {
        this.autoFit = autoFit;
        prismDirty = true;
        repaint();
    }

    public float getFitMargin() {
        return fitMargin;
    }

    public void setFitMargin(float fitMargin) {
        this.fitMargin = clamp(fitMargin, 0.4f, 1f);
        prismDirty = true;
        repaint();
    }

    public boolean isAutoRotate() {
        return autoRotate;
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        if (autoRotate) {
            ensureRunning();
        }
        repaint();
    }

    public float getAutoRotateSpeed() {
        return autoRotateSpeed;
    }

    public void setAutoRotateSpeed(float autoRotateSpeed) {
        this.autoRotateSpeed = autoRotateSpeed;
    }

    public float getGlassAlpha() {
        return glassAlpha;
    }

    public void setGlassAlpha(float glassAlpha) {
        this.glassAlpha = clamp(glassAlpha, 0.05f, 1f);
        repaint();
    }

    public float getRayAlpha() {
        return rayAlpha;
    }

    public void setRayAlpha(float rayAlpha) {
        this.rayAlpha = clamp(rayAlpha, 0.05f, 1f);
        repaint();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float ambientIntensity) {
        this.ambientIntensity = clamp(ambientIntensity, 0f, 1f);
        prismDirty = true;
        repaint();
    }

    public Color getGlassColor() {
        return glassColor;
    }

    public void setGlassColor(Color glassColor) {
        this.glassColor = glassColor == null ? new Color(0x9F, 0xD8, 0xE6) : glassColor;
        prismDirty = true;
        repaint();
    }

    public boolean isShowIncidentBeam() {
        return showIncidentBeam;
    }

    public void setShowIncidentBeam(boolean showIncidentBeam) {
        this.showIncidentBeam = showIncidentBeam;
        repaint();
    }

    public boolean isShowInternalBeam() {
        return showInternalBeam;
    }

    public void setShowInternalBeam(boolean showInternalBeam) {
        this.showInternalBeam = showInternalBeam;
        repaint();
    }

    public boolean isShowPrismWireframe() {
        return showPrismWireframe;
    }

    public void setShowPrismWireframe(boolean showPrismWireframe) {
        this.showPrismWireframe = showPrismWireframe;
        repaint();
    }

    public boolean isShowBackdrop() {
        return showBackdrop;
    }

    public void setShowBackdrop(boolean showBackdrop) {
        this.showBackdrop = showBackdrop;
        repaint();
    }

    public boolean isShowTooltip() {
        return showTooltip;
    }

    public void setShowTooltip(boolean showTooltip) {
        this.showTooltip = showTooltip;
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            revealProgress = 1f;
        } else {
            ensureRunning();
        }
        repaint();
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int index) {
        int n = model == null ? 0 : model.getSegmentCount();
        int next = (index >= 0 && index < n) ? index : -1;
        if (next == selectedIndex) {
            return;
        }
        selectedIndex = next;
        fireRaySelected(next);
        ensureRunning();
        repaint();
    }

    public int getHoveredIndex() {
        return hoverIndex;
    }

    /** Startet die Reveal-Animation der Strahlen erneut. */
    public void replayReveal() {
        revealProgress = 0f;
        ensureRunning();
        repaint();
    }

    // ============================================================= Listener

    public void addFPrismChartListener(FPrismChartListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeFPrismChartListener(FPrismChartListener l) {
        listeners.remove(l);
    }

    private void fireRayHovered(int index) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).rayHovered(this, index);
        }
    }

    private void fireRaySelected(int index) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).raySelected(this, index);
        }
    }

    private void updateHover(int index) {
        if (index != hoverIndex) {
            hoverIndex = index;
            fireRayHovered(index);
            ensureRunning();
        }
        repaint();
    }

    private int rayAt(Point p) {
        if (p == null) {
            return -1;
        }
        for (int i = rays.size() - 1; i >= 0; i--) {
            Ray r = rays.get(i);
            if (r.path != null && r.path.contains(p)) {
                return r.index;
            }
        }
        return -1;
    }

    // =============================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        FTheme theme = FTheme.getInstance();

        if (isOpaque() || showBackdrop) {
            paintBackdrop(g2, w, h, theme);
        }

        Vec3[] ring = ringPoints();
        int entryEdge = extremeEdge(ring, true);
        int exitEdge = extremeEdge(ring, false);
        Vec3 entry = edgeMidpoint(ring, entryEdge);
        Vec3 exit = edgeMidpoint(ring, exitEdge);

        List<Vec3> keyPoints = keyPoints(ring, entry, exit);
        Fit fit = fitCamera(keyPoints, w, h);
        Vec3 target = fit.target;
        float effDistance = fit.distance;

        Vec3 cameraPos = target.add(cameraDirection().scale(effDistance));
        Mat4 view = Mat4.lookAt(cameraPos, target, new Vec3(0, 1, 0));
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), (float) w / h, NEAR, FAR);

        buildRays(exit, view, projection, w, h, cameraPos);

        // Strahlen hinter dem Prisma zuerst, dann Glas, dann Strahlen davor.
        float prismDist = cameraPos.length();

        if (showIncidentBeam) {
            paintIncidentBeam(g2, entry, view, projection, w, h, cameraPos, prismDist, true);
        }
        paintRays(g2, view, projection, w, h, true);

        ensurePrismImage(w, h, view, projection, cameraPos, effDistance, target);
        if (prismImage != null) {
            Composite old = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(glassAlpha, 0f, 1f)));
            g2.drawImage(prismImage, 0, 0, null);
            g2.setComposite(old);
        }
        if (showInternalBeam) {
            paintInternalBeam(g2, entry, exit, view, projection, w, h);
        }
        if (showPrismWireframe) {
            paintPrismRim(g2, ring, view, projection, w, h, theme);
        }

        paintRays(g2, view, projection, w, h, false);
        if (showIncidentBeam) {
            paintIncidentBeam(g2, entry, view, projection, w, h, cameraPos, prismDist, false);
        }

        if (rayLabelMode != FRayLabelMode.NONE) {
            paintLabels(g2, theme);
        }
        if (showTooltip && hoverIndex >= 0) {
            paintTooltipOverlay(g2, w, h, theme);
        }

        g2.dispose();
    }

    private void paintBackdrop(Graphics2D g2, int w, int h, FTheme theme) {
        Color bg = theme.getBackground();
        Color deep = FColors.darken(bg, 0.35f);
        RadialGradientPaint rp = new RadialGradientPaint(
                new Point2D.Float(w * 0.5f, h * 0.52f),
                Math.max(w, h) * 0.75f,
                new float[]{0f, 1f},
                new Color[]{FColors.lighten(bg, 0.08f), deep});
        g2.setPaint(rp);
        g2.fillRect(0, 0, w, h);
    }

    // ------------------------------------------------------------ Strahlen

    private void buildRays(Vec3 exit, Mat4 view, Mat4 projection, int w, int h, Vec3 cameraPos) {
        rays.clear();
        if (model == null) {
            return;
        }
        int n = model.getSegmentCount();
        rebuildHoverArray();
        if (n == 0) {
            return;
        }

        double total = model.getTotal();
        if (total <= 0) {
            total = n; // gleichmäßige Aufteilung als Fallback
        }

        float spread = (float) Math.toRadians(fanSpreadDeg);
        float base = (float) Math.toRadians(baseDeviationDeg);
        float gap = (float) Math.toRadians(rayGapDeg);
        float cursor = base + spread * 0.5f; // oben beginnen, nach unten fächern

        float reveal = animated ? easeOut(revealProgress) : 1f;

        for (int i = 0; i < n; i++) {
            double value = model.getValue(i);
            double share = value <= 0 ? 0 : value / total;
            float span = (float) (spread * share);
            float a1 = cursor;
            float a0 = cursor - span;
            cursor = a0 - gap;

            Ray ray = new Ray();
            ray.index = i;
            ray.label = model.getLabel(i);
            ray.value = value;
            ray.percent = share * 100.0;
            Color explicitColor = model.getColor(i);
            ray.color = explicitColor != null ? explicitColor : spectrumPreset.colorAt(i, n);

            float hp = i < hoverProgress.length ? hoverProgress[i] : 0f;
            float grow = 1f + 0.06f * hp;
            float mid = (a0 + a1) * 0.5f;
            float halfSpan = Math.max((a1 - a0) * 0.5f, (float) Math.toRadians(0.35f)) * grow;
            ray.a0 = mid - halfSpan;
            ray.a1 = mid + halfSpan;
            ray.mid = mid;

            float outer = rayLength * (0.35f + 0.65f * reveal) * (1f + 0.05f * hp);
            ray.outer = outer;
            ray.inner = rayInnerRadius;

            ray.path = wedgePath(exit, ray.a0, ray.a1, ray.inner, outer, view, projection, w, h);
            ray.apex = project(exit.add(dir(mid).scale(ray.inner)), view, projection, w, h);
            ray.tip = project(exit.add(dir(mid).scale(outer)), view, projection, w, h);
            Vec3 centroid = exit.add(dir(mid).scale(outer * 0.5f));
            ray.camDepth = cameraPos.sub(centroid).length();
            ray.hover = hp;
            rays.add(ray);
        }

        // Fern → nah, damit Java2D-Overdraw die Tiefenordnung nachbildet.
        Collections.sort(rays, new Comparator<Ray>() {
            @Override
            public int compare(Ray a, Ray b) {
                return Float.compare(b.camDepth, a.camDepth);
            }
        });

        float prismDist = cameraPos.length();
        for (int i = 0; i < rays.size(); i++) {
            Ray r = rays.get(i);
            r.behind = r.camDepth > prismDist;
        }
    }

    private void paintRays(Graphics2D g2, Mat4 view, Mat4 projection, int w, int h, boolean behindPass) {
        for (int i = 0; i < rays.size(); i++) {
            Ray r = rays.get(i);
            if (r.behind != behindPass || r.path == null) {
                continue;
            }
            paintRay(g2, r);
        }
    }

    private void paintRay(Graphics2D g2, Ray r) {
        float hp = r.hover;
        float dim = (hoverIndex >= 0 && r.index != hoverIndex) ? 0.55f : 1f;
        float a = clamp(rayAlpha * dim * (0.85f + 0.15f * hp), 0f, 1f);

        Color core = r.color;
        Color bright = FColors.blend(core, Color.WHITE, 0.45f + 0.25f * hp);

        Point2D.Float apex = r.apex;
        Point2D.Float tip = r.tip;
        boolean gradientOk = apex != null && tip != null
                && (Math.abs(apex.x - tip.x) > 0.5f || Math.abs(apex.y - tip.y) > 0.5f);

        float shimmerBoost = animated ? (0.05f * (float) Math.sin(shimmer + r.index * 0.8f)) : 0f;
        float aa = clamp(a * (0.95f + shimmerBoost), 0f, 1f);

        // Weicher Außen-Glow: mehrfach breiter Umriss, ebenfalls zur Spitze hin ausblendend.
        float glowBase = 30f * aa * (0.55f + 0.45f * hp);
        for (int pass = 3; pass >= 1; pass--) {
            int ga = (int) (glowBase / (pass * 1.5f));
            g2.setPaint(gradientOk
                    ? new GradientPaint(apex.x, apex.y, FColors.withAlpha(core, ga),
                            tip.x, tip.y, FColors.withAlpha(core, 0))
                    : FColors.withAlpha(core, ga));
            g2.setStroke(new BasicStroke(pass * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(r.path);
        }

        // Kern: hell an der Austrittsfläche, zur Spitze hin auslaufend.
        if (gradientOk) {
            g2.setPaint(new GradientPaint(
                    apex.x, apex.y, FColors.withAlpha(bright, (int) (aa * 255)),
                    tip.x, tip.y, FColors.withAlpha(core, (int) (aa * 42))));
        } else {
            g2.setPaint(FColors.withAlpha(bright, (int) (aa * 220)));
        }
        g2.fill(r.path);

        // Heller Saum an den Strahlkanten — verläuft mit, damit die Außenkante nicht
        // als harter Bogen stehenbleibt.
        int edgeAlpha = (int) (aa * (85 + 110 * hp));
        g2.setPaint(gradientOk
                ? new GradientPaint(apex.x, apex.y, FColors.withAlpha(bright, edgeAlpha),
                        tip.x, tip.y, FColors.withAlpha(bright, 0))
                : FColors.withAlpha(bright, edgeAlpha));
        g2.setStroke(new BasicStroke(1.0f + 0.9f * hp));
        g2.draw(r.path);
    }

    private Path2D.Float wedgePath(Vec3 origin, float a0, float a1, float inner, float outer,
                                   Mat4 view, Mat4 projection, int w, int h) {
        Path2D.Float path = new Path2D.Float();
        boolean started = false;

        for (int i = 0; i <= ARC_SAMPLES; i++) {
            float t = i / (float) ARC_SAMPLES;
            float a = a0 + (a1 - a0) * t;
            Point2D.Float p = project(origin.add(dir(a).scale(outer)), view, projection, w, h);
            if (p == null) {
                continue;
            }
            if (!started) {
                path.moveTo(p.x, p.y);
                started = true;
            } else {
                path.lineTo(p.x, p.y);
            }
        }
        for (int i = ARC_SAMPLES; i >= 0; i--) {
            float t = i / (float) ARC_SAMPLES;
            float a = a0 + (a1 - a0) * t;
            Point2D.Float p = project(origin.add(dir(a).scale(inner)), view, projection, w, h);
            if (p == null) {
                continue;
            }
            if (!started) {
                path.moveTo(p.x, p.y);
                started = true;
            } else {
                path.lineTo(p.x, p.y);
            }
        }
        if (!started) {
            return null;
        }
        path.closePath();
        return path;
    }

    // ------------------------------------------------------- Einfallsstrahl

    private void paintIncidentBeam(Graphics2D g2, Vec3 entry, Mat4 view, Mat4 projection,
                                   int w, int h, Vec3 cameraPos, float prismDist, boolean behindPass) {
        Vec3 start = new Vec3(entry.x - beamLength, entry.y, entry.z);
        Vec3 centroid = new Vec3((start.x + entry.x) * 0.5f, entry.y, entry.z);
        boolean behind = cameraPos.sub(centroid).length() > prismDist;
        if (behind != behindPass) {
            return;
        }

        float hw = beamHalfWidth;
        float reveal = animated ? easeOut(Math.min(1f, revealProgress * 1.6f)) : 1f;
        Vec3 s = new Vec3(entry.x - beamLength * reveal, entry.y, entry.z);

        Point2D.Float p0 = project(new Vec3(s.x, s.y + hw, s.z), view, projection, w, h);
        Point2D.Float p1 = project(new Vec3(entry.x, entry.y + hw * 0.6f, entry.z), view, projection, w, h);
        Point2D.Float p2 = project(new Vec3(entry.x, entry.y - hw * 0.6f, entry.z), view, projection, w, h);
        Point2D.Float p3 = project(new Vec3(s.x, s.y - hw, s.z), view, projection, w, h);
        if (p0 == null || p1 == null || p2 == null || p3 == null) {
            return;
        }

        Path2D.Float beam = new Path2D.Float();
        beam.moveTo(p0.x, p0.y);
        beam.lineTo(p1.x, p1.y);
        beam.lineTo(p2.x, p2.y);
        beam.lineTo(p3.x, p3.y);
        beam.closePath();

        float pulse = animated ? (0.90f + 0.10f * (float) Math.sin(shimmer * 0.8f)) : 1f;
        Color white = new Color(0xEA, 0xF7, 0xFF);

        for (int pass = 3; pass >= 1; pass--) {
            g2.setColor(FColors.withAlpha(white, (int) (16 * pulse / pass)));
            g2.setStroke(new BasicStroke(pass * 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(beam);
        }

        Point2D.Float from = new Point2D.Float((p0.x + p3.x) * 0.5f, (p0.y + p3.y) * 0.5f);
        Point2D.Float to = new Point2D.Float((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f);
        if (Math.abs(from.x - to.x) > 0.5f || Math.abs(from.y - to.y) > 0.5f) {
            g2.setPaint(new GradientPaint(
                    from.x, from.y, FColors.withAlpha(white, (int) (110 * pulse)),
                    to.x, to.y, FColors.withAlpha(Color.WHITE, (int) (235 * pulse))));
        } else {
            g2.setPaint(FColors.withAlpha(white, (int) (200 * pulse)));
        }
        g2.fill(beam);

        // Auftreffpunkt-Glanz
        Point2D.Float hit = project(entry, view, projection, w, h);
        if (hit != null) {
            float rr = 16f * pulse;
            g2.setPaint(new RadialGradientPaint(hit, rr,
                    new float[]{0f, 1f},
                    new Color[]{FColors.withAlpha(Color.WHITE, 180), FColors.withAlpha(white, 0)}));
            g2.fill(new java.awt.geom.Ellipse2D.Float(hit.x - rr, hit.y - rr, rr * 2, rr * 2));
        }
    }

    private void paintInternalBeam(Graphics2D g2, Vec3 entry, Vec3 exit,
                                   Mat4 view, Mat4 projection, int w, int h) {
        Point2D.Float a = project(entry, view, projection, w, h);
        Point2D.Float b = project(exit, view, projection, w, h);
        if (a == null || b == null) {
            return;
        }
        g2.setStroke(new BasicStroke(5.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(new Color(0xDF, 0xF2, 0xFF), 34));
        g2.draw(new java.awt.geom.Line2D.Float(a.x, a.y, b.x, b.y));
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(Color.WHITE, 120));
        g2.draw(new java.awt.geom.Line2D.Float(a.x, a.y, b.x, b.y));
    }

    // ------------------------------------------------------------ Glaskörper

    private void ensurePrismImage(int w, int h, Mat4 view, Mat4 projection, Vec3 cameraPos,
                                  float effDistance, Vec3 target) {
        boolean sameCamera = !Float.isNaN(cachedDistance)
                && Math.abs(cachedDistance - effDistance) < 1e-4f
                && cachedTarget != null
                && cachedTarget.sub(target).length() < 1e-4f;
        if (!prismDirty && prismImage != null && cachedWidth == w && cachedHeight == h && sameCamera) {
            return;
        }
        renderPrism(w, h, view, projection, cameraPos);
        cachedWidth = w;
        cachedHeight = h;
        cachedDistance = effDistance;
        cachedTarget = target;
        prismDirty = false;
    }

    private void renderPrism(int w, int h, Mat4 view, Mat4 projection, Vec3 cameraPos) {
        FTheme theme = FTheme.getInstance();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        float[] zBuffer = new float[w * h];
        Rasterizer.clearZBuffer(zBuffer);

        List<PointLight> lights = new ArrayList<PointLight>();
        lights.add(new PointLight(new Vec3(-2.4f, 2.0f, 2.4f), Color.WHITE, 3.6f));
        lights.add(new PointLight(new Vec3(2.6f, 2.4f, -1.8f), theme.getPrimary(), 2.6f));
        lights.add(new PointLight(new Vec3(0.3f, -2.4f, 2.0f), theme.getAccent(), 1.8f));
        lights.add(new PointLight(new Vec3(0f, 0.4f, -3.0f), new Color(0xDD, 0xF3, 0xFF), 2.2f));

        PhongMaterial material = PhongMaterial.glossy(glassColor);
        PhongShader shader = new PhongShader(material, cameraPos, lights, Color.WHITE, ambientIntensity);

        Mesh mesh = buildPrismMesh(prismShape.getSides(), prismRadius, prismDepth * 0.5f);
        Rasterizer.render(mesh, Mat4.identity(), view, projection, img, zBuffer, shader);

        prismImage = img;
    }

    private void paintPrismRim(Graphics2D g2, Vec3[] ring, Mat4 view, Mat4 projection,
                               int w, int h, FTheme theme) {
        float d = prismDepth * 0.5f;
        int n = ring.length;
        Point2D.Float[] front = new Point2D.Float[n];
        Point2D.Float[] back = new Point2D.Float[n];
        for (int i = 0; i < n; i++) {
            front[i] = project(new Vec3(ring[i].x, ring[i].y, d), view, projection, w, h);
            back[i] = project(new Vec3(ring[i].x, ring[i].y, -d), view, projection, w, h);
        }

        Color rim = FColors.withAlpha(theme.getGlassRim(), 150);
        Color rimSoft = FColors.withAlpha(theme.getGlassHighlight(), 70);

        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            if (front[i] != null && front[j] != null) {
                g2.setColor(rim);
                g2.draw(new java.awt.geom.Line2D.Float(front[i].x, front[i].y, front[j].x, front[j].y));
            }
            if (back[i] != null && back[j] != null) {
                g2.setColor(rimSoft);
                g2.draw(new java.awt.geom.Line2D.Float(back[i].x, back[i].y, back[j].x, back[j].y));
            }
            if (front[i] != null && back[i] != null) {
                g2.setColor(rimSoft);
                g2.draw(new java.awt.geom.Line2D.Float(front[i].x, front[i].y, back[i].x, back[i].y));
            }
        }
    }

    // --------------------------------------------------------------- Labels

    private void paintLabels(Graphics2D g2, FTheme theme) {
        Font font = theme.getFont(FFontRole.CAPTION);
        if (font != null) {
            g2.setFont(font);
        }
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < rays.size(); i++) {
            Ray r = rays.get(i);
            if (r.tip == null || r.apex == null) {
                continue;
            }
            String text = labelText(r);
            if (text == null || text.isEmpty()) {
                continue;
            }
            float dim = (hoverIndex >= 0 && r.index != hoverIndex) ? 0.45f : 1f;
            int alpha = (int) (215 * dim);

            float dx = r.tip.x - r.apex.x;
            float dy = r.tip.y - r.apex.y;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len < 1e-3f) {
                continue;
            }
            float ox = r.tip.x + dx / len * 10f;
            float oy = r.tip.y + dy / len * 10f;

            int tw = fm.stringWidth(text);
            float tx = dx >= 0 ? ox : ox - tw;
            float ty = oy + fm.getAscent() * 0.35f;

            g2.setColor(FColors.withAlpha(Color.BLACK, (int) (110 * dim)));
            g2.drawString(text, tx + 1f, ty + 1f);
            g2.setColor(FColors.withAlpha(FColors.blend(r.color, theme.getText(), 0.25f), alpha));
            g2.drawString(text, tx, ty);
        }
    }

    private String labelText(Ray r) {
        switch (rayLabelMode) {
            case LABEL:
                return r.label;
            case VALUE:
                return formatValue(r.value);
            case LABEL_VALUE:
                return r.label + "  " + formatValue(r.value);
            case LABEL_PERCENT:
                return r.label + "  " + formatPercent(r.percent);
            case NONE:
            default:
                return null;
        }
    }

    // ------------------------------------------------------- Hover-Overlay

    private void paintTooltipOverlay(Graphics2D g2, int w, int h, FTheme theme) {
        Ray hovered = null;
        for (int i = 0; i < rays.size(); i++) {
            if (rays.get(i).index == hoverIndex) {
                hovered = rays.get(i);
                break;
            }
        }
        if (hovered == null || mousePoint == null) {
            return;
        }

        Font titleFont = theme.getFont(FFontRole.LABEL);
        Font bodyFont = theme.getFont(FFontRole.CAPTION);
        if (titleFont == null) {
            titleFont = getFont();
        }
        if (bodyFont == null) {
            bodyFont = titleFont;
        }

        String title = hovered.label;
        String line1 = "Wert     " + formatValue(hovered.value);
        String line2 = "Anteil   " + formatPercent(hovered.percent);
        String line3 = "Ablenkung " + String.format("%.1f°", Math.toDegrees(-hovered.mid));

        FontMetrics fmT = g2.getFontMetrics(titleFont);
        FontMetrics fmB = g2.getFontMetrics(bodyFont);

        int padX = 14;
        int padY = 11;
        int lineGap = 4;
        int textW = Math.max(fmT.stringWidth(title),
                Math.max(fmB.stringWidth(line1), Math.max(fmB.stringWidth(line2), fmB.stringWidth(line3))));
        int boxW = textW + padX * 2 + 10;
        int boxH = padY * 2 + fmT.getHeight() + lineGap + fmB.getHeight() * 3 + lineGap * 2;

        int bx = mousePoint.x + 18;
        int by = mousePoint.y + 16;
        if (bx + boxW > w - 6) {
            bx = mousePoint.x - boxW - 18;
        }
        if (by + boxH > h - 6) {
            by = h - boxH - 6;
        }
        if (bx < 6) {
            bx = 6;
        }
        if (by < 6) {
            by = 6;
        }

        RoundRectangle2D.Float box = new RoundRectangle2D.Float(bx, by, boxW, boxH, 14, 14);

        // Schatten
        g2.setColor(FColors.withAlpha(theme.getShadow(), 90));
        g2.fill(new RoundRectangle2D.Float(bx + 3, by + 4, boxW, boxH, 14, 14));

        // Glasfüllung
        g2.setPaint(new GradientPaint(bx, by, FColors.withAlpha(FColors.lighten(theme.getSurface(), 0.10f), 240),
                bx, by + boxH, FColors.withAlpha(FColors.darken(theme.getSurface(), 0.18f), 245)));
        g2.fill(box);

        // Rim + Akzentkante in Strahlfarbe
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(FColors.withAlpha(theme.getGlassRim(), 170));
        g2.draw(box);
        g2.setColor(hovered.color);
        g2.fill(new RoundRectangle2D.Float(bx + 5, by + 8, 3.5f, boxH - 16, 3, 3));

        // Shine
        g2.setPaint(new GradientPaint(bx, by, FColors.withAlpha(theme.getGlassHighlight(), 70),
                bx, by + boxH * 0.45f, FColors.withAlpha(theme.getGlassHighlight(), 0)));
        g2.fill(new RoundRectangle2D.Float(bx + 1, by + 1, boxW - 2, boxH * 0.45f, 13, 13));

        int tx = bx + padX + 8;
        int ty = by + padY + fmT.getAscent();
        g2.setFont(titleFont);
        g2.setColor(theme.getText());
        g2.drawString(title, tx, ty);

        g2.setFont(bodyFont);
        g2.setColor(theme.getTextMuted());
        ty += lineGap + fmB.getHeight();
        g2.drawString(line1, tx, ty);
        ty += lineGap + fmB.getHeight();
        g2.drawString(line2, tx, ty);
        ty += lineGap + fmB.getHeight();
        g2.drawString(line3, tx, ty);
    }

    // ============================================================= Geometrie

    /** Einheitsvektor vom Blickziel zur Kamera (Orbit-Richtung). */
    private Vec3 cameraDirection() {
        float cy = (float) Math.cos(pitch);
        return new Vec3(
                cy * (float) Math.sin(yaw),
                (float) Math.sin(pitch),
                cy * (float) Math.cos(yaw));
    }

    /**
     * Charakteristische Punkte der gesamten Szene: Einfallsstrahl, Glaskörper und die
     * äußeren Enden des vollständig ausgefahrenen Fächers. Basis für Blickziel und Auto-Fit.
     */
    private List<Vec3> keyPoints(Vec3[] ring, Vec3 entry, Vec3 exit) {
        List<Vec3> pts = new ArrayList<Vec3>();
        float d = prismDepth * 0.5f;
        for (int i = 0; i < ring.length; i++) {
            pts.add(new Vec3(ring[i].x, ring[i].y, d));
            pts.add(new Vec3(ring[i].x, ring[i].y, -d));
        }
        if (showIncidentBeam) {
            pts.add(new Vec3(entry.x - beamLength, entry.y + beamHalfWidth, entry.z));
            pts.add(new Vec3(entry.x - beamLength, entry.y - beamHalfWidth, entry.z));
        }
        float spread = (float) Math.toRadians(fanSpreadDeg);
        float base = (float) Math.toRadians(baseDeviationDeg);
        // Beschriftungen ragen über die Strahlspitze hinaus — Reserve einplanen.
        float reach = rayLength * (rayLabelMode == FRayLabelMode.NONE ? 1.04f : 1.16f);
        for (int i = 0; i <= 12; i++) {
            float a = base - spread * 0.5f + spread * (i / 12f);
            pts.add(exit.add(dir(a).scale(reach)));
        }
        return pts;
    }

    /** Mittelpunkt der Szenen-Bounding-Box in der XY-Ebene — Blickziel der Orbit-Kamera. */
    private static Vec3 sceneTarget(List<Vec3> pts) {
        if (pts.isEmpty()) {
            return Vec3.ZERO;
        }
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < pts.size(); i++) {
            Vec3 p = pts.get(i);
            minX = Math.min(minX, p.x);
            maxX = Math.max(maxX, p.x);
            minY = Math.min(minY, p.y);
            maxY = Math.max(maxY, p.y);
        }
        return new Vec3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, 0f);
    }

    /**
     * Passt Kameraabstand <em>und</em> Blickziel iterativ so an, dass die gesamte Szene
     * zentriert und mit {@code fitMargin} Rand in die Komponente passt.
     *
     * <p>Pro Iteration wird die projizierte Bounding-Box der charakteristischen Szenenpunkte
     * bestimmt: ihre Größe skaliert den Abstand, ihr Versatz zur Bildmitte verschiebt das
     * Blickziel entlang der Kamera-Rechts-/Hoch-Achse. Das ist nötig, weil unter perspektivischer
     * Projektion der Weltmittelpunkt der Szene <em>nicht</em> auf die Bildmitte fällt.</p>
     *
     * <p>Bei {@code autoFit == false} wird nur {@link #getDistance()} und der Weltmittelpunkt
     * verwendet.</p>
     */
    private Fit fitCamera(List<Vec3> pts, int w, int h) {
        Fit fit = new Fit();
        fit.target = sceneTarget(pts);
        fit.distance = distance;
        if (!autoFit || pts.isEmpty()) {
            return fit;
        }

        Vec3 dirUnit = cameraDirection();
        Vec3 worldUp = new Vec3(0, 1, 0);
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), (float) w / h, NEAR, FAR);
        float tanHalfFov = (float) Math.tan(Math.toRadians(FOV_Y_DEG) * 0.5);

        // Kamera-Basis: forward zeigt vom Auge zum Ziel, right/up spannen die Bildebene auf.
        Vec3 forward = dirUnit.negate();
        Vec3 right = forward.cross(worldUp);
        if (right.length() < 1e-4f) {
            right = new Vec3(1, 0, 0);
        }
        right = right.normalize();
        Vec3 up = right.cross(forward).normalize();

        for (int iter = 0; iter < 6; iter++) {
            Mat4 view = Mat4.lookAt(fit.target.add(dirUnit.scale(fit.distance)), fit.target, worldUp);
            float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
            float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            int seen = 0;
            for (int i = 0; i < pts.size(); i++) {
                Point2D.Float p = project(pts.get(i), view, projection, w, h);
                if (p == null) {
                    continue;
                }
                seen++;
                minX = Math.min(minX, p.x);
                maxX = Math.max(maxX, p.x);
                minY = Math.min(minY, p.y);
                maxY = Math.max(maxY, p.y);
            }
            if (seen < 2) {
                break;
            }

            // Weltweite Ausdehnung eines Pixels auf Höhe des Blickziels
            float worldPerPixel = (2f * fit.distance * tanHalfFov) / h;
            float dx = (minX + maxX) * 0.5f - w * 0.5f;
            float dy = (minY + maxY) * 0.5f - h * 0.5f;
            fit.target = fit.target
                    .add(right.scale(dx * worldPerPixel))
                    .add(up.scale(-dy * worldPerPixel));

            float needX = (maxX - minX) / (w * fitMargin);
            float needY = (maxY - minY) / (h * fitMargin);
            float s = Math.max(needX, needY);
            boolean centered = Math.abs(dx) < 1.5f && Math.abs(dy) < 1.5f;
            if (centered && (s <= 1e-4f || Math.abs(s - 1f) < 0.01f)) {
                break;
            }
            if (s > 1e-4f) {
                fit.distance = clamp(fit.distance * s, 1.5f, 250f);
            }
        }
        return fit;
    }

    /** Ergebnis der Kamera-Einpassung: Blickziel und effektiver Abstand. */
    private static final class Fit {
        Vec3 target = Vec3.ZERO;
        float distance;
    }

    /** Ecken des Prismenquerschnitts in der XY-Ebene (CCW, erste Ecke oben). */
    private Vec3[] ringPoints() {
        int n = prismShape.getSides();
        Vec3[] ring = new Vec3[n];
        float start = (float) (Math.PI / 2.0);
        for (int i = 0; i < n; i++) {
            float a = start + (float) (2.0 * Math.PI * i / n);
            ring[i] = new Vec3(prismRadius * (float) Math.cos(a), prismRadius * (float) Math.sin(a), 0f);
        }
        return ring;
    }

    /**
     * Index der Kante, deren Außennormale am weitesten nach {@code -X} (Eintritt) bzw.
     * {@code +X} (Austritt) zeigt.
     */
    private static int extremeEdge(Vec3[] ring, boolean towardsMinusX) {
        int n = ring.length;
        int best = 0;
        float bestScore = -Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            Vec3 a = ring[i];
            Vec3 b = ring[(i + 1) % n];
            float dx = b.x - a.x;
            float dy = b.y - a.y;
            float nx = dy;          // Außennormale bei CCW-Umlauf
            float score = towardsMinusX ? -nx : nx;
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    private static Vec3 edgeMidpoint(Vec3[] ring, int edge) {
        Vec3 a = ring[edge];
        Vec3 b = ring[(edge + 1) % ring.length];
        return new Vec3((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f, 0f);
    }

    private static Vec3 dir(float angleRad) {
        return new Vec3((float) Math.cos(angleRad), (float) Math.sin(angleRad), 0f);
    }

    /** Weltpunkt → Bildschirmkoordinate; {@code null}, wenn hinter der Kamera. */
    private static Point2D.Float project(Vec3 world, Mat4 view, Mat4 projection, int w, int h) {
        Vec3 viewPos = view.transform(world, 1f).toVec3PerspectiveDivide();
        Vec4 clip = projection.transform(viewPos, 1f);
        if (clip.w <= 1e-4f) {
            return null;
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        return new Point2D.Float(
                (ndc.x * 0.5f + 0.5f) * w,
                (1f - (ndc.y * 0.5f + 0.5f)) * h);
    }

    /**
     * Baut ein n-seitiges Prisma mit flachen Facettennormalen (jede Fläche eigene Vertices),
     * Achse entlang {@code Z}, Querschnitt in der {@code XY}-Ebene.
     */
    static Mesh buildPrismMesh(int sides, float radius, float halfDepth) {
        int n = Math.max(3, sides);
        float start = (float) (Math.PI / 2.0);
        Vec3[] ring = new Vec3[n];
        for (int i = 0; i < n; i++) {
            float a = start + (float) (2.0 * Math.PI * i / n);
            ring[i] = new Vec3(radius * (float) Math.cos(a), radius * (float) Math.sin(a), 0f);
        }

        List<Vec3> pos = new ArrayList<Vec3>();
        List<Vec3> nrm = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> idx = new ArrayList<Integer>();

        // Deckel vorne (z = +halfDepth), Normale +Z, CCW von +Z aus gesehen
        Vec3 front = new Vec3(0, 0, 1);
        for (int i = 1; i < n - 1; i++) {
            addTriangle(pos, nrm, uvs, idx,
                    withZ(ring[0], halfDepth), withZ(ring[i], halfDepth), withZ(ring[i + 1], halfDepth),
                    front, front, front);
        }
        // Deckel hinten (z = -halfDepth), Normale -Z, umgekehrte Wicklung
        Vec3 back = new Vec3(0, 0, -1);
        for (int i = 1; i < n - 1; i++) {
            addTriangle(pos, nrm, uvs, idx,
                    withZ(ring[0], -halfDepth), withZ(ring[i + 1], -halfDepth), withZ(ring[i], -halfDepth),
                    back, back, back);
        }
        // Mantelflächen
        for (int i = 0; i < n; i++) {
            Vec3 p0 = ring[i];
            Vec3 p1 = ring[(i + 1) % n];
            float dx = p1.x - p0.x;
            float dy = p1.y - p0.y;
            Vec3 outward = new Vec3(dy, -dx, 0f).normalize();

            Vec3 a = withZ(p0, halfDepth);
            Vec3 b = withZ(p1, halfDepth);
            Vec3 c = withZ(p1, -halfDepth);
            Vec3 d = withZ(p0, -halfDepth);

            addTriangle(pos, nrm, uvs, idx, a, c, b, outward, outward, outward);
            addTriangle(pos, nrm, uvs, idx, a, d, c, outward, outward, outward);
        }

        Vec3[] posArr = pos.toArray(new Vec3[pos.size()]);
        Vec3[] nrmArr = nrm.toArray(new Vec3[nrm.size()]);
        Vec2[] uvArr = uvs.toArray(new Vec2[uvs.size()]);
        int[] idxArr = new int[idx.size()];
        for (int i = 0; i < idx.size(); i++) {
            idxArr[i] = idx.get(i).intValue();
        }
        return new Mesh(posArr, nrmArr, uvArr, idxArr);
    }

    private static Vec3 withZ(Vec3 p, float z) {
        return new Vec3(p.x, p.y, z);
    }

    private static void addTriangle(List<Vec3> pos, List<Vec3> nrm, List<Vec2> uvs, List<Integer> idx,
                                    Vec3 a, Vec3 b, Vec3 c, Vec3 na, Vec3 nb, Vec3 nc) {
        int base = pos.size();
        pos.add(a);
        pos.add(b);
        pos.add(c);
        nrm.add(na);
        nrm.add(nb);
        nrm.add(nc);
        uvs.add(new Vec2(0f, 0f));
        uvs.add(new Vec2(1f, 0f));
        uvs.add(new Vec2(0f, 1f));
        idx.add(Integer.valueOf(base));
        idx.add(Integer.valueOf(base + 1));
        idx.add(Integer.valueOf(base + 2));
    }

    // ================================================================ Helfer

    /**
     * Erzwingt einen vollständigen Renderdurchlauf auf ein Offscreen-Bild — für
     * Headless-Smoke-Tests und Vorschau-Rendering ohne sichtbares Fenster.
     */
    public BufferedImage renderToImage(int w, int h) {
        int width = Math.max(1, w);
        int height = Math.max(1, h);
        setSize(width, height);
        prismDirty = true;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        paintComponent(g);
        g.dispose();
        return img;
    }

    private static String formatValue(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-6) {
            return String.valueOf((long) Math.rint(v));
        }
        return String.format("%.2f", v);
    }

    private static String formatPercent(double p) {
        return String.format("%.1f %%", p);
    }

    private static float easeOut(float t) {
        float x = clamp(t, 0f, 1f);
        return 1f - (float) Math.pow(1f - x, 3);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(720, 420);
    }

    // ------------------------------------------------------------ Datenklasse

    /** Interner Zustand eines gebrochenen Strahls für einen Frame. */
    private static final class Ray {
        int index;
        String label;
        double value;
        double percent;
        Color color;
        float a0;
        float a1;
        float mid;
        float inner;
        float outer;
        float camDepth;
        float hover;
        boolean behind;
        Path2D.Float path;
        Point2D.Float apex;
        Point2D.Float tip;
    }
}
