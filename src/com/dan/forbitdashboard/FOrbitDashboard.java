package com.dan.forbitdashboard;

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
 * FOrbitDashboard — KPI-Dashboard als Sonnensystem.
 *
 * <h3>Astronomik-Features:</h3>
 * <ul>
 *   <li><b>Keplersche Bewegung</b> — elliptische Bahnen mit variablem Exzentrizitäts-
 *       parameter; 2. Keplersches Gesetz: Flächen-Konstanz (langsamer am Aphel,
 *       schneller am Perihel)</li>
 *   <li><b>Schweif (Trail)</b> — ringförmiges Deque aus Bahnpunkten, mit Länge und
 *       Breite konfigurierbar; Farbe verblasst zum Schweifende</li>
 *   <li><b>Warn/Kritisch-Puls</b> — Planet pulsiert gelb-orange (Warnung) oder
 *       weinrot (kritisch) wenn sein Wert die definierten Grenzen überschreitet</li>
 *   <li><b>Spiral-Rückkehr</b> — per Drag aus der Bahn gestoßener Planet findet
 *       über eine gedämpfte Spiraltrajektorie wieder zur Zielbahn zurück</li>
 *   <li><b>Sternenfeld</b> — parallax-freier zufälliger Hintergrund (einmal gemalt,
 *       gecacht auf BufferedImage)</li>
 * </ul>
 *
 * <h3>Glasoptik:</h3>
 * Planeten im ReagenzglasBar-Stil: Schatten → Farbkern → Glas-Body → Glasrand →
 * Glanzstreifen → Spiegelreflexion → Glow-Ring. Zentrum als massiver Stern
 * mit Corona-Strahlen.
 */
public class FOrbitDashboard extends JPanel {

    // =========================================================
    //  Innere Hilfsklassen
    // =========================================================

    /**
     * Zustand eines umlaufenden Planeten.
     * Keplersche Parameter: Halbachse a, Exzentrizität e, aktuelle true anomaly ν.
     */
    private static final class PlanetState {
        // Keplerbahn
        double a;            // große Halbachse (px)
        double e;            // Exzentrizität 0..0.45
        double nu;           // true anomaly (aktueller Winkel auf Ellipse, rad)
        double omega;        // Argument der Periapsis (Rotationswinkel der Ellipse, rad)
        double angularSpeed; // mittlere Winkelgeschwindigkeit rad/frame

        // Rendern
        double renderX, renderY;   // aktuelle Pixel-Position
        double renderRadius;       // aktueller Planetenradius (animiert)
        double targetRadius;

        // Glow / Puls
        double glowAlpha;          // 0..1, hover-glow
        double pulsePhase;         // Phase des Warn/Krit-Pulses
        boolean hovered;

        // Hover-Popup
        double popupScale;
        boolean popupOpen;

        // Drag-Rückkehr
        boolean dragging;
        double  returnProgress;    // 0 = zurückgekehrt, >0 = im Rückkehr-Modus

        // Trail (Deque von [x,y,alpha])
        final Deque<double[]> trail = new ArrayDeque<>();
    }

    /** Ein Hintergrundstern. */
    private static final class Star {
        float x, y, size, brightness;
        Star(float x, float y, float size, float brightness) {
            this.x = x; this.y = y; this.size = size; this.brightness = brightness;
        }
    }

    // =========================================================
    //  Felder
    // =========================================================

    private FOrbitDashboardModel model;
    private final List<PlanetState>            states    = new ArrayList<>();
    private final List<FOrbitDashboardListener> listeners = new ArrayList<>();
    private final List<Star>                   stars     = new ArrayList<>();

    private final PropertyChangeListener modelListener;
    private final FTheme.ThemeListener   themeListener;
    private final Timer                  animTimer;

    // Physik / Layout
    private int    minPlanetRadius  = 14;
    private int    maxPlanetRadius  = 44;
    private int    centerRadius     = 36;
    private double minOrbitRadius   = 70.0;
    private double orbitSpacing     = 68.0;
    private double baseOrbitSpeed   = 0.0006;
    private double speedMultiplier  = 3.5;
    private double popupSpeed       = 0.18;

    // Visuals
    private Color  backgroundColor  = new Color(0x0A0C14);
    private Color  orbitLineColor   = new Color(0x1A2040);
    private int    orbitLineAlpha   = 60;
    private int    trailLength      = 80;
    private float  trailWidth       = 1.8f;
    private int    glowLayers       = 5;
    private double warnPulseSpeed   = 0.07;
    private double critPulseSpeed   = 0.14;
    private boolean showOrbitLines  = true;
    private boolean showTrail       = true;
    private boolean showLabels      = true;
    private boolean showValues      = true;
    private boolean showStarfield   = true;
    private FOrbitMode orbitMode    = FOrbitMode.KEPLER;

    // Interaction
    private int hoveredIdx = -1;
    private int popupIdx   = -1;
    private int dragIdx    = -1;
    private double dragOffX, dragOffY;
    private int lastMx, lastMy;

    // Theme-Cache
    private Color themePrimary, themeAccent, themeText, themeTextMuted;
    private Color themeGlassRim, themeGlassBody, themeGlassHighlight;

    // Stern-Phase (pulsiert)
    private double centerPulse = 0.0;
    private double coronaAngle = 0.0;

    // Gecachtes Sternenfeld
    private java.awt.image.BufferedImage starfieldCache;
    private int starfieldW = -1, starfieldH = -1;

    private static final Random RNG = new Random(42);

    // =========================================================
    //  Konstruktoren
    // =========================================================

    public FOrbitDashboard() {
        this(new DefaultFOrbitDashboardModel());
    }

