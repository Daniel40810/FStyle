package com.dan.fchipinput;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EventListener;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tag-/Chip-Eingabefeld im F-Style: getippter Text wird per Enter oder Komma
 * zu einem Glas-Chip; Chips lassen sich per Klick auf das "×" oder per
 * Backspace (bei leerem Eingabefeld) wieder entfernen.
 * <p>
 * Rendert ausschließlich aus einem {@link FChipInputModel}. Zeilenumbruch
 * erfolgt automatisch anhand der verfügbaren Breite.
 */
public class FChipInput extends JComponent {

    @FunctionalInterface
    public interface ChipAddedListener extends EventListener {
        void chipAdded(String value);
    }

    @FunctionalInterface
    public interface ChipRemovedListener extends EventListener {
        void chipRemoved(String value, int index);
    }

    private static final int PAD = 8;
    private static final int CHIP_GAP = 6;
    private static final int ROW_GAP = 6;
    private static final int CHIP_H = 26;
    private static final int TEXT_PAD = 10;
    private static final int REMOVE_W = 16;
    private static final int MIN_EDITOR_W = 60;

    private FChipInputModel model;
    private final PropertyChangeListener modelListener = evt -> onModelChanged();

    private final JTextField editor = new JTextField();
    private FChipColorMode colorMode = FChipColorMode.NEUTRAL;
    private String placeholder = "";
    private boolean animated = true;

    private final EventListenerList listeners = new EventListenerList();

    private final List<Rectangle> chipBounds = new ArrayList<>();
    private final List<Rectangle> removeBounds = new ArrayList<>();
    private int hoverChipIndex = -1;
    private final Map<Integer, Float> hoverProgress = new HashMap<>();
    private float invalidFlash = 0f;

    private Timer timer;
    private FTheme.ThemeListener themeListener;

    public FChipInput() {
        setModel(new DefaultFChipInputModel());
        setLayout(null);
        setOpaque(false);
        setFocusable(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));

