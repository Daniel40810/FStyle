package com.dan.fdaterangepicker;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Zeitbereichs-Auswahl im "Laboratory Dark" F-Stil. Kopfzeile mit zwei
 * Chips (Start/Ende); ein Klick klappt ein Kalender-Grid darunter auf.
 * Der ausgewählte Bereich wird als Türkis-Weinrot-Band zwischen Start-
 * und End-Tag hervorgehoben, gedacht für temporale Filter (z. B.
 * {@code valid_from}/{@code valid_to} in ColorAdmin-Layern).
 */
public class FDateRangepicker extends JComponent {

    private static final Color CHIP_BG = new Color(0x1B, 0x25, 0x30);
    private static final Color CHIP_BG_ACTIVE = new Color(0x22, 0x2F, 0x3C);
    private static final Color CHIP_RING = new Color(140, 200, 255, 140);
    private static final Color GRID_BG = new Color(0x14, 0x17, 0x22);
    private static final Color TEXT_MUTED = new Color(0xA0, 0xAE, 0xBC);
    private static final Color TEXT = Color.WHITE;
    private static final Color RANGE_BAND = new Color(0x00, 0xB5, 0xAD, 60);
    private static final Color TOP_COLOR = new Color(0x00, 0xB5, 0xAD);
    private static final Color BOTTOM_COLOR = new Color(0x8B, 0x00, 0x24);
    private static final Color HOVER = new Color(255, 255, 255, 22);

    private static final DateTimeFormatter CHIP_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private static final int HEADER_H = 40;
    private static final int NAV_H = 30;
    private static final int WEEKDAY_H = 20;
    private static final int CELL_SIZE = 30;
    private static final int ROWS = 6;

    private FDateRangeModel model = new FDateRangeModel.DefaultFDateRangeModel();
    private RangeSelectionState state = RangeSelectionState.SELECTING_START;
    private YearMonth displayedMonth = YearMonth.now();
    private boolean open = false;

    private LocalDate hoverDate = null;
    private int hoverChip = -1; // 0 = start, 1 = end
    private int hoverNav = -1;  // -1 none, 0 prev, 1 close, 2 next

