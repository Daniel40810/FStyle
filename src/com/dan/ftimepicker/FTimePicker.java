package com.dan.ftimepicker;

import com.dan.fstyle.FAnimationConfig;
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
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeListener;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * F-Style Zeit-Wähler: Text-Eingabefeld oben, darunter ein analoges,
 * Glass-Overlay-Ziffernblatt im ReagenzglasBar/Laboratory-Dark-Look mit
 * Dreh-Gesten fuer Stunden- und Minutenzeiger.
 *
 * <p>Im 24-Stunden-Modus (Standard) zeigt das Zifferblatt einen aeusseren
 * Ring 1–12 und einen inneren Ring 13–24/0 (europaeische Bahnhofsuhr) — beide
 * per Klick/Drag bedienbar, eindeutig ohne AM/PM. Im 12-Stunden-Modus zeigt
 * ein kleines Badge unterhalb des Drehpunkts AM/PM an und ist antippbar.</p>
 *
 * <p>Rendert und validiert ausschliesslich gegen ein {@link FTimePickerModel}
 * (Default: {@link DefaultFTimePickerModel}).</p>
 */
public class FTimePicker extends JPanel {

    private FTimePickerModel model;
    private PropertyChangeListener modelListener;

    private FTimePickerMode mode = FTimePickerMode.ANALOG;
    private boolean showSeconds = false;
    private boolean use24Hour = true;
    private boolean animated = true;
    private int minuteStep = 1;

    private Color hourColor = new Color(0x00, 0xB5, 0xAD);
    private Color minuteColor = new Color(0x8B, 0x00, 0x24);
    private Color secondColor = new Color(0xC0, 0xC0, 0xC0);
    private Color glowColor = FTheme.getInstance().getPrimary();

    private String timeFormat;
    private boolean customTimeFormat = false;
    private DateTimeFormatter formatter;

    private final JTextField timeField;
    private final JButton clearButton;
    private final ClockView clockView;

