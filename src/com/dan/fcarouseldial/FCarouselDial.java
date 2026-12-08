package com.dan.fcarouseldial;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Auswahlkomponente im F-Stil, die eine {@code JComboBox} durch einen
 * <b>Präzisions-Drehschalter</b> ersetzt.
 *
 * <p>Geschlossen ist die Komponente ein schlankes Glasfeld: links der gewählte
 * Wert, rechts ein Ausschnitt der Skala mit Tick-Marken und einem Zeiger, der
 * beim Hovern sanft zur aktiven Position schwenkt. Ein Mausrad über dem
 * geschlossenen Feld rastet direkt eine Position weiter &mdash; ohne überhaupt zu
 * öffnen.</p>
 *
 * <p>Beim Öffnen legt sich ein Schleier über das Fenster (Overlay in der
 * {@code JLayeredPane}, kein {@code JWindow}) und eine Messscheibe fährt auf.
 * Die Einträge liegen als Rastpositionen auf dem Zifferblatt; ein Ziehen mit der
 * Maus dreht die Scheibe <b>mit echter Trägheit</b> &mdash; nach dem Loslassen
 * läuft sie mit Reibung aus, fällt bei geringer Restdrehzahl in die nächste
 * Rastung und schwingt dort kurz über, wie ein gefederter Rastschalter. Beim
 * Passieren jeder Marke blitzt diese kurz auf: das optische Äquivalent zum
 * fühlbaren Klicken.</p>
 *
 * <p>Einträge am Rand des Blickfelds werden perspektivisch kleiner und blasser
 * (Cover-Flow), die aktive Position oben bekommt einen Lichtstrahl und einen
 * großen Wert in der Nabe.</p>
 *
 * <pre>{@code
 * FCarouselDial d = new FCarouselDial();
 * d.setModel(DefaultFCarouselDialModel.ofRange(0, 100, 5, "V"));
 * FCarouselDialStyler.precision().apply(d);
 * d.addCarouselDialListener(new FCarouselDialListener.Adapter() {
 *     public void selectionChanged(FCarouselDial s, int i, FDialEntry e) {
 *         System.out.println(e.getDisplayText());
 *     }
 * });
 * }</pre>
 *
 * <p>Tastatur: {@code SPACE}/{@code ENTER}/{@code DOWN} öffnet, Pfeiltasten
 * rasten weiter, {@code PAGE_UP}/{@code PAGE_DOWN} springen fünf Positionen,
 * {@code HOME}/{@code END} an die Enden, Buchstaben filtern, {@code ENTER}
 * wählt, {@code ESC} bricht ab.</p>
 *
 * @author com.dan
 */
public class FCarouselDial extends JComponent {

    private static final long serialVersionUID = 1L;

    // ============================================================ Daten

    private FCarouselDialModel model;
    private String placeholder = "Position wählen …";

    private final CopyOnWriteArrayList<FCarouselDialListener> listeners =
            new CopyOnWriteArrayList<FCarouselDialListener>();

    // ============================================================ Farben

    private Color beamColor  = new Color(0xEA, 0xFB, 0xFF);
    private Color glowColor  = new Color(0x00, 0xE5, 0xD0);
    private Color tickColor  = new Color(0x7A, 0xE8, 0xE0);
    private Color lockColor  = new Color(0xFF, 0xD9, 0x6B);
    private Color plateColor = new Color(0x14, 0x22, 0x2E);
    private Color glassColor = new Color(0xB4, 0xDC, 0xFF);
    private Color veilColor  = new Color(0x05, 0x0A, 0x10);

    // ============================================================ Geometrie

    private int   dialRadius = 210;
    private int   majorTick  = 20;
    private int   minorTick  = 10;
    private int   hubRadius  = 54;
    private int   panelArc   = 20;
    private float tickStroke = 2.0f;
    private int   arc        = 16;

    // ============================================================ Intensitäten

    private float veilAlpha   = 0.82f;
    private float bloomAlpha  = 0.82f;
    private float glassAlpha  = 0.18f;
    private float dimAlpha    = 0.14f;
    private float depthAmount = 0.55f;