    public FOrbitDashboard(FOrbitDashboardModel model) {
        setOpaque(false);
        setPreferredSize(new Dimension(640, 480));

        modelListener = evt -> {
            String p = evt.getPropertyName();
            if ("bodies".equals(p)) {
                rebuildStates();
                repaint();
            } else if ("value".equals(p)) {
                recalcTargetRadii();
                recalcSpeeds();
            }
        };

        themeListener = t -> syncTheme(t);

        animTimer = new Timer(16, e -> tick());
        animTimer.setCoalesce(true);

        setupMouse();
        setModel(model);
    }

    // =========================================================
    //  Model
    // =========================================================

    public void setModel(FOrbitDashboardModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(modelListener);
        this.model = m;
        if (m != null) m.addPropertyChangeListener(modelListener);
        rebuildStates();
    }

    public FOrbitDashboardModel getModel() { return model; }

    private void rebuildStates() {
        states.clear();
        popupIdx = hoveredIdx = dragIdx = -1;
        if (model == null) return;

        int n = model.getBodyCount();
        for (int i = 0; i < n; i++) {
            FOrbitBody body = model.getBody(i);
            PlanetState st  = new PlanetState();

            st.a   = computeOrbitRadius(i, body);
            st.e   = computeEccentricity(body);
            st.nu  = 2 * Math.PI * i / Math.max(1, n); // gleichmäßig verteilt starten
            st.omega = RNG.nextDouble() * 2 * Math.PI;  // zufällige Ellipsen-Rotation
            st.angularSpeed = computeAngularSpeed(body);
            st.targetRadius = computePlanetRadius(body);
            st.renderRadius = st.targetRadius;
            // Startposition
            double[] pos = keplerPosition(st);
            int cx = getWidth() / 2, cy = getHeight() / 2;
            st.renderX = cx + pos[0];
            st.renderY = cy + pos[1];
            states.add(st);
        }
        animTimer.start();
    }

    private void recalcTargetRadii() {
        if (model == null) return;
        for (int i = 0; i < states.size() && i < model.getBodyCount(); i++) {
            states.get(i).targetRadius = computePlanetRadius(model.getBody(i));
        }
    }

    private void recalcSpeeds() {
        if (model == null) return;
        for (int i = 0; i < states.size() && i < model.getBodyCount(); i++) {
            states.get(i).angularSpeed = computeAngularSpeed(model.getBody(i));
            states.get(i).e = computeEccentricity(model.getBody(i));
        }
    }

    // =========================================================
    //  Kepler-Mathematik
    // =========================================================

    /**
     * Große Halbachse des Planeten.
     * Priorität: FOrbitBody.orbitRadius > automatisch aus Index.
     */
    private double computeOrbitRadius(int idx, FOrbitBody body) {
        if (body.getOrbitRadius() > 0) return body.getOrbitRadius();
        switch (orbitMode) {
            case CIRCULAR:
            case KEPLER:
                return minOrbitRadius + idx * orbitSpacing;
            case SPIRAL:
                // Archimedische Spirale: r = minR + idx * spacing / (2π) * angle
                // Vereinfacht: aufsteigende Radien mit Winkelmischung
                return minOrbitRadius + idx * orbitSpacing * 0.70;
            default:
                return minOrbitRadius + idx * orbitSpacing;
        }
    }

    /**
     * Exzentrizität aus Geschwindigkeitsfeld des Planeten (0 = Kreis, 0.45 = stark elliptisch).
     * velocity > 0 = mehr Exzentrizität; kritische Planeten bekommen maximale Ellipsen.
     */
    private double computeEccentricity(FOrbitBody body) {
        if (orbitMode == FOrbitMode.CIRCULAR) return 0.0;
        double maxV = model.getMaxAbsVelocity();
        double vt   = maxV <= 0 ? 0 : Math.abs(body.getVelocity()) / maxV;
        double base = 0.10 + vt * 0.30;
        if (body.isCritical()) base = Math.min(0.45, base + 0.12);
        return base;
    }

    /**
     * Winkelgeschwindigkeit des Planeten.
     * Basiert auf baseOrbitSpeed + velocity-Anteil.
     * Schnellere Änderungsrate → schnellere Umlaufbahn.
     */
    private double computeAngularSpeed(FOrbitBody body) {
        double maxV = model.getMaxAbsVelocity();
        double vNorm = maxV <= 0 ? 0.5 : (Math.abs(body.getVelocity()) / maxV);
        // Minimum-Geschwindigkeit + Velocity-Einfluss; negativer velocity = rückwärts
        double sign  = body.getVelocity() < 0 ? -1.0 : 1.0;
        double speed = baseOrbitSpeed * (1.0 + vNorm * speedMultiplier);
        return sign * speed;
    }

    /**
     * Planetenradius aus normiertem Wert (Fläche proportional zum Wert → sqrt).
     */
    private double computePlanetRadius(FOrbitBody body) {
        double maxVal = model.getMaxValue();
        double t = maxVal <= 0 ? 1.0 : Math.abs(body.getValue()) / maxVal;
        t = Math.max(0.0, Math.min(1.0, t));
        return minPlanetRadius + Math.sqrt(t) * (maxPlanetRadius - minPlanetRadius);
    }

