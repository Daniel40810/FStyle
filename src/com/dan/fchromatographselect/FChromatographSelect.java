package com.dan.fchromatographselect;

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
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Auswahlkomponente im F-Stil, die eine {@code JComboBox} durch eine
 * Dünnschichtchromatographie ersetzt.
 *
 * <p>Geschlossen ist die Komponente ein schlankes Glasfeld: links der gewählte
 * Wert, rechts eine liegende Mini-Kapillare mit dem Marker der gewählten Bande
 * und einer langsam pulsierenden Front. Beim Öffnen legt sich ein Schleier über
 * das Fenster (Overlay in der {@code JLayeredPane}, kein {@code JWindow}) und
 * eine Kammer mit einer oder mehreren Glassäulen fährt auf.</p>
 *
 * <p>Dann steigt die Laufmittelfront &mdash; nicht linear, sondern nach dem
 * <b>Washburn-Gesetz</b> {@code f ∝ √t}: schneller Start, zähes Auslaufen, genau
 * wie echte Kapillarkraft. Die Banden wandern dabei physikalisch korrekt mit:
 * eine Bande mit Retentionsfaktor {@code Rf} steht immer bei {@code Rf · f}.
 * Schnelle Banden ziehen also davon, langsame bleiben zurück, und die Trennung
 * entsteht vor den Augen. Gleichzeitig verbreitern sich die Banden mit der
 * zurückgelegten Strecke (Diffusion), im Laufmittel steigen Bläschen auf.</p>
 *
 * <p>Danach filtert Tippen live: nicht passende Banden verblassen zu Schlieren.
 * Hover lässt eine Bande aufleuchten, zeigt Chip und Rf-Readout und zeichnet
 * rechts das Densitogramm der Spur. Die Auswahl eluiert die Bande &mdash; sie
 * läuft zur Basislinie zurück und tritt mit einem Blitz aus der Säule aus.</p>
 *
 * <pre>{@code
 * FChromatographSelect c = new FChromatographSelect();
 * DefaultFChromatographSelectModel m = new DefaultFChromatographSelectModel();
 * m.add("Carotin",       "car", 0.95).withDetail("orange");
 * m.add("Chlorophyll a", "chl", 0.48).withDetail("blaugrün");
 * c.setModel(m);
 * FChromatographSelectStyler.tlc().apply(c);
 * }</pre>
 *
 * <p>Tastatur: {@code SPACE}/{@code ENTER}/{@code DOWN} öffnet, Hoch/Runter
 * wechselt die Bande, Links/Rechts die Spur, Buchstaben und Ziffern filtern
 * (Ziffern greifen auch auf den Rf-Wert), {@code ESC} bricht ab.</p>
 *
 * @author com.dan
 */
public class FChromatographSelect extends JComponent {

    private static final long serialVersionUID = 1L;

    // ============================================================ Daten

    private FChromatographSelectModel model;
    private String placeholder = "Bande wählen …";

    private final CopyOnWriteArrayList<FChromatographSelectListener> listeners =
            new CopyOnWriteArrayList<FChromatographSelectListener>();

    // ============================================================ Farben

    private Color frontColor   = new Color(0xEA, 0xFB, 0xFF);
    private Color glowColor    = new Color(0x00, 0xE5, 0xD0);
    private Color axisColor    = new Color(0x7A, 0xE8, 0xE0);
    private Color traceColor   = new Color(0x00, 0xB5, 0xAD);
    private Color elutionColor = new Color(0xFF, 0xD9, 0x6B);
    private Color glassColor   = new Color(0xB4, 0xDC, 0xFF);
    private Color veilColor    = new Color(0x05, 0x0A, 0x10);

    // ============================================================ Geometrie

    private int   panelWidth       = 860;
    private int   columnHeight     = 340;
    private int   laneWidth        = 92;
    private int   laneGap          = 18;
    private int   densitogramWidth = 104;
    private int   panelArc         = 20;
    private float bandHeight       = 9f;
    private int   arc              = 16;

