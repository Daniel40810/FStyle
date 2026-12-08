package com.dan.fflowfunnel;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;
import com.dan.fstyle.FFontRole;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeListener;
import java.util.*;
import java.util.List;

/**
 * FFlowFunnel — Pipeline-/Trichter-Datenkomponente mit Partikelphysik.
 *
 * <h3>Physik-Features:</h3>
 * <ul>
 *   <li><b>Partikel</b> fallen unter Schwerkraft durch Kammern, prallen an
 *       Trichterwänden ab und fließen durch die Verengungen in die nächste Kammer.</li>
 *   <li><b>Durchsatz-Rate</b>: Spawn-Rate in einer Kammer ist proportional zu deren
 *       {@code total}; Partikel, die die Verengung erreichen, passieren nur mit
 *       Wahrscheinlichkeit {@code throughput/total} → Rest = Abbrüche.</li>
 *   <li><b>Abbruch-Tropfen</b>: abgebrochene Partikel fallen seitlich als Tropfen
 *       (rote Glasblase) aus dem Trichter heraus.</li>
 *   <li><b>Kammer-Freeze</b>: Klick friert eine Kammer ein → Partikel hören auf
 *       sich zu bewegen, Kennzahlen werden groß angezeigt.</li>
 * </ul>
 *
 * <h3>Glasoptik der Kammern:</h3>
 * Trapezförmige Glaswand (breiter oben, schmaler unten), Glasrand,
 * Glanzstreifen, Schatten, Verengung als metallische Röhre.
 */
public class FFlowFunnel extends JPanel {

    // =========================================================
    //  Innere Hilfsklassen
    // =========================================================

    /** Ein fließendes Partikel. */
    private static final class Particle {
        float x, y;           // Position (Welt-Koordinaten)
        float vx, vy;         // Geschwindigkeit
        float r;              // Radius
        int   stageIndex;     // in welcher Kammer
        Color color;
        float life = 1.0f;    // 1 = voll sichtbar
        boolean isAbort;      // true = Abbruch-Tropfen (seitlich fallend)
        float abortDriftX;    // seitliche Driftgeschwindigkeit für Abbruch

        Particle(float x, float y, int stageIndex, Color color, float r) {
            this.x = x; this.y = y; this.stageIndex = stageIndex;
            this.color = color; this.r = r;
        }
    }

    /** Geometrie einer Kammer (berechnet im Layout-Pass). */
    private static final class ChamberGeom {
        float topY, botY;       // Y-Grenzen der Kammer
        float topLeftX, topRightX; // obere Breite
        float botLeftX, botRightX; // untere Breite (= Hals der Verengung)
        float neckTopY, neckBotY;  // Y-Grenzen der Verengung darunter
        float neckLeftX, neckRightX;
    }

    // =========================================================
    //  Felder
    // =========================================================

    private FFlowFunnelModel model;
    private final PropertyChangeListener modelListener;
    private final FTheme.ThemeListener   themeListener;
    private final Timer animTimer;

    // Geometrie
    private final List<ChamberGeom> geoms = new ArrayList<>();

    // Partikel
    private final List<Particle> particles = new ArrayList<>();

    // Interaktion
    private int hoveredIdx  = -1;
    private int frozenIdx   = -1;   // eingefrorene Kammer (-1 = keine)
    private double popupScale = 0;  // Popup-Animation der eingefrorenen Kammer
    private final List<FFlowFunnelListener> listeners = new ArrayList<>();

    // Styling
    private Color  backgroundColor  = new Color(0x12141E);
    private Color  chamberWallColor = new Color(0x1E2B3C);
    private Color  chamberRimColor  = new Color(0x00B5AD);
    private Color  dropColor        = new Color(0x8B0024);
    private Color  neckColor        = new Color(0x334455);
    private int    chamberWidth     = 220;
    private int    chamberHeight    = 80;
    private int    neckHeight       = 22;
    private int    neckMinWidth     = 28;
    private int    particleRadius   = 3;
    private int    maxParticles     = 220;
    private double particleSpeed    = 1.4;
    private double particleSpawnRate= 0.55;
    private double dropSpawnRate    = 0.35;
    private int    glowLayers       = 4;
    private float  wallThickness    = 2.2f;
    private boolean showLabels      = true;
    private boolean showValues      = true;
    private boolean showConversion  = true;
    private boolean showDrops       = true;
    private FFlowOrientation orientation = FFlowOrientation.VERTICAL;

    // Theme-Cache
    private Color themePrimary, themeAccent, themeText, themeTextMuted;
    private Color themeGlassRim, themeGlassBody, themeGlassHighlight;

    private static final Random RNG = new Random();

    // Partikel-Farb-Palette
    private static final Color[] PALETTE = {
        new Color(0x00B5AD), new Color(0x55AAFF), new Color(0xFFD166),
        new Color(0x06D6A0), new Color(0x9B59B6), new Color(0xE67E22),
        new Color(0x3498DB), new Color(0xE91E63),
    };

    // =========================================================
    //  Konstruktoren
    // =========================================================

    public FFlowFunnel() {
        this(new DefaultFFlowFunnelModel());
    }

