package com.dan.forbitselect;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Raffinierte Alternative zur {@code JComboBox} im F-Stil: die Auswahl liegt als
 * Elektronen auf konzentrischen Bahnen um einen Kern.
 *
 * <p>Geschlossen sieht die Komponente aus wie ein schlankes Glasfeld mit dem
 * gewählten Wert und einem langsam rotierenden Mini-Atom als Indikator. Beim
 * Öffnen expandieren die Schalen mit Überschwingen über das Fenster (als Overlay
 * in der {@code JLayeredPane}, ohne {@code JWindow}), die Elektronen verteilen
 * sich gleichmäßig und kreisen. Beim Überfliegen verlangsamt das Ziel und
 * bekommt einen Glas-Chip mit Beschriftung; ein Klick lässt es auf einer
 * Spiralbahn ins Zentrum fallen &mdash; mit Energieblitz.</p>
 *
 * <pre>{@code
 * FOrbitSelect sel = new FOrbitSelect();
 * DefaultFOrbitSelectModel m = new DefaultFOrbitSelectModel();
 * m.add("Wasserstoff", "H");
 * m.add("Helium",      "He");
 * m.distribute(0);
 * sel.setModel(m);
 * FOrbitSelectStyler.plasma().apply(sel);
 * sel.addOrbitSelectListener(new FOrbitSelectListener.Adapter() {
 *     public void selectionChanged(FOrbitSelect s, int i, FOrbitElement e) {
 *         System.out.println(e);
 *     }
 * });
 * }</pre>
 *
 * <p>Tastatur: {@code SPACE}/{@code ENTER} öffnet, Pfeiltasten wechseln das Ziel,
 * Buchstaben filtern live (Type-Ahead), {@code ESC} bricht ab.</p>
 *
 * @author com.dan
 */
public class FOrbitSelect extends JComponent {

    private static final long serialVersionUID = 1L;

    // ============================================================ Daten

    private FOrbitSelectModel model;
    private String placeholder = "Auswählen …";

    private final CopyOnWriteArrayList<FOrbitSelectListener> listeners =
            new CopyOnWriteArrayList<FOrbitSelectListener>();

    // ============================================================ Farben

    private Color nucleusColor  = new Color(0x8B, 0x00, 0x24);
    private Color electronColor = new Color(0x00, 0xB5, 0xAD);
    private Color trackColor    = new Color(0x7A, 0xE8, 0xE0);
    private Color glowColor     = new Color(0x00, 0xE5, 0xD0);
    private Color captureColor  = new Color(0xFF, 0xD9, 0x6B);
    private Color veilColor     = new Color(0x05, 0x0A, 0x10);

    // ============================================================ Geometrie

    private int   orbitRadius    = 190;
    private int   particleRadius = 11;
    private float trackStroke    = 1.4f;
    private int   nucleusRadius  = 22;
    private int   arc            = 16;

    // ============================================================ Intensitäten

    private float  veilAlpha   = 0.80f;
    private float  trackAlpha  = 0.42f;
    private float  bloomAlpha  = 0.85f;
    private double trailLength = 0.55;

    // ============================================================ Verhalten

    private double  spinFactor       = 1.0;
    private boolean bloomEnabled     = true;
    private boolean nucleusVisible   = true;
    private boolean trailsVisible    = true;
    private boolean hoverChipVisible = true;
    private boolean alwaysShowLabels = false;
    private boolean typeAheadEnabled = true;
    private boolean animated         = true;

    // ============================================================ Laufzeit

    private transient FOrbitSelectPopup popup;

    /** Hover-/Fokus-Easing des geschlossenen Felds. */
    private double hoverProgress;
    private double hoverTarget;
    private double focusProgress;
    private double focusTarget;
    /** Rotationsphase des Mini-Atoms im Indikator. */
    private double indicatorSpin;

