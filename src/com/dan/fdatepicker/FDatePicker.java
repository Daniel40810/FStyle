package com.dan.fdatepicker;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;
import com.dan.ficons.FIconPaint;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeListener;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * F-Style Datumsauswahl: Text-Eingabefeld oben, darunter ein Glass-Overlay-
 * Kalender im ReagenzglasBar/Laboratory-Dark-Look mit Hover-Glow, Ripple bei
 * Auswahl und pulsierendem Ring auf dem heutigen Tag.
 *
 * <p>Rendert und validiert ausschliesslich gegen ein {@link FDatePickerModel}
 * (Default: {@link DefaultFDatePickerModel}). Aussehen ueber Bean-Properties
 * konfigurierbar oder per {@link FDatePickerStyler} in einem Aufruf setzbar.</p>
 */
public class FDatePicker extends JPanel {

    private FDatePickerModel model;
    private PropertyChangeListener modelListener;

    private YearMonth displayedMonth = YearMonth.now();

    private boolean showToday = true;
    private boolean animated = true;

    private Color hoverColor = FTheme.getInstance().getPrimary();
    private Color selectionColor = FTheme.getInstance().getAccent();
    private Color todayGlowColor = new Color(0x00, 0xB5, 0xAD);

    private int gridGap = 4;
    private int cellArc = 12;

    private String dateFormat = "dd.MM.yyyy";
    private DateTimeFormatter formatter = DateTimeFormatter.ofPattern(dateFormat, Locale.GERMANY);

    private final JTextField dateField;
    private final JButton clearButton;
    private final CalendarView calendarView;

