package com.dan.fseachart;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

/**
 * Beleuchtete 3D-Seekarte mit Tiefenschichtung. Rendert ein Höhenraster
 * ({@link FSeaChartModel}) über den Software-Rasterizer aus {@code com.dan.rayphong} als
 * Phong-beleuchtetes Relief: Landmassen erheben sich, Wassertiefen senken sich, das
 * Streiflicht einer tiefstehenden Sonne betont Steilküsten und Fahrrinnen. Über dem
 * Meeresboden liegt eine halbtransparente Wasserebene, durch die der Boden tiefenabhängig
 * gedämpft sichtbar bleibt. Datenpunkte ({@link FSeaMarker}) sitzen als Pins auf dem Relief.
 * <p>
 * Bedienung: Ziehen orbitiert die Kamera, Mausrad zoomt. Aussehen und Sonnenstand steuert
 * ein {@link FSeaChartStyler}. Public no-arg Konstruktor + JavaBean-Properties → palette- und
 * GUI-Builder-tauglich.
 *
 * @author com.dan
 */
public class FSeaChart3D extends JComponent {

    private static final float NEAR = 0.05f;
    private static final float FAR = 200f;
    private static final float FOV_Y_DEG = 46f;

    private FSeaChartModel model;
    private FSeaChartStyler styler = FSeaChartStyler.nauticalDusk();

    private float verticalExaggeration = 1.4f;
    private boolean showWater = true;
    private boolean showMarkers = true;
    private boolean showLabels = true;
    private boolean autoRotate = false;
    private float autoRotateSpeed = 0.006f;
    private boolean animatedWater = false;

    private float yaw = 0.7f;
    private float pitch = 0.42f;
    private float distance = 15f;

    private int lastMouseX, lastMouseY;
    private boolean dragging = false;

    private float shimmerPhase = 0f;

    // Render-Caches.
    private Mesh reliefMesh;
    private boolean meshDirty = true;
    private BufferedImage frame;
    private float[] reliefZ;
    private int frameW, frameH;
    private Mat4 lastView;
    private Mat4 lastProjection;
    private Vec3 lastCameraPos;
    private volatile List<ScreenMarker> screenMarkers = new ArrayList<ScreenMarker>();

