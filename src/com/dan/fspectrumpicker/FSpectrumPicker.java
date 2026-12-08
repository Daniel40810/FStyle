package com.dan.fspectrumpicker;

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
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Auswahlkomponente im F-Stil, die eine {@code JComboBox} durch eine
 * Spektralanalyse ersetzt.
 *
 * <p>Geschlossen ist die Komponente ein schlankes Glasfeld: links der gewählte
 * Wert, rechts ein Mini-Spektrum mit wanderndem Scan-Strich als Indikator. Beim
 * Öffnen legt sich ein Schleier über das Fenster (Overlay in der
 * {@code JLayeredPane}, kein {@code JWindow}) und ein Instrumentenfeld fährt auf.
 * Ein Scan-Balken läuft einmal über den Spektralbalken und <b>entdeckt die
 * Emissionslinien nacheinander</b> &mdash; jede steigt beim Passieren mit
 * Überschwingen auf ihre Intensität. Darunter zeichnet sich synchron die
 * Intensitätskurve auf.</p>
 *
 * <p>Danach filtert Tippen live: nicht passende Linien sinken auf einen
 * Rauschpegel ab. Hover hebt die nächstgelegene Linie hervor und zeigt einen
 * Glas-Chip samt Wellenlängen-Readout; die Auswahl lässt den Scan-Balken auf der
 * Linie einrasten, die dann kurz aufflammt.</p>
 *
 * <pre>{@code
 * FSpectrumPicker p = new FSpectrumPicker();
 * DefaultFSpectrumPickerModel m = new DefaultFSpectrumPickerModel();
 * m.add("Natrium D", "Na", 589.3, 1.00).withDetail("Dublett");
 * m.add("H-alpha",   "Ha", 656.3, 0.82);
 * m.setBands(FSpectrumBand.optical());
 * p.setModel(m);
 * FSpectrumPickerStyler.laboratory().apply(p);
 * }</pre>
 *
 * <p>Tastatur: {@code SPACE}/{@code ENTER}/{@code DOWN} öffnet, Pfeiltasten
 * wechseln die Linie, Buchstaben und Ziffern filtern (Ziffern greifen auch auf
 * die Wellenlänge), {@code ESC} bricht ab.</p>
 *
 * @author com.dan
 */
public class FSpectrumPicker extends JComponent {

    private static final long serialVersionUID = 1L;

    // ============================================================ Daten

    private FSpectrumPickerModel model;
    private String placeholder = "Linie wählen …";

    private final CopyOnWriteArrayList<FSpectrumPickerListener> listeners =
            new CopyOnWriteArrayList<FSpectrumPickerListener>();

    // ============================================================ Farben

    private Color sweepColor = new Color(0xEA, 0xFB, 0xFF);
    private Color glowColor  = new Color(0x00, 0xE5, 0xD0);
    private Color axisColor  = new Color(0x7A, 0xE8, 0xE0);
    private Color traceColor = new Color(0x00, 0xB5, 0xAD);
    private Color lockColor  = new Color(0xFF, 0xD9, 0x6B);
    private Color bandColor  = new Color(0x4F, 0xC3, 0xFF);
    private Color veilColor  = new Color(0x05, 0x0A, 0x10);

    // ============================================================ Geometrie

    private int   panelWidth  = 820;
    private int   barHeight   = 132;
    private int   traceHeight = 74;
    private float lineWidth   = 2.6f;
    private int   panelArc    = 20;
    private int   arc         = 16;

    // ============================================================ Intensitäten

    private float veilAlpha     = 0.82f;
    private float spectrumAlpha = 0.30f;
    private float bloomAlpha    = 0.85f;
    private float bandAlpha     = 0.12f;
    private float noiseAlpha    = 0.14f;

    // ============================================================ Verhalten

    private FSpectrumPalette palette = FSpectrumPalette.SPECTRAL;
    private FSpectrumScale   scale   = FSpectrumScale.VISIBLE;
    private double customMin = 380.0;
    private double customMax = 750.0;

    private double  sweepSeconds     = 1.15;
    private boolean bloomEnabled     = true;
    private boolean traceVisible     = true;
    private boolean bandsVisible     = true;
    private boolean axisVisible      = true;
    private boolean hoverChipVisible = true;
    private boolean alwaysShowLabels = false;
    private boolean typeAheadEnabled = true;
    private boolean animated         = true;

