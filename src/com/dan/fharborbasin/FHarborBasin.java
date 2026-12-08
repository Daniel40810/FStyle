package com.dan.fharborbasin;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTypography;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.SceneNode;
import com.dan.rayphong.ShadowMap;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hafenbecken als Kapazitäts-Dashboard im F-Stil (Laboratory Dark).
 *
 * <p>Blick von schräg oben auf ein Becken mit zwei Kais. Schiffe liegen an Liegeplätzen,
 * laufen animiert ein und aus, Portalkräne arbeiten bei aktivem Umschlag. Gerendert wird mit
 * dem projekteigenen Software-Rasterizer {@code com.dan.rayphong}: Phong-Beleuchtung,
 * Shadow Map für Schiffs- und Kranschatten auf dem Wasser, animiertes Wellen-Mesh.</p>
 *
 * <p>Datenabbildung:</p>
 * <ul>
 *   <li>{@link FShip#getVolume()} → Schiffsgröße</li>
 *   <li>{@link FShip#getUtilization()} → Tiefgang (Freibord über der Wasserlinie)</li>
 *   <li>{@link FShip#getCategory()} → Rumpffarbe</li>
 *   <li>{@link FShip#getState()} → Fahrt bzw. Kranaktivität</li>
 * </ul>
 *
 * <p>Die Komponente rendert ausschließlich aus ihrem {@link FHarborBasinModel} und hält selbst
 * nur Darstellungs- und Animationszustand. Ein einziger 16&nbsp;ms-{@link Timer} treibt
 * Simulation, Wellen, Partikel und Kräne; der 3D-Pass wird auf
 * {@link #setFrameIntervalMs(int)} gedrosselt und in einen verkleinerten Puffer gerendert,
 * der beim Zeichnen hochskaliert wird.</p>
 *
 * @author com.dan
 */
public class FHarborBasin extends JComponent {

    private static final Vec3 UP = new Vec3(0, 1, 0);

    // ------------------------------------------------------------ Beckenmaße

    private float basinWidth = 30f;
    private float basinLength = 60f;
    private float quayWidth = 10f;
    private float quayHeight = 1.8f;
    private float craneHeight = 8.5f;
    private float craneReach = 8.5f;

    // ---------------------------------------------------------------- Kamera

    private float orbitYaw = 0.40f;
    private float orbitPitch = 0.60f;
    private float distance = 96f;
    private float fovDegrees = 42f;
    private boolean orbitEnabled = true;
    private float minPitch = 0.12f;
    private float maxPitch = 1.45f;
    private float minDistance = 40f;
    private float maxDistance = 170f;

    // ---------------------------------------------------------------- Wasser

    private float waveAmplitude = 0.26f;
    private float waveLength = 12f;
    private int waterCols = 32;
    private int waterRows = 42;

    // ------------------------------------------------------------- Rendering
    //
    // Der Rasterizer läuft in Software auf dem EDT — die Vorgaben sind bewusst so gewählt,
    // dass das Becken auch auf schwacher Hardware flüssig bleibt. Wer eine Workstation hat,
    // dreht renderScale/maxRenderWidth hoch und frameIntervalMs runter.

    private float renderScale = 0.60f;
    private int maxRenderWidth = 720;
    private boolean shadowsEnabled = true;
    private int shadowMapSize = 512;
    private int frameIntervalMs = 50;

    // ---------------------------------------------------------------- Farben

    private Color skyTopColor = new Color(0x0A, 0x0E, 0x14);
    private Color skyBottomColor = new Color(0x18, 0x25, 0x2F);
    private Color waterColor = new Color(0x12, 0x39, 0x4C);
    private Color waterSpecularColor = new Color(0xC8, 0xF2, 0xFF);
    private Color quayColor = new Color(0x4C, 0x56, 0x60);
    private Color quayEdgeColor = new Color(0x00, 0xB5, 0xAD);
    private Color craneColor = new Color(0x39, 0x42, 0x4C);
    private Color craneAccentColor = new Color(0x00, 0xB5, 0xAD);
    private Color superstructureColor = new Color(0xCF, 0xD8, 0xE0);
    private Color ambientColor = new Color(0x2C, 0x39, 0x48);
    private float ambientIntensity = 0.62f;
    private Color accentColor = new Color(0x00, 0xB5, 0xAD);
    private Color dangerColor = new Color(0x8B, 0x00, 0x24);
    private Color textColor = new Color(0xE4, 0xEC, 0xF2);
    private Color mutedTextColor = new Color(0x8E, 0x9E, 0xAC);
    private Color panelColor = new Color(0x10, 0x18, 0x20);

    // ------------------------------------------------------------- Verhalten

    private boolean animated = true;
    private boolean simulationEnabled = true;
    private boolean legendVisible = true;
    private boolean labelsVisible = true;
    private boolean tooltipEnabled = true;
    private boolean wakeEnabled = true;
    private String title = "Hafenbecken";

    // -------------------------------------------------------------- Zustand

    private FHarborBasinModel model;
    private final List<FHarborBasinListener> listeners = new ArrayList<FHarborBasinListener>();
    private final FTypography typography = new FTypography();

    private FShip hoveredShip;
    private FShip selectedShip;

    private Timer timer;
    private long lastTickNanos;
    private long lastRenderNanos;
    private float time;
    private boolean sceneDirty = true;

    private BufferedImage frameBuffer;
    private float[] zBuffer;

    private final Map<String, Rectangle2D.Float> shipRects = new HashMap<String, Rectangle2D.Float>();
    private final Map<String, Float> shipDepth = new HashMap<String, Float>();
    private final Map<String, Point2D.Float> shipAnchor = new HashMap<String, Point2D.Float>();
    private final List<Wake> wakes = new ArrayList<Wake>();

    private Point dragStart;
    private Point mousePoint;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            String name = evt.getPropertyName();
            if (DefaultFHarborBasinModel.PROP_SHIP_ARRIVED.equals(name)) {
                FShip s = (FShip) evt.getNewValue();
                fireShipArrived(s, model == null ? null : model.getBerthById(s.getBerthId()));
            } else if (DefaultFHarborBasinModel.PROP_SHIP_DEPARTED.equals(name)) {
                fireShipDeparted((FShip) evt.getNewValue());
            }
            sceneDirty = true;
            repaint();
        }
    };

    // ==================================================================
    // Konstruktion
    // ==================================================================

    /** No-arg Konstruktor für den GUI-Builder: liefert direkt ein befülltes Beispiel-Becken. */
    public FHarborBasin() {
        setOpaque(false);
        setPreferredSize(new Dimension(880, 560));
        setDoubleBuffered(true);
        installMouse();
        setModel(DefaultFHarborBasinModel.demoModel());

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onTick();
            }
        });
        lastTickNanos = System.nanoTime();
        if (animated) {
            timer.start();
        }
    }

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart = e.getPoint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragStart = null;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!orbitEnabled || dragStart == null) {
                    return;
                }
                int dx = e.getX() - dragStart.x;
                int dy = e.getY() - dragStart.y;
                dragStart = e.getPoint();
                orbitYaw += dx * 0.006f;
                orbitPitch = clamp(orbitPitch + dy * 0.004f, minPitch, maxPitch);
                mousePoint = e.getPoint();
                sceneDirty = true;
                repaint();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mousePoint = e.getPoint();
                updateHover(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mousePoint = null;
                if (hoveredShip != null) {
                    hoveredShip = null;
                    fireShipHovered(null);
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                FShip hit = shipAt(e.getX(), e.getY());
                selectedShip = hit;
                fireShipSelected(hit);
                repaint();
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (!orbitEnabled) {
                    return;
                }
                distance = clamp(distance * (float) Math.pow(1.12, e.getWheelRotation()),
                        minDistance, maxDistance);
                sceneDirty = true;
                repaint();
            }
        });
    }

    // ==================================================================
    // Animationsschleife
    // ==================================================================

    private void onTick() {
        long now = System.nanoTime();
        float dt = (now - lastTickNanos) / 1_000_000_000f;
        lastTickNanos = now;
        if (dt <= 0f || dt > 0.25f) {
            dt = 0.016f;
        }

        time += dt;
        if (simulationEnabled && model != null) {
            model.tick(dt);
        }
        updateWakes(dt);

        if ((now - lastRenderNanos) / 1_000_000L >= frameIntervalMs) {
            sceneDirty = true;
        }
        repaint();
    }

    // ==================================================================
    // Weltgeometrie
    // ==================================================================

    private float halfBasinLength() {
        return basinLength * 0.5f;
    }

    /** Z-Koordinate, an der der Kai beginnt (Richtung Hafeneinfahrt bei -Z). */
    private float quayStartZ() {
        return -halfBasinLength() * 0.30f;
    }

    private float quayEndZ() {
        return halfBasinLength();
    }

    private int slotsPerSide() {
        if (model == null) {
            return 4;
        }
        int max = 0;
        for (int i = 0; i < model.getBerthCount(); i++) {
            max = Math.max(max, model.getBerth(i).getSlot() + 1);
        }
        return Math.max(1, max);
    }

    /** Mitte des Liegeplatzes entlang Z. */
    private float berthZ(FBerth berth) {
        float start = quayStartZ();
        float len = quayEndZ() - start;
        float slotLen = len / slotsPerSide();
        return start + (berth.getSlot() + 0.5f) * slotLen;
    }

    /** X-Koordinate, an der ein Schiff dieser Breite längsseits liegt. */
    private float berthX(FBerth berth, float beam) {
        return berth.getSide().getSign() * (basinWidth * 0.5f - beam * 0.5f - 0.55f);
    }

    /**
     * Blickpunkt der Kamera: Mitte der Kaianlage, leicht Richtung Hafeneinfahrt verschoben,
     * damit sowohl die Liegeplätze als auch ein Stück Fahrrinne im Bild bleiben.
     */
    private Vec3 sceneCenter() {
        float mid = (quayStartZ() + quayEndZ()) * 0.5f;
        return new Vec3(0f, quayHeight * 0.5f, mid - basinLength * 0.10f);
    }

    private float shipLength(FShip ship) {
        return 8f + 17f * (float) ship.getVolume();
    }

    private float shipBeam(FShip ship) {
        return shipLength(ship) * (0.155f + 0.05f * (1f - (float) ship.getVolume()));
    }

    private float shipHullDepth(FShip ship) {
        return shipBeam(ship) * 0.78f;
    }

    /** Tiefgang als Anteil der Seitenhöhe: leer ≈ 0.32, voll beladen ≈ 0.90. */
    private float shipDraftFraction(FShip ship) {
        return 0.32f + 0.58f * (float) ship.getUtilization();
    }

    private Vec3 cameraPosition() {
        float cp = (float) Math.cos(orbitPitch);
        float sp = (float) Math.sin(orbitPitch);
        float sy = (float) Math.sin(orbitYaw);
        float cy = (float) Math.cos(orbitYaw);
        Vec3 c = sceneCenter();
        return new Vec3(c.x + cp * sy * distance, c.y + sp * distance, c.z + cp * cy * distance);
    }

    /** Weltposition, Gierwinkel und Trimm eines Schiffs für den aktuellen Zustand. */
    private float[] shipPose(FShip ship) {
        FBerth berth = model == null ? null : model.getBerthById(ship.getBerthId());
        float beam = shipBeam(ship);
        float targetX = berth == null ? basinWidth * 0.5f - beam : berthX(berth, beam);
        float targetZ = berth == null ? 0f : berthZ(berth);
        float entranceZ = -halfBasinLength() - 22f;

        float p = ship.getVoyageProgress();
        float x;
        float z;
        if (ship.getState().isDocked()) {
            x = targetX;
            z = targetZ;
        } else if (p <= 0.55f) {
            float u = smoothstep(p / 0.55f);
            x = 0f;
            z = entranceZ + (targetZ - entranceZ) * u;
        } else {
            float u = smoothstep((p - 0.55f) / 0.45f);
            x = targetX * u;
            z = targetZ;
        }

        // Gierwinkel: einlaufend Bug nach +Z, auslaufend während des Ablegens um 180° gedreht.
        float yaw = 0f;
        if (ship.getState() == FShipState.DEPARTING) {
            float swing = clamp((1f - p) / 0.45f, 0f, 1f);
            yaw = (float) Math.PI * smoothstep(swing);
        }
        return new float[] { x, z, yaw };
    }

    private Mat4 shipMatrix(FShip ship, float x, float z, float yaw) {
        float hullDepth = shipHullDepth(ship);
        float lift = hullDepth * (1f - shipDraftFraction(ship));
        float wave = FHarborMeshFactory.waveHeight(x, z, time, waveAmplitude,
                (float) (2 * Math.PI) / Math.max(0.5f, waveLength));
        float bob = wave * 0.55f;
        float roll = (float) Math.sin(time * 0.85 + (x + z) * 0.12) * 0.017f;

        return Mat4.translation(x, lift + bob, z)
                .multiply(Mat4.rotationY(yaw))
                .multiply(Mat4.rotationZ(roll));
    }

    // ==================================================================
    // Szenenaufbau
    // ==================================================================

    private static final class Piece {
        final Mesh mesh;
        final Mat4 model;
        final PhongMaterial material;
        final boolean caster;

        Piece(Mesh mesh, Mat4 model, PhongMaterial material, boolean caster) {
            this.mesh = mesh;
            this.model = model;
            this.material = material;
            this.caster = caster;
        }
    }

    private List<Piece> buildScene() {
        List<Piece> pieces = new ArrayList<Piece>();

        // ---- Wasser
        float waterW = basinWidth + 2f * quayWidth + 110f;
        float waterD = basinLength + 120f;
        Mesh water = FHarborMeshFactory.waterGrid(waterW, waterD, waterCols, waterRows,
                animated ? time : 0f, waveAmplitude, waveLength);
        PhongMaterial waterMat = new PhongMaterial(waterColor, waterSpecularColor,
                0.50f, 0.55f, 0.45f, 190f);
        pieces.add(new Piece(water, Mat4.identity(), waterMat, false));

        // ---- Kais
        PhongMaterial quayMat = new PhongMaterial(quayColor, Color.WHITE, 0.45f, 0.85f, 0.10f, 12f);
        PhongMaterial edgeMat = new PhongMaterial(FColors.darken(quayEdgeColor, 0.25f),
                quayEdgeColor, 0.35f, 0.55f, 0.65f, 64f);
        float qStart = quayStartZ();
        float qEnd = quayEndZ();
        float qLen = qEnd - qStart;
        float qMidZ = (qStart + qEnd) * 0.5f;

        for (int s = -1; s <= 1; s += 2) {
            float outerX = s * (basinWidth * 0.5f + quayWidth * 0.5f);
            pieces.add(box(outerX, quayHeight * 0.5f, qMidZ, quayWidth, quayHeight, qLen, quayMat, true));
            // Kaikante als Akzentstreifen
            float edgeX = s * (basinWidth * 0.5f + 0.28f);
            pieces.add(box(edgeX, quayHeight + 0.05f, qMidZ, 0.55f, 0.14f, qLen, edgeMat, false));
            // Poller
            int bollards = Math.max(2, Math.round(qLen / 6f));
            for (int i = 0; i < bollards; i++) {
                float bz = qStart + (i + 0.5f) * (qLen / bollards);
                float bx = s * (basinWidth * 0.5f + 1.3f);
                pieces.add(box(bx, quayHeight + 0.32f, bz, 0.55f, 0.64f, 0.55f, quayMat, true));
            }
        }

        // ---- Kräne
        if (model != null) {
            for (int i = 0; i < model.getBerthCount(); i++) {
                addCranes(pieces, model.getBerth(i));
            }
        }

        // ---- Schiffe
        if (model != null) {
            for (int i = 0; i < model.getShipCount(); i++) {
                FShip ship = model.getShip(i);
                if (!ship.getState().isVisible()) {
                    continue;
                }
                addShip(pieces, ship);
            }
        }

        return pieces;
    }

    private Piece box(float cx, float cy, float cz, float sx, float sy, float sz,
                       PhongMaterial mat, boolean caster) {
        Mat4 m = Mat4.translation(cx, cy, cz).multiply(Mat4.scale(sx, sy, sz));
        return new Piece(FHarborMeshFactory.unitBox(), m, mat, caster);
    }

    private void addShip(List<Piece> pieces, FShip ship) {
        float len = shipLength(ship);
        float beam = shipBeam(ship);
        float hullDepth = shipHullDepth(ship);

        float[] pose = shipPose(ship);
        Mat4 shipM = shipMatrix(ship, pose[0], pose[1], pose[2]);

        Mesh hull = FHarborMeshFactory.hull(len, beam, hullDepth);
        Color hullColor = ship.getCategory().getHullColor();
        if (ship == selectedShip) {
            hullColor = FColors.lighten(hullColor, 0.22f);
        } else if (ship == hoveredShip) {
            hullColor = FColors.lighten(hullColor, 0.12f);
        }
        PhongMaterial hullMat = new PhongMaterial(hullColor, Color.WHITE, 0.22f, 0.72f, 0.45f, 42f);
        pieces.add(new Piece(hull, shipM, hullMat, true));

        // Aufbauten achtern
        PhongMaterial superMat = new PhongMaterial(superstructureColor, Color.WHITE,
                0.24f, 0.70f, 0.55f, 64f);
        float dhH = beam * 0.85f;
        float dhW = beam * 0.62f;
        float dhL = len * 0.14f;
        pieces.add(new Piece(FHarborMeshFactory.unitBox(),
                shipM.multiply(Mat4.translation(0f, dhH * 0.5f, -len * 0.30f))
                     .multiply(Mat4.scale(dhW, dhH, dhL)),
                superMat, true));
        // Brückendeck
        pieces.add(new Piece(FHarborMeshFactory.unitBox(),
                shipM.multiply(Mat4.translation(0f, dhH + beam * 0.16f, -len * 0.30f))
                     .multiply(Mat4.scale(dhW * 1.18f, beam * 0.32f, dhL * 0.62f)),
                superMat, true));
        // Schornstein in Kategoriefarbe
        PhongMaterial funnelMat = new PhongMaterial(ship.getCategory().getHullShadeColor(),
                Color.WHITE, 0.2f, 0.7f, 0.4f, 40f);
        pieces.add(new Piece(FHarborMeshFactory.unitBox(),
                shipM.multiply(Mat4.translation(0f, dhH + beam * 0.55f, -len * 0.335f))
                     .multiply(Mat4.scale(beam * 0.26f, beam * 0.52f, beam * 0.22f)),
                funnelMat, true));

        // Ladung an Deck: Stapel, deren Höhe die Auslastung spiegelt
        if (ship.getState() != FShipState.QUEUED && ship.getUtilization() > 0.25) {
            int stacks = 2 + Math.round((float) ship.getVolume() * 3f);
            float cargoH = beam * 0.30f * (0.4f + (float) ship.getUtilization());
            PhongMaterial cargoMat = new PhongMaterial(
                    FColors.darken(ship.getCategory().getHullColor(), 0.35f),
                    Color.WHITE, 0.2f, 0.72f, 0.25f, 20f);
            for (int i = 0; i < stacks; i++) {
                float t = (i + 0.5f) / stacks;
                float cz = -len * 0.16f + len * 0.52f * t;
                pieces.add(new Piece(FHarborMeshFactory.unitBox(),
                        shipM.multiply(Mat4.translation(0f, cargoH * 0.5f + 0.05f, cz))
                             .multiply(Mat4.scale(beam * 0.72f, cargoH, len * 0.42f / stacks)),
                        cargoMat, true));
            }
        }
    }

    private void addCranes(List<Piece> pieces, FBerth berth) {
        if (berth.getCraneCount() <= 0 || !berth.isActive()) {
            return;
        }
        int sign = berth.getSide().getSign();
        float bz = berthZ(berth);
        float slotLen = (quayEndZ() - quayStartZ()) / slotsPerSide();

        FShip docked = shipAtBerth(berth);
        boolean handling = docked != null && docked.getState().isHandling();

        PhongMaterial structMat = new PhongMaterial(craneColor, Color.WHITE, 0.28f, 0.75f, 0.30f, 26f);
        PhongMaterial accentMat = new PhongMaterial(craneAccentColor, Color.WHITE, 0.25f, 0.6f, 0.7f, 70f);

        float topY = quayHeight + craneHeight;
        float legInner = sign * (basinWidth * 0.5f + 1.2f);
        float legOuter = sign * (basinWidth * 0.5f + quayWidth * 0.55f);
        float boomTip = sign * (basinWidth * 0.5f - craneReach);

        for (int c = 0; c < berth.getCraneCount(); c++) {
            float offset = (berth.getCraneCount() == 1)
                    ? 0f
                    : (-0.5f + c / (float) (berth.getCraneCount() - 1)) * slotLen * 0.52f;
            float cz = bz + offset;
            float seed = (berth.getSlot() * 2.7f + c * 1.31f + sign * 0.9f);

            // Portalbeine (4 Stück, schlank)
            for (int lx = 0; lx < 2; lx++) {
                float x = lx == 0 ? legInner : legOuter;
                for (int lz = -1; lz <= 1; lz += 2) {
                    pieces.add(box(x, quayHeight + craneHeight * 0.5f, cz + lz * 1.15f,
                            0.42f, craneHeight, 0.42f, structMat, true));
                }
            }
            // Querträger unten (Portalriegel)
            pieces.add(box((legInner + legOuter) * 0.5f, quayHeight + craneHeight * 0.93f, cz,
                    Math.abs(legOuter - legInner) + 0.5f, 0.36f, 2.6f, structMat, true));

            // Ausleger: von der Auslegerspitze über dem Wasser bis hinter das Außenbein.
            // Bewusst schlank gehalten — aus der Vogelperspektive würde ein breiter Träger
            // sonst die Schiffe darunter komplett verdecken.
            float beamCx = (boomTip + legOuter) * 0.5f;
            float beamW = Math.abs(legOuter - boomTip) + 0.8f;
            pieces.add(box(beamCx, topY, cz, beamW, 0.55f, 0.78f, structMat, true));
            // Akzent nur an der Auslegerspitze, nicht über die ganze Länge
            float tipCx = boomTip + (legInner - boomTip) * 0.16f;
            pieces.add(box(tipCx, topY + 0.34f, cz,
                    Math.abs(legInner - boomTip) * 0.32f, 0.16f, 0.82f, accentMat, false));

            // Maschinenhaus
            pieces.add(box(legOuter, topY + 1.05f, cz, 2.2f, 1.5f, 2.0f, structMat, true));

            // Laufkatze + Hubwerk
            float cycle = handling ? frac(time * 0.22f + seed * 0.17f) : 0f;
            float trolleyU = handling ? (0.5f - 0.5f * (float) Math.cos(2 * Math.PI * cycle)) : 0.12f;
            float drop = handling ? (0.5f + 0.5f * (float) Math.cos(4 * Math.PI * cycle)) : 0.06f;

            float trolleyX = boomTip + (legInner - boomTip) * trolleyU;
            pieces.add(box(trolleyX, topY - 0.55f, cz, 1.1f, 0.55f, 1.0f, accentMat, true));

            float hoistTop = topY - 0.95f;
            float hoistBottom = hoistTop - drop * (hoistTop - (quayHeight + 1.4f));
            float ropeLen = Math.max(0.2f, hoistTop - hoistBottom);
            pieces.add(box(trolleyX, hoistBottom + ropeLen * 0.5f, cz,
                    0.12f, ropeLen, 0.12f, structMat, false));
            pieces.add(box(trolleyX, hoistBottom, cz, 1.9f, 0.26f, 1.1f, accentMat, true));
        }
    }

    private FShip shipAtBerth(FBerth berth) {
        if (model == null) {
            return null;
        }
        for (int i = 0; i < model.getShipCount(); i++) {
            FShip s = model.getShip(i);
            if (berth.getId().equals(s.getBerthId()) && s.getState().isDocked()) {
                return s;
            }
        }
        return null;
    }

    // ==================================================================
    // 3D-Pass
    // ==================================================================

    private void render3D(int compW, int compH) {
        int w = (int) clamp(compW * renderScale, 96, maxRenderWidth);
        int h = Math.max(72, Math.round(w * compH / (float) compW));

        if (frameBuffer == null || frameBuffer.getWidth() != w || frameBuffer.getHeight() != h) {
            frameBuffer = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            zBuffer = new float[w * h];
        }

        Graphics2D bg = frameBuffer.createGraphics();
        bg.setPaint(new GradientPaint(0, 0, skyTopColor, 0, h, skyBottomColor));
        bg.fillRect(0, 0, w, h);
        bg.dispose();
        Rasterizer.clearZBuffer(zBuffer);

        Vec3 center = sceneCenter();
        Vec3 cam = cameraPosition();
        Mat4 view = Mat4.lookAt(cam, center, UP);
        Mat4 proj = Mat4.perspective((float) Math.toRadians(fovDegrees), w / (float) h, 0.8f, 500f);

        List<Piece> pieces = buildScene();

        // ---- Schattenpass
        List<ShadowMap> shadowMaps = null;
        // Hoher Sonnenstand (~68°): flachere Schatten, damit die Kais nicht komplett im
        // Schlagschatten ihrer eigenen Kräne verschwinden.
        Vec3 lightOffset = new Vec3(34f, 94f, 26f);
        Vec3 lightPos = center.add(lightOffset);
        if (shadowsEnabled) {
            List<SceneNode> casters = new ArrayList<SceneNode>();
            for (int i = 0; i < pieces.size(); i++) {
                Piece p = pieces.get(i);
                if (p.caster) {
                    casters.add(new SceneNode(p.mesh, p.model));
                }
            }
            Mat4 lightView = Mat4.lookAt(lightPos, center, UP);
            float span = Math.max(basinLength, basinWidth + 2 * quayWidth) * 0.68f;
            float dist = lightOffset.length();
            float fov = 2f * (float) Math.atan(span / dist);
            Mat4 lightProj = Mat4.perspective(fov, 1f, dist * 0.2f, dist * 3.0f);
            shadowMaps = new ArrayList<ShadowMap>();
            shadowMaps.add(ShadowMap.render(casters, lightView, lightProj, shadowMapSize, shadowMapSize));
        }

        List<PointLight> lights = new ArrayList<PointLight>();
        lights.add(new PointLight(lightPos, new Color(0xFF, 0xF4, 0xDE), 1.55f, 1f, 0f, 0f));
        lights.add(new PointLight(center.add(new Vec3(-62f, 28f, -52f)), accentColor,
                0.40f, 1f, 0f, 0f));
        List<ShadowMap> shadowsForFirstLight = null;
        if (shadowMaps != null) {
            shadowsForFirstLight = new ArrayList<ShadowMap>(shadowMaps);
            shadowsForFirstLight.add(null); // zweites Licht wirft keine Schatten
        }

        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            PhongShader shader = new PhongShader(p.material, cam, lights,
                    shadowsForFirstLight, ambientColor, ambientIntensity);
            Rasterizer.render(p.mesh, p.model, view, proj, frameBuffer, zBuffer, shader);
        }

        computeShipScreenBounds(view, proj, w, h, compW, compH);
        lastRenderNanos = System.nanoTime();
        sceneDirty = false;
    }

    /** Bildschirmrechtecke der Schiffe für Hover/Selektion und Beschriftungen. */
    private void computeShipScreenBounds(Mat4 view, Mat4 proj, int bufW, int bufH,
                                          int compW, int compH) {
        shipRects.clear();
        shipDepth.clear();
        shipAnchor.clear();
        if (model == null) {
            return;
        }
        float scaleX = compW / (float) bufW;
        float scaleY = compH / (float) bufH;
        Mat4 viewProj = proj.multiply(view);

        for (int i = 0; i < model.getShipCount(); i++) {
            FShip ship = model.getShip(i);
            if (!ship.getState().isVisible()) {
                continue;
            }
            float len = shipLength(ship);
            float beam = shipBeam(ship);
            float hullDepth = shipHullDepth(ship);
            float[] pose = shipPose(ship);
            Mat4 m = shipMatrix(ship, pose[0], pose[1], pose[2]);

            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            float depthSum = 0f;
            int counted = 0;
            float top = beam * 1.4f;

            for (int c = 0; c < 8; c++) {
                float lx = ((c & 1) == 0 ? -1 : 1) * beam * 0.5f;
                float ly = ((c & 2) == 0 ? -hullDepth : top);
                float lz = ((c & 4) == 0 ? -1 : 1) * len * 0.5f;
                Vec3 world = m.transform(new Vec3(lx, ly, lz), 1f).toVec3PerspectiveDivide();
                Vec4 clip = viewProj.transform(world, 1f);
                if (clip.w <= 0.001f) {
                    continue;
                }
                Vec3 ndc = clip.toVec3PerspectiveDivide();
                float sx = (ndc.x * 0.5f + 0.5f) * bufW * scaleX;
                float sy = (1f - (ndc.y * 0.5f + 0.5f)) * bufH * scaleY;
                minX = Math.min(minX, sx);
                maxX = Math.max(maxX, sx);
                minY = Math.min(minY, sy);
                maxY = Math.max(maxY, sy);
                depthSum += clip.w;
                counted++;
            }
            if (counted == 0) {
                continue;
            }
            shipRects.put(ship.getId(), new Rectangle2D.Float(minX, minY, maxX - minX, maxY - minY));
            shipDepth.put(ship.getId(), Float.valueOf(depthSum / counted));

            Vec3 anchorWorld = m.transform(new Vec3(0f, beam * 1.5f, 0f), 1f).toVec3PerspectiveDivide();
            Vec4 ac = viewProj.transform(anchorWorld, 1f);
            if (ac.w > 0.001f) {
                Vec3 nd = ac.toVec3PerspectiveDivide();
                shipAnchor.put(ship.getId(), new Point2D.Float(
                        (nd.x * 0.5f + 0.5f) * bufW * scaleX,
                        (1f - (nd.y * 0.5f + 0.5f)) * bufH * scaleY));
            }
        }
    }

    // ==================================================================
    // Bugwellen-Partikel
    // ==================================================================

    private static final class Wake {
        float x, z, vx, vz, age, life, size;
    }

    private void updateWakes(float dt) {
        if (!wakeEnabled) {
            wakes.clear();
            return;
        }
        for (int i = wakes.size() - 1; i >= 0; i--) {
            Wake w = wakes.get(i);
            w.age += dt;
            w.x += w.vx * dt;
            w.z += w.vz * dt;
            if (w.age >= w.life) {
                wakes.remove(i);
            }
        }
        if (model == null || !animated) {
            return;
        }
        for (int i = 0; i < model.getShipCount(); i++) {
            FShip ship = model.getShip(i);
            if (!ship.getState().isMoving()) {
                continue;
            }
            float len = shipLength(ship);
            float beam = shipBeam(ship);
            float[] pose = shipPose(ship);
            float yaw = pose[2];
            float bowLocalZ = len * 0.48f;
            float bx = pose[0] + (float) Math.sin(yaw) * bowLocalZ;
            float bz = pose[1] + (float) Math.cos(yaw) * bowLocalZ;
            float dirX = (float) Math.sin(yaw);
            float dirZ = (float) Math.cos(yaw);

            for (int side = -1; side <= 1; side += 2) {
                Wake w = new Wake();
                w.x = bx - dirX * 0.4f + (-dirZ) * side * beam * 0.35f;
                w.z = bz - dirZ * 0.4f + (dirX) * side * beam * 0.35f;
                w.vx = (-dirZ) * side * 2.2f - dirX * 1.4f;
                w.vz = (dirX) * side * 2.2f - dirZ * 1.4f;
                w.life = 2.4f;
                w.size = beam * 0.30f;
                wakes.add(w);
            }
            if (wakes.size() > 420) {
                wakes.subList(0, wakes.size() - 420).clear();
            }
        }
    }

    // ==================================================================
    // Zeichnen
    // ==================================================================

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (sceneDirty || frameBuffer == null) {
            render3D(w, h);
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.drawImage(frameBuffer, 0, 0, w, h, null);

        drawWakes(g2, w, h);
        drawShipMarkers(g2);
        drawHeader(g2, w);
        if (legendVisible) {
            drawLegend(g2, h);
        }
        if (tooltipEnabled && hoveredShip != null && mousePoint != null) {
            drawTooltip(g2, hoveredShip, mousePoint.x, mousePoint.y, w, h);
        }

        g2.dispose();
    }

    private void drawWakes(Graphics2D g2, int w, int h) {
        if (wakes.isEmpty() || frameBuffer == null) {
            return;
        }
        // Exakt dieselbe Projektion wie der 3D-Pass (Seitenverhältnis des Puffers, nicht der
        // Komponente) — sonst driften Partikel gegenüber den Schiffen ab.
        Vec3 cam = cameraPosition();
        Mat4 view = Mat4.lookAt(cam, sceneCenter(), UP);
        Mat4 proj = Mat4.perspective((float) Math.toRadians(fovDegrees),
                frameBuffer.getWidth() / (float) frameBuffer.getHeight(), 0.8f, 500f);
        Mat4 viewProj = proj.multiply(view);

        for (int i = 0; i < wakes.size(); i++) {
            Wake wk = wakes.get(i);
            float t = wk.age / wk.life;
            Vec4 clip = viewProj.transform(new Vec3(wk.x, 0.06f, wk.z), 1f);
            if (clip.w <= 0.001f) {
                continue;
            }
            Vec3 nd = clip.toVec3PerspectiveDivide();
            float sx = (nd.x * 0.5f + 0.5f) * w;
            float sy = (1f - (nd.y * 0.5f + 0.5f)) * h;
            float r = (wk.size * (0.6f + t * 1.9f)) * (h * 0.9f / Math.max(1f, clip.w));
            int alpha = (int) (150 * (1f - t) * (1f - t));
            if (alpha <= 2 || r < 0.5f) {
                continue;
            }
            g2.setColor(new Color(0xE6, 0xF7, 0xFF, alpha));
            g2.fill(new Ellipse2D.Float(sx - r, sy - r * 0.45f, r * 2f, r * 0.9f));
        }
    }

    private void drawShipMarkers(Graphics2D g2) {
        if (model == null) {
            return;
        }
        Font caption = typography.getFont(FFontRole.CAPTION);
        g2.setFont(caption);

        for (int i = 0; i < model.getShipCount(); i++) {
            FShip ship = model.getShip(i);
            Rectangle2D.Float r = shipRects.get(ship.getId());
            if (r == null) {
                continue;
            }
            boolean isSel = ship == selectedShip;
            boolean isHov = ship == hoveredShip;

            if (isSel || isHov) {
                float pulse = isSel ? (0.55f + 0.45f * (float) Math.sin(time * 3.2)) : 0.55f;
                Color c = isSel ? accentColor : FColors.withAlpha(accentColor, 150);
                g2.setStroke(new BasicStroke(isSel ? 1.8f : 1.2f));
                g2.setColor(FColors.withAlpha(c, (int) (110 + 120 * pulse)));
                float pad = 4f;
                Shape box = new RoundRectangle2D.Float(r.x - pad, r.y - pad,
                        r.width + 2 * pad, r.height + 2 * pad, 10f, 10f);
                g2.draw(box);
                // Eckwinkel
                g2.setStroke(new BasicStroke(2.2f));
                drawCorners(g2, r.x - pad, r.y - pad, r.width + 2 * pad, r.height + 2 * pad, 8f);
            }

            if (labelsVisible && (ship.getState().isDocked() || isHov || isSel)) {
                Point2D.Float a = shipAnchor.get(ship.getId());
                if (a != null) {
                    String label = ship.getName();
                    int tw = g2.getFontMetrics().stringWidth(label);
                    float lx = a.x - tw * 0.5f;
                    float ly = a.y;
                    g2.setColor(FColors.withAlpha(panelColor, 190));
                    g2.fill(new RoundRectangle2D.Float(lx - 6, ly - 12, tw + 12, 17, 8, 8));
                    g2.setColor(FColors.withAlpha(ship.getCategory().getHullColor(), 220));
                    g2.fill(new RoundRectangle2D.Float(lx - 4, ly - 10, 2.5f, 13, 2, 2));
                    g2.setColor(textColor);
                    g2.drawString(label, lx + 2, ly);
                }
            }
        }
    }

    private void drawCorners(Graphics2D g2, float x, float y, float w, float h, float len) {
        g2.drawLine((int) x, (int) y, (int) (x + len), (int) y);
        g2.drawLine((int) x, (int) y, (int) x, (int) (y + len));
        g2.drawLine((int) (x + w), (int) y, (int) (x + w - len), (int) y);
        g2.drawLine((int) (x + w), (int) y, (int) (x + w), (int) (y + len));
        g2.drawLine((int) x, (int) (y + h), (int) (x + len), (int) (y + h));
        g2.drawLine((int) x, (int) (y + h), (int) x, (int) (y + h - len));
        g2.drawLine((int) (x + w), (int) (y + h), (int) (x + w - len), (int) (y + h));
        g2.drawLine((int) (x + w), (int) (y + h), (int) (x + w), (int) (y + h - len));
    }

    private void drawHeader(Graphics2D g2, int w) {
        int docked = 0;
        int moving = 0;
        int queued = 0;
        double load = 0;
        if (model != null) {
            for (int i = 0; i < model.getShipCount(); i++) {
                FShipState st = model.getShip(i).getState();
                if (st.isDocked()) {
                    docked++;
                    load += model.getShip(i).getUtilization();
                } else if (st.isMoving()) {
                    moving++;
                } else {
                    queued++;
                }
            }
        }
        int berths = model == null ? 0 : model.getBerthCount();
        float occupancy = berths == 0 ? 0f : docked / (float) berths;

        g2.setFont(typography.getFont(FFontRole.TITLE));
        g2.setColor(textColor);
        g2.drawString(title, 18, 30);

        g2.setFont(typography.getFont(FFontRole.CAPTION));
        g2.setColor(mutedTextColor);
        String line = "Belegung " + Math.round(occupancy * 100) + " %   ·   "
                + docked + " am Kai   ·   " + moving + " in Fahrt   ·   " + queued + " auf Reede";
        g2.drawString(line, 18, 48);

        // Belegungsbalken im Glas-Look
        float bw = Math.min(230f, w * 0.28f);
        float bx = 18f;
        float by = 56f;
        g2.setColor(FColors.withAlpha(panelColor, 210));
        g2.fill(new RoundRectangle2D.Float(bx, by, bw, 7f, 7f, 7f));
        Color fill = occupancy > 0.85f ? dangerColor : accentColor;
        g2.setPaint(new GradientPaint(bx, by, FColors.darken(fill, 0.25f),
                bx + bw, by, FColors.lighten(fill, 0.15f)));
        g2.fill(new RoundRectangle2D.Float(bx, by, Math.max(4f, bw * occupancy), 7f, 7f, 7f));
        g2.setColor(FColors.withAlpha(Color.WHITE, 40));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Float(bx, by, bw, 7f, 7f, 7f));
    }

    private void drawLegend(Graphics2D g2, int h) {
        FShipCategory[] cats = FShipCategory.values();
        g2.setFont(typography.getFont(FFontRole.CAPTION));
        int lineH = 18;
        int padding = 12;
        int boxW = 148;
        int boxH = padding * 2 + lineH * cats.length + 4;
        int x = 18;
        int y = h - boxH - 18;

        g2.setColor(FColors.withAlpha(panelColor, 205));
        g2.fill(new RoundRectangle2D.Float(x, y, boxW, boxH, 14, 14));
        g2.setColor(FColors.withAlpha(accentColor, 70));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Float(x, y, boxW, boxH, 14, 14));

        for (int i = 0; i < cats.length; i++) {
            int cy = y + padding + i * lineH + 10;
            g2.setColor(cats[i].getHullColor());
            g2.fill(new RoundRectangle2D.Float(x + padding, cy - 8, 16, 9, 4, 4));
            g2.setColor(FColors.withAlpha(cats[i].getHullShadeColor(), 220));
            g2.fill(new RoundRectangle2D.Float(x + padding, cy - 1, 16, 3, 2, 2));
            g2.setColor(textColor);
            g2.drawString(cats[i].getLabel(), x + padding + 24, cy + 1);
        }
    }

    private void drawTooltip(Graphics2D g2, FShip ship, int mx, int my, int w, int h) {
        String[] lines = {
            ship.getCategory().getLabel() + "  ·  " + ship.getState().getLabel(),
            "Datenmenge   " + Math.round(ship.getVolume() * 100) + " %",
            "Auslastung   " + Math.round(ship.getUtilization() * 100) + " %",
            "Durchsatz    " + Math.round(ship.getThroughput()) + " E/h",
            ship.getBerthId() == null ? "Kein Liegeplatz" : ("Liegeplatz " + ship.getBerthId())
        };
        String head = ship.getName();

        Font headFont = typography.getFont(FFontRole.LABEL).deriveFont(Font.BOLD);
        Font bodyFont = typography.getFont(FFontRole.CAPTION);

        g2.setFont(headFont);
        int tw = g2.getFontMetrics().stringWidth(head);
        g2.setFont(bodyFont);
        for (int i = 0; i < lines.length; i++) {
            tw = Math.max(tw, g2.getFontMetrics().stringWidth(lines[i]));
        }
        if (ship.getDetail() != null) {
            tw = Math.max(tw, g2.getFontMetrics().stringWidth(ship.getDetail()));
        }

        int pad = 12;
        int lineH = 15;
        int bw = tw + pad * 2 + 6;
        int bh = pad * 2 + 20 + lineH * lines.length + (ship.getDetail() != null ? lineH : 0);
        int x = Math.min(mx + 18, w - bw - 10);
        int y = Math.min(my + 14, h - bh - 10);
        x = Math.max(8, x);
        y = Math.max(8, y);

        // Schatten
        g2.setColor(new Color(0, 0, 0, 110));
        g2.fill(new RoundRectangle2D.Float(x + 3, y + 4, bw, bh, 16, 16));
        // Glaskörper
        g2.setPaint(new GradientPaint(x, y, FColors.withAlpha(FColors.lighten(panelColor, 0.10f), 242),
                x, y + bh, FColors.withAlpha(panelColor, 240)));
        g2.fill(new RoundRectangle2D.Float(x, y, bw, bh, 16, 16));
        // Rim
        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(FColors.withAlpha(ship.getCategory().getHullColor(), 170));
        g2.draw(new RoundRectangle2D.Float(x, y, bw, bh, 16, 16));
        // Shine
        g2.setColor(FColors.withAlpha(Color.WHITE, 22));
        g2.fill(new RoundRectangle2D.Float(x + 1, y + 1, bw - 2, bh * 0.34f, 14, 14));

        int ty = y + pad + 12;
        g2.setFont(headFont);
        g2.setColor(textColor);
        g2.drawString(head, x + pad, ty);
        ty += 8;

        g2.setColor(FColors.withAlpha(ship.getCategory().getHullColor(), 200));
        g2.fillRect(x + pad, ty - 2, bw - pad * 2, 1);

        g2.setFont(bodyFont);
        ty += lineH;
        for (int i = 0; i < lines.length; i++) {
            g2.setColor(i == 0 ? FColors.withAlpha(accentColor, 235) : textColor);
            g2.drawString(lines[i], x + pad, ty);
            ty += lineH;
        }
        if (ship.getDetail() != null) {
            g2.setColor(mutedTextColor);
            g2.drawString(ship.getDetail(), x + pad, ty);
        }
    }

    // ==================================================================
    // Picking
    // ==================================================================

    private void updateHover(int x, int y) {
        FShip hit = shipAt(x, y);
        if (hit != hoveredShip) {
            hoveredShip = hit;
            fireShipHovered(hit);
            sceneDirty = true;
        }
        repaint();
    }

    /** Nächstliegendes Schiff, dessen projizierte Hülle den Punkt enthält, oder {@code null}. */
    public FShip shipAt(int x, int y) {
        if (model == null) {
            return null;
        }
        FShip best = null;
        float bestDepth = Float.MAX_VALUE;
        for (int i = 0; i < model.getShipCount(); i++) {
            FShip ship = model.getShip(i);
            Rectangle2D.Float r = shipRects.get(ship.getId());
            if (r == null || !r.contains(x, y)) {
                continue;
            }
            Float d = shipDepth.get(ship.getId());
            float dv = d == null ? Float.MAX_VALUE : d.floatValue();
            if (dv < bestDepth) {
                bestDepth = dv;
                best = ship;
            }
        }
        return best;
    }

    // ==================================================================
    // Listener
    // ==================================================================

    public void addHarborBasinListener(FHarborBasinListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeHarborBasinListener(FHarborBasinListener l) {
        listeners.remove(l);
    }

    private void fireShipHovered(FShip s) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).shipHovered(s);
        }
    }

    private void fireShipSelected(FShip s) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).shipSelected(s);
        }
    }

    private void fireShipArrived(FShip s, FBerth b) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).shipArrived(s, b);
        }
    }

    private void fireShipDeparted(FShip s) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).shipDeparted(s);
        }
    }

    // ==================================================================
    // Properties
    // ==================================================================

    public FHarborBasinModel getModel() {
        return model;
    }

    public void setModel(FHarborBasinModel m) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = m;
        if (m != null) {
            m.addPropertyChangeListener(modelListener);
        }
        hoveredShip = null;
        selectedShip = null;
        shipRects.clear();
        sceneDirty = true;
        repaint();
    }

    public FShip getSelectedShip() {
        return selectedShip;
    }

    public void setSelectedShip(FShip ship) {
        this.selectedShip = ship;
        sceneDirty = true;
        repaint();
    }

    public FShip getHoveredShip() {
        return hoveredShip;
    }

    public boolean isAnimated() {
        return animated;
    }

    /** Schaltet Wellen, Fahrt, Kräne und Partikel ab (Timer stoppt, CPU frei). */
    public void setAnimated(boolean b) {
        this.animated = b;
        if (timer != null) {
            if (b) {
                lastTickNanos = System.nanoTime();
                timer.start();
            } else {
                timer.stop();
            }
        }
        sceneDirty = true;
        repaint();
    }

    public boolean isSimulationEnabled() {
        return simulationEnabled;
    }

    /** Ob {@link FHarborBasinModel#tick(float)} getriggert wird (Verkehrs-Zustandsmaschine). */
    public void setSimulationEnabled(boolean b) {
        this.simulationEnabled = b;
    }

    public boolean isShadowsEnabled() {
        return shadowsEnabled;
    }

    public void setShadowsEnabled(boolean b) {
        this.shadowsEnabled = b;
        sceneDirty = true;
        repaint();
    }

    public int getShadowMapSize() {
        return shadowMapSize;
    }

    public void setShadowMapSize(int v) {
        this.shadowMapSize = Math.max(128, Math.min(2048, v));
        sceneDirty = true;
        repaint();
    }

    public float getRenderScale() {
        return renderScale;
    }

    /** Auflösung des 3D-Puffers relativ zur Komponentengröße (0.25..1.5). */
    public void setRenderScale(float v) {
        this.renderScale = clamp(v, 0.25f, 1.5f);
        frameBuffer = null;
        sceneDirty = true;
        repaint();
    }

    public int getMaxRenderWidth() {
        return maxRenderWidth;
    }

    public void setMaxRenderWidth(int v) {
        this.maxRenderWidth = Math.max(160, v);
        frameBuffer = null;
        sceneDirty = true;
        repaint();
    }

    public int getFrameIntervalMs() {
        return frameIntervalMs;
    }

    /** Mindestabstand zweier 3D-Pässe in ms — begrenzt die CPU-Last des Rasterizers. */
    public void setFrameIntervalMs(int v) {
        this.frameIntervalMs = Math.max(0, v);
    }

    public float getOrbitYaw() {
        return orbitYaw;
    }

    public void setOrbitYaw(float v) {
        this.orbitYaw = v;
        sceneDirty = true;
        repaint();
    }

    public float getOrbitPitch() {
        return orbitPitch;
    }

    public void setOrbitPitch(float v) {
        this.orbitPitch = clamp(v, minPitch, maxPitch);
        sceneDirty = true;
        repaint();
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float v) {
        this.distance = clamp(v, minDistance, maxDistance);
        sceneDirty = true;
        repaint();
    }

    public float getFovDegrees() {
        return fovDegrees;
    }

    public void setFovDegrees(float v) {
        this.fovDegrees = clamp(v, 12f, 90f);
        sceneDirty = true;
        repaint();
    }

    public boolean isOrbitEnabled() {
        return orbitEnabled;
    }

    public void setOrbitEnabled(boolean b) {
        this.orbitEnabled = b;
    }

    public float getBasinWidth() {
        return basinWidth;
    }

    public void setBasinWidth(float v) {
        this.basinWidth = Math.max(8f, v);
        sceneDirty = true;
        repaint();
    }

    public float getBasinLength() {
        return basinLength;
    }

    public void setBasinLength(float v) {
        this.basinLength = Math.max(12f, v);
        sceneDirty = true;
        repaint();
    }

    public float getQuayWidth() {
        return quayWidth;
    }

    public void setQuayWidth(float v) {
        this.quayWidth = Math.max(2f, v);
        sceneDirty = true;
        repaint();
    }

    public float getQuayHeight() {
        return quayHeight;
    }

    public void setQuayHeight(float v) {
        this.quayHeight = Math.max(0.2f, v);
        sceneDirty = true;
        repaint();
    }

    public float getCraneHeight() {
        return craneHeight;
    }

    public void setCraneHeight(float v) {
        this.craneHeight = Math.max(2f, v);
        sceneDirty = true;
        repaint();
    }

    public float getCraneReach() {
        return craneReach;
    }

    public void setCraneReach(float v) {
        this.craneReach = Math.max(1f, v);
        sceneDirty = true;
        repaint();
    }

    public float getWaveAmplitude() {
        return waveAmplitude;
    }

    public void setWaveAmplitude(float v) {
        this.waveAmplitude = Math.max(0f, v);
        sceneDirty = true;
        repaint();
    }

    public float getWaveLength() {
        return waveLength;
    }

    public void setWaveLength(float v) {
        this.waveLength = Math.max(1f, v);
        sceneDirty = true;
        repaint();
    }

    public int getWaterCols() {
        return waterCols;
    }

    public void setWaterCols(int v) {
        this.waterCols = Math.max(4, Math.min(200, v));
        sceneDirty = true;
        repaint();
    }

    public int getWaterRows() {
        return waterRows;
    }

    public void setWaterRows(int v) {
        this.waterRows = Math.max(4, Math.min(200, v));
        sceneDirty = true;
        repaint();
    }

    public boolean isLegendVisible() {
        return legendVisible;
    }

    public void setLegendVisible(boolean b) {
        this.legendVisible = b;
        repaint();
    }

    public boolean isLabelsVisible() {
        return labelsVisible;
    }

    public void setLabelsVisible(boolean b) {
        this.labelsVisible = b;
        repaint();
    }

    public boolean isTooltipEnabled() {
        return tooltipEnabled;
    }

    public void setTooltipEnabled(boolean b) {
        this.tooltipEnabled = b;
        repaint();
    }

    public boolean isWakeEnabled() {
        return wakeEnabled;
    }

    public void setWakeEnabled(boolean b) {
        this.wakeEnabled = b;
        repaint();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String t) {
        this.title = t == null ? "" : t;
        repaint();
    }

    public Color getWaterColor() {
        return waterColor;
    }

    public void setWaterColor(Color c) {
        this.waterColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getSkyTopColor() {
        return skyTopColor;
    }

    public void setSkyTopColor(Color c) {
        this.skyTopColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getSkyBottomColor() {
        return skyBottomColor;
    }

    public void setSkyBottomColor(Color c) {
        this.skyBottomColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getQuayColor() {
        return quayColor;
    }

    public void setQuayColor(Color c) {
        this.quayColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getQuayEdgeColor() {
        return quayEdgeColor;
    }

    public void setQuayEdgeColor(Color c) {
        this.quayEdgeColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getCraneColor() {
        return craneColor;
    }

    public void setCraneColor(Color c) {
        this.craneColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getCraneAccentColor() {
        return craneAccentColor;
    }

    public void setCraneAccentColor(Color c) {
        this.craneAccentColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getAccentColor() {
        return accentColor;
    }

    public void setAccentColor(Color c) {
        this.accentColor = c;
        repaint();
    }

    public Color getAmbientColor() {
        return ambientColor;
    }

    public void setAmbientColor(Color c) {
        this.ambientColor = c;
        sceneDirty = true;
        repaint();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float v) {
        this.ambientIntensity = clamp(v, 0f, 2f);
        sceneDirty = true;
        repaint();
    }

    public Color getTextColor() {
        return textColor;
    }

    public void setTextColor(Color c) {
        this.textColor = c;
        repaint();
    }

    public Color getPanelColor() {
        return panelColor;
    }

    public void setPanelColor(Color c) {
        this.panelColor = c;
        repaint();
    }

    /** Typografie-Konfiguration des F-Stils (Familie, Skala, Tracking). */
    public FTypography getTypography() {
        return typography;
    }

    // ==================================================================
    // Hilfsfunktionen
    // ==================================================================

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static float smoothstep(float t) {
        if (t <= 0f) {
            return 0f;
        }
        if (t >= 1f) {
            return 1f;
        }
        return t * t * (3f - 2f * t);
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }
}
