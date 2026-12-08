package com.dan.ftogglegroup;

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
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/**
 * Segmentierte, exklusive Toggle-Button-Gruppe ("Sichtmodi"-Umschalter).
 * Ein gleitender "Pill"-Indikator (Türkis-Weinrot-Gradient) markiert die
 * aktive Auswahl und animiert bei Wechsel per Easing an die neue Position.
 */
public class FToggleGroup extends JComponent {

    private static final Color TRACK_BG = new Color(0x1B, 0x1E, 0x28);
    private static final Color TEXT_COLOR = new Color(0xC8, 0xD4, 0xE0);
    private static final Color TEXT_SELECTED = Color.WHITE;
    private static final Color RIM = new Color(140, 200, 255, 100);
    private static final Color PILL_TOP = new Color(0x00, 0xB5, 0xAD);
    private static final Color PILL_BOTTOM = new Color(0x8B, 0x00, 0x24);

    private FToggleGroupModel model = new FToggleGroupModel.DefaultFToggleGroupModel();
    private int arc = 16;
    private int paddingX = 14;
    private int segmentHeight = 32;

    private float pillX = 0f;
    private float pillW = 0f;
    private float pillTargetX = 0f;
    private float pillTargetW = 0f;
    private double animationSpeed = 0.24;
    private int hoverIndex = -1;

    private final Timer timer;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            if ("selectedIndex".equals(evt.getPropertyName())) {
                fireSelectionChanged(model.getSelectedIndex());
            }
            recomputePillTarget();
            ensureRunning();
            revalidate();
            repaint();
        }
    };

    public FToggleGroup() {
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

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int idx = segmentIndexAt(e.getX());
                if (idx >= 0) {
                    model.setSelectedIndex(idx);
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = segmentIndexAt(e.getX());
                if (idx != hoverIndex) {
                    hoverIndex = idx;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverIndex = -1;
                repaint();
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = segmentIndexAt(e.getX());
                if (idx != hoverIndex) {
                    hoverIndex = idx;
                    repaint();
                }
            }
        });
    }

    // ---- Bean-Properties ---------------------------------------------

    public FToggleGroupModel getModel() {
        return model;
    }

    public void setModel(FToggleGroupModel model) {
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        model.addPropertyChangeListener(modelListener);
        recomputePillTarget();
        pillX = pillTargetX;
        pillW = pillTargetW;
        revalidate();
        repaint();
    }

    public int getArc() {
        return arc;
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public int getSegmentHeight() {
        return segmentHeight;
    }

    public void setSegmentHeight(int segmentHeight) {
        this.segmentHeight = Math.max(20, segmentHeight);
        revalidate();
        repaint();
    }

    public double getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(double animationSpeed) {
        this.animationSpeed = animationSpeed;
    }

    public void addFToggleGroupListener(FToggleGroupListener l) {
        listenerList.add(FToggleGroupListener.class, l);
    }

    public void removeFToggleGroupListener(FToggleGroupListener l) {
        listenerList.remove(FToggleGroupListener.class, l);
    }

    private void fireSelectionChanged(int index) {
        for (FToggleGroupListener l : listenerList.getListeners(FToggleGroupListener.class)) {
            l.selectionChanged(index);
        }
    }

    // ---- Layout / Hit-Test ---------------------------------------------

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Graphics g = getGraphics();
        FontMetrics fm;
        if (g != null) {
            fm = g.getFontMetrics(getFontOrDefault());
        } else {
            java.awt.image.BufferedImage scratch =
                    new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = scratch.createGraphics();
            fm = sg.getFontMetrics(getFontOrDefault());
            sg.dispose();
        }
        int w = 8;
        for (int i = 0; i < model.getOptionCount(); i++) {
            w += fm.stringWidth(model.getOption(i).getLabel()) + paddingX * 2;
        }
        return new Dimension(Math.max(w, 60), segmentHeight + 8);
    }

    private Font getFontOrDefault() {
        return getFont() != null ? getFont() : new Font("Segoe UI", Font.PLAIN, 13);
    }

    private float[] segmentX;
    private float[] segmentW;

    private void layoutSegments() {
        int count = model.getOptionCount();
        segmentX = new float[count];
        segmentW = new float[count];
        FontMetrics fm = getFontMetrics(getFontOrDefault());
        float x = 4;
        for (int i = 0; i < count; i++) {
            float w = fm.stringWidth(model.getOption(i).getLabel()) + paddingX * 2;
            segmentX[i] = x;
            segmentW[i] = w;
            x += w;
        }
    }

    private int segmentIndexAt(int mouseX) {
        if (segmentX == null) {
            return -1;
        }
        for (int i = 0; i < segmentX.length; i++) {
            if (mouseX >= segmentX[i] && mouseX < segmentX[i] + segmentW[i]) {
                return i;
            }
        }
        return -1;
    }

    private void recomputePillTarget() {
        layoutSegments();
        int sel = model.getSelectedIndex();
        if (sel < 0 || segmentX == null || sel >= segmentX.length) {
            pillTargetW = 0f;
            return;
        }
        pillTargetX = segmentX[sel];
        pillTargetW = segmentW[sel];
    }

    // ---- Animation -------------------------------------------------------

    private void ensureRunning() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean moving = false;
        float dx = pillTargetX - pillX;
        float dw = pillTargetW - pillW;
        if (Math.abs(dx) > 0.3f || Math.abs(dw) > 0.3f) {
            pillX += dx * animationSpeed;
            pillW += dw * animationSpeed;
            moving = true;
        } else {
            pillX = pillTargetX;
            pillW = pillTargetW;
        }
        repaint();
        if (!moving) {
            timer.stop();
        }
    }

    // ---- Painting -------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(getFontOrDefault());

        if (segmentX == null || segmentX.length != model.getOptionCount()) {
            recomputePillTarget();
            if (pillW == 0f && pillTargetW > 0f) {
                pillX = pillTargetX;
                pillW = pillTargetW;
            }
        }

        int trackH = segmentHeight;
        int trackY = (getHeight() - trackH) / 2;
        int trackW = getWidth() - 8;
        RoundRectangle2D track = new RoundRectangle2D.Float(4, trackY, trackW, trackH, arc, arc);

        g2.setColor(TRACK_BG);
        g2.fill(track);
        g2.setColor(RIM);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(track);

        // Pill-Indikator
        if (pillW > 0.5f) {
            RoundRectangle2D pill = new RoundRectangle2D.Float(pillX, trackY, pillW, trackH, arc, arc);
            g2.setPaint(new GradientPaint(pillX, trackY, PILL_TOP, pillX, trackY + trackH, PILL_BOTTOM));
            g2.fill(pill);
        }

        // Hover-Highlight (nur wenn nicht selektiert)
        if (hoverIndex >= 0 && hoverIndex != model.getSelectedIndex() && segmentX != null) {
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fill(new RoundRectangle2D.Float(segmentX[hoverIndex], trackY, segmentW[hoverIndex], trackH, arc, arc));
        }

        // Labels
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < model.getOptionCount(); i++) {
            String label = model.getOption(i).getLabel();
            int tw = fm.stringWidth(label);
            float cx = segmentX[i] + segmentW[i] / 2f - tw / 2f;
            float cy = trackY + (trackH + fm.getAscent() - fm.getDescent()) / 2f;
            g2.setColor(i == model.getSelectedIndex() ? TEXT_SELECTED : TEXT_COLOR);
            g2.drawString(label, cx, cy);
        }

        g2.dispose();
    }
}