    /**
     * Keplersche Position in Ellipsen-Koordinaten (x, y relativ zum Zentrum).
     *
     * Kepler-Ellipse mit großer Halbachse a, Exzentrizität e, true anomaly ν:
     *   r = a * (1 - e²) / (1 + e * cos(ν))
     *   x = r * cos(ν + ω)
     *   y = r * sin(ν + ω)
     *
     * Der Fokus (Zentrum/Stern) liegt an einem Brennpunkt der Ellipse.
     * Korrektur: Verschiebung des Mittelpunkts um a*e in Richtung Periapsis.
     */
    private double[] keplerPosition(PlanetState st) {
        double a   = st.a;
        double e   = st.e;
        double nu  = st.nu;
        double om  = st.omega;
        // Abstand vom Fokus
        double r   = a * (1.0 - e * e) / (1.0 + e * Math.cos(nu));
        double x   = r * Math.cos(nu + om);
        double y   = r * Math.sin(nu + om);
        return new double[]{x, y};
    }

    /**
     * Fortschreiten der true anomaly mit 2. Keplerschem Gesetz (Flächenkonstanz).
     * Nahe dem Perihel (nu≈0) schneller, nahe dem Aphel (nu≈π) langsamer.
     *
     *   dν/dt ∝ h / r²   wobei h = sqrt(a * (1-e²)) * baseSpeed
     *
     * Vereinfacht: dν = baseSpeed * (1 + e*cos(ν))² / (1-e²)^(3/2)
     */
    private double keplerDeltaNu(PlanetState st) {
        double e   = st.e;
        double nu  = st.nu;
        double denom = Math.pow(1.0 - e * e, 1.5);
        double numer = Math.pow(1.0 + e * Math.cos(nu), 2.0);
        return st.angularSpeed * numer / denom;
    }

    // =========================================================
    //  Animations-Tick
    // =========================================================

