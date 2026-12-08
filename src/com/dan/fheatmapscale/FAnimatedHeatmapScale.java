package com.dan.fheatmapscale;

import com.dan.fdal.color.PaletteDTO;
import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * FAnimatedHeatmapScale — vertikale (oder horizontale) Farbskala im
 * Laboratory-Dark-Look fuer Heatmaps, Hoehenstufen und Messwert-Mapping.
 *
 * <ul>
 *   <li>Farbrampe aus FHeatmapScaleModel (direkt aus PaletteDTO befuellbar)</li>
 *   <li>Glas-Optik: Rim, Shine, weicher Schatten (Farben aus FTheme)</li>
 *   <li>Indikator-Nadel mit exponentiellem Easing (ein 16ms-Timer)</li>
 *   <li>Hover-Glow, Press-Sink, optionaler Aktiv-Puls</li>
 *   <li>Maus (Klick/Drag/Rad), Tastatur (Pfeile, Bild auf/ab, Pos1/Ende)</li>
 *   <li>Live-Theme-Binding ueber FTheme.ThemeListener (addNotify/removeNotify)</li>
 * </ul>
 */
public class FAnimatedHeatmapScale extends JComponent {

    // ------------------------------------------------------------------
    // Model + Listener
    // ------------------------------------------------------------------

