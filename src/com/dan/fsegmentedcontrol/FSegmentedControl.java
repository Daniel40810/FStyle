package com.dan.fsegmentedcontrol;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.ficons.FIconPaint;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * F-Style Multi-Button-Toggle im iOS-Segmented-Control-Look: eine Glas-
 * Kapsel mit gleitendem, farbigem "Pill"-Hintergrund unter dem aktiven
 * Segment. Phase 1: reine Text-Labels (keine Icons).
 *
 * <p>Rendert und mutiert ausschliesslich ueber ein {@link FSegmentedControlModel}
 * (Default: {@link DefaultFSegmentedControlModel}). Genau ein Segment ist
 * immer ausgewaehlt, sobald Items vorhanden sind.</p>
 */
public class FSegmentedControl extends JComponent {

    private FSegmentedControlModel model;
    private PropertyChangeListener modelListener;

    private boolean animated = true;
    private Color selectedColor = new Color(0x00, 0xB5, 0xAD);
    private Color unselectedColor = new Color(0x90, 0x90, 0x90);
    private Color glowColor = FTheme.getInstance().getPrimary();
    private int borderRadius = 12;
    private int segmentHeight = 32;
    private int fixedSegmentWidth = -1; // -1 = automatisch gleichmaessig verteilt

    private final Timer timer;

    private float currentPillX, currentPillW;
    private float targetPillX, targetPillW;

    private int hoveredIndex = -1;
    private final Map<Integer, Float> hoverProgress = new HashMap<>();

    private Point2D.Float ripplePoint;
    private float rippleProgress = 1f;

    private Rectangle[] segmentBounds = new Rectangle[0];

    public FSegmentedControl() {
        this(new DefaultFSegmentedControlModel());
    }

    public FSegmentedControl(String... labels) {
        this(new DefaultFSegmentedControlModel(itemsFromLabels(labels)));
    }

    public FSegmentedControl(FSegmentedControlItem... items) {
        this(new DefaultFSegmentedControlModel(Arrays.asList(items)));
    }

    private static List<FSegmentedControlItem> itemsFromLabels(String[] labels) {
        List<FSegmentedControlItem> items = new ArrayList<>();
        for (String label : labels) {
            items.add(new FSegmentedControlItem(label));
        }
        return items;
    }