    public FTimePicker() {
        super(new BorderLayout(0, 8));
        setOpaque(false);

        this.model = new DefaultFTimePickerModel();
        rebuildFormatter();

        timeField = new JTextField();
        timeField.setColumns(8);
        timeField.setFont(FTheme.getInstance().getFont(FFontRole.BODY));
        timeField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FTheme.getInstance().getGlassRim(), 1, true),
                new EmptyBorder(4, 8, 4, 8)));
        timeField.addActionListener(this::onFieldCommit);
        timeField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                onFieldCommit(null);
            }
        });

        clearButton = new JButton("\u2715");
        clearButton.setFocusPainted(false);
        clearButton.setToolTipText("Auswahl loeschen");
        clearButton.addActionListener(e -> setSelectedTime(null));

        JPanel inputRow = new JPanel(new BorderLayout(4, 0));
        inputRow.setOpaque(false);
        inputRow.add(timeField, BorderLayout.CENTER);
        inputRow.add(clearButton, BorderLayout.EAST);

        clockView = new ClockView();

        modelListener = evt -> {
            if ("time".equals(evt.getPropertyName())) {
                updateFieldText();
            }
            clockView.onTimeChanged();
        };
        model.addPropertyChangeListener(modelListener);

        add(inputRow, BorderLayout.NORTH);
        add(clockView, BorderLayout.CENTER);

        setPreferredSize(new java.awt.Dimension(280, 320));
        updateFieldText();
    }

    // ------------------------------------------------------------------
    // Feld-Parsing
    // ------------------------------------------------------------------

    private void onFieldCommit(ActionEvent e) {
        String text = timeField.getText().trim();
        if (text.isEmpty()) {
            setSelectedTime(null);
            return;
        }
        try {
            LocalTime parsed = LocalTime.parse(text, formatter);
            setSelectedTime(parsed);
        } catch (DateTimeParseException ex) {
            updateFieldText();
        }
    }

    private void updateFieldText() {
        LocalTime t = model.getTime();
        timeField.setText(t == null ? "" : formatter.format(t));
    }

    private void rebuildFormatter() {
        if (!customTimeFormat) {
            timeFormat = showSeconds ? "HH:mm:ss" : "HH:mm";
        }
        formatter = DateTimeFormatter.ofPattern(timeFormat, Locale.GERMANY);
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FTimePickerModel getModel() {
        return model;
    }

    public void setModel(FTimePickerModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        updateFieldText();
        clockView.onTimeChanged();
    }

    public LocalTime getSelectedTime() {
        return model.getTime();
    }

    public void setSelectedTime(LocalTime time) {
        model.setTime(time);
    }

    public FTimePickerMode getMode() {
        return mode;
    }

    public void setMode(FTimePickerMode mode) {
        this.mode = mode;
        clockView.repaint();
    }

    public boolean isShowSeconds() {
        return showSeconds;
    }

    public void setShowSeconds(boolean showSeconds) {
        this.showSeconds = showSeconds;
        rebuildFormatter();
        updateFieldText();
        clockView.repaint();
    }

    public boolean isUse24Hour() {
        return use24Hour;
    }

    public void setUse24Hour(boolean use24Hour) {
        this.use24Hour = use24Hour;
        clockView.repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            clockView.snapToTarget();
        }
        clockView.repaint();
    }

    public int getMinuteStep() {
        return minuteStep;
    }

    public void setMinuteStep(int minuteStep) {
        if (minuteStep < 1 || minuteStep > 30) {
            throw new IllegalArgumentException("minuteStep muss zwischen 1 und 30 liegen");
        }
        this.minuteStep = minuteStep;
    }

    public Color getHourColor() {
        return hourColor;
    }

    public void setHourColor(Color hourColor) {
        this.hourColor = hourColor;
        clockView.repaint();
    }

    public Color getMinuteColor() {
        return minuteColor;
    }

    public void setMinuteColor(Color minuteColor) {
        this.minuteColor = minuteColor;
        clockView.repaint();
    }

    public Color getSecondColor() {
        return secondColor;
    }

    public void setSecondColor(Color secondColor) {
        this.secondColor = secondColor;
        clockView.repaint();
    }

    public Color getGlowColor() {
        return glowColor;
    }

    public void setGlowColor(Color glowColor) {
        this.glowColor = glowColor;
        clockView.repaint();
    }

    public String getTimeFormat() {
        return timeFormat;
    }

    public void setTimeFormat(String timeFormat) {
        this.timeFormat = timeFormat;
        this.customTimeFormat = true;
        this.formatter = DateTimeFormatter.ofPattern(timeFormat, Locale.GERMANY);
        updateFieldText();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        timeField.setEnabled(enabled);
        clearButton.setEnabled(enabled);
        clockView.setEnabled(enabled);
        clockView.repaint();
    }

    // ==================================================================
    // Innerer Ziffernblatt-Bereich
    // ==================================================================

    private enum DragMode { NONE, HOUR, MINUTE }

    private final class ClockView extends JComponent {

        private final Timer timer;

        private double currentHourAngle, targetHourAngle;
        private double currentMinuteAngle, targetMinuteAngle;
        private double currentSecondAngle, targetSecondAngle;

        private DragMode dragMode = DragMode.NONE;
        private boolean pressedRingIsInner = false;

        private boolean hourRingHover = false;
        private boolean minuteRingHover = false;

        private Point2D.Float ripplePoint;
        private float rippleProgress = 1f;

        private float cachedCx, cachedCy, cachedRadius;
        private final Map<Integer, Point2D.Float> outerHourHotspots = new HashMap<>();
        private final Map<Integer, Point2D.Float> innerHourHotspots = new HashMap<>();
        private Rectangle ampmBadgeBounds = new Rectangle();

        ClockView() {
            setOpaque(false);
            setPreferredSize(new java.awt.Dimension(260, 260));

            timer = new Timer(16, e -> tick());

            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    handlePress(e.getX(), e.getY());
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    handleDrag(e.getX(), e.getY());
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    handleRelease();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hourRingHover = false;
                    minuteRingHover = false;
                    ensureRunning();
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    handleDrag(e.getX(), e.getY());
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    updateHover(e.getX(), e.getY());
                }
            });
        }

        void onTimeChanged() {
            recomputeTargets();
            ensureRunning();
        }

        void snapToTarget() {
            currentHourAngle = targetHourAngle;
            currentMinuteAngle = targetMinuteAngle;
            currentSecondAngle = targetSecondAngle;
        }

        private void recomputeTargets() {
            LocalTime t = model.getTime();
            int hour = (t != null) ? t.getHour() : 0;
            int minute = (t != null) ? t.getMinute() : 0;
            int second = (t != null) ? t.getSecond() : 0;

            targetHourAngle = (hour % 12) * 30.0 + minute * 0.5;
            targetMinuteAngle = minute * 6.0 + second * 0.1;
            targetSecondAngle = second * 6.0;

            if (!isAnimated()) {
                snapToTarget();
            }
        }

        private void ensureRunning() {
            if (isAnimated() && !timer.isRunning()) {
                timer.start();
            }
            if (!isAnimated()) {
                repaint();
            }
        }

        // --------------------------------------------------------------
        // Mausbedienung / Hit-Testing
        // --------------------------------------------------------------

        private void handlePress(int x, int y) {
            if (!isEnabled()) {
                return;
            }
            if (!use24Hour && ampmBadgeBounds.contains(x, y)) {
                toggleAmPm();
                return;
            }

            Integer outerHit = nearestHotspot(outerHourHotspots, x, y);
            if (outerHit != null) {
                setHourFromRing(outerHit, false);
                dragMode = DragMode.HOUR;
                pressedRingIsInner = false;
                return;
            }
            if (use24Hour) {
                Integer innerHit = nearestHotspot(innerHourHotspots, x, y);
                if (innerHit != null) {
                    setHourFromRing(innerHit, true);
                    dragMode = DragMode.HOUR;
                    pressedRingIsInner = true;
                    return;
                }
            }

            float dx = x - cachedCx;
            float dy = y - cachedCy;
            float dist = (float) Math.hypot(dx, dy);
            float frac = cachedRadius <= 0 ? 0 : dist / cachedRadius;

            if (frac >= 0.58f && frac <= 0.83f) {
                dragMode = DragMode.HOUR;
                pressedRingIsInner = false;
                applyHourAngle(dx, dy, false);
            } else if (use24Hour && frac >= 0.30f && frac < 0.58f) {
                dragMode = DragMode.HOUR;
                pressedRingIsInner = true;
                applyHourAngle(dx, dy, true);
            } else if (frac > 0.83f && frac <= 1.05f) {
                dragMode = DragMode.MINUTE;
                applyMinuteAngle(dx, dy);
            } else {
                dragMode = DragMode.NONE;
            }
        }

        private void handleDrag(int x, int y) {
            if (dragMode == DragMode.NONE || !isEnabled()) {
                return;
            }
            float dx = x - cachedCx;
            float dy = y - cachedCy;
            if (dragMode == DragMode.HOUR) {
                applyHourAngle(dx, dy, pressedRingIsInner);
            } else if (dragMode == DragMode.MINUTE) {
                applyMinuteAngle(dx, dy);
            }
        }

        private void handleRelease() {
            if (dragMode != DragMode.NONE) {
                double angle = (dragMode == DragMode.HOUR) ? currentHourAngle : currentMinuteAngle;
                float r = cachedRadius * (dragMode == DragMode.HOUR
                        ? (pressedRingIsInner ? 0.42f : 0.70f) : 0.90f);
                ripplePoint = pointAt(cachedCx, cachedCy, r, angle);
                rippleProgress = 0f;
            }
            dragMode = DragMode.NONE;
            ensureRunning();
        }

        private void updateHover(int x, int y) {
            float dx = x - cachedCx;
            float dy = y - cachedCy;
            float dist = (float) Math.hypot(dx, dy);
            float frac = cachedRadius <= 0 ? 0 : dist / cachedRadius;

            hourRingHover = frac >= 0.30f && frac <= 0.83f;
            minuteRingHover = frac > 0.83f && frac <= 1.05f;

            boolean clickable = hourRingHover || minuteRingHover
                    || (!use24Hour && ampmBadgeBounds.contains(x, y));
            setCursor(Cursor.getPredefinedCursor(clickable ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            ensureRunning();
        }

        private Integer nearestHotspot(Map<Integer, Point2D.Float> hotspots, int x, int y) {
            float hitRadius = cachedRadius * 0.13f;
            for (Map.Entry<Integer, Point2D.Float> entry : hotspots.entrySet()) {
                Point2D.Float p = entry.getValue();
                if (p.distance(x, y) <= hitRadius) {
                    return entry.getKey();
                }
            }
            return null;
        }

        private double clockAngleOf(float dx, float dy) {
            double deg = Math.toDegrees(Math.atan2(dx, -dy));
            if (deg < 0) {
                deg += 360.0;
            }
            return deg;
        }

        private void applyHourAngle(float dx, float dy, boolean innerRing) {
            double deg = clockAngleOf(dx, dy);
            int raw = (int) Math.round(deg / 30.0) % 12;
            if (raw == 0) {
                raw = 12;
            }
            int hour = innerRing ? (raw == 12 ? 0 : raw + 12) : raw;
            setHourPreservingRest(hour);
            currentHourAngle = deg; // sofortiges, direktes Folgen waehrend Drag
        }

        private void applyMinuteAngle(float dx, float dy) {
            double deg = clockAngleOf(dx, dy);
            int minute = (int) Math.round(deg / 6.0) % 60;
            int step = Math.max(1, minuteStep);
            minute = Math.round(minute / (float) step) * step;
            minute = ((minute % 60) + 60) % 60;
            setMinutePreservingRest(minute);
            currentMinuteAngle = deg;
        }

        private void setHourFromRing(int hotspotHour, boolean innerRing) {
            setHourPreservingRest(hotspotHour);
        }

        private void setHourPreservingRest(int hour) {
            LocalTime base = model.getTime();
            int minute = base != null ? base.getMinute() : 0;
            int second = base != null ? base.getSecond() : 0;
            setSelectedTime(LocalTime.of(hour % 24, minute, second));
        }

        private void setMinutePreservingRest(int minute) {
            LocalTime base = model.getTime();
            int hour = base != null ? base.getHour() : 0;
            int second = base != null ? base.getSecond() : 0;
            setSelectedTime(LocalTime.of(hour, minute % 60, second));
        }

        private void toggleAmPm() {
            LocalTime base = model.getTime();
            int hour = base != null ? base.getHour() : 0;
            int minute = base != null ? base.getMinute() : 0;
            int second = base != null ? base.getSecond() : 0;
            int newHour = (hour + 12) % 24;
            setSelectedTime(LocalTime.of(newHour, minute, second));
        }

        // --------------------------------------------------------------
        // Animation
        // --------------------------------------------------------------

        private void tick() {
            FAnimationConfig anim = FTheme.getInstance().getAnimationConfig();
            boolean dirty = false;

            if (dragMode != DragMode.HOUR) {
                double next = easeAngle(currentHourAngle, targetHourAngle, anim.hoverEaseIn);
                if (next != currentHourAngle) {
                    currentHourAngle = next;
                    dirty = true;
                }
            }
            if (dragMode != DragMode.MINUTE) {
                double next = easeAngle(currentMinuteAngle, targetMinuteAngle, anim.hoverEaseIn);
                if (next != currentMinuteAngle) {
                    currentMinuteAngle = next;
                    dirty = true;
                }
            }
            double nextSec = easeAngle(currentSecondAngle, targetSecondAngle, anim.hoverEaseIn);
            if (nextSec != currentSecondAngle) {
                currentSecondAngle = nextSec;
                dirty = true;
            }

            if (ripplePoint != null && rippleProgress < 1f) {
                rippleProgress = Math.min(1f, rippleProgress + (float) anim.rippleSpeed);
                dirty = true;
                if (rippleProgress >= 1f) {
                    ripplePoint = null;
                }
            }

            if (dirty) {
                repaint();
            } else if (dragMode == DragMode.NONE && !hourRingHover && !minuteRingHover) {
                timer.stop();
            }
        }

        private double easeAngle(double current, double target, double speed) {
            double diff = ((target - current + 540) % 360) - 180;
            if (Math.abs(diff) < 0.3) {
                return target;
            }
            return current + diff * speed;
        }

        // --------------------------------------------------------------
        // Painting
        // --------------------------------------------------------------

        @Override
        protected void paintComponent(Graphics g) {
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

                float pad = 8f;
                float diameter = Math.min(w, h) - 2 * pad;
                float radius = diameter / 2f;
                float cx = w / 2f;
                float cy = h / 2f;
                cachedCx = cx;
                cachedCy = cy;
                cachedRadius = radius;

                Shape face = new Ellipse2D.Float(cx - radius, cy - radius, diameter, diameter);
                g2.setPaint(FIconPaint.liquid(cx - radius, cy - radius, diameter, diameter));
                g2.fill(face);
                FIconPaint.rim(g2, face, FTheme.getInstance().getGeometryConfig().rimStrokeWidth);

                Shape oldClip = g2.getClip();
                g2.clip(face);
                FIconPaint.shine(g2, cx - radius + 3, cy - radius + 3, diameter - 6, diameter * 0.14f);
                if (hourRingHover) {
                    paintRingHighlight(g2, cx, cy, radius * 0.58f, radius * 0.83f);
                }
                if (minuteRingHover) {
                    paintRingHighlight(g2, cx, cy, radius * 0.83f, radius * 1.02f);
                }
                g2.setClip(oldClip);

                paintMinuteTicks(g2, cx, cy, radius);
                paintHourNumbers(g2, cx, cy, radius);

                if (!use24Hour) {
                    paintAmPmBadge(g2, cx, cy, radius);
                }

                paintHand(g2, cx, cy, radius * 0.50f, currentHourAngle, hourColor, 4.5f);
                paintHand(g2, cx, cy, radius * 0.78f, currentMinuteAngle, minuteColor, 3f);
                if (showSeconds) {
                    paintHand(g2, cx, cy, radius * 0.85f, currentSecondAngle, secondColor, 1.4f);
                }

                if (ripplePoint != null) {
                    paintRipple(g2);
                }

                float pivotR = radius * 0.07f;
                Shape pivot = new Ellipse2D.Float(cx - pivotR, cy - pivotR, pivotR * 2, pivotR * 2);
                g2.setColor(FTheme.getInstance().getSurface());
                g2.fill(pivot);
                FIconPaint.rim(g2, pivot, 1.2f);

                if (!isEnabled()) {
                    g2.setColor(new Color(0, 0, 0, 90));
                    g2.fill(face);
                }
            } finally {
                g2.dispose();
            }
        }

        private void paintRingHighlight(Graphics2D g2, float cx, float cy, float rInner, float rOuter) {
            Ellipse2D outer = new Ellipse2D.Float(cx - rOuter, cy - rOuter, rOuter * 2, rOuter * 2);
            Ellipse2D inner = new Ellipse2D.Float(cx - rInner, cy - rInner, rInner * 2, rInner * 2);
            java.awt.geom.Area ring = new java.awt.geom.Area(outer);
            ring.subtract(new java.awt.geom.Area(inner));
            g2.setColor(FIconPaint.alpha(glowColor, 35));
            g2.fill(ring);
        }

        private void paintMinuteTicks(Graphics2D g2, float cx, float cy, float radius) {
            g2.setColor(FIconPaint.alpha(FTheme.getInstance().getTextMuted(), 160));
            for (int i = 0; i < 60; i++) {
                double deg = i * 6.0;
                boolean major = (i % 5 == 0);
                float rOuter = radius * 0.97f;
                float rInner = radius * (major ? 0.90f : 0.94f);
                Point2D.Float p1 = pointAt(cx, cy, rOuter, deg);
                Point2D.Float p2 = pointAt(cx, cy, rInner, deg);
                g2.setStroke(new BasicStroke(major ? 1.8f : 1f));
                g2.draw(new Line2D.Float(p1, p2));
            }
        }

        private void paintHourNumbers(Graphics2D g2, float cx, float cy, float radius) {
            outerHourHotspots.clear();
            innerHourHotspots.clear();

            g2.setFont(FTheme.getInstance().getFont(FFontRole.LABEL));
            FontMetrics fmOuter = g2.getFontMetrics();
            g2.setColor(FTheme.getInstance().getText());
            for (int h = 1; h <= 12; h++) {
                double deg = h * 30.0;
                Point2D.Float p = pointAt(cx, cy, radius * 0.70f, deg);
                outerHourHotspots.put(h, p);
                String s = String.valueOf(h);
                g2.drawString(s, p.x - fmOuter.stringWidth(s) / 2f, p.y + fmOuter.getAscent() / 2f - 2f);
            }

            if (use24Hour) {
                g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
                FontMetrics fmInner = g2.getFontMetrics();
                g2.setColor(FTheme.getInstance().getTextMuted());
                for (int h = 1; h <= 12; h++) {
                    double deg = h * 30.0;
                    Point2D.Float p = pointAt(cx, cy, radius * 0.43f, deg);
                    int displayHour = (h == 12) ? 24 : h + 12;
                    int storedHour = (h == 12) ? 0 : h + 12;
                    innerHourHotspots.put(storedHour, p);
                    String s = String.valueOf(displayHour);
                    g2.drawString(s, p.x - fmInner.stringWidth(s) / 2f, p.y + fmInner.getAscent() / 2f - 2f);
                }
            }
        }

        private void paintAmPmBadge(Graphics2D g2, float cx, float cy, float radius) {
            LocalTime t = model.getTime();
            int hour = (t != null) ? t.getHour() : 0;
            String label = hour < 12 ? "AM" : "PM";

            float bw = radius * 0.5f;
            float bh = radius * 0.22f;
            float bx = cx - bw / 2f;
            float by = cy + radius * 0.30f;
            ampmBadgeBounds.setBounds((int) bx, (int) by, (int) bw, (int) bh);

            Shape badge = new RoundRectangle2D.Float(bx, by, bw, bh, bh * 0.6f, bh * 0.6f);
            g2.setColor(FIconPaint.alpha(FTheme.getInstance().getAccent(), 210));
            g2.fill(badge);
            FIconPaint.rim(g2, badge, 1f);

            g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
            g2.setColor(FTheme.getInstance().getSelectionForeground());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(label, cx - fm.stringWidth(label) / 2f, by + bh / 2f + fm.getAscent() / 2f - 2f);
        }

        private void paintHand(Graphics2D g2, float cx, float cy, float length, double angleDeg,
                                Color color, float width) {
            Point2D.Float tip = pointAt(cx, cy, length, angleDeg);
            g2.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(color);
            g2.draw(new Line2D.Float(cx, cy, tip.x, tip.y));
        }

        private void paintRipple(Graphics2D g2) {
            float maxR = cachedRadius * 0.22f;
            float r = maxR * rippleProgress;
            float alpha = 1f - rippleProgress;
            g2.setColor(FIconPaint.alpha(FTheme.getInstance().getRipple(), (int) (170 * alpha)));
            g2.fill(new Ellipse2D.Float(ripplePoint.x - r, ripplePoint.y - r, r * 2, r * 2));
        }

        private Point2D.Float pointAt(float cx, float cy, float radius, double clockDegrees) {
            double rad = Math.toRadians(clockDegrees);
            float x = (float) (cx + radius * Math.sin(rad));
            float y = (float) (cy - radius * Math.cos(rad));
            return new Point2D.Float(x, y);
        }
    }
}
