package com.dan.f3deditor;

import com.dan.f3dmesh.DelaunayMeshGenerator;
import com.dan.f3dmesh.MeshGenerator;
import com.dan.fdal.spatial.MeshData;
import com.dan.fdal.spatial.Point3D;
import com.dan.fstyle.FTheme;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * Interaktiver 3D-Canvas fuer Variante C (Hybrid Spatial + Custom Geometry
 * Editor). Rendert ausschliesslich aus {@link F3DEditorModel} (Java2D,
 * orthographische Orbit-Kamera, Painter's-Algorithmus fuer Mesh-Sortierung).
 * <p>
 * Bedienung:
 * <ul>
 *   <li>Links-Ziehen: Rotieren (Yaw/Pitch)</li>
 *   <li>Shift+Links-Ziehen: Schwenken (Pan)</li>
 *   <li>Mausrad: Zoom</li>
 *   <li>Rechtsklick: Punkt auf der Ebene z = placementZ hinzufuegen</li>
 *   <li>ENTF: letzten Punkt loeschen</li>
 *   <li>LEERTASTE: Mesh neu generieren</li>
 * </ul>
 * <p>
 * Folgt bewusst NICHT dem vollen Glass-Paint-Vokabular der ReagenzglasBar-Doku
 * (Canvas ist inhaltlich dominiert von der 3D-Szene) - Hintergrund/Achsen/
 * Punkte nutzen die FTheme-Palette, damit der Editor sich ins Laboratory-Dark-
 * Umfeld einfuegt.
 */
public class F3DEditor extends JPanel {

    private static final Color AXIS_X = new Color(235, 90, 90);
    private static final Color AXIS_Y = new Color(120, 220, 140);
    private static final Color AXIS_Z = new Color(100, 160, 235);
    private static final double AXIS_LENGTH = 5.0;
    private static final double VERTEX_RADIUS = 4.5;

    private F3DEditorModel model;
    private final Camera3D camera = new Camera3D();
    private final PropertyChangeListener repaintOnChange = evt -> repaint();

    private MeshGenerator meshGenerator = new DelaunayMeshGenerator();
    private F3DRenderMode renderMode = F3DRenderMode.SOLID;
    private DoubleSupplier placementZSupplier = () -> 0.0;

    private int lastDragX;
    private int lastDragY;
    private boolean dragging;
    private boolean panning;

    /**
     * Public no-arg Konstruktor fuer NetBeans-GUI-Builder/Palette (siehe
     * f-style-swing-Skill Abschnitt 3: "NetBeans-GUI-Builder muss sie
     * instanziieren koennen"). Erzeugt intern ein leeres {@link DefaultF3DEditorModel};
     * per {@link #setModel} kann spaeter ein anderes Model gesetzt werden.
     */
    public F3DEditor() {
        this(new DefaultF3DEditorModel());
    }

    public F3DEditor(F3DEditorModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        this.model = model;
        setOpaque(true);
        setFocusable(true);
        setPreferredSize(new Dimension(640, 480));

        model.addPropertyChangeListener(repaintOnChange);

        installInteraction();
    }

    public F3DEditorModel getModel() {
        return model;
    }

    /** Wechselt das Model (z.B. ueber den NetBeans-Property-Sheet oder programmatisch) - siehe f-style-swing-Skill Abschnitt 2.1. */
    public void setModel(F3DEditorModel newModel) {
        if (newModel == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        if (newModel == this.model) {
            return;
        }
        this.model.removePropertyChangeListener(repaintOnChange);
        this.model = newModel;
        this.model.addPropertyChangeListener(repaintOnChange);
        repaint();
    }

    public Camera3D getCamera() {
        return camera;
    }

    public F3DRenderMode getRenderMode() {
        return renderMode;
    }

    public void setRenderMode(F3DRenderMode mode) {
        if (mode != null) {
            this.renderMode = mode;
            repaint();
        }
    }

    public MeshGenerator getMeshGenerator() {
        return meshGenerator;
    }

    public void setMeshGenerator(MeshGenerator generator) {
        if (generator != null) {
            this.meshGenerator = generator;
        }
    }

    /** Legt fest, woher die Z-Ebene fuer per Rechtsklick platzierte Punkte kommt (siehe FPointInputPanel). */
    public void setPlacementZSupplier(DoubleSupplier supplier) {
        this.placementZSupplier = supplier != null ? supplier : () -> 0.0;
    }

    public void regenerateMesh() {
        MeshData mesh = meshGenerator.generate(model.getVertices());
        model.setMesh(mesh);
    }

    public void resetView() {
        camera.reset();
        repaint();
    }

    // ------------------------------------------------------------------
    // Interaktion
    // ------------------------------------------------------------------

    private void installInteraction() {
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                lastDragX = e.getX();
                lastDragY = e.getY();
                if (SwingUtilities.isLeftMouseButton(e)) {
                    panning = e.isShiftDown();
                    dragging = true;
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
                panning = false;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    double z = placementZSupplier.getAsDouble();
                    Point3D p = camera.unprojectToPlaneZ(e.getX(), e.getY(), z, getWidth(), getHeight());
                    model.addVertex(p);
                }
            }
        };
        addMouseListener(mouseHandler);

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (!dragging) {
                    return;
                }
                int dx = e.getX() - lastDragX;
                int dy = e.getY() - lastDragY;
                lastDragX = e.getX();
                lastDragY = e.getY();

                if (panning) {
                    camera.pan(dx, dy);
                } else {
                    camera.rotate(dx * 0.01, dy * -0.01);
                }
                repaint();
            }
        });

        addMouseWheelListener((MouseWheelListener) e -> {
            double factor = e.getWheelRotation() < 0 ? 1.1 : 1.0 / 1.1;
            camera.zoomBy(factor);
            repaint();
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE || e.getKeyCode() == KeyEvent.VK_BACK_SPACE) {
                    model.removeLastVertex();
                } else if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                    regenerateMesh();
                }
            }
        });
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            FTheme theme = FTheme.getInstance();
            g2.setColor(theme.getBackground());
            g2.fillRect(0, 0, w, h);

            drawAxes(g2, w, h);

            Point3D[] vertices = model.getVertices();
            MeshData mesh = model.getMesh();

            // Jeden Vertex genau EINMAL pro Frame projizieren (statt pro Dreiecks-Ecke, wo
            // innere Vertices im Schnitt an ~6 Dreiecken haengen -> 6x redundante Trig-Aufrufe).
            VertexProjection[] projections = projectAll(vertices, w, h);

            if (mesh != null && !mesh.isEmpty() && renderMode != F3DRenderMode.POINTS) {
                drawMesh(g2, vertices, projections, mesh, theme);
            }
            drawVertices(g2, vertices, projections, theme);
        } finally {
            g2.dispose();
        }
    }

    private void drawAxes(Graphics2D g2, int w, int h) {
        Point3D origin = new Point3D(0, 0, 0);
        drawAxisLine(g2, w, h, origin, new Point3D(AXIS_LENGTH, 0, 0), AXIS_X, "X");
        drawAxisLine(g2, w, h, origin, new Point3D(0, AXIS_LENGTH, 0), AXIS_Y, "Y");
        drawAxisLine(g2, w, h, origin, new Point3D(0, 0, AXIS_LENGTH), AXIS_Z, "Z");
    }

    private void drawAxisLine(Graphics2D g2, int w, int h, Point3D from, Point3D to, Color color, String label) {
        Point2D.Double a = camera.project(from, w, h);
        Point2D.Double b = camera.project(to, w, h);
        g2.setStroke(new BasicStroke(1.6f));
        g2.setColor(color);
        g2.draw(new java.awt.geom.Line2D.Double(a, b));
        g2.drawString(label, (float) b.x + 4f, (float) b.y - 4f);
    }

    private VertexProjection[] projectAll(Point3D[] vertices, int w, int h) {
        VertexProjection[] result = new VertexProjection[vertices.length];
        for (int i = 0; i < vertices.length; i++) {
            Point3D p = vertices[i];
            double[] cam = camera.worldToCamera(p.x, p.y, p.z);
            Point2D.Double screen = camera.cameraToScreen(cam[0], cam[1], w, h);
            result[i] = new VertexProjection(cam[0], cam[1], cam[2], screen.x, screen.y);
        }
        return result;
    }

    private void drawVertices(Graphics2D g2, Point3D[] vertices, VertexProjection[] projections, FTheme theme) {
        Color fill = theme.getPrimary();
        Color rim = theme.getGlassRim();
        for (int i = 0; i < vertices.length; i++) {
            VertexProjection proj = projections[i];
            boolean isLast = i == vertices.length - 1;
            double r = isLast ? VERTEX_RADIUS + 2.0 : VERTEX_RADIUS;
            Ellipse2D.Double dot = new Ellipse2D.Double(proj.screenX - r, proj.screenY - r, r * 2, r * 2);
            g2.setColor(isLast ? theme.getAccent() : fill);
            g2.fill(dot);
            g2.setColor(rim);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(dot);
        }
    }

    private void drawMesh(Graphics2D g2, Point3D[] vertices, VertexProjection[] projections, MeshData mesh, FTheme theme) {
        int[][] triangles = mesh.getTriangles();
        List<ProjectedTriangle> projected = new ArrayList<>(triangles.length);

        for (int[] tri : triangles) {
            if (!indicesValid(tri, vertices.length)) {
                continue;
            }
            VertexProjection v0 = projections[tri[0]];
            VertexProjection v1 = projections[tri[1]];
            VertexProjection v2 = projections[tri[2]];

            double avgDepth = (v0.camZ + v1.camZ + v2.camZ) / 3.0;
            double intensity = faceIntensity(v0, v1, v2);

            projected.add(new ProjectedTriangle(
                    new Point2D.Double(v0.screenX, v0.screenY),
                    new Point2D.Double(v1.screenX, v1.screenY),
                    new Point2D.Double(v2.screenX, v2.screenY),
                    avgDepth, intensity));
        }

        // Painter's Algorithmus: am weitesten entfernte Dreiecke zuerst zeichnen.
        projected.sort(Comparator.comparingDouble(t -> t.depth));

        Color base = theme.getAccent();
        for (ProjectedTriangle t : projected) {
            GeneralPath path = new GeneralPath();
            path.moveTo(t.p0.x, t.p0.y);
            path.lineTo(t.p1.x, t.p1.y);
            path.lineTo(t.p2.x, t.p2.y);
            path.closePath();

            if (renderMode == F3DRenderMode.SOLID) {
                g2.setColor(shade(base, t.intensity));
                g2.fill(path);
                g2.setColor(theme.getGlassRim());
                g2.setStroke(new BasicStroke(0.8f));
                g2.draw(path);
            } else {
                g2.setColor(theme.getGlassRim());
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(path);
            }
        }
    }

    private static boolean indicesValid(int[] tri, int vertexCount) {
        if (tri == null || tri.length != 3) {
            return false;
        }
        for (int idx : tri) {
            if (idx < 0 || idx >= vertexCount) {
                return false;
            }
        }
        return true;
    }

    /** Einfaches "Headlight"-Flat-Shading: Licht kommt aus Blickrichtung des Betrachters. */
    private static double faceIntensity(VertexProjection c0, VertexProjection c1, VertexProjection c2) {
        double ux = c1.camX - c0.camX;
        double uy = c1.camY - c0.camY;
        double uz = c1.camZ - c0.camZ;
        double vx = c2.camX - c0.camX;
        double vy = c2.camY - c0.camY;
        double vz = c2.camZ - c0.camZ;

        double nx = uy * vz - uz * vy;
        double ny = uz * vx - ux * vz;
        double nz = ux * vy - uy * vx;
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-9) {
            return 0.4;
        }
        double dot = Math.abs(nz) / len; // Lichtrichtung (0,0,1) im Kamera-Raum
        return 0.25 + 0.75 * dot;
    }

    private static Color shade(Color base, double intensity) {
        double clamped = Math.max(0.15, Math.min(1.0, intensity));
        int r = (int) Math.round(base.getRed() * clamped);
        int g = (int) Math.round(base.getGreen() * clamped);
        int b = (int) Math.round(base.getBlue() * clamped);
        return new Color(clampByte(r), clampByte(g), clampByte(b));
    }

    private static int clampByte(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static final class ProjectedTriangle {
        final Point2D.Double p0;
        final Point2D.Double p1;
        final Point2D.Double p2;
        final double depth;
        final double intensity;

        ProjectedTriangle(Point2D.Double p0, Point2D.Double p1, Point2D.Double p2, double depth, double intensity) {
            this.p0 = p0;
            this.p1 = p1;
            this.p2 = p2;
            this.depth = depth;
            this.intensity = intensity;
        }
    }

    /** Kamera- + Bildschirm-Projektion eines einzelnen Vertex, einmal pro Frame berechnet (siehe {@link #projectAll}). */
    private static final class VertexProjection {
        final double camX, camY, camZ;
        final double screenX, screenY;

        VertexProjection(double camX, double camY, double camZ, double screenX, double screenY) {
            this.camX = camX;
            this.camY = camY;
            this.camZ = camZ;
            this.screenX = screenX;
            this.screenY = screenY;
        }
    }
}