    // ============================================================ Intensitäten

    private float veilAlpha    = 0.82f;
    private float solventAlpha = 0.36f;
    private float bloomAlpha   = 0.80f;
    private float smearAlpha   = 0.13f;
    private float glassAlpha   = 0.16f;

    // ============================================================ Verhalten

    private FSolventTint   tint = FSolventTint.NATIVE;
    private FCapillaryFlow flow = FCapillaryFlow.ASCENDING;

    private double  developSeconds     = 2.2;
    private boolean bloomEnabled       = true;
    private boolean densitogramVisible = true;
    private boolean bubblesVisible     = true;
    private boolean rfAxisVisible      = true;
    private boolean laneLabelsVisible  = true;
    private boolean hoverChipVisible   = true;
    private boolean alwaysShowLabels   = false;
    private boolean typeAheadEnabled   = true;
    private boolean animated           = true;

    // ============================================================ Laufzeit

    private transient FChromatographSelectPopup popup;

    private double hoverProgress;
    private double hoverTarget;
    private double focusProgress;
    private double focusTarget;
    /** Pulsierende Front der Mini-Kapillare, 0..1. */
    private double indicatorFront;

    private transient Timer idleTimer;
    private transient boolean detaching;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            if ("selectedIndex".equals(evt.getPropertyName())) fireSelectionChanged();
            repaint();
        }
    };

    // ============================================================ Konstruktor

    public FChromatographSelect() {
        setOpaque(false);
        setFocusable(true);
        setPreferredSize(new Dimension(250, 38));
        setModel(new DefaultFChromatographSelectModel());
        installHandlers();
        startIdleTimer();
    }

    public FChromatographSelect(String... labels) {
        this();
        setModel(DefaultFChromatographSelectModel.of(labels));
    }

    private void installHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hoverTarget = 1.0; ensureIdleRunning(); }
            @Override public void mouseExited(MouseEvent e)  { hoverTarget = 0.0; ensureIdleRunning(); }
            @Override public void mousePressed(MouseEvent e) {
                if (!isEnabled()) return;
                requestFocusInWindow();
                if (SwingUtilities.isLeftMouseButton(e)) toggleColumn();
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
                    openColumn();
                    e.consume();
                } else if (k == KeyEvent.VK_ESCAPE) {
                    closeColumn();
                }
            }
        });
    }

    // ============================================================ Öffnen/Schließen

    /** Öffnet die Säulenkammer als Overlay und startet die Entwicklung. */
    public void openColumn() {
        if (isColumnOpen() || model == null || model.getBandCount() == 0) return;
        popup = new FChromatographSelectPopup(this);
        if (!popup.attach()) {
            popup = null;
            return;
        }
        for (FChromatographSelectListener l : listeners) l.developmentStarted(this);
        repaint();
    }

    /** Schließt die Säulenkammer (Abbruch, ohne Auswahländerung). */
    public void closeColumn() {
        if (popup != null) popup.beginClose();
    }

    /** Öffnet oder schließt die Säulenkammer. */
    public void toggleColumn() {
        if (isColumnOpen()) closeColumn(); else openColumn();
    }

    /** {@code true}, solange das Overlay sichtbar ist. */
    public boolean isColumnOpen() {
        return popup != null && popup.isLive();
    }

    /** Aktuelle Animationsphase &mdash; nützlich für Tests und Debugging. */
    public FDevelopPhase getPhase() {
        return popup == null ? FDevelopPhase.CLOSED : popup.getPhase();
    }

    /** Bricht eine laufende Entwicklung ab und zeigt sofort das Endbild. */
    public void skipDevelopment() {
        if (popup != null) popup.skipDevelopment();
    }

    // ---- Rückrufe des Overlays ----

    void popupDetached(FChromatographSelectPopup p) {
        if (popup == p) popup = null;
        for (FChromatographSelectListener l : listeners) l.analyzerClosed(this);
        requestFocusInWindow();
        ensureIdleRunning();
        repaint();
    }

    void commitSelection(int index) { setSelectedIndex(index); }

    void fireHover(int index) {
        FCapillaryBand b = model == null ? null : model.getBand(index);
        for (FChromatographSelectListener l : listeners) l.bandHovered(this, index, b);
    }

    void fireDevelopmentFinished() {
        for (FChromatographSelectListener l : listeners) l.developmentFinished(this);
    }

    private void fireSelectionChanged() {
        int i = getSelectedIndex();
        FCapillaryBand b = model == null ? null : model.getBand(i);
        for (FChromatographSelectListener l : listeners) l.selectionChanged(this, i, b);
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

        boolean running = animated
                && (hoverProgress > 0.01 || focusProgress > 0.01 || isColumnOpen());
        if (running) {
            indicatorFront += 0.011;
            if (indicatorFront > 1.30) indicatorFront = 0.0;   // kurze Pause am Ende
        }

        repaint();

        if (!running && hoverProgress == hoverTarget && focusProgress == focusTarget) {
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
                g2.setColor(FColors.withAlpha(traceColor, (float) (0.10 * hoverProgress)));
                g2.fill(body);
            }

            Color rim = FColors.blend(t.getGlassRim(), axisColor,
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

            // ---- Liegende Mini-Kapillare als Indikator ----
            int padX = t.getGeometryConfig().padX;
            float capW = Math.min(76f, Math.max(30f, w * 0.28f));
            float capH = Math.max(7f, bodyH * 0.40f);
            float capX = w - padX - capW;
            float capY = (bodyH - capH) / 2f;
            paintMiniCapillary(g2, capX, capY, capW, capH);

            // ---- Text ----
            FCapillaryBand sel = getSelectedBand();
            String text = sel != null ? sel.getLabel() : placeholder;
            Font f = t.getFont(FFontRole.LABEL);
            g2.setFont(f);
            FontMetrics fm = g2.getFontMetrics();
            int textX = padX;
            int maxW = (int) (capX - 10 - textX);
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

    /**
     * Liegende Kapillare: Basislinie links, Front läuft nach rechts, der Marker
     * sitzt am Rf der Auswahl.
     */
    private void paintMiniCapillary(Graphics2D g2, float x, float y, float w, float h) {
        if (w < 6f || h < 4f) return;
        Graphics2D s = (Graphics2D) g2.create();
        try {
            Shape tube = new RoundRectangle2D.Float(x, y, w, h, h, h);
            Shape prevClip = s.getClip();
            s.clip(tube);

            // Glaskörper
            s.setPaint(new GradientPaint(0, y, FColors.withAlpha(glassColor, 0.20f),
                                         0, y + h, FColors.withAlpha(glassColor, 0.06f)));
            s.fill(tube);

            double front = animated ? Math.min(1.0, indicatorFront) : 1.0;
            float fx = x + (float) (front * w);

            // Laufmittel bis zur Front
            s.setColor(FColors.withAlpha(tint.solventColor(),
                    (float) (0.55 + 0.30 * hoverProgress)));
            s.fill(new Rectangle2D.Float(x, y, fx - x, h));

            // Banden wandern mit der Front (Rf · f)
            FChromatographSelectModel m = model;
            if (m != null) {
                int n = Math.min(m.getBandCount(), 14);
                for (int i = 0; i < n; i++) {
                    FCapillaryBand b = m.getBand(i);
                    if (b == null || !b.hasRf()) continue;
                    float bx = x + (float) (b.getRf() * front * w);
                    float bw = Math.max(1.4f, w * 0.035f);
                    s.setColor(FColors.withAlpha(colorOf(i),
                            (float) (0.55 + 0.35 * hoverProgress) * (float) b.getIntensity()));
                    s.fill(new Rectangle2D.Float(bx - bw / 2f, y + 1f, bw, h - 2f));
                }
            }

            // Marker der Auswahl
            FCapillaryBand sel = getSelectedBand();
            if (sel != null && sel.hasRf()) {
                float mx = x + (float) (sel.getRf() * front * w);
                s.setColor(FColors.withAlpha(elutionColor, 0.95f));
                s.setStroke(new BasicStroke(1.8f));
                s.draw(new java.awt.geom.Line2D.Float(mx, y, mx, y + h));
            }

            // Meniskus
            if (front < 1.0) {
                s.setColor(FColors.withAlpha(frontColor, 0.85f));
                s.setStroke(new BasicStroke(1.3f));
                s.draw(new java.awt.geom.Line2D.Float(fx, y, fx, y + h));
                s.fill(new Ellipse2D.Float(fx - 1.6f, y + h / 2f - 1.6f, 3.2f, 3.2f));
            }

            // Ursprünglichen Clip wiederherstellen – niemals auf null setzen
            s.setClip(prevClip);
            s.setColor(FColors.withAlpha(FTheme.getInstance().getGlassRim(), 0.78f));
            s.setStroke(new BasicStroke(1.1f));
            s.draw(tube);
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

    /**
     * Retentionsfaktor einer Bande &mdash; ist keiner gesetzt, wird die Bande
     * anhand ihrer Position innerhalb ihrer Spur gleichmäßig verteilt.
     */
    public double rfOf(int index) {
        if (model == null) return 0.5;
        FCapillaryBand b = model.getBand(index);
        if (b == null) return 0.5;
        if (b.hasRf()) return b.getRf();

        int lane = laneOf(index);
        int count = 0, pos = 0;
        for (int i = 0; i < model.getBandCount(); i++) {
            FCapillaryBand o = model.getBand(i);
            if (o == null || laneOf(i) != lane || o.hasRf()) continue;
            if (i == index) pos = count;
            count++;
        }
        if (count <= 1) return 0.5;
        return 0.10 + 0.80 * pos / (double) (count - 1);
    }

    /** Geklemmter Spurindex einer Bande. */
    public int laneOf(int index) {
        if (model == null) return 0;
        FCapillaryBand b = model.getBand(index);
        int max = Math.max(1, model.getLaneCount()) - 1;
        int l = b == null ? 0 : b.getLane();
        return l < 0 ? 0 : (l > max ? max : l);
    }

    /** Darstellungsfarbe einer Bande (Eigenfarbe vor {@link FSolventTint}). */
    public Color colorOf(int index) {
        FCapillaryBand b = model == null ? null : model.getBand(index);
        if (b != null && b.getColor() != null) return b.getColor();
        return tint.colorAt(rfOf(index));
    }

    // ============================================================ Model/Auswahl

    public FChromatographSelectModel getModel() { return model; }

    public void setModel(FChromatographSelectModel m) {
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

    /** Die gewählte Bande oder {@code null}. */
    public FCapillaryBand getSelectedBand() {
        return model == null ? null : model.getBand(model.getSelectedIndex());
    }

    /** Nutzwert der gewählten Bande oder {@code null}. */
    public Object getSelectedValue() {
        FCapillaryBand b = getSelectedBand();
        return b == null ? null : b.getValue();
    }

    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String s) {
        this.placeholder = s == null ? "" : s;
        repaint();
    }

    public void addChromatographSelectListener(FChromatographSelectListener l) {
        if (l != null) listeners.addIfAbsent(l);
    }

    public void removeChromatographSelectListener(FChromatographSelectListener l) {
        listeners.remove(l);
    }

    // ============================================================ Bean-Properties

    public Color getFrontColor() { return frontColor; }
    public void setFrontColor(Color c) { if (c != null) { frontColor = c; refresh(); } }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { if (c != null) { glowColor = c; refresh(); } }

    public Color getAxisColor() { return axisColor; }
    public void setAxisColor(Color c) { if (c != null) { axisColor = c; refresh(); } }

    public Color getTraceColor() { return traceColor; }
    public void setTraceColor(Color c) { if (c != null) { traceColor = c; refresh(); } }

    public Color getElutionColor() { return elutionColor; }
    public void setElutionColor(Color c) { if (c != null) { elutionColor = c; refresh(); } }

    public Color getGlassColor() { return glassColor; }
    public void setGlassColor(Color c) { if (c != null) { glassColor = c; refresh(); } }

    public Color getVeilColor() { return veilColor; }
    public void setVeilColor(Color c) { if (c != null) { veilColor = c; refresh(); } }

    public int getPanelWidth() { return panelWidth; }
    public void setPanelWidth(int v) { panelWidth = clamp(v, 240, 2400); refresh(); }

    public int getColumnHeight() { return columnHeight; }
    public void setColumnHeight(int v) { columnHeight = clamp(v, 80, 1200); refresh(); }

    public int getLaneWidth() { return laneWidth; }
    public void setLaneWidth(int v) { laneWidth = clamp(v, 24, 400); refresh(); }

    public int getLaneGap() { return laneGap; }
    public void setLaneGap(int v) { laneGap = clamp(v, 0, 120); refresh(); }

    /** Breite des Densitogramms; 0 blendet es aus. */
    public int getDensitogramWidth() { return densitogramWidth; }
    public void setDensitogramWidth(int v) { densitogramWidth = clamp(v, 0, 400); refresh(); }

    public int getPanelArc() { return panelArc; }
    public void setPanelArc(int v) { panelArc = clamp(v, 0, 60); refresh(); }

    /** Grundhöhe einer Bande in px (vor Diffusion). */
    public float getBandHeight() { return bandHeight; }
    public void setBandHeight(float v) { bandHeight = Math.max(2f, Math.min(48f, v)); refresh(); }

    /** Eckenradius des geschlossenen Glasfelds. */
    public int getArc() { return arc; }
    public void setArc(int v) { arc = clamp(v, 0, 60); repaint(); }

    public float getVeilAlpha() { return veilAlpha; }
    public void setVeilAlpha(float a) { veilAlpha = clamp01(a); refresh(); }

    public float getSolventAlpha() { return solventAlpha; }
    public void setSolventAlpha(float a) { solventAlpha = clamp01(a); refresh(); }

    public float getBloomAlpha() { return bloomAlpha; }
    public void setBloomAlpha(float a) { bloomAlpha = clamp01(a); refresh(); }

    /** Restdeckkraft herausgefilterter Banden. */
    public float getSmearAlpha() { return smearAlpha; }
    public void setSmearAlpha(float a) { smearAlpha = clamp01(a); refresh(); }

    public float getGlassAlpha() { return glassAlpha; }
    public void setGlassAlpha(float a) { glassAlpha = clamp01(a); refresh(); }

    public FSolventTint getTint() { return tint; }
    public void setTint(FSolventTint t) { if (t != null) { tint = t; refresh(); } }

    public FCapillaryFlow getFlow() { return flow; }
    public void setFlow(FCapillaryFlow f) { if (f != null) { flow = f; refresh(); } }

    /** Dauer einer kompletten Entwicklung in Sekunden. */
    public double getDevelopSeconds() { return developSeconds; }
    public void setDevelopSeconds(double v) {
        developSeconds = v < 0.05 ? 0.05 : (v > 20.0 ? 20.0 : v);
        refresh();
    }

    public boolean isBloomEnabled() { return bloomEnabled; }
    public void setBloomEnabled(boolean b) { bloomEnabled = b; refresh(); }

    public boolean isDensitogramVisible() { return densitogramVisible; }
    public void setDensitogramVisible(boolean b) { densitogramVisible = b; refresh(); }

    public boolean isBubblesVisible() { return bubblesVisible; }
    public void setBubblesVisible(boolean b) { bubblesVisible = b; refresh(); }

    public boolean isRfAxisVisible() { return rfAxisVisible; }
    public void setRfAxisVisible(boolean b) { rfAxisVisible = b; refresh(); }

    public boolean isLaneLabelsVisible() { return laneLabelsVisible; }
    public void setLaneLabelsVisible(boolean b) { laneLabelsVisible = b; refresh(); }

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
        if (popup != null) popup.repaintPanel();
        repaint();
    }

    private static int clamp(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

    private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
