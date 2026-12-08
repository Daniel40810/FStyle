package com.dan.fdraghandle;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.event.EventListenerList;

/**
 * Vertikale, drag-sortierbare Zeilenliste im "Laboratory Dark" F-Stil.
 * Jede Zeile hat links einen Griff-Bereich (Punkte/Linien) — nur dort
 * startet ein Drag. Umgeordnete Zeilen gleiten animiert in ihre neue
 * Position, die gezogene Zeile folgt direkt dem Mauszeiger.
 */
public class FDragHandleList extends JPanel {

    private static final Color BG = new Color(0x12, 0x14, 0x1E);
    private static final Color ROW_BG = new Color(0x1B, 0x25, 0x30);
    private static final Color ROW_BG_HOVER = new Color(0x22, 0x2F, 0x3C);
    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE_RED = new Color(0x8B, 0x00, 0x24);
    private static final Color GRIP_COLOR = new Color(140, 200, 255, 160);
    private static final Color TEXT_COLOR = Color.WHITE;
    private static final Color OK_COLOR = new Color(0x00, 0xCC, 0x66);
    private static final Color BAD_COLOR = new Color(0xB3, 0x00, 0x1B);

    private FDragListModel model = new FDragListModel.DefaultFDragListModel();
    private int rowHeight = 44;
    private int gripWidth = 28;
    private int arc = 12;
    private FGripStyle gripStyle = FGripStyle.DOTS;
    private double animationSpeed = 0.25;

    private final Map<FDragItem, Float> animY = new IdentityHashMap<FDragItem, Float>();
    private final Timer timer;