    // ============================================================ Laufzeit

    private transient FSpectrumPickerPopup popup;

    private double hoverProgress;
    private double hoverTarget;
    private double focusProgress;
    private double focusTarget;
    /** Position des wandernden Scan-Strichs im Indikator, 0..1. */
    private double indicatorSweep;

    private transient Timer idleTimer;
    private transient boolean detaching;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            if ("selectedIndex".equals(evt.getPropertyName())) fireSelectionChanged();
            repaint();
        }
    };

    // ============================================================ Konstruktor

    public FSpectrumPicker() {
        setOpaque(false);
        setFocusable(true);
        setPreferredSize(new Dimension(250, 38));
        setModel(new DefaultFSpectrumPickerModel());
        installHandlers();
        startIdleTimer();
    }

    public FSpectrumPicker(String... labels) {
        this();
        setModel(DefaultFSpectrumPickerModel.of(labels));
    }

    private void installHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hoverTarget = 1.0; ensureIdleRunning(); }
            @Override public void mouseExited(MouseEvent e)  { hoverTarget = 0.0; ensureIdleRunning(); }
            @Override public void mousePressed(MouseEvent e) {
                if (!isEnabled()) return;
                requestFocusInWindow();
                if (SwingUtilities.isLeftMouseButton(e)) toggleAnalyzer();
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
                    openAnalyzer();
                    e.consume();
                } else if (k == KeyEvent.VK_ESCAPE) {
                    closeAnalyzer();
                }
            }
        });
    }

    // ============================================================ Öffnen/Schließen

    /** Öffnet das Analysefeld als Overlay und startet den Sweep. */
    public void openAnalyzer() {
        if (isAnalyzerOpen() || model == null || model.getEntryCount() == 0) return;
        popup = new FSpectrumPickerPopup(this);
        if (!popup.attach()) {
            popup = null;
            return;
        }
        for (FSpectrumPickerListener l : listeners) l.analyzerOpened(this);
        repaint();
    }

    /** Schließt das Analysefeld (Abbruch, ohne Auswahländerung). */
    public void closeAnalyzer() {
        if (popup != null) popup.beginClose();
    }

    /** Öffnet oder schließt das Analysefeld. */
    public void toggleAnalyzer() {
        if (isAnalyzerOpen()) closeAnalyzer(); else openAnalyzer();
    }

    /** {@code true}, solange das Overlay sichtbar ist. */
    public boolean isAnalyzerOpen() {
        return popup != null && popup.isLive();
    }

    /** Aktuelle Animationsphase &mdash; nützlich für Tests und Debugging. */
    public FSweepPhase getPhase() {
        return popup == null ? FSweepPhase.CLOSED : popup.getPhase();
    }

    /** Überspringt einen laufenden Sweep und zeigt sofort alle Linien. */
    public void skipSweep() {
        if (popup != null) popup.skipSweep();
    }

    // ---- Rückrufe des Overlays ----

    void popupDetached(FSpectrumPickerPopup p) {
        if (popup == p) popup = null;
        for (FSpectrumPickerListener l : listeners) l.analyzerClosed(this);
        requestFocusInWindow();
        ensureIdleRunning();
        repaint();
    }

    void commitSelection(int index) { setSelectedIndex(index); }

    void fireHover(int index) {
        FSpectralEntry e = model == null ? null : model.getEntry(index);
        for (FSpectrumPickerListener l : listeners) l.lineHovered(this, index, e);
    }

    void fireSweepFinished() {
        for (FSpectrumPickerListener l : listeners) l.sweepFinished(this);
    }

    private void fireSelectionChanged() {
        int i = getSelectedIndex();
        FSpectralEntry e = model == null ? null : model.getEntry(i);
        for (FSpectrumPickerListener l : listeners) l.selectionChanged(this, i, e);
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

        boolean sweeping = animated
                && (hoverProgress > 0.01 || focusProgress > 0.01 || isAnalyzerOpen());
        if (sweeping) {
            indicatorSweep += 0.016;
            if (indicatorSweep > 1.35) indicatorSweep = 0.0;   // kurze Pause am Rand
        }

        repaint();

        if (!sweeping && hoverProgress == hoverTarget && focusProgress == focusTarget) {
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

            // ---- Schlagschatten ----
            g2.setColor(FColors.withAlpha(t.getShadow(), 0.34f));
            g2.fill(new RoundRectangle2D.Float(1.5f, 1.5f + shadow, w - 3f, bodyH, arc, arc));

            // ---- Fokus-Halo als Ring (kein Ausbluten in die Textfläche) ----
            if (focusProgress > 0.01) {
                Area halo = new Area(new RoundRectangle2D.Float(
                        -3.5f, -3.5f, w + 7f, bodyH + 7f, arc + 5, arc + 5));
                halo.subtract(new Area(body));
                g2.setColor(FColors.withAlpha(glowColor, (float) (0.30 * focusProgress)));
                g2.fill(halo);
            }

            // ---- Glasfüllung ----
            Color top = FColors.lighten(t.getGlassBody(), (float) (0.10 + 0.16 * hoverProgress));
            Color bot = FColors.darken(t.getGlassBody(), 0.12f);
            g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(top, t.getGlassFillAlpha() / 255f),
                                          0, bodyH, FColors.withAlpha(bot, 0.55f)));
            g2.fill(body);

            if (hoverProgress > 0.01) {
                g2.setColor(FColors.withAlpha(traceColor, (float) (0.10 * hoverProgress)));
                g2.fill(body);
            }

            // ---- Rand ----
            Color rim = FColors.blend(t.getGlassRim(), axisColor,
                    (float) Math.min(1.0, hoverProgress * 0.7 + focusProgress * 0.6));
            g2.setColor(rim);
            g2.setStroke(new BasicStroke(t.getGeometryConfig().rimStrokeWidth));
            g2.draw(body);

            // ---- Shine ----
            Shape oldClip = g2.getClip();
            g2.clip(body);
            g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(t.getGlassHighlight(), 0.42f),
                                          0, bodyH * 0.55f, FColors.withAlpha(t.getGlassHighlight(), 0f)));
            g2.fill(new RoundRectangle2D.Float(1f, 1f, w - 2f, bodyH * 0.55f, arc, arc));
            g2.setClip(oldClip);

            // ---- Mini-Spektrum als Indikator ----
            int padX = t.getGeometryConfig().padX;
            float stripW = Math.min(72f, Math.max(28f, w * 0.28f));
            float stripH = Math.max(6f, bodyH * 0.42f);
            float stripX = w - padX - stripW;
            float stripY = (bodyH - stripH) / 2f;
            paintMiniSpectrum(g2, stripX, stripY, stripW, stripH);

            // ---- Text ----
            FSpectralEntry sel = getSelectedEntry();
            String text = sel != null ? sel.getLabel() : placeholder;
            Font f = t.getFont(FFontRole.LABEL);
            g2.setFont(f);
            FontMetrics fm = g2.getFontMetrics();
            int textX = padX;
            int maxW = (int) (stripX - 10 - textX);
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

    /** Mini-Spektralbalken mit Marker der Auswahl und wanderndem Scan-Strich. */
    private void paintMiniSpectrum(Graphics2D g2, float x, float y, float w, float h) {
        if (w < 4f || h < 3f) return;
        Graphics2D s = (Graphics2D) g2.create();
        try {
            Shape strip = new RoundRectangle2D.Float(x, y, w, h, 4f, 4f);
            Shape prevClip = s.getClip();
            s.clip(strip);

            // Farbverlauf in Streifen – reicht bei dieser Größe völlig
            int steps = Math.max(8, (int) w);
            for (int i = 0; i < steps; i++) {
                double t = (double) i / (steps - 1);
                s.setColor(FColors.withAlpha(palette.colorAt(t),
                        (float) (0.55 + 0.35 * hoverProgress)));
                float sx = x + (float) i * w / steps;
                s.fill(new java.awt.geom.Rectangle2D.Float(sx, y, w / steps + 1f, h));
            }

            // Marker der aktuellen Auswahl
            FSpectralEntry sel = getSelectedEntry();
            if (sel != null && sel.hasWavelength()) {
                double t = normalize(sel.getWavelength());
                float mx = x + (float) (t * w);
                s.setColor(FColors.withAlpha(lockColor, 0.95f));
                s.setStroke(new BasicStroke(1.8f));
                s.draw(new Line2D.Float(mx, y - 1f, mx, y + h + 1f));
                s.fill(new Ellipse2D.Float(mx - 2.2f, y - 3.2f, 4.4f, 4.4f));
            }

            // Wandernder Scan-Strich (nur wenn animiert)
            if (animated && (hoverProgress > 0.01 || focusProgress > 0.01 || isAnalyzerOpen())) {
                double sp = Math.min(1.0, indicatorSweep);
                float sx = x + (float) (sp * w);
                s.setPaint(new GradientPaint(sx - 9f, 0, FColors.withAlpha(sweepColor, 0f),
                                             sx, 0, FColors.withAlpha(sweepColor, 0.55f)));
                s.fill(new java.awt.geom.Rectangle2D.Float(sx - 9f, y, 9f, h));
                s.setColor(FColors.withAlpha(sweepColor, 0.9f));
                s.setStroke(new BasicStroke(1.2f));
                s.draw(new Line2D.Float(sx, y, sx, y + h));
            }

            // Ursprünglichen Clip wiederherstellen – niemals auf null setzen,
            // sonst kann der Rahmen über die Komponentengrenze hinaus malen.
            s.setClip(prevClip);
            s.setColor(FColors.withAlpha(FTheme.getInstance().getGlassRim(), 0.75f));
            s.setStroke(new BasicStroke(1.1f));
            s.draw(strip);
        } finally {
            s.dispose();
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

    // ============================================================ Skala

    /** Untere Bereichsgrenze der Skala in nm. */
    public double getScaleMin() {
        return scale == FSpectrumScale.CUSTOM ? Math.min(customMin, customMax) : scale.getMin();
    }

    /** Obere Bereichsgrenze der Skala in nm. */
    public double getScaleMax() {
        double lo = getScaleMin();
        double hi = scale == FSpectrumScale.CUSTOM ? Math.max(customMin, customMax) : scale.getMax();
        return hi <= lo ? lo + 1.0 : hi;
    }

    /** Bildet eine Wellenlänge auf die normierte Skalenposition {@code 0..1} ab. */
    public double normalize(double nm) {
        double lo = getScaleMin(), hi = getScaleMax();
        double t = (nm - lo) / (hi - lo);
        return t < 0 ? 0 : (t > 1 ? 1 : t);
    }

    /** Umkehrung von {@link #normalize(double)}. */
    public double denormalize(double t) {
        double lo = getScaleMin(), hi = getScaleMax();
        return lo + (t < 0 ? 0 : (t > 1 ? 1 : t)) * (hi - lo);
    }

    /**
     * Wellenlänge eines Eintrags &mdash; ist keine gesetzt, wird der Eintrag
     * anhand seines Index gleichmäßig über die Skala verteilt.
     */
    public double wavelengthOf(int index) {
        if (model == null) return getScaleMin();
        FSpectralEntry e = model.getEntry(index);
        if (e != null && e.hasWavelength()) return e.getWavelength();
        int n = Math.max(1, model.getEntryCount());
        double t = n == 1 ? 0.5 : (double) index / (n - 1);
        return denormalize(0.06 + 0.88 * t);
    }

    /** Darstellungsfarbe eines Eintrags (Eigenfarbe vor Palette). */
    public Color colorOf(int index) {
        FSpectralEntry e = model == null ? null : model.getEntry(index);
        if (e != null && e.getColor() != null) return e.getColor();
        if (palette == FSpectrumPalette.SPECTRAL) {
            return FSpectrumPalette.colorForWavelength(wavelengthOf(index));
        }
        return palette.colorAt(normalize(wavelengthOf(index)));
    }

    // ============================================================ Model/Auswahl

    public FSpectrumPickerModel getModel() { return model; }

    public void setModel(FSpectrumPickerModel m) {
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

    /** Die gewählte Linie oder {@code null}. */
    public FSpectralEntry getSelectedEntry() {
        return model == null ? null : model.getEntry(model.getSelectedIndex());
    }

    /** Nutzwert der gewählten Linie oder {@code null}. */
    public Object getSelectedValue() {
        FSpectralEntry e = getSelectedEntry();
        return e == null ? null : e.getValue();
    }

    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String s) {
        this.placeholder = s == null ? "" : s;
        repaint();
    }

    public void addSpectrumPickerListener(FSpectrumPickerListener l) {
        if (l != null) listeners.addIfAbsent(l);
    }

    public void removeSpectrumPickerListener(FSpectrumPickerListener l) {
        listeners.remove(l);
    }

    // ============================================================ Bean-Properties

    public Color getSweepColor() { return sweepColor; }
    public void setSweepColor(Color c) { if (c != null) { sweepColor = c; refresh(); } }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { if (c != null) { glowColor = c; refresh(); } }

    public Color getAxisColor() { return axisColor; }
    public void setAxisColor(Color c) { if (c != null) { axisColor = c; refresh(); } }

    public Color getTraceColor() { return traceColor; }
    public void setTraceColor(Color c) { if (c != null) { traceColor = c; refresh(); } }

    public Color getLockColor() { return lockColor; }
    public void setLockColor(Color c) { if (c != null) { lockColor = c; refresh(); } }

    public Color getBandColor() { return bandColor; }
    public void setBandColor(Color c) { if (c != null) { bandColor = c; refresh(); } }

    public Color getVeilColor() { return veilColor; }
    public void setVeilColor(Color c) { if (c != null) { veilColor = c; refresh(); } }

    public int getPanelWidth() { return panelWidth; }
    public void setPanelWidth(int v) { panelWidth = clamp(v, 240, 2400); refresh(); }

    public int getBarHeight() { return barHeight; }
    public void setBarHeight(int v) { barHeight = clamp(v, 40, 600); refresh(); }

    /** Höhe des Intensitätsdiagramms; 0 blendet es aus. */
    public int getTraceHeight() { return traceHeight; }
    public void setTraceHeight(int v) { traceHeight = clamp(v, 0, 400); refresh(); }

    public float getLineWidth() { return lineWidth; }
    public void setLineWidth(float v) { lineWidth = Math.max(0.5f, Math.min(14f, v)); refresh(); }

    public int getPanelArc() { return panelArc; }
    public void setPanelArc(int v) { panelArc = clamp(v, 0, 60); refresh(); }

    /** Eckenradius des geschlossenen Glasfelds. */
    public int getArc() { return arc; }
    public void setArc(int v) { arc = clamp(v, 0, 60); repaint(); }

    public float getVeilAlpha() { return veilAlpha; }
    public void setVeilAlpha(float a) { veilAlpha = clamp01(a); refresh(); }

    public float getSpectrumAlpha() { return spectrumAlpha; }
    public void setSpectrumAlpha(float a) { spectrumAlpha = clamp01(a); refresh(); }

    public float getBloomAlpha() { return bloomAlpha; }
    public void setBloomAlpha(float a) { bloomAlpha = clamp01(a); refresh(); }

    public float getBandAlpha() { return bandAlpha; }
    public void setBandAlpha(float a) { bandAlpha = clamp01(a); refresh(); }

    /** Restdeckkraft herausgefilterter Linien. */
    public float getNoiseAlpha() { return noiseAlpha; }
    public void setNoiseAlpha(float a) { noiseAlpha = clamp01(a); refresh(); }

    public FSpectrumPalette getPalette() { return palette; }
    public void setPalette(FSpectrumPalette p) { if (p != null) { palette = p; refresh(); } }

    public FSpectrumScale getScale() { return scale; }
    public void setScale(FSpectrumScale s) { if (s != null) { scale = s; refresh(); } }

    /** Untere Grenze bei {@link FSpectrumScale#CUSTOM}. */
    public double getCustomMin() { return customMin; }
    public void setCustomMin(double v) { customMin = v; refresh(); }

    /** Obere Grenze bei {@link FSpectrumScale#CUSTOM}. */
    public double getCustomMax() { return customMax; }
    public void setCustomMax(double v) { customMax = v; refresh(); }

    /** Dauer eines kompletten Sweeps in Sekunden. */
    public double getSweepSeconds() { return sweepSeconds; }
    public void setSweepSeconds(double v) {
        sweepSeconds = v < 0.05 ? 0.05 : (v > 12.0 ? 12.0 : v);
        refresh();
    }

    public boolean isBloomEnabled() { return bloomEnabled; }
    public void setBloomEnabled(boolean b) { bloomEnabled = b; refresh(); }

    public boolean isTraceVisible() { return traceVisible; }
    public void setTraceVisible(boolean b) { traceVisible = b; refresh(); }

    public boolean isBandsVisible() { return bandsVisible; }
    public void setBandsVisible(boolean b) { bandsVisible = b; refresh(); }

    public boolean isAxisVisible() { return axisVisible; }
    public void setAxisVisible(boolean b) { axisVisible = b; refresh(); }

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