    // ============================================================ Verhalten

    private FDialTint tint = FDialTint.INSTRUMENT;
    private FDialMode mode = FDialMode.ROTARY;

    private double  friction   = 0.935;
    private double  detentGrip = 0.16;
    private double  wheelStep  = 1.0;
    private boolean bloomEnabled        = true;
    private boolean beamVisible         = true;
    private boolean scaleLabelsVisible  = true;
    private boolean hubVisible          = true;
    private boolean tickFlashEnabled    = true;
    private boolean typeAheadEnabled    = true;
    private boolean animated            = true;
    /** Mausrad über dem geschlossenen Feld rastet direkt weiter. */
    private boolean wheelOnFieldEnabled = true;

    // ============================================================ Laufzeit

    private transient FCarouselDialPopup popup;

    private double hoverProgress;
    private double hoverTarget;
    private double focusProgress;
    private double focusTarget;
    /** Geglättete Zeigerposition des Indikators (Index-Raum). */
    private double indicatorPos;

    private transient Timer idleTimer;
    private transient boolean detaching;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            if ("selectedIndex".equals(evt.getPropertyName())) fireSelectionChanged();
            repaint();
        }
    };

    // ============================================================ Konstruktor

    public FCarouselDial() {
        setOpaque(false);
        setFocusable(true);
        setPreferredSize(new Dimension(250, 38));
        setModel(new DefaultFCarouselDialModel());
        installHandlers();
        startIdleTimer();
    }

    public FCarouselDial(String... labels) {
        this();
        setModel(DefaultFCarouselDialModel.of(labels));
    }

    private void installHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hoverTarget = 1.0; ensureIdleRunning(); }
            @Override public void mouseExited(MouseEvent e)  { hoverTarget = 0.0; ensureIdleRunning(); }
            @Override public void mousePressed(MouseEvent e) {
                if (!isEnabled()) return;
                requestFocusInWindow();
                if (SwingUtilities.isLeftMouseButton(e)) toggleDial();
            }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                if (!isEnabled() || !wheelOnFieldEnabled || isDialOpen()) return;
                stepSelection(e.getWheelRotation() > 0 ? 1 : -1);
                e.consume();
            }
        };
        addMouseListener(ma);
        addMouseWheelListener(ma);

        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { focusTarget = 1.0; ensureIdleRunning(); }
            @Override public void focusLost(FocusEvent e)   { focusTarget = 0.0; ensureIdleRunning(); }
        });

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (!isEnabled()) return;
                int k = e.getKeyCode();
                if (k == KeyEvent.VK_SPACE || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_DOWN) {
                    openDial();
                    e.consume();
                } else if (k == KeyEvent.VK_ESCAPE) {
                    closeDial();
                } else if (k == KeyEvent.VK_LEFT) {
                    stepSelection(-1);
                    e.consume();
                } else if (k == KeyEvent.VK_RIGHT) {
                    stepSelection(1);
                    e.consume();
                }
            }
        });
    }

    /**
     * Rastet ohne Öffnen um {@code dir} Positionen weiter &mdash; für Mausrad und
     * Pfeiltasten direkt auf dem geschlossenen Feld.
     */
    public void stepSelection(int dir) {
        if (model == null) return;
        int n = model.getEntryCount();
        if (n == 0) return;
        int start = model.getSelectedIndex();
        if (start < 0) start = dir > 0 ? -1 : 0;

        for (int s = 1; s <= n; s++) {
            int i;
            if (mode.isEndless()) {
                i = ((start + dir * s) % n + n) % n;
            } else {
                i = start + dir * s;
                if (i < 0 || i >= n) return;                 // Anschlag
            }
            FDialEntry e = model.getEntry(i);
            if (e != null && e.isEnabled()) {
                setSelectedIndex(i);
                ensureIdleRunning();
                return;
            }
        }
    }

    // ============================================================ Öffnen/Schließen

    /** Öffnet das Zifferblatt als Overlay über dem Fenster. */
    public void openDial() {
        if (isDialOpen() || model == null || model.getEntryCount() == 0) return;
        popup = new FCarouselDialPopup(this);
        if (!popup.attach()) {
            popup = null;
            return;
        }
        for (FCarouselDialListener l : listeners) l.dialOpened(this);
        repaint();
    }

    /** Schließt das Zifferblatt (Abbruch, ohne Auswahländerung). */
    public void closeDial() {
        if (popup != null) popup.beginClose();
    }

    /** Öffnet oder schließt das Zifferblatt. */
    public void toggleDial() {
        if (isDialOpen()) closeDial(); else openDial();
    }

    /** {@code true}, solange das Overlay sichtbar ist. */
    public boolean isDialOpen() {
        return popup != null && popup.isLive();
    }

    /** Aktuelle Animationsphase &mdash; nützlich für Tests und Debugging. */
    public FDialPhase getPhase() {
        return popup == null ? FDialPhase.CLOSED : popup.getPhase();
    }

    // ---- Rückrufe des Overlays ----

    void popupDetached(FCarouselDialPopup p) {
        if (popup == p) popup = null;
        for (FCarouselDialListener l : listeners) l.dialClosed(this);
        requestFocusInWindow();
        ensureIdleRunning();
        repaint();
    }

    void commitSelection(int index) { setSelectedIndex(index); }

    void fireDetent(int index) {
        FDialEntry e = model == null ? null : model.getEntry(index);
        for (FCarouselDialListener l : listeners) l.detentReached(this, index, e);
    }

    private void fireSelectionChanged() {
        int i = getSelectedIndex();
        FDialEntry e = model == null ? null : model.getEntry(i);
        for (FCarouselDialListener l : listeners) l.selectionChanged(this, i, e);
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

        // Zeiger schwenkt weich auf die aktuelle Auswahl
        double target = getSelectedIndex();
        if (target < 0) target = 0;
        double d = target - indicatorPos;
        boolean moving = Math.abs(d) > thr;
        if (moving) {
            indicatorPos += d * (animated ? 0.20 : 1.0);
            if (Math.abs(target - indicatorPos) < thr) indicatorPos = target;
        }

        repaint();

        if (!moving && hoverProgress == hoverTarget && focusProgress == focusTarget
                && !isDialOpen()) {
            idleTimer.stop();
        }
    }

    @Override
    public void removeNotify() {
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

            g2.setColor(FColors.withAlpha(t.getShadow(), 0.34f));
            g2.fill(new RoundRectangle2D.Float(1.5f, 1.5f + shadow, w - 3f, bodyH, arc, arc));

            if (focusProgress > 0.01) {
                Area halo = new Area(new RoundRectangle2D.Float(
                        -3.5f, -3.5f, w + 7f, bodyH + 7f, arc + 5, arc + 5));
                halo.subtract(new Area(body));
                g2.setColor(FColors.withAlpha(glowColor, (float) (0.30 * focusProgress)));
                g2.fill(halo);
            }

            Color top = FColors.lighten(t.getGlassBody(), (float) (0.10 + 0.16 * hoverProgress));
            Color bot = FColors.darken(t.getGlassBody(), 0.12f);
            g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(top, t.getGlassFillAlpha() / 255f),
                                          0, bodyH, FColors.withAlpha(bot, 0.55f)));
            g2.fill(body);

            if (hoverProgress > 0.01) {
                g2.setColor(FColors.withAlpha(tickColor, (float) (0.10 * hoverProgress)));
                g2.fill(body);
            }

            Color rim = FColors.blend(t.getGlassRim(), tickColor,
                    (float) Math.min(1.0, hoverProgress * 0.7 + focusProgress * 0.6));
            g2.setColor(rim);
            g2.setStroke(new BasicStroke(t.getGeometryConfig().rimStrokeWidth));
            g2.draw(body);

            Shape oldClip = g2.getClip();
            g2.clip(body);
            g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(t.getGlassHighlight(), 0.42f),
                                          0, bodyH * 0.55f, FColors.withAlpha(t.getGlassHighlight(), 0f)));
            g2.fill(new RoundRectangle2D.Float(1f, 1f, w - 2f, bodyH * 0.55f, arc, arc));
            g2.setClip(oldClip);

            // ---- Mini-Skala als Indikator ----
            int padX = t.getGeometryConfig().padX;
            float sw = Math.min(84f, Math.max(30f, w * 0.30f));
            float sh = Math.max(9f, bodyH * 0.58f);
            float sx = w - padX - sw;
            float sy = (bodyH - sh) / 2f;
            paintMiniScale(g2, sx, sy, sw, sh);

            // ---- Text ----
            FDialEntry sel = getSelectedEntry();
            String text = sel != null ? sel.getDisplayText() : placeholder;
            Font f = t.getFont(FFontRole.LABEL);
            g2.setFont(f);
            FontMetrics fm = g2.getFontMetrics();
            int textX = padX;
            int maxW = (int) (sx - 10 - textX);
            String shown = clipText(text, fm, maxW);
            int baseline = (int) (bodyH / 2f + fm.getAscent() / 2f - 1);

            Color fg = sel != null ? t.getText() : t.getTextMuted();
            if (!isEnabled()) fg = FColors.withAlpha(fg, 0.45f);
            g2.setColor(fg);
            g2.drawString(shown, textX, baseline);
        } finally {
            g2.dispose();
        }
    }

    /** Ausschnitt der Skala mit Tick-Marken und schwenkendem Zeiger. */
    private void paintMiniScale(Graphics2D g2, float x, float y, float w, float h) {
        if (w < 10f || h < 6f) return;
        Graphics2D s = (Graphics2D) g2.create();
        try {
            Shape frame = new RoundRectangle2D.Float(x, y, w, h, 5f, 5f);
            Shape prevClip = s.getClip();
            s.clip(frame);

            s.setColor(FColors.withAlpha(plateColor, 0.65f));
            s.fill(frame);

            int n = model == null ? 0 : model.getEntryCount();
            if (n > 0) {
                // Fenster von ±5 Positionen um den Zeiger
                double window = 5.0;
                float baseY = y + h - 2f;
                for (int i = 0; i < n; i++) {
                    double d = i - indicatorPos;
                    if (mode.isEndless()) {
                        while (d >  n / 2.0) d -= n;
                        while (d < -n / 2.0) d += n;
                    }
                    if (Math.abs(d) > window) continue;
                    FDialEntry e = model.getEntry(i);
                    float tx = (float) (x + w / 2f + d / window * (w / 2f - 3f));
                    float tl = (e != null && e.isMajor()) ? h * 0.55f : h * 0.32f;
                    float fade = (float) (1.0 - Math.abs(d) / window * 0.75);
                    s.setColor(FColors.withAlpha(colorOf(i),
                            fade * (0.55f + 0.35f * (float) hoverProgress)));
                    s.setStroke(new BasicStroke(1.4f));
                    s.draw(new Line2D.Float(tx, baseY, tx, baseY - tl));
                }

                // Zeiger in der Mitte
                float cx = x + w / 2f;
                s.setColor(FColors.withAlpha(beamColor, 0.30f));
                s.fill(new java.awt.geom.Rectangle2D.Float(cx - 1.6f, y + 1f, 3.2f, h - 2f));
                s.setColor(FColors.withAlpha(lockColor, 0.95f));
                s.setStroke(new BasicStroke(1.6f));
                s.draw(new Line2D.Float(cx, y + 1f, cx, y + h - 1f));
                s.fill(new Ellipse2D.Float(cx - 2.4f, y + 0.5f, 4.8f, 4.8f));
            }

            // Ursprünglichen Clip wiederherstellen – niemals auf null setzen
            s.setClip(prevClip);
            s.setColor(FColors.withAlpha(FTheme.getInstance().getGlassRim(), 0.75f));
            s.setStroke(new BasicStroke(1.1f));
            s.draw(frame);
        } finally {
            s.dispose();
        }
    }

    private static String clipText(String s, FontMetrics fm, int maxW) {
        if (s == null) return "";
        if (maxW <= 0) return "";
        if (fm.stringWidth(s) <= maxW) return s;
        String ell = "…";
        int i = s.length();
        while (i > 0 && fm.stringWidth(s.substring(0, i) + ell) > maxW) i--;
        return s.substring(0, Math.max(0, i)) + ell;
    }

    // ============================================================ Ableitungen

    /** Darstellungsfarbe einer Position (Eigenfarbe vor {@link FDialTint}). */
    public Color colorOf(int index) {
        FDialEntry e = model == null ? null : model.getEntry(index);
        if (e != null && e.getColor() != null) return e.getColor();
        int n = model == null ? 1 : Math.max(1, model.getEntryCount());
        double t = n <= 1 ? 0.5 : (double) index / (n - 1);
        return tint.colorAt(t);
    }

    /** Winkelabstand zweier benachbarter Rastpositionen in Radiant. */
    public double getDetentAngle() {
        int n = model == null ? 0 : model.getEntryCount();
        if (n <= 0) return Math.PI / 6;
        if (mode.isEndless()) return 2 * Math.PI / n;
        return n <= 1 ? mode.getSweep() : mode.getSweep() / (n - 1);
    }

    // ============================================================ Model/Auswahl

    public FCarouselDialModel getModel() { return model; }

    public void setModel(FCarouselDialModel m) {
        if (model != null) model.removePropertyChangeListener(modelListener);
        this.model = m;
        if (model != null) model.addPropertyChangeListener(modelListener);
        if (popup != null) popup.beginClose();
        indicatorPos = Math.max(0, getSelectedIndex());
        revalidate();
        repaint();
    }

    public int getSelectedIndex() { return model == null ? -1 : model.getSelectedIndex(); }

    public void setSelectedIndex(int index) {
        if (model != null) model.setSelectedIndex(index);
        ensureIdleRunning();
        repaint();
    }

    /** Die gewählte Position oder {@code null}. */
    public FDialEntry getSelectedEntry() {
        return model == null ? null : model.getEntry(model.getSelectedIndex());
    }

    /** Nutzwert der gewählten Position oder {@code null}. */
    public Object getSelectedValue() {
        FDialEntry e = getSelectedEntry();
        return e == null ? null : e.getValue();
    }

    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String s) {
        this.placeholder = s == null ? "" : s;
        repaint();
    }

    public void addCarouselDialListener(FCarouselDialListener l) {
        if (l != null) listeners.addIfAbsent(l);
    }

    public void removeCarouselDialListener(FCarouselDialListener l) {
        listeners.remove(l);
    }

    // ============================================================ Bean-Properties

    public Color getBeamColor() { return beamColor; }
    public void setBeamColor(Color c) { if (c != null) { beamColor = c; refresh(); } }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { if (c != null) { glowColor = c; refresh(); } }

    public Color getTickColor() { return tickColor; }
    public void setTickColor(Color c) { if (c != null) { tickColor = c; refresh(); } }

    public Color getLockColor() { return lockColor; }
    public void setLockColor(Color c) { if (c != null) { lockColor = c; refresh(); } }

    public Color getPlateColor() { return plateColor; }
    public void setPlateColor(Color c) { if (c != null) { plateColor = c; refresh(); } }

    public Color getGlassColor() { return glassColor; }
    public void setGlassColor(Color c) { if (c != null) { glassColor = c; refresh(); } }

    public Color getVeilColor() { return veilColor; }
    public void setVeilColor(Color c) { if (c != null) { veilColor = c; refresh(); } }

    public int getDialRadius() { return dialRadius; }
    public void setDialRadius(int v) { dialRadius = clamp(v, 60, 900); refresh(); }

    public int getMajorTick() { return majorTick; }
    public void setMajorTick(int v) { majorTick = clamp(v, 3, 120); refresh(); }

    public int getMinorTick() { return minorTick; }
    public void setMinorTick(int v) { minorTick = clamp(v, 2, 120); refresh(); }

    public int getHubRadius() { return hubRadius; }
    public void setHubRadius(int v) { hubRadius = clamp(v, 0, 400); refresh(); }

    public int getPanelArc() { return panelArc; }
    public void setPanelArc(int v) { panelArc = clamp(v, 0, 60); refresh(); }

    public float getTickStroke() { return tickStroke; }
    public void setTickStroke(float v) { tickStroke = Math.max(0.5f, Math.min(10f, v)); refresh(); }

    /** Eckenradius des geschlossenen Glasfelds. */
    public int getArc() { return arc; }
    public void setArc(int v) { arc = clamp(v, 0, 60); repaint(); }

    public float getVeilAlpha() { return veilAlpha; }
    public void setVeilAlpha(float a) { veilAlpha = clamp01(a); refresh(); }

    public float getBloomAlpha() { return bloomAlpha; }
    public void setBloomAlpha(float a) { bloomAlpha = clamp01(a); refresh(); }

    public float getGlassAlpha() { return glassAlpha; }
    public void setGlassAlpha(float a) { glassAlpha = clamp01(a); refresh(); }

    /** Restdeckkraft herausgefilterter Positionen. */
    public float getDimAlpha() { return dimAlpha; }
    public void setDimAlpha(float a) { dimAlpha = clamp01(a); refresh(); }

    /** Tiefenwirkung: wie stark entfernte Positionen schrumpfen. */
    public float getDepthAmount() { return depthAmount; }
    public void setDepthAmount(float a) { depthAmount = clamp01(a); refresh(); }

    public FDialTint getTint() { return tint; }
    public void setTint(FDialTint t) { if (t != null) { tint = t; refresh(); } }

    public FDialMode getMode() { return mode; }
    public void setMode(FDialMode m) { if (m != null) { mode = m; refresh(); } }

    /** Reibung beim Auslaufen; kleiner bremst schneller. */
    public double getFriction() { return friction; }
    public void setFriction(double v) {
        friction = v < 0.60 ? 0.60 : (v > 0.995 ? 0.995 : v);
        refresh();
    }

    /** Steifigkeit der Rastfeder. */
    public double getDetentGrip() { return detentGrip; }
    public void setDetentGrip(double v) {
        detentGrip = v < 0.02 ? 0.02 : (v > 0.40 ? 0.40 : v);
        refresh();
    }

    /** Positionen pro Mausrad-Rastung. */
    public double getWheelStep() { return wheelStep; }
    public void setWheelStep(double v) {
        wheelStep = v < 0.1 ? 0.1 : (v > 10.0 ? 10.0 : v);
        refresh();
    }

    public boolean isBloomEnabled() { return bloomEnabled; }
    public void setBloomEnabled(boolean b) { bloomEnabled = b; refresh(); }

    public boolean isBeamVisible() { return beamVisible; }
    public void setBeamVisible(boolean b) { beamVisible = b; refresh(); }

    public boolean isScaleLabelsVisible() { return scaleLabelsVisible; }
    public void setScaleLabelsVisible(boolean b) { scaleLabelsVisible = b; refresh(); }

    public boolean isHubVisible() { return hubVisible; }
    public void setHubVisible(boolean b) { hubVisible = b; refresh(); }

    /** Kurzes Aufblitzen jeder passierten Marke. */
    public boolean isTickFlashEnabled() { return tickFlashEnabled; }
    public void setTickFlashEnabled(boolean b) { tickFlashEnabled = b; refresh(); }

    public boolean isTypeAheadEnabled() { return typeAheadEnabled; }
    public void setTypeAheadEnabled(boolean b) { typeAheadEnabled = b; refresh(); }

    /** Mausrad über dem geschlossenen Feld rastet direkt weiter. */
    public boolean isWheelOnFieldEnabled() { return wheelOnFieldEnabled; }
    public void setWheelOnFieldEnabled(boolean b) { wheelOnFieldEnabled = b; }

    /** Schaltet alle Dauer-Animationen ab (Barrierefreiheit / schwache Hardware). */
    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (b) ensureIdleRunning();
        refresh();
    }

    private void refresh() {
        if (popup != null) popup.repaintDial();
        repaint();
    }

    private static int clamp(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

    private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