    public FDatePicker() {
        super(new BorderLayout(0, 8));
        setOpaque(false);

        this.model = new DefaultFDatePickerModel();

        dateField = new JTextField();
        dateField.setColumns(10);
        dateField.setFont(FTheme.getInstance().getFont(FFontRole.BODY));
        dateField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FTheme.getInstance().getGlassRim(), 1, true),
                new EmptyBorder(4, 8, 4, 8)));
        dateField.addActionListener(this::onFieldCommit);
        dateField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                onFieldCommit(null);
            }
        });

        clearButton = new JButton("\u2715");
        clearButton.setFocusPainted(false);
        clearButton.setToolTipText("Auswahl loeschen");
        clearButton.addActionListener(e -> setSelectedDate(null));

        JPanel inputRow = new JPanel(new BorderLayout(4, 0));
        inputRow.setOpaque(false);
        inputRow.add(dateField, BorderLayout.CENTER);
        inputRow.add(clearButton, BorderLayout.EAST);

        calendarView = new CalendarView();

        modelListener = evt -> {
            if ("selectedDate".equals(evt.getPropertyName())) {
                LocalDate d = model.getSelectedDate();
                if (d != null) {
                    displayedMonth = YearMonth.from(d);
                }
                updateFieldText();
            }
            calendarView.repaint();
        };
        model.addPropertyChangeListener(modelListener);

        add(inputRow, BorderLayout.NORTH);
        add(calendarView, BorderLayout.CENTER);

        setPreferredSize(new java.awt.Dimension(300, 300));
        updateFieldText();
    }

    // ------------------------------------------------------------------
    // Feld-Parsing
    // ------------------------------------------------------------------

    private void onFieldCommit(ActionEvent e) {
        String text = dateField.getText().trim();
        if (text.isEmpty()) {
            setSelectedDate(null);
            return;
        }
        try {
            LocalDate parsed = LocalDate.parse(text, formatter);
            setSelectedDate(parsed);
        } catch (DateTimeParseException ex) {
            // Ungueltige Eingabe: Feld auf letzten gueltigen Stand zuruecksetzen.
            updateFieldText();
        }
    }

    private void updateFieldText() {
        LocalDate d = model.getSelectedDate();
        dateField.setText(d == null ? "" : formatter.format(d));
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FDatePickerModel getModel() {
        return model;
    }

    public void setModel(FDatePickerModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        LocalDate d = model.getSelectedDate();
        if (d != null) {
            displayedMonth = YearMonth.from(d);
        }
        updateFieldText();
        calendarView.repaint();
    }

    public LocalDate getSelectedDate() {
        return model.getSelectedDate();
    }

    public void setSelectedDate(LocalDate date) {
        model.setSelectedDate(date);
    }

    public YearMonth getDisplayedMonth() {
        return displayedMonth;
    }

    public void setDisplayedMonth(YearMonth month) {
        if (month == null) {
            throw new IllegalArgumentException("month darf nicht null sein");
        }
        if (!month.equals(this.displayedMonth)) {
            this.displayedMonth = month;
            calendarView.onMonthChanged();
            calendarView.repaint();
        }
    }

    public boolean isShowToday() {
        return showToday;
    }

    public void setShowToday(boolean showToday) {
        this.showToday = showToday;
        calendarView.repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            calendarView.stopAnimations();
        }
        calendarView.repaint();
    }

    public Color getHoverColor() {
        return hoverColor;
    }

    public void setHoverColor(Color hoverColor) {
        this.hoverColor = hoverColor;
        calendarView.repaint();
    }

    public Color getSelectionColor() {
        return selectionColor;
    }

    public void setSelectionColor(Color selectionColor) {
        this.selectionColor = selectionColor;
        calendarView.repaint();
    }

    public Color getTodayGlowColor() {
        return todayGlowColor;
    }

    public void setTodayGlowColor(Color todayGlowColor) {
        this.todayGlowColor = todayGlowColor;
        calendarView.repaint();
    }

    public int getGridGap() {
        return gridGap;
    }

    public void setGridGap(int gridGap) {
        this.gridGap = gridGap;
        calendarView.revalidate();
        calendarView.repaint();
    }

    public int getCellArc() {
        return cellArc;
    }

    public void setCellArc(int cellArc) {
        this.cellArc = cellArc;
        calendarView.repaint();
    }

    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
        this.formatter = DateTimeFormatter.ofPattern(dateFormat, Locale.GERMANY);
        updateFieldText();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        dateField.setEnabled(enabled);
        clearButton.setEnabled(enabled);
        calendarView.setEnabled(enabled);
        calendarView.repaint();
    }

    // ==================================================================
    // Innerer Kalender-Bereich
    // ==================================================================

    private final class CalendarView extends JComponent {

        private static final int HEADER_H = 34;
        private static final int WEEKDAY_H = 20;

        private final Timer timer;

        private LocalDate hoveredDate;
        private final Map<LocalDate, Float> hoverProgress = new HashMap<>();
        private final Map<LocalDate, Float> rippleProgress = new HashMap<>();
        private double todayPulsePhase = 0.0;

        private boolean navPrevHover, navNextHover, navPrevPress, navNextPress;

        private Rectangle navPrevBounds = new Rectangle();
        private Rectangle navNextBounds = new Rectangle();
        private final Map<LocalDate, Rectangle> cellBounds = new HashMap<>();

        CalendarView() {
            setOpaque(false);
            setPreferredSize(new java.awt.Dimension(280, 240));

            timer = new Timer(16, e -> tick());

            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    handleClick(e.getX(), e.getY());
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (navPrevBounds.contains(e.getPoint())) {
                        navPrevPress = true;
                        repaint();
                    } else if (navNextBounds.contains(e.getPoint())) {
                        navNextPress = true;
                        repaint();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    navPrevPress = false;
                    navNextPress = false;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hoveredDate = null;
                    navPrevHover = false;
                    navNextHover = false;
                    ensureRunning();
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    updateHover(e.getX(), e.getY());
                }
            });
        }

        void onMonthChanged() {
            cellBounds.clear();
            hoverProgress.clear();
            rippleProgress.clear();
            hoveredDate = null;
        }

        void stopAnimations() {
            timer.stop();
        }

        private void ensureRunning() {
            if (isAnimated() && !timer.isRunning()) {
                timer.start();
            }
            if (!isAnimated()) {
                repaint();
            }
        }

        private void handleClick(int x, int y) {
            if (!isEnabled()) {
                return;
            }
            if (navPrevBounds.contains(x, y)) {
                setDisplayedMonth(getDisplayedMonth().minusMonths(1));
                return;
            }
            if (navNextBounds.contains(x, y)) {
                setDisplayedMonth(getDisplayedMonth().plusMonths(1));
                return;
            }
            LocalDate clicked = dateAt(x, y);
            if (clicked != null && model.isInRange(clicked)) {
                setSelectedDate(clicked);
                if (isAnimated()) {
                    rippleProgress.put(clicked, 0f);
                    ensureRunning();
                } else {
                    repaint();
                }
            }
        }

        private void updateHover(int x, int y) {
            boolean prevHover = navPrevBounds.contains(x, y);
            boolean nextHover = navNextBounds.contains(x, y);
            LocalDate date = dateAt(x, y);
            boolean inRange = date != null && model.isInRange(date);

            setCursor(Cursor.getPredefinedCursor(
                    (prevHover || nextHover || inRange) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));

            navPrevHover = prevHover;
            navNextHover = nextHover;
            hoveredDate = inRange ? date : null;
            ensureRunning();
        }

        private LocalDate dateAt(int x, int y) {
            for (Map.Entry<LocalDate, Rectangle> entry : cellBounds.entrySet()) {
                if (entry.getValue().contains(x, y)) {
                    return entry.getKey();
                }
            }
            return null;
        }

        private void tick() {
            FAnimationConfig anim = FTheme.getInstance().getAnimationConfig();
            boolean dirty = false;

            for (Map.Entry<LocalDate, Float> entry : new HashMap<>(hoverProgress).entrySet()) {
                LocalDate d = entry.getKey();
                float target = d.equals(hoveredDate) ? 1f : 0f;
                float p = entry.getValue();
                float speed = (float) (target > p ? anim.hoverEaseIn : anim.hoverEaseOut);
                float next = p + (target - p) * speed;
                if (Math.abs(target - next) < anim.settleThreshold) {
                    next = target;
                }
                if (next <= 0.001f && target == 0f) {
                    hoverProgress.remove(d);
                } else {
                    hoverProgress.put(d, next);
                }
                dirty = true;
            }
            if (hoveredDate != null && !hoverProgress.containsKey(hoveredDate)) {
                hoverProgress.put(hoveredDate, 0f);
                dirty = true;
            }

            for (Map.Entry<LocalDate, Float> entry : new HashMap<>(rippleProgress).entrySet()) {
                float p = entry.getValue() + (float) anim.rippleSpeed;
                if (p >= 1f) {
                    rippleProgress.remove(entry.getKey());
                } else {
                    rippleProgress.put(entry.getKey(), p);
                }
                dirty = true;
            }

            if (showToday) {
                todayPulsePhase += 0.045;
                if (todayPulsePhase > Math.PI * 2) {
                    todayPulsePhase -= Math.PI * 2;
                }
                dirty = true;
            }

            if (dirty) {
                repaint();
            }
            if (hoverProgress.isEmpty() && rippleProgress.isEmpty()
                    && hoveredDate == null && !navPrevHover && !navNextHover) {
                // Today-Puls laeuft weiter, solange showToday aktiv ist.
                if (!showToday) {
                    timer.stop();
                }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (!isAnimated()) {
                // statisch: keine laufenden Animationswerte, aber Heute-Ring bleibt sichtbar
            }
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                FIconPaint.hints(g2);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                if (w <= 0 || h <= 0) {
                    return;
                }

                FGeometryConfig geo = FTheme.getInstance().getGeometryConfig();
                float pad = 6f;
                float bodyArc = Math.max(cellArc, geo.arc * 0.75f);

                Shape body = new RoundRectangle2D.Float(pad, pad, w - 2 * pad, h - 2 * pad, bodyArc, bodyArc);
                g2.setPaint(FIconPaint.liquid(pad, pad, w - 2 * pad, h - 2 * pad));
                g2.fill(body);
                FIconPaint.rim(g2, body, geo.rimStrokeWidth);

                java.awt.Shape oldClip = g2.getClip();
                g2.clip(body);
                FIconPaint.shine(g2, pad + 2, pad + 2, w - 2 * pad - 4, (h - 2 * pad) * 0.14f);
                g2.setClip(oldClip);

                paintHeader(g2, pad, pad, w - 2 * pad);
                paintWeekdayLabels(g2, pad, pad + HEADER_H, w - 2 * pad);
                paintGrid(g2, pad, pad + HEADER_H + WEEKDAY_H, w - 2 * pad, h - 2 * pad - HEADER_H - WEEKDAY_H);

                if (!isEnabled()) {
                    g2.setColor(new Color(0, 0, 0, 90));
                    g2.fill(body);
                }
            } finally {
                g2.dispose();
            }
        }

        private void paintHeader(Graphics2D g2, float x, float y, float w) {
            float navSize = 22f;
            float cy = y + HEADER_H / 2f;

            navPrevBounds.setBounds((int) (x + 4), (int) (cy - navSize / 2), (int) navSize, (int) navSize);
            navNextBounds.setBounds((int) (x + w - 4 - navSize), (int) (cy - navSize / 2), (int) navSize, (int) navSize);

            paintNavArrow(g2, navPrevBounds, true, navPrevHover, navPrevPress);
            paintNavArrow(g2, navNextBounds, false, navNextHover, navNextPress);

            String monthStr = capitalize(getDisplayedMonth().getMonth()
                    .getDisplayName(TextStyle.FULL, Locale.GERMANY)) + " " + getDisplayedMonth().getYear();

            g2.setFont(FTheme.getInstance().getFont(FFontRole.LABEL));
            g2.setColor(FTheme.getInstance().getText());
            FontMetrics fm = g2.getFontMetrics();
            float tx = x + w / 2f - fm.stringWidth(monthStr) / 2f;
            float ty = cy + fm.getAscent() / 2f - 2f;
            g2.drawString(monthStr, tx, ty);
        }

        private String capitalize(String s) {
            if (s == null || s.isEmpty()) {
                return s;
            }
            return Character.toUpperCase(s.charAt(0)) + s.substring(1);
        }

        private void paintNavArrow(Graphics2D g2, Rectangle bounds, boolean pointsLeft, boolean hover, boolean pressed) {
            float scale = pressed ? 0.90f : (hover ? 1.08f : 1.0f);
            float cx = bounds.x + bounds.width / 2f;
            float cy = bounds.y + bounds.height / 2f;
            float r = bounds.width / 2f * scale;

            if (hover) {
                Ellipse2D glow = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
                g2.setColor(FIconPaint.alpha(hoverColor, 60));
                g2.fill(glow);
            }

            Path2D arrow = new Path2D.Float();
            float aw = r * 0.5f;
            if (pointsLeft) {
                arrow.moveTo(cx + aw * 0.4f, cy - aw);
                arrow.lineTo(cx - aw * 0.5f, cy);
                arrow.lineTo(cx + aw * 0.4f, cy + aw);
            } else {
                arrow.moveTo(cx - aw * 0.4f, cy - aw);
                arrow.lineTo(cx + aw * 0.5f, cy);
                arrow.lineTo(cx - aw * 0.4f, cy + aw);
            }
            g2.setColor(FTheme.getInstance().getText());
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(arrow);
        }

        private void paintWeekdayLabels(Graphics2D g2, float x, float y, float w) {
            String[] labels = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
            float cellW = w / 7f;
            g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
            g2.setColor(FTheme.getInstance().getTextMuted());
            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i < 7; i++) {
                float cx = x + i * cellW + cellW / 2f;
                g2.drawString(labels[i], cx - fm.stringWidth(labels[i]) / 2f, y + WEEKDAY_H - 6f);
            }
        }

        private void paintGrid(Graphics2D g2, float x, float y, float w, float h) {
            cellBounds.clear();

            LocalDate first = getDisplayedMonth().atDay(1);
            LocalDate last = getDisplayedMonth().atEndOfMonth();
            int leadingEmpty = first.getDayOfWeek().getValue() - 1; // Mo=1 -> 0 fuehrende Zellen
            LocalDate cursor = first.minusDays(leadingEmpty);

            float cellW = w / 7f;
            float cellH = h / 6f;
            LocalDate today = LocalDate.now();
            LocalDate selected = model.getSelectedDate();

            g2.setFont(FTheme.getInstance().getFont(FFontRole.BODY));
            FontMetrics fm = g2.getFontMetrics();

            for (int row = 0; row < 6; row++) {
                for (int col = 0; col < 7; col++) {
                    float cx = x + col * cellW;
                    float cy = y + row * cellH;

                    boolean inMonth = !cursor.isBefore(first) && !cursor.isAfter(last);
                    boolean isToday = showToday && cursor.equals(today);
                    boolean isSelected = selected != null && cursor.equals(selected);
                    boolean inRange = model.isInRange(cursor);

                    Rectangle bounds = new Rectangle(
                            (int) (cx + gridGap / 2f), (int) (cy + gridGap / 2f),
                            (int) (cellW - gridGap), (int) (cellH - gridGap));
                    if (inMonth) {
                        cellBounds.put(cursor, bounds);
                    }

                    Shape cellShape = new RoundRectangle2D.Float(
                            bounds.x, bounds.y, bounds.width, bounds.height, cellArc, cellArc);

                    if (isSelected) {
                        g2.setColor(FIconPaint.alpha(selectionColor, 210));
                        g2.fill(cellShape);
                        FIconPaint.rim(g2, cellShape, 1f);
                    } else {
                        Float hp = hoverProgress.get(cursor);
                        if (hp != null && hp > 0.01f && inRange) {
                            g2.setColor(FIconPaint.alpha(hoverColor, (int) (90 * hp)));
                            g2.fill(cellShape);
                        }
                    }

                    Float rp = rippleProgress.get(cursor);
                    if (rp != null) {
                        paintRipple(g2, bounds, rp);
                    }

                    if (isToday && !isSelected) {
                        float ringR = Math.min(bounds.width, bounds.height) * 0.38f;
                        float rcx = bounds.x + bounds.width / 2f;
                        float rcy = bounds.y + bounds.height / 2f;
                        int alpha = (int) (110 + 100 * Math.sin(todayPulsePhase));
                        alpha = Math.max(40, Math.min(255, alpha));
                        g2.setStroke(new BasicStroke(2f));
                        g2.setColor(FIconPaint.alpha(todayGlowColor, alpha));
                        g2.draw(new Ellipse2D.Float(rcx - ringR, rcy - ringR, ringR * 2, ringR * 2));
                    }

                    Color textColor;
                    if (!inMonth || !inRange) {
                        textColor = FColors.withAlpha(FTheme.getInstance().getTextMuted(), 0.45f);
                    } else if (isSelected) {
                        textColor = FTheme.getInstance().getSelectionForeground();
                    } else if (isToday) {
                        textColor = todayGlowColor;
                    } else {
                        textColor = FTheme.getInstance().getText();
                    }
                    g2.setColor(textColor);
                    String dayStr = String.valueOf(cursor.getDayOfMonth());
                    float tx = bounds.x + bounds.width / 2f - fm.stringWidth(dayStr) / 2f;
                    float ty = bounds.y + bounds.height / 2f + fm.getAscent() / 2f - 2f;
                    g2.drawString(dayStr, tx, ty);

                    cursor = cursor.plusDays(1);
                }
            }
        }

        private void paintRipple(Graphics2D g2, Rectangle bounds, float progress) {
            float maxR = Math.max(bounds.width, bounds.height) * 0.75f;
            float r = maxR * progress;
            float alpha = 1f - progress;
            float cx = bounds.x + bounds.width / 2f;
            float cy = bounds.y + bounds.height / 2f;

            Shape oldClip = g2.getClip();
            g2.clip(new RoundRectangle2D.Float(bounds.x, bounds.y, bounds.width, bounds.height, cellArc, cellArc));
            g2.setColor(FIconPaint.alpha(FTheme.getInstance().getRipple(), (int) (160 * alpha)));
            g2.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
            g2.setClip(oldClip);
        }
    }
}