    private FSegmentedControl(FSegmentedControlModel initialModel) {
        setOpaque(false);
        setFocusable(true);
        setPreferredSize(new Dimension(240, segmentHeight));

        this.model = initialModel;
        modelListener = evt -> onModelChanged();

        timer = new Timer(16, e -> tick());

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                requestFocusInWindow();
                computeLayout();
                int idx = indexAt(e.getX(), e.getY());
                if (idx >= 0) {
                    selectAndRipple(idx, e.getX(), e.getY());
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoveredIndex = -1;
                ensureRunning();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                computeLayout();
                int idx = indexAt(e.getX(), e.getY());
                hoveredIndex = idx;
                setCursor(Cursor.getPredefinedCursor(idx >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                ensureRunning();
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (!isEnabled() || model.getItems().isEmpty()) {
                    return;
                }
                int idx = model.getSelectedIndex();
                int last = model.getItems().size() - 1;
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT:
                        if (idx > 0) {
                            model.setSelectedIndex(idx - 1);
                        }
                        break;
                    case KeyEvent.VK_RIGHT:
                        if (idx < last) {
                            model.setSelectedIndex(idx + 1);
                        }
                        break;
                    case KeyEvent.VK_HOME:
                        model.setSelectedIndex(0);
                        break;
                    case KeyEvent.VK_END:
                        model.setSelectedIndex(last);
                        break;
                    default:
                        break;
                }
            }
        });

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });

        model.addPropertyChangeListener(modelListener);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                computeLayout();
                snapToTarget();
                repaint();
            }
        });
    }

    private void selectAndRipple(int idx, int x, int y) {
        if (idx != model.getSelectedIndex()) {
            model.setSelectedIndex(idx);
        }
        ripplePoint = new Point2D.Float(x, y);
        rippleProgress = 0f;
        ensureRunning();
    }

    private void onModelChanged() {
        computeLayout();
        if (!animated) {
            snapToTarget();
        }
        ensureRunning();
        repaint();
    }

    private void ensureRunning() {
        if (animated) {
            if (!timer.isRunning()) {
                timer.start();
            }
        } else {
            repaint();
        }
    }

    private void snapToTarget() {
        currentPillX = targetPillX;
        currentPillW = targetPillW;
    }

    // ------------------------------------------------------------------
    // Layout / Hit-Testing
    // ------------------------------------------------------------------

    private void computeLayout() {
        List<FSegmentedControlItem> items = model.getItems();
        int n = items.size();
        segmentBounds = new Rectangle[n];
        if (n == 0) {
            targetPillW = 0;
            return;
        }

        int w = getWidth();
        int h = getHeight();
        int pad = 3;
        int usableW = Math.max(0, w - 2 * pad);
        int usableH = Math.max(0, h - 2 * pad);

        if (fixedSegmentWidth > 0) {
            for (int i = 0; i < n; i++) {
                segmentBounds[i] = new Rectangle(pad + i * fixedSegmentWidth, pad, fixedSegmentWidth, usableH);
            }
        } else {
            int each = usableW / n;
            int remainder = usableW - each * n;
            int x = pad;
            for (int i = 0; i < n; i++) {
                int segW = each + (i < remainder ? 1 : 0);
                segmentBounds[i] = new Rectangle(x, pad, segW, usableH);
                x += segW;
            }
        }

        int sel = model.getSelectedIndex();
        if (sel >= 0 && sel < n) {
            Rectangle b = segmentBounds[sel];
            targetPillX = b.x;
            targetPillW = b.width;
        }
    }

    private int indexAt(int x, int y) {
        for (int i = 0; i < segmentBounds.length; i++) {
            if (segmentBounds[i] != null && segmentBounds[i].contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // Animation
    // ------------------------------------------------------------------

    private void tick() {
        FAnimationConfig anim = FTheme.getInstance().getAnimationConfig();
        boolean dirty = false;

        float nextX = currentPillX + (targetPillX - currentPillX) * (float) anim.hoverEaseIn;
        float nextW = currentPillW + (targetPillW - currentPillW) * (float) anim.hoverEaseIn;
        if (Math.abs(targetPillX - nextX) < anim.settleThreshold
                && Math.abs(targetPillW - nextW) < anim.settleThreshold) {
            nextX = targetPillX;
            nextW = targetPillW;
        }
        if (nextX != currentPillX || nextW != currentPillW) {
            currentPillX = nextX;
            currentPillW = nextW;
            dirty = true;
        }

        for (Map.Entry<Integer, Float> entry : new HashMap<>(hoverProgress).entrySet()) {
            int i = entry.getKey();
            float target = (i == hoveredIndex) ? 1f : 0f;
            float p = entry.getValue();
            float speed = (float) (target > p ? anim.hoverEaseIn : anim.hoverEaseOut);
            float next = p + (target - p) * speed;
            if (Math.abs(target - next) < anim.settleThreshold) {
                next = target;
            }
            if (next <= 0.001f && target == 0f) {
                hoverProgress.remove(i);
            } else {
                hoverProgress.put(i, next);
            }
            dirty = true;
        }
        if (hoveredIndex >= 0 && !hoverProgress.containsKey(hoveredIndex)) {
            hoverProgress.put(hoveredIndex, 0f);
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
        } else if (hoveredIndex < 0 && hoverProgress.isEmpty() && ripplePoint == null
                && currentPillX == targetPillX && currentPillW == targetPillW) {
            timer.stop();
        }
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FSegmentedControlModel getModel() {
        return model;
    }

    public void setModel(FSegmentedControlModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        computeLayout();
        snapToTarget();
        repaint();
    }

    public int getSelectedIndex() {
        return model.getSelectedIndex();
    }

    public void setSelectedIndex(int index) {
        model.setSelectedIndex(index);
    }

    public FSegmentedControlItem getSelectedItem() {
        return model.getSelectedItem();
    }

    public List<FSegmentedControlItem> getItems() {
        return model.getItems();
    }

    public void setItems(List<FSegmentedControlItem> items) {
        model.setItems(items);
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            snapToTarget();
        }
        repaint();
    }

    public Color getSelectedColor() {
        return selectedColor;
    }

    public void setSelectedColor(Color selectedColor) {
        this.selectedColor = selectedColor;
        repaint();
    }

    public Color getUnselectedColor() {
        return unselectedColor;
    }

    public void setUnselectedColor(Color unselectedColor) {
        this.unselectedColor = unselectedColor;
        repaint();
    }

    public Color getGlowColor() {
        return glowColor;
    }

    public void setGlowColor(Color glowColor) {
        this.glowColor = glowColor;
        repaint();
    }

    public int getBorderRadius() {
        return borderRadius;
    }

    public void setBorderRadius(int borderRadius) {
        this.borderRadius = borderRadius;
        repaint();
    }

    public int getSegmentHeight() {
        return segmentHeight;
    }

    public void setSegmentHeight(int segmentHeight) {
        this.segmentHeight = segmentHeight;
        Dimension d = getPreferredSize();
        setPreferredSize(new Dimension(d.width, segmentHeight));
        revalidate();
        repaint();
    }

    public int getFixedSegmentWidth() {
        return fixedSegmentWidth;
    }

    /** Feste Breite pro Segment; {@code -1} = automatisch gleichmaessig verteilt (Standard). */
    public void setFixedSegmentWidth(int fixedSegmentWidth) {
        this.fixedSegmentWidth = fixedSegmentWidth;
        computeLayout();
        revalidate();
        repaint();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        if (!enabled) {
            hoveredIndex = -1;
        }
        repaint();
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        computeLayout();

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            FIconPaint.hints(g2);

            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }

            Shape capsule = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, borderRadius, borderRadius);
            g2.setColor(FTheme.getInstance().getGlassBody());
            g2.fill(capsule);
            FIconPaint.rim(g2, capsule, FTheme.getInstance().getGeometryConfig().rimStrokeWidth);

            Shape oldClip = g2.getClip();
            g2.clip(capsule);

            List<FSegmentedControlItem> items = model.getItems();
            int selected = model.getSelectedIndex();

            // Hover-Ueberlagerung fuer nicht-ausgewaehlte, gehoverte Segmente
            for (Map.Entry<Integer, Float> entry : hoverProgress.entrySet()) {
                int i = entry.getKey();
                if (i == selected || i >= segmentBounds.length || entry.getValue() <= 0.01f) {
                    continue;
                }
                Rectangle b = segmentBounds[i];
                g2.setColor(FIconPaint.alpha(glowColor, (int) (50 * entry.getValue())));
                g2.fillRoundRect(b.x, b.y, b.width, b.height, borderRadius, borderRadius);
            }

            // Gleitendes "Pill" hinter dem aktiven Segment
            if (currentPillW > 0.5f) {
                float pillPad = 1.5f;
                Shape pill = new RoundRectangle2D.Float(
                        currentPillX + pillPad, pillPad, currentPillW - 2 * pillPad, h - 2 * pillPad,
                        Math.max(1, borderRadius - 2), Math.max(1, borderRadius - 2));

                Float selHover = hoverProgress.get(selected);
                if (selHover != null && selHover > 0.01f) {
                    float glowGrow = 3f * selHover;
                    Shape glow = new RoundRectangle2D.Float(
                            currentPillX + pillPad - glowGrow, pillPad - glowGrow,
                            currentPillW - 2 * pillPad + 2 * glowGrow, h - 2 * pillPad + 2 * glowGrow,
                            borderRadius, borderRadius);
                    g2.setColor(FIconPaint.alpha(glowColor, (int) (90 * selHover)));
                    g2.fill(glow);
                }

                g2.setPaint(FIconPaint.liquid(currentPillX, 0, currentPillW, h));
                g2.setColor(FIconPaint.alpha(selectedColor, 220));
                g2.fill(pill);
                FIconPaint.rim(g2, pill, 1f);
            }

            // Labels
            g2.setFont(FTheme.getInstance().getFont(FFontRole.BUTTON));
            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i < items.size() && i < segmentBounds.length; i++) {
                Rectangle b = segmentBounds[i];
                String label = items.get(i).getLabel();
                Color textColor = (i == selected)
                        ? FTheme.getInstance().getSelectionForeground()
                        : unselectedColor;
                g2.setColor(textColor);

                Shape textClip = g2.getClip();
                g2.clip(b);
                int tx = b.x + b.width / 2 - fm.stringWidth(label) / 2;
                int ty = b.y + b.height / 2 + fm.getAscent() / 2 - 2;
                g2.drawString(label, tx, ty);
                g2.setClip(textClip);
            }

            // Ripple
            if (ripplePoint != null) {
                float maxR = h * 1.3f;
                float r = maxR * rippleProgress;
                float alpha = 1f - rippleProgress;
                g2.setColor(FIconPaint.alpha(FTheme.getInstance().getRipple(), (int) (140 * alpha)));
                g2.fill(new Ellipse2D.Float(ripplePoint.x - r, ripplePoint.y - r, r * 2, r * 2));
            }

            g2.setClip(oldClip);

            if (isFocusOwner() && isEnabled()) {
                g2.setStroke(new BasicStroke(1.6f));
                g2.setColor(FIconPaint.alpha(glowColor, 200));
                g2.draw(new RoundRectangle2D.Float(-1.5f, -1.5f, w + 2f, h + 2f, borderRadius + 2, borderRadius + 2));
            }

            if (!isEnabled()) {
                g2.setColor(new Color(0, 0, 0, 90));
                g2.fill(capsule);
            }
        } finally {
            g2.dispose();
        }
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(Math.max(60, model.getItems().size() * 40), segmentHeight);
    }
}
