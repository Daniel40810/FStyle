package com.dan.fthreedviewer;

import com.dan.fstyle.FTheme;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.ObjLoader;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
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
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Leichtgewichtige 3D-OBJ-Vorschau: Maus-Orbit (Ziehen) + Zoom (Mausrad),
 * optionale Auto-Rotation. Rendert synchron auf dem EDT über den bewährten
 * Software-Rasterizer aus {@code com.dan.rayphong} (Phong-Beleuchtung, ohne
 * Shadow Maps/Texturen — bewusst reduziert für schnelle Vorschau-Frames).
 * Licht- und Hintergrundfarben werden live aus {@link FTheme} bezogen.
 */
public class FThreeDViewer extends JComponent {

    private static final float GROUND_SIZE = 6f;
    private static final float NEAR = 0.1f;
    private static final float FAR = 100f;
    private static final float FOV_Y_DEG = 50f;

    private FThreeDViewerModel model = new FThreeDViewerModel.DefaultFThreeDViewerModel();
    private boolean showGround = true;
    private boolean autoRotate = false;
    private float autoRotateSpeed = 0.01f;
    private float ambientIntensity = 0.35f;

    private float yaw = 0.6f;
    private float pitch = 0.32f;
    private float distance = 5.5f;

    private int lastMouseX, lastMouseY;
    private boolean dragging = false;

    private BufferedImage frame;
    private final Map<String, Mesh> objCache = new HashMap<String, Mesh>();

    private final Timer autoRotateTimer;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            renderNow();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            renderNow();
        }
    };

    public FThreeDViewer() {
        setOpaque(true);
        setFocusable(true);
        model.addPropertyChangeListener(modelListener);

        autoRotateTimer = new Timer(50, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!dragging) {
                    yaw += autoRotateSpeed;
                    renderNow();
                }
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = true;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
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
                pitch = clamp(pitch + dy * 0.008f, -1.4f, 1.4f);
                renderNow();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                distance = clamp(distance * (1f + e.getWheelRotation() * 0.1f), 2f, 25f);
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
        FTheme.getInstance().addThemeListener(themeListener);
        if (autoRotate) {
            autoRotateTimer.start();
        }
        renderNow();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        autoRotateTimer.stop();
        super.removeNotify();
    }

    // ---- Bean-Properties ---------------------------------------------

    public FThreeDViewerModel getModel() {
        return model;
    }

    public void setModel(FThreeDViewerModel model) {
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        model.addPropertyChangeListener(modelListener);
        renderNow();
    }

    public boolean isShowGround() {
        return showGround;
    }

    public void setShowGround(boolean showGround) {
        this.showGround = showGround;
        renderNow();
    }

    public boolean isAutoRotate() {
        return autoRotate;
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        if (autoRotate) {
            autoRotateTimer.start();
        } else {
            autoRotateTimer.stop();
        }
    }

    public float getAutoRotateSpeed() {
        return autoRotateSpeed;
    }

    public void setAutoRotateSpeed(float autoRotateSpeed) {
        this.autoRotateSpeed = autoRotateSpeed;
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float ambientIntensity) {
        this.ambientIntensity = ambientIntensity;
        renderNow();
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = clamp(distance, 2f, 25f);
        renderNow();
    }

    public void addFThreeDViewerListener(FThreeDViewerListener l) {
        listenerList.add(FThreeDViewerListener.class, l);
    }

    public void removeFThreeDViewerListener(FThreeDViewerListener l) {
        listenerList.remove(FThreeDViewerListener.class, l);
    }

    private void fireMeshLoaded(int triangleCount, long renderMillis) {
        for (FThreeDViewerListener l : listenerList.getListeners(FThreeDViewerListener.class)) {
            l.meshLoaded(triangleCount, renderMillis);
        }
    }

    private void fireLoadError(String objPath, String message) {
        for (FThreeDViewerListener l : listenerList.getListeners(FThreeDViewerListener.class)) {
            l.loadError(objPath, message);
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(280, 240);
    }

    /** Erzwingt einen sofortigen, synchronen Renderdurchlauf (auch ohne Interaktion nutzbar, z. B. für Tests). */
    public void renderNow() {
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        if (w <= 1 || h <= 1) {
            w = getPreferredSize().width;
            h = getPreferredSize().height;
        }

        long t0 = System.currentTimeMillis();
        FTheme theme = FTheme.getInstance();

        Mesh mesh;
        try {
            mesh = resolveMesh();
        } catch (IOException ex) {
            fireLoadError(model.getObjPath(), ex.getMessage());
            mesh = MeshFactory.sphere(1.3f, 20, 28); // Fallback statt leerem Bild
        }

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int bg = theme.getBackground().getRGB();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                image.setRGB(x, y, bg);
            }
        }
        float[] zBuffer = new float[w * h];
        Rasterizer.clearZBuffer(zBuffer);

        float cy = (float) Math.cos(pitch);
        Vec3 cameraPos = new Vec3(
                cy * (float) Math.sin(yaw) * distance,
                (float) Math.sin(pitch) * distance,
                cy * (float) Math.cos(yaw) * distance);
        Vec3 target = Vec3.ZERO;
        Vec3 worldUp = new Vec3(0, 1, 0);
        Mat4 view = Mat4.lookAt(cameraPos, target, worldUp);
        float aspect = (float) w / h;
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), aspect, NEAR, FAR);

        List<PointLight> lights = new ArrayList<PointLight>();
        lights.add(new PointLight(new Vec3(3.2f, 4f, 3.2f), theme.getPrimary(), 1.4f));
        lights.add(new PointLight(new Vec3(-3f, 2f, -2.2f), theme.getAccent(), 1.0f));

        if (showGround) {
            Mesh ground = MeshFactory.plane(GROUND_SIZE, GROUND_SIZE);
            PhongMaterial groundMat = PhongMaterial.matte(theme.getSurface());
            PhongShader groundShader = new PhongShader(groundMat, cameraPos, lights, Color.WHITE, ambientIntensity);
            Rasterizer.render(ground, Mat4.translation(0, -1.4f, 0), view, projection, image, zBuffer, groundShader);
        }

        PhongMaterial material = model.getMaterialPreset().build(model.getBaseColor());
        PhongShader shader = new PhongShader(material, cameraPos, lights, Color.WHITE, ambientIntensity);
        Rasterizer.render(mesh, Mat4.identity(), view, projection, image, zBuffer, shader);

        this.frame = image;
        long t1 = System.currentTimeMillis();
        fireMeshLoaded(mesh.triangleCount(), t1 - t0);
        repaint();
    }

    private Mesh resolveMesh() throws IOException {
        switch (model.getMeshSource()) {
            case CUBE:
                return MeshFactory.cube(2.1f);
            case TORUS:
                return MeshFactory.torus(1.1f, 0.42f, 28, 18);
            case OBJ:
                return resolveObjMesh();
            case SPHERE:
            default:
                return MeshFactory.sphere(1.3f, 28, 36);
        }
    }

    private Mesh resolveObjMesh() throws IOException {
        String path = model.getObjPath();
        if (path == null) {
            return MeshFactory.sphere(1.3f, 28, 36);
        }
        Mesh cached = objCache.get(path);
        if (cached != null) {
            return cached;
        }
        FileInputStream in = new FileInputStream(path);
        try {
            Mesh mesh = ObjLoader.load(in);
            objCache.put(path, mesh);
            return mesh;
        } finally {
            in.close();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (frame != null) {
            g2.drawImage(frame, 0, 0, null);
        } else if (isOpaque()) {
            g2.setColor(FTheme.getInstance().getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
        g2.dispose();
    }
}