    private int hoverIndex = -1;
    private FDragItem draggingItem = null;
    private int dragStartIndex = -1;
    private float dragMouseY = 0f;
    private int dragOffsetInRow = 0;

    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(java.beans.PropertyChangeEvent evt) {
            revalidate();
            repaint();
        }
    };

    public FDragHandleList() {
        setOpaque(true);
        setBackground(BG);
        setFocusable(true);

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = rowIndexAt(e.getY());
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

            @Override
            public void mousePressed(MouseEvent e) {
                int idx = rowIndexAt(e.getY());
                if (idx < 0 || idx >= model.getItemCount()) {
                    return;
                }
                if (e.getX() > gripWidth) {
                    return;
                }
                draggingItem = model.getItem(idx);
                dragStartIndex = idx;
                Float y = animY.get(draggingItem);
                dragOffsetInRow = e.getY() - (int) (y != null ? y : idx * rowHeight);
                dragMouseY = e.getY() - dragOffsetInRow;
                ensureRunning();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (draggingItem == null) {
                    return;
                }
                int endIndex = indexOf(draggingItem);
                int startIndex = dragStartIndex;
                draggingItem = null;
                dragStartIndex = -1;
                if (endIndex != startIndex) {
                    fireItemsReordered(startIndex, endIndex);
                }
                ensureRunning();
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (draggingItem == null) {
                    return;
                }
                dragMouseY = e.getY() - dragOffsetInRow;
                int currentIndex = indexOf(draggingItem);
                int targetIndex = clamp((int) Math.round((dragMouseY + rowHeight / 2.0) / rowHeight),
                        0, model.getItemCount() - 1);
                if (targetIndex != currentIndex) {
                    model.moveItem(currentIndex, targetIndex);
                }
                ensureRunning();
                repaint();
            }
        });
    }

    // ---- Bean-Properties ---------------------------------------------

    public FDragListModel getModel() {
        return model;
    }

    public void setModel(FDragListModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (model != null) {
            model.addPropertyChangeListener(modelListener);
        }
        animY.clear();
        revalidate();
        repaint();
    }

    public int getRowHeight() {
        return rowHeight;
    }

    public void setRowHeight(int rowHeight) {
        this.rowHeight = Math.max(24, rowHeight);
        revalidate();
        repaint();
    }

    public FGripStyle getGripStyle() {
        return gripStyle;
    }

    public void setGripStyle(FGripStyle gripStyle) {
        this.gripStyle = gripStyle;
        repaint();
    }

    public int getArc() {
        return arc;
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public double getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(double animationSpeed) {
        this.animationSpeed = animationSpeed;
    }

    public void addFDragHandleListListener(FDragHandleListListener l) {
        listenerList.add(FDragHandleListListener.class, l);
    }

    public void removeFDragHandleListListener(FDragHandleListListener l) {
        listenerList.remove(FDragHandleListListener.class, l);
    }

    private void fireItemsReordered(int from, int to) {
        for (FDragHandleListListener l : listenerList.getListeners(FDragHandleListListener.class)) {
            l.itemsReordered(from, to);
        }
    }

    // ---- Layout / Hit-Test ---------------------------------------------

    @Override
    public java.awt.Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int h = Math.max(rowHeight, model.getItemCount() * rowHeight + 8);
        return new java.awt.Dimension(240, h);
    }

    private int rowIndexAt(int y) {
        int idx = y / rowHeight;
        if (idx < 0 || idx >= model.getItemCount()) {
            return -1;
        }
        return idx;
    }

    private int indexOf(FDragItem item) {
        for (int i = 0; i < model.getItemCount(); i++) {
            if (model.getItem(i) == item) {
                return i;
            }
        }
        return -1;
    }

    private static int clamp(int v, int lo, int hi) {
        if (hi < lo) {
            return lo;
        }
        return Math.max(lo, Math.min(hi, v));
    }

    // ---- Animation -------------------------------------------------------

    private void ensureRunning() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean moving = draggingItem != null;
        for (int i = 0; i < model.getItemCount(); i++) {
            FDragItem item = model.getItem(i);
            float target = item == draggingItem ? dragMouseY : i * rowHeight;
            Float cur = animY.get(item);
            float current = cur != null ? cur : target;
            if (item == draggingItem) {
                animY.put(item, target);
                continue;
            }
            float next = (float) (current + (target - current) * animationSpeed);
            if (Math.abs(target - next) < 0.4f) {
                next = target;
            } else {
                moving = true;
            }
            animY.put(item, next);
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
        if (isOpaque()) {
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        int count = model.getItemCount();
        // Reihenfolge: normale Zeilen zuerst, gezogene Zeile zuletzt (oben drauf)
        List<Integer> order = new ArrayList<Integer>();
        int draggedAt = -1;
        for (int i = 0; i < count; i++) {
            if (model.getItem(i) == draggingItem) {
                draggedAt = i;
            } else {
                order.add(i);
            }
        }
        for (int i : order) {
            paintRow(g2, i, model.getItem(i), false);
        }
        if (draggedAt >= 0) {
            paintRow(g2, draggedAt, model.getItem(draggedAt), true);
        }
        g2.dispose();
    }

    private void paintRow(Graphics2D g2, int index, FDragItem item, boolean dragged) {
        Float yObj = animY.get(item);
        float y = yObj != null ? yObj : index * rowHeight;
        int rowW = getWidth() - 8;
        int rowH = rowHeight - 6;
        int x = 4;
        int yi = (int) y + 3;

        RoundRectangle2D shape = new RoundRectangle2D.Float(x, yi, rowW, rowH, arc, arc);

        if (dragged) {
            // Schatten für Elevation
            g2.setColor(new Color(0, 0, 0, 90));
            g2.fill(new RoundRectangle2D.Float(x + 2, yi + 4, rowW, rowH, arc, arc));
        }

        boolean hover = index == hoverIndex && !dragged;
        Color base = dragged ? ROW_BG_HOVER : (hover ? ROW_BG_HOVER : ROW_BG);
        g2.setColor(base);
        g2.fill(shape);

        if (dragged) {
            g2.setColor(TURQUOISE);
            g2.setStroke(new BasicStroke(1.8f));
            g2.draw(shape);
        } else if (hover) {
            g2.setColor(new Color(140, 200, 255, 90));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(shape);
        }

        // Griff
        paintGrip(g2, x, yi, rowH);

        // Label
        g2.setFont(getFont() != null ? getFont() : new Font("Segoe UI", Font.PLAIN, 13));
        g2.setColor(TEXT_COLOR);
        String label = item.getLabel() == null ? "" : item.getLabel();
        java.awt.FontMetrics fm = g2.getFontMetrics();
        int textY = yi + (rowH + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(label, x + gripWidth + 8, textY);

        // Flag-Indikator
        Boolean flag = item.getFlag();
        if (flag != null) {
            int r = 8;
            int fx = x + rowW - r - 12;
            int fy = yi + rowH / 2 - r / 2;
            g2.setColor(flag ? OK_COLOR : BAD_COLOR);
            g2.fill(new Ellipse2D.Float(fx, fy, r, r));
        }
    }

    private void paintGrip(Graphics2D g2, int rowX, int rowY, int rowH) {
        g2.setColor(GRIP_COLOR);
        int cx = rowX + gripWidth / 2;
        int cy = rowY + rowH / 2;
        if (gripStyle == FGripStyle.DOTS) {
            int r = 2;
            int gap = 6;
            for (int col = -1; col <= 1; col += 2) {
                for (int row = -1; row <= 1; row++) {
                    int px = cx + col * gap / 2 - r / 2;
                    int py = cy + row * gap - r / 2;
                    g2.fill(new Ellipse2D.Float(px, py, r, r));
                }
            }
        } else {
            g2.setStroke(new BasicStroke(2f));
            int w = 14;
            for (int row = -1; row <= 1; row++) {
                int py = cy + row * 6;
                g2.drawLine(cx - w / 2, py, cx + w / 2, py);
            }
        }
    }

    @Override
    public void setCursor(Cursor cursor) {
        super.setCursor(cursor);
    }
}
