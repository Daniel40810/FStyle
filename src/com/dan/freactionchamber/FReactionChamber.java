package com.dan.freactionchamber;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.SceneNode;
import com.dan.rayphong.ShadowMap;
import com.dan.rayphong.ShadowSource;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <h2>FReactionChamber — 3D-Chemielabor-Dashboard</h2>
 *
 * <p>Mehrere <b>echt dreidimensional gerenderte</b> Reagenzgläser stehen in einem beleuchteten
 * Gestell auf einer Labortisch-Ebene. Die <b>Flüssigkeitshöhe</b> entspricht dem Datenwert, die
 * <b>Flüssigkeitsfarbe</b> der {@link FTubeCategory}. Licht bricht sich in den Glaswänden
 * (Fresnel-Transparenz), die Gläser werfen Schatten auf den Tisch, und bei jedem Wertwechsel
 * schwappt die Flüssigkeit mit Overshoot nach oben und blubbert.</p>
 *
 * <p>Im Gegensatz zum 2D-Vorbild {@code ReagenzglasBar} wird hier nichts gemalt, sondern
 * gerendert: die komplette Geometrie geht durch den Software-Rasterizer aus
 * {@link com.dan.rayphong} mit vollem Phong-Shading, Punktlichtern und Shadow-Mapping.</p>
 *
 * <h3>Zwei-Pass-Rendering (Glas)</h3>
 * Der {@link Rasterizer} beherrscht kein Alpha-Blending. Deshalb läuft das Bild in zwei Pässen:
 * <ol>
 *   <li><b>Opaker Pass</b> — Tisch, Gestell, Flüssigkeiten, Schaum, Blasen in Bild A mit Z-Buffer A.</li>
 *   <li><b>Glas-Pass</b> — nur die Glaswände in Bild B mit eigenem Z-Buffer B, gerendert vom
 *       {@link FGlassShader}, der pro Pixel einen Fresnel-abhängigen <i>Alphawert</i> zurückgibt.</li>
 * </ol>
 * Anschließend wird B über A komponiert. Der Rasterizer bleibt dadurch unangetastet.
 *
 * <h3>Interaktion</h3>
 * Ziehen dreht die Kamera, das Mausrad zoomt, ein Klick wählt ein Glas aus und öffnet ein
 * Glas-Overlay mit Label, Wert und Kategorie.
 *
 * <p>Java 8 kompatibel. JavaBean-tauglich: public no-arg Konstruktor, Getter/Setter für alle
 * Properties, keine externen Assets.</p>
 *
 * @see FReactionChamberModel
 * @see FReactionChamberStyler
 * @see FTubeCategory
 */