    public FFlowFunnel(FFlowFunnelModel model) {
        setOpaque(false);
        setPreferredSize(new Dimension(320, 480));

        modelListener = evt -> {
            rebuildGeoms();
            particles.clear();
            repaint();
        };

        themeListener = t -> syncTheme(t);

        animTimer = new Timer(16, e -> tick());
        animTimer.setCoalesce(true);

        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { rebuildGeoms(); }
        });

        setupMouse();
        setModel(model);
    }

    // =========================================================
    //  Model
    // =========================================================

    public void setModel(FFlowFunnelModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(modelListener);
        this.model = m;
        if (m != null) m.addPropertyChangeListener(modelListener);
        rebuildGeoms();
        particles.clear();
    }

    public FFlowFunnelModel getModel() { return model; }

    // =========================================================
    //  Geometrie-Berechnung
    // =========================================================

    private void rebuildGeoms() {
        geoms.clear();
        if (model == null || model.getStageCount() == 0) return;

        int n     = model.getStageCount();
        double maxT = model.getMaxTotal();
        int cx    = getWidth() / 2;

        if (orientation == FFlowOrientation.VERTICAL) {
            buildVerticialGeoms(n, maxT, cx);
        } else {
            buildHorizontalGeoms(n, maxT);
        }
    }

    private void buildVerticialGeoms(int n, double maxT, int cx) {
        int titleH = (model.getTitle() != null && !model.getTitle().isEmpty()) ? 28 : 0;
        float curY = titleH + 10;

        for (int i = 0; i < n; i++) {
            FFunnelStage stage = model.getStage(i);
            float widthFrac  = (float)(stage.getTotal() / maxT);
            float halfW      = widthFrac * chamberWidth / 2.0f;

            ChamberGeom g = new ChamberGeom();
            g.topY = curY;
            g.botY = curY + chamberHeight;

            // Untere Breite der Kammer: entweder Verengung (halber Mindestdurchsatz)
            // oder wenn letzte Kammer: etwas enger
            float nextWidthFrac = (i < n - 1) ?
                (float)(model.getStage(i+1).getTotal() / maxT) : widthFrac * 0.5f;
            float nextHalfW  = Math.max(neckMinWidth / 2.0f, nextWidthFrac * chamberWidth / 2.0f);

            g.topLeftX  = cx - halfW;
            g.topRightX = cx + halfW;
            g.botLeftX  = cx - nextHalfW;
            g.botRightX = cx + nextHalfW;

            // Verengung
            g.neckTopY  = g.botY;
            g.neckBotY  = g.botY + neckHeight;
            g.neckLeftX  = cx - neckMinWidth / 2.0f;
            g.neckRightX = cx + neckMinWidth / 2.0f;

            geoms.add(g);
            curY = g.neckBotY;
        }

        // Bevorzugte Höhe aktualisieren
        int prefH = (int)(curY + 20);
        if (Math.abs(prefH - getPreferredSize().height) > 10) {
            setPreferredSize(new Dimension(chamberWidth + 140, prefH));
            revalidate();
        }
    }

    private void buildHorizontalGeoms(int n, double maxT) {
        // Horizontal: Kammern nebeneinander, Partikel fließen von links nach rechts
        int titleH = (model.getTitle() != null && !model.getTitle().isEmpty()) ? 28 : 0;
        float curX = 20;

        for (int i = 0; i < n; i++) {
            FFunnelStage stage = model.getStage(i);
            float heightFrac = (float)(stage.getTotal() / maxT);
            float halfH = heightFrac * chamberHeight / 2.0f;
            int cy = getHeight() / 2 + titleH / 2;

            float nextHeightFrac = (i < n - 1) ?
                (float)(model.getStage(i+1).getTotal() / maxT) : heightFrac * 0.5f;
            float nextHalfH = Math.max(neckMinWidth / 2.0f, nextHeightFrac * chamberHeight / 2.0f);

            ChamberGeom g = new ChamberGeom();
            // In horizontal mode: topY/botY = linke/rechte X-Grenze der Kammer,
            // topLeftX/botLeftX = oben/unten Y-Grenze (Wiederverwendung der Felder für Hor.)
            g.topY      = curX;                    // linkes X
            g.botY      = curX + chamberWidth;     // rechtes X
            g.topLeftX  = cy - halfH;              // oberes Y
            g.topRightX = cy - nextHalfH;          // oberes Y (rechte Seite enger)
            g.botLeftX  = cy + halfH;              // unteres Y
            g.botRightX = cy + nextHalfH;          // unteres Y (rechte Seite enger)

            // Verengung rechts
            g.neckTopY   = g.botY;                    // Verengung X-Start
            g.neckBotY   = g.botY + neckHeight;       // Verengung X-Ende
            g.neckLeftX  = cy - neckMinWidth / 2.0f;  // Verengung Y oben
            g.neckRightX = cy + neckMinWidth / 2.0f;  // Verengung Y unten

            geoms.add(g);
            curX = g.neckBotY;
        }

        int prefW = (int)(curX + 20);
        if (Math.abs(prefW - getPreferredSize().width) > 10) {
            setPreferredSize(new Dimension(prefW, chamberHeight + 120));
            revalidate();
        }
    }

    // =========================================================
    //  Partikel-Physik-Tick
    // =========================================================

    private void tick() {
        if (model == null || geoms.isEmpty()) return;

        spawnParticles();
        moveParticles();
        removeDeadParticles();

        // Popup-Animation
        boolean popupActive = frozenIdx >= 0;
        double pTarget = popupActive ? 1.0 : 0.0;
        popupScale += (pTarget - popupScale) * 0.18;

        repaint();
    }

    /** Spawnt neue Partikel in den Kammern basierend auf deren total-Wert. */
    private void spawnParticles() {
        if (particles.size() >= maxParticles) return;
        int n = model.getStageCount();

        for (int i = 0; i < n && particles.size() < maxParticles; i++) {
            if (i == frozenIdx) continue; // Keine neuen Partikel in eingefrorener Kammer
            FFunnelStage stage = model.getStage(i);
            ChamberGeom  g     = geoms.get(i);

            // Spawn-Wahrscheinlichkeit proportional zu total
            double spawnChance = particleSpawnRate * (stage.getTotal() / model.getMaxTotal());
            if (RNG.nextDouble() > spawnChance) continue;

            Color col = stage.getColor() != null ? stage.getColor() : PALETTE[i % PALETTE.length];

            if (orientation == FFlowOrientation.VERTICAL) {
                // Spawn oben in der Kammer (innerhalb der Trapezwände)
                float spawnY = g.topY + particleRadius + 2;
                float xMin   = g.topLeftX  + particleRadius + 4;
                float xMax   = g.topRightX - particleRadius - 4;
                if (xMax <= xMin) continue;
                float spawnX = xMin + RNG.nextFloat() * (xMax - xMin);
                Particle p = new Particle(spawnX, spawnY, i, col, particleRadius);
                p.vy = (float)(particleSpeed * (0.6 + RNG.nextDouble() * 0.8));
                p.vx = (float)((RNG.nextDouble() - 0.5) * 0.5);
                particles.add(p);
            } else {
                // Horizontal: spawn links in der Kammer
                float spawnX = g.topY + particleRadius + 2;
                float yMin   = g.topLeftX + particleRadius + 4;
                float yMax   = g.botLeftX - particleRadius - 4;
                if (yMax <= yMin) continue;
                float spawnY = yMin + RNG.nextFloat() * (yMax - yMin);
                Particle p = new Particle(spawnX, spawnY, i, col, particleRadius);
                p.vx = (float)(particleSpeed * (0.6 + RNG.nextDouble() * 0.8));
                p.vy = (float)((RNG.nextDouble() - 0.5) * 0.5);
                particles.add(p);
            }
        }
    }

    /** Bewegt alle Partikel und löst Wandkollisionen + Verengungslogik aus. */
    private void moveParticles() {
        int n = geoms.size();
        List<Particle> toAdd = new ArrayList<>();

        for (Particle p : particles) {
            if (p.isAbort) {
                // Abbruch-Tropfen: fallen seitlich, verblassen
                p.x    += p.abortDriftX;
                p.y    += (float)(particleSpeed * 1.2);
                p.life -= 0.022f;
                continue;
            }
            if (p.stageIndex == frozenIdx) continue; // eingefroren

            if (orientation == FFlowOrientation.VERTICAL) {
                moveParticleVertical(p, toAdd, n);
            } else {
                moveParticleHorizontal(p, toAdd, n);
            }
        }

        particles.addAll(toAdd);
    }

    private void moveParticleVertical(Particle p, List<Particle> toAdd, int n) {
        p.vy += 0.06f; // Schwerkraft
        p.x  += p.vx;
        p.y  += p.vy;

        int si = p.stageIndex;
        if (si < 0 || si >= n) { p.life = 0; return; }
        ChamberGeom g = geoms.get(si);

        // Trapez-Wand-Kollision (lineare Interpolation der Wandposition bei p.y)
        float t    = Math.max(0, Math.min(1, (p.y - g.topY) / (g.botY - g.topY)));
        float wallL = g.topLeftX  + t * (g.botLeftX  - g.topLeftX);
        float wallR = g.topRightX + t * (g.botRightX - g.topRightX);
        float pr   = p.r;
        if (p.x - pr < wallL) { p.x = wallL + pr; p.vx =  Math.abs(p.vx) * 0.55f; }
        if (p.x + pr > wallR) { p.x = wallR - pr; p.vx = -Math.abs(p.vx) * 0.55f; }

        // Verengung erreicht?
        if (p.y + pr >= g.neckTopY) {
            FFunnelStage stage = model.getStage(si);
            double convRate = stage.getThroughput() / stage.getTotal();

            if (RNG.nextDouble() < convRate && si + 1 < n) {
                // Durch die Verengung → nächste Kammer
                p.stageIndex++;
                p.y = geoms.get(p.stageIndex).topY + p.r + 1;
                p.vy *= 0.7f;
                int cx = getWidth() / 2;
                p.x = cx + (float)((RNG.nextDouble() - 0.5) * neckMinWidth * 0.6);
            } else if (showDrops && RNG.nextDouble() < dropSpawnRate
                       && particles.size() + toAdd.size() < maxParticles) {
                // Abbruch-Tropfen spawnen
                Particle drop = new Particle(p.x, p.y, si, dropColor, p.r + 1.5f);
                drop.isAbort       = true;
                drop.abortDriftX   = (float)((RNG.nextBoolean() ? 1 : -1) *
                                              (0.8 + RNG.nextDouble() * 1.4));
                toAdd.add(drop);
                p.life = 0; // Original verschwindet
            } else {
                p.life = 0;
            }
        }

        // Untergrenze
        if (si == n - 1 && p.y > g.botY + 20) p.life = 0;
        // Wandreibung
        p.vx *= 0.97f;
    }

    private void moveParticleHorizontal(Particle p, List<Particle> toAdd, int n) {
        p.vx += 0.04f; // "Schwerkraft" nach rechts
        p.x  += p.vx;
        p.y  += p.vy;

        int si = p.stageIndex;
        if (si < 0 || si >= n) { p.life = 0; return; }
        ChamberGeom g = geoms.get(si);

        // Wände oben/unten (linear interpoliert wie beim vertikalen Modus)
        float t     = Math.max(0, Math.min(1, (p.x - g.topY) / Math.max(1, g.botY - g.topY)));
        float wallT = g.topLeftX  + t * (g.topRightX - g.topLeftX);
        float wallB = g.botLeftX  + t * (g.botRightX - g.botLeftX);
        float pr    = p.r;
        if (p.y - pr < wallT) { p.y = wallT + pr; p.vy =  Math.abs(p.vy) * 0.55f; }
        if (p.y + pr > wallB) { p.y = wallB - pr; p.vy = -Math.abs(p.vy) * 0.55f; }

        // Verengung rechts
        if (p.x + pr >= g.neckTopY) {
            FFunnelStage stage = model.getStage(si);
            double convRate = stage.getThroughput() / stage.getTotal();
            if (RNG.nextDouble() < convRate && si + 1 < n) {
                p.stageIndex++;
                p.x = geoms.get(p.stageIndex).topY + p.r + 1;
                p.vx *= 0.7f;
                int cy = getHeight() / 2;
                p.y = cy + (float)((RNG.nextDouble() - 0.5) * neckMinWidth * 0.6);
            } else if (showDrops && RNG.nextDouble() < dropSpawnRate
                       && particles.size() + toAdd.size() < maxParticles) {
                Particle drop = new Particle(p.x, p.y, si, dropColor, p.r + 1.5f);
                drop.isAbort     = true;
                drop.abortDriftX = 0;
                drop.vy          = (float)((RNG.nextBoolean() ? 1 : -1) * (0.8 + RNG.nextDouble() * 1.4));
                toAdd.add(drop);
                p.life = 0;
            } else {
                p.life = 0;
            }
        }

        if (si == n - 1 && p.x > g.botY + 20) p.life = 0;
        p.vy *= 0.97f;
    }

    private void removeDeadParticles() {
        particles.removeIf(p -> p.life <= 0 || p.y > getHeight() + 20 || p.x > getWidth() + 20
                                || p.x < -20 || p.y < -20);
    }

    // =========================================================
    //  Maus
    // =========================================================

    private void setupMouse() {
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e)  { setHovered(-1); }
            @Override public void mouseClicked(MouseEvent e) { handleClick(e.getX(), e.getY()); }
        });
    }

    private void updateHover(int mx, int my) { setHovered(hitTest(mx, my)); }

    private void setHovered(int idx) {
        if (idx == hoveredIdx) return;
        hoveredIdx = idx;
        setCursor(idx >= 0 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                           : Cursor.getDefaultCursor());
        if (model != null && idx >= 0 && idx < model.getStageCount()) {
            for (FFlowFunnelListener l : listeners) l.stageHovered(model.getStage(idx), idx);
        }
    }

    private void handleClick(int mx, int my) {
        int hit = hitTest(mx, my);
        if (hit < 0) { unfreeze(); return; }
        if (hit == frozenIdx) { unfreeze(); return; }
        frozenIdx = hit;
        if (model != null && hit < model.getStageCount()) {
            for (FFlowFunnelListener l : listeners) l.stageClicked(model.getStage(hit), hit);
        }
        if (!animTimer.isRunning()) animTimer.start();
    }

    private void unfreeze() {
        frozenIdx = -1;
        if (!animTimer.isRunning()) animTimer.start();
    }

    private int hitTest(int mx, int my) {
        for (int i = 0; i < geoms.size(); i++) {
            ChamberGeom g = geoms.get(i);
            if (orientation == FFlowOrientation.VERTICAL) {
                if (my >= g.topY && my <= g.botY
                    && mx >= g.topLeftX - 10 && mx <= g.topRightX + 10) return i;
            } else {
                if (mx >= g.topY && mx <= g.botY
                    && my >= g.topLeftX - 10 && my <= g.botLeftX + 10) return i;
            }
        }
        return -1;
    }

    // =========================================================
    //  Painting
    // =========================================================

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING,      RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            g2.clipRect(0, 0, getWidth(), getHeight());

            // Hintergrund
            g2.setColor(backgroundColor);
            g2.fillRect(0, 0, getWidth(), getHeight());

            if (model == null || geoms.isEmpty()) return;

            // Titel
            paintTitle(g2);

            // Kammern (von hinten nach vorne)
            for (int i = 0; i < geoms.size(); i++) {
                paintChamber(g2, i);
            }

            // Partikel
            paintParticles(g2);

            // Popup der eingefrorenen Kammer
            if (frozenIdx >= 0 && frozenIdx < model.getStageCount() && popupScale > 0.01) {
                paintFrozenPopup(g2, frozenIdx);
            }

        } finally {
            g2.dispose();
        }
    }

    private void paintTitle(Graphics2D g2) {
        if (model.getTitle() == null || model.getTitle().isEmpty()) return;
        FTheme t = FTheme.getInstance();
        g2.setFont(t.getFont(FFontRole.TITLE));
        FontMetrics fm = g2.getFontMetrics();
        String title = model.getTitle();
        int tw = fm.stringWidth(title);
        g2.setColor(themeText);
        g2.drawString(title, getWidth() / 2 - tw / 2, 22);
    }

    private void paintChamber(Graphics2D g2, int idx) {
        ChamberGeom g = geoms.get(idx);
        FFunnelStage stage = model.getStage(idx);
        boolean hovered = idx == hoveredIdx;
        boolean frozen  = idx == frozenIdx;

        if (orientation == FFlowOrientation.VERTICAL) {
            paintChamberVertical(g2, g, stage, idx, hovered, frozen);
        } else {
            paintChamberHorizontal(g2, g, stage, idx, hovered, frozen);
        }
    }

    private void paintChamberVertical(Graphics2D g2, ChamberGeom g, FFunnelStage stage,
                                       int idx, boolean hovered, boolean frozen) {
        // Trapezform der Kammer
        Path2D chamber = new Path2D.Float();
        chamber.moveTo(g.topLeftX,  g.topY);
        chamber.lineTo(g.topRightX, g.topY);
        chamber.lineTo(g.botRightX, g.botY);
        chamber.lineTo(g.botLeftX,  g.botY);
        chamber.closePath();

        // Verengungsröhre
        Path2D neck = new Path2D.Float();
        neck.moveTo(g.neckLeftX,  g.neckTopY);
        neck.lineTo(g.neckRightX, g.neckTopY);
        neck.lineTo(g.neckRightX, g.neckBotY);
        neck.lineTo(g.neckLeftX,  g.neckBotY);
        neck.closePath();

        // 1) Schatten
        g2.setColor(new Color(0,0,0,45));
        AffineTransform saved = g2.getTransform();
        g2.translate(3, 3);
        g2.fill(chamber);
        g2.setTransform(saved);

        // 2) Kammer-Füllung (Glasfarbe)
        Color stageCol = stage.getColor() != null ? stage.getColor() : PALETTE[idx % PALETTE.length];
        Color fillTop  = FColors.withAlpha(FColors.darken(stageCol, 0.55f), 55);
        Color fillBot  = FColors.withAlpha(FColors.darken(stageCol, 0.70f), 40);
        GradientPaint fillGrad = new GradientPaint(0, g.topY, fillTop, 0, g.botY, fillBot);
        if (orientation == FFlowOrientation.VERTICAL) {
            g2.setPaint(fillGrad);
        } else {
            g2.setColor(fillTop);
        }
        g2.fill(chamber);

        // 3) Glas-Body-Overlay
        g2.setColor(FColors.withAlpha(themeGlassBody, 28));
        g2.fill(chamber);

        // 4) Glasrand
        Color rimCol = frozen ? FColors.withAlpha(themePrimary, 220) :
                       hovered ? FColors.withAlpha(themeGlassRim, 200) :
                                 FColors.withAlpha(themeGlassRim, 110);
        float rimW   = frozen ? 2.4f : hovered ? 2.0f : wallThickness;
        g2.setColor(rimCol);
        g2.setStroke(new BasicStroke(rimW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(chamber);

        // 5) Linker Glanzstreifen
        Shape clip = g2.getClip();
        g2.setClip(chamber);
        float glowW = (g.topRightX - g.topLeftX) * 0.18f;
        GradientPaint shine = new GradientPaint(
            g.topLeftX + 3, 0, FColors.withAlpha(themeGlassHighlight, 70),
            g.topLeftX + 3 + glowW, 0, new Color(255,255,255,0));
        g2.setPaint(shine);
        g2.fill(chamber);
        g2.setClip(clip);

        // 6) Hover-Glow
        if (hovered || frozen) {
            paintChamberGlow(g2, chamber, frozen ? themePrimary : themeGlassRim);
        }

        // 7) Verengungsröhre
        GradientPaint neckGrad = new GradientPaint(
            g.neckLeftX, 0, FColors.lighten(neckColor, 0.15f),
            g.neckRightX, 0, FColors.darken(neckColor, 0.15f));
        g2.setPaint(neckGrad);
        g2.fill(neck);
        g2.setColor(FColors.withAlpha(chamberRimColor, 100));
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(neck);

        // 8) Labels
        if (showLabels || showValues || showConversion) {
            paintChamberLabels(g2, g, stage, idx);
        }
    }

    private void paintChamberHorizontal(Graphics2D g2, ChamberGeom g, FFunnelStage stage,
                                         int idx, boolean hovered, boolean frozen) {
        // Im horizontalen Modus: Trapez links breit, rechts schmaler
        Path2D chamber = new Path2D.Float();
        chamber.moveTo(g.topY, g.topLeftX);   // links oben
        chamber.lineTo(g.topY, g.botLeftX);   // links unten
        chamber.lineTo(g.botY, g.botRightX);  // rechts unten
        chamber.lineTo(g.botY, g.topRightX);  // rechts oben
        chamber.closePath();

        // Verengung
        Path2D neck = new Path2D.Float();
        neck.moveTo(g.neckTopY, g.neckLeftX);
        neck.lineTo(g.neckBotY, g.neckLeftX);
        neck.lineTo(g.neckBotY, g.neckRightX);
        neck.lineTo(g.neckTopY, g.neckRightX);
        neck.closePath();

        g2.setColor(new Color(0,0,0,40));
        AffineTransform saved = g2.getTransform();
        g2.translate(3,3); g2.fill(chamber); g2.setTransform(saved);

        Color stageCol = stage.getColor() != null ? stage.getColor() : PALETTE[idx % PALETTE.length];
        g2.setColor(FColors.withAlpha(FColors.darken(stageCol, 0.60f), 50));
        g2.fill(chamber);
        g2.setColor(FColors.withAlpha(themeGlassBody, 25));
        g2.fill(chamber);

        Color rimCol = frozen ? FColors.withAlpha(themePrimary, 220) :
                       hovered ? FColors.withAlpha(themeGlassRim, 190) :
                                 FColors.withAlpha(themeGlassRim, 105);
        g2.setColor(rimCol);
        g2.setStroke(new BasicStroke(hovered ? 2.0f : wallThickness));
        g2.draw(chamber);

        if (hovered || frozen) paintChamberGlow(g2, chamber, frozen ? themePrimary : themeGlassRim);

        GradientPaint neckGrad = new GradientPaint(0, g.neckLeftX,
            FColors.lighten(neckColor,0.15f), 0, g.neckRightX, FColors.darken(neckColor,0.15f));
        g2.setPaint(neckGrad); g2.fill(neck);
        g2.setColor(FColors.withAlpha(chamberRimColor, 90));
        g2.setStroke(new BasicStroke(1.2f)); g2.draw(neck);

        if (showLabels || showValues) paintChamberLabelsHorizontal(g2, g, stage, idx);
    }

    private void paintChamberGlow(Graphics2D g2, Shape shape, Color glowCol) {
        for (int k = 1; k <= glowLayers; k++) {
            int ga = (int)(60 * (1.0 - (double)k / (glowLayers + 1)));
            g2.setColor(FColors.withAlpha(glowCol, ga));
            g2.setStroke(new BasicStroke(k * 2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(shape);
        }
    }

    private void paintChamberLabels(Graphics2D g2, ChamberGeom g, FFunnelStage stage, int idx) {
        FTheme t = FTheme.getInstance();
        float cx = (g.topLeftX + g.topRightX) / 2.0f;
        float cy = (g.topY + g.botY) / 2.0f;

        // Label
        if (showLabels) {
            g2.setFont(t.getFont(FFontRole.LABEL).deriveFont(Font.BOLD, 11f));
            FontMetrics fm = g2.getFontMetrics();
            String lbl = stage.getLabel();
            g2.setColor(new Color(0,0,0,100));
            g2.drawString(lbl, cx - fm.stringWidth(lbl)/2f + 1, cy - 6 + 1);
            g2.setColor(new Color(255,255,255,210));
            g2.drawString(lbl, cx - fm.stringWidth(lbl)/2f, cy - 6);
        }

        // Wert
        if (showValues) {
            g2.setFont(t.getFont(FFontRole.CAPTION).deriveFont(9.5f));
            FontMetrics fm2 = g2.getFontMetrics();
            String val = fmtNum(stage.getTotal()) + (stage.getUnit().isEmpty() ? "" : " " + stage.getUnit());
            g2.setColor(new Color(255,255,255,155));
            g2.drawString(val, cx - fm2.stringWidth(val)/2f, cy + 8);
        }

        // Konversionsrate rechts außen
        if (showConversion && idx < model.getStageCount() - 1) {
            String conv = stage.getConversionPct();
            g2.setFont(t.getFont(FFontRole.CAPTION).deriveFont(Font.BOLD, 9f));
            FontMetrics fmc = g2.getFontMetrics();
            float convX = g.topRightX + 6;
            float convY = cy;
            // Kleines Abbruch-Indikator-Dreieck
            Color dropCol = FColors.withAlpha(dropColor, 180);
            g2.setColor(dropCol);
            g2.drawString("▼ " + fmtNum(stage.getDropCount()), convX, convY - 4);
            g2.setColor(FColors.withAlpha(new Color(0x06D6A0), 180));
            g2.drawString("→ " + conv, convX, convY + 8);
        }
    }

    private void paintChamberLabelsHorizontal(Graphics2D g2, ChamberGeom g, FFunnelStage stage, int idx) {
        FTheme t = FTheme.getInstance();
        float cx = (g.topY + g.botY) / 2.0f;
        float cy = (g.topLeftX + g.botLeftX) / 2.0f;

        if (showLabels) {
            g2.setFont(t.getFont(FFontRole.LABEL).deriveFont(Font.BOLD, 10f));
            FontMetrics fm = g2.getFontMetrics();
            String lbl = stage.getLabel();
            // Vertikal zentriert
            AffineTransform saved = g2.getTransform();
            g2.translate(cx, cy);
            g2.rotate(-Math.PI / 2);
            g2.setColor(new Color(255,255,255,200));
            g2.drawString(lbl, -fm.stringWidth(lbl)/2f, 4);
            g2.setTransform(saved);
        }
        if (showConversion && idx < model.getStageCount() - 1) {
            g2.setFont(t.getFont(FFontRole.CAPTION).deriveFont(9f));
            g2.setColor(FColors.withAlpha(new Color(0x06D6A0), 180));
            g2.drawString(stage.getConversionPct(), g.botY + 4, cy);
        }
    }

    private void paintParticles(Graphics2D g2) {
        for (Particle p : particles) {
            if (p.life <= 0) continue;
            int a = (int)(p.life * (p.isAbort ? 200 : 180));
            if (a <= 0) continue;
            int ir = (int)p.r;
            int ix = (int)(p.x - p.r);
            int iy = (int)(p.y - p.r);
            int id = ir * 2;

            // Füllung
            Color fill = FColors.withAlpha(p.color, a);
            g2.setColor(fill);
            g2.fillOval(ix, iy, id, id);

            // Glasrand
            g2.setColor(FColors.withAlpha(themeGlassRim, a / 2));
            g2.setStroke(new BasicStroke(0.7f));
            g2.drawOval(ix, iy, id, id);

            // Glanz-Punkt (bei größeren Partikeln)
            if (p.r > 3) {
                g2.setColor(new Color(255,255,255, a / 3));
                int gr = Math.max(1, ir/3);
                g2.fillOval((int)(p.x - p.r*0.4), (int)(p.y - p.r*0.45), gr, gr/2+1);
            }
        }
    }

    /** Popup für eingefrorene Kammer: große Kennzahlen-Karte. */
    private void paintFrozenPopup(Graphics2D g2, int idx) {
        if (idx >= geoms.size() || idx >= model.getStageCount()) return;
        ChamberGeom  g     = geoms.get(idx);
        FFunnelStage stage = model.getStage(idx);
        double sc = popupScale;

        int cardW = 170, cardH = 130;
        // Position: rechts neben der Kammer
        int cardX, cardY;
        if (orientation == FFlowOrientation.VERTICAL) {
            cardX = (int)(g.topRightX + 14);
            cardY = (int)((g.topY + g.botY) / 2 - cardH / 2.0);
        } else {
            cardX = (int)((g.topY + g.botY) / 2 - cardW / 2.0);
            cardY = (int)(g.topLeftX - cardH - 14);
        }
        // Rand-Clamp
        cardX = Math.max(4, Math.min(getWidth()  - cardW - 4, cardX));
        cardY = Math.max(4, Math.min(getHeight() - cardH - 4, cardY));

        // Scale aus Kammermitte
        double pivX = orientation == FFlowOrientation.VERTICAL ?
            (g.topLeftX + g.topRightX) / 2.0 : (g.topY + g.botY) / 2.0;
        double pivY = orientation == FFlowOrientation.VERTICAL ?
            (g.topY + g.botY) / 2.0 : (g.topLeftX + g.botLeftX) / 2.0;

        AffineTransform saved = g2.getTransform();
        g2.translate(pivX, pivY);
        g2.scale(sc, sc);
        g2.translate(-pivX, -pivY);

        int fa = (int)(sc * 255);

        // Schatten
        g2.setColor(new Color(0,0,0, Math.min(255, (int)(55*sc))));
        g2.fillRoundRect(cardX+3, cardY+4, cardW, cardH, 14, 14);

        // Karte
        g2.setColor(FColors.withAlpha(backgroundColor, Math.min(255, (int)(225*sc))));
        g2.fillRoundRect(cardX, cardY, cardW, cardH, 14, 14);
        g2.setColor(FColors.withAlpha(themeGlassRim, (int)(140*sc)));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(cardX, cardY, cardW, cardH, 14, 14);

        // Farb-Streifen
        Color barCol = stage.getColor() != null ? stage.getColor() : PALETTE[idx % PALETTE.length];
        g2.setColor(FColors.withAlpha(barCol, (int)(200*sc)));
        g2.fillRoundRect(cardX, cardY, 5, cardH, 4, 4);

        // Glanz
        GradientPaint shine = new GradientPaint(cardX, cardY,
            FColors.withAlpha(themeGlassHighlight, (int)(50*sc)), cardX, cardY+cardH/3, new Color(255,255,255,0));
        g2.setPaint(shine);
        g2.fillRoundRect(cardX, cardY, cardW, cardH/3, 14, 14);

        FTheme t = FTheme.getInstance();
        int tx = cardX + 14, ty = cardY + 22;

        // Kammer-Label
        g2.setFont(t.getFont(FFontRole.BUTTON));
        g2.setColor(FColors.withAlpha(themeText, (int)(230*sc)));
        g2.drawString(stage.getLabel(), tx, ty);

        // Zahlen
        g2.setFont(t.getFont(FFontRole.CAPTION));
        g2.setColor(FColors.withAlpha(themeTextMuted, (int)(170*sc)));
        g2.drawString("Eingehend:", tx, ty+18);
        g2.setFont(t.getFont(FFontRole.TITLE));
        g2.setColor(FColors.withAlpha(barCol, (int)(220*sc)));
        String totalStr = fmtNum(stage.getTotal()) + (stage.getUnit().isEmpty() ? "" : " "+stage.getUnit());
        g2.drawString(totalStr, tx, ty+34);

        g2.setFont(t.getFont(FFontRole.CAPTION));
        g2.setColor(FColors.withAlpha(themeTextMuted, (int)(160*sc)));
        g2.drawString("Durchsatz: " + fmtNum(stage.getThroughput()), tx, ty+50);

        g2.setColor(FColors.withAlpha(dropColor, (int)(170*sc)));
        g2.drawString("Abbrüche: " + fmtNum(stage.getDropCount()), tx, ty+64);

        // Konversions-Rate groß
        g2.setFont(t.getFont(FFontRole.HEADING));
        g2.setColor(FColors.withAlpha(new Color(0x06D6A0), (int)(230*sc)));
        g2.drawString(stage.getConversionPct(), tx, ty+90);
        g2.setFont(t.getFont(FFontRole.CAPTION));
        g2.setColor(FColors.withAlpha(themeTextMuted, (int)(140*sc)));
        g2.drawString("Konversionsrate", tx+50, ty+90);

        g2.setTransform(saved);
    }

    // =========================================================
    //  Hilfen
    // =========================================================

    private String fmtNum(double v) {
        if (Math.abs(v) >= 1_000_000) return String.format("%.1fM", v/1_000_000.0);
        if (Math.abs(v) >= 1_000)     return String.format("%.1fk", v/1_000.0);
        if (v == Math.floor(v) && !Double.isInfinite(v)) return String.valueOf((long)v);
        return String.format("%.1f", v);
    }

    // =========================================================
    //  Theme
    // =========================================================

    private void syncTheme(FTheme t) {
        backgroundColor     = t.getBackground();
        themePrimary        = t.getPrimary();
        themeAccent         = t.getAccent();
        themeText           = t.getText();
        themeTextMuted      = t.getTextMuted();
        themeGlassRim       = t.getGlassRim();
        themeGlassBody      = t.getGlassBody();
        themeGlassHighlight = t.getGlassHighlight();
        repaint();
    }

    @Override public void addNotify() {
        super.addNotify();
        FTheme theme = FTheme.getInstance();
        theme.addThemeListener(themeListener);
        syncTheme(theme);
        rebuildGeoms();
        animTimer.start();
    }

    @Override public void removeNotify() {
        super.removeNotify();
        FTheme.getInstance().removeThemeListener(themeListener);
        animTimer.stop();
    }

    /** Für Headless-Tests. */
    public void syncThemeForTest() { syncTheme(FTheme.getInstance()); }
    /** Ticks für Headless-Tests. */
    public void advanceForTest(int n) { for (int i = 0; i < n; i++) tick(); }
    /** Simuliert Klick auf Kammer idx. */
    public void clickForTest(int idx) {
        if (idx >= 0 && idx < geoms.size()) {
            frozenIdx = (frozenIdx == idx) ? -1 : idx;
        }
    }

    // =========================================================
    //  Listener
    // =========================================================

    public void addFlowFunnelListener(FFlowFunnelListener l)    { if(l!=null) listeners.add(l); }
    public void removeFlowFunnelListener(FFlowFunnelListener l) { listeners.remove(l); }

    public int getFrozenIndex() { return frozenIdx; }

    // =========================================================
    //  JavaBean-Properties
    // =========================================================

    public Color  getBackgroundColor()              { return backgroundColor; }
    public void   setBackgroundColor(Color c)       { backgroundColor=c; repaint(); }

    public Color  getChamberWallColor()             { return chamberWallColor; }
    public void   setChamberWallColor(Color c)      { chamberWallColor=c; repaint(); }

    public Color  getChamberRimColor()              { return chamberRimColor; }
    public void   setChamberRimColor(Color c)       { chamberRimColor=c; repaint(); }

    public Color  getDropColor()                    { return dropColor; }
    public void   setDropColor(Color c)             { dropColor=c; repaint(); }

    public Color  getNeckColor()                    { return neckColor; }
    public void   setNeckColor(Color c)             { neckColor=c; repaint(); }

    public int    getChamberWidth()                 { return chamberWidth; }
    public void   setChamberWidth(int w)            { chamberWidth=Math.max(60,w); rebuildGeoms(); }

    public int    getChamberHeight()                { return chamberHeight; }
    public void   setChamberHeight(int h)           { chamberHeight=Math.max(30,h); rebuildGeoms(); }

    public int    getNeckHeight()                   { return neckHeight; }
    public void   setNeckHeight(int h)              { neckHeight=Math.max(8,h); rebuildGeoms(); }

    public int    getNeckMinWidth()                 { return neckMinWidth; }
    public void   setNeckMinWidth(int w)            { neckMinWidth=Math.max(8,w); rebuildGeoms(); }

    public int    getParticleRadius()               { return particleRadius; }
    public void   setParticleRadius(int r)          { particleRadius=Math.max(1,r); }

    public int    getMaxParticles()                 { return maxParticles; }
    public void   setMaxParticles(int m)            { maxParticles=Math.max(10,m); }

    public double getParticleSpeed()                { return particleSpeed; }
    public void   setParticleSpeed(double s)        { particleSpeed=s; }

    public double getParticleSpawnRate()            { return particleSpawnRate; }
    public void   setParticleSpawnRate(double r)    { particleSpawnRate=Math.max(0,Math.min(1,r)); }

    public double getDropSpawnRate()                { return dropSpawnRate; }
    public void   setDropSpawnRate(double r)        { dropSpawnRate=Math.max(0,Math.min(1,r)); }

    public int    getGlowLayers()                   { return glowLayers; }
    public void   setGlowLayers(int n)              { glowLayers=Math.max(1,n); repaint(); }

    public float  getWallThickness()                { return wallThickness; }
    public void   setWallThickness(float w)         { wallThickness=w; repaint(); }

    public boolean isShowLabels()                   { return showLabels; }
    public void    setShowLabels(boolean b)         { showLabels=b; repaint(); }

    public boolean isShowValues()                   { return showValues; }
    public void    setShowValues(boolean b)         { showValues=b; repaint(); }

    public boolean isShowConversion()               { return showConversion; }
    public void    setShowConversion(boolean b)     { showConversion=b; repaint(); }

    public boolean isShowDrops()                    { return showDrops; }
    public void    setShowDrops(boolean b)          { showDrops=b; }

    public FFlowOrientation getFunnelOrientation()          { return orientation; }
    public void             setFunnelOrientation(FFlowOrientation o) {
        orientation=o; particles.clear(); rebuildGeoms();
    }
}