    private void tick() {
        if (model == null || states.isEmpty()) return;
        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        // Stern-Puls + Corona-Rotation
        centerPulse += 0.045;
        coronaAngle += 0.004;

        for (int i = 0; i < states.size(); i++) {
            PlanetState st = states.get(i);

            // 1) Winkel-Fortschritt (Kepler oder Circular/Spiral)
            if (!st.dragging) {
                if (orbitMode == FOrbitMode.KEPLER) {
                    st.nu += keplerDeltaNu(st);
                } else {
                    st.nu += st.angularSpeed;
                }
                // Radius zur Zielbahn zurückdriften (nach Drag)
                if (st.returnProgress > 0) {
                    st.a = lerp(st.a, computeOrbitRadius(i, model.getBody(i)), 0.015);
                    st.returnProgress = Math.max(0, st.returnProgress - 0.015);
                }
            }

            // 2) Position berechnen
            if (!st.dragging) {
                double[] pos = keplerPosition(st);
                st.renderX = cx + pos[0];
                st.renderY = cy + pos[1];
            }

            // 3) Trail
            if (showTrail) {
                st.trail.addFirst(new double[]{st.renderX, st.renderY, 1.0});
                while (st.trail.size() > trailLength) st.trail.removeLast();
                // Trail-Alpha abklingen lassen
                double decay = 1.0 / trailLength;
                int k = 0;
                for (double[] p : st.trail) {
                    p[2] = 1.0 - k * decay;
                    k++;
                }
            }

            // 4) Radius-Animation
            st.renderRadius += (st.targetRadius - st.renderRadius) * 0.12;

            // 5) Glow-Alpha
            double glowTarget = st.hovered ? 1.0 : 0.0;
            st.glowAlpha += (glowTarget - st.glowAlpha) * 0.18;

            // 6) Warn/Krit-Puls
            FOrbitBody body = model.getBody(i);
            if (body.isCritical()) {
                st.pulsePhase += critPulseSpeed;
            } else if (body.isWarning()) {
                st.pulsePhase += warnPulseSpeed;
            } else {
                // Langsam zur Null-Phase zurück
                st.pulsePhase += 0.02;
            }

            // 7) Popup-Scale
            if (st.popupOpen) {
                st.popupScale += (1.0 - st.popupScale) * popupSpeed;
                if (st.popupScale > 0.995) st.popupScale = 1.0;
            } else {
                st.popupScale += (0.0 - st.popupScale) * (popupSpeed * 1.6);
                if (st.popupScale < 0.004) st.popupScale = 0.0;
            }
        }

        repaint();
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    // =========================================================
    //  Maus
    // =========================================================

    private void setupMouse() {
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                lastMx = e.getX(); lastMy = e.getY();
                updateHover(e.getX(), e.getY());
            }
            @Override public void mouseDragged(MouseEvent e) {
                lastMx = e.getX(); lastMy = e.getY();
                if (dragIdx >= 0) {
                    PlanetState st = states.get(dragIdx);
                    st.renderX = e.getX() - dragOffX;
                    st.renderY = e.getY() - dragOffY;
                    // Halbachse aus Abstand vom Zentrum approximieren
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    double dx = st.renderX - cx;
                    double dy = st.renderY - cy;
                    st.a = Math.sqrt(dx*dx + dy*dy);
                    st.a = Math.max(minOrbitRadius * 0.4, st.a);
                    st.nu = Math.atan2(dy, dx) - st.omega;
                }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int hit = hitTest(e.getX(), e.getY());
                if (hit >= 0) {
                    PlanetState st = states.get(hit);
                    dragIdx  = hit;
                    dragOffX = e.getX() - st.renderX;
                    dragOffY = e.getY() - st.renderY;
                    st.dragging = true;
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (dragIdx >= 0) {
                    states.get(dragIdx).dragging = false;
                    states.get(dragIdx).returnProgress = 1.0; // Rückkehr-Modus starten
                    dragIdx = -1;
                }
            }
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) {
                    int hit = hitTest(e.getX(), e.getY());
                    if (hit >= 0) togglePopup(hit);
                    else closePopup();
                }
            }
            @Override public void mouseExited(MouseEvent e) { setHovered(-1); }
        });
    }

    private void updateHover(int mx, int my) { setHovered(hitTest(mx, my)); }

    private void setHovered(int idx) {
        if (idx == hoveredIdx) return;
        if (hoveredIdx >= 0 && hoveredIdx < states.size())
            states.get(hoveredIdx).hovered = false;
        hoveredIdx = idx;
        if (idx >= 0 && idx < states.size())
            states.get(idx).hovered = true;
        setCursor(idx >= 0 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                           : Cursor.getDefaultCursor());
        if (model != null) {
            FOrbitBody body = (idx >= 0 && idx < model.getBodyCount()) ? model.getBody(idx) : null;
            for (FOrbitDashboardListener l : listeners) l.bodyHovered(body, idx);
        }
    }

    private int hitTest(int mx, int my) {
        for (int i = states.size() - 1; i >= 0; i--) {
            PlanetState st = states.get(i);
            double dx = mx - st.renderX;
            double dy = my - st.renderY;
            if (dx*dx + dy*dy <= st.renderRadius * st.renderRadius) return i;
        }
        // Zentrum
        int cx = getWidth() / 2, cy = getHeight() / 2;
        double dx = mx - cx, dy = my - cy;
        return (dx*dx + dy*dy <= centerRadius * centerRadius) ? -2 : -1;
    }

    private void togglePopup(int idx) {
        if (popupIdx == idx) { closePopup(); return; }
        if (popupIdx >= 0 && popupIdx < states.size())
            states.get(popupIdx).popupOpen = false;
        popupIdx = idx;
        if (idx >= 0 && idx < states.size()) {
            states.get(idx).popupOpen = true;
            if (model != null && idx < model.getBodyCount()) {
                FOrbitBody b = model.getBody(idx);
                for (FOrbitDashboardListener l : listeners) l.bodyClicked(b, idx);
            }
        }
    }

    private void closePopup() {
        if (popupIdx >= 0 && popupIdx < states.size())
            states.get(popupIdx).popupOpen = false;
        popupIdx = -1;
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

            int w = getWidth(), h = getHeight();
            int cx = w / 2, cy = h / 2;

            // Hintergrund
            g2.setColor(backgroundColor);
            g2.fillRect(0, 0, w, h);

            // Sternenfeld
            if (showStarfield) paintStarfield(g2, w, h);

            if (model == null || states.isEmpty()) {
                paintCenter(g2, cx, cy);
                return;
            }

            // Orbit-Ellipsen
            if (showOrbitLines) paintOrbitLines(g2, cx, cy);

            // Trails
            if (showTrail) paintTrails(g2);

            // Planeten (ohne Popup-Planet)
            for (int i = 0; i < states.size(); i++) {
                if (i != popupIdx) paintPlanet(g2, i, cx, cy);
            }

            // Zentralstern
            paintCenter(g2, cx, cy);

            // Popup-Planet oben
            if (popupIdx >= 0 && popupIdx < states.size()) {
                paintPlanet(g2, popupIdx, cx, cy);
                if (states.get(popupIdx).popupScale > 0.01)
                    paintPopup(g2, popupIdx);
            }

        } finally {
            g2.dispose();
        }
    }

    // ---- Sternenfeld -------------------------------------------------------

    private void paintStarfield(Graphics2D g2, int w, int h) {
        if (starfieldCache == null || starfieldW != w || starfieldH != h) {
            buildStarfield(w, h);
        }
        g2.drawImage(starfieldCache, 0, 0, null);
    }

    private void buildStarfield(int w, int h) {
        starfieldW = w; starfieldH = h;
        starfieldCache = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = starfieldCache.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        stars.clear();
        int n = (int)(w * h / 2000.0);
        n = Math.max(60, Math.min(300, n));
        Random rng = new Random(7331);
        for (int i = 0; i < n; i++) {
            float sx = rng.nextFloat() * w;
            float sy = rng.nextFloat() * h;
            float sz = 0.5f + rng.nextFloat() * 1.5f;
            float br = 0.3f + rng.nextFloat() * 0.7f;
            stars.add(new Star(sx, sy, sz, br));
            int a = (int)(br * 200);
            sg.setColor(new Color(255, 255, 255, a));
            sg.fillOval((int)sx, (int)sy, (int)sz, (int)sz);
        }
        sg.dispose();
    }

    // ---- Orbit-Linien ------------------------------------------------------

    private void paintOrbitLines(Graphics2D g2, int cx, int cy) {
        g2.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            1f, new float[]{4f, 6f}, 0f));

        for (int i = 0; i < states.size(); i++) {
            PlanetState st = states.get(i);
            if (model == null || i >= model.getBodyCount()) continue;

            Color lineCol = FColors.withAlpha(orbitLineColor, orbitLineAlpha);

            if (orbitMode == FOrbitMode.KEPLER && st.e > 0.01) {
                // Echte Ellipse malen
                paintEllipseOrbit(g2, st, cx, cy, lineCol);
            } else {
                // Kreis
                int r = (int)st.a;
                g2.setColor(lineCol);
                g2.drawOval(cx - r, cy - r, r * 2, r * 2);
            }
        }
    }

    /**
     * Malt die Kepler-Ellipse exakt (nicht als Kreis approximiert).
     * Ellipse: Mittelpunkt versetzt um c = a*e von den Brennpunkten.
     */
    private void paintEllipseOrbit(Graphics2D g2, PlanetState st, int cx, int cy, Color col) {
        double a  = st.a;
        double e  = st.e;
        double b  = a * Math.sqrt(1.0 - e * e); // kleine Halbachse
        double c  = a * e;                        // Abstand Mittelpunkt → Brennpunkt

        // Mittelpunkt der Ellipse: Brennpunkt - c in Richtung Periapsis
        double ellCx = cx - c * Math.cos(st.omega);
        double ellCy = cy - c * Math.sin(st.omega);

        // Ellipse mit Rotation malen (AffineTransform)
        AffineTransform saved = g2.getTransform();
        g2.translate(ellCx, ellCy);
        g2.rotate(st.omega);
        g2.setColor(col);
        g2.draw(new Ellipse2D.Double(-a, -b, 2*a, 2*b));
        g2.setTransform(saved);
    }

    // ---- Trails ------------------------------------------------------------

    private void paintTrails(Graphics2D g2) {
        for (int i = 0; i < states.size(); i++) {
            PlanetState st = states.get(i);
            if (st.trail.size() < 2) continue;
            FOrbitBody body = (model != null && i < model.getBodyCount()) ? model.getBody(i) : null;
            Color col = body != null && body.getColor() != null ? body.getColor()
                                                                 : categoryColor(i);
            double[] prev = null;
            for (double[] p : st.trail) {
                if (prev != null) {
                    float alpha = (float) p[2];
                    int a = (int)(alpha * 180);
                    if (a <= 0) continue;
                    g2.setColor(FColors.withAlpha(col, a));
                    float w = (float)(trailWidth * alpha);
                    g2.setStroke(new BasicStroke(Math.max(0.3f, w), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine((int)prev[0], (int)prev[1], (int)p[0], (int)p[1]);
                }
                prev = p;
            }
        }
    }

    // ---- Planet ------------------------------------------------------------

    private void paintPlanet(Graphics2D g2, int idx, int cx, int cy) {
        if (idx >= states.size() || model == null || idx >= model.getBodyCount()) return;
        PlanetState st   = states.get(idx);
        FOrbitBody  body = model.getBody(idx);

        double r   = st.renderRadius;
        int    ix  = (int)(st.renderX - r);
        int    iy  = (int)(st.renderY - r);
        int    id  = (int)(r * 2);

        Color col    = body.getColor() != null ? body.getColor() : categoryColor(idx);
        Color colTop = FColors.lighten(col, 0.25f);
        Color colBot = FColors.darken(col, 0.38f);

        // Warn/Krit-Farbe überblenden
        if (body.isCritical()) {
            double pulse = (Math.sin(st.pulsePhase) * 0.5 + 0.5);
            col    = FColors.blend(col, new Color(0xFF2020), (float)(pulse * 0.7));
            colTop = FColors.lighten(col, 0.2f);
            colBot = FColors.darken(col, 0.3f);
        } else if (body.isWarning()) {
            double pulse = (Math.sin(st.pulsePhase) * 0.5 + 0.5);
            col    = FColors.blend(col, new Color(0xFF9900), (float)(pulse * 0.55));
            colTop = FColors.lighten(col, 0.2f);
            colBot = FColors.darken(col, 0.3f);
        }

        // 1) Schatten
        for (int k = 1; k <= 4; k++) {
            g2.setColor(new Color(0, 0, 0, 10 + k * 12));
            g2.fillOval(ix + k, iy + k, id, id);
        }

        // 2) Füllung
        GradientPaint fill = new GradientPaint(ix, iy, colTop, ix+id, iy+id, colBot);
        g2.setPaint(fill);
        g2.fillOval(ix, iy, id, id);

        // 3) Glas-Body
        g2.setColor(FColors.withAlpha(themeGlassBody, 32));
        g2.fillOval(ix, iy, id, id);

        // 4) Glasrand
        g2.setColor(FColors.withAlpha(themeGlassRim, 150));
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawOval(ix, iy, id, id);

        // 5) Glanzstreifen (oben links, geclippt)
        Shape savedClip = g2.getClip();
        g2.clip(new Ellipse2D.Double(ix, iy, id, id));
        int gw = (int)(r * 0.52), gh = (int)(r * 0.48);
        GradientPaint shine = new GradientPaint(
            (float)(st.renderX - r*0.4), (float)(st.renderY - r*0.4),
            FColors.withAlpha(themeGlassHighlight, 105),
            (float)(st.renderX - r*0.4 + gw), (float)(st.renderY - r*0.4 + gh),
            new Color(255,255,255,0));
        g2.setPaint(shine);
        g2.fillOval((int)(st.renderX - r*0.42), (int)(st.renderY - r*0.48), gw, gh);
        // Spiegelreflexion
        g2.setColor(new Color(255,255,255,50));
        int sr = Math.max(2, (int)(r * 0.18));
        g2.fillOval((int)(st.renderX - r*0.48) - sr/2, (int)(st.renderY - r*0.52), sr, sr/2);
        g2.setClip(savedClip);

        // 6) Glow-Ring (hover oder warn/krit)
        if (st.glowAlpha > 0.01 || body.isWarning() || body.isCritical()) {
            paintPlanetGlow(g2, st, body, r);
        }

        // 7) Text auf Planet
        if (showLabels && r > 12) {
            paintPlanetLabel(g2, body, st, r);
        }
    }

    private void paintPlanetGlow(Graphics2D g2, PlanetState st, FOrbitBody body, double r) {
        Color glowCol;
        double alpha;
        if (body.isCritical()) {
            double pulse = Math.sin(st.pulsePhase) * 0.5 + 0.5;
            glowCol = new Color(0xFF2020);
            alpha   = 0.35 + pulse * 0.55;
        } else if (body.isWarning()) {
            double pulse = Math.sin(st.pulsePhase) * 0.5 + 0.5;
            glowCol = new Color(0xFF9900);
            alpha   = 0.25 + pulse * 0.45;
        } else {
            glowCol = themeGlassRim;
            alpha   = st.glowAlpha * 0.55;
        }

        for (int k = 1; k <= glowLayers; k++) {
            int ga = (int)(alpha * 80 * (1.0 - (double)k / (glowLayers + 1)));
            if (ga <= 0) continue;
            float extra = k * 2.5f;
            g2.setColor(FColors.withAlpha(glowCol, ga));
            g2.setStroke(new BasicStroke(extra, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int gr = (int)(r + extra * 0.7);
            g2.drawOval((int)(st.renderX - gr), (int)(st.renderY - gr), gr*2, gr*2);
        }
    }

    private void paintPlanetLabel(Graphics2D g2, FOrbitBody body, PlanetState st, double r) {
        float fontSize = Math.max(8f, (float)(r * 0.30));
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(Font.BOLD, fontSize);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();

        String name = body.getLabel();
        int nw = fm.stringWidth(name);
        int nx = (int)(st.renderX - nw / 2.0);
        int ny = (int)(st.renderY + fm.getAscent() / 2.0);

        // Schatten
        g2.setColor(new Color(0,0,0,130));
        g2.drawString(name, nx+1, ny+1);
        g2.setColor(new Color(255,255,255,210));
        g2.drawString(name, nx, ny);

        if (showValues && r > 26) {
            String valStr = formatVal(body.getValue()) + (body.getUnit() != null ? body.getUnit() : "");
            float vSize = Math.max(7f, fontSize * 0.72f);
            g2.setFont(f.deriveFont(vSize));
            FontMetrics vfm = g2.getFontMetrics();
            int vw = vfm.stringWidth(valStr);
            g2.setColor(new Color(255,255,255,155));
            g2.drawString(valStr, (int)(st.renderX - vw/2.0), ny + fm.getHeight() * 3/4);
        }
    }

    // ---- Zentralstern ------------------------------------------------------

    private void paintCenter(Graphics2D g2, int cx, int cy) {
        // Corona-Strahlen
        int rays = 12;
        double pulse = Math.sin(centerPulse) * 0.5 + 0.5;
        for (int k = 0; k < rays; k++) {
            double angle = coronaAngle + k * 2 * Math.PI / rays;
            int innerR = centerRadius + 4;
            int outerR = (int)(centerRadius + 12 + pulse * 8);
            float strokeW = 1.2f + (float)(pulse * 0.8f);
            g2.setColor(FColors.withAlpha(themePrimary, (int)(40 + pulse * 60)));
            g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(
                (int)(cx + innerR * Math.cos(angle)), (int)(cy + innerR * Math.sin(angle)),
                (int)(cx + outerR * Math.cos(angle)), (int)(cy + outerR * Math.sin(angle))
            );
        }

        // Glow-Ringe
        for (int k = glowLayers; k >= 1; k--) {
            int ga = (int)(20 + pulse * 40) / k;
            int gr = centerRadius + k * 4;
            g2.setColor(FColors.withAlpha(themePrimary, ga));
            g2.setStroke(new BasicStroke(k * 2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval(cx - gr, cy - gr, gr*2, gr*2);
        }

        // Kern-Gradient
        GradientPaint starFill = new GradientPaint(
            cx - centerRadius, cy - centerRadius,
            FColors.lighten(themePrimary, 0.40f),
            cx + centerRadius, cy + centerRadius,
            FColors.darken(themeAccent, 0.20f));
        g2.setPaint(starFill);
        g2.fillOval(cx - centerRadius, cy - centerRadius, centerRadius*2, centerRadius*2);

        // Glas-Body + Rand
        g2.setColor(FColors.withAlpha(themeGlassBody, 40));
        g2.fillOval(cx - centerRadius, cy - centerRadius, centerRadius*2, centerRadius*2);
        g2.setColor(FColors.withAlpha(themeGlassRim, 170));
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawOval(cx - centerRadius, cy - centerRadius, centerRadius*2, centerRadius*2);

        // Glanz
        Shape clip = g2.getClip();
        g2.clip(new Ellipse2D.Float(cx - centerRadius, cy - centerRadius, centerRadius*2, centerRadius*2));
        GradientPaint shineP = new GradientPaint(
            cx - centerRadius*0.4f, cy - centerRadius*0.5f, FColors.withAlpha(themeGlassHighlight, 120),
            cx, cy, new Color(255,255,255,0));
        g2.setPaint(shineP);
        g2.fillOval((int)(cx - centerRadius*0.45), (int)(cy - centerRadius*0.55),
                    (int)(centerRadius*0.7), (int)(centerRadius*0.55));
        g2.setClip(clip);

        // Label im Zentrum
        if (model != null) paintCenterLabel(g2, cx, cy);
    }

    private void paintCenterLabel(Graphics2D g2, int cx, int cy) {
        FTheme t = FTheme.getInstance();

        // Name
        g2.setFont(t.getFont(FFontRole.CAPTION).deriveFont(Font.BOLD, Math.max(9f, centerRadius * 0.32f)));
        FontMetrics fm = g2.getFontMetrics();
        String name = model.getCenterLabel();
        int nw = fm.stringWidth(name);
        g2.setColor(new Color(0,0,0,110));
        g2.drawString(name, cx - nw/2 + 1, cy - fm.getAscent()/4 + 1);
        g2.setColor(new Color(255,255,255,220));
        g2.drawString(name, cx - nw/2, cy - fm.getAscent()/4);

        // Wert
        if (model.getCenterValue() != 0 || !model.getCenterUnit().isEmpty()) {
            String val = formatVal(model.getCenterValue()) + model.getCenterUnit();
            g2.setFont(t.getFont(FFontRole.CAPTION).deriveFont(Math.max(8f, centerRadius * 0.24f)));
            FontMetrics vfm = g2.getFontMetrics();
            int vw = vfm.stringWidth(val);
            g2.setColor(new Color(255,255,255,160));
            g2.drawString(val, cx - vw/2, cy + fm.getAscent() * 3/4);
        }
    }

    // ---- Detail-Popup ------------------------------------------------------

    private void paintPopup(Graphics2D g2, int idx) {
        if (model == null || idx >= model.getBodyCount()) return;
        PlanetState st   = states.get(idx);
        FOrbitBody  body = model.getBody(idx);
        double sc = st.popupScale;

        int cardW = 190, cardH = 120;
        int cardX = (int)(st.renderX + st.renderRadius + 12);
        int cardY = (int)(st.renderY - cardH / 2.0);
        // Rand-Clamp
        if (cardX + cardW > getWidth() - 8) cardX = (int)(st.renderX - st.renderRadius - cardW - 12);
        cardY = Math.max(8, Math.min(getHeight() - cardH - 8, cardY));

        // Scale-Transform
        AffineTransform saved = g2.getTransform();
        g2.translate(st.renderX, st.renderY);
        g2.scale(sc, sc);
        g2.translate(-st.renderX, -st.renderY);

        int fa = (int)(sc * 255);

        // Schatten
        g2.setColor(new Color(0,0,0, Math.min(255, (int)(60*sc))));
        g2.fillRoundRect(cardX+3, cardY+4, cardW, cardH, 14, 14);

        // Karte
        g2.setColor(FColors.withAlpha(backgroundColor, Math.min(255,(int)(225*sc))));
        g2.fillRoundRect(cardX, cardY, cardW, cardH, 14, 14);

        // Glasrand
        g2.setColor(FColors.withAlpha(themeGlassRim, (int)(140*sc)));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(cardX, cardY, cardW, cardH, 14, 14);

        // Farb-Streifen
        Color barCol = body.getColor() != null ? body.getColor() : categoryColor(idx);
        g2.setColor(FColors.withAlpha(barCol, (int)(200*sc)));
        g2.fillRoundRect(cardX, cardY, 5, cardH, 4, 4);

        // Glanz
        GradientPaint shineP = new GradientPaint(cardX, cardY,
            FColors.withAlpha(themeGlassHighlight, (int)(50*sc)),
            cardX, cardY + cardH/3, new Color(255,255,255,0));
        g2.setPaint(shineP);
        g2.fillRoundRect(cardX, cardY, cardW, cardH/3, 14, 14);

        // Text
        FTheme theme = FTheme.getInstance();
        int tx = cardX + 14, ty = cardY + 22;
        g2.setFont(theme.getFont(FFontRole.BUTTON));
        g2.setColor(FColors.withAlpha(themeText, (int)(230*sc)));
        g2.drawString(body.getLabel(), tx, ty);

        if (body.getDetail() != null && !body.getDetail().isEmpty() && false) {
            g2.setFont(theme.getFont(FFontRole.CAPTION));
            g2.setColor(FColors.withAlpha(themeTextMuted, (int)(170*sc)));
            // category removed
            ty += 15;
        }

        // Wert groß
        g2.setFont(theme.getFont(FFontRole.TITLE));
        g2.setColor(FColors.withAlpha(barCol, (int)(220*sc)));
        String valStr = formatVal(body.getValue()) + (body.getUnit() != null ? body.getUnit() : "");
        g2.drawString(valStr, tx, ty + 28);

        // Geschwindigkeit / Änderungsrate
        if (body.getVelocity() != 0) {
            g2.setFont(theme.getFont(FFontRole.CAPTION));
            String sign = body.getVelocity() > 0 ? "▲ +" : "▼ ";
            g2.setColor(FColors.withAlpha(body.getVelocity() > 0
                ? new Color(0x06D6A0) : new Color(0xFF6B6B), (int)(190*sc)));
            g2.drawString(sign + formatVal(body.getVelocity()), tx, ty + 46);
        }

        // Trennlinie
        g2.setColor(FColors.withAlpha(themeGlassRim, (int)(70*sc)));
        g2.setStroke(new BasicStroke(0.8f));
        g2.drawLine(tx, ty+54, cardX+cardW-14, ty+54);

        // Detail
        if (body.getDetail() != null && !body.getDetail().isEmpty()) {
            g2.setFont(theme.getFont(FFontRole.CAPTION));
            g2.setColor(FColors.withAlpha(themeTextMuted, (int)(155*sc)));
            drawWrapped(g2, body.getDetail(), tx, ty+68, cardW-20, 2);
        }

        g2.setTransform(saved);
    }

    private void drawWrapped(Graphics2D g2, String text, int x, int y, int maxW, int maxLines) {
        FontMetrics fm = g2.getFontMetrics();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int ly = y, linesDrawn = 0;
        for (String w : words) {
            String test = line.length() == 0 ? w : line + " " + w;
            if (fm.stringWidth(test) > maxW && line.length() > 0) {
                g2.drawString(line.toString(), x, ly);
                ly += fm.getHeight();
                line = new StringBuilder(w);
                if (++linesDrawn >= maxLines) return;
            } else { line = new StringBuilder(test); }
        }
        if (line.length() > 0 && linesDrawn < maxLines) g2.drawString(line.toString(), x, ly);
    }

    // =========================================================
    //  Farb-Hilfen
    // =========================================================

    private static final Color[] PALETTE = {
        new Color(0x00B5AD), new Color(0xFF6B6B), new Color(0xFFD166),
        new Color(0x06D6A0), new Color(0x9B59B6), new Color(0xE67E22),
        new Color(0x3498DB), new Color(0xE91E63), new Color(0x2ECC71),
        new Color(0xF39C12),
    };

    private Color categoryColor(int idx) { return PALETTE[idx % PALETTE.length]; }

    private String formatVal(double v) {
        if (Math.abs(v) >= 1_000_000) return String.format("%.1fM", v / 1_000_000.0);
        if (Math.abs(v) >= 1_000)     return String.format("%.1fk", v / 1_000.0);
        if (v == Math.floor(v) && !Double.isInfinite(v)) return String.valueOf((long)v);
        return String.format("%.1f", v);
    }

    // =========================================================
    //  Theme
    // =========================================================

    private void syncTheme(FTheme t) {
        backgroundColor    = t.getBackground();
        themePrimary       = t.getPrimary();
        themeAccent        = t.getAccent();
        themeText          = t.getText();
        themeTextMuted     = t.getTextMuted();
        themeGlassRim      = t.getGlassRim();
        themeGlassBody     = t.getGlassBody();
        themeGlassHighlight= t.getGlassHighlight();
        starfieldCache     = null; // Neu bauen bei nächstem Paint
        repaint();
    }

    @Override public void addNotify() {
        super.addNotify();
        FTheme theme = FTheme.getInstance();
        theme.addThemeListener(themeListener);
        syncTheme(theme);
        animTimer.start();
    }

    @Override public void removeNotify() {
        super.removeNotify();
        FTheme.getInstance().removeThemeListener(themeListener);
        animTimer.stop();
    }

    /** Für Headless-Tests: Theme-Farben manuell laden. */
    public void syncThemeForTest() { syncTheme(FTheme.getInstance()); }

    /** Lässt den Timer N Ticks laufen (für Headless-Tests). */
    public void advanceForTest(int n) { for (int i = 0; i < n; i++) tick(); }

    /** Simuliert einen Klick auf Planet {@code idx}. */
    public void simulateClickForTest(int idx) { togglePopup(idx); }

    // =========================================================
    //  Listener
    // =========================================================

    public void addOrbitDashboardListener(FOrbitDashboardListener l) { if (l!=null) listeners.add(l); }
    public void removeOrbitDashboardListener(FOrbitDashboardListener l) { listeners.remove(l); }

    // =========================================================
    //  JavaBean-Properties
    // =========================================================

    public Color  getBackgroundColor()             { return backgroundColor; }
    public void   setBackgroundColor(Color c)      { backgroundColor=c; starfieldCache=null; repaint(); }

    public Color  getOrbitLineColor()              { return orbitLineColor; }
    public void   setOrbitLineColor(Color c)       { orbitLineColor=c; repaint(); }

    public int    getOrbitLineAlpha()              { return orbitLineAlpha; }
    public void   setOrbitLineAlpha(int a)         { orbitLineAlpha=a; repaint(); }

    public int    getMinPlanetRadius()             { return minPlanetRadius; }
    public void   setMinPlanetRadius(int r)        { minPlanetRadius=Math.max(6,r); recalcTargetRadii(); }

    public int    getMaxPlanetRadius()             { return maxPlanetRadius; }
    public void   setMaxPlanetRadius(int r)        { maxPlanetRadius=Math.max(minPlanetRadius+1,r); recalcTargetRadii(); }

    public int    getCenterRadius()                { return centerRadius; }
    public void   setCenterRadius(int r)           { centerRadius=Math.max(10,r); repaint(); }

    public double getMinOrbitRadius()              { return minOrbitRadius; }
    public void   setMinOrbitRadius(double r)      { minOrbitRadius=r; rebuildStates(); }

    public double getOrbitSpacing()                { return orbitSpacing; }
    public void   setOrbitSpacing(double s)        { orbitSpacing=s; rebuildStates(); }

    public double getBaseOrbitSpeed()              { return baseOrbitSpeed; }
    public void   setBaseOrbitSpeed(double s)      { baseOrbitSpeed=s; recalcSpeeds(); }

    public double getSpeedMultiplier()             { return speedMultiplier; }
    public void   setSpeedMultiplier(double m)     { speedMultiplier=m; recalcSpeeds(); }

    public int    getTrailLength()                 { return trailLength; }
    public void   setTrailLength(int l)            { trailLength=Math.max(0,l); }

    public float  getTrailWidth()                  { return trailWidth; }
    public void   setTrailWidth(float w)           { trailWidth=w; repaint(); }

    public int    getGlowLayers()                  { return glowLayers; }
    public void   setGlowLayers(int n)             { glowLayers=Math.max(1,n); repaint(); }

    public double getWarnPulseSpeed()              { return warnPulseSpeed; }
    public void   setWarnPulseSpeed(double s)      { warnPulseSpeed=s; }

    public double getCritPulseSpeed()              { return critPulseSpeed; }
    public void   setCritPulseSpeed(double s)      { critPulseSpeed=s; }

    public boolean isShowOrbitLines()              { return showOrbitLines; }
    public void    setShowOrbitLines(boolean b)    { showOrbitLines=b; repaint(); }

    public boolean isShowTrail()                   { return showTrail; }
    public void    setShowTrail(boolean b)         { showTrail=b; repaint(); }

    public boolean isShowLabels()                  { return showLabels; }
    public void    setShowLabels(boolean b)        { showLabels=b; repaint(); }

    public boolean isShowValues()                  { return showValues; }
    public void    setShowValues(boolean b)        { showValues=b; repaint(); }

    public boolean isShowStarfield()               { return showStarfield; }
    public void    setShowStarfield(boolean b)     { showStarfield=b; repaint(); }

    public FOrbitMode getOrbitMode()               { return orbitMode; }
    public void       setOrbitMode(FOrbitMode m)   { orbitMode=m; rebuildStates(); }
}
