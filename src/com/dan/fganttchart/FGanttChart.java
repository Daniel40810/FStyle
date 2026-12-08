package com.dan.fganttchart;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * FGanttChart — Projekt-Timeline im F-Stil (Laboratory Dark Look).
 *
 * Rendert {@link FGanttChartModel}-Tasks als Glas-Balken mit Liquid-Fortschritt,
 * Zeitachsen-Kopfzeile (Tage/Wochen/Monate), Wochenend-Schattierung, "Heute"-Linie,
 * Meilenstein-Rauten, Finish-to-Start-Abhaengigkeitspfeilen und Reveal-Animation
 * (Balken wachsen von links ein). Hover zeigt ein Glas-Popup direkt auf der Canvas.
 * Theme-gebunden ueber {@link FTheme.ThemeListener}.
 */
public class FGanttChart extends JComponent implements FTheme.ThemeListener {

    // ------------------------------------------------------------------
    // Oeffentliche Stil-Felder (Chart-Konvention)
    // ------------------------------------------------------------------
    public Color backgroundDark = new Color(0x10, 0x16, 0x1E);
    public Color gridColor      = new Color(255, 255, 255, 20);
    public Color weekendColor   = new Color(255, 255, 255, 10);
    public Color glassRim       = new Color(140, 200, 255, 160);
    public Color labelColor     = new Color(235, 240, 248);
    public Color mutedColor     = new Color(150, 165, 185);
    public Color todayColor     = new Color(0xFF, 0x6B, 0x4A);
    public Color depLineColor   = new Color(170, 190, 215, 170);

    public Font headerFont = new Font("Segoe UI", Font.BOLD, 11);
    public Font labelFont  = new Font("Segoe UI", Font.PLAIN, 12);

    private int labelColumnWidth = 190;
    private int headerHeight = 44;
    private int rowHeight = 34;
    private int barPad = 6;                // vertikaler Abstand Balken <-> Zeile
    private int laneIndent = 14;           // Einrueckung pro Lane-Ebene