        configureEditor();
        add(editor);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e.getPoint());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                updateHover(null);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getPoint());
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        installTimer();
    }

    private void configureEditor() {
        editor.setOpaque(false);
        editor.setBorder(null);
        editor.addActionListener(e -> commitTyped());
        editor.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (e.getKeyChar() == ',') {
                    e.consume();
                    commitTyped();
                }
            }

            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE && editor.getText().isEmpty()) {
                    removeLastChip();
                }
            }
        });
    }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------

    public FChipInputModel getModel() {
        return model;
    }

    public void setModel(FChipInputModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (this.model != null) {
            this.model.addPropertyChangeListener(modelListener);
        }
        onModelChanged();
    }

    private void onModelChanged() {
        hoverChipIndex = -1;
        hoverProgress.clear();
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FChipColorMode getColorMode() {
        return colorMode;
    }

    public void setColorMode(FChipColorMode colorMode) {
        this.colorMode = colorMode == null ? FChipColorMode.NEUTRAL : colorMode;
        repaint();
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder == null ? "" : placeholder;
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
    }

    public void addChipAddedListener(ChipAddedListener l) {
        listeners.add(ChipAddedListener.class, l);
    }

    public void removeChipAddedListener(ChipAddedListener l) {
        listeners.remove(ChipAddedListener.class, l);
    }

    public void addChipRemovedListener(ChipRemovedListener l) {
        listeners.add(ChipRemovedListener.class, l);
    }

    public void removeChipRemovedListener(ChipRemovedListener l) {
        listeners.remove(ChipRemovedListener.class, l);
    }

    private void fireChipAdded(String value) {
        for (ChipAddedListener l : listeners.getListeners(ChipAddedListener.class)) {
            l.chipAdded(value);
        }
    }

    private void fireChipRemoved(String value, int index) {
        for (ChipRemovedListener l : listeners.getListeners(ChipRemovedListener.class)) {
            l.chipRemoved(value, index);
        }
    }

    // ------------------------------------------------------------------
    // Theme-Bindung
    // ------------------------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        themeListener = theme -> {
            applyThemeToEditor();
            revalidate();
            repaint();
        };
        FTheme.getInstance().addThemeListener(themeListener);
        applyThemeToEditor();
    }

    @Override
    public void removeNotify() {
        if (themeListener != null) {
            FTheme.getInstance().removeThemeListener(themeListener);
            themeListener = null;
        }
        super.removeNotify();
    }

    private void applyThemeToEditor() {
        FTheme theme = FTheme.getInstance();
        editor.setFont(theme.getFont(FFontRole.BODY));
        editor.setForeground(theme.getText());
        editor.setCaretColor(theme.getText());
    }

    // ------------------------------------------------------------------
    // Interaktion
    // ------------------------------------------------------------------

    private void commitTyped() {
        String text = editor.getText();
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        boolean added = model instanceof DefaultFChipInputModel
                && ((DefaultFChipInputModel) model).addChip(text);
        if (added) {
            editor.setText("");
            fireChipAdded(text.trim());
            revalidate();
            repaint();
        } else {
            invalidFlash = 1f;
            ensureRunning();
        }
    }

    private void removeLastChip() {
        List<String> chips = model.getChips();
        if (chips.isEmpty()) {
            return;
        }
        removeChipAt(chips.size() - 1);
    }

    private void removeChipAt(int index) {
        List<String> chips = model.getChips();
        if (index < 0 || index >= chips.size() || !(model instanceof DefaultFChipInputModel)) {
            return;
        }
        String value = chips.get(index);
        ((DefaultFChipInputModel) model).removeChipAt(index);
        fireChipRemoved(value, index);
        revalidate();
        repaint();
    }

    private void handleClick(Point p) {
        for (int i = 0; i < removeBounds.size(); i++) {
            if (removeBounds.get(i).contains(p)) {
                removeChipAt(i);
                return;
            }
        }
        editor.requestFocusInWindow();
    }

    private void updateHover(Point p) {
        int newHover = -1;
        if (p != null) {
            for (int i = 0; i < chipBounds.size(); i++) {
                if (chipBounds.get(i).contains(p)) {
                    newHover = i;
                    break;
                }
            }
        }
        if (newHover != hoverChipIndex) {
            hoverChipIndex = newHover;
            ensureRunning();
            repaint();
        }
    }

    // ------------------------------------------------------------------
    // Animation
    // ------------------------------------------------------------------

    private void installTimer() {
        FAnimationConfig cfg = FTheme.getInstance().getAnimationConfig();
        timer = new Timer(cfg.timerIntervalMs, e -> tick());
        timer.setRepeats(true);
    }

    private void tick() {
        FAnimationConfig cfg = FTheme.getInstance().getAnimationConfig();
        boolean anyRunning = false;

        for (int i = 0; i < chipBounds.size(); i++) {
            float progress = hoverProgress.computeIfAbsent(i, k -> 0f);
            float target = (animated && i == hoverChipIndex) ? 1f : 0f;
            double speed = target > progress ? cfg.hoverEaseIn : cfg.hoverEaseOut;
            float next = (float) (progress + (target - progress) * speed);
            if (Math.abs(target - next) < cfg.settleThreshold) {
                next = target;
            } else {
                anyRunning = true;
            }
            hoverProgress.put(i, next);
        }

        if (invalidFlash > 0f) {
            invalidFlash *= 0.85f;
            if (invalidFlash < 0.02f) {
                invalidFlash = 0f;
            } else {
                anyRunning = true;
            }
        }

        repaint();
        if (!anyRunning) {
            timer.stop();
        }
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------

    @Override
    public void doLayout() {
        layoutChips(Math.max(getWidth(), 100), true);
    }

    /** Reine Messung ohne Seiteneffekt auf echte Bounds/Editor — für getPreferredSize(). */
    private int measureHeightForWidth(int width) {
        return layoutChips(width, false);
    }

    /**
     * Berechnet das Wrap-Layout. Wenn {@code apply}, werden {@link #chipBounds},
     * {@link #removeBounds} und die echten Editor-Bounds gesetzt; sonst wird nur
     * die resultierende Gesamthöhe zurückgegeben (für {@link #getPreferredSize()}).
     */
    private int layoutChips(int width, boolean apply) {
        FTheme theme = FTheme.getInstance();
        Font font = theme.getFont(FFontRole.BODY);
        FontMetrics fm = getFontMetrics(font);
        if (fm == null) {
            return CHIP_H + 2 * PAD;
        }

        List<String> chips = model == null ? Collections.<String>emptyList() : model.getChips();
        List<Rectangle> newChipBounds = new ArrayList<>();
        List<Rectangle> newRemoveBounds = new ArrayList<>();

        int x = PAD;
        int y = PAD;
        int maxX = Math.max(width - PAD, PAD + MIN_EDITOR_W);

        for (String chip : chips) {
            int textW = fm.stringWidth(chip);
            int chipW = TEXT_PAD + textW + 6 + REMOVE_W + TEXT_PAD / 2;
            if (x > PAD && x + chipW > maxX) {
                x = PAD;
                y += CHIP_H + ROW_GAP;
            }
            Rectangle cb = new Rectangle(x, y, chipW, CHIP_H);
            Rectangle rb = new Rectangle(x + chipW - REMOVE_W - 4, y + (CHIP_H - REMOVE_W) / 2,
                    REMOVE_W, REMOVE_W);
            newChipBounds.add(cb);
            newRemoveBounds.add(rb);
            x += chipW + CHIP_GAP;
        }

        int remaining = maxX - x;
        if (x > PAD && remaining < MIN_EDITOR_W) {
            x = PAD;
            y += CHIP_H + ROW_GAP;
            remaining = maxX - x;
        }
        int editorW = Math.max(MIN_EDITOR_W, remaining);
        int editorX = x;
        int editorY = y;

        int totalHeight = y + CHIP_H + PAD;

        if (apply) {
            chipBounds.clear();
            chipBounds.addAll(newChipBounds);
            removeBounds.clear();
            removeBounds.addAll(newRemoveBounds);
            editor.setBounds(editorX + 2, editorY + 2, Math.max(10, editorW - 4), CHIP_H - 4);
        }
        return totalHeight;
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int width = getWidth() > 0 ? getWidth() : 260;
        int height = measureHeightForWidth(width);
        return new Dimension(width, height);
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        layoutChips(Math.max(getWidth(), 100), true);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            FTheme theme = FTheme.getInstance();
            Font font = theme.getFont(FFontRole.BODY);
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();

            List<String> chips = model == null ? Collections.<String>emptyList() : model.getChips();
            for (int i = 0; i < chips.size() && i < chipBounds.size(); i++) {
                paintChip(g2, theme, fm, chips.get(i), i);
            }

            if (chips.isEmpty() && !placeholder.isEmpty() && editor.getText().isEmpty()) {
                g2.setColor(FColors.withAlpha(theme.getTextMuted(), 140));
                int baseline = PAD + fm.getAscent();
                g2.drawString(placeholder, PAD + 4, baseline);
            }

            if (invalidFlash > 0.01f) {
                g2.setColor(FColors.withAlpha(theme.getAccent(), (int) (invalidFlash * 200)));
                g2.setStroke(new java.awt.BasicStroke(1.4f));
                g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintChip(Graphics2D g2, FTheme theme, FontMetrics fm, String text, int index) {
        Rectangle b = chipBounds.get(index);
        Rectangle rb = removeBounds.get(index);
        float hover = hoverProgress.computeIfAbsent(index, k -> 0f);

        Color fill;
        Color border;
        Color textColor;
        switch (colorMode) {
            case ACCENT:
                fill = FColors.withAlpha(theme.getPrimary(), 40);
                border = FColors.withAlpha(theme.getPrimary(), 150);
                textColor = theme.getPrimary();
                break;
            case HASH:
                Color hashBase = hashColor(theme, text);
                fill = FColors.withAlpha(hashBase, 45);
                border = FColors.withAlpha(hashBase, 160);
                textColor = FColors.lighten(hashBase, 0.25f);
                break;
            case NEUTRAL:
            default:
                fill = theme.getGlassBody();
                border = theme.getGlassRim();
                textColor = theme.getText();
                break;
        }

        if (hover > 0.01f) {
            fill = FColors.lighten(fill, 0.08f * hover);
        }

        g2.setColor(fill);
        g2.fillRoundRect(b.x, b.y, b.width, b.height, b.height, b.height);
        g2.setColor(border);
        g2.setStroke(new java.awt.BasicStroke(1f));
        g2.drawRoundRect(b.x, b.y, b.width - 1, b.height - 1, b.height, b.height);

        g2.setColor(textColor);
        int baseline = b.y + (b.height + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(text, b.x + TEXT_PAD, baseline);

        // Remove-Glyph ("x"), Sichtbarkeit/Intensität steigt mit Hover
        float removeAlpha = 0.35f + 0.65f * hover;
        g2.setColor(FColors.withAlpha(theme.getTextMuted(), (int) (removeAlpha * 255)));
        g2.setStroke(new java.awt.BasicStroke(1.4f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        int cx = rb.x + rb.width / 2;
        int cy = rb.y + rb.height / 2;
        int r = 4;
        g2.drawLine(cx - r, cy - r, cx + r, cy + r);
        g2.drawLine(cx - r, cy + r, cx + r, cy - r);
    }

    private static Color hashColor(FTheme theme, String text) {
        int h = Math.abs(text.hashCode());
        float hue = (h % 360) / 360f;
        Color base = Color.getHSBColor(hue, 0.55f, 0.75f);
        // dezent Richtung Theme-Primär ziehen, damit es zur Palette passt
        return FColors.blend(base, theme.getPrimary(), 0.15f);
    }
}
