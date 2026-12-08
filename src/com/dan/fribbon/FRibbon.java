package com.dan.fribbon;

import com.dan.ficons.FIconButtonStyler;
import com.dan.ficons.FIconComponent;
import com.dan.ficons.FIconPaint;
import com.dan.fscrollbar.FScrollBar;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Band-artige Toolbar mit gruppierten Icons im F-Style (ReagenzglasBar / Laboratory Dark).
 * Rendert ausschliesslich aus einem {@link FRibbonModel}: Gruppen ({@link FRibbonGroup}) aus
 * Actions ({@link FRibbonAction}), getrennt durch vertikale Trenner mit optionaler Beschriftung.
 *
 * <p>Jede Action wird intern als echte {@link FIconComponent} gerendert (Hover-Glow,
 * Press-Feedback aus der Icon-Bibliothek werden wiederverwendet). Actions mit Unter-Actions
 * erhalten einen kleinen Dropdown-Chevron in der Ecke.</p>
 *
 * <p>Implementiert {@link Scrollable}, damit ein {@link FRibbon} bei Platzmangel einfach in
 * eine {@link JScrollPane} eingebettet werden kann; {@link #createScrollPane(FRibbon)} liefert
 * dafuer eine fertig im F-Style themende Variante mit {@link FScrollBar}.</p>
 */
public class FRibbon extends JPanel implements Scrollable {

    private static final int SIDE_PAD = 12;
    private static final int TOP_PAD = 8;
    private static final int BOTTOM_PAD = 8;
    private static final int LABEL_GAP = 4;

    private FRibbonModel model;
    private FRibbonDensity density = FRibbonDensity.NORMAL;
    private FIconButtonStyler actionStyler = FIconButtonStyler.toolbar();
    private boolean showGroupLabels = true;
    private int arc = 12;

    /** Theme-gebundene Farben; werden bei jedem Theme-Wechsel neu aus FTheme gezogen. */
    public Color dividerColor;
    public Color groupLabelColor;
    public Color backgroundTop;
    public Color backgroundBottom;
    public Color glassRim;

    private final PropertyChangeListener modelListener;
    private final FTheme.ThemeListener themeListener;

    private final List<GroupGeometry> geometries = new ArrayList<>();
    private final Map<FRibbonAction, ActionButton> buttons = new LinkedHashMap<>();
    private final List<KeyStroke> mnemonicKeys = new ArrayList<>();

    public FRibbon() {
        this(new DefaultFRibbonModel());
    }

    public FRibbon(FRibbonModel model) {
        setOpaque(false);
        setLayout(null);
        setFocusable(true);
        this.modelListener = evt -> rebuild();
        this.themeListener = theme -> {
            pullThemeColors(theme);
            repaint();
        };
        pullThemeColors(FTheme.getInstance());
        setModel(model);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        pullThemeColors(FTheme.getInstance());
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        super.removeNotify();
    }

    private void pullThemeColors(FTheme theme) {
        dividerColor = theme.getGlassRim();
        groupLabelColor = theme.getTextMuted();
        glassRim = theme.getGlassRim();
        backgroundTop = FColors.withAlpha(theme.getSurface(), 235);
        backgroundBottom = FColors.withAlpha(theme.getBackground(), 235);
        for (ActionButton b : buttons.values()) {
            b.applyTheme(theme);
        }
    }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------

    public void setModel(FRibbonModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        model.addPropertyChangeListener(modelListener);
        rebuild();
    }

    public FRibbonModel getModel() {
        return model;
    }

    /** Baut alle Kind-Komponenten aus dem aktuellen Model neu auf. */
    private void rebuild() {
        removeAll();
        buttons.clear();
        clearMnemonics();

        for (FRibbonGroup group : model.getGroups()) {
            for (FRibbonAction action : group.getActions()) {
                ActionButton btn = new ActionButton(action);
                btn.applyTheme(FTheme.getInstance());
                btn.setEnabled(group.isEnabled() && action.isEnabled());
                add(btn);
                buttons.put(action, btn);
                registerMnemonic(action);
            }
        }
        revalidate();
        repaint();
    }

    private void clearMnemonics() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        for (KeyStroke ks : mnemonicKeys) {
            Object key = im.get(ks);
            im.remove(ks);
            if (key != null) {
                getActionMap().remove(key);
            }
        }
        mnemonicKeys.clear();
    }

    private void registerMnemonic(FRibbonAction action) {
        Character m = action.getMnemonic();
        if (m == null) {
            return;
        }
        KeyStroke ks = KeyStroke.getKeyStroke(KeyEvent.getExtendedKeyCodeForChar(m), InputEvent.ALT_DOWN_MASK);
        String key = "fribbon.mnemonic." + System.identityHashCode(action);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(ks, key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ActionButton btn = buttons.get(action);
                if (btn != null && btn.isEnabled()) {
                    btn.triggerPrimary();
                }
            }
        });
        mnemonicKeys.add(ks);
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public void setDensity(FRibbonDensity density) {
        if (density == null) {
            throw new IllegalArgumentException("density darf nicht null sein");
        }
        this.density = density;
        rebuild();
    }

    public FRibbonDensity getDensity() {
        return density;
    }

    public void setActionStyler(FIconButtonStyler actionStyler) {
        this.actionStyler = actionStyler != null ? actionStyler : FIconButtonStyler.toolbar();
        rebuild();
    }

    public FIconButtonStyler getActionStyler() {
        return actionStyler;
    }

    public void setShowGroupLabels(boolean showGroupLabels) {
        this.showGroupLabels = showGroupLabels;
        revalidate();
        repaint();
    }

    public boolean isShowGroupLabels() {
        return showGroupLabels;
    }

    public void setDividerColor(Color dividerColor) {
        this.dividerColor = dividerColor;
        repaint();
    }

    public Color getDividerColor() {
        return dividerColor;
    }

    public void setGroupLabelColor(Color groupLabelColor) {
        this.groupLabelColor = groupLabelColor;
        repaint();
    }

    public Color getGroupLabelColor() {
        return groupLabelColor;
    }

    public void setBackgroundTop(Color backgroundTop) {
        this.backgroundTop = backgroundTop;
        repaint();
    }

    public Color getBackgroundTop() {
        return backgroundTop;
    }

    public void setBackgroundBottom(Color backgroundBottom) {
        this.backgroundBottom = backgroundBottom;
        repaint();
    }

    public Color getBackgroundBottom() {
        return backgroundBottom;
    }

    public void setGlassRim(Color glassRim) {
        this.glassRim = glassRim;
        repaint();
    }

    public Color getGlassRim() {
        return glassRim;
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public int getArc() {
        return arc;
    }

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------

    private static FontMetrics metricsFor(Font font) {
        BufferedImage img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        FontMetrics fm = g.getFontMetrics(font);
        g.dispose();
        return fm;
    }

    @Override
    public void doLayout() {
        geometries.clear();
        int iconSize = density.iconSize;
        int actionGap = density.actionGap;
        int groupGap = density.groupGap;
        Font labelFont = FTheme.getInstance().getFont(FFontRole.CAPTION);

        int x = SIDE_PAD;
        List<FRibbonGroup> groups = model.getGroups();
        for (int gi = 0; gi < groups.size(); gi++) {
            FRibbonGroup group = groups.get(gi);
            int startX = x;
            List<FRibbonAction> actions = group.getActions();
            for (FRibbonAction action : actions) {
                ActionButton btn = buttons.get(action);
                if (btn == null) {
                    continue;
                }
                btn.setBounds(x, TOP_PAD, iconSize, iconSize);
                x += iconSize + actionGap;
            }
            if (!actions.isEmpty()) {
                x -= actionGap;
            }
            int endX = x;
            geometries.add(new GroupGeometry(group, startX, endX, TOP_PAD, iconSize, labelFont));

            boolean lastGroup = (gi == groups.size() - 1);
            if (!lastGroup) {
                x += group.isDividerAfter() ? groupGap : actionGap;
            }
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int iconSize = density.iconSize;
        int actionGap = density.actionGap;
        int groupGap = density.groupGap;
        Font labelFont = FTheme.getInstance().getFont(FFontRole.CAPTION);
        FontMetrics fm = metricsFor(labelFont);
        int labelHeight = showGroupLabels ? fm.getHeight() : 0;
        int labelGap = showGroupLabels ? LABEL_GAP : 0;

        int width = SIDE_PAD;
        List<FRibbonGroup> groups = model.getGroups();
        for (int gi = 0; gi < groups.size(); gi++) {
            FRibbonGroup group = groups.get(gi);
            int count = group.getActions().size();
            if (count > 0) {
                width += count * iconSize + (count - 1) * actionGap;
            }
            boolean lastGroup = (gi == groups.size() - 1);
            if (!lastGroup) {
                width += group.isDividerAfter() ? groupGap : actionGap;
            }
        }
        width += SIDE_PAD;
        int height = TOP_PAD + iconSize + labelGap + labelHeight + BOTTOM_PAD;
        return new Dimension(Math.max(width, 40), height);
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        FIconPaint.hints(g2);
        paintBackground(g2);
        paintDividersAndLabels(g2);
        g2.dispose();
    }

    private void paintBackground(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, arc, arc);
        g2.setPaint(new GradientPaint(0, 0, backgroundTop, 0, h, backgroundBottom));
        g2.fill(shape);

        FGeometryConfig geo = FTheme.getInstance().getGeometryConfig();
        g2.setStroke(new BasicStroke(geo.rimStrokeWidth));
        g2.setColor(glassRim);
        g2.draw(shape);
    }

    private void paintDividersAndLabels(Graphics2D g2) {
        int h = getHeight();
        for (int i = 0; i < geometries.size(); i++) {
            GroupGeometry gg = geometries.get(i);
            boolean lastGroup = (i == geometries.size() - 1);

            if (showGroupLabels && gg.group.getLabel() != null && !gg.group.getLabel().isEmpty()) {
                FontMetrics fm = metricsFor(gg.labelFont);
                int textWidth = fm.stringWidth(gg.group.getLabel());
                int centerX = (gg.startX + gg.endX) / 2;
                int textX = Math.max(2, centerX - textWidth / 2);
                int textY = gg.top + gg.iconSize + LABEL_GAP + fm.getAscent();
                g2.setFont(gg.labelFont);
                g2.setColor(groupLabelColor);
                g2.drawString(gg.group.getLabel(), textX, textY);
            }

            if (gg.group.isDividerAfter() && !lastGroup) {
                int dividerX = gg.endX + density.groupGap / 2;
                g2.setColor(dividerColor);
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(dividerX, 6, dividerX, h - 6);
            }
        }
    }

    private static final class GroupGeometry {
        final FRibbonGroup group;
        final int startX;
        final int endX;
        final int top;
        final int iconSize;
        final Font labelFont;

        GroupGeometry(FRibbonGroup group, int startX, int endX, int top, int iconSize, Font labelFont) {
            this.group = group;
            this.startX = startX;
            this.endX = endX;
            this.top = top;
            this.iconSize = iconSize;
            this.labelFont = labelFont;
        }
    }

    // ------------------------------------------------------------------
    // Scrollable
    // ------------------------------------------------------------------

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return density.iconSize + density.actionGap;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return visibleRect.width;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return false;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return true;
    }

    /** Fertig im F-Style themende {@link JScrollPane} (nur horizontal) fuer ein FRibbon. */
    public static JScrollPane createScrollPane(FRibbon ribbon) {
        JScrollPane sp = new JScrollPane(ribbon,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        sp.setHorizontalScrollBar(new FScrollBar(JScrollBar.HORIZONTAL));
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        return sp;
    }

    // ------------------------------------------------------------------
    // ActionButton — Wrapper um FIconComponent + optionalen Dropdown-Chevron
    // ------------------------------------------------------------------

    private final class ActionButton extends JPanel {

        private final FRibbonAction action;
        private final FIconComponent iconComponent;
        private Chevron chevron;

        ActionButton(FRibbonAction action) {
            this.action = action;
            setOpaque(false);
            setLayout(null);
            if (action.getLabel() != null) {
                setToolTipText(action.getLabel());
            }

            iconComponent = new FIconComponent();
            iconComponent.setIcon(action.getIcon());
            actionStyler.apply(iconComponent);
            iconComponent.addActionListener(e -> triggerPrimary());
            add(iconComponent);

            if (action.hasDropdown()) {
                chevron = new Chevron();
                add(chevron);
            }
        }

        void applyTheme(FTheme theme) {
            if (chevron != null) {
                chevron.setForeground(theme.getTextMuted());
            }
        }

        void triggerPrimary() {
            if (!isEnabled()) {
                return;
            }
            ActionListener l = action.getListener();
            if (l != null) {
                l.actionPerformed(new ActionEvent(FRibbon.this, ActionEvent.ACTION_PERFORMED, action.getLabel()));
            } else if (action.hasDropdown()) {
                showDropdown();
            }
        }

        void showDropdown() {
            JPopupMenu popup = buildDropdownPopup(action);
            popup.show(this, 0, getHeight());
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            iconComponent.setEnabled(enabled);
            if (chevron != null) {
                chevron.setEnabled(enabled);
            }
        }

        @Override
        public void doLayout() {
            int w = getWidth();
            int h = getHeight();
            iconComponent.setBounds(0, 0, w, h);
            if (chevron != null) {
                int cs = Math.max(8, w / 3);
                chevron.setBounds(w - cs - 1, h - cs - 1, cs, cs);
            }
        }

        @Override
        public Dimension getPreferredSize() {
            return iconComponent.getPreferredSize();
        }
    }

    /** Kleiner, in die Ecke gemalter Dropdown-Indikator (Dreieck). */
    private final class Chevron extends JComponent {

        Chevron() {
            setOpaque(false);
            setForeground(FTheme.getInstance().getTextMuted());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!isEnabled()) {
                        return;
                    }
                    Container parent = getParent();
                    if (parent instanceof ActionButton) {
                        ((ActionButton) parent).showDropdown();
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (!isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            FIconPaint.hints(g2);
            int w = getWidth();
            int h = getHeight();
            int pad = Math.max(1, Math.min(w, h) / 4);
            Path2D.Float tri = new Path2D.Float();
            tri.moveTo(pad, pad);
            tri.lineTo(w - pad, pad);
            tri.lineTo(w / 2f, h - pad);
            tri.closePath();
            g2.setColor(getForeground());
            g2.fill(tri);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Dropdown-Popup
    // ------------------------------------------------------------------

    private JPopupMenu buildDropdownPopup(FRibbonAction parentAction) {
        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        FTheme theme = FTheme.getInstance();
        popup.setBackground(theme.getSurface());

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        for (FRibbonAction item : parentAction.getDropdownItems()) {
            content.add(buildDropdownRow(item, popup));
        }
        popup.add(content);
        return popup;
    }

    private JComponent buildDropdownRow(FRibbonAction item, JPopupMenu popup) {
        FTheme theme = FTheme.getInstance();

        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setEnabled(item.isEnabled());

        FIconComponent icon = new FIconComponent();
        icon.setIcon(item.getIcon());
        FIconButtonStyler.menu().apply(icon);
        icon.setPreferredSize(new Dimension(22, 22));
        icon.setEnabled(item.isEnabled());

        JLabel label = new JLabel(item.getLabel());
        label.setFont(theme.getFont(FFontRole.LABEL));
        label.setForeground(theme.getText());
        label.setEnabled(item.isEnabled());

        row.add(icon, BorderLayout.WEST);
        row.add(label, BorderLayout.CENTER);

        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!item.isEnabled()) {
                    return;
                }
                popup.setVisible(false);
                ActionListener l = item.getListener();
                if (l != null) {
                    l.actionPerformed(new ActionEvent(row, ActionEvent.ACTION_PERFORMED, item.getLabel()));
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                if (!item.isEnabled()) {
                    return;
                }
                row.setOpaque(true);
                row.setBackground(FColors.withAlpha(theme.getPrimary(), 40));
                row.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                row.setOpaque(false);
                row.repaint();
            }
        });
        return row;
    }
}