    private DefaultFHeatmapScaleModel model = new DefaultFHeatmapScaleModel();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            String name = evt.getPropertyName();
            if ("value".equals(name)) {
                targetFrac = model.getNormalizedValue();
                ensureRunning();
                fireStateChanged();
            } else {
                gradientDirty = true;
                repaint();
            }
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            gradientDirty = true;
            repaint();
        }
    };

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    private FScaleOrientation orientation = FScaleOrientation.VERTICAL;
    private FScaleLabelFormatter labelFormatter = FScaleLabelFormatter.DEFAULT;
    private int tickCount = 5;
    private boolean showLabels = true;
    private boolean showValuePill = true;
    private boolean animated = true;
    private boolean active = false;
    private int barThickness = 26;
    private int labelGap = 6;
    private double keyIncrement = 0.05;
    private Color needleColor = new Color(0x12, 0x18, 0x20);   // DARK_HOLE

    // ------------------------------------------------------------------
    // Animationszustand (ein Timer, mehrere progress-Felder)
    // ------------------------------------------------------------------

    private Timer timer;
    private double needleFrac = 0.5;    // gezeichnete Nadelposition 0..1
    private double targetFrac = 0.5;    // Zielposition aus dem Model
    private double hoverProgress = 0.0;
    private double pressProgress = 0.0;
    private double glowPulse = 0.0;     // 0..1 zyklisch bei active
    private boolean hovering = false;
    private boolean dragging = false;

    // ------------------------------------------------------------------
    // Paint-Cache
    // ------------------------------------------------------------------

    private LinearGradientPaint cachedGradient;
    private boolean gradientDirty = true;
    private int cachedBarX, cachedBarY, cachedBarW, cachedBarH;

    // ------------------------------------------------------------------
    // Konstruktion
    // ------------------------------------------------------------------

    public FAnimatedHeatmapScale() {
        setOpaque(false);
        setFocusable(true);
        setPreferredSize(new Dimension(96, 260));
        model.addPropertyChangeListener(modelListener);
        targetFrac = model.getNormalizedValue();
        needleFrac = targetFrac;
        installTimer();
        installMouse();
        installKeyboard();
    }

    /** Bequem-Konstruktor: Rampe direkt aus einer COLOR_ADMIN-Palette. */
    public FAnimatedHeatmapScale(PaletteDTO palette) {
        this();
        model.setPalette(palette);
    }

    private void installTimer() {
        int interval = FTheme.getInstance().getAnimationConfig().timerIntervalMs;
        if (interval <= 0) {
            interval = 16;
        }
        timer = new Timer(interval, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
        timer.setRepeats(true);
    }

    // ------------------------------------------------------------------
    // Theme-Binding: GC-sicher ueber addNotify/removeNotify
    // ------------------------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        if (timer != null) {
            timer.stop();
        }
        super.removeNotify();
    }

    // ------------------------------------------------------------------
    // Animation
    // ------------------------------------------------------------------

    private void tick() {
        FAnimationConfig anim = FTheme.getInstance().getAnimationConfig();
        boolean busy = false;

        // Nadel-Easing: schneller Anlauf, sanftes Einschwingen
        double dist = targetFrac - needleFrac;
        if (dist != 0.0) {
            double speed = (Math.abs(dist) > 0.08) ? anim.hoverEaseIn : anim.hoverEaseOut;
            if (!animated) {
                needleFrac = targetFrac;
            } else {
                needleFrac += dist * Math.max(0.02, speed);
                if (Math.abs(targetFrac - needleFrac) < anim.settleThreshold) {
                    needleFrac = targetFrac;
                } else {
                    busy = true;
                }
            }
        }

        // Hover-Glow ein-/ausblenden
        double hoverTarget = (hovering || dragging || isFocusOwner()) ? 1.0 : 0.0;
        double hDist = hoverTarget - hoverProgress;
        if (hDist != 0.0) {
            double speed = (hDist > 0) ? anim.hoverEaseIn : anim.hoverEaseOut;
            hoverProgress += hDist * speed;
            if (Math.abs(hoverTarget - hoverProgress) < anim.settleThreshold) {
                hoverProgress = hoverTarget;
            } else {
                busy = true;
            }
        }

        // Press-Sink
        double pressTarget = dragging ? 1.0 : 0.0;
        double pDist = pressTarget - pressProgress;
        if (pDist != 0.0) {
            pressProgress += pDist * anim.hoverEaseIn;
            if (Math.abs(pressTarget - pressProgress) < anim.settleThreshold) {
                pressProgress = pressTarget;
            } else {
                busy = true;
            }
        }

        // Aktiv-Puls (zyklisch, laeuft nur wenn active && animated)
        if (active && animated) {
            glowPulse += 0.06;
            if (glowPulse > Math.PI * 2) {
                glowPulse -= Math.PI * 2;
            }
            busy = true;
        }

        repaint();
        if (!busy) {
            timer.stop();
        }
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    // ------------------------------------------------------------------
    // Eingabe
    // ------------------------------------------------------------------

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                ensureRunning();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                ensureRunning();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                dragging = true;
                applyPointerValue(e.getX(), e.getY());
                ensureRunning();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
                ensureRunning();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                applyPointerValue(e.getX(), e.getY());
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double step = keyIncrement * (e.getWheelRotation() < 0 ? 1 : -1);
                nudge(step);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);
    }

    private void installKeyboard() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP:
                    case KeyEvent.VK_RIGHT:
                        nudge(keyIncrement);
                        break;
                    case KeyEvent.VK_DOWN:
                    case KeyEvent.VK_LEFT:
                        nudge(-keyIncrement);
                        break;
                    case KeyEvent.VK_PAGE_UP:
                        nudge(keyIncrement * 4);
                        break;
                    case KeyEvent.VK_PAGE_DOWN:
                        nudge(-keyIncrement * 4);
                        break;
                    case KeyEvent.VK_HOME:
                        model.setValue(model.getMinimum());
                        break;
                    case KeyEvent.VK_END:
                        model.setValue(model.getMaximum());
                        break;
                    default:
                        break;
                }
            }
        });
    }

    private void nudge(double fracDelta) {
        double range = model.getMaximum() - model.getMinimum();
        model.setValue(model.getValue() + fracDelta * range);
    }

    private void applyPointerValue(int px, int py) {
        int[] bar = barBounds();
        double frac;
        if (orientation == FScaleOrientation.VERTICAL) {
            frac = 1.0 - (double) (py - bar[1]) / (double) bar[3];
        } else {
            frac = (double) (px - bar[0]) / (double) bar[2];
        }
        frac = Math.max(0.0, Math.min(1.0, frac));
        double range = model.getMaximum() - model.getMinimum();
        model.setValue(model.getMinimum() + frac * range);
    }

    // ------------------------------------------------------------------
    // Layout-Berechnung
    // ------------------------------------------------------------------

    /** Bar-Rechteck als {x, y, w, h} innerhalb der Komponente. */
    private int[] barBounds() {
        int pad = 10;
        int labelSpace = showLabels ? labelSpace() : 0;
        int w = getWidth();
        int h = getHeight();
        if (orientation == FScaleOrientation.VERTICAL) {
            int barX = pad + labelSpace + labelGap;
            int barW = Math.min(barThickness, Math.max(8, w - barX - pad - 14));
            int barY = pad + 6;
            int barH = Math.max(20, h - 2 * barY);
            return new int[]{barX, barY, barW, barH};
        } else {
            int barY = pad;
            int barH = Math.min(barThickness, Math.max(8, h - barY - pad - (showLabels ? 18 : 0) - 14));
            int barX = pad + 6;
            int barW = Math.max(20, w - 2 * barX);
            return new int[]{barX, barY, barW, barH};
        }
    }

    private int labelSpace() {
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION);
        FontMetrics fm = getFontMetrics(f);
        String longest = labelFormatter.format(model.getMaximum());
        String minTxt = labelFormatter.format(model.getMinimum());
        if (fm.stringWidth(minTxt) > fm.stringWidth(longest)) {
            longest = minTxt;
        }
        return fm.stringWidth(longest);
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            FTheme theme = FTheme.getInstance();
            int[] bar = barBounds();
            int bx = bar[0], by = bar[1], bw = bar[2], bh = bar[3];
            int arc = Math.min(theme.getGeometryConfig().arc, Math.min(bw, bh));

            RoundRectangle2D barShape = new RoundRectangle2D.Float(bx, by, bw, bh, arc, arc);

            paintShadow(g2, theme, bx, by, bw, bh, arc);
            paintGradientBar(g2, barShape, bx, by, bw, bh);
            paintShine(g2, theme, barShape, bx, by, bw, bh, arc);
            paintRim(g2, theme, barShape);
            if (showLabels) {
                paintTicks(g2, theme, bx, by, bw, bh);
            }
            paintNeedle(g2, theme, bx, by, bw, bh);
        } finally {
            g2.dispose();
        }
    }

    private void paintShadow(Graphics2D g2, FTheme theme, int bx, int by, int bw, int bh, int arc) {
        int off = theme.getGeometryConfig().shadowOffset;
        g2.setColor(FColors.withAlpha(theme.getShadow(), 70));
        g2.fill(new RoundRectangle2D.Float(bx + off * 0.5f, by + off * 0.5f, bw, bh, arc, arc));
    }

    private void paintGradientBar(Graphics2D g2, Shape barShape, int bx, int by, int bw, int bh) {
        if (gradientDirty || cachedGradient == null
                || cachedBarX != bx || cachedBarY != by || cachedBarW != bw || cachedBarH != bh) {
            cachedGradient = buildGradient(bx, by, bw, bh);
            cachedBarX = bx;
            cachedBarY = by;
            cachedBarW = bw;
            cachedBarH = bh;
            gradientDirty = false;
        }
        Paint old = g2.getPaint();
        g2.setPaint(cachedGradient);
        g2.fill(barShape);
        g2.setPaint(old);
    }

    private LinearGradientPaint buildGradient(int bx, int by, int bw, int bh) {
        List<Color> colors = model.getColors();
        int n = colors.size();
        float[] fractions = new float[n];
        Color[] stops = new Color[n];
        for (int i = 0; i < n; i++) {
            fractions[i] = (n == 1) ? 0f : (float) i / (float) (n - 1);
            stops[i] = colors.get(i);
        }
        if (orientation == FScaleOrientation.VERTICAL) {
            // Index 0 = Minimum = unten
            return new LinearGradientPaint(bx, by + bh, bx, by, fractions, stops);
        }
        return new LinearGradientPaint(bx, by, bx + bw, by, fractions, stops);
    }

    private void paintShine(Graphics2D g2, FTheme theme, Shape barShape,
                            int bx, int by, int bw, int bh, int arc) {
        Shape oldClip = g2.getClip();
        g2.clip(barShape);
        Color hi = theme.getGlassHighlight();
        if (orientation == FScaleOrientation.VERTICAL) {
            // Vertikaler Glanzstreifen entlang der linken Kante
            float shineW = Math.max(3f, bw * 0.28f);
            g2.setPaint(new LinearGradientPaint(
                    bx + 2, by, bx + 2 + shineW, by,
                    new float[]{0f, 1f},
                    new Color[]{FColors.withAlpha(hi, 110), FColors.withAlpha(hi, 0)}));
            g2.fill(new Rectangle2D.Float(bx + 2, by + 3, shineW, bh - 6));
        } else {
            float shineH = Math.max(3f, bh * 0.32f);
            g2.setPaint(new LinearGradientPaint(
                    bx, by + 2, bx, by + 2 + shineH,
                    new float[]{0f, 1f},
                    new Color[]{FColors.withAlpha(hi, 110), FColors.withAlpha(hi, 0)}));
            g2.fill(new Rectangle2D.Float(bx + 3, by + 2, bw - 6, shineH));
        }
        g2.setClip(oldClip);
    }

    private void paintRim(Graphics2D g2, FTheme theme, Shape barShape) {
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(theme.getGeometryConfig().rimStrokeWidth));
        g2.setColor(theme.getGlassRim());
        g2.draw(barShape);
        g2.setStroke(oldStroke);
    }

    private void paintTicks(Graphics2D g2, FTheme theme, int bx, int by, int bw, int bh) {
        Font f = theme.getFont(FFontRole.CAPTION);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int ticks = Math.max(2, tickCount);
        double min = model.getMinimum();
        double max = model.getMaximum();

        for (int i = 0; i < ticks; i++) {
            double t = (double) i / (double) (ticks - 1);
            double val = min + t * (max - min);
            String txt = labelFormatter.format(val);

            if (orientation == FScaleOrientation.VERTICAL) {
                int y = (int) Math.round(by + bh - t * bh);
                g2.setColor(FColors.withAlpha(theme.getTextMuted(), 140));
                g2.drawLine(bx - 4, y, bx - 1, y);
                g2.setColor(theme.getTextMuted());
                g2.drawString(txt, bx - labelGap - 4 - fm.stringWidth(txt),
                        y + (fm.getAscent() - fm.getDescent()) / 2);
            } else {
                int x = (int) Math.round(bx + t * bw);
                g2.setColor(FColors.withAlpha(theme.getTextMuted(), 140));
                g2.drawLine(x, by + bh + 1, x, by + bh + 4);
                g2.setColor(theme.getTextMuted());
                g2.drawString(txt, x - fm.stringWidth(txt) / 2, by + bh + 6 + fm.getAscent());
            }
        }
    }

    private void paintNeedle(Graphics2D g2, FTheme theme, int bx, int by, int bw, int bh) {
        double sink = 1.0 - pressProgress * 0.10;     // Press-Sink: Groesse -10 %
        float size = (float) (7.0 * (1.0 + hoverProgress * 0.15) * sink);

        float nx, ny;
        if (orientation == FScaleOrientation.VERTICAL) {
            ny = (float) (by + bh - needleFrac * bh);
            nx = bx + bw;
        } else {
            nx = (float) (bx + needleFrac * bw);
            ny = by + bh;
        }

        // Glow-Halo (Ring per Area-Subtraktion, ueberdeckt die Nadel nicht)
        float glowAlpha = (float) hoverProgress;
        if (active) {
            glowAlpha = Math.max(glowAlpha, 0.55f + 0.35f * (float) Math.sin(glowPulse));
        }
        if (glowAlpha > 0.02f) {
            float r = size * 2.6f;
            Area halo = new Area(new Ellipse2D.Float(nx - r, ny - r, r * 2, r * 2));
            halo.subtract(new Area(new Ellipse2D.Float(nx - size, ny - size, size * 2, size * 2)));
            g2.setColor(FColors.withAlpha(theme.getGlow(), (int) (90 * glowAlpha)));
            g2.fill(halo);
        }

        // Nadel: Dreieck zeigt in die Skala hinein + Querlinie
        Path2D tri = new Path2D.Float();
        if (orientation == FScaleOrientation.VERTICAL) {
            tri.moveTo(nx + 2, ny - size);
            tri.lineTo(nx + 2, ny + size);
            tri.lineTo(nx + 2 - size * 1.4f, ny);
            tri.closePath();
            g2.setColor(FColors.withAlpha(needleColor, 230));
            g2.fill(tri);
            g2.setColor(FColors.withAlpha(theme.getPrimary(), 200));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawLine(bx + 1, (int) ny, bx + bw - 1, (int) ny);
        } else {
            tri.moveTo(nx - size, ny + 2);
            tri.lineTo(nx + size, ny + 2);
            tri.lineTo(nx, ny + 2 - size * 1.4f);
            tri.closePath();
            g2.setColor(FColors.withAlpha(needleColor, 230));
            g2.fill(tri);
            g2.setColor(FColors.withAlpha(theme.getPrimary(), 200));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawLine((int) nx, by + 1, (int) nx, by + bh - 1);
        }

        // Glanzpunkt auf der Nadel
        g2.setColor(new Color(234, 251, 255, 170));
        g2.fill(new Ellipse2D.Float(
                (orientation == FScaleOrientation.VERTICAL) ? nx - size * 0.4f : nx - 1f,
                (orientation == FScaleOrientation.VERTICAL) ? ny - 1f : ny - size * 0.4f,
                2f, 2f));

        // Werte-Pill bei Hover/Drag/Aktiv
        if (showValuePill && (hoverProgress > 0.05 || active)) {
            paintValuePill(g2, theme, nx, ny, glowAlpha);
        }
    }

    private void paintValuePill(Graphics2D g2, FTheme theme, float nx, float ny, float alpha) {
        double range = model.getMaximum() - model.getMinimum();
        double displayVal = model.getMinimum() + needleFrac * range;
        String txt = labelFormatter.format(displayVal);

        Font f = theme.getFont(FFontRole.CAPTION);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(txt);
        int th = fm.getHeight();
        int padX = 7, padY = 3;
        int pw = tw + 2 * padX;
        int ph = th + 2 * padY;

        float px, py;
        if (orientation == FScaleOrientation.VERTICAL) {
            px = nx + 14;
            py = ny - ph / 2f;
        } else {
            px = nx - pw / 2f;
            py = ny + 12;
        }
        // Am Komponentenrand einklemmen
        px = Math.max(1, Math.min(px, getWidth() - pw - 1));
        py = Math.max(1, Math.min(py, getHeight() - ph - 1));

        int a = Math.max(40, (int) (255 * Math.min(1f, alpha + 0.25f)));
        RoundRectangle2D pill = new RoundRectangle2D.Float(px, py, pw, ph, ph, ph);
        g2.setColor(FColors.withAlpha(theme.getSurface(), a));
        g2.fill(pill);
        g2.setStroke(new BasicStroke(1.1f));
        g2.setColor(FColors.withAlpha(theme.getGlassRim(), (int) (a * 0.8f)));
        g2.draw(pill);
        g2.setColor(FColors.withAlpha(theme.getText(), a));
        g2.drawString(txt, px + padX, py + padY + fm.getAscent());
    }

    // ------------------------------------------------------------------
    // Public API: Model + ChangeListener
    // ------------------------------------------------------------------

    public DefaultFHeatmapScaleModel getModel() {
        return model;
    }

    public void setModel(DefaultFHeatmapScaleModel newModel) {
        if (newModel == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        this.model.removePropertyChangeListener(modelListener);
        this.model = newModel;
        this.model.addPropertyChangeListener(modelListener);
        targetFrac = model.getNormalizedValue();
        gradientDirty = true;
        ensureRunning();
        repaint();
    }

    /** Kurzweg: Palette aus COLOR_ADMIN auf das aktuelle Model anwenden. */
    public void setPalette(PaletteDTO palette) {
        model.setPalette(palette);
    }

    /** Kurzweg: Realwert setzen (klemmt auf [min .. max], animiert zur Position). */
    public void setValue(double value) {
        model.setValue(value);
    }

    public double getValue() {
        return model.getValue();
    }

    public void addChangeListener(ChangeListener l) {
        listenerList.add(ChangeListener.class, l);
    }

    public void removeChangeListener(ChangeListener l) {
        listenerList.remove(ChangeListener.class, l);
    }

    private void fireStateChanged() {
        ChangeEvent event = new ChangeEvent(this);
        Object[] listeners = listenerList.getListenerList();
        for (int i = listeners.length - 2; i >= 0; i -= 2) {
            if (listeners[i] == ChangeListener.class) {
                ((ChangeListener) listeners[i + 1]).stateChanged(event);
            }
        }
    }

    // ------------------------------------------------------------------
    // Bean-Getter/Setter
    // ------------------------------------------------------------------

    public FScaleOrientation getOrientation() {
        return orientation;
    }

    public void setOrientation(FScaleOrientation orientation) {
        if (orientation == null) {
            orientation = FScaleOrientation.VERTICAL;
        }
        this.orientation = orientation;
        gradientDirty = true;
        revalidate();
        repaint();
    }

    public int getTickCount() {
        return tickCount;
    }

    public void setTickCount(int tickCount) {
        this.tickCount = Math.max(2, tickCount);
        repaint();
    }

    public FScaleLabelFormatter getLabelFormatter() {
        return labelFormatter;
    }

    public void setLabelFormatter(FScaleLabelFormatter labelFormatter) {
        this.labelFormatter = (labelFormatter != null) ? labelFormatter : FScaleLabelFormatter.DEFAULT;
        revalidate();
        repaint();
    }

    public boolean isShowLabels() {
        return showLabels;
    }

    public void setShowLabels(boolean showLabels) {
        this.showLabels = showLabels;
        revalidate();
        repaint();
    }

    public boolean isShowValuePill() {
        return showValuePill;
    }

    public void setShowValuePill(boolean showValuePill) {
        this.showValuePill = showValuePill;
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            needleFrac = targetFrac;
        }
        ensureRunning();
        repaint();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
        ensureRunning();
        repaint();
    }

    public int getBarThickness() {
        return barThickness;
    }

    public void setBarThickness(int barThickness) {
        this.barThickness = Math.max(8, barThickness);
        gradientDirty = true;
        revalidate();
        repaint();
    }

    public double getKeyIncrement() {
        return keyIncrement;
    }

    public void setKeyIncrement(double keyIncrement) {
        this.keyIncrement = Math.max(0.001, Math.min(0.5, keyIncrement));
    }

    public Color getNeedleColor() {
        return needleColor;
    }

    public void setNeedleColor(Color needleColor) {
        this.needleColor = (needleColor != null) ? needleColor : new Color(0x12, 0x18, 0x20);
        repaint();
    }
}
