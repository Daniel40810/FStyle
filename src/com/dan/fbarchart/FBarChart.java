package com.dan.fbarchart;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;

/**
 * FBarChart – Glas-BarChart im ReagenzglasBar-Stil.
 *
 * Features:
 *  - Beliebig viele Datasets (Gruppen-Balken nebeneinander)
 *  - Sequenziell animiertes Einfahren (Balken für Balken, Dataset für Dataset)
 *  - Custom Glas-Popup bei Hover (Kategorie + Dataset + Wert)
 *  - FScrollBar bei Overflow
 *  - Farbige Glas-Legende (FBarChartLegend)
 *  - setModel() für Datensatz-Wechsel (z.B. via FComboBox)
 *  - Auswahl einer Kategorie per Klick oder {@link #setSelectedCategory(int)};
 *    Klicks meldet ein {@link FBarChartListener}
 *
 * Verwendung:
 *   FBarChart chart = new FBarChart();
 *   chart.setModel(myModel);
 */
public class FBarChart extends JPanel {

    // ── Public style properties ──────────────────────────────────────────────
    public Color  backgroundDark    = new Color(14, 16, 28);
    public Color  glassRim          = new Color(140, 200, 255, 80);
    public Color  gridColor         = new Color(255, 255, 255, 18);
    public Color  axisColor         = new Color(180, 200, 255, 90);
    public Color  labelColor        = new Color(160, 185, 220, 200);
    public Color  valueLabelColor   = new Color(220, 235, 255, 200);
    public Font   axisFont          = new Font("SansSerif", Font.PLAIN, 10);
    public Font   valueFont         = new Font("SansSerif", Font.BOLD,  10);

    public float  barArcRatio       = 0.25f;   // Rundung 0..1
    public float  groupSpacing      = 0.35f;   // Lücke zwischen Gruppen 0..1
    public float  barSpacing        = 0.08f;   // Lücke zwischen Balken in Gruppe
    public boolean showGrid         = true;
    public boolean showValues       = true;
    public boolean animated         = true;
    public float  animationSpeed    = 0.08f;   // Easing 0.01..0.3
    public float  overshootFactor   = 0.12f;
    /**
     * Abstand in Millisekunden, in dem die Balken nacheinander losfahren. 0 (Vorgabe):
     * streng der Reihe nach, jeder Balken wartet, bis sein Vorgänger steht. Bei vielen
     * Balken dauert das lange; ein Wert um 40 lässt sie als Welle einfahren.
     */
    public int    staggerMillis     = 0;
    /**
     * {@code false} (Vorgabe): Die Achse endet beim größten Wert des Models.
     * {@code true}: Sie endet auf einer runden Zahl etwas darüber, mit runden
     * Teilstrichen; über dem höchsten Balken bleibt Platz für seine Zahl.
     * Negative Werte zeichnet das Diagramm in beiden Fällen unter der Nulllinie.
     */
    public boolean niceAxis         = false;
    /** Nur mit {@link #niceAxis}: ganzzahlige Schritte, für Anzahlen (kein „0,5 Objekte“). */
    public boolean integerAxis      = false;
    public int    scrollStepPx      = 40;
    public int    yGridLines        = 5;
    public int    leftMargin        = 52;
    public int    rightMargin       = 12;
    public int    topMargin         = 20;
    public int    bottomMargin      = 36;
    /** Farbe des Lichtbands hinter der gewählten Kategorie. */
    public Color  selectionColor    = new Color(140, 200, 255);
    /** Deckkraft der nicht gewählten Balken, solange eine Kategorie gewählt ist (0..1). */
    public float  unselectedAlpha   = 0.55f;

    // ── Internal state ───────────────────────────────────────────────────────
    private FBarChartModel model;

    // Per-bar animation: displayFill[dataset][category]
    private float[][]  displayFill;
    private float[][]  targetFill;
    private boolean    inOvershoot   = false;
    private int        animSeqDs     = 0;   // which dataset is currently animating
    private int        animSeqCat    = 0;   // which category within that dataset
    private int        staggerElapsed = 0;  // ms seit dem letzten Start eines Balkens (nur mit staggerMillis)

    private Timer      animTimer;
    private final FBarChartPopup popup = new FBarChartPopup();

