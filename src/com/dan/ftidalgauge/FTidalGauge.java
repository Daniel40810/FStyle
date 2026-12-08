package com.dan.ftidalgauge;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;

import javax.swing.JPanel;
import javax.swing.Timer;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

/**
 * Gezeitenpegel mit echter Tidenkurve &mdash; 3D-Pegelhaus mit Messlatte am Wasser
 * plus scrollbarem Kurvendiagramm im F-Stil (ReagenzglasBar / Laboratory Dark).
 *
 * <p><b>Fachlich echt:</b> Der Wasserstand kommt aus einer harmonischen
 * Gezeitenanalyse (M2/S2/N2/K2/K1/O1/P1/Q1 plus Flachwasser- und langperiodische
 * Anteile) inklusive Knotenkorrektur nach Schureman &mdash; siehe
 * {@link DefaultFTidalGaugeModel}. Kein ueberlagerter Fake-Sinus.</p>
 *
 * <p><b>Optisch:</b> Die Szene zeigt ein Pegelhaus auf Pfaehlen, eine Messlatte
 * mit Dezimeterteilung, animiertes Wasser mit Schaumkrone, Muschel- und
 * Algenbewuchs bis zur historischen Hoechstmarke. Das Diagramm zeichnet
 * Hoch-/Niedrigwasser-Marken, Sturmflut-Schwellen als leuchtende Linien und
 * stellt den Vorhersagebereich geda&#228;mpft dar.</p>
 *
 * <pre>{@code
 * FTidalGauge g = new FTidalGauge();
 * g.setModel(DefaultFTidalGaugeModel.cuxhaven());
 * FTidalGaugeStyler.northSea().apply(g);
 * }</pre>
 *
 * <p><b>Bedienung:</b> Ziehen scrollt die Zeitachse, Mausrad zoomt, Doppelklick
 * springt zurueck auf &bdquo;jetzt&ldquo;. Beim Ueberfahren erscheint ein Glas-Overlay
 * mit Zeitpunkt, Wasserstand und naechstem Extremum.</p>
 *
 * @author com.dan
 */
public class FTidalGauge extends JPanel implements FTheme.ThemeListener {

    private static final long serialVersionUID = 1L;

    private static final long HOUR = 3600000L;
    private static final long MINUTE = 60000L;

    // ====================================================== Daten

    private FTidalGaugeModel model;
    private FTidalViewMode viewMode = FTidalViewMode.SCENE_AND_CURVE;

    // ====================================================== Farben (JavaBean)

    private Color waterColorTop    = new Color(0x1E, 0x7C, 0x8C);
    private Color waterColorBottom = new Color(0x07, 0x22, 0x2E);
    private Color foamColor        = new Color(0xCF, 0xF4, 0xF8);
    private Color houseWallColor   = new Color(0x27, 0x36, 0x46);
    private Color houseRoofColor   = new Color(0x8B, 0x00, 0x24);
    private Color houseWindowColor = new Color(0xFF, 0xD1, 0x7A);
    private Color pileColor        = new Color(0x3A, 0x2E, 0x28);
    private Color staffLightColor  = new Color(0xEC, 0xF3, 0xF7);
    private Color staffDarkColor   = new Color(0x8B, 0x00, 0x24);
    private Color algaeColor       = new Color(0x2C, 0x5A, 0x33);
    private Color barnacleColor    = new Color(0xD6, 0xCB, 0xB4);
    private Color curveColor       = new Color(0x00, 0xB5, 0xAD);
    private Color forecastColor    = new Color(0x5E, 0x86, 0x96);
    private Color highWaterColor   = new Color(0x6D, 0xE8, 0xE0);
    private Color lowWaterColor    = new Color(0x8F, 0xA9, 0xB6);
    private Color historicColor    = new Color(0xF2, 0xC0, 0x36);
    private Color glassRim         = new Color(140, 200, 255, 150);
    private Color glassBody        = new Color(180, 220, 255, 26);
    private Color textColor        = new Color(0xCF, 0xE9, 0xF2);
    private Color mutedColor       = new Color(0x8F, 0xA9, 0xB6);
    private Color panelColor       = new Color(0x12, 0x14, 0x1E);

    // ====================================================== Geometrie/Flags

    private int arc = 18;
    private float sceneRatio = 0.38f;
    private boolean showGrid = true;
    private boolean showEvents = true;
    private boolean showThresholds = true;
    private boolean showGrowth = true;
    private boolean showHistoricMark = true;
    private boolean showTooltip = true;
    private boolean showLegend = true;
    private boolean forecastFromNow = true;

    // ====================================================== Zeitfenster

    private long viewSpanMillis = 48L * HOUR;
    private long viewOffsetMillis = -18L * HOUR;   // relativ zur aktuellen Zeit
    private boolean followNow = true;
    private TimeZone timeZone = TimeZone.getDefault();

    // ====================================================== Animation

    private boolean animated = true;
    private boolean live = true;
    private double timeLapseFactor = 1.0;
    private float animationSpeed = 0.22f;

    private Timer timer;
    private long simulatedTime = System.currentTimeMillis();
    private long lastTickWall = System.currentTimeMillis();

    private double waterDisplay = Double.NaN;   // geglaetteter Wasserstand (m)
    private double waterTarget = Double.NaN;
    private float reveal = 0f;                  // Einblend-Fortschritt 0..1
    private float wavePhase = 0f;
    private float pulse = 0f;
    private float hoverAlpha = 0f;
    private float hoverTargetAlpha = 0f;

    // ====================================================== Interaktion

    private Point hoverPoint;
    private Point dragOrigin;
    private long dragStartOffset;

    // ====================================================== Layout-Cache

    private final Rectangle sceneRect = new Rectangle();
    private final Rectangle chartRect = new Rectangle();
    private final Rectangle plotRect = new Rectangle();
    private double plotMinM = 0.0;
    private double plotMaxM = 1.0;

    /** Spaltenweise abgetastete Wasserstaende des sichtbaren Fensters (Meter / Pixel-Y). */
    private double[] curveM;
    private double[] curveY;

    // Bewuchs (deterministisch, nur bei Groessenaenderung neu gewuerfelt)
    private float[] growthX, growthY, growthS;
    private int[] growthKind;
    private int growthSeedW = -1, growthSeedH = -1;

