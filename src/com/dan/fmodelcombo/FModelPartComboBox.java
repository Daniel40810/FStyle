package com.dan.fmodelcombo;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.EventListenerList;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeListener;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * FModelPartComboBox &mdash; ein Blender-OBJ mit mehreren benannten Teilen (Objekte/Gruppen oder
 * Materialslots, siehe {@link FPickMode}) DIENT hier direkt als Auswahl-Steuerelement: das
 * Modell wird live gerendert und frei drehbar dargestellt, ein Klick auf ein Teil des Modells
 * waehlt diesen Teil aus &mdash; kein Text, kein Dropdown-Popup, das 3D-Objekt selbst ist die
 * Combobox. Der getroffene/gehoverte Teil hebt sich per Emissions-Glow (Tuerkis) vom Rest ab,
 * genau wie eine Auswahl in einer klassischen {@code FComboBox}.
 *
 * <p><b>Bedienung:</b> Ziehen dreht die Kamera (Orbit), Mausrad zoomt, ein kurzer Klick (ohne
 * nennenswerte Mausbewegung) waehlt das getroffene Teil aus. Der Rand bleibt im gewohnten
 * ReagenzglasBar-Glaslook (abgerundete Ecken, heller Rim).</p>
 *
 * <p><b>Rendering-Threading:</b> Wie {@code RayPhongViewport} laeuft jede Rasterisierung
 * &mdash; sowohl das sichtbare Bild als auch der unsichtbare ID-Puffer fuers Picking &mdash; auf
 * einem einzelnen Daemon-Hintergrundthread (wait/notify, "neuester Zustand gewinnt"). Klick-
 * und Hover-Anfragen haben Vorrang vor reinen Redraws; das Ergebnis wird per
 * {@code SwingUtilities.invokeLater} in das {@link FModelPartsModel} geschrieben, dessen
 * PropertyChange-Event danach ganz regulaer einen neuen Redraw ausloest.</p>
 *
 * <p>Bewusst KEINE {@code JComboBox}-Unterklasse: Popup, Textfeld und Pfeil ergeben hier keinen
 * Sinn &mdash; die Bean-API ({@link #getSelectedIndex()}, {@link #setSelectedIndex(int)},
 * {@link #addActionListener(ActionListener)}) folgt trotzdem bewusst dem Combobox-Vertrag, damit
 * sich die Komponente wie gewohnt verdrahten laesst.</p>
 *
 * @author com.dan
 */
public class FModelPartComboBox extends JPanel {

    // ------------------------------------------------------------------ Bean-Properties
    public Color partBaseColor = new Color(0xA8, 0xB4, 0xC2);
    public Color selectedEmissionColor = new Color(0x00, 0xB5, 0xAD);
    public float selectedEmissionStrength = 0.55f;
    public Color hoverEmissionColor = new Color(0x00, 0xB5, 0xAD);
    public float hoverEmissionStrength = 0.22f;
    public Color glassRim = new Color(140, 200, 255, 160);
    public float rimStrokeWidth = 2.0f;
    public int arc = 20;
    public FPickMode pickMode = FPickMode.OBJECT_GROUP;

    private static final int DRAG_THRESHOLD_PX = 4;
    private static final long HOVER_THROTTLE_MS = 60L;

    // ------------------------------------------------------------------------ Zustand
    private FModelPartsModel model = new DefaultFModelPartsModel();
    private Mesh fullMesh;
    private Vec3 meshCenter = Vec3.ZERO;
    private float meshRadius = 1f;

    private float camYawDeg = 28f;
    private float camPitchDeg = 18f;
    private float camDistance = 6f;

    private int pressX, pressY;
    private float pressYaw, pressPitch;
    private boolean dragging;
    private long lastHoverPickMs;

    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = evt -> {
        String name = evt.getPropertyName();
        if ("selectedIndex".equals(name)) {
            fireActionEvent();
        }
        if ("selectedIndex".equals(name) || "hoveredIndex".equals(name)) {
            updateTooltip();
        }
        markDirty();
    };

    // ---- Hintergrund-Rendering (nie auf dem EDT) -------------------------------------
    private volatile BufferedImage frontBuffer;
    private volatile boolean running = true;
    private boolean dirty = false;
    private ViewSnapshot pendingSnapshot;
    private PickJob pendingPick;
    private final Thread renderThread;

    public FModelPartComboBox() {
        setOpaque(false);
        setBackground(new Color(0x12, 0x14, 0x1E));
        setPreferredSize(new Dimension(420, 360));
        setFocusable(true);

        model.addPropertyChangeListener(modelListener);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                pressX = e.getX();
                pressY = e.getY();
                pressYaw = camYawDeg;
                pressPitch = camPitchDeg;
                dragging = false;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!dragging) {
                    requestPick(e.getX(), e.getY(), true);
                }
                dragging = false;
            }

            @Override
            public void mouseExited(MouseEvent e) {
                model.setHoveredIndex(-1);
            }
        };
        addMouseListener(mouse);

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - pressX;
                int dy = e.getY() - pressY;
                if (!dragging && (Math.abs(dx) > DRAG_THRESHOLD_PX || Math.abs(dy) > DRAG_THRESHOLD_PX)) {
                    dragging = true;
                }
                if (dragging) {
                    camYawDeg = pressYaw - dx * 0.35f;
                    camPitchDeg = clampPitch(pressPitch + dy * 0.35f);
                    markDirty();
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                long now = System.currentTimeMillis();
                if (now - lastHoverPickMs >= HOVER_THROTTLE_MS) {
                    lastHoverPickMs = now;
                    requestPick(e.getX(), e.getY(), false);
                }
            }
        });

        addMouseWheelListener(e -> {
            camDistance = clampDistance(camDistance + e.getWheelRotation() * 0.4f * Math.max(0.3f, meshRadius));
            markDirty();
        });

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                markDirty();
            }
        });

        renderThread = new Thread(this::renderLoop, "FModelPartComboBox-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // -------------------------------------------------------------------------- Laden

    /** Laedt ein gruppiertes OBJ asynchron (Model/Enum/Styler-Konvention: async Beladung -> SwingWorker). */
    public void loadModelAsync(String objPath) {
        loadModelAsync(objPath, pickMode);
    }

    public void loadModelAsync(String objPath, FPickMode mode) {
        SwingWorker<FGroupedObjLoader.Result, Void> worker = new SwingWorker<FGroupedObjLoader.Result, Void>() {
            @Override
            protected FGroupedObjLoader.Result doInBackground() throws Exception {
                InputStream in = new FileInputStream(objPath);
                try {
                    return FGroupedObjLoader.load(in, mode);
                } finally {
                    in.close();
                }
            }

            @Override
            protected void done() {
                try {
                    applyResult(get());
                } catch (Exception ex) {
                    // OBJ fehlt/kaputt — Panel bleibt beim vorherigen Zustand.
                }
            }
        };
        worker.execute();
    }

    private void applyResult(FGroupedObjLoader.Result result) {
        this.fullMesh = result.fullMesh;
        this.meshCenter = boundsCenter(fullMesh);
        this.meshRadius = boundsRadius(fullMesh, meshCenter);
        this.camDistance = Math.max(1f, meshRadius * 2.6f);
        setModel(new DefaultFModelPartsModel(result.parts));
    }

    public void setModel(FModelPartsModel newModel) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = newModel != null ? newModel : new DefaultFModelPartsModel();
        this.model.addPropertyChangeListener(modelListener);
        markDirty();
    }

    public FModelPartsModel getModel() {
        return model;
    }

    // --------------------------------------------------------------- Combobox-Vertrag

    public int getSelectedIndex() {
        return model.getSelectedIndex();
    }

    public void setSelectedIndex(int index) {
        model.setSelectedIndex(index);
    }

    public FModelPart getSelectedPart() {
        return model.getPart(model.getSelectedIndex());
    }

    public int getPartCount() {
        return model.getPartCount();
    }

    public String getPartName(int index) {
        FModelPart p = model.getPart(index);
        return p == null ? null : p.getName();
    }

    public void addActionListener(ActionListener l) {
        listenerList.add(ActionListener.class, l);
    }

    public void removeActionListener(ActionListener l) {
        listenerList.remove(ActionListener.class, l);
    }

    private void fireActionEvent() {
        FModelPart sel = getSelectedPart();
        ActionEvent evt = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, sel == null ? null : sel.getName());
        for (ActionListener l : listenerList.getListeners(ActionListener.class)) {
            l.actionPerformed(evt);
        }
    }

    private void updateTooltip() {
        int idx = model.getHoveredIndex() >= 0 ? model.getHoveredIndex() : model.getSelectedIndex();
        FModelPart p = model.getPart(idx);
        setToolTipText(p == null ? null : p.getName());
    }

    // ----------------------------------------------------------------- Kamera-Property

    public float getCameraYaw() {
        return camYawDeg;
    }

    public void setCameraYaw(float deg) {
        this.camYawDeg = deg;
        markDirty();
    }

    public float getCameraPitch() {
        return camPitchDeg;
    }

    public void setCameraPitch(float deg) {
        this.camPitchDeg = clampPitch(deg);
        markDirty();
    }

    public float getCameraDistance() {
        return camDistance;
    }

    public void setCameraDistance(float d) {
        this.camDistance = clampDistance(d);
        markDirty();
    }

    // --------------------------------------------------------------- weitere Bean-Props

    public Color getPartBaseColor() {
        return partBaseColor;
    }

    public void setPartBaseColor(Color c) {
        this.partBaseColor = c;
        markDirty();
    }

    public Color getSelectedEmissionColor() {
        return selectedEmissionColor;
    }

    public void setSelectedEmissionColor(Color c) {
        this.selectedEmissionColor = c;
        markDirty();
    }

    public float getSelectedEmissionStrength() {
        return selectedEmissionStrength;
    }

    public void setSelectedEmissionStrength(float v) {
        this.selectedEmissionStrength = v;
        markDirty();
    }

    public Color getHoverEmissionColor() {
        return hoverEmissionColor;
    }

    public void setHoverEmissionColor(Color c) {
        this.hoverEmissionColor = c;
        markDirty();
    }

    public float getHoverEmissionStrength() {
        return hoverEmissionStrength;
    }

    public void setHoverEmissionStrength(float v) {
        this.hoverEmissionStrength = v;
        markDirty();
    }

    public Color getGlassRim() {
        return glassRim;
    }

    public void setGlassRim(Color c) {
        this.glassRim = c;
        repaint();
    }

    public float getRimStrokeWidth() {
        return rimStrokeWidth;
    }

    public void setRimStrokeWidth(float w) {
        this.rimStrokeWidth = Math.max(0.5f, w);
        repaint();
    }

    public int getArc() {
        return arc;
    }

    public void setArc(int arc) {
        this.arc = Math.max(0, arc);
        repaint();
    }

    public FPickMode getPickMode() {
        return pickMode;
    }

    public void setPickMode(FPickMode mode) {
        this.pickMode = mode;
    }

    // ---------------------------------------------------------------------- Dirty/Pick

    private void markDirty() {
        if (fullMesh == null || model.getPartCount() == 0) {
            repaint();
            return;
        }
        ViewSnapshot snap = buildSnapshot();
        synchronized (this) {
            pendingSnapshot = snap;
            dirty = true;
            notifyAll();
        }
    }

    private void requestPick(int x, int y, boolean commit) {
        if (fullMesh == null || model.getPartCount() == 0) {
            return;
        }
        ViewSnapshot snap = buildSnapshot();
        synchronized (this) {
            pendingPick = new PickJob(snap, x, y, commit);
            notifyAll();
        }
    }

    private ViewSnapshot buildSnapshot() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());
        return new ViewSnapshot(w, h, camYawDeg, camPitchDeg, camDistance,
                new ArrayList<FModelPart>(model.getParts()), model.getSelectedIndex(), model.getHoveredIndex(),
                meshCenter, meshRadius, partBaseColor, selectedEmissionColor, hoverEmissionColor,
                selectedEmissionStrength, hoverEmissionStrength);
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        synchronized (this) {
            running = false;
            notifyAll();
        }
    }

    private void renderLoop() {
        while (true) {
            Object work;
            synchronized (this) {
                while (!dirty && pendingPick == null && running) {
                    try {
                        wait();
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                if (!running) {
                    return;
                }
                if (pendingPick != null) {
                    work = pendingPick;
                    pendingPick = null;
                } else {
                    work = pendingSnapshot;
                }
                dirty = false;
            }

            if (work instanceof PickJob) {
                PickJob job = (PickJob) work;
                final int idx = renderPickBuffer(job.snap, job.x, job.y);
                final boolean commit = job.commit;
                SwingUtilities.invokeLater(() -> {
                    if (commit) {
                        if (idx >= 0) {
                            model.setSelectedIndex(idx);
                        }
                    } else {
                        model.setHoveredIndex(idx);
                    }
                });
            } else if (work instanceof ViewSnapshot) {
                ViewSnapshot snap = (ViewSnapshot) work;
                final BufferedImage img = renderDisplay(snap);
                SwingUtilities.invokeLater(() -> {
                    frontBuffer = img;
                    repaint();
                });
            }
        }
    }

    private static BufferedImage renderDisplay(ViewSnapshot s) {
        Camera cam = new Camera();
        cam.setTarget(s.center);
        cam.setYaw(s.yaw);
        cam.setPitch(s.pitch);
        cam.setDistance(s.distance);
        cam.update(s.w, s.h);

        BufferedImage img = new BufferedImage(s.w, s.h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D bg = img.createGraphics();
        bg.setColor(new Color(0x12, 0x14, 0x1E));
        bg.fillRect(0, 0, s.w, s.h);
        bg.dispose();

        float[] zBuffer = new float[s.w * s.h];
        Rasterizer.clearZBuffer(zBuffer);

        float r = s.radius;
        PointLight key = new PointLight(s.center.add(new Vec3(r * 2.5f, r * 3f, r * 2.5f)), Color.WHITE, 1.5f);
        PointLight rim = new PointLight(s.center.add(new Vec3(-r * 3f, r * 1.2f, -r * 2f)),
                new Color(0x00, 0xB5, 0xAD), 0.5f);
        List<PointLight> lights = Arrays.asList(key, rim);
        Color ambientColor = new Color(0x30, 0x38, 0x48);
        float ambientIntensity = 0.35f;

        Mat4 identity = Mat4.identity();
        for (int i = 0; i < s.parts.size(); i++) {
            FModelPart part = s.parts.get(i);
            PhongMaterial material = PhongMaterial.standard(s.baseColor);
            if (i == s.selectedIdx) {
                material = material.withEmission(s.selColor, s.selStrength);
            } else if (i == s.hoveredIdx) {
                material = material.withEmission(s.hovColor, s.hovStrength);
            }
            PhongShader shader = new PhongShader(material, cam.getPosition(), lights, ambientColor, ambientIntensity);
            Rasterizer.render(part.getMesh(), identity, cam.getView(), cam.getProjection(), img, zBuffer, shader);
        }
        return img;
    }

    private static int renderPickBuffer(ViewSnapshot s, int px, int py) {
        if (px < 0 || py < 0 || px >= s.w || py >= s.h) {
            return -1;
        }
        Camera cam = new Camera();
        cam.setTarget(s.center);
        cam.setYaw(s.yaw);
        cam.setPitch(s.pitch);
        cam.setDistance(s.distance);
        cam.update(s.w, s.h);

        BufferedImage img = new BufferedImage(s.w, s.h, BufferedImage.TYPE_INT_ARGB);
        float[] zBuffer = new float[s.w * s.h];
        Rasterizer.clearZBuffer(zBuffer);
        Mat4 identity = Mat4.identity();

        for (int i = 0; i < s.parts.size(); i++) {
            final int idColor = 0xFF000000 | ((i + 1) & 0xFFFFFF);
            Rasterizer.FragmentShader idShader = new Rasterizer.FragmentShader() {
                @Override
                public int shade(Vec3 worldPos, Vec3 worldNormal) {
                    return idColor;
                }
            };
            Rasterizer.render(s.parts.get(i).getMesh(), identity, cam.getView(), cam.getProjection(),
                    img, zBuffer, idShader);
        }
        int rgb = img.getRGB(px, py) & 0xFFFFFF;
        return rgb == 0 ? -1 : rgb - 1;
    }

    // ------------------------------------------------------------------------- Painting

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth();
        int h = getHeight();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        RoundRectangle2D.Float body = new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, arc, arc);
        Shape oldClip = g2.getClip();
        g2.clip(body);
        BufferedImage img = frontBuffer;
        if (img != null) {
            g2.drawImage(img, 0, 0, w, h, null);
        } else {
            g2.setColor(getBackground());
            g2.fill(body);
        }
        g2.setClip(oldClip);

        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.draw(body);
        g2.dispose();
    }

    // ----------------------------------------------------------------------------- Util

    private static float clampPitch(float deg) {
        return Math.max(-85f, Math.min(85f, deg));
    }

    private static float clampDistance(float d) {
        return Math.max(0.5f, d);
    }

    private static Vec3 boundsCenter(Mesh mesh) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        for (Vec3 p : mesh.positions) {
            minX = Math.min(minX, p.x);
            maxX = Math.max(maxX, p.x);
            minY = Math.min(minY, p.y);
            maxY = Math.max(maxY, p.y);
            minZ = Math.min(minZ, p.z);
            maxZ = Math.max(maxZ, p.z);
        }
        return new Vec3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f);
    }

    private static float boundsRadius(Mesh mesh, Vec3 center) {
        float r = 0.1f;
        for (Vec3 p : mesh.positions) {
            r = Math.max(r, p.sub(center).length());
        }
        return r;
    }

    // ------------------------------------------------------------------- interne Typen

    private static final class ViewSnapshot {
        final int w, h;
        final float yaw, pitch, distance;
        final List<FModelPart> parts;
        final int selectedIdx, hoveredIdx;
        final Vec3 center;
        final float radius;
        final Color baseColor, selColor, hovColor;
        final float selStrength, hovStrength;

        ViewSnapshot(int w, int h, float yaw, float pitch, float distance, List<FModelPart> parts,
                     int selectedIdx, int hoveredIdx, Vec3 center, float radius,
                     Color baseColor, Color selColor, Color hovColor, float selStrength, float hovStrength) {
            this.w = w;
            this.h = h;
            this.yaw = yaw;
            this.pitch = pitch;
            this.distance = distance;
            this.parts = parts;
            this.selectedIdx = selectedIdx;
            this.hoveredIdx = hoveredIdx;
            this.center = center;
            this.radius = radius;
            this.baseColor = baseColor;
            this.selColor = selColor;
            this.hovColor = hovColor;
            this.selStrength = selStrength;
            this.hovStrength = hovStrength;
        }
    }

    private static final class PickJob {
        final ViewSnapshot snap;
        final int x, y;
        final boolean commit;

        PickJob(ViewSnapshot snap, int x, int y, boolean commit) {
            this.snap = snap;
            this.x = x;
            this.y = y;
            this.commit = commit;
        }
    }
}