    private transient Timer idleTimer;
    /** {@code true}, während {@link #removeNotify()} abräumt. */
    private transient boolean detaching;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            if ("selectedIndex".equals(evt.getPropertyName())) {
                fireSelectionChanged();
            }
            repaint();
        }
    };

    // ============================================================ Konstruktor

    public FOrbitSelect() {
        setOpaque(false);
        setFocusable(true);
        setPreferredSize(new Dimension(230, 38));
        setModel(new DefaultFOrbitSelectModel());
        installHandlers();
        startIdleTimer();
    }

    public FOrbitSelect(String... labels) {
        this();
        setModel(DefaultFOrbitSelectModel.of(labels));
    }

    private void installHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hoverTarget = 1.0; ensureIdleRunning(); }
            @Override public void mouseExited(MouseEvent e)  { hoverTarget = 0.0; ensureIdleRunning(); }
            @Override public void mousePressed(MouseEvent e) {
                if (!isEnabled()) return;
                requestFocusInWindow();
                if (SwingUtilities.isLeftMouseButton(e)) toggleOrbit();
            }
        };
        addMouseListener(ma);

        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { focusTarget = 1.0; ensureIdleRunning(); }
            @Override public void focusLost(FocusEvent e)   { focusTarget = 0.0; ensureIdleRunning(); }
        });

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (!isEnabled()) return;
                int k = e.getKeyCode();
                if (k == KeyEvent.VK_SPACE || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_DOWN) {
                    openOrbit();
                    e.consume();
                } else if (k == KeyEvent.VK_ESCAPE) {
                    closeOrbit();
                }
            }
        });
    }

    // ============================================================ Öffnen/Schließen

    /** Öffnet die Orbitalansicht als Overlay über dem Fenster. */
    public void openOrbit() {
        if (isOrbitOpen() || model == null || model.getElementCount() == 0) return;
        popup = new FOrbitSelectPopup(this);
        if (!popup.attach()) {
            popup = null;
            return;
        }
        for (FOrbitSelectListener l : listeners) l.orbitOpened(this);
        repaint();
    }

    /** Schließt die Orbitalansicht (Abbruch, ohne Auswahländerung). */
    public void closeOrbit() {
        if (popup != null) popup.beginClose();
    }

    /** Öffnet oder schließt die Orbitalansicht. */
    public void toggleOrbit() {
        if (isOrbitOpen()) closeOrbit(); else openOrbit();
    }

    /** {@code true}, solange das Overlay sichtbar ist. */
    public boolean isOrbitOpen() {
        return popup != null && popup.isLive();
    }

    /** Aktuelle Animationsphase &mdash; nützlich für Tests und Debugging. */
    public FOrbitPhase getPhase() {
        return popup == null ? FOrbitPhase.COLLAPSED : popup.getPhase();
    }

    /** Vom Overlay aufgerufen, sobald es sich ausgehängt hat. */
    void popupDetached(FOrbitSelectPopup p) {
        if (popup == p) popup = null;
        for (FOrbitSelectListener l : listeners) l.orbitClosed(this);
        requestFocusInWindow();
        ensureIdleRunning();
        repaint();
    }

    /** Vom Overlay aufgerufen, wenn ein Element eingefangen wurde. */
    void commitSelection(int index) {
        setSelectedIndex(index);
    }

    /** Vom Overlay aufgerufen bei Hover-Wechsel. */
    void fireHover(int index) {
        FOrbitElement el = model == null ? null : model.getElement(index);
        for (FOrbitSelectListener l : listeners) l.elementHovered(this, index, el);
    }

    private void fireSelectionChanged() {
        int i = getSelectedIndex();
        FOrbitElement el = model == null ? null : model.getElement(i);
        for (FOrbitSelectListener l : listeners) l.selectionChanged(this, i, el);
    }

    // ============================================================ Idle-Timer

    private void startIdleTimer() {
        int interval = FTheme.getInstance().getAnimationConfig().timerIntervalMs;
        idleTimer = new Timer(interval, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tickIdle(); }
        });
        idleTimer.setCoalesce(true);
    }

    private void ensureIdleRunning() {
        if (detaching) return;
        if (idleTimer != null && !idleTimer.isRunning() && isDisplayable()) idleTimer.start();
    }

    private void tickIdle() {
        double easeIn  = FTheme.getInstance().getAnimationConfig().hoverEaseIn;
        double easeOut = FTheme.getInstance().getAnimationConfig().hoverEaseOut;
        double thr     = FTheme.getInstance().getAnimationConfig().settleThreshold;

        hoverProgress += (hoverTarget - hoverProgress) * (hoverTarget > hoverProgress ? easeIn : easeOut);
        focusProgress += (focusTarget - focusProgress) * (focusTarget > focusProgress ? easeIn : easeOut);
        if (Math.abs(hoverTarget - hoverProgress) < thr) hoverProgress = hoverTarget;
        if (Math.abs(focusTarget - focusProgress) < thr) focusProgress = focusTarget;

        boolean spinning = animated && (hoverProgress > 0.01 || focusProgress > 0.01 || isOrbitOpen());
        if (spinning) indicatorSpin += 0.055 * spinFactor;

        repaint();

        if (!spinning && hoverProgress == hoverTarget && focusProgress == focusTarget) {
            idleTimer.stop();
        }
    }

    @Override
    public void removeNotify() {
        // Erst das Overlay aushängen, dann den Timer stoppen: detachNow() ruft
        // popupDetached(), das den Idle-Timer sonst wieder anwerfen würde.
        detaching = true;
        try {
            if (popup != null) popup.detachNow();
        } finally {
            detaching = false;
        }
        if (idleTimer != null) idleTimer.stop();
        super.removeNotify();
    }

    // ============================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            FTheme t = FTheme.getInstance();
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            int shadow = t.getGeometryConfig().shadowOffset;
            float bodyH = h - shadow - 1f;
            if (bodyH < 6f) bodyH = Math.max(6f, h - 1f);

            Shape body = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, bodyH, arc, arc);

            // ---- Schlagschatten ----
            g2.setColor(FColors.withAlpha(t.getShadow(), 0.34f));
            g2.fill(new RoundRectangle2D.Float(1.5f, 1.5f + shadow, w - 3f, bodyH, arc, arc));

            // ---- Fokus-Halo (nur Ring, kein Ausbluten in die Fläche) ----
            if (focusProgress > 0.01) {
                java.awt.geom.Area halo = new java.awt.geom.Area(
                        new RoundRectangle2D.Float(-3.5f, -3.5f, w + 7f, bodyH + 7f, arc + 5, arc + 5));
                halo.subtract(new java.awt.geom.Area(body));
                g2.setColor(FColors.withAlpha(glowColor, (float) (0.30 * focusProgress)));
                g2.fill(halo);
            }

            // ---- Glasfüllung ----
            Color top = FColors.lighten(t.getGlassBody(), (float) (0.10 + 0.16 * hoverProgress));
            Color bot = FColors.darken(t.getGlassBody(), 0.12f);
            g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(top, t.getGlassFillAlpha() / 255f),
                                          0, bodyH, FColors.withAlpha(bot, 0.55f)));
            g2.fill(body);

            // Akzenttönung beim Hover
            if (hoverProgress > 0.01) {
                g2.setColor(FColors.withAlpha(electronColor, (float) (0.10 * hoverProgress)));
                g2.fill(body);
            }

            // ---- Rand ----
            Color rim = FColors.blend(t.getGlassRim(), electronColor,
                                      (float) Math.min(1.0, hoverProgress * 0.7 + focusProgress * 0.6));
            g2.setColor(rim);
            g2.setStroke(new BasicStroke(t.getGeometryConfig().rimStrokeWidth));
            g2.draw(body);

            // ---- Shine (obere Hälfte) ----
            Shape oldClip = g2.getClip();
            g2.clip(body);
            g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(t.getGlassHighlight(), 0.42f),
                                          0, bodyH * 0.55f, FColors.withAlpha(t.getGlassHighlight(), 0f)));
            g2.fill(new RoundRectangle2D.Float(1f, 1f, w - 2f, bodyH * 0.55f, arc, arc));
            g2.setClip(oldClip);

            // ---- Indikator (Mini-Atom rechts) ----
            float indR = Math.min(bodyH * 0.34f, 11f);
            float indCx = w - t.getGeometryConfig().padX - indR;
            float indCy = bodyH / 2f;
            paintMiniAtom(g2, indCx, indCy, indR);

            // ---- Text ----
            FOrbitElement sel = getSelectedElement();
            String text = sel != null ? sel.getLabel() : placeholder;
            Font f = t.getFont(FFontRole.LABEL);
            g2.setFont(f);
            FontMetrics fm = g2.getFontMetrics();
            int textX = t.getGeometryConfig().padX;
            int maxW = (int) (indCx - indR - 8 - textX);
            String shown = clipText(text, fm, maxW);
            int baseline = (int) (bodyH / 2f + fm.getAscent() / 2f - 1);

            Color fg = sel != null ? t.getText() : t.getTextMuted();
            if (!isEnabled()) fg = FColors.withAlpha(fg, 0.45f);
            g2.setColor(fg);
            g2.drawString(shown, textX, baseline);

            // Farbpunkt des gewählten Elements
            if (sel != null && sel.getColor() != null) {
                g2.setColor(sel.getColor());
                g2.fill(new Ellipse2D.Float(textX - 7f, bodyH / 2f - 2.5f, 5f, 5f));
            }
        } finally {
            g2.dispose();
        }
    }

    /** Kleines rotierendes Atom als Öffnen-Indikator. */
    private void paintMiniAtom(Graphics2D g2, float cx, float cy, float r) {
        Graphics2D a = (Graphics2D) g2.create();
        try {
            a.translate(cx, cy);
            float glow = (float) (0.35 + 0.45 * hoverProgress);
            a.setStroke(new BasicStroke(1.25f));
            for (int i = 0; i < 3; i++) {
                Graphics2D e = (Graphics2D) a.create();
                e.rotate(indicatorSpin * (i % 2 == 0 ? 1 : -0.7) + i * Math.PI / 3.0);
                e.setColor(FColors.withAlpha(trackColor, glow * 0.75f));
                e.draw(new Ellipse2D.Float(-r, -r * 0.42f, r * 2f, r * 0.84f));
                // Elektron auf der Bahn
                double ang = indicatorSpin * 2.1 + i * 2.0;
                double ex = Math.cos(ang) * r;
                double ey = Math.sin(ang) * r * 0.42;
                e.setColor(FColors.withAlpha(electronColor, Math.min(1f, glow + 0.35f)));
                e.fill(new Ellipse2D.Double(ex - 1.6, ey - 1.6, 3.2, 3.2));
                e.dispose();
            }
            a.setColor(FColors.withAlpha(nucleusColor, Math.min(1f, glow + 0.45f)));
            a.fill(new Ellipse2D.Float(-r * 0.22f, -r * 0.22f, r * 0.44f, r * 0.44f));
        } finally {
            a.dispose();
        }
    }

    private static String clipText(String s, FontMetrics fm, int maxW) {
        if (s == null) return "";
        if (maxW <= 0 || fm.stringWidth(s) <= maxW) return s;
        String ell = "…";
        int i = s.length();
        while (i > 0 && fm.stringWidth(s.substring(0, i) + ell) > maxW) i--;
        return s.substring(0, Math.max(0, i)) + ell;
    }

    // ============================================================ Model/Auswahl

    public FOrbitSelectModel getModel() { return model; }

    public void setModel(FOrbitSelectModel m) {
        if (model != null) model.removePropertyChangeListener(modelListener);
        this.model = m;
        if (model != null) model.addPropertyChangeListener(modelListener);
        if (popup != null) popup.beginClose();
        revalidate();
        repaint();
    }

    public int getSelectedIndex() { return model == null ? -1 : model.getSelectedIndex(); }

    public void setSelectedIndex(int index) {
        if (model != null) model.setSelectedIndex(index);
        repaint();
    }

    /** Das gewählte Element oder {@code null}. */
    public FOrbitElement getSelectedElement() {
        return model == null ? null : model.getElement(model.getSelectedIndex());
    }

    /** Nutzwert des gewählten Elements oder {@code null}. */
    public Object getSelectedValue() {
        FOrbitElement e = getSelectedElement();
        return e == null ? null : e.getValue();
    }

    /** Text, wenn nichts gewählt ist. */
    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String s) {
        this.placeholder = s == null ? "" : s;
        repaint();
    }

    public void addOrbitSelectListener(FOrbitSelectListener l) {
        if (l != null) listeners.addIfAbsent(l);
    }

    public void removeOrbitSelectListener(FOrbitSelectListener l) {
        listeners.remove(l);
    }

    // ============================================================ Bean-Properties

    public Color getNucleusColor() { return nucleusColor; }
    public void setNucleusColor(Color c) { if (c != null) { nucleusColor = c; refresh(); } }

    public Color getElectronColor() { return electronColor; }
    public void setElectronColor(Color c) { if (c != null) { electronColor = c; refresh(); } }

    public Color getTrackColor() { return trackColor; }
    public void setTrackColor(Color c) { if (c != null) { trackColor = c; refresh(); } }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { if (c != null) { glowColor = c; refresh(); } }

    public Color getCaptureColor() { return captureColor; }
    public void setCaptureColor(Color c) { if (c != null) { captureColor = c; refresh(); } }

    public Color getVeilColor() { return veilColor; }
    public void setVeilColor(Color c) { if (c != null) { veilColor = c; refresh(); } }

    public int getOrbitRadius() { return orbitRadius; }
    public void setOrbitRadius(int r) { orbitRadius = clamp(r, 60, 900); refresh(); }

    public int getParticleRadius() { return particleRadius; }
    public void setParticleRadius(int r) { particleRadius = clamp(r, 3, 60); refresh(); }

    public float getTrackStroke() { return trackStroke; }
    public void setTrackStroke(float s) { trackStroke = Math.max(0.2f, Math.min(8f, s)); refresh(); }

    public int getNucleusRadius() { return nucleusRadius; }
    public void setNucleusRadius(int r) { nucleusRadius = clamp(r, 0, 120); refresh(); }

    /** Eckenradius des geschlossenen Glasfelds. */
    public int getArc() { return arc; }
    public void setArc(int a) { arc = clamp(a, 0, 60); repaint(); }

    public float getVeilAlpha() { return veilAlpha; }
    public void setVeilAlpha(float a) { veilAlpha = clamp01(a); refresh(); }

    public float getTrackAlpha() { return trackAlpha; }
    public void setTrackAlpha(float a) { trackAlpha = clamp01(a); refresh(); }

    public float getBloomAlpha() { return bloomAlpha; }
    public void setBloomAlpha(float a) { bloomAlpha = clamp01(a); refresh(); }

    /** Länge der Kometenschweife in Radiant (0 = aus). */
    public double getTrailLength() { return trailLength; }
    public void setTrailLength(double d) { trailLength = Math.max(0.0, Math.min(2.5, d)); refresh(); }

    /** Globaler Tempofaktor der Rotation. */
    public double getSpinFactor() { return spinFactor; }
    public void setSpinFactor(double d) { spinFactor = Math.max(0.0, Math.min(4.0, d)); refresh(); }

    public boolean isBloomEnabled() { return bloomEnabled; }
    public void setBloomEnabled(boolean b) { bloomEnabled = b; refresh(); }

    public boolean isNucleusVisible() { return nucleusVisible; }
    public void setNucleusVisible(boolean b) { nucleusVisible = b; refresh(); }

    public boolean isTrailsVisible() { return trailsVisible; }
    public void setTrailsVisible(boolean b) { trailsVisible = b; refresh(); }

    public boolean isHoverChipVisible() { return hoverChipVisible; }
    public void setHoverChipVisible(boolean b) { hoverChipVisible = b; refresh(); }

    public boolean isAlwaysShowLabels() { return alwaysShowLabels; }
    public void setAlwaysShowLabels(boolean b) { alwaysShowLabels = b; refresh(); }

    public boolean isTypeAheadEnabled() { return typeAheadEnabled; }
    public void setTypeAheadEnabled(boolean b) { typeAheadEnabled = b; refresh(); }

    /** Schaltet alle Dauer-Animationen ab (Barrierefreiheit / schwache Hardware). */
    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (b) ensureIdleRunning();
        refresh();
    }

    private void refresh() {
        if (popup != null) popup.repaintOrbit();
        repaint();
    }

    private static int clamp(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

    private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