    private final SimpleDateFormat fmtDateTime = new SimpleDateFormat("dd.MM. HH:mm");
    private final SimpleDateFormat fmtTime = new SimpleDateFormat("HH:mm");
    private final SimpleDateFormat fmtDay = new SimpleDateFormat("EEE dd.MM.");

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            repaint();
        }
    };

    // ====================================================== Konstruktion

    /** Erzeugt einen Gezeitenpegel mit Beispielmodell (Cuxhaven). */
    public FTidalGauge() {
        setOpaque(false);
        setPreferredSize(new Dimension(940, 420));
        setMinimumSize(new Dimension(320, 200));
        setModel(DefaultFTidalGaugeModel.cuxhaven());
        applyTimeZone();
        installMouse();
        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
        timer.setCoalesce(true);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(this);
        lastTickWall = System.currentTimeMillis();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(this);
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    @Override
    public void themeChanged(FTheme theme) {
        textColor  = theme.getText();
        mutedColor = theme.getTextMuted();
        glassRim   = theme.getGlassRim();
        glassBody  = theme.getGlassBody();
        panelColor = theme.getBackground();
        repaint();
    }

    private void applyTimeZone() {
        fmtDateTime.setTimeZone(timeZone);
        fmtTime.setTimeZone(timeZone);
        fmtDay.setTimeZone(timeZone);
    }

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                hoverPoint = e.getPoint();
                hoverTargetAlpha = plotRect.contains(e.getPoint()) ? 1f : 0f;
                ensureRunning();
                repaint();
            }
            @Override public void mouseExited(MouseEvent e) {
                hoverTargetAlpha = 0f;
                ensureRunning();
            }
            @Override public void mousePressed(MouseEvent e) {
                dragOrigin = e.getPoint();
                dragStartOffset = viewOffsetMillis;
                if (e.getClickCount() >= 2) {
                    followNow = true;
                    viewOffsetMillis = -Math.round(viewSpanMillis * 0.35);
                    repaint();
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                dragOrigin = null;
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (dragOrigin == null || plotRect.width <= 0) return;
                int dx = e.getX() - dragOrigin.x;
                long dt = Math.round(-dx / (double) plotRect.width * viewSpanMillis);
                viewOffsetMillis = dragStartOffset + dt;
                followNow = false;
                hoverPoint = e.getPoint();
                repaint();
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = e.getWheelRotation() > 0 ? 1.18 : 1.0 / 1.18;
                long ns = Math.round(viewSpanMillis * factor);
                ns = Math.max(6L * HOUR, Math.min(30L * 24L * HOUR, ns));
                // Zoom um den Mauszeiger herum
                if (plotRect.width > 0 && plotRect.contains(e.getPoint())) {
                    double rel = (e.getX() - plotRect.x) / (double) plotRect.width;
                    long anchor = viewStart() + Math.round(rel * viewSpanMillis);
                    viewSpanMillis = ns;
                    viewOffsetMillis = anchor - Math.round(rel * ns) - now();
                    followNow = false;
                } else {
                    viewSpanMillis = ns;
                }
                repaint();
            }
        });
    }

    // ====================================================== Model

    /** Aktuelles Datenmodell. */
    public FTidalGaugeModel getModel() { return model; }

    /** Setzt das Datenmodell; die Komponente rendert ausschliesslich hieraus. */
    public void setModel(FTidalGaugeModel m) {
        if (model != null) model.removePropertyChangeListener(modelListener);
        FTidalGaugeModel old = model;
        model = m;
        if (model != null) model.addPropertyChangeListener(modelListener);
        waterDisplay = Double.NaN;
        reveal = 0f;
        firePropertyChange("model", old, m);
        ensureRunning();
        repaint();
    }

    // ====================================================== Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private void tick() {
        long wall = System.currentTimeMillis();
        long dtWall = wall - lastTickWall;
        lastTickWall = wall;
        if (dtWall < 0 || dtWall > 5000) dtWall = 16;

        boolean moving = false;

        if (live) {
            simulatedTime += Math.round(dtWall * timeLapseFactor);
            moving = true;
        }

        if (animated) {
            wavePhase += 0.035f;
            if (wavePhase > 1000f) wavePhase -= 1000f;
            pulse += 0.028f;
            if (pulse > 1000f) pulse -= 1000f;
            moving = true;
        }

        if (reveal < 1f) {
            reveal += (1f - reveal) * animationSpeed;
            if (1f - reveal < 0.004f) reveal = 1f;
            moving = true;
        }

        if (model != null) {
            waterTarget = model.getLevelAt(now());
            if (Double.isNaN(waterDisplay)) {
                waterDisplay = waterTarget;
            } else {
                double d = waterTarget - waterDisplay;
                waterDisplay += d * animationSpeed;
                if (Math.abs(d) > 0.0005) moving = true;
                else waterDisplay = waterTarget;
            }
        }

        if (Math.abs(hoverTargetAlpha - hoverAlpha) > 0.004f) {
            hoverAlpha += (hoverTargetAlpha - hoverAlpha) * 0.25f;
            moving = true;
        } else {
            hoverAlpha = hoverTargetAlpha;
        }

        if (!moving) {
            timer.stop();
        }
        repaint();
    }

    /** Aktuell dargestellter Zeitpunkt (UTC-Millisekunden). */
    public long now() { return simulatedTime; }

    /** Setzt den dargestellten Zeitpunkt manuell (deaktiviert nichts, wirkt sofort). */
    public void setTimeMillis(long t) {
        simulatedTime = t;
        ensureRunning();
        repaint();
    }

    private long viewStart() { return now() + viewOffsetMillis; }
    private long viewEnd() { return viewStart() + viewSpanMillis; }

    /**
     * Grenze zwischen Messung und Vorhersage. Standardmaessig der aktuell
     * dargestellte Zeitpunkt, damit die Grenze im Zeitraffer mitwandert;
     * bei {@code forecastFromNow == false} gilt der Wert aus dem Model.
     */
    private long forecastStart() {
        return forecastFromNow ? now() : model.getForecastStartMillis();
    }

    // ====================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            if (w <= 4 || h <= 4) return;

            layoutRects(w, h);
            paintPanelGlass(g2, w, h);

            if (model == null) {
                paintPlaceholder(g2, w, h);
                return;
            }

            if (viewMode.showsScene() && sceneRect.width > 40 && sceneRect.height > 80) {
                Shape oldClip = g2.getClip();
                g2.clip(new RoundRectangle2D.Float(sceneRect.x, sceneRect.y,
                        sceneRect.width, sceneRect.height, arc, arc));
                paintScene(g2, sceneRect);
                g2.setClip(oldClip);
                paintGlassFrame(g2, sceneRect);
            }

            if (viewMode.showsCurve() && chartRect.width > 60 && chartRect.height > 80) {
                Shape oldClip = g2.getClip();
                g2.clip(new RoundRectangle2D.Float(chartRect.x, chartRect.y,
                        chartRect.width, chartRect.height, arc, arc));
                paintChart(g2, chartRect);
                g2.setClip(oldClip);
                paintGlassFrame(g2, chartRect);
                if (showTooltip && hoverAlpha > 0.01f) paintHoverOverlay(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    private void layoutRects(int w, int h) {
        int pad = 8;
        int gap = 8;
        if (viewMode == FTidalViewMode.CURVE_ONLY) {
            sceneRect.setBounds(0, 0, 0, 0);
            chartRect.setBounds(pad, pad, w - 2 * pad, h - 2 * pad);
        } else if (viewMode == FTidalViewMode.SCENE_ONLY) {
            sceneRect.setBounds(pad, pad, w - 2 * pad, h - 2 * pad);
            chartRect.setBounds(0, 0, 0, 0);
        } else {
            int sw = Math.max(150, Math.min(Math.round((w - 2 * pad) * sceneRatio), w - 2 * pad - 200));
            sceneRect.setBounds(pad, pad, sw, h - 2 * pad);
            chartRect.setBounds(pad + sw + gap, pad, w - 2 * pad - sw - gap, h - 2 * pad);
        }
        int left = 46, right = 14, top = 30, bottom = 34;
        plotRect.setBounds(chartRect.x + left, chartRect.y + top,
                Math.max(1, chartRect.width - left - right),
                Math.max(1, chartRect.height - top - bottom));
    }

    private void paintPanelGlass(Graphics2D g2, int w, int h) {
        Paint oldPaint = g2.getPaint();
        g2.setPaint(new GradientPaint(0, 0, FColors.lighten(panelColor, 0.06f),
                0, h, FColors.darken(panelColor, 0.25f)));
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, arc + 4, arc + 4));
        g2.setPaint(oldPaint);
    }

    private void paintGlassFrame(Graphics2D g2, Rectangle r) {
        Stroke old = g2.getStroke();
        Paint oldPaint = g2.getPaint();
        RoundRectangle2D.Float rr =
                new RoundRectangle2D.Float(r.x + 0.5f, r.y + 0.5f, r.width - 1, r.height - 1, arc, arc);
        g2.setPaint(FColors.withAlpha(glassBody, 22));
        g2.fill(rr);
        g2.setStroke(new BasicStroke(1.4f));
        g2.setPaint(FColors.scaleAlpha(glassRim, 0.75f * reveal + 0.25f));
        g2.draw(rr);
        // Shine oben
        Shape oldClip = g2.getClip();
        g2.clip(rr);
        float shineH = Math.max(2f, Math.min(50f, r.height * 0.3f));
        g2.setPaint(new GradientPaint(r.x, r.y, new Color(255, 255, 255, 26),
                r.x, r.y + shineH, new Color(255, 255, 255, 0)));
        g2.fill(rr);
        g2.setClip(oldClip);
        g2.setStroke(old);
        g2.setPaint(oldPaint);
    }

    private void paintPlaceholder(Graphics2D g2, int w, int h) {
        g2.setColor(mutedColor);
        g2.setFont(FTheme.getInstance().getFont(FFontRole.TITLE));
        String s = "Kein Pegelmodell gesetzt";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(s, (w - fm.stringWidth(s)) / 2, h / 2);
    }

    // ============================================================ SZENE

    private void paintScene(Graphics2D g2, Rectangle r) {
        double historic = model.getHistoricHighMeters();
        double topM = historic + 1.4;
        double bottomM = 0.0;

        int groundY = r.y + r.height - 16;
        int skyTop = r.y + 26;
        double pxPerM = (groundY - skyTop) / (topM - bottomM);

        paintSky(g2, r, skyTop, groundY);

        double level = Double.isNaN(waterDisplay) ? model.getLevelAt(now()) : waterDisplay;
        double waterY = mToY(level, groundY, pxPerM);

        // --- Pfahl mit Messlatte (Mitte-links), Haus rechts daneben ---
        int staffCx = r.x + Math.round(r.width * 0.30f);
        int staffW = Math.max(12, Math.round(r.width * 0.075f));
        int pileW = Math.round(staffW * 1.9f);

        int pileTopY = (int) Math.round(mToY(topM - 0.25, groundY, pxPerM));

        paintHouse(g2, r, groundY, pxPerM, topM);
        paintPile(g2, staffCx, pileW, pileTopY, groundY);
        paintStaff(g2, staffCx, staffW, groundY, pxPerM, topM);
        if (showGrowth) paintGrowth(g2, staffCx, pileW, groundY, pxPerM, historic);

        // --- Wasser ueber alles legen (halbtransparent) ---
        paintWater(g2, r, waterY, groundY);

        if (showThresholds) paintSceneThresholds(g2, r, groundY, pxPerM);
        if (showHistoricMark) paintHistoricMark(g2, r, groundY, pxPerM, historic);

        paintSceneReadout(g2, r, level);
    }

    private double mToY(double meters, int groundY, double pxPerM) {
        return groundY - meters * pxPerM;
    }

    private void paintSky(Graphics2D g2, Rectangle r, int skyTop, int groundY) {
        Paint old = g2.getPaint();
        g2.setPaint(new GradientPaint(r.x, r.y, FColors.blend(panelColor, waterColorTop, 0.35f),
                r.x, groundY, FColors.darken(panelColor, 0.1f)));
        g2.fillRect(r.x, r.y, r.width, r.height);
        // Mondschein hinter dem Haus
        float cx = r.x + r.width * 0.72f;
        float cy = r.y + r.height * 0.16f;
        float rad = Math.max(20f, r.width * 0.45f);
        g2.setPaint(new RadialGradientPaint(cx, cy, rad,
                new float[] { 0f, 1f },
                new Color[] { FColors.withAlpha(curveColor, (int) (34 * reveal)),
                              FColors.withAlpha(curveColor, 0) }));
        g2.fillRect(r.x, r.y, r.width, r.height);
        g2.setPaint(old);
    }

    private void paintHouse(Graphics2D g2, Rectangle r, int groundY, double pxPerM, double topM) {
        double baseM = model.getHistoricHighMeters() + 0.30;
        int bx = r.x + Math.round(r.width * 0.56f);
        int bw = Math.max(46, Math.round(r.width * 0.36f));
        int bh = Math.max(34, Math.round(bw * 0.72f));
        int floorY = (int) Math.round(mToY(baseM, groundY, pxPerM));
        int bodyTop = floorY - bh;

        int depth = Math.max(8, Math.round(bw * 0.26f));

        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();

        // --- Stelzen unter dem Haus ---
        g2.setPaint(FColors.darken(pileColor, 0.15f));
        int[] stiltX = { bx + 4, bx + bw - 10, bx + bw / 2 };
        for (int i = 0; i < stiltX.length; i++) {
            int sw = Math.max(4, bw / 16);
            g2.fillRect(stiltX[i], floorY, sw, groundY - floorY);
            g2.setPaint(FColors.lighten(pileColor, 0.10f));
            g2.fillRect(stiltX[i], floorY, Math.max(2, sw / 3), groundY - floorY);
            g2.setPaint(FColors.darken(pileColor, 0.15f));
        }
        // Diagonalstreben
        g2.setStroke(new BasicStroke(Math.max(2f, bw / 34f)));
        g2.setPaint(FColors.darken(pileColor, 0.25f));
        g2.draw(new Line2D.Float(stiltX[0], floorY + (groundY - floorY) * 0.55f,
                stiltX[2], floorY + (groundY - floorY) * 0.20f));
        g2.draw(new Line2D.Float(stiltX[1], floorY + (groundY - floorY) * 0.55f,
                stiltX[2], floorY + (groundY - floorY) * 0.20f));

        // --- Korpus: rechte Seitenflaeche (Tiefe) ---
        GeneralPath side = new GeneralPath(Path2D.WIND_NON_ZERO);
        side.moveTo(bx + bw, bodyTop);
        side.lineTo(bx + bw + depth, bodyTop - depth * 0.5f);
        side.lineTo(bx + bw + depth, floorY - depth * 0.5f);
        side.lineTo(bx + bw, floorY);
        side.closePath();
        g2.setPaint(new GradientPaint(bx + bw, bodyTop, FColors.darken(houseWallColor, 0.32f),
                bx + bw + depth, floorY, FColors.darken(houseWallColor, 0.52f)));
        g2.fill(side);

        // --- Korpus: Frontflaeche ---
        g2.setPaint(new GradientPaint(bx, bodyTop, FColors.lighten(houseWallColor, 0.16f),
                bx, floorY, FColors.darken(houseWallColor, 0.22f)));
        g2.fillRect(bx, bodyTop, bw, bh);

        // --- Dach: Front-Giebel + Schraege nach hinten ---
        int roofH = Math.max(12, Math.round(bh * 0.42f));
        GeneralPath gable = new GeneralPath(Path2D.WIND_NON_ZERO);
        gable.moveTo(bx - 4, bodyTop);
        gable.lineTo(bx + bw / 2f, bodyTop - roofH);
        gable.lineTo(bx + bw + 4, bodyTop);
        gable.closePath();
        g2.setPaint(new GradientPaint(bx, bodyTop - roofH, FColors.lighten(houseRoofColor, 0.28f),
                bx, bodyTop, FColors.darken(houseRoofColor, 0.18f)));
        g2.fill(gable);

        GeneralPath roofSide = new GeneralPath(Path2D.WIND_NON_ZERO);
        roofSide.moveTo(bx + bw / 2f, bodyTop - roofH);
        roofSide.lineTo(bx + bw / 2f + depth, bodyTop - roofH - depth * 0.5f);
        roofSide.lineTo(bx + bw + depth + 4, bodyTop - depth * 0.5f);
        roofSide.lineTo(bx + bw + 4, bodyTop);
        roofSide.closePath();
        g2.setPaint(new GradientPaint(bx + bw / 2f, bodyTop - roofH,
                FColors.darken(houseRoofColor, 0.30f),
                bx + bw + depth, bodyTop, FColors.darken(houseRoofColor, 0.55f)));
        g2.fill(roofSide);

        // --- Fenster mit warmem Licht ---
        int winW = Math.max(8, Math.round(bw * 0.26f));
        int winH = Math.max(8, Math.round(bh * 0.30f));
        int winX = bx + Math.round(bw * 0.18f);
        int winY = bodyTop + Math.round(bh * 0.26f);
        float glowPulse = 0.72f + 0.28f * (float) Math.sin(pulse * 0.9f);
        g2.setPaint(new RadialGradientPaint(winX + winW / 2f, winY + winH / 2f,
                Math.max(6f, winW * 2.2f), new float[] { 0f, 1f },
                new Color[] { FColors.withAlpha(houseWindowColor, (int) (90 * glowPulse * reveal)),
                              FColors.withAlpha(houseWindowColor, 0) }));
        g2.fillRect(bx - winW, bodyTop, bw + 2 * winW, bh);
        g2.setPaint(FColors.withAlpha(houseWindowColor, (int) (220 * glowPulse)));
        g2.fillRect(winX, winY, winW, winH);
        g2.setPaint(FColors.darken(houseWallColor, 0.5f));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawRect(winX, winY, winW, winH);
        g2.draw(new Line2D.Float(winX + winW / 2f, winY, winX + winW / 2f, winY + winH));

        // --- Tuer ---
        int doorW = Math.max(7, Math.round(bw * 0.16f));
        int doorH = Math.max(12, Math.round(bh * 0.42f));
        g2.setPaint(FColors.darken(houseWallColor, 0.45f));
        g2.fillRect(bx + bw - doorW - Math.round(bw * 0.14f), floorY - doorH, doorW, doorH);

        // --- Gelaender / Steg ---
        g2.setPaint(FColors.lighten(houseWallColor, 0.30f));
        g2.fillRect(bx - 8, floorY, bw + 16, Math.max(3, bh / 16));

        // --- Leiter hinunter zum Wasser ---
        g2.setStroke(new BasicStroke(Math.max(1.6f, bw / 46f)));
        g2.setPaint(FColors.lighten(pileColor, 0.32f));
        int ladX = bx - 6;
        g2.draw(new Line2D.Float(ladX, floorY, ladX, groundY - 4));
        g2.draw(new Line2D.Float(ladX + 9, floorY, ladX + 9, groundY - 4));
        for (int y = floorY + 8; y < groundY - 4; y += 10) {
            g2.draw(new Line2D.Float(ladX, y, ladX + 9, y));
        }

        g2.setPaint(old);
        g2.setStroke(oldStroke);
    }

    private void paintPile(Graphics2D g2, int cx, int pileW, int topY, int groundY) {
        Paint old = g2.getPaint();
        int x = cx - pileW / 2;
        int depth = Math.max(5, Math.round(pileW * 0.35f));

        // Seitenflaeche
        GeneralPath side = new GeneralPath(Path2D.WIND_NON_ZERO);
        side.moveTo(x + pileW, topY);
        side.lineTo(x + pileW + depth, topY - depth * 0.5f);
        side.lineTo(x + pileW + depth, groundY - depth * 0.5f);
        side.lineTo(x + pileW, groundY);
        side.closePath();
        g2.setPaint(FColors.darken(pileColor, 0.35f));
        g2.fill(side);

        // Deckflaeche
        GeneralPath top = new GeneralPath(Path2D.WIND_NON_ZERO);
        top.moveTo(x, topY);
        top.lineTo(x + depth, topY - depth * 0.5f);
        top.lineTo(x + pileW + depth, topY - depth * 0.5f);
        top.lineTo(x + pileW, topY);
        top.closePath();
        g2.setPaint(FColors.lighten(pileColor, 0.30f));
        g2.fill(top);

        // Frontflaeche mit Holzmaserung
        g2.setPaint(new GradientPaint(x, topY, FColors.lighten(pileColor, 0.18f),
                x + pileW, topY, FColors.darken(pileColor, 0.28f)));
        g2.fillRect(x, topY, pileW, groundY - topY);
        g2.setPaint(FColors.withAlpha(FColors.darken(pileColor, 0.5f), 90));
        for (int i = 1; i < 4; i++) {
            int gx = x + i * pileW / 4;
            g2.drawLine(gx, topY + 2, gx, groundY);
        }
        g2.setPaint(old);
    }

    private void paintStaff(Graphics2D g2, int cx, int staffW, int groundY,
                            double pxPerM, double topM) {
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        Font oldFont = g2.getFont();

        int x = cx - staffW / 2;
        int yTop = (int) Math.round(mToY(topM - 0.35, groundY, pxPerM));

        // Lattenkoerper
        g2.setPaint(new GradientPaint(x, 0, FColors.lighten(staffLightColor, 0.10f),
                x + staffW, 0, FColors.darken(staffLightColor, 0.28f)));
        g2.fillRect(x, yTop, staffW, groundY - yTop);

        // Dezimeterteilung: E-Muster in Weinrot je vollem Meter abwechselnd
        double startM = 0.0;
        double endM = topM - 0.35;
        g2.setPaint(staffDarkColor);
        for (double m = startM; m < endM; m += 0.2) {
            int y0 = (int) Math.round(mToY(m + 0.1, groundY, pxPerM));
            int y1 = (int) Math.round(mToY(m, groundY, pxPerM));
            if (y1 < yTop) continue;
            g2.fillRect(x + 1, y0, staffW - 2, Math.max(1, y1 - y0));
        }
        // Meterlinien + Beschriftung
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        g2.setStroke(new BasicStroke(1.2f));
        for (int m = 0; m <= (int) endM; m++) {
            int y = (int) Math.round(mToY(m, groundY, pxPerM));
            if (y < yTop) continue;
            g2.setPaint(FColors.withAlpha(textColor, 200));
            g2.draw(new Line2D.Float(x - 4, y, x + staffW + 4, y));
            String s = Integer.toString(m);
            g2.setPaint(FColors.withAlpha(textColor, 190));
            g2.drawString(s, x - 6 - fm.stringWidth(s), y + fm.getAscent() / 2 - 1);
        }

        // Glasrand der Latte
        g2.setStroke(new BasicStroke(1.3f));
        g2.setPaint(FColors.scaleAlpha(glassRim, 0.8f));
        g2.drawRect(x, yTop, staffW, groundY - yTop);

        g2.setFont(oldFont);
        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private void rebuildGrowth(int w, int h) {
        if (growthSeedW == w && growthSeedH == h && growthX != null) return;
        growthSeedW = w;
        growthSeedH = h;
        Random rnd = new Random(0x7A1DE5EEDL);
        int n = 320;
        growthX = new float[n];
        growthY = new float[n];
        growthS = new float[n];
        growthKind = new int[n];
        for (int i = 0; i < n; i++) {
            growthX[i] = rnd.nextFloat();
            // quadratische Verteilung: unten dichter als oben
            float u = rnd.nextFloat();
            growthY[i] = u * u;
            growthS[i] = 0.4f + rnd.nextFloat() * 0.9f;
            growthKind[i] = rnd.nextInt(100);
        }
    }

    private void paintGrowth(Graphics2D g2, int cx, int pileW, int groundY,
                             double pxPerM, double historicM) {
        rebuildGrowth(getWidth(), getHeight());
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();

        double mlw = model.getDatumMeters() - 1.4;     // grober Tidenniedrigwasser-Bereich
        double mhw = model.getDatumMeters() + 1.4;
        int xLeft = cx - pileW / 2 - 2;
        int band = pileW + 6;

        int yBottom = groundY;
        int yTop = (int) Math.round(mToY(historicM, groundY, pxPerM));

        // --- Algen: dauerhaft nasser Bereich bis knapp ueber MThw ---
        int algaeTop = (int) Math.round(mToY(mhw + 0.2, groundY, pxPerM));
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < growthX.length; i++) {
            if (growthKind[i] >= 55) continue;
            float fx = xLeft + growthX[i] * band;
            float fy = yBottom - growthY[i] * (yBottom - algaeTop);
            float len = 5f + growthS[i] * 9f;
            float sway = (float) Math.sin(wavePhase * 1.3 + i * 0.7) * 2.6f;
            Color c = i % 3 == 0 ? FColors.lighten(algaeColor, 0.18f) : algaeColor;
            g2.setPaint(FColors.withAlpha(c, (int) (200 * reveal)));
            GeneralPath frond = new GeneralPath(Path2D.WIND_NON_ZERO);
            frond.moveTo(fx, fy);
            frond.quadTo(fx + sway, fy - len * 0.6f, fx + sway * 1.6f, fy - len);
            g2.draw(frond);
        }

        // --- Muscheln: Wechselwasserbereich bis zur historischen Hoechstmarke ---
        int barnBottom = (int) Math.round(mToY(mlw, groundY, pxPerM));
        for (int i = 0; i < growthX.length; i++) {
            if (growthKind[i] < 55) continue;
            float t = growthY[i];
            float fy = barnBottom - t * (barnBottom - yTop);
            float fx = xLeft + growthX[i] * band;
            float rr = 1.3f + growthS[i] * 2.1f;
            // nach oben ausduennen
            int alpha = (int) ((235 - 150 * t) * reveal);
            if (alpha <= 4) continue;
            g2.setPaint(FColors.withAlpha(barnacleColor, alpha));
            g2.fill(new Ellipse2D.Float(fx - rr, fy - rr * 0.75f, rr * 2f, rr * 1.5f));
            g2.setPaint(FColors.withAlpha(FColors.darken(barnacleColor, 0.45f), alpha));
            g2.draw(new Ellipse2D.Float(fx - rr, fy - rr * 0.75f, rr * 2f, rr * 1.5f));
        }

        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private void paintWater(Graphics2D g2, Rectangle r, double waterY, int groundY) {
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        Composite oldComp = g2.getComposite();

        int x0 = r.x;
        int x1 = r.x + r.width;
        int bottom = r.y + r.height;
        if (waterY > bottom - 2) waterY = bottom - 2;
        if (waterY < r.y) waterY = r.y;

        // Wellenfoermige Oberkante als Ueberlagerung dreier Sinus
        GeneralPath surface = new GeneralPath(Path2D.WIND_NON_ZERO);
        float amp = Math.max(1.5f, r.height * 0.010f);
        surface.moveTo(x0, waveY(x0, r, waterY, amp));
        for (int x = x0; x <= x1; x += 3) {
            surface.lineTo(x, waveY(x, r, waterY, amp));
        }
        GeneralPath body = (GeneralPath) surface.clone();
        body.lineTo(x1, bottom);
        body.lineTo(x0, bottom);
        body.closePath();

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.86f * clamp01(reveal + 0.15f)));
        g2.setPaint(new GradientPaint(0, (float) waterY, FColors.withAlpha(waterColorTop, 210),
                0, bottom, FColors.withAlpha(waterColorBottom, 245)));
        g2.fill(body);

        // Lichtband knapp unter der Oberflaeche
        Shape oldClip = g2.getClip();
        g2.clip(body);
        g2.setPaint(new GradientPaint(0, (float) waterY, FColors.withAlpha(foamColor, 60),
                0, (float) waterY + Math.max(6f, r.height * 0.05f), FColors.withAlpha(foamColor, 0)));
        g2.fillRect(x0, (int) waterY - 2, r.width, r.height);
        g2.setClip(oldClip);
        g2.setComposite(oldComp);

        // Schaumkrone
        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setPaint(FColors.withAlpha(foamColor, (int) (200 * reveal)));
        g2.draw(surface);
        g2.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setPaint(FColors.withAlpha(foamColor, (int) (44 * reveal)));
        g2.draw(surface);

        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private float waveY(int x, Rectangle r, double waterY, float amp) {
        double t = (x - r.x) * 0.045;
        double v = Math.sin(t + wavePhase * 1.7) * 1.0
                 + Math.sin(t * 2.3 - wavePhase * 2.4) * 0.45
                 + Math.sin(t * 0.6 + wavePhase * 0.8) * 0.6;
        return (float) (waterY + v * amp * 0.5);
    }

    private void paintSceneThresholds(Graphics2D g2, Rectangle r, int groundY, double pxPerM) {
        List<FStormThreshold> list = model.getStormThresholds();
        if (list.isEmpty()) return;
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        Font oldFont = g2.getFont();
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();
        float glow = 0.62f + 0.38f * (float) Math.sin(pulse * 1.1);

        for (int i = 0; i < list.size(); i++) {
            FStormThreshold t = list.get(i);
            int y = (int) Math.round(mToY(t.getLevelMeters(), groundY, pxPerM));
            if (y < r.y + 4 || y > groundY) continue;
            g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setPaint(FColors.withAlpha(t.getColor(), (int) (40 * glow * reveal)));
            g2.draw(new Line2D.Float(r.x + 4, y, r.x + r.width - 4, y));
            g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[] { 7f, 5f }, 0f));
            g2.setPaint(FColors.withAlpha(t.getColor(), (int) (215 * reveal)));
            g2.draw(new Line2D.Float(r.x + 4, y, r.x + r.width - 4, y));
            String s = String.format("%.2f m", t.getLevelMeters());
            g2.drawString(s, r.x + r.width - 6 - fm.stringWidth(s), y - 3);
        }
        g2.setFont(oldFont);
        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private void paintHistoricMark(Graphics2D g2, Rectangle r, int groundY,
                                   double pxPerM, double historicM) {
        int y = (int) Math.round(mToY(historicM, groundY, pxPerM));
        if (y < r.y || y > groundY) return;
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        Font oldFont = g2.getFont();

        g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setPaint(FColors.withAlpha(historicColor, (int) (36 * reveal)));
        g2.draw(new Line2D.Float(r.x + 4, y, r.x + r.width - 4, y));
        g2.setStroke(new BasicStroke(1.8f));
        g2.setPaint(FColors.withAlpha(historicColor, (int) (230 * reveal)));
        g2.draw(new Line2D.Float(r.x + 4, y, r.x + r.width - 4, y));

        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(Font.BOLD));
        String label = model.getHistoricHighLabel();
        if (label != null && !label.isEmpty()) {
            g2.setPaint(FColors.withAlpha(historicColor, (int) (240 * reveal)));
            g2.drawString(label, r.x + 8, y - 5);
        }
        g2.setFont(oldFont);
        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private void paintSceneReadout(Graphics2D g2, Rectangle r, double level) {
        Paint old = g2.getPaint();
        Font oldFont = g2.getFont();

        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        g2.setPaint(mutedColor);
        g2.drawString(model.getStationName(), r.x + 10, r.y + 16);

        g2.setFont(FTheme.getInstance().getFont(FFontRole.HEADING));
        FontMetrics fm = g2.getFontMetrics();
        String s = String.format("%.2f m", level);
        int sx = r.x + r.width - 10 - fm.stringWidth(s);
        // Glow hinter dem Messwert
        g2.setPaint(FColors.withAlpha(curveColor, (int) (55 * reveal)));
        g2.drawString(s, sx + 1, r.y + 20);
        g2.setPaint(textColor);
        g2.drawString(s, sx, r.y + 19);

        g2.setFont(oldFont);
        g2.setPaint(old);
    }

    // ============================================================ DIAGRAMM

    /**
     * Tastet die Kurve spaltenweise ab. Ein Durchgang pro Frame &mdash; Bereichs-
     * ermittlung, Fuellung und Linie arbeiten anschliessend auf demselben Feld.
     */
    private void sampleCurve(long t0, long t1) {
        int n = Math.max(1, plotRect.width);
        if (curveY == null || curveY.length != n + 1) curveY = new double[n + 1];
        if (curveM == null || curveM.length != n + 1) curveM = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            curveM[i] = model.getLevelAt(xToT(plotRect.x + i, t0, t1));
        }
    }

    /** Rundet auf volle Stunden ab/auf, damit der Ereignis-Cache beim Ticken haelt. */
    private static long floorHour(long t) { return Math.floorDiv(t, HOUR) * HOUR; }
    private static long ceilHour(long t)  { return floorHour(t) + HOUR; }

    private void paintChart(Graphics2D g2, Rectangle r) {
        long t0 = viewStart();
        long t1 = viewEnd();
        sampleCurve(t0, t1);
        computePlotRange(t0, t1);
        for (int i = 0; i < curveM.length; i++) curveY[i] = mToPlotY(curveM[i]);

        paintChartBackground(g2, r);
        paintForecastRegion(g2, t0, t1);
        if (showGrid) paintGrid(g2, t0, t1);
        if (showThresholds) paintChartThresholds(g2);
        if (showHistoricMark) paintChartHistoric(g2);
        paintCurve(g2, t0, t1);
        paintNowMarker(g2, t0, t1);
        if (showEvents) paintEvents(g2, t0, t1);
        paintAxes(g2, r, t0, t1);
        if (showLegend) paintLegend(g2, r);
    }

    private void computePlotRange(long t0, long t1) {
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int i = 0; i < curveM.length; i++) {
            double v = curveM[i];
            if (v < min) min = v;
            if (v > max) max = v;
        }
        if (min > max) { min = 0; max = 1; }

        if (showThresholds) {
            List<FStormThreshold> th = model.getStormThresholds();
            for (int i = 0; i < th.size(); i++) {
                double lv = th.get(i).getLevelMeters();
                if (lv <= max + 2.2 && lv > max) max = lv;
            }
        }
        double pad = Math.max(0.25, (max - min) * 0.16);
        plotMinM = min - pad;
        plotMaxM = max + pad * 1.35;
    }

    private double tToX(long t, long t0, long t1) {
        return plotRect.x + (t - t0) / (double) (t1 - t0) * plotRect.width;
    }

    private long xToT(double x, long t0, long t1) {
        return t0 + Math.round((x - plotRect.x) / plotRect.width * (t1 - t0));
    }

    private double mToPlotY(double m) {
        return plotRect.y + plotRect.height
                - (m - plotMinM) / (plotMaxM - plotMinM) * plotRect.height;
    }

    private void paintChartBackground(Graphics2D g2, Rectangle r) {
        Paint old = g2.getPaint();
        g2.setPaint(new GradientPaint(r.x, r.y, FColors.darken(panelColor, 0.08f),
                r.x, r.y + r.height, FColors.darken(panelColor, 0.32f)));
        g2.fillRect(r.x, r.y, r.width, r.height);
        g2.setPaint(old);
    }

    private void paintForecastRegion(Graphics2D g2, long t0, long t1) {
        long fs = forecastStart();
        long start = Math.max(fs, t0);
        if (start >= t1) return;
        double x = tToX(start, t0, t1);
        double xEnd = plotRect.x + plotRect.width;
        if (xEnd - x < 2.0) return;
        Paint old = g2.getPaint();
        g2.setPaint(new GradientPaint((float) x, 0, FColors.withAlpha(forecastColor, 34),
                (float) xEnd, 0, FColors.withAlpha(forecastColor, 12)));
        g2.fillRect((int) x, plotRect.y, (int) (plotRect.x + plotRect.width - x), plotRect.height);
        g2.setPaint(old);
    }

    private void paintGrid(Graphics2D g2, long t0, long t1) {
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(1f));
        g2.setPaint(FColors.withAlpha(mutedColor, 34));

        // Horizontal: jeder volle Meter
        int m0 = (int) Math.ceil(plotMinM);
        int m1 = (int) Math.floor(plotMaxM);
        for (int m = m0; m <= m1; m++) {
            int y = (int) Math.round(mToPlotY(m));
            g2.drawLine(plotRect.x, y, plotRect.x + plotRect.width, y);
        }

        // Vertikal: dynamisches Stundenraster
        long stepH = gridStepHours(t1 - t0);
        long step = stepH * HOUR;
        long tick = alignTo(t0, step);
        while (tick <= t1) {
            int x = (int) Math.round(tToX(tick, t0, t1));
            boolean midnight = isMidnight(tick);
            g2.setPaint(FColors.withAlpha(mutedColor, midnight ? 70 : 30));
            g2.drawLine(x, plotRect.y, x, plotRect.y + plotRect.height);
            tick += step;
        }
        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private long gridStepHours(long span) {
        long h = span / HOUR;
        if (h <= 12) return 1;
        if (h <= 30) return 2;
        if (h <= 72) return 6;
        if (h <= 168) return 12;
        if (h <= 480) return 24;
        return 48;
    }

    private long alignTo(long t, long step) {
        long off = timeZone.getOffset(t);
        return ((t + off) / step) * step - off;
    }

    private boolean isMidnight(long t) {
        long off = timeZone.getOffset(t);
        return ((t + off) % 86400000L) == 0L;
    }

    private void paintChartThresholds(Graphics2D g2) {
        List<FStormThreshold> list = model.getStormThresholds();
        if (list.isEmpty()) return;
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        Font oldFont = g2.getFont();
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();
        float glow = 0.6f + 0.4f * (float) Math.sin(pulse * 1.1);

        for (int i = 0; i < list.size(); i++) {
            FStormThreshold t = list.get(i);
            double lv = t.getLevelMeters();
            if (lv < plotMinM || lv > plotMaxM) continue;
            int y = (int) Math.round(mToPlotY(lv));
            g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setPaint(FColors.withAlpha(t.getColor(), (int) (34 * glow * reveal)));
            g2.drawLine(plotRect.x, y, plotRect.x + plotRect.width, y);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[] { 9f, 6f }, 0f));
            g2.setPaint(FColors.withAlpha(t.getColor(), (int) (225 * reveal)));
            g2.drawLine(plotRect.x, y, plotRect.x + plotRect.width, y);

            String s = t.getLabel() + "  " + String.format("%.2f m", lv);
            int sw = fm.stringWidth(s);
            int bx = plotRect.x + plotRect.width - sw - 12;
            g2.setPaint(FColors.withAlpha(panelColor, 205));
            g2.fill(new RoundRectangle2D.Float(bx - 5, y - fm.getAscent() - 3,
                    sw + 10, fm.getHeight() + 2, 8, 8));
            g2.setPaint(FColors.withAlpha(t.getColor(), (int) (245 * reveal)));
            g2.drawString(s, bx, y - 3);
        }
        g2.setFont(oldFont);
        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private void paintChartHistoric(Graphics2D g2) {
        double lv = model.getHistoricHighMeters();
        if (lv < plotMinM || lv > plotMaxM) return;
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        int y = (int) Math.round(mToPlotY(lv));
        g2.setStroke(new BasicStroke(1.8f));
        g2.setPaint(FColors.withAlpha(historicColor, (int) (225 * reveal)));
        g2.drawLine(plotRect.x, y, plotRect.x + plotRect.width, y);
        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private void paintCurve(Graphics2D g2, long t0, long t1) {
        if (plotRect.width < 4) return;
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        Shape oldClip = g2.getClip();
        g2.clip(plotRect);

        long fs = forecastStart();
        int n = plotRect.width;
        double[] xs = new double[n + 1];
        double[] ys = curveY;
        for (int i = 0; i <= n; i++) {
            xs[i] = plotRect.x + i;
        }

        // Reveal von links nach rechts
        int visible = Math.max(1, Math.round(n * reveal));

        // --- Flaechenfuellung unter der Vergangenheitskurve ---
        int splitIdx = (int) Math.round(tToX(Math.max(t0, Math.min(fs, t1)), t0, t1)) - plotRect.x;
        splitIdx = Math.max(0, Math.min(n, splitIdx));

        GeneralPath fill = new GeneralPath(Path2D.WIND_NON_ZERO);
        fill.moveTo(xs[0], plotRect.y + plotRect.height);
        for (int i = 0; i <= Math.min(splitIdx, visible); i++) fill.lineTo(xs[i], ys[i]);
        fill.lineTo(xs[Math.min(splitIdx, visible)], plotRect.y + plotRect.height);
        fill.closePath();
        g2.setPaint(new GradientPaint(0, plotRect.y, FColors.withAlpha(curveColor, 92),
                0, plotRect.y + plotRect.height, FColors.withAlpha(curveColor, 4)));
        g2.fill(fill);

        // --- Vergangenheit: leuchtende Linie ---
        GeneralPath past = new GeneralPath(Path2D.WIND_NON_ZERO);
        for (int i = 0; i <= Math.min(splitIdx, visible); i++) {
            if (i == 0) past.moveTo(xs[i], ys[i]); else past.lineTo(xs[i], ys[i]);
        }
        g2.setStroke(new BasicStroke(6.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setPaint(FColors.withAlpha(curveColor, 46));
        g2.draw(past);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setPaint(curveColor);
        g2.draw(past);

        // --- Vorhersage: gedaempft und gestrichelt ---
        if (splitIdx < visible) {
            GeneralPath fut = new GeneralPath(Path2D.WIND_NON_ZERO);
            for (int i = splitIdx; i <= visible; i++) {
                if (i == splitIdx) fut.moveTo(xs[i], ys[i]); else fut.lineTo(xs[i], ys[i]);
            }
            GeneralPath futFill = (GeneralPath) fut.clone();
            futFill.lineTo(xs[visible], plotRect.y + plotRect.height);
            futFill.lineTo(xs[splitIdx], plotRect.y + plotRect.height);
            futFill.closePath();
            g2.setPaint(new GradientPaint(0, plotRect.y, FColors.withAlpha(forecastColor, 46),
                    0, plotRect.y + plotRect.height, FColors.withAlpha(forecastColor, 3)));
            g2.fill(futFill);

            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    10f, new float[] { 8f, 6f }, 0f));
            g2.setPaint(forecastColor);
            g2.draw(fut);
        }

        g2.setClip(oldClip);
        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private void paintNowMarker(Graphics2D g2, long t0, long t1) {
        long t = now();
        if (t < t0 || t > t1) return;
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        int x = (int) Math.round(tToX(t, t0, t1));
        double y = mToPlotY(Double.isNaN(waterDisplay) ? model.getLevelAt(t) : waterDisplay);

        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[] { 3f, 4f }, 0f));
        g2.setPaint(FColors.withAlpha(textColor, 110));
        g2.drawLine(x, plotRect.y, x, plotRect.y + plotRect.height);

        float p = 0.5f + 0.5f * (float) Math.sin(pulse * 1.6);
        float rr = 4.5f + p * 3.5f;
        g2.setPaint(FColors.withAlpha(curveColor, (int) (70 * (1f - p) + 30)));
        g2.fill(new Ellipse2D.Double(x - rr, y - rr, rr * 2, rr * 2));
        g2.setPaint(curveColor);
        g2.fill(new Ellipse2D.Double(x - 3.2, y - 3.2, 6.4, 6.4));
        g2.setPaint(FColors.lighten(curveColor, 0.6f));
        g2.fill(new Ellipse2D.Double(x - 1.4, y - 1.4, 2.8, 2.8));

        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private void paintEvents(Graphics2D g2, long t0, long t1) {
        List<FTideEvent> events = model.findEvents(floorHour(t0), ceilHour(t1));
        if (events.isEmpty()) return;
        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        Font oldFont = g2.getFont();
        Shape oldClip = g2.getClip();
        g2.clip(plotRect);
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < events.size(); i++) {
            FTideEvent e = events.get(i);
            double x = tToX(e.getTimeMillis(), t0, t1);
            if (x < plotRect.x - 30 || x > plotRect.x + plotRect.width + 30) continue;
            double y = mToPlotY(e.getLevelMeters());
            boolean hw = e.isHighWater();
            Color c = hw ? highWaterColor : lowWaterColor;
            if (e.getTimeMillis() > forecastStart()) c = FColors.blend(c, forecastColor, 0.45f);

            g2.setPaint(FColors.withAlpha(c, (int) (60 * reveal)));
            g2.fill(new Ellipse2D.Double(x - 7, y - 7, 14, 14));
            g2.setPaint(FColors.withAlpha(c, (int) (250 * reveal)));
            g2.fill(new Ellipse2D.Double(x - 3, y - 3, 6, 6));
            g2.setStroke(new BasicStroke(1.3f));
            g2.setPaint(FColors.withAlpha(FColors.lighten(c, 0.5f), (int) (220 * reveal)));
            g2.draw(new Ellipse2D.Double(x - 5, y - 5, 10, 10));

            String lab = e.getType().getShortLabel() + " " + fmtTime.format(new Date(e.getTimeMillis()));
            String val = String.format("%.2f m", e.getLevelMeters());
            int lw = Math.max(fm.stringWidth(lab), fm.stringWidth(val));
            int lx = (int) Math.round(x) - lw / 2;
            int ly = hw ? (int) y - 14 : (int) y + 14 + fm.getAscent();
            lx = Math.max(plotRect.x + 2, Math.min(lx, plotRect.x + plotRect.width - lw - 2));

            g2.setPaint(FColors.withAlpha(panelColor, 195));
            g2.fill(new RoundRectangle2D.Float(lx - 5, ly - fm.getAscent() - 3,
                    lw + 10, fm.getHeight() * 2 - 2, 8, 8));
            g2.setPaint(FColors.withAlpha(c, (int) (245 * reveal)));
            g2.drawString(lab, lx, ly);
            g2.setPaint(FColors.withAlpha(textColor, (int) (225 * reveal)));
            g2.drawString(val, lx, ly + fm.getHeight() - 2);
        }
        g2.setClip(oldClip);
        g2.setFont(oldFont);
        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private void paintAxes(Graphics2D g2, Rectangle r, long t0, long t1) {
        Paint old = g2.getPaint();
        Font oldFont = g2.getFont();
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        // Y-Achse: Meter
        g2.setPaint(mutedColor);
        int m0 = (int) Math.ceil(plotMinM);
        int m1 = (int) Math.floor(plotMaxM);
        for (int m = m0; m <= m1; m++) {
            int y = (int) Math.round(mToPlotY(m));
            String s = m + " m";
            g2.drawString(s, plotRect.x - 6 - fm.stringWidth(s), y + fm.getAscent() / 2 - 1);
        }

        // X-Achse: Zeit
        long stepH = gridStepHours(t1 - t0);
        long step = stepH * HOUR;
        long tick = alignTo(t0, step);
        int lastRight = Integer.MIN_VALUE;
        while (tick <= t1) {
            int x = (int) Math.round(tToX(tick, t0, t1));
            boolean midnight = isMidnight(tick);
            String s = midnight ? fmtDay.format(new Date(tick)) : fmtTime.format(new Date(tick));
            int sw = fm.stringWidth(s);
            if (x - sw / 2 > lastRight + 6 && x - sw / 2 >= plotRect.x - 4
                    && x + sw / 2 <= plotRect.x + plotRect.width + 4) {
                g2.setPaint(midnight ? textColor : mutedColor);
                g2.drawString(s, x - sw / 2, plotRect.y + plotRect.height + fm.getAscent() + 6);
                lastRight = x + sw / 2;
            }
            tick += step;
        }

        // Titelzeile
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        g2.setPaint(mutedColor);
        String title = "Tidenkurve  |  harmonische Vorhersage  |  " + model.getHarmonics().size()
                + " Partialtiden";
        g2.drawString(title, r.x + 12, r.y + 18);

        g2.setFont(oldFont);
        g2.setPaint(old);
    }

    private void paintLegend(Graphics2D g2, Rectangle r) {
        Paint old = g2.getPaint();
        Font oldFont = g2.getFont();
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        String[] labels = { "gemessen", "Vorhersage", "HW", "NW" };
        Color[] colors = { curveColor, forecastColor, highWaterColor, lowWaterColor };
        int x = r.x + r.width - 12;
        for (int i = labels.length - 1; i >= 0; i--) {
            int sw = fm.stringWidth(labels[i]);
            x -= sw;
            g2.setPaint(mutedColor);
            g2.drawString(labels[i], x, r.y + 18);
            x -= 8;
            g2.setPaint(colors[i]);
            g2.fill(new Ellipse2D.Float(x - 6, r.y + 10, 6, 6));
            x -= 16;
        }
        g2.setFont(oldFont);
        g2.setPaint(old);
    }

    // ============================================================ OVERLAY

    private void paintHoverOverlay(Graphics2D g2) {
        if (hoverPoint == null) return;
        long t0 = viewStart();
        long t1 = viewEnd();
        long t = xToT(hoverPoint.x, t0, t1);
        double lv = model.getLevelAt(t);
        double lvPrev = model.getLevelAt(t - 10 * MINUTE);
        boolean rising = lv > lvPrev;
        double rate = (lv - lvPrev) * 6.0;    // m/h

        // Aus derselben (gecachten) Ereignisliste wie das Diagramm, damit der
        // Cache beim Ticken nicht bei jedem Frame verworfen wird.
        FTideEvent next = null;
        List<FTideEvent> ev = model.findEvents(floorHour(t0), ceilHour(t1));
        for (int i = 0; i < ev.size(); i++) {
            if (ev.get(i).getTimeMillis() > t) { next = ev.get(i); break; }
        }

        String header = fmtDateTime.format(new Date(t));
        List<String> lines = new ArrayList<String>();
        lines.add(String.format("Wasserstand  %.2f m", lv));
        lines.add(String.format("Tendenz  %s %.2f m/h", rising ? "steigend" : "fallend", Math.abs(rate)));
        if (next != null) {
            long dt = next.getTimeMillis() - t;
            lines.add(String.format("%s  %s  (in %dh %02dmin)",
                    next.getType().getShortLabel(),
                    fmtTime.format(new Date(next.getTimeMillis())),
                    dt / HOUR, (dt % HOUR) / MINUTE));
        }
        boolean forecast = t > forecastStart();
        Color accent = forecast ? forecastColor : curveColor;

        Paint old = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        Font oldFont = g2.getFont();
        Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp01(hoverAlpha)));

        Font hf = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(Font.BOLD);
        Font bf = FTheme.getInstance().getFont(FFontRole.CAPTION);
        FontMetrics hfm = g2.getFontMetrics(hf);
        FontMetrics bfm = g2.getFontMetrics(bf);

        int wTxt = hfm.stringWidth(header);
        for (int i = 0; i < lines.size(); i++) {
            wTxt = Math.max(wTxt, bfm.stringWidth(lines.get(i)));
        }
        int padX = 12, padY = 9;
        int bw = wTxt + padX * 2 + 6;
        int bh = padY * 2 + hfm.getHeight() + lines.size() * bfm.getHeight() + 4;

        int bx = hoverPoint.x + 16;
        int by = hoverPoint.y - bh - 12;
        if (bx + bw > plotRect.x + plotRect.width) bx = hoverPoint.x - bw - 16;
        if (bx < plotRect.x) bx = plotRect.x + 2;
        if (by < plotRect.y) by = hoverPoint.y + 18;
        if (by + bh > plotRect.y + plotRect.height) by = plotRect.y + plotRect.height - bh - 2;

        // Fadenkreuz + Punkt auf der Kurve
        double cy = mToPlotY(lv);
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[] { 3f, 3f }, 0f));
        g2.setPaint(FColors.withAlpha(accent, 130));
        g2.drawLine(hoverPoint.x, plotRect.y, hoverPoint.x, plotRect.y + plotRect.height);
        g2.setPaint(FColors.withAlpha(accent, 70));
        g2.fill(new Ellipse2D.Double(hoverPoint.x - 7, cy - 7, 14, 14));
        g2.setPaint(accent);
        g2.fill(new Ellipse2D.Double(hoverPoint.x - 3.5, cy - 3.5, 7, 7));

        // Glasblase
        RoundRectangle2D.Float bubble = new RoundRectangle2D.Float(bx, by, bw, bh, 12, 12);
        g2.setPaint(new Color(0, 0, 0, 90));
        g2.fill(new RoundRectangle2D.Float(bx + 2, by + 3, bw, bh, 12, 12));
        g2.setPaint(new Color(20, 26, 36, 238));
        g2.fill(bubble);
        // Rim ohne Ausbluten in die Flaeche
        Area halo = new Area(new RoundRectangle2D.Float(bx - 2, by - 2, bw + 4, bh + 4, 14, 14));
        halo.subtract(new Area(bubble));
        g2.setPaint(FColors.withAlpha(accent, 42));
        g2.fill(halo);
        g2.setStroke(new BasicStroke(1.3f));
        g2.setPaint(FColors.scaleAlpha(glassRim, 0.9f));
        g2.draw(bubble);
        // Shine
        Shape oldClip = g2.getClip();
        g2.clip(bubble);
        g2.setPaint(new GradientPaint(bx, by, new Color(255, 255, 255, 34),
                bx, by + bh * 0.45f, new Color(255, 255, 255, 0)));
        g2.fill(bubble);
        g2.setClip(oldClip);
        // Akzentbalken
        g2.setPaint(accent);
        g2.fill(new RoundRectangle2D.Float(bx + 6, by + padY - 2, 3,
                hfm.getHeight() + lines.size() * bfm.getHeight(), 3, 3));

        int tx = bx + padX + 6;
        int ty = by + padY + hfm.getAscent();
        g2.setFont(hf);
        g2.setPaint(textColor);
        g2.drawString(header + (forecast ? "  (Vorhersage)" : ""), tx, ty);
        g2.setFont(bf);
        ty += 4;
        for (int i = 0; i < lines.size(); i++) {
            ty += bfm.getHeight();
            g2.setPaint(i == 0 ? textColor : mutedColor);
            g2.drawString(lines.get(i), tx, ty);
        }

        g2.setComposite(oldComp);
        g2.setFont(oldFont);
        g2.setStroke(oldStroke);
        g2.setPaint(old);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    // ====================================================== Properties

    public FTidalViewMode getViewMode() { return viewMode; }
    public void setViewMode(FTidalViewMode m) {
        if (m == null) return;
        FTidalViewMode old = viewMode;
        viewMode = m;
        firePropertyChange("viewMode", old, m);
        revalidate();
        repaint();
    }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        boolean old = animated;
        animated = b;
        firePropertyChange("animated", old, b);
        if (b) ensureRunning();
        repaint();
    }

    /** {@code true}, wenn die Zeit selbstaendig weiterlaeuft. */
    public boolean isLive() { return live; }
    public void setLive(boolean b) {
        boolean old = live;
        live = b;
        if (b) { simulatedTime = System.currentTimeMillis(); ensureRunning(); }
        firePropertyChange("live", old, b);
        repaint();
    }

    /** Zeitraffer: 1.0 = Echtzeit, 3600.0 = eine Stunde pro Sekunde. */
    public double getTimeLapseFactor() { return timeLapseFactor; }
    public void setTimeLapseFactor(double f) {
        double old = timeLapseFactor;
        timeLapseFactor = Math.max(0.0, Math.min(500000.0, f));
        firePropertyChange("timeLapseFactor", old, timeLapseFactor);
        ensureRunning();
    }

    /** Breite des sichtbaren Zeitfensters in Stunden. */
    public int getViewSpanHours() { return (int) (viewSpanMillis / HOUR); }
    public void setViewSpanHours(int h) {
        int old = getViewSpanHours();
        viewSpanMillis = Math.max(6, Math.min(720, h)) * HOUR;
        firePropertyChange("viewSpanHours", old, getViewSpanHours());
        repaint();
    }

    /** Versatz des Zeitfensters gegenueber &bdquo;jetzt&ldquo; in Stunden (negativ = Vergangenheit). */
    public double getViewOffsetHours() { return viewOffsetMillis / (double) HOUR; }
    public void setViewOffsetHours(double h) {
        viewOffsetMillis = Math.round(h * HOUR);
        followNow = false;
        repaint();
    }

    /** Springt zurueck auf das Standardfenster um den aktuellen Zeitpunkt. */
    public void resetView() {
        followNow = true;
        viewOffsetMillis = -Math.round(viewSpanMillis * 0.35);
        repaint();
    }

    /** {@code true}, wenn das Fenster dem aktuellen Zeitpunkt folgt. */
    public boolean isFollowNow() { return followNow; }
    public void setFollowNow(boolean b) {
        boolean old = followNow;
        followNow = b;
        if (b) resetView();
        firePropertyChange("followNow", old, b);
    }

    public float getAnimationSpeed() { return animationSpeed; }
    public void setAnimationSpeed(float s) {
        float old = animationSpeed;
        animationSpeed = Math.max(0.02f, Math.min(0.9f, s));
        firePropertyChange("animationSpeed", old, animationSpeed);
    }

    public TimeZone getTimeZone() { return timeZone; }
    public void setTimeZone(TimeZone tz) {
        if (tz == null) return;
        timeZone = tz;
        applyTimeZone();
        repaint();
    }

    public int getArc() { return arc; }
    public void setArc(int a) { arc = Math.max(0, a); repaint(); }

    /** Anteil der Szene an der Gesamtbreite (0.2 &hellip; 0.7). */
    public float getSceneRatio() { return sceneRatio; }
    public void setSceneRatio(float f) {
        sceneRatio = Math.max(0.2f, Math.min(0.7f, f));
        revalidate();
        repaint();
    }

    public boolean isShowGrid() { return showGrid; }
    public void setShowGrid(boolean b) { showGrid = b; repaint(); }

    public boolean isShowEvents() { return showEvents; }
    public void setShowEvents(boolean b) { showEvents = b; repaint(); }

    public boolean isShowThresholds() { return showThresholds; }
    public void setShowThresholds(boolean b) { showThresholds = b; repaint(); }

    public boolean isShowGrowth() { return showGrowth; }
    public void setShowGrowth(boolean b) { showGrowth = b; repaint(); }

    public boolean isShowHistoricMark() { return showHistoricMark; }
    public void setShowHistoricMark(boolean b) { showHistoricMark = b; repaint(); }

    public boolean isShowTooltip() { return showTooltip; }
    public void setShowTooltip(boolean b) { showTooltip = b; repaint(); }

    public boolean isShowLegend() { return showLegend; }
    public void setShowLegend(boolean b) { showLegend = b; repaint(); }

    /**
     * {@code true}: Die Grenze zwischen Messung und Vorhersage ist stets der
     * aktuell dargestellte Zeitpunkt. {@code false}: Es gilt
     * {@link FTidalGaugeModel#getForecastStartMillis()}.
     */
    public boolean isForecastFromNow() { return forecastFromNow; }
    public void setForecastFromNow(boolean b) {
        boolean old = forecastFromNow;
        forecastFromNow = b;
        firePropertyChange("forecastFromNow", old, b);
        repaint();
    }

    // ---- Farben ----

    public Color getWaterColorTop() { return waterColorTop; }
    public void setWaterColorTop(Color c) { if (c != null) { waterColorTop = c; repaint(); } }

    public Color getWaterColorBottom() { return waterColorBottom; }
    public void setWaterColorBottom(Color c) { if (c != null) { waterColorBottom = c; repaint(); } }

    public Color getFoamColor() { return foamColor; }
    public void setFoamColor(Color c) { if (c != null) { foamColor = c; repaint(); } }

    public Color getHouseWallColor() { return houseWallColor; }
    public void setHouseWallColor(Color c) { if (c != null) { houseWallColor = c; repaint(); } }

    public Color getHouseRoofColor() { return houseRoofColor; }
    public void setHouseRoofColor(Color c) { if (c != null) { houseRoofColor = c; repaint(); } }

    public Color getHouseWindowColor() { return houseWindowColor; }
    public void setHouseWindowColor(Color c) { if (c != null) { houseWindowColor = c; repaint(); } }

    public Color getPileColor() { return pileColor; }
    public void setPileColor(Color c) { if (c != null) { pileColor = c; repaint(); } }

    public Color getStaffLightColor() { return staffLightColor; }
    public void setStaffLightColor(Color c) { if (c != null) { staffLightColor = c; repaint(); } }

    public Color getStaffDarkColor() { return staffDarkColor; }
    public void setStaffDarkColor(Color c) { if (c != null) { staffDarkColor = c; repaint(); } }

    public Color getAlgaeColor() { return algaeColor; }
    public void setAlgaeColor(Color c) { if (c != null) { algaeColor = c; repaint(); } }

    public Color getBarnacleColor() { return barnacleColor; }
    public void setBarnacleColor(Color c) { if (c != null) { barnacleColor = c; repaint(); } }

    public Color getCurveColor() { return curveColor; }
    public void setCurveColor(Color c) { if (c != null) { curveColor = c; repaint(); } }

    public Color getForecastColor() { return forecastColor; }
    public void setForecastColor(Color c) { if (c != null) { forecastColor = c; repaint(); } }

    public Color getHighWaterColor() { return highWaterColor; }
    public void setHighWaterColor(Color c) { if (c != null) { highWaterColor = c; repaint(); } }

    public Color getLowWaterColor() { return lowWaterColor; }
    public void setLowWaterColor(Color c) { if (c != null) { lowWaterColor = c; repaint(); } }

    public Color getHistoricColor() { return historicColor; }
    public void setHistoricColor(Color c) { if (c != null) { historicColor = c; repaint(); } }

    public Color getPanelColor() { return panelColor; }
    public void setPanelColor(Color c) { if (c != null) { panelColor = c; repaint(); } }

    /** Aktuell angezeigter Wasserstand in Metern (geglaettet). */
    public double getCurrentLevel() {
        if (!Double.isNaN(waterDisplay)) return waterDisplay;
        return model == null ? 0.0 : model.getLevelAt(now());
    }
}