    private float openProgress = 0f;
    private final Timer timer;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            repaint();
        }
    };

    public FDateRangepicker() {
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        model.addPropertyChangeListener(modelListener);

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverDate = null;
                hoverChip = -1;
                hoverNav = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    // ---- Bean-Properties ---------------------------------------------

    public FDateRangeModel getModel() {
        return model;
    }

    public void setModel(FDateRangeModel model) {
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        model.addPropertyChangeListener(modelListener);
        if (model.getStartDate() != null) {
            displayedMonth = YearMonth.from(model.getStartDate());
        }
        revalidate();
        repaint();
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
        ensureRunning();
        revalidate();
        repaint();
    }

    public void addFDateRangepickerListener(FDateRangepickerListener l) {
        listenerList.add(FDateRangepickerListener.class, l);
    }

    public void removeFDateRangepickerListener(FDateRangepickerListener l) {
        listenerList.remove(FDateRangepickerListener.class, l);
    }

    private void fireRangeSelected(LocalDate start, LocalDate end) {
        for (FDateRangepickerListener l : listenerList.getListeners(FDateRangepickerListener.class)) {
            l.rangeSelected(start, end);
        }
    }

    // ---- Layout ---------------------------------------------------------

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int calH = NAV_H + WEEKDAY_H + ROWS * CELL_SIZE + 8;
        int h = HEADER_H + (int) (openProgress * calH);
        return new Dimension(260, h);
    }

    private int calendarTop() {
        return HEADER_H;
    }

    // ---- Interaction ------------------------------------------------------

    private void handleClick(int x, int y) {
        if (y < HEADER_H) {
            int chip = x < getWidth() / 2 ? 0 : 1;
            hoverChip = chip;
            setOpen(true);
            if (chip == 0) {
                state = RangeSelectionState.SELECTING_START;
            } else if (model.getStartDate() != null) {
                state = RangeSelectionState.SELECTING_END;
            }
            return;
        }
        if (!open) {
            return;
        }
        int navY = calendarTop();
        if (y >= navY && y < navY + NAV_H) {
            if (x < 34) {
                displayedMonth = displayedMonth.minusMonths(1);
                repaint();
            } else if (x > getWidth() - 34) {
                displayedMonth = displayedMonth.plusMonths(1);
                repaint();
            } else if (x > getWidth() / 2 - 12 && x < getWidth() / 2 + 12 && y > navY + NAV_H - 12) {
                setOpen(false);
            }
            return;
        }
        LocalDate day = dayAt(x, y);
        if (day == null) {
            return;
        }
        selectDay(day);
    }

    private void selectDay(LocalDate day) {
        if (state == RangeSelectionState.SELECTING_START) {
            model.setRange(day, null);
            state = RangeSelectionState.SELECTING_END;
        } else {
            LocalDate start = model.getStartDate();
            if (start == null || day.isBefore(start)) {
                model.setRange(day, null);
                state = RangeSelectionState.SELECTING_END;
            } else {
                model.setRange(start, day);
                state = RangeSelectionState.SELECTING_START;
                fireRangeSelected(start, day);
                setOpen(false);
            }
        }
        repaint();
    }

    private void updateHover(int x, int y) {
        hoverChip = y < HEADER_H ? (x < getWidth() / 2 ? 0 : 1) : -1;
        hoverDate = (open && y >= calendarTop() + NAV_H + WEEKDAY_H) ? dayAt(x, y) : null;
        repaint();
    }

    private LocalDate dayAt(int x, int y) {
        int gridTop = calendarTop() + NAV_H + WEEKDAY_H;
        int col = x / CELL_SIZE;
        int row = (y - gridTop) / CELL_SIZE;
        if (col < 0 || col > 6 || row < 0 || row >= ROWS) {
            return null;
        }
        LocalDate first = displayedMonth.atDay(1);
        int leading = (first.getDayOfWeek().getValue() - 1); // Montag = 0
        int dayIndex = row * 7 + col - leading;
        if (dayIndex < 0 || dayIndex >= displayedMonth.lengthOfMonth()) {
            return null;
        }
        return displayedMonth.atDay(dayIndex + 1);
    }

    // ---- Animation -------------------------------------------------------

    private void ensureRunning() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        float target = open ? 1f : 0f;
        float diff = target - openProgress;
        if (Math.abs(diff) > 0.01f) {
            openProgress += diff * 0.28f;
        } else {
            openProgress = target;
        }
        revalidate();
        repaint();
        if (openProgress == target) {
            timer.stop();
        }
    }

    // ---- Painting -------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        paintHeader(g2);
        if (openProgress > 0.02f) {
            paintCalendar(g2);
        }
        g2.dispose();
    }

    private void paintHeader(Graphics2D g2) {
        int w = getWidth();
        int chipW = w / 2 - 6;
        for (int i = 0; i < 2; i++) {
            int x = i == 0 ? 4 : w / 2 + 2;
            RoundRectangle2D chip = new RoundRectangle2D.Float(x, 4, chipW, HEADER_H - 10, 10, 10);
            boolean active = (i == 0 && state == RangeSelectionState.SELECTING_START)
                    || (i == 1 && state == RangeSelectionState.SELECTING_END);
            g2.setColor(active || hoverChip == i ? CHIP_BG_ACTIVE : CHIP_BG);
            g2.fill(chip);
            g2.setColor(CHIP_RING);
            g2.setStroke(new BasicStroke(1.1f));
            g2.draw(chip);

            LocalDate d = i == 0 ? model.getStartDate() : model.getEndDate();
            String label = (i == 0 ? "Von: " : "Bis: ") + (d != null ? d.format(CHIP_FMT) : "—");
            g2.setColor(d != null ? TEXT : TEXT_MUTED);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(label, x + 10, 4 + (HEADER_H - 10 + fm.getAscent() - fm.getDescent()) / 2);
        }
    }

    private void paintCalendar(Graphics2D g2) {
        int top = calendarTop();
        int calH = NAV_H + WEEKDAY_H + ROWS * CELL_SIZE;
        int visibleH = (int) (calH * openProgress);

        java.awt.Shape oldClip = g2.getClip();
        g2.clipRect(0, top, getWidth(), visibleH);

        g2.setColor(GRID_BG);
        g2.fillRoundRect(0, top, getWidth(), calH + 8, 10, 10);

        // Nav-Zeile
        g2.setColor(TEXT);
        String monthLabel = displayedMonth.getMonth().getDisplayName(TextStyle.FULL, Locale.GERMAN)
                + " " + displayedMonth.getYear();
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(monthLabel);
        g2.drawString(monthLabel, (getWidth() - tw) / 2f, top + NAV_H / 2f + fm.getAscent() / 2f - 2);

        g2.setColor(CHIP_RING);
        paintArrow(g2, 17, top + NAV_H / 2, true, hoverNav == 0);
        paintArrow(g2, getWidth() - 17, top + NAV_H / 2, false, hoverNav == 2);

        // Wochentage
        String[] wd = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
        g2.setColor(TEXT_MUTED);
        for (int c = 0; c < 7; c++) {
            String s = wd[c];
            int sw = fm.stringWidth(s);
            g2.drawString(s, c * CELL_SIZE + (CELL_SIZE - sw) / 2f, top + NAV_H + WEEKDAY_H - 5);
        }

        // Tage
        LocalDate first = displayedMonth.atDay(1);
        int leading = first.getDayOfWeek().getValue() - 1;
        int gridTop = top + NAV_H + WEEKDAY_H;
        LocalDate start = model.getStartDate();
        LocalDate end = model.getEndDate();
        LocalDate rangeEndPreview = end != null ? end : hoverDate;

        for (int i = 0; i < displayedMonth.lengthOfMonth(); i++) {
            LocalDate day = displayedMonth.atDay(i + 1);
            int idx = leading + i;
            int col = idx % 7;
            int row = idx / 7;
            int cx = col * CELL_SIZE;
            int cy = gridTop + row * CELL_SIZE;

            boolean inRange = start != null && rangeEndPreview != null
                    && !day.isBefore(minDate(start, rangeEndPreview)) && !day.isAfter(maxDate(start, rangeEndPreview));
            boolean isStart = start != null && day.equals(start);
            boolean isEnd = end != null && day.equals(end);

            if (inRange && !isStart && !isEnd) {
                g2.setColor(RANGE_BAND);
                g2.fillRect(cx, cy + 4, CELL_SIZE, CELL_SIZE - 8);
            }
            if (isStart || isEnd) {
                Ellipse2D dot = new Ellipse2D.Float(cx + 3, cy + 3, CELL_SIZE - 6, CELL_SIZE - 6);
                g2.setPaint(new GradientPaint(cx, cy, TOP_COLOR, cx, cy + CELL_SIZE, BOTTOM_COLOR));
                g2.fill(dot);
            } else if (day.equals(hoverDate)) {
                g2.setColor(HOVER);
                g2.fillOval(cx + 3, cy + 3, CELL_SIZE - 6, CELL_SIZE - 6);
            }

            g2.setColor(isStart || isEnd ? Color.WHITE : TEXT);
            String s = String.valueOf(i + 1);
            int sw = fm.stringWidth(s);
            g2.drawString(s, cx + (CELL_SIZE - sw) / 2f, cy + (CELL_SIZE + fm.getAscent() - fm.getDescent()) / 2f);
        }

        g2.setClip(oldClip);
    }

    private static LocalDate minDate(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    private static LocalDate maxDate(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private void paintArrow(Graphics2D g2, int cx, int cy, boolean left, boolean hovered) {
        Path2D p = new Path2D.Float();
        int s = 5;
        if (left) {
            p.moveTo(cx + s, cy - s);
            p.lineTo(cx - s, cy);
            p.lineTo(cx + s, cy + s);
        } else {
            p.moveTo(cx - s, cy - s);
            p.lineTo(cx + s, cy);
            p.lineTo(cx - s, cy + s);
        }
        g2.setColor(hovered ? Color.WHITE : CHIP_RING);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(p);
    }
}