    // ------------------------------------------------------------------
    // Model & View-Zustand
    // ------------------------------------------------------------------
    private FGanttChartModel model = new DefaultFGanttChartModel();
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            startReveal();
        }
    };

    private FGanttTimeScale timeScale = FGanttTimeScale.DAYS;
    private double dayWidth = 26.0;        // Pixel pro Tag (DAYS-Basis)

    private boolean showWeekends = true;
    private boolean showToday = true;
    private boolean showProgress = true;
    private boolean showDependencies = true;
    private boolean showGrid = true;
    private boolean animated = true;
    private float animationSpeed = 0.16f;
    private float overshootFactor = 0.06f;

    private LocalDate todayDate = LocalDate.now();

    // ------------------------------------------------------------------
    // Animation (ein Timer)
    // ------------------------------------------------------------------
    private final Timer timer;
    private float revealProgress = 1f;
    private float hoverProgress = 0f;

    // ------------------------------------------------------------------
    // Interaktion
    // ------------------------------------------------------------------
    private FGanttTask hoverTask;
    private Point hoverPoint;

    // ------------------------------------------------------------------
    // Konstruktor
    // ------------------------------------------------------------------
    public FGanttChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(720, 400));

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e.getPoint());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverTask != null) {
                    hoverTask = null;
                    ensureRunning();
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        model.addPropertyChangeListener(modelListener);
        applyTheme(FTheme.getInstance());
    }

    // ------------------------------------------------------------------
    // Theme-Binding
    // ------------------------------------------------------------------
    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(this);
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(this);
        timer.stop();
        super.removeNotify();
    }

    @Override
    public void themeChanged(FTheme theme) {
        applyTheme(theme);
        repaint();
    }

    private void applyTheme(FTheme t) {
        if (t == null) {
            return;
        }
        backgroundDark = t.getBackground();
        glassRim       = t.getGlassRim();
        labelColor     = t.getText();
        mutedColor     = t.getTextMuted();
        gridColor      = FColors.withAlpha(t.getText(), 20);
        weekendColor   = FColors.withAlpha(t.getText(), 10);
        depLineColor   = FColors.withAlpha(t.getText(), 150);
    }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------
    public FGanttChartModel getModel() {
        return model;
    }

    public void setModel(FGanttChartModel newModel) {
        if (newModel == null || newModel == model) {
            return;
        }
        model.removePropertyChangeListener(modelListener);
        model = newModel;
        model.addPropertyChangeListener(modelListener);
        startReveal();
        revalidate();
    }

    // ------------------------------------------------------------------
    // JavaBean-Properties
    // ------------------------------------------------------------------
    public FGanttTimeScale getTimeScale()            { return timeScale; }
    public void setTimeScale(FGanttTimeScale s)      { if (s != null) { timeScale = s; revalidate(); repaint(); } }

    public double getDayWidth()                      { return dayWidth; }
    public void setDayWidth(double w)                { dayWidth = Math.max(2.0, w); revalidate(); repaint(); }

    public int getLabelColumnWidth()                 { return labelColumnWidth; }
    public void setLabelColumnWidth(int w)           { labelColumnWidth = Math.max(0, w); revalidate(); repaint(); }

    public int getRowHeight()                        { return rowHeight; }
    public void setRowHeight(int h)                  { rowHeight = Math.max(16, h); revalidate(); repaint(); }

    public boolean isShowWeekends()                  { return showWeekends; }
    public void setShowWeekends(boolean b)           { showWeekends = b; repaint(); }

    public boolean isShowToday()                     { return showToday; }
    public void setShowToday(boolean b)              { showToday = b; repaint(); }

    public boolean isShowProgress()                  { return showProgress; }
    public void setShowProgress(boolean b)           { showProgress = b; repaint(); }

    public boolean isShowDependencies()              { return showDependencies; }
    public void setShowDependencies(boolean b)       { showDependencies = b; repaint(); }

    public boolean isShowGrid()                      { return showGrid; }
    public void setShowGrid(boolean b)               { showGrid = b; repaint(); }

    public boolean isAnimated()                      { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (!b) {
            revealProgress = 1f;
            timer.stop();
            repaint();
        }
    }

    public float getAnimationSpeed()                 { return animationSpeed; }
    public void setAnimationSpeed(float s)           { animationSpeed = Math.max(0.02f, Math.min(0.9f, s)); }

    public float getOvershootFactor()                { return overshootFactor; }
    public void setOvershootFactor(float f)          { overshootFactor = Math.max(0f, Math.min(0.30f, f)); }

    public LocalDate getTodayDate()                  { return todayDate; }
    public void setTodayDate(LocalDate d)            { if (d != null) { todayDate = d; repaint(); } }

    public Color getBackgroundDark()                 { return backgroundDark; }
    public void setBackgroundDark(Color c)           { if (c != null) { backgroundDark = c; repaint(); } }

    public Color getGlassRim()                       { return glassRim; }
    public void setGlassRim(Color c)                 { if (c != null) { glassRim = c; repaint(); } }

    public Color getTodayColor()                     { return todayColor; }
    public void setTodayColor(Color c)               { if (c != null) { todayColor = c; repaint(); } }

    public Color getLabelColor()                     { return labelColor; }
    public void setLabelColor(Color c)               { if (c != null) { labelColor = c; repaint(); } }

    // ------------------------------------------------------------------
    // Preferred Size aus Datenmenge
    // ------------------------------------------------------------------
    @Override
    public Dimension getPreferredSize() {
        LocalDate s = model.getRangeStart();
        LocalDate e = model.getRangeEnd();
        int timelineW = 400;
        if (s != null && e != null) {
            long days = ChronoUnit.DAYS.between(s, e) + 2;
            timelineW = (int) Math.round(days * effectiveDayWidth());
        }
        int w = labelColumnWidth + timelineW + 20;
        int h = headerHeight + Math.max(1, model.getTaskCount()) * rowHeight + 16;
        return new Dimension(Math.max(w, 480), Math.max(h, 200));
    }

    // ------------------------------------------------------------------
    // Animation
    // ------------------------------------------------------------------
    private void startReveal() {
        if (animated) {
            revealProgress = 0f;
            ensureRunning();
        } else {
            revealProgress = 1f;
        }
        repaint();
    }

    private void ensureRunning() {
        if (animated && !timer.isRunning()) {
            timer.start();
        } else if (!animated) {
            repaint();
        }
    }

    private void tick() {
        boolean moving = false;

        if (revealProgress < 1f) {
            float target = Math.min(1f, 1f + overshootFactor);
            revealProgress += (target - revealProgress) * animationSpeed;
            if (target - revealProgress < 0.004f) {
                revealProgress = 1f;
            } else {
                moving = true;
            }
        }

        float hoverTarget = (hoverTask != null) ? 1f : 0f;
        if (Math.abs(hoverTarget - hoverProgress) > 0.004f) {
            hoverProgress += (hoverTarget - hoverProgress) * 0.25f;
            moving = true;
        } else {
            hoverProgress = hoverTarget;
        }

        repaint();
        if (!moving) {
            timer.stop();
        }
    }

    // ------------------------------------------------------------------
    // Zeit -> X Transformation
    // ------------------------------------------------------------------
    private double effectiveDayWidth() {
        switch (timeScale) {
            case WEEKS:  return dayWidth * 0.55;
            case MONTHS: return dayWidth * 0.28;
            default:     return dayWidth;
        }
    }

    private double dateToX(LocalDate d) {
        LocalDate s = model.getRangeStart();
        if (s == null || d == null) {
            return labelColumnWidth + 8;
        }
        long days = ChronoUnit.DAYS.between(s, d);
        return labelColumnWidth + 8 + days * effectiveDayWidth();
    }

    private int rowY(int index) {
        return headerHeight + index * rowHeight;
    }

    private Rectangle barBounds(FGanttTask t, int index) {
        double x0 = dateToX(t.getStart());
        double x1 = dateToX(t.getEnd().plusDays(1));
        int y = rowY(index) + barPad;
        int h = rowHeight - 2 * barPad;
        return new Rectangle((int) Math.round(x0), y,
                Math.max(6, (int) Math.round(x1 - x0)), h);
    }

    // ------------------------------------------------------------------
    // Hover
    // ------------------------------------------------------------------
    private void updateHover(Point p) {
        FGanttTask found = null;
        for (int i = 0; i < model.getTaskCount(); i++) {
            FGanttTask t = model.getTask(i);
            if (t.getStart() == null || t.getEnd() == null) {
                continue;
            }
            if (t.isMilestone()) {
                int cx = (int) Math.round(dateToX(t.getStart()));
                int cy = rowY(i) + rowHeight / 2;
                int r = (rowHeight - 2 * barPad) / 2 + 2;
                if (Math.abs(p.x - cx) <= r && Math.abs(p.y - cy) <= r) {
                    found = t;
                    break;
                }
            } else if (barBounds(t, i).contains(p)) {
                found = t;
                break;
            }
        }
        if (found != hoverTask) {
            hoverTask = found;
            ensureRunning();
        }
        hoverPoint = p;
        if (hoverTask != null) {
            repaint();
        }
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            Shape frame = new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 18, 18);

            g2.setColor(backgroundDark);
            g2.fill(frame);

            Shape oldClip = g2.getClip();
            g2.clip(frame);

            LocalDate rangeStart = model.getRangeStart();
            LocalDate rangeEnd = model.getRangeEnd();

            if (rangeStart != null && rangeEnd != null) {
                paintWeekendsAndGrid(g2, w, h, rangeStart, rangeEnd);
                paintRowStripes(g2, w);
                if (showDependencies) {
                    paintDependencies(g2);
                }
                paintBars(g2);
                if (showToday) {
                    paintTodayLine(g2, h, rangeStart, rangeEnd);
                }
                paintHeader(g2, w, rangeStart, rangeEnd);
                paintLabelColumn(g2, h);
            } else {
                paintEmpty(g2, w, h);
            }

            if (hoverTask != null && hoverPoint != null && hoverProgress > 0.05f) {
                paintHoverPopup(g2, w, h);
            }

            g2.setClip(oldClip);

            g2.setColor(glassRim);
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(frame);
        } finally {
            g2.dispose();
        }
    }

    private void paintEmpty(Graphics2D g2, int w, int h) {
        g2.setFont(labelFont);
        g2.setColor(mutedColor);
        String msg = "Noch keine Aufgaben. Tasks zum Model hinzuf\u00fcgen.";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
    }

    private void paintWeekendsAndGrid(Graphics2D g2, int w, int h, LocalDate s, LocalDate e) {
        int gridTop = headerHeight;
        int gridBottom = headerHeight + model.getTaskCount() * rowHeight;
        double dw = effectiveDayWidth();

        // Wochenend-Schattierung nur in DAYS/WEEKS sinnvoll
        if (showWeekends && timeScale != FGanttTimeScale.MONTHS) {
            g2.setColor(weekendColor);
            LocalDate d = s;
            while (!d.isAfter(e)) {
                if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
                    int x = (int) Math.round(dateToX(d));
                    g2.fillRect(x, gridTop, (int) Math.ceil(dw), gridBottom - gridTop);
                }
                d = d.plusDays(1);
            }
        }

        // Vertikale Rasterlinien
        if (showGrid) {
            g2.setColor(gridColor);
            g2.setStroke(new BasicStroke(1f));
            LocalDate d = s;
            LocalDate stop = e.plusDays(1);
            while (!d.isAfter(stop)) {
                boolean mark;
                switch (timeScale) {
                    case MONTHS: mark = d.getDayOfMonth() == 1; break;
                    case WEEKS:  mark = d.getDayOfWeek() == DayOfWeek.MONDAY; break;
                    default:     mark = true; break;
                }
                if (mark) {
                    int x = (int) Math.round(dateToX(d));
                    g2.drawLine(x, gridTop, x, gridBottom);
                }
                d = d.plusDays(1);
            }
        }
    }

    private void paintRowStripes(Graphics2D g2, int w) {
        for (int i = 0; i < model.getTaskCount(); i++) {
            if (i % 2 == 1) {
                g2.setColor(FColors.withAlpha(labelColor, 8));
                g2.fillRect(labelColumnWidth, rowY(i), w, rowHeight);
            }
        }
    }

    private void paintBars(Graphics2D g2) {
        float reveal = easeOut(Math.min(1f, revealProgress));
        for (int i = 0; i < model.getTaskCount(); i++) {
            FGanttTask t = model.getTask(i);
            if (t.getStart() == null || t.getEnd() == null) {
                continue;
            }
            if (t.isMilestone()) {
                paintMilestone(g2, t, i, reveal);
            } else {
                paintBar(g2, t, i, reveal);
            }
        }
    }

    private void paintBar(Graphics2D g2, FGanttTask t, int index, float reveal) {
        Rectangle full = barBounds(t, index);
        int arc = Math.min(full.height, 12);

        // Reveal: Balken waechst von links auf volle Breite
        int drawW = Math.max(4, (int) Math.round(full.width * reveal));
        RoundRectangle2D bar = new RoundRectangle2D.Double(full.x, full.y, drawW, full.height, arc, arc);

        Color top = t.getColorOverride() != null ? FColors.lighten(t.getColorOverride(), 0.15f) : t.getStatus().getTop();
        Color bot = t.getColorOverride() != null ? FColors.darken(t.getColorOverride(), 0.15f) : t.getStatus().getBottom();

        // Schatten
        g2.setColor(new Color(0, 0, 0, 70));
        g2.fill(new RoundRectangle2D.Double(full.x + 1, full.y + 2, drawW, full.height, arc, arc));

        // Koerper-Gradient (Glas)
        g2.setPaint(new GradientPaint(0, full.y, top, 0, full.y + full.height, bot));
        g2.fill(bar);

        // Fortschritts-Liquid (dunkler eingefaerbter Anteil)
        if (showProgress && t.getProgress() > 0) {
            Shape oldClip = g2.getClip();
            g2.clip(bar);
            int progW = (int) Math.round(full.width * t.getProgress() * reveal);
            g2.setColor(FColors.withAlpha(FColors.lighten(top, 0.35f), 210));
            g2.fill(new RoundRectangle2D.Double(full.x, full.y, progW, full.height, arc, arc));
            // Fortschritts-Kante als heller Strich
            g2.setColor(new Color(255, 255, 255, 120));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawLine(full.x + progW, full.y + 2, full.x + progW, full.y + full.height - 2);
            g2.setClip(oldClip);
        }

        // Shine oben
        g2.setColor(new Color(255, 255, 255, 45));
        g2.fill(new RoundRectangle2D.Double(full.x + 2, full.y + 2, drawW - 4, full.height * 0.42, arc, arc));

        // Rim
        g2.setColor(FColors.withAlpha(FColors.lighten(top, 0.4f), 200));
        g2.setStroke(new BasicStroke(1.1f));
        g2.draw(bar);

        // Prozent-Label rechts neben dem Balken (wenn Platz)
        if (showProgress && reveal > 0.95f) {
            g2.setFont(headerFont.deriveFont(10f));
            g2.setColor(mutedColor);
            String pct = Math.round(t.getProgress() * 100) + "%";
            g2.drawString(pct, full.x + full.width + 6, full.y + full.height - 4);
        }
    }

    private void paintMilestone(Graphics2D g2, FGanttTask t, int index, float reveal) {
        int cx = (int) Math.round(dateToX(t.getStart()));
        int cy = rowY(index) + rowHeight / 2;
        double r = ((rowHeight - 2 * barPad) / 2.0 + 1) * reveal;
        if (r < 1) {
            return;
        }
        Color c = t.getColorOverride() != null ? t.getColorOverride() : t.getStatus().getTop();

        Path2D diamond = new Path2D.Double();
        diamond.moveTo(cx, cy - r);
        diamond.lineTo(cx + r, cy);
        diamond.lineTo(cx, cy + r);
        diamond.lineTo(cx - r, cy);
        diamond.closePath();

        g2.setColor(new Color(0, 0, 0, 70));
        g2.translate(1, 2);
        g2.fill(diamond);
        g2.translate(-1, -2);

        g2.setColor(FColors.withAlpha(c, 240));
        g2.fill(diamond);
        g2.setColor(new Color(255, 255, 255, 150));
        g2.fill(new Ellipse2D.Double(cx - r * 0.3, cy - r * 0.5, r * 0.5, r * 0.5));
        g2.setColor(FColors.lighten(c, 0.4f));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(diamond);
    }

    private void paintDependencies(Graphics2D g2) {
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < model.getTaskCount(); i++) {
            FGanttTask t = model.getTask(i);
            if (t.getStart() == null) {
                continue;
            }
            for (Long depId : t.getDependencies()) {
                int fromIndex = indexOf(depId);
                FGanttTask from = model.findTask(depId);
                if (from == null || fromIndex < 0 || from.getEnd() == null) {
                    continue;
                }
                double fx = dateToX(from.getEnd().plusDays(1));
                int fy = rowY(fromIndex) + rowHeight / 2;
                double tx = dateToX(t.getStart());
                int ty = rowY(i) + rowHeight / 2;

                Path2D path = new Path2D.Double();
                path.moveTo(fx, fy);
                double midX = fx + 10;
                path.lineTo(midX, fy);
                path.lineTo(midX, ty);
                path.lineTo(tx - 6, ty);

                g2.setColor(depLineColor);
                g2.draw(path);

                // Pfeilspitze
                Path2D head = new Path2D.Double();
                head.moveTo(tx - 6, ty);
                head.lineTo(tx - 12, ty - 4);
                head.lineTo(tx - 12, ty + 4);
                head.closePath();
                g2.fill(head);
            }
        }
    }

    private int indexOf(long id) {
        for (int i = 0; i < model.getTaskCount(); i++) {
            if (model.getTask(i).getId() == id) {
                return i;
            }
        }
        return -1;
    }

    private void paintTodayLine(Graphics2D g2, int h, LocalDate s, LocalDate e) {
        if (todayDate.isBefore(s) || todayDate.isAfter(e.plusDays(1))) {
            return;
        }
        int x = (int) Math.round(dateToX(todayDate));
        int top = headerHeight;
        int bottom = headerHeight + model.getTaskCount() * rowHeight;
        g2.setColor(FColors.withAlpha(todayColor, 90));
        g2.setStroke(new BasicStroke(3f));
        g2.drawLine(x, top, x, bottom);
        g2.setColor(todayColor);
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawLine(x, top, x, bottom);
        // "Heute"-Faehnchen
        g2.setFont(headerFont.deriveFont(9.5f));
        FontMetrics fm = g2.getFontMetrics();
        String lbl = "heute";
        int lw = fm.stringWidth(lbl) + 10;
        g2.setColor(todayColor);
        g2.fill(new RoundRectangle2D.Double(x - lw / 2.0, top - 2, lw, 14, 7, 7));
        g2.setColor(new Color(0x10, 0x16, 0x1E));
        g2.drawString(lbl, x - lw / 2 + 5, top + 9);
    }

    private void paintHeader(Graphics2D g2, int w, LocalDate s, LocalDate e) {
        // Kopfzeilen-Band
        g2.setColor(FColors.withAlpha(FColors.lighten(backgroundDark, 0.10f), 240));
        g2.fillRect(labelColumnWidth, 0, w, headerHeight);
        g2.setColor(new Color(255, 255, 255, 16));
        g2.fillRect(labelColumnWidth, 0, w, headerHeight / 2);
        g2.setColor(FColors.withAlpha(glassRim, 120));
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(labelColumnWidth, headerHeight, w, headerHeight);

        g2.setFont(headerFont);
        FontMetrics fm = g2.getFontMetrics();
        Locale de = Locale.GERMAN;

        if (timeScale == FGanttTimeScale.MONTHS) {
            LocalDate d = s.withDayOfMonth(1);
            while (!d.isAfter(e)) {
                int x = (int) Math.round(dateToX(d));
                String lbl = d.getMonth().getDisplayName(TextStyle.SHORT, de) + " " + (d.getYear() % 100);
                g2.setColor(labelColor);
                g2.drawString(lbl, x + 4, headerHeight - 14);
                d = d.plusMonths(1);
            }
        } else if (timeScale == FGanttTimeScale.WEEKS) {
            LocalDate d = s;
            while (d.getDayOfWeek() != DayOfWeek.MONDAY) {
                d = d.minusDays(1);
            }
            while (!d.isAfter(e)) {
                int x = (int) Math.round(dateToX(d));
                String lbl = "KW " + d.get(java.time.temporal.WeekFields.of(de).weekOfWeekBasedYear());
                g2.setColor(labelColor);
                g2.drawString(lbl, x + 4, headerHeight - 14);
                g2.setColor(mutedColor);
                g2.setFont(headerFont.deriveFont(9f));
                g2.drawString(d.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM")), x + 4, headerHeight - 3);
                g2.setFont(headerFont);
                d = d.plusWeeks(1);
            }
        } else {
            // DAYS: Monatsband oben, Tageszahl unten
            LocalDate d = s;
            int lastMonth = -1;
            while (!d.isAfter(e)) {
                int x = (int) Math.round(dateToX(d));
                double dw = effectiveDayWidth();
                if (d.getMonthValue() != lastMonth) {
                    String m = d.getMonth().getDisplayName(TextStyle.SHORT, de) + " " + (d.getYear() % 100);
                    g2.setColor(labelColor);
                    g2.setFont(headerFont);
                    g2.drawString(m, x + 3, 15);
                    lastMonth = d.getMonthValue();
                }
                g2.setColor(d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY
                        ? mutedColor : FColors.withAlpha(labelColor, 200));
                g2.setFont(headerFont.deriveFont(10f));
                String day = String.valueOf(d.getDayOfMonth());
                if (dw >= 16) {
                    g2.drawString(day, (int) (x + (dw - fm.stringWidth(day)) / 2), headerHeight - 6);
                } else if (d.getDayOfWeek() == DayOfWeek.MONDAY) {
                    g2.drawString(day, x + 2, headerHeight - 6);
                }
                d = d.plusDays(1);
            }
        }
    }

    private void paintLabelColumn(Graphics2D g2, int h) {
        // Spalten-Hintergrund
        g2.setColor(FColors.withAlpha(FColors.lighten(backgroundDark, 0.06f), 245));
        g2.fillRect(0, 0, labelColumnWidth, h);
        g2.setColor(FColors.withAlpha(glassRim, 110));
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(labelColumnWidth, 0, labelColumnWidth, h);

        // Titel oben in der Spalte
        g2.setFont(headerFont.deriveFont(Font.BOLD, 12f));
        g2.setColor(labelColor);
        String title = model.getTitle();
        if (title != null && !title.isEmpty()) {
            g2.drawString(clip(g2, title, labelColumnWidth - 16), 12, headerHeight - 16);
        }

        // Task-Namen
        g2.setFont(labelFont);
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < model.getTaskCount(); i++) {
            FGanttTask t = model.getTask(i);
            int y = rowY(i) + rowHeight / 2 + fm.getAscent() / 2 - 2;
            int indent = 12 + t.getLane() * laneIndent;

            // Status-Punkt
            Color dot = t.getColorOverride() != null ? t.getColorOverride() : t.getStatus().getTop();
            g2.setColor(dot);
            g2.fill(new Ellipse2D.Double(indent, rowY(i) + rowHeight / 2.0 - 3, 6, 6));

            g2.setColor(t.getStatus() == FTaskStatus.DONE
                    ? FColors.withAlpha(labelColor, 150) : labelColor);
            String name = clip(g2, t.getName(), labelColumnWidth - indent - 24);
            g2.drawString(name, indent + 12, y);
        }
    }

    private String clip(Graphics2D g2, String s, int maxW) {
        FontMetrics fm = g2.getFontMetrics();
        if (fm.stringWidth(s) <= maxW) {
            return s;
        }
        String ell = "\u2026";
        while (s.length() > 1 && fm.stringWidth(s + ell) > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + ell;
    }

    private void paintHoverPopup(Graphics2D g2, int w, int h) {
        FGanttTask t = hoverTask;
        Font titleFont = labelFont.deriveFont(Font.BOLD, 12.5f);
        Font bodyFont = labelFont.deriveFont(11f);

        java.util.List<String> lines = new java.util.ArrayList<String>();
        lines.add(t.getStatus().getLabel()
                + (t.isMilestone() ? "" : "  \u00B7  " + t.getDurationDays() + " Tage"));
        java.time.format.DateTimeFormatter df =
                java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
        if (t.isMilestone()) {
            lines.add("Termin: " + t.getStart().format(df));
        } else {
            lines.add(t.getStart().format(df) + "  \u2192  " + t.getEnd().format(df));
            lines.add("Fortschritt: " + Math.round(t.getProgress() * 100) + "%");
        }

        FontMetrics fmT = g2.getFontMetrics(titleFont);
        FontMetrics fmB = g2.getFontMetrics(bodyFont);
        String title = t.getName().isEmpty() ? ("Task #" + t.getId()) : t.getName();
        int tw = fmT.stringWidth(title);
        for (String s : lines) {
            tw = Math.max(tw, fmB.stringWidth(s));
        }
        int pw = tw + 26;
        int ph = 14 + fmT.getHeight() + lines.size() * fmB.getHeight() + 8;

        int px = hoverPoint.x + 16;
        int py = hoverPoint.y - ph - 10;
        if (px + pw > w - 8) px = hoverPoint.x - pw - 16;
        if (py < 8)          py = hoverPoint.y + 20;
        px = Math.max(8, Math.min(w - pw - 8, px));
        py = Math.max(8, Math.min(h - ph - 8, py));

        float a = hoverProgress;
        RoundRectangle2D box = new RoundRectangle2D.Double(px, py, pw, ph, 12, 12);

        g2.setColor(new Color(0, 0, 0, (int) (90 * a)));
        g2.fill(new RoundRectangle2D.Double(px + 2, py + 3, pw, ph, 12, 12));
        g2.setColor(FColors.withAlpha(FColors.lighten(backgroundDark, 0.18f), (int) (238 * a)));
        g2.fill(box);
        Color accent = t.getColorOverride() != null ? t.getColorOverride() : t.getStatus().getTop();
        g2.setColor(FColors.withAlpha(accent, (int) (255 * a)));
        g2.fill(new RoundRectangle2D.Double(px, py, 4, ph, 4, 4));
        g2.setColor(FColors.withAlpha(glassRim, (int) (180 * a)));
        g2.setStroke(new BasicStroke(1.1f));
        g2.draw(box);
        g2.setColor(new Color(255, 255, 255, (int) (26 * a)));
        g2.fill(new RoundRectangle2D.Double(px + 2, py + 2, pw - 4, ph * 0.35, 10, 10));

        int ty = py + 12 + fmT.getAscent();
        g2.setFont(titleFont);
        g2.setColor(FColors.withAlpha(labelColor, (int) (255 * a)));
        g2.drawString(title, px + 14, ty);
        ty += fmT.getDescent() + 2;
        g2.setFont(bodyFont);
        g2.setColor(FColors.withAlpha(mutedColor, (int) (230 * a)));
        for (String s : lines) {
            ty += fmB.getHeight();
            g2.drawString(s, px + 14, ty - fmB.getDescent());
        }
    }

    private static float easeOut(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }
}