public class FReactionChamber extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final float FOV_Y_DEG = 42f;
    private static final float NEAR = 0.1f;
    private static final float FAR = 100f;
    /** Obergrenze der internen Renderauflösung — der Software-Rasterizer skaliert quadratisch. */
    private static final int MAX_RENDER_WIDTH = 1100;
    private static final int TICK_ACTIVE_MS = 16;
    private static final int TICK_IDLE_MS = 66;

    /** Zustand der Füllanimation eines einzelnen Glases. */
    private enum Phase { IDLE, RISE, SETTLE }

    /** Eine aufsteigende Blase, in lokalen Röhrenkoordinaten. */
    private static final class Bubble {
        int tube;
        float lx, lz;   // Versatz zur Röhrenachse
        float y;        // Höhe über der Röhrenbasis
        float r;
        float speed;
        float life;
        float wobble;
    }

    // ------------------------------------------------------------------ Daten

    private FReactionChamberModel model = new FReactionChamberModel.DefaultFReactionChamberModel();

    // ------------------------------------------------------------------ Aussehen

    private Color tableColor = FColors.hex("#0E141B");
    private Color rackColor = FColors.hex("#1B2530");
    private float glassBaseAlpha = 0.16f;
    private float glassFresnelPower = 3.0f;
    private float glassShininess = 150f;
    private float ambientIntensity = 0.42f;
    private float tubeRadius = 0.42f;
    private float tubeHeight = 3.0f;
    private float tubeSpacing = 1.15f;
    private FChamberQuality quality = FChamberQuality.BALANCED;
    private boolean tableVisible = true;
    private boolean rackVisible = true;
    private boolean foamVisible = true;
    private boolean labelsVisible = true;
    private boolean valuesVisible = true;

    // ------------------------------------------------------------------ Animation

    private boolean animated = true;
    private boolean bubblesEnabled = true;
    private boolean idleAnimation = false;
    private double overshootFactor = 0.10;
    private double riseSpeed = 0.055;
    private double settleSpeed = 0.080;
    private float maxWaveAmplitude = 0.055f;

    private double[] displayFill = new double[0];
    private double[] finalFill = new double[0];
    private double[] targetFill = new double[0];
    private Phase[] phase = new Phase[0];

    private float waveOffset = 0f;
    private float waveAmp = 0.012f;
    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private final Random random = new Random(20260807L);
    private int bubbleTickCounter = 0;

    // ------------------------------------------------------------------ Kamera / Interaktion

    private float yaw = 0.42f;
    private float pitch = 0.22f;
    private float distance = 8.5f;
    private boolean autoFit = true;
    private float zoom = 1f;
    private int selectedIndex = -1;
    private int hoverIndex = -1;
    private int lastMouseX, lastMouseY;
    private boolean dragging = false;

    // ------------------------------------------------------------------ Renderzustand

    private BufferedImage frame;
    private float frameScale = 1f;
    private Mat4 lastView = Mat4.identity();
    private Mat4 lastProjection = Mat4.identity();
    private int lastRenderW = 1, lastRenderH = 1;
    private Point2D.Float[] labelAnchor = new Point2D.Float[0];
    private Point2D.Float[] valueAnchor = new Point2D.Float[0];
    private boolean dirty = true;

    private Mesh cachedGlass;
    private String cachedGlassKey = "";
    private Mesh cachedBubble;
    private Mesh cachedBox;

    private final EventListenerList listenerList = new EventListenerList();
    private final Timer timer;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            syncArrays();
            retarget();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            dirty = true;
            repaint();
        }
    };

    // ================================================================== Konstruktor

    public FReactionChamber() {
        setOpaque(true);
        setFocusable(true);
        syncArrays();
        // Startzustand: Gläser sind bereits gefüllt, damit der GUI-Builder etwas anzeigt.
        for (int i = 0; i < finalFill.length; i++) {
            displayFill[i] = finalFill[i];
        }

        timer = new Timer(TICK_ACTIVE_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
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
            public void mouseClicked(MouseEvent e) {
                int hit = tubeAt(e.getX(), e.getY());
                setSelectedIndex(hit == selectedIndex ? -1 : hit);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!dragging) {
                    return;
                }
                yaw += (e.getX() - lastMouseX) * 0.011f;
                pitch = clamp(pitch + (e.getY() - lastMouseY) * 0.008f, -0.25f, 1.15f);
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                dirty = true;
                repaint();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                int hit = tubeAt(e.getX(), e.getY());
                if (hit != hoverIndex) {
                    hoverIndex = hit;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverIndex != -1) {
                    hoverIndex = -1;
                    repaint();
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                // Zoom wirkt multiplikativ auf den (ggf. automatisch berechneten) Abstand,
                // damit Rad-Zoom und Auto-Fit sich nicht gegenseitig aufheben.
                zoom = clamp(zoom * (float) Math.pow(1.10, e.getWheelRotation()), 0.35f, 3.5f);
                dirty = true;
                repaint();
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                dirty = true;
                repaint();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        model.addPropertyChangeListener(modelListener);
        FTheme.getInstance().addThemeListener(themeListener);
        dirty = true;
        if (idleAnimation && animated) {
            ensureRunning();
        }
    }

    @Override
    public void removeNotify() {
        model.removePropertyChangeListener(modelListener);
        FTheme.getInstance().removeThemeListener(themeListener);
        timer.stop();
        super.removeNotify();
    }

    // ================================================================== Properties

    public FReactionChamberModel getModel() {
        return model;
    }

    public void setModel(FReactionChamberModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        syncArrays();
        for (int i = 0; i < finalFill.length; i++) {
            displayFill[i] = finalFill[i];
        }
        selectedIndex = -1;
        dirty = true;
        revalidate();
        repaint();
    }

    public Color getTableColor() {
        return tableColor;
    }

    public void setTableColor(Color c) {
        this.tableColor = c == null ? Color.BLACK : c;
        redraw();
    }

    public Color getRackColor() {
        return rackColor;
    }

    public void setRackColor(Color c) {
        this.rackColor = c == null ? Color.DARK_GRAY : c;
        redraw();
    }

    /** Deckkraft der frontal gesehenen Glaswand, 0..1. */
    public float getGlassBaseAlpha() {
        return glassBaseAlpha;
    }

    public void setGlassBaseAlpha(float v) {
        this.glassBaseAlpha = clamp(v, 0f, 1f);
        redraw();
    }

    /** Härte des Fresnel-Randabfalls; größer = schmalerer, härterer Glasrand. */
    public float getGlassFresnelPower() {
        return glassFresnelPower;
    }

    public void setGlassFresnelPower(float v) {
        this.glassFresnelPower = clamp(v, 0.5f, 12f);
        redraw();
    }

    public float getGlassShininess() {
        return glassShininess;
    }

    public void setGlassShininess(float v) {
        this.glassShininess = clamp(v, 1f, 400f);
        redraw();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float v) {
        this.ambientIntensity = clamp(v, 0f, 1f);
        redraw();
    }

    public float getTubeRadius() {
        return tubeRadius;
    }

    public void setTubeRadius(float v) {
        this.tubeRadius = Math.max(0.05f, v);
        cachedGlassKey = "";
        redraw();
    }

    public float getTubeHeight() {
        return tubeHeight;
    }

    public void setTubeHeight(float v) {
        this.tubeHeight = Math.max(this.tubeRadius * 1.2f, v);
        cachedGlassKey = "";
        redraw();
    }

    public float getTubeSpacing() {
        return tubeSpacing;
    }

    public void setTubeSpacing(float v) {
        this.tubeSpacing = Math.max(0.05f, v);
        redraw();
    }

    public FChamberQuality getQuality() {
        return quality;
    }

    public void setQuality(FChamberQuality q) {
        this.quality = q == null ? FChamberQuality.BALANCED : q;
        cachedGlassKey = "";
        redraw();
    }

    public boolean isTableVisible() {
        return tableVisible;
    }

    public void setTableVisible(boolean b) {
        this.tableVisible = b;
        redraw();
    }

    public boolean isRackVisible() {
        return rackVisible;
    }

    public void setRackVisible(boolean b) {
        this.rackVisible = b;
        redraw();
    }

    public boolean isFoamVisible() {
        return foamVisible;
    }

    public void setFoamVisible(boolean b) {
        this.foamVisible = b;
        redraw();
    }

    public boolean isLabelsVisible() {
        return labelsVisible;
    }

    public void setLabelsVisible(boolean b) {
        this.labelsVisible = b;
        repaint();
    }

    public boolean isValuesVisible() {
        return valuesVisible;
    }

    public void setValuesVisible(boolean b) {
        this.valuesVisible = b;
        repaint();
    }

    /** Schaltet alle Bewegung ab; die Kammer zeigt dann sofort die Endwerte. */
    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean b) {
        this.animated = b;
        if (!b) {
            timer.stop();
            for (int i = 0; i < displayFill.length; i++) {
                displayFill[i] = finalFill[i];
                phase[i] = Phase.IDLE;
            }
            bubbles.clear();
            waveAmp = 0f;
            redraw();
        } else if (idleAnimation) {
            ensureRunning();
        }
    }

    public boolean isBubblesEnabled() {
        return bubblesEnabled;
    }

    public void setBubblesEnabled(boolean b) {
        this.bubblesEnabled = b;
        if (!b) {
            bubbles.clear();
        }
        redraw();
    }

    /**
     * Hält im Ruhezustand eine langsame Wellenbewegung am Leben (66-ms-Takt). Kostet dauerhaft
     * CPU, weil jedes Bild neu gerastert wird — standardmäßig aus.
     */
    public boolean isIdleAnimation() {
        return idleAnimation;
    }

    public void setIdleAnimation(boolean b) {
        this.idleAnimation = b;
        if (b && animated) {
            ensureRunning();
        }
    }

    /** Überschwing-Anteil beim Füllen, 0.0–0.30. */
    public double getOvershootFactor() {
        return overshootFactor;
    }

    public void setOvershootFactor(double v) {
        this.overshootFactor = Math.max(0d, Math.min(0.30d, v));
    }

    public double getRiseSpeed() {
        return riseSpeed;
    }

    public void setRiseSpeed(double v) {
        this.riseSpeed = Math.max(0.005d, Math.min(0.6d, v));
    }

    public double getSettleSpeed() {
        return settleSpeed;
    }

    public void setSettleSpeed(double v) {
        this.settleSpeed = Math.max(0.005d, Math.min(0.6d, v));
    }

    /** Maximale Wellenamplitude der Oberfläche in Weltunits. */
    public float getMaxWaveAmplitude() {
        return maxWaveAmplitude;
    }

    public void setMaxWaveAmplitude(float v) {
        this.maxWaveAmplitude = Math.max(0f, v);
        redraw();
    }

    public float getYaw() {
        return yaw;
    }

    public void setYaw(float v) {
        this.yaw = v;
        redraw();
    }

    public float getPitch() {
        return pitch;
    }

    public void setPitch(float v) {
        this.pitch = clamp(v, -0.25f, 1.15f);
        redraw();
    }

    /** Kameraabstand. Nur wirksam, wenn {@link #isAutoFit()} {@code false} ist. */
    public float getDistance() {
        return distance;
    }

    public void setDistance(float v) {
        this.distance = clamp(v, 3f, 60f);
        redraw();
    }

    /**
     * Rückt die Kamera automatisch so weit heraus, dass Gestell und Gläser vollständig ins Bild
     * passen — unabhängig von Glaszahl, Glasgröße und Seitenverhältnis der Komponente.
     * Standardmäßig an; {@link #setDistance(float)} wirkt erst, wenn das hier aus ist.
     */
    public boolean isAutoFit() {
        return autoFit;
    }

    public void setAutoFit(boolean b) {
        this.autoFit = b;
        redraw();
    }

    /** Zusätzlicher Zoomfaktor (Mausrad), 0.35–3.5. Wirkt multiplikativ auf den Kameraabstand. */
    public float getZoom() {
        return zoom;
    }

    public void setZoom(float v) {
        this.zoom = clamp(v, 0.35f, 3.5f);
        redraw();
    }

    /** Index des ausgewählten Glases oder -1. */
    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int index) {
        int clamped = index < 0 || index >= model.getTubeCount() ? -1 : index;
        if (clamped == selectedIndex) {
            return;
        }
        selectedIndex = clamped;
        fireTubeSelected(clamped, clamped < 0 ? null : model.getTube(clamped));
        repaint();
    }

    // ================================================================== Komfort-API

    /** Setzt den Wert eines Glases über das Standardmodell und startet die Animation. */
    public void setTubeValue(int index, double value) {
        if (model instanceof FReactionChamberModel.DefaultFReactionChamberModel) {
            ((FReactionChamberModel.DefaultFReactionChamberModel) model).setValue(index, value);
        } else {
            model.getTube(index).setValue(value);
            retarget();
        }
    }

    /** Wendet ein Erscheinungs-Preset an. */
    public void applyStyler(FReactionChamberStyler styler) {
        if (styler != null) {
            styler.apply(this);
        }
    }

    public void addFReactionChamberListener(FReactionChamberListener l) {
        listenerList.add(FReactionChamberListener.class, l);
    }

    public void removeFReactionChamberListener(FReactionChamberListener l) {
        listenerList.remove(FReactionChamberListener.class, l);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int n = Math.max(1, model.getTubeCount());
        return new Dimension(Math.min(1000, 120 + n * 72), 340);
    }

    // ================================================================== Animation

    private void syncArrays() {
        int n = model.getTubeCount();
        double[] nd = new double[n];
        double[] nf = new double[n];
        double[] nt = new double[n];
        Phase[] np = new Phase[n];
        for (int i = 0; i < n; i++) {
            nd[i] = i < displayFill.length ? displayFill[i] : 0d;
            np[i] = i < phase.length && phase[i] != null ? phase[i] : Phase.IDLE;
            nf[i] = fillOf(i);
            nt[i] = nf[i];
        }
        displayFill = nd;
        finalFill = nf;
        targetFill = nt;
        phase = np;
        labelAnchor = new Point2D.Float[n];
        valueAnchor = new Point2D.Float[n];
        if (selectedIndex >= n) {
            selectedIndex = -1;
        }
    }

    private double fillOf(int index) {
        double min = model.getMinimum();
        double max = model.getMaximum();
        double span = max - min;
        if (Math.abs(span) < 1e-9) {
            return 0d;
        }
        return Math.max(0d, Math.min(1d, (model.getTube(index).getValue() - min) / span));
    }

    /** Nimmt geänderte Modellwerte auf und startet für abweichende Gläser die Füllanimation. */
    private void retarget() {
        boolean any = false;
        for (int i = 0; i < finalFill.length; i++) {
            double f = fillOf(i);
            if (Math.abs(f - finalFill[i]) > 1e-6 || Math.abs(f - displayFill[i]) > 1e-6) {
                finalFill[i] = f;
                if (animated) {
                    boolean rising = f > displayFill[i];
                    targetFill[i] = rising ? Math.min(1d, f + overshootFactor) : f;
                    phase[i] = rising ? Phase.RISE : Phase.SETTLE;
                    any = true;
                } else {
                    displayFill[i] = f;
                    phase[i] = Phase.IDLE;
                }
            }
        }
        if (any) {
            ensureRunning();
        }
        redraw();
    }

    private void tick() {
        boolean busy = false;

        for (int i = 0; i < displayFill.length; i++) {
            if (phase[i] == Phase.RISE) {
                displayFill[i] += (targetFill[i] - displayFill[i]) * riseSpeed;
                if (Math.abs(targetFill[i] - displayFill[i]) < 0.003) {
                    phase[i] = Phase.SETTLE;
                }
                busy = true;
            } else if (phase[i] == Phase.SETTLE) {
                displayFill[i] += (finalFill[i] - displayFill[i]) * settleSpeed;
                if (Math.abs(finalFill[i] - displayFill[i]) < 0.002) {
                    displayFill[i] = finalFill[i];
                    phase[i] = Phase.IDLE;
                    fireFillSettled(i, model.getTube(i));
                } else {
                    busy = true;
                }
            }
        }

        waveOffset += busy ? 0.07f : 0.03f;
        if (busy) {
            waveAmp = Math.min(maxWaveAmplitude, waveAmp + maxWaveAmplitude * 0.09f);
        } else {
            waveAmp = Math.max(maxWaveAmplitude * 0.22f, waveAmp * 0.985f);
        }

        if (bubblesEnabled) {
            updateBubbles(busy);
        }
        busy = busy || !bubbles.isEmpty();

        dirty = true;
        repaint();

        if (!busy) {
            if (idleAnimation && animated) {
                timer.setDelay(TICK_IDLE_MS);
            } else {
                waveAmp = maxWaveAmplitude * 0.22f;
                timer.stop();
            }
        } else {
            timer.setDelay(TICK_ACTIVE_MS);
        }
    }

    private void updateBubbles(boolean busy) {
        bubbleTickCounter++;
        // Spawn-Takt entkoppelt vom Renderer: ca. alle 5 Frames (~80 ms bei 60 fps), wie ReagenzglasBar.
        if (busy && bubbleTickCounter % 5 == 0) {
            for (int i = 0; i < displayFill.length; i++) {
                if (phase[i] != Phase.IDLE && displayFill[i] > 0.03 && random.nextDouble() < 0.45) {
                    spawnBubble(i);
                }
            }
        }
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            b.y += b.speed;
            b.wobble += 0.22f;
            b.lx += (float) Math.sin(b.wobble) * 0.004f;
            b.life -= 0.030f;
            float surface = surfaceHeight(b.tube);
            if (b.life <= 0f || b.y > surface - b.r * 0.5f) {
                bubbles.remove(i);
            }
        }
    }

    private void spawnBubble(int tube) {
        Bubble b = new Bubble();
        b.tube = tube;
        double a = random.nextDouble() * Math.PI * 2;
        double rr = Math.sqrt(random.nextDouble()) * tubeRadius * 0.62;
        b.lx = (float) (Math.cos(a) * rr);
        b.lz = (float) (Math.sin(a) * rr);
        b.y = tubeRadius * 0.4f + random.nextFloat() * tubeRadius * 0.6f;
        b.r = tubeRadius * (0.06f + random.nextFloat() * 0.10f);
        b.speed = tubeHeight * (0.006f + random.nextFloat() * 0.010f);
        b.life = 1f;
        b.wobble = random.nextFloat() * 6.28f;
        bubbles.add(b);
    }

    private void ensureRunning() {
        if (animated && !timer.isRunning()) {
            timer.setDelay(TICK_ACTIVE_MS);
            timer.start();
        }
    }

    private void redraw() {
        dirty = true;
        repaint();
    }

    // ================================================================== Rendering

    /** Erzwingt sofort einen synchronen Renderdurchlauf (auch headless nutzbar). */
    public void renderNow() {
        int cw = getWidth() > 1 ? getWidth() : getPreferredSize().width;
        int chh = getHeight() > 1 ? getHeight() : getPreferredSize().height;

        float scale = quality.getRenderScale();
        int rw = Math.max(1, Math.round(cw * scale));
        int rh = Math.max(1, Math.round(chh * scale));
        if (rw > MAX_RENDER_WIDTH) {
            rh = Math.max(1, Math.round(rh * (float) MAX_RENDER_WIDTH / rw));
            rw = MAX_RENDER_WIDTH;
        }
        frameScale = (float) cw / rw;
        lastRenderW = rw;
        lastRenderH = rh;

        long t0 = System.currentTimeMillis();
        FTheme theme = FTheme.getInstance();
        int radial = quality.getRadialSegments();
        int cap = quality.getCapSegments();

        // ---------------- Geometrie-Cache ----------------
        String key = tubeRadius + "|" + tubeHeight + "|" + radial + "|" + cap;
        if (!key.equals(cachedGlassKey)) {
            cachedGlass = MeshFactory.testTube(tubeRadius, tubeHeight, radial, cap);
            cachedGlassKey = key;
        }
        if (cachedBubble == null) {
            cachedBubble = MeshFactory.sphere(1f, 5, 8);
        }
        if (cachedBox == null) {
            cachedBox = MeshFactory.cube(1f);
        }

        // ---------------- Layout ----------------
        int n = model.getTubeCount();
        float baseTop = tubeHeight * 0.055f;            // Oberkante der Grundplatte
        float totalW = Math.max(0f, (n - 1) * tubeSpacing);
        Vec3 sceneCenter = new Vec3(0, baseTop + tubeHeight * 0.48f, 0);

        // ---------------- Kamera ----------------
        float aspect = (float) rw / rh;
        float effectiveDistance = (autoFit ? fitDistance(totalW, baseTop, aspect) : distance) * zoom;
        float cp = (float) Math.cos(pitch);
        Vec3 cameraPos = new Vec3(
                sceneCenter.x + cp * (float) Math.sin(yaw) * effectiveDistance,
                sceneCenter.y + (float) Math.sin(pitch) * effectiveDistance,
                sceneCenter.z + cp * (float) Math.cos(yaw) * effectiveDistance);
        Mat4 view = Mat4.lookAt(cameraPos, sceneCenter, new Vec3(0, 1, 0));
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG),
                aspect, NEAR, FAR);
        lastView = view;
        lastProjection = projection;

        // ---------------- Licht ----------------
        // Flache Daempfung: bei einer breiten Glasreihe wuerde die Standarddaempfung des
        // PointLight die aeusseren Glaeser deutlich dunkler machen als die inneren.
        float atLin = 0.020f;
        float atQuad = 0.004f;
        // Die Lichtfarben werden stark Richtung Weiss gemischt: mit voll gesaettigtem Tuerkis
        // als Key-Light kippt jede warme Fluessigkeitsfarbe ins Olivgruene — die Kategorie waere
        // dann nicht mehr ablesbar, und genau das ist hier die Kernaussage der Komponente.
        Color keyColor = FColors.blend(theme.getPrimary(), Color.WHITE, 0.72f);
        Color fillColor = FColors.blend(theme.getAccent(), Color.WHITE, 0.62f);

        Vec3 keyPos = new Vec3(totalW * 0.45f + 3.4f, tubeHeight * 2.4f, tubeHeight * 1.5f + 2.4f);
        List<PointLight> lights = new ArrayList<PointLight>();
        lights.add(new PointLight(keyPos, keyColor, 1.85f, 1f, atLin, atQuad));
        lights.add(new PointLight(new Vec3(-totalW * 0.45f - 3.6f, tubeHeight * 1.2f, -3.0f),
                fillColor, 1.20f, 1f, atLin, atQuad));
        lights.add(new PointLight(new Vec3(0f, tubeHeight * 0.9f, -tubeHeight * 1.8f - 2.0f),
                FColors.lighten(theme.getGlassRim(), 0.35f), 0.85f, 1f, atLin, atQuad));

        // ---------------- Szene aufbauen ----------------
        List<SceneNode> opaqueNodes = new ArrayList<SceneNode>();
        List<PhongMaterial> opaqueMaterials = new ArrayList<PhongMaterial>();

        if (rackVisible) {
            addRack(opaqueNodes, opaqueMaterials, n, totalW, baseTop);
        }

        float liquidRadius = tubeRadius * 0.93f;
        Mesh[] liquidMeshes = new Mesh[n];
        for (int i = 0; i < n; i++) {
            float x = -totalW / 2f + i * tubeSpacing;
            float surfaceY = surfaceHeight(i);
            float wavePhase = waveOffset + i * 1.7f;
            Mesh liquid = FTubeMeshFactory.liquid(liquidRadius, surfaceY,
                    waveAmp, wavePhase, radial, Math.max(3, cap));
            liquidMeshes[i] = liquid;
            if (liquid != null) {
                Mat4 m = Mat4.translation(x, baseTop, 0);
                opaqueNodes.add(new SceneNode(liquid, m));
                opaqueMaterials.add(liquidMaterial(model.getTube(i)));

                if (foamVisible && displayFill[i] > 0.02) {
                    // Schaumradius folgt der tatsaechlichen Oberflaeche: in der Bodenkuppe ist
                    // die Fluessigkeit schmaler als das Rohr, sonst schwebte der Schaum daneben.
                    float foamR = FTubeMeshFactory.surfaceRadius(liquidRadius, surfaceY) * 0.97f;
                    if (foamR > 1e-3f) {
                        Mesh foam = FTubeMeshFactory.foamDisc(foamR, surfaceY, radial,
                                waveAmp, wavePhase, tubeRadius * 0.030f, liquidRadius,
                                Math.max(3, cap));
                        opaqueNodes.add(new SceneNode(foam, m));
                        opaqueMaterials.add(foamMaterial());
                    }
                }
            }
        }

        if (bubblesEnabled) {
            for (int i = 0; i < bubbles.size(); i++) {
                Bubble b = bubbles.get(i);
                if (b.tube >= n) {
                    continue;
                }
                float x = -totalW / 2f + b.tube * tubeSpacing;
                Mat4 m = Mat4.translation(x + b.lx, baseTop + b.y, b.lz)
                        .multiply(Mat4.scale(b.r, b.r, b.r));
                opaqueNodes.add(new SceneNode(cachedBubble, m));
                opaqueMaterials.add(bubbleMaterial(b.life));
            }
        }

        // ---------------- Shadow-Pass ----------------
        List<ShadowSource> shadowMaps = null;
        if (quality.isShadows()) {
            Mat4 lightView = Mat4.lookAt(keyPos, sceneCenter, new Vec3(0, 1, 0));
            Mat4 lightProjection = Mat4.perspective((float) Math.toRadians(72), 1f, 0.5f,
                    effectiveDistance + tubeHeight * 8f);
            List<SceneNode> casters = new ArrayList<SceneNode>(opaqueNodes);
            // Das Glas wirft bewusst nur einen schwachen Schatten: es ist als Caster enthalten,
            // damit die Roehrensilhouette auf dem Tisch sichtbar wird — ohne waere der Tisch leer.
            for (int i = 0; i < n; i++) {
                float x = -totalW / 2f + i * tubeSpacing;
                casters.add(new SceneNode(cachedGlass, Mat4.translation(x, baseTop, 0)));
            }
            int size = quality.getShadowMapSize();
            ShadowMap sm = ShadowMap.render(casters, lightView, lightProjection, size, size);
            shadowMaps = new ArrayList<ShadowSource>();
            shadowMaps.add(sm);
            shadowMaps.add(null);
            shadowMaps.add(null);
        }

        // ---------------- Pass A: opak ----------------
        BufferedImage imageA = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        int[] pixA = ((DataBufferInt) imageA.getRaster().getDataBuffer()).getData();
        int bg = 0xFF000000 | (theme.getBackground().getRGB() & 0x00FFFFFF);
        java.util.Arrays.fill(pixA, bg);
        float[] zA = new float[rw * rh];
        Rasterizer.clearZBuffer(zA);

        if (tableVisible) {
            float tableSize = Math.max(14f, totalW + tubeHeight * 4f);
            Mesh table = MeshFactory.plane(tableSize, tableSize);
            PhongShader tableShader = new PhongShader(PhongMaterial.matte(tableColor),
                    cameraPos, lights, shadowMaps, Color.WHITE, ambientIntensity * 0.85f);
            Rasterizer.render(table, Mat4.identity(), view, projection, imageA, zA, tableShader);
        }

        for (int i = 0; i < opaqueNodes.size(); i++) {
            SceneNode node = opaqueNodes.get(i);
            PhongShader shader = new PhongShader(opaqueMaterials.get(i), cameraPos, lights,
                    shadowMaps, Color.WHITE, ambientIntensity);
            Rasterizer.render(node.mesh, node.model, view, projection, imageA, zA, shader);
        }

        // ---------------- Pass B: Glas (alphacodiert) ----------------
        BufferedImage imageB = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        float[] zB = new float[rw * rh];
        Rasterizer.clearZBuffer(zB);

        FGlassShader glassShader = new FGlassShader(theme.getGlassBody(), theme.getGlassRim(),
                theme.getGlassHighlight(), cameraPos, lights,
                glassBaseAlpha, glassFresnelPower, glassShininess);
        int triangles = 0;
        for (int i = 0; i < n; i++) {
            float x = -totalW / 2f + i * tubeSpacing;
            Rasterizer.render(cachedGlass, Mat4.translation(x, baseTop, 0), view, projection,
                    imageB, zB, glassShader);
            triangles += cachedGlass.triangleCount();
        }

        // ---------------- Komposition B ueber A ----------------
        int[] pixB = ((DataBufferInt) imageB.getRaster().getDataBuffer()).getData();
        for (int p = 0; p < pixA.length; p++) {
            int src = pixB[p];
            int a = (src >>> 24);
            if (a == 0) {
                continue;
            }
            if (a == 255) {
                pixA[p] = src;
                continue;
            }
            int dst = pixA[p];
            int ia = 255 - a;
            int r = (((src >> 16) & 0xFF) * a + ((dst >> 16) & 0xFF) * ia) / 255;
            int g = (((src >> 8) & 0xFF) * a + ((dst >> 8) & 0xFF) * ia) / 255;
            int b = ((src & 0xFF) * a + (dst & 0xFF) * ia) / 255;
            pixA[p] = 0xFF000000 | (r << 16) | (g << 8) | b;
        }

        // ---------------- Anker fuer das 2D-Overlay ----------------
        for (int i = 0; i < n; i++) {
            float x = -totalW / 2f + i * tubeSpacing;
            labelAnchor[i] = project(new Vec3(x, baseTop - tubeHeight * 0.02f, tubeRadius),
                    view, projection, rw, rh);
            valueAnchor[i] = project(new Vec3(x, baseTop + surfaceHeight(i), 0),
                    view, projection, rw, rh);
        }

        for (int i = 0; i < n; i++) {
            if (liquidMeshes[i] != null) {
                triangles += liquidMeshes[i].triangleCount();
            }
        }

        frame = imageA;
        dirty = false;
        fireFrameRendered(triangles, System.currentTimeMillis() - t0);
    }

    /**
     * Oberflächenhöhe eines Glases über der Röhrenbasis. Der Abzug am oberen Ende hält auch bei
     * 100 % (inklusive Overshoot und Wellenauslenkung) einen Rand zur Mündung frei — sonst
     * schwappt die Flüssigkeit sichtbar aus dem Glas heraus.
     */
    private float surfaceHeight(int index) {
        float usable = tubeHeight - tubeRadius * 0.60f - maxWaveAmplitude * 1.6f;
        return (float) (displayFill[index] * Math.max(tubeRadius * 0.2f, usable));
    }

    /**
     * Kameraabstand, bei dem die gesamte Bestückung sicher ins Bild passt. Berechnet aus der
     * Bounding-Box (Breite: Gestell inkl. Endpfosten, Höhe: Grundplatte + Glashöhe) und dem
     * horizontalen wie vertikalen Öffnungswinkel — der jeweils kritischere gewinnt.
     *
     * <p>Der Aufschlag für die Neigung ist notwendig, weil ein gekippter Blick die Reihe
     * perspektivisch verlängert; ohne ihn ragen die Mündungen bei hohem {@code pitch} aus
     * dem Bild.</p>
     */
    private float fitDistance(float totalW, float baseTop, float aspect) {
        float halfTanY = (float) Math.tan(Math.toRadians(FOV_Y_DEG) / 2.0);
        float halfTanX = halfTanY * Math.max(0.2f, aspect);

        float sceneW = totalW + tubeSpacing * 1.2f + tubeRadius * 3f;
        float sceneH = baseTop + tubeHeight;
        float sceneD = tubeRadius * 4f;

        // Halbdiagonale in der Blickebene, damit auch die Tiefe der Reihe beruecksichtigt wird.
        float halfW = 0.5f * (float) Math.hypot(sceneW, sceneD);
        float halfH = 0.5f * sceneH;

        float dV = halfH / halfTanY;
        float dH = halfW / halfTanX;
        float d = Math.max(dV, dH) * 1.22f + tubeRadius * 2f;
        d *= 1f + 0.28f * Math.abs(pitch);
        return clamp(d, 3f, 90f);
    }

    /** Grundplatte, zwei Halterungsleisten und zwei Endpfosten — bewusst ohne CSG-Bohrungen. */
    private void addRack(List<SceneNode> nodes, List<PhongMaterial> materials,
                          int n, float totalW, float baseTop) {
        PhongMaterial rackMat = new PhongMaterial(rackColor,
                FColors.lighten(rackColor, 0.45f), 0.35f, 0.75f, 0.35f, 26f);
        // Matte Leisten: mit hoher Specular-Komponente spiegeln die breiten Flaechen das
        // Key-Light und wirken wie Glasplatten statt wie ein Gestell.
        PhongMaterial railMat = new PhongMaterial(FColors.lighten(rackColor, 0.10f),
                FColors.lighten(rackColor, 0.35f), 0.32f, 0.70f, 0.16f, 20f);

        float plateW = totalW + tubeSpacing * 0.8f + tubeRadius * 2f;
        float plateD = tubeRadius * 3.4f;
        float plateH = baseTop;

        // Grundplatte: Oberkante exakt bei baseTop, damit die Glaeser darauf stehen.
        nodes.add(new SceneNode(cachedBox, Mat4.translation(0, plateH / 2f, 0)
                .multiply(Mat4.scale(plateW, plateH, plateD))));
        materials.add(rackMat);

        // Zwei Halterungsleisten in halber Roehrenhoehe, vorn und hinten — die Glaeser
        // stehen dazwischen, das liest sich als Gestell ohne echte Bohrungen zu brauchen.
        float railY = baseTop + tubeHeight * 0.52f;
        float railH = tubeHeight * 0.035f;
        float railD = tubeRadius * 0.26f;
        float railZ = tubeRadius + railD * 0.75f;
        for (int s = -1; s <= 1; s += 2) {
            nodes.add(new SceneNode(cachedBox, Mat4.translation(0, railY, s * railZ)
                    .multiply(Mat4.scale(plateW, railH, railD))));
            materials.add(railMat);
        }

        // Endpfosten links/rechts.
        float postW = tubeRadius * 0.42f;
        float postH = railY + railH / 2f - baseTop;
        for (int s = -1; s <= 1; s += 2) {
            nodes.add(new SceneNode(cachedBox,
                    Mat4.translation(s * (plateW / 2f - postW / 2f), baseTop + postH / 2f, 0)
                            .multiply(Mat4.scale(postW, postH, plateD * 0.92f))));
            materials.add(rackMat);
        }
    }

    private PhongMaterial liquidMaterial(FTubeData tube) {
        Color c = tube.resolveLiquidColor();
        // Hohe Diffuse- und moderate Specular-Komponente: die Fluessigkeit soll satt wirken,
        // aber das Glanzlicht muss dem Glas gehoeren, nicht dem Inhalt.
        return new PhongMaterial(c, FColors.lighten(c, 0.55f), 0.42f, 0.95f, 0.45f, 42f);
    }

    private PhongMaterial foamMaterial() {
        Color foam = new Color(255, 255, 255, 255);
        return new PhongMaterial(foam, new Color(230, 245, 255), 0.72f, 0.55f, 0.12f, 8f);
    }

    private PhongMaterial bubbleMaterial(float life) {
        float l = Math.max(0.15f, Math.min(1f, life));
        Color c = FColors.blend(new Color(0x9FD8FF), Color.WHITE, l);
        return new PhongMaterial(c, Color.WHITE, 0.55f, 0.70f, 0.85f, 90f);
    }

    /** Projiziert einen Weltpunkt in Pixelkoordinaten des internen Renderbildes. */
    private static Point2D.Float project(Vec3 world, Mat4 view, Mat4 projection, int w, int h) {
        Vec3 viewPos = view.transform(world, 1f).toVec3PerspectiveDivide();
        Vec4 clip = projection.transform(viewPos, 1f);
        if (clip.w <= 1e-6f) {
            return null;
        }
        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        return new Point2D.Float((ndcX * 0.5f + 0.5f) * w, (0.5f - ndcY * 0.5f) * h);
    }

    /** Renderbild-Koordinate -> Komponenten-Koordinate. */
    private Point2D.Float toComponent(Point2D.Float p) {
        if (p == null) {
            return null;
        }
        float sx = (float) getWidth() / Math.max(1, lastRenderW);
        float sy = (float) getHeight() / Math.max(1, lastRenderH);
        return new Point2D.Float(p.x * sx, p.y * sy);
    }

    /** Findet das Glas, dessen Achse dem Mauspunkt am nächsten liegt (Trefferradius ~Glasbreite). */
    private int tubeAt(int mx, int my) {
        if (labelAnchor.length == 0) {
            return -1;
        }
        float best = Float.MAX_VALUE;
        int bestIndex = -1;
        for (int i = 0; i < labelAnchor.length; i++) {
            Point2D.Float lo = toComponent(labelAnchor[i]);
            Point2D.Float hi = toComponent(valueAnchor[i]);
            if (lo == null) {
                continue;
            }
            float topY = hi != null ? hi.y : lo.y - 40;
            if (my < Math.min(topY, lo.y) - 24 || my > Math.max(topY, lo.y) + 24) {
                continue;
            }
            float d = Math.abs(mx - lo.x);
            if (d < best) {
                best = d;
                bestIndex = i;
            }
        }
        float radiusPx = tubeRadius / Math.max(0.001f, tubeSpacing) * spacingPixels();
        return best <= Math.max(14f, radiusPx * 1.15f) ? bestIndex : -1;
    }

    /** Pixelabstand zweier benachbarter Gläser (für Trefferradius und Overlay-Skalierung). */
    private float spacingPixels() {
        if (labelAnchor.length < 2) {
            return Math.max(24f, getWidth() * 0.12f);
        }
        Point2D.Float a = toComponent(labelAnchor[0]);
        Point2D.Float b = toComponent(labelAnchor[1]);
        if (a == null || b == null) {
            return Math.max(24f, getWidth() * 0.12f);
        }
        return Math.max(12f, Math.abs(b.x - a.x));
    }

    // ================================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        if (dirty || frame == null) {
            renderNow();
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (frame != null) {
            g2.drawImage(frame, 0, 0, getWidth(), getHeight(), null);
        } else if (isOpaque()) {
            g2.setColor(FTheme.getInstance().getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        drawOverlay(g2);
        g2.dispose();
    }

    private void drawOverlay(Graphics2D g2) {
        FTheme theme = FTheme.getInstance();
        int n = Math.min(model.getTubeCount(), labelAnchor.length);
        if (n == 0) {
            return;
        }

        Font labelFont = theme.getFont(FFontRole.LABEL);
        Font valueFont = theme.getFont(FFontRole.CAPTION);

        for (int i = 0; i < n; i++) {
            Point2D.Float lo = toComponent(labelAnchor[i]);
            if (lo == null) {
                continue;
            }
            boolean active = i == selectedIndex || i == hoverIndex;

            // Auswahl-/Hover-Ring auf der Grundplatte.
            if (active) {
                float rx = Math.max(10f, spacingPixels() * 0.42f);
                float ry = rx * 0.32f;
                Shape ring = new Ellipse2D.Float(lo.x - rx, lo.y - ry / 2f, rx * 2f, ry);
                g2.setStroke(new BasicStroke(2.2f));
                g2.setColor(FColors.withAlpha(
                        i == selectedIndex ? theme.getAccent() : theme.getGlassRim(),
                        i == selectedIndex ? 210 : 130));
                g2.draw(ring);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.22f));
                g2.fill(ring);
                g2.setComposite(AlphaComposite.SrcOver);
            }

            if (labelsVisible) {
                String text = model.getTube(i).getLabel();
                if (text != null && text.length() > 0) {
                    g2.setFont(labelFont);
                    FontMetrics fm = g2.getFontMetrics();
                    int tw = fm.stringWidth(text);
                    int tx = Math.round(lo.x - tw / 2f);
                    int ty = Math.round(lo.y) + fm.getAscent() + 8;
                    g2.setColor(FColors.withAlpha(Color.BLACK, 150));
                    g2.drawString(text, tx + 1, ty + 1);
                    g2.setColor(active ? theme.getText() : theme.getTextMuted());
                    g2.drawString(text, tx, ty);
                }
            }

            if (valuesVisible) {
                Point2D.Float hi = toComponent(valueAnchor[i]);
                if (hi != null) {
                    FTubeData t = model.getTube(i);
                    String text = formatValue(t.getValue()) + (t.getUnit().isEmpty() ? "" : " " + t.getUnit());
                    g2.setFont(valueFont);
                    FontMetrics fm = g2.getFontMetrics();
                    int tw = fm.stringWidth(text);
                    int tx = Math.round(hi.x - tw / 2f);
                    int ty = Math.round(hi.y) - 10;
                    g2.setColor(FColors.withAlpha(Color.BLACK, 160));
                    g2.drawString(text, tx + 1, ty + 1);
                    g2.setColor(FColors.withAlpha(Color.WHITE, active ? 245 : 195));
                    g2.drawString(text, tx, ty);
                }
            }
        }

        if (selectedIndex >= 0 && selectedIndex < n) {
            drawDetailOverlay(g2, selectedIndex);
        }
    }

    /** Glas-Overlay mit Details des ausgewählten Glases — direkt auf die Canvas, kein JWindow. */
    private void drawDetailOverlay(Graphics2D g2, int index) {
        FTheme theme = FTheme.getInstance();
        FTubeData t = model.getTube(index);
        String line1 = t.getLabel().isEmpty() ? ("Glas " + (index + 1)) : t.getLabel();
        String line2 = formatValue(t.getValue()) + (t.getUnit().isEmpty() ? "" : " " + t.getUnit());
        String line3 = t.getCategory().getDisplayName();

        Font titleFont = theme.getFont(FFontRole.LABEL);
        Font bodyFont = theme.getFont(FFontRole.CAPTION);
        g2.setFont(titleFont);
        FontMetrics fmT = g2.getFontMetrics();
        g2.setFont(bodyFont);
        FontMetrics fmB = g2.getFontMetrics();

        int pad = 10;
        int w = Math.max(fmT.stringWidth(line1),
                Math.max(fmB.stringWidth(line2), fmB.stringWidth(line3))) + pad * 2 + 16;
        int h = fmT.getHeight() + fmB.getHeight() * 2 + pad * 2;

        Point anchor = new Point(12, 12);
        Point2D.Float lo = toComponent(labelAnchor[index]);
        if (lo != null) {
            anchor.x = (int) Math.max(8, Math.min(getWidth() - w - 8, lo.x - w / 2f));
            anchor.y = 12;
        }

        RoundRectangle2D box = new RoundRectangle2D.Float(anchor.x, anchor.y, w, h, 14, 14);

        // Schatten
        g2.setColor(FColors.withAlpha(theme.getShadow(), 90));
        g2.fill(new RoundRectangle2D.Float(anchor.x + 2, anchor.y + 3, w, h, 14, 14));
        // Glasfuellung + Rim, gleiche Rezeptur wie die 3D-Waende
        g2.setColor(FColors.withAlpha(theme.getSurface(), 225));
        g2.fill(box);
        g2.setColor(FColors.withAlpha(theme.getGlassBody(), 70));
        g2.fill(box);
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(FColors.withAlpha(theme.getGlassRim(), 170));
        g2.draw(box);

        // Kategorie-Farbstreifen links
        g2.setColor(t.resolveLiquidColor());
        g2.fill(new RoundRectangle2D.Float(anchor.x + 5, anchor.y + 6, 5, h - 12, 5, 5));

        int tx = anchor.x + pad + 12;
        int ty = anchor.y + pad + fmT.getAscent();
        g2.setFont(titleFont);
        g2.setColor(theme.getText());
        g2.drawString(line1, tx, ty);
        ty += fmB.getHeight();
        g2.setFont(bodyFont);
        g2.setColor(theme.getAccent());
        g2.drawString(line2, tx, ty);
        ty += fmB.getHeight();
        g2.setColor(theme.getTextMuted());
        g2.drawString(line3, tx, ty);
    }

    private static String formatValue(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-6) {
            return String.valueOf((long) Math.rint(v));
        }
        return String.format("%.1f", v);
    }

    // ================================================================== Events

    private void fireTubeSelected(int index, FTubeData tube) {
        for (FReactionChamberListener l : listenerList.getListeners(FReactionChamberListener.class)) {
            l.tubeSelected(index, tube);
        }
    }

    private void fireFillSettled(int index, FTubeData tube) {
        for (FReactionChamberListener l : listenerList.getListeners(FReactionChamberListener.class)) {
            l.fillSettled(index, tube);
        }
    }

    private void fireFrameRendered(int triangles, long millis) {
        for (FReactionChamberListener l : listenerList.getListeners(FReactionChamberListener.class)) {
            l.frameRendered(triangles, millis);
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