    private final Timer timer;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            if (!"markers".equals(evt.getPropertyName())) {
                meshDirty = true;
            }
            renderNow();
        }
    };

    public FSeaChart3D() {
        setOpaque(true);
        setFocusable(true);
        this.model = FSyntheticSeaData.northSeaCoast();
        this.model.addPropertyChangeListener(modelListener);

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                boolean needsRender = false;
                if (animatedWater && showWater) {
                    shimmerPhase += 0.05f;
                    needsRender = true;
                }
                if (autoRotate && !dragging) {
                    yaw += autoRotateSpeed;
                    needsRender = true;
                }
                if (needsRender) {
                    renderNow();
                } else {
                    stopIfIdle();
                }
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = true;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                requestFocusInWindow();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastMouseX;
                int dy = e.getY() - lastMouseY;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                yaw += dx * 0.008f;
                pitch = clamp(pitch + dy * 0.008f, 0.06f, 1.45f);
                renderNow();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                distance = clamp(distance * (1f + e.getWheelRotation() * 0.1f), 4f, 60f);
                renderNow();
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                renderNow();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        ensureRunning();
        renderNow();
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    private void ensureRunning() {
        if ((animatedWater || autoRotate) && isDisplayable() && !timer.isRunning()) {
            timer.start();
        }
    }

    private void stopIfIdle() {
        if (!(animatedWater || autoRotate) && timer.isRunning()) {
            timer.stop();
        }
    }

    // ---- Bean-Properties --------------------------------------------

    public FSeaChartModel getModel() {
        return model;
    }

    public void setModel(FSeaChartModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model == null");
        }
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        meshDirty = true;
        renderNow();
    }

    public FSeaChartStyler getStyler() {
        return styler;
    }

    public void setStyler(FSeaChartStyler styler) {
        this.styler = styler == null ? FSeaChartStyler.nauticalDusk() : styler;
        renderNow();
    }

    public float getVerticalExaggeration() {
        return verticalExaggeration;
    }

    public void setVerticalExaggeration(float v) {
        this.verticalExaggeration = Math.max(0.1f, v);
        meshDirty = true;
        renderNow();
    }

    public boolean isShowWater() {
        return showWater;
    }

    public void setShowWater(boolean showWater) {
        this.showWater = showWater;
        renderNow();
    }

    public boolean isShowMarkers() {
        return showMarkers;
    }

    public void setShowMarkers(boolean showMarkers) {
        this.showMarkers = showMarkers;
        repaint();
    }

    public boolean isShowLabels() {
        return showLabels;
    }

    public void setShowLabels(boolean showLabels) {
        this.showLabels = showLabels;
        repaint();
    }

    public boolean isAutoRotate() {
        return autoRotate;
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        ensureRunning();
        stopIfIdle();
    }

    public float getAutoRotateSpeed() {
        return autoRotateSpeed;
    }

    public void setAutoRotateSpeed(float v) {
        this.autoRotateSpeed = v;
    }

    public boolean isAnimatedWater() {
        return animatedWater;
    }

    public void setAnimatedWater(boolean animatedWater) {
        this.animatedWater = animatedWater;
        ensureRunning();
        stopIfIdle();
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = clamp(distance, 4f, 60f);
        renderNow();
    }

    public float getYaw() {
        return yaw;
    }

    public void setYaw(float yaw) {
        this.yaw = yaw;
        renderNow();
    }

    public float getPitch() {
        return pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = clamp(pitch, 0.06f, 1.45f);
        renderNow();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(360, 300);
    }

    // ---- Rendering ---------------------------------------------------

    /** Erzwingt einen sofortigen, synchronen Renderdurchlauf (auch headless/Tests nutzbar). */
    public void renderNow() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 1 || h <= 1) {
            Dimension pref = getPreferredSize();
            w = pref.width;
            h = pref.height;
        }

        if (meshDirty || reliefMesh == null) {
            reliefMesh = FReliefMesh.build(model, verticalExaggeration);
            meshDirty = false;
        }

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        paintBackground(img, w, h);

        float[] zBuf = new float[w * h];
        Rasterizer.clearZBuffer(zBuf);

        // Kamera orbitiert um ein Zentrum leicht über dem Meeresspiegel.
        Vec3 target = new Vec3(0f, 0.3f, 0f);
        float cy = (float) Math.cos(pitch);
        Vec3 cameraPos = new Vec3(
                cy * (float) Math.sin(yaw) * distance,
                (float) Math.sin(pitch) * distance,
                cy * (float) Math.cos(yaw) * distance).add(target);
        Mat4 view = Mat4.lookAt(cameraPos, target, new Vec3(0, 1, 0));
        float aspect = (float) w / h;
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), aspect, NEAR, FAR);

        // 1) Relief (Land + Meeresboden), voll opak.
        FSeaFloorShader floorShader = new FSeaFloorShader(styler, cameraPos, verticalExaggeration);
        Rasterizer.render(reliefMesh, Mat4.identity(), view, projection, img, zBuf, floorShader);

        // 2) Halbtransparente Wasserebene bei Y=0 in eigenen Puffer + manuelles Compositing.
        if (showWater) {
            BufferedImage waterImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            float[] waterZ = new float[w * h];
            Rasterizer.clearZBuffer(waterZ);
            Mesh waterPlane = MeshFactory.plane(model.getWorldWidth() * 1.6f, model.getWorldDepth() * 1.6f);
            FWaterShader waterShader = new FWaterShader(styler, cameraPos, shimmerPhase);
            Rasterizer.render(waterPlane, Mat4.identity(), view, projection, waterImg, waterZ, waterShader);
            compositeWater(img, zBuf, waterImg, waterZ, w, h);
        }

        this.frame = img;
        this.reliefZ = zBuf;
        this.frameW = w;
        this.frameH = h;
        this.lastView = view;
        this.lastProjection = projection;
        this.lastCameraPos = cameraPos;

        projectMarkers();
        repaint();
    }

    /** Vertikaler Himmels-/Horizontverlauf als Hintergrund. */
    private void paintBackground(BufferedImage img, int w, int h) {
        Color top = styler.getBackgroundTop();
        Color bot = styler.getBackgroundBottom();
        for (int y = 0; y < h; y++) {
            float t = h <= 1 ? 0f : y / (float) (h - 1);
            int r = (int) (top.getRed() + (bot.getRed() - top.getRed()) * t);
            int g = (int) (top.getGreen() + (bot.getGreen() - top.getGreen()) * t);
            int b = (int) (top.getBlue() + (bot.getBlue() - top.getBlue()) * t);
            int rgb = 0xFF000000 | (r << 16) | (g << 8) | b;
            for (int x = 0; x < w; x++) {
                img.setRGB(x, y, rgb);
            }
        }
    }

    /**
     * Blendet die Wasseroberfläche über das (bereits gerenderte) Relief, dort wo die
     * Wasserebene vor dem Meeresboden liegt. Die Deckkraft steckt im Alpha-Kanal des
     * Wasser-Pixels (Grundtransparenz + Glints).
     */
    private void compositeWater(BufferedImage relief, float[] reliefDepth,
                                BufferedImage water, float[] waterDepth, int w, int h) {
        for (int i = 0; i < w * h; i++) {
            float wz = waterDepth[i];
            if (wz == Float.POSITIVE_INFINITY) {
                continue; // kein Wasser an diesem Pixel
            }
            if (wz >= reliefDepth[i]) {
                continue; // Relief (Land) liegt davor → Wasser verdeckt
            }
            int x = i % w;
            int y = i / w;
            int wArgb = water.getRGB(x, y);
            float a = ((wArgb >>> 24) & 0xFF) / 255f;
            if (a <= 0f) {
                continue;
            }
            int rArgb = relief.getRGB(x, y);
            int rr = (rArgb >> 16) & 0xFF;
            int rg = (rArgb >> 8) & 0xFF;
            int rb = rArgb & 0xFF;
            int wr = (wArgb >> 16) & 0xFF;
            int wg = (wArgb >> 8) & 0xFF;
            int wb = wArgb & 0xFF;
            int or = Math.round(rr + (wr - rr) * a);
            int og = Math.round(rg + (wg - rg) * a);
            int ob = Math.round(rb + (wb - rb) * a);
            relief.setRGB(x, y, 0xFF000000 | (or << 16) | (og << 8) | ob);
        }
    }

    /** Projiziert alle Marker-Weltpositionen in Bildschirmkoordinaten (für das Overlay). */
    private void projectMarkers() {
        List<ScreenMarker> out = new ArrayList<ScreenMarker>();
        if (lastView == null || model.getMarkers().isEmpty()) {
            screenMarkers = out;
            return;
        }
        for (FSeaMarker m : model.getMarkers()) {
            float meters = FReliefMesh.sampleElevationMeters(model, m.getU(), m.getV());
            // Pin sitzt knapp über der Oberfläche (mind. auf Wasserlinie, damit Bojen sichtbar bleiben).
            float surfaceY = FReliefMesh.worldY(Math.max(meters, 0f), verticalExaggeration);
            float x = FReliefMesh.worldX(model, m.getU());
            float z = FReliefMesh.worldZ(model, m.getV());
            Vec3 worldBase = new Vec3(x, surfaceY, z);

            Vec3 viewPos = lastView.transform(worldBase, 1f).toVec3PerspectiveDivide();
            Vec4 clip = lastProjection.transform(viewPos, 1f);
            if (clip.w <= 1e-4f) {
                continue; // hinter der Kamera
            }
            Vec3 ndc = clip.toVec3PerspectiveDivide();
            float sx = (ndc.x * 0.5f + 0.5f) * frameW;
            float sy = (1f - (ndc.y * 0.5f + 0.5f)) * frameH;

            boolean occluded = false;
            int px = Math.round(sx);
            int py = Math.round(sy);
            if (reliefZ != null && px >= 0 && px < frameW && py >= 0 && py < frameH) {
                float terrainZ = reliefZ[py * frameW + px];
                occluded = ndc.z > terrainZ + 0.002f;
            }
            out.add(new ScreenMarker(sx, sy, m, occluded));
        }
        screenMarkers = out;
    }

    // ---- Painting ----------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        if (frame != null) {
            g2.drawImage(frame, 0, 0, null);
        } else {
            g2.setColor(styler.getBackgroundBottom());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        if (showMarkers) {
            List<ScreenMarker> snapshot = screenMarkers;
            for (ScreenMarker sm : snapshot) {
                paintPin(g2, sm);
            }
        }
        g2.dispose();
    }

    private void paintPin(Graphics2D g2, ScreenMarker sm) {
        int x = Math.round(sm.x);
        int yBase = Math.round(sm.y);
        int stick = 20;
        int headR = 6;
        int yHead = yBase - stick;

        Color head = sm.marker.getType().getHeadColor();
        float dim = sm.occluded ? 0.45f : 1f;

        // Stiel.
        g2.setStroke(new BasicStroke(sm.occluded ? 1.2f : 2f));
        g2.setColor(withAlpha(new Color(0x10, 0x18, 0x20), (int) (200 * dim)));
        g2.drawLine(x + 1, yBase + 1, x + 1, yHead + 1); // Schatten
        g2.setColor(withAlpha(new Color(0xE8, 0xF0, 0xF5), (int) (220 * dim)));
        g2.drawLine(x, yBase, x, yHead);

        // Glow-Halo.
        if (!sm.occluded) {
            g2.setColor(withAlpha(head, 60));
            g2.fillOval(x - headR - 4, yHead - headR - 4, (headR + 4) * 2, (headR + 4) * 2);
        }

        // Kopf.
        g2.setColor(withAlpha(head, (int) (255 * dim)));
        g2.fillOval(x - headR, yHead - headR, headR * 2, headR * 2);
        g2.setColor(withAlpha(new Color(0xFF, 0xFF, 0xFF), (int) (200 * dim)));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawOval(x - headR, yHead - headR, headR * 2, headR * 2);

        // Glyph.
        g2.setColor(withAlpha(new Color(0x0B, 0x12, 0x18), (int) (235 * dim)));
        g2.setFont(baseFont().deriveFont(java.awt.Font.BOLD, 9f));
        String gl = sm.marker.getType().getGlyph();
        int gw = g2.getFontMetrics().stringWidth(gl);
        int ascent = g2.getFontMetrics().getAscent();
        g2.drawString(gl, x - gw / 2f, yHead + ascent / 2f - 1);

        // Fußpunkt.
        g2.setColor(withAlpha(new Color(0xFF, 0xFF, 0xFF), (int) (160 * dim)));
        g2.fillOval(x - 2, yBase - 2, 4, 4);

        // Label.
        if (showLabels && !sm.occluded) {
            String label = sm.marker.getLabel();
            g2.setFont(baseFont().deriveFont(java.awt.Font.PLAIN, 10f));
            int lw = g2.getFontMetrics().stringWidth(label);
            int lh = g2.getFontMetrics().getHeight();
            int lx = x + headR + 4;
            int ly = yHead - headR;
            g2.setColor(new Color(0x0C, 0x16, 0x1E, 190));
            g2.fillRoundRect(lx - 3, ly - 2, lw + 6, lh, 8, 8);
            g2.setColor(new Color(0x9F, 0xC7, 0xD4, 90));
            g2.drawRoundRect(lx - 3, ly - 2, lw + 6, lh, 8, 8);
            g2.setColor(new Color(0xEA, 0xF2, 0xF6));
            g2.drawString(label, lx, ly - 2 + g2.getFontMetrics().getAscent());
        }
    }

    /** Sichere Schriftart, auch wenn die Komponente (noch) keine gesetzt hat (z. B. headless). */
    private java.awt.Font baseFont() {
        java.awt.Font f = getFont();
        return f != null ? f : new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11);
    }

    private static Color withAlpha(Color c, int a) {
        if (a < 0) {
            a = 0;
        }
        if (a > 255) {
            a = 255;
        }
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Zwischengespeicherte, projizierte Marker-Bildschirmposition. */
    private static final class ScreenMarker {
        final float x;
        final float y;
        final FSeaMarker marker;
        final boolean occluded;

        ScreenMarker(float x, float y, FSeaMarker marker, boolean occluded) {
            this.x = x;
            this.y = y;
            this.marker = marker;
            this.occluded = occluded;
        }
    }
}