    // Scrolling
    private int        scrollOffsetX = 0;

    // Hit-test cache (rebuilt every paint)
    private final List<BarHit> hitBoxes = new ArrayList<>();

    private static class BarHit {
        Rectangle rect;
        int dsIndex, catIndex;
        BarHit(Rectangle r, int d, int c) { rect=r; dsIndex=d; catIndex=c; }
    }

    // Auswahl: Index der gewählten Kategorie, -1 = keine
    private int selectedCategory = -1;
    // Spalten der Kategorien aus der letzten Zeichnung: Klicks neben die Balken treffen die Kategorie
    private final List<Rectangle> categoryBoxes = new ArrayList<>();
    private final List<FBarChartListener> listeners = new ArrayList<>();

    // Werteachse der laufenden Zeichnung: Anfang (0 oder darunter), Ende, Zahl der Teilstriche
    private int lastZeroY = -1;
    private double axisMin = 0;
    private double axisMax = 1;
    private int    axisLines = 5;
    // vorgegebener Bereich, den die Achse mindestens umfasst (NaN: nur die Werte zählen)
    private double rangeMin = Double.NaN;
    private double rangeMax = Double.NaN;

    // ── Constructor ──────────────────────────────────────────────────────────
    public FBarChart() {
        setOpaque(true);
        setBackground(backgroundDark);
        setPreferredSize(new Dimension(600, 380));

        // Mouse hover for popup
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)  { handleHover(e.getX(), e.getY()); }
            @Override public void mouseExited(MouseEvent e) { popup.hide(); repaint(); }
            @Override public void mouseClicked(MouseEvent e) { handleClick(e.getX(), e.getY()); }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                scrollOffsetX -= (int)(e.getPreciseWheelRotation() * scrollStepPx);
                clampScroll();
                repaint();
            }
        };
        addMouseMotionListener(ma);
        addMouseListener(ma);
        addMouseWheelListener(ma);

        // Master animation timer (16 ms)
        animTimer = new Timer(16, e -> {
            boolean repaintNeeded = false;
            if (animated && displayFill != null) repaintNeeded |= tickAnimation();
            repaintNeeded |= popup.tick();
            if (repaintNeeded) repaint();
        });
        animTimer.start();
    }

    // ── Model ────────────────────────────────────────────────────────────────
    public FBarChartModel getModel() { return model; }

    public void setModel(FBarChartModel model) {
        this.model = model;
        scrollOffsetX = 0;
        selectedCategory = -1;
        hitBoxes.clear();
        categoryBoxes.clear();
        rebuildAnimArrays();
        repaint();
    }

    private void rebuildAnimArrays() {
        if (model == null) { displayFill = null; targetFill = null; return; }
        int dsCount  = model.getDatasets().size();
        int catCount = model.getCategoryNames().length;
        displayFill  = new float[dsCount][catCount];
        targetFill   = new float[dsCount][catCount];
        // all bars start at 0, animate sequentially
        animSeqDs  = 0;
        animSeqCat = 0;
        staggerElapsed = 0;
        if (animated) {
            // targets start at 0 – sequential trigger sets them
            triggerNextBar();
        } else {
            for (int d = 0; d < dsCount; d++)
                for (int c = 0; c < catCount; c++) {
                    targetFill[d][c]  = 1f;
                    displayFill[d][c] = 1f;
                }
        }
    }

    /**
     * Beendet das Einfahren sofort: Alle Balken stehen in voller Höhe. Gedacht
     * für den Augenblick, in dem die Komponente als Bild gemalt wird.
     */
    public void finishAnimation() {
        if (model == null || displayFill == null) return;
        for (int d = 0; d < displayFill.length; d++)
            for (int c = 0; c < displayFill[d].length; c++) {
                targetFill[d][c]  = 1f;
                displayFill[d][c] = 1f;
            }
        animSeqDs  = displayFill.length;   // die Reihenfolge ist durch
        animSeqCat = 0;
        repaint();
    }

    private void triggerNextBar() {
        if (model == null || displayFill == null) return;
        int dsCount  = model.getDatasets().size();
        int catCount = model.getCategoryNames().length;
        if (animSeqDs < dsCount && animSeqCat < catCount) {
            targetFill[animSeqDs][animSeqCat] = 1f + overshootFactor;
            inOvershoot = true;
        }
    }

    private boolean tickAnimation() {
        if (model == null || displayFill == null) return false;
        int dsCount  = model.getDatasets().size();
        int catCount = model.getCategoryNames().length;
        boolean changed = false;

        // Welle: der nächste Balken fährt nach staggerMillis los, ohne auf den Vorgänger zu warten
        if (staggerMillis > 0 && animSeqDs < dsCount) {
            staggerElapsed += 16;
            while (staggerElapsed >= staggerMillis && animSeqDs < dsCount) {
                staggerElapsed -= staggerMillis;
                animSeqCat++;
                if (animSeqCat >= catCount) { animSeqCat = 0; animSeqDs++; }
                triggerNextBar();
                changed = true;
            }
        }

        // Advance all bars that have been triggered (target > 0)
        for (int d = 0; d < dsCount; d++) {
            for (int c = 0; c < catCount; c++) {
                float t = targetFill[d][c];
                if (t == 0f) continue;
                float cur = displayFill[d][c];
                float next = cur + (t - cur) * animationSpeed;
                if (Math.abs(next - t) < 0.004f) next = t;
                if (next != cur) { displayFill[d][c] = next; changed = true; }

                // When overshoot bar reaches target → settle to 1.0 and trigger next
                if (next >= t && t > 1.0f) {
                    targetFill[d][c] = 1.0f;  // settle phase
                }
                // When settled bar is done → trigger next bar in sequence
                boolean isCurrentSeq = staggerMillis <= 0 && (d == animSeqDs && c == animSeqCat);
                if (isCurrentSeq && Math.abs(next - 1.0f) < 0.005f && targetFill[d][c] == 1.0f) {
                    displayFill[d][c] = 1.0f;
                    // advance sequence
                    animSeqCat++;
                    if (animSeqCat >= catCount) { animSeqCat = 0; animSeqDs++; }
                    triggerNextBar();
                }
            }
        }
        return changed;
    }

    // ── Scrolling ────────────────────────────────────────────────────────────
    private void clampScroll() {
        int maxScroll = Math.max(0, computeContentWidth() - (getWidth() - leftMargin - rightMargin));
        scrollOffsetX = Math.max(0, Math.min(scrollOffsetX, maxScroll));
    }

    private int computeContentWidth() {
        if (model == null) return 0;
        int cats = model.getCategoryNames().length;
        int ds   = model.getDatasets().size();
        if (cats == 0 || ds == 0) return 0;
        int availW = getWidth() - leftMargin - rightMargin;
        // Same formula as paint – estimate group width
        float catW = availW / (float) cats;
        return (int)(catW * cats);
    }

    // ── Painting ─────────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,    RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        int W = getWidth(), H = getHeight();

        // Background
        g2.setColor(backgroundDark);
        g2.fillRect(0, 0, W, H);

        // Glass rim border
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(0, 0, W - 1, H - 1);

        // Subtle inner glow top
        g2.setPaint(new GradientPaint(0, 0, new Color(100, 160, 255, 18), 0, H / 3, new Color(0,0,0,0)));
        g2.fillRect(0, 0, W, H / 3);

        if (model == null || model.getDatasets().isEmpty()) {
            g2.setColor(labelColor);
            g2.setFont(axisFont);
            String msg = "Kein Modell gesetzt – chart.setModel(model) aufrufen";
            int tw = g2.getFontMetrics().stringWidth(msg);
            g2.drawString(msg, (W - tw) / 2, H / 2);
            g2.dispose();
            return;
        }

        int chartX = leftMargin;
        int chartY = topMargin;
        int chartW = W - leftMargin - rightMargin;
        int chartH = H - topMargin - bottomMargin;

        computeAxis();
        paintGrid(g2, chartX, chartY, chartW, chartH);
        paintBars(g2, chartX, chartY, chartW, chartH);
        paintAxes(g2, chartX, chartY, chartW, chartH);
        paintScrollIndicator(g2, chartX, chartY + chartH + 4, chartW);

        // Popup on top
        popup.paint(g2, W, H);

        g2.dispose();
    }

    /**
     * Legt die Werteachse fest. Sie beginnt bei null; gibt es negative Werte,
     * reicht sie bis zum kleinsten hinunter und die Balken wachsen von der
     * Nulllinie aus nach oben und nach unten.
     */
    private void computeAxis() {
        double min = 0, max = 0;
        for (FBarChartDataset ds : model.getDatasets()) {
            for (int i = 0; i < ds.getValueCount(); i++) {
                min = Math.min(min, ds.getValue(i));
                max = Math.max(max, ds.getValue(i));
            }
        }
        if (!Double.isNaN(rangeMin)) min = Math.min(min, rangeMin);
        if (!Double.isNaN(rangeMax)) max = Math.max(max, rangeMax);
        int lines = Math.max(1, yGridLines);
        if (!niceAxis) {
            axisMin = min;
            axisMax = Math.max(Math.max(model.getMaxValue(), max), min + 1e-9);
            if (min < 0 && max <= 0) axisMax = 0;   // nur negative Werte: Die Achse endet an der Nulllinie
            axisLines = lines;
            return;
        }
        double span = (max - min) * 1.06;
        if (!(span > 0)) span = 1;
        double raw = span / lines;
        double pow = Math.pow(10, Math.floor(Math.log10(raw)));
        double f = raw / pow;
        double[] nice = {1, 1.2, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10};
        double step = 10 * pow;
        for (double c : nice) { if (f <= c) { step = c * pow; break; } }
        if (integerAxis) step = Math.max(1, Math.ceil(step));
        // unter null so viele Schritte wie nötig, darüber der Rest; reicht das nicht, kommen Schritte dazu
        int below = min < 0 ? (int) Math.ceil(-min / step - 1e-9) : 0;
        // ganzzahlig: nicht auf fünf Linien strecken, sonst stünde ein einzelnes Objekt bei einem Fünftel
        int above = Math.max(max > 0 ? (int) Math.ceil(max * 1.04 / step - 1e-9) : 0, integerAxis ? 1 : lines - below);
        if (max <= 0) above = min < 0 ? 0 : lines;
        axisMin = -below * step;
        axisMax = above * step;
        axisLines = Math.max(1, below + above);
    }

    /** Bildhöhe eines Werts auf der Achse der laufenden Zeichnung. */
    private double valueY(double v, int cy, int ch) {
        return cy + ch * (axisMax - v) / (axisMax - axisMin);
    }

    private void paintGrid(Graphics2D g2, int cx, int cy, int cw, int ch) {
        if (!showGrid) return;
        g2.setColor(gridColor);
        g2.setStroke(new BasicStroke(0.7f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                0, new float[]{4, 4}, 0));
        // in einer flachen Fläche stünden die Zahlen übereinander: dann nur jede zweite (dritte …)
        g2.setFont(axisFont);
        double gap = ch / (double) Math.max(1, axisLines);
        int every = Math.max(1, (int) Math.ceil((g2.getFontMetrics().getAscent() + 3) / Math.max(1, gap)));
        for (int i = 0; i <= axisLines; i++) {
            int gy = cy + ch - (int)(ch * i / (double) axisLines);
            g2.drawLine(cx, gy, cx + cw, gy);
            if (i % every != 0) {
                continue;
            }
            // Y axis label
            double labelVal = axisMin + (axisMax - axisMin) * i / axisLines;
            if (Math.abs(labelVal) < (axisMax - axisMin) * 1e-9) labelVal = 0;
            String lbl = formatValue(labelVal);
            g2.setFont(axisFont);
            g2.setColor(labelColor);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(lbl, cx - fm.stringWidth(lbl) - 4, gy + fm.getAscent() / 2 - 1);
            g2.setColor(gridColor);
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintBars(Graphics2D g2, int cx, int cy, int cw, int ch) {
        List<FBarChartDataset> datasets = model.getDatasets();
        String[] cats = model.getCategoryNames();
        int catCount = cats.length;
        int dsCount  = datasets.size();
        if (catCount == 0 || dsCount == 0) return;

        int zeroY     = (int) Math.round(valueY(0, cy, ch));
        lastZeroY     = zeroY;
        float catW    = cw / (float) catCount;
        float groupW  = catW * (1f - groupSpacing);
        float barW    = (groupW - barSpacing * (dsCount - 1)) / dsCount;

        hitBoxes.clear();
        categoryBoxes.clear();
        int selected = selectedCategory < catCount ? selectedCategory : -1;

        // Clip to chart area (hide scrolled content); narrows the given clip, never replaces it (scroll panes)
        Shape oldClip = g2.getClip();
        g2.clipRect(cx, cy, cw, ch + bottomMargin);
        Composite solid = g2.getComposite();
        Composite faded = AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                Math.max(0.05f, Math.min(1f, unselectedAlpha)));

        for (int c = 0; c < catCount; c++) {
            float groupX = cx + c * catW + catW * groupSpacing / 2f - scrollOffsetX;
            int bandX = (int)(cx + c * catW - scrollOffsetX);
            int bandW = Math.max(1, (int)(cx + (c + 1) * catW - scrollOffsetX) - bandX);
            categoryBoxes.add(new Rectangle(bandX, cy, bandW, ch + bottomMargin));
            boolean isSelected = c == selected;
            if (isSelected) paintSelectionBand(g2, bandX, cy, bandW, ch);

            // Category label: gekürzt, damit Nachbarn sich nicht überschreiben
            g2.setFont(isSelected ? axisFont.deriveFont(Font.BOLD) : axisFont);
            g2.setColor(isSelected ? valueLabelColor : labelColor);
            FontMetrics fm = g2.getFontMetrics();
            String catLabel = fitLabel(cats[c], fm, bandW - 4);
            int lx = bandX + (bandW - fm.stringWidth(catLabel)) / 2;
            g2.drawString(catLabel, lx, cy + ch + fm.getAscent() + 4);

            g2.setComposite(selected >= 0 && !isSelected ? faded : solid);
            // die Zahlen kommen nach allen Balken der Kategorie, damit kein Nachbar sie überdeckt
            String[] labelText = new String[dsCount];
            int[] labelX = new int[dsCount];
            int[] labelY = new int[dsCount];
            boolean[] labelInside = new boolean[dsCount];
            for (int d = 0; d < dsCount; d++) {
                FBarChartDataset ds = datasets.get(d);
                float fill = (displayFill != null && d < displayFill.length && c < displayFill[d].length)
                        ? Math.min(displayFill[d][c], 1.0f) : 1f;

                double rawVal = ds.getValue(c);
                boolean down = rawVal < 0;
                int barH  = (int)(ch * (Math.abs(rawVal) / (axisMax - axisMin)) * fill);
                int barX  = (int)(groupX + d * (barW + barSpacing));
                int barY  = down ? zeroY : zeroY - barH;   // negative Balken hängen unter der Nulllinie
                int arc   = Math.max(2, (int)(barW * barArcRatio));

                if (barH < 2) continue;

                paintSingleBar(g2, barX, barY, (int)barW, barH, arc, ds.getColor());

                // Value label – outside (above bar) wenn Platz da, sonst innen oben
                // die gewählte Kategorie zeigt ihre Werte auch dann, wenn showValues aus ist
                if ((showValues || isSelected) && fill >= 0.95f) {
                    g2.setFont(valueFont);
                    String vLabel = formatValue(rawVal);
                    FontMetrics vfm = g2.getFontMetrics();
                    int vlx = barX + ((int)barW - vfm.stringWidth(vLabel)) / 2;
                    int outsideY = down ? barY + barH + vfm.getAscent() + 2 : barY - 3;
                    boolean fitsOutside = down ? outsideY <= cy + ch : outsideY - vfm.getHeight() >= cy;
                    if (fitsOutside) {
                        // Außen: über dem Balken, bei negativen Werten darunter
                        labelText[d] = vLabel;
                        labelX[d] = vlx;
                        labelY[d] = outsideY;
                    } else if (barH >= vfm.getHeight() + 6) {
                        // Innen am Ende des Balkens – weißlich, damit auf dem Balken lesbar
                        labelText[d] = vLabel;
                        labelX[d] = vlx;
                        labelY[d] = down ? barY + barH - 5 : barY + vfm.getAscent() + 4;
                        labelInside[d] = true;
                    }
                    // Wenn Balken zu klein und kein Platz außen: kein Label (kein Abschneiden)
                }

                // Hit box (screen coords)
                hitBoxes.add(new BarHit(new Rectangle(barX, barY, (int)barW, barH), d, c));
            }
            g2.setFont(valueFont);
            for (int d = 0; d < dsCount; d++) {
                if (labelText[d] == null) continue;
                if (!labelInside[d]) {
                    // ein dunkler Saum hält die Zahl lesbar, wo sie in den Nachbarbalken ragt
                    g2.setColor(new Color(0, 0, 0, 150));
                    g2.drawString(labelText[d], labelX[d] + 1, labelY[d] + 1);
                }
                g2.setColor(labelInside[d] ? new Color(255, 255, 255, 210) : valueLabelColor);
                g2.drawString(labelText[d], labelX[d], labelY[d]);
            }
            g2.setComposite(solid);
        }

        g2.setClip(oldClip);
    }

    /** Lichtband hinter der gewählten Kategorie: unten kräftig, nach oben auslaufend. */
    private void paintSelectionBand(Graphics2D g2, int bx, int by, int bw, int bh) {
        Color c = selectionColor;
        g2.setPaint(new GradientPaint(bx, by, new Color(c.getRed(), c.getGreen(), c.getBlue(), 6),
                bx, by + bh, new Color(c.getRed(), c.getGreen(), c.getBlue(), 58)));
        g2.fillRect(bx, by, bw, bh);
        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 70));
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(bx, by, bx, by + bh);
        g2.drawLine(bx + bw - 1, by, bx + bw - 1, by + bh);
        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 220));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(bx + 1, by + bh, bx + bw - 2, by + bh);
        g2.setStroke(new BasicStroke(1f));
    }

    /** Kürzt eine Beschriftung mit Auslassungszeichen auf die verfügbare Breite. */
    private static String fitLabel(String text, FontMetrics fm, int maxWidth) {
        String t = text == null ? "" : text;
        if (maxWidth <= 0 || fm.stringWidth(t) <= maxWidth) return maxWidth <= 0 ? "" : t;
        int n = t.length();
        while (n > 1 && fm.stringWidth(t.substring(0, n) + "\u2026") > maxWidth) n--;
        return fm.stringWidth(t.substring(0, n) + "\u2026") <= maxWidth ? t.substring(0, n) + "\u2026" : "";
    }

    private void paintSingleBar(Graphics2D g2, int bx, int by, int bw, int bh, int arc,
                                 Color base) {
        // 1. Shadow
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fillRoundRect(bx + 2, by + 3, bw, bh, arc, arc);

        // 2. Gradient body
        Color light = base.brighter();
        Color dark  = blend(base, Color.BLACK, 0.45f);
        g2.setPaint(new GradientPaint(bx, by, light, bx, by + bh, dark));
        g2.fillRoundRect(bx, by, bw, bh, arc, arc);

        // 3. Highlight shine stripe (left third, top 55%)
        int shineW = Math.max(2, bw / 4);
        g2.setColor(new Color(255, 255, 255, 55));
        g2.fillRoundRect(bx + 2, by + 2, shineW, (int)(bh * 0.55), arc, arc);

        // 4. Glass rim
        g2.setColor(new Color(140, 200, 255, 90));
        g2.setStroke(new BasicStroke(0.8f));
        g2.drawRoundRect(bx, by, bw - 1, bh - 1, arc, arc);

        // 5. Top edge highlight
        g2.setColor(new Color(255, 255, 255, 100));
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine(bx + arc / 2, by + 1, bx + bw - arc / 2, by + 1);
    }

    private void paintAxes(Graphics2D g2, int cx, int cy, int cw, int ch) {
        g2.setColor(axisColor);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine(cx, cy, cx, cy + ch);           // Y axis
        int zeroY = (int) Math.round(valueY(0, cy, ch));
        g2.drawLine(cx, zeroY, cx + cw, zeroY);     // X axis: die Nulllinie
        if (zeroY < cy + ch - 1) {
            // unter null gibt es Werte: der untere Rand als feine Linie
            g2.setColor(new Color(axisColor.getRed(), axisColor.getGreen(), axisColor.getBlue(), axisColor.getAlpha() / 3));
            g2.drawLine(cx, cy + ch, cx + cw, cy + ch);
        }
    }

    private void paintScrollIndicator(Graphics2D g2, int cx, int iy, int cw) {
        int total = computeContentWidth();
        if (total <= cw) return;
        // Thin scroll track
        g2.setColor(new Color(255,255,255,18));
        g2.fillRoundRect(cx, iy + bottomMargin - 8, cw, 4, 2, 2);
        float ratio   = cw / (float) total;
        float thumbW  = Math.max(20, cw * ratio);
        float thumbX  = cx + scrollOffsetX / (float)(total - cw) * (cw - thumbW);
        g2.setPaint(new GradientPaint(thumbX, iy, new Color(0x00B5AD, false),
                thumbX + thumbW, iy, new Color(0x8B0024, false)));
        g2.fillRoundRect((int)thumbX, iy + bottomMargin - 8, (int)thumbW, 4, 2, 2);
    }

    // ── Hover ────────────────────────────────────────────────────────────────
    private void handleHover(int mx, int my) {
        for (BarHit hit : hitBoxes) {
            if (hit.rect.contains(mx, my)) {
                FBarChartDataset ds = model.getDatasets().get(hit.dsIndex);
                String cat = model.getCategoryNames()[hit.catIndex];
                popup.show(hit.rect.x + hit.rect.width / 2, hit.rect.y - 4,
                        ds.getName(), cat, ds.getValue(hit.catIndex), ds.getColor());
                repaint();
                return;
            }
        }
        popup.hide();
        repaint();
    }

    // ── Auswahl ──────────────────────────────────────────────────────────────
    private void handleClick(int mx, int my) {
        if (model == null) return;
        int ds = -1, cat = -1;
        for (BarHit hit : hitBoxes) {
            if (hit.rect.contains(mx, my)) { ds = hit.dsIndex; cat = hit.catIndex; break; }
        }
        if (cat < 0) {
            for (int i = 0; i < categoryBoxes.size(); i++) {
                if (categoryBoxes.get(i).contains(mx, my)) { cat = i; break; }
            }
        }
        selectedCategory = cat;   // ein Klick ins Leere hebt die Auswahl auf
        repaint();
        for (FBarChartListener l : new ArrayList<>(listeners)) {
            l.barSelected(this, ds, cat);
        }
    }

    /** Index der gewählten Kategorie oder -1. */
    public int getSelectedCategory() { return selectedCategory; }

    /**
     * Wählt eine Kategorie; -1 hebt die Auswahl auf. Die Zuhörer erfahren davon
     * nichts: Sie hören nur auf Klicks, damit sich gekoppelte Ansichten nicht
     * gegenseitig aufschaukeln.
     */
    public void setSelectedCategory(int index) {
        int n = model == null ? 0 : model.getCategoryNames().length;
        int next = index >= 0 && index < n ? index : -1;
        if (next != selectedCategory) {
            selectedCategory = next;
            repaint();
        }
    }

    public void addFBarChartListener(FBarChartListener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    public void removeFBarChartListener(FBarChartListener l) {
        listeners.remove(l);
    }

    /**
     * Fläche einer Kategorie-Spalte aus der letzten Zeichnung (Balken samt
     * Beschriftung) oder {@code null}, solange noch nichts gezeichnet ist.
     */
    public Rectangle getCategoryBounds(int categoryIndex) {
        return categoryIndex >= 0 && categoryIndex < categoryBoxes.size()
                ? new Rectangle(categoryBoxes.get(categoryIndex)) : null;
    }

    /**
     * Bildhöhe der Nulllinie aus der letzten Zeichnung oder -1, solange noch
     * nichts gezeichnet ist. Ohne negative Werte ist sie der untere Rand der
     * Zeichenfläche.
     */
    public int getZeroLineY() { return lastZeroY; }

    /** Unteres Ende der Werteachse aus der letzten Zeichnung: 0 oder, bei negativen Werten, darunter. */
    public double getAxisMinimum() { return axisMin; }

    /** Oberes Ende der Werteachse aus der letzten Zeichnung. */
    public double getAxisMaximum() { return axisMax; }

    /**
     * Ein Bereich, den die Werteachse mindestens umfasst, auch wenn die Werte
     * ihn nicht erreichen: Mehrere Diagramme mit demselben Bereich bekommen
     * dieselbe Achse und lassen sich vergleichen. {@code NaN} hebt eine Grenze auf.
     */
    public void setAxisRange(double min, double max) {
        rangeMin = min;
        rangeMax = max;
        repaint();
    }

    /** Untere Grenze des vorgegebenen Bereichs oder {@code NaN}. */
    public double getAxisRangeMinimum() { return rangeMin; }

    /** Obere Grenze des vorgegebenen Bereichs oder {@code NaN}. */
    public double getAxisRangeMaximum() { return rangeMax; }

    /** Test-Hook: derselbe Weg wie ein Mausklick. */
    public void simulateClickForTest(int x, int y) { handleClick(x, y); }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private static Color blend(Color a, Color b, float t) {
        int r = (int)(a.getRed()   + (b.getRed()   - a.getRed())   * t);
        int gr= (int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl= (int)(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t);
        return new Color(clamp(r), clamp(gr), clamp(bl));
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    private static String formatValue(double v) {
        if (v == (long) v) return String.valueOf((long) v);
        return String.format("%.1f", v);
    }

    // ── JavaBean accessors ───────────────────────────────────────────────────
    public boolean isAnimated()                { return animated; }
    public void    setAnimated(boolean b)      { animated = b; if (!b && animTimer.isRunning()) animTimer.stop(); else if (b && !animTimer.isRunning()) animTimer.start(); }

    public Color  getBackgroundDark()          { return backgroundDark; }
    public void   setBackgroundDark(Color c)   { backgroundDark = c; repaint(); }

    public Color  getGlassRim()                { return glassRim; }
    public void   setGlassRim(Color c)         { glassRim = c; repaint(); }

    public Color  getGridColor()               { return gridColor; }
    public void   setGridColor(Color c)        { gridColor = c; repaint(); }

    public Color  getLabelColor()              { return labelColor; }
    public void   setLabelColor(Color c)       { labelColor = c; repaint(); }

    public boolean isShowGrid()                { return showGrid; }
    public void    setShowGrid(boolean b)      { showGrid = b; repaint(); }

    public boolean isShowValues()              { return showValues; }
    public void    setShowValues(boolean b)    { showValues = b; repaint(); }

    public float  getBarArcRatio()             { return barArcRatio; }
    public void   setBarArcRatio(float v)      { barArcRatio = Math.max(0f, Math.min(1f, v)); repaint(); }

    public float  getGroupSpacing()            { return groupSpacing; }
    public void   setGroupSpacing(float v)     { groupSpacing = Math.max(0f, Math.min(0.9f, v)); repaint(); }

    public float  getAnimationSpeed()          { return animationSpeed; }
    public void   setAnimationSpeed(float v)   { animationSpeed = Math.max(0.01f, Math.min(0.3f, v)); }

    public float  getOvershootFactor()         { return overshootFactor; }
    public void   setOvershootFactor(float v)  { overshootFactor = Math.max(0f, Math.min(0.3f, v)); }

    public boolean isNiceAxis()                { return niceAxis; }
    public void    setNiceAxis(boolean b)      { niceAxis = b; repaint(); }

    public boolean isIntegerAxis()             { return integerAxis; }
    public void    setIntegerAxis(boolean b)   { integerAxis = b; repaint(); }

    public int    getStaggerMillis()           { return staggerMillis; }
    public void   setStaggerMillis(int ms)     { staggerMillis = Math.max(0, ms); }

    public Color  getSelectionColor()          { return selectionColor; }
    public void   setSelectionColor(Color c)   { if (c != null) { selectionColor = c; repaint(); } }

    public Color  getAxisColor()               { return axisColor; }
    public void   setAxisColor(Color c)        { axisColor = c; repaint(); }

    public Color  getValueLabelColor()         { return valueLabelColor; }
    public void   setValueLabelColor(Color c)  { valueLabelColor = c; repaint(); }

    /** Farb-Schema propagieren (analog zu FTree). */
    public void setColorScheme(Color top, Color bottom) {
        // Wird primär von der Demo genutzt – hier als Tint auf backgroundDark
        backgroundDark = blend(top, Color.BLACK, 0.88f);
        glassRim       = new Color(top.getRed(), top.getGreen(), top.getBlue(), 80);
        repaint();
    }
}
