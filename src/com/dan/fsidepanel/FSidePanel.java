package com.dan.fsidepanel;

import com.dan.fstyle.FTheme;
import com.dan.fstyle.FFontRole;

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
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/**
 * Slide-out Navigations-Panel (Material-Drawer-Pattern). Zwei Modi:
 * <ul>
 *   <li><b>modal=true</b>: überdeckt den gesamten Elternbereich (in eine
 *       {@link javax.swing.JLayeredPane} einhängen), mit abgedunkeltem
 *       Scrim; Klick auf den Scrim schließt das Panel.</li>
 *   <li><b>modal=false</b> (Default): dockt sich selbst ein — die
 *       {@code preferredSize}-Breite animiert zwischen 0 und
 *       {@code panelWidth}, klassischer ein-/ausklappbarer Sidebar-Effekt
 *       in einem {@code BorderLayout.WEST/EAST}-Slot.</li>
 * </ul>
 */
public class FSidePanel extends JComponent {

    private static final int HEADER_H = 44;
    private static final int ROW_H = 40;

    private FDrawerModel model = new FDrawerModel.DefaultFDrawerModel();
    private FDrawerEdge edge = FDrawerEdge.LEFT;
    private String title = "";
    private int panelWidth = 240;
    private boolean modal = false;
    private boolean open = false;
    private boolean closeOnItemSelect = true;

    private float openProgress = 0f;
    private int hoverIndex = -1;
    private boolean hoverClose = false;

    private final Timer timer;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            if ("selectedIndex".equals(evt.getPropertyName())) {
                fireItemSelected(model.getSelectedIndex());
            }
            repaint();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            repaint();
        }
    };

    public FSidePanel() {
        setOpaque(!modal);
        setFocusable(true);
        setCursor(Cursor.getDefaultCursor());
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
                hoverIndex = -1;
                hoverClose = false;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        super.removeNotify();
    }

    // ---- Bean-Properties ---------------------------------------------

    public FDrawerModel getModel() {
        return model;
    }

    public void setModel(FDrawerModel model) {
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        model.addPropertyChangeListener(modelListener);
        repaint();
    }

    public FDrawerEdge getEdge() {
        return edge;
    }

    public void setEdge(FDrawerEdge edge) {
        this.edge = edge;
        repaint();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title == null ? "" : title;
        repaint();
    }

    public int getPanelWidth() {
        return panelWidth;
    }

    public void setPanelWidth(int panelWidth) {
        this.panelWidth = Math.max(120, panelWidth);
        revalidate();
        repaint();
    }

    public boolean isModal() {
        return modal;
    }

    public void setModal(boolean modal) {
        this.modal = modal;
        setOpaque(!modal);
        revalidate();
        repaint();
    }

    public boolean isCloseOnItemSelect() {
        return closeOnItemSelect;
    }

    public void setCloseOnItemSelect(boolean closeOnItemSelect) {
        this.closeOnItemSelect = closeOnItemSelect;
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        if (this.open == open) {
            return;
        }
        this.open = open;
        ensureRunning();
        fireOpenStateChanged(open);
        revalidateWithParent();
    }

    public void toggle() {
        setOpen(!open);
    }

    public void addFSidePanelListener(FSidePanelListener l) {
        listenerList.add(FSidePanelListener.class, l);
    }

    public void removeFSidePanelListener(FSidePanelListener l) {
        listenerList.remove(FSidePanelListener.class, l);
    }

    private void fireItemSelected(int index) {
        for (FSidePanelListener l : listenerList.getListeners(FSidePanelListener.class)) {
            l.itemSelected(index);
        }
    }

    private void fireOpenStateChanged(boolean isOpen) {
        for (FSidePanelListener l : listenerList.getListeners(FSidePanelListener.class)) {
            l.openStateChanged(isOpen);
        }
    }

    // ---- Layout ---------------------------------------------------------

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        if (modal) {
            Dimension parentSize = getParent() != null ? getParent().getSize() : new Dimension(panelWidth, 400);
            return parentSize.width > 0 ? parentSize : new Dimension(panelWidth, 400);
        }
        int h = HEADER_H + model.getItemCount() * ROW_H + 12;
        int w = (int) (panelWidth * openProgress);
        if (open && w < 1) w = 1; // Verhindert 0-Breite im Layout
        return new Dimension(w, Math.max(h, 200));
    }

    /**
     * Im modalen Modus: wenn das Panel geschlossen ist (openProgress == 0),
     * sollen Mouse-Events durchfallen, damit darunterliegende Komponenten
     * (z.B. der Toggle-Button) erreichbar bleiben.
     */
    @Override
    public boolean contains(int x, int y) {
        if (modal && openProgress <= 0f) {
            return false;
        }
        return super.contains(x, y);
    }

    private int panelX() {
        if (!modal) {
            return 0;
        }
        if (edge == FDrawerEdge.LEFT) {
            return (int) (-panelWidth * (1 - openProgress));
        }
        return getWidth() - (int) (panelWidth * openProgress);
    }

    // ---- Interaction ------------------------------------------------------

    private void handleClick(int x, int y) {
        int px = panelX();
        boolean insidePanel = x >= px && x < px + panelWidth;
        if (modal && !insidePanel) {
            if (open) {
                setOpen(false);
            }
            return;
        }
        if (!insidePanel) {
            return;
        }
        int localX = x - px;
        if (localX > panelWidth - 34 && y < HEADER_H) {
            setOpen(false);
            return;
        }
        if (y < HEADER_H) {
            return;
        }
        int row = (y - HEADER_H) / ROW_H;
        if (row >= 0 && row < model.getItemCount()) {
            model.setSelectedIndex(row);
            if (modal && closeOnItemSelect) {
                setOpen(false);
            }
        }
    }

    private void updateHover(int x, int y) {
        int px = panelX();
        boolean insidePanel = x >= px && x < px + panelWidth;
        int localX = x - px;
        hoverClose = insidePanel && localX > panelWidth - 34 && y < HEADER_H;
        if (insidePanel && y >= HEADER_H) {
            int row = (y - HEADER_H) / ROW_H;
            hoverIndex = (row >= 0 && row < model.getItemCount()) ? row : -1;
        } else {
            hoverIndex = -1;
        }
        repaint();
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
            openProgress += diff * 0.24f;
        } else {
            openProgress = target;
        }
        revalidateWithParent();
        if (openProgress == target) {
            timer.stop();
        }
    }

    /**
     * Revalidiert dieses Panel UND den Eltern-Container, damit das
     * übergeordnete Layout (z.B. BorderLayout) die Breite neu verteilt.
     */
    private void revalidateWithParent() {
        revalidate();
        repaint();
        if (getParent() != null) {
            getParent().revalidate();
            getParent().repaint();
        }
    }

    // ---- Painting -------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        FTheme theme = FTheme.getInstance();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (modal) {
            int scrimAlpha = (int) (140 * openProgress);
            if (scrimAlpha > 0) {
                g2.setColor(new Color(0, 0, 0, scrimAlpha));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        } else if (isOpaque()) {
            g2.setColor(theme.getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        if (panelWidth * openProgress < 0.5f) {
            g2.dispose();
            return;
        }

        int px = panelX();
        int panelH = getHeight();
        int drawW = modal ? panelWidth : Math.max(1, getWidth());

        g2.setColor(theme.getSurface());
        g2.fillRect(px, 0, drawW, panelH);
        if (modal) {
            g2.setColor(theme.getShadow());
            int shadowX = edge == FDrawerEdge.LEFT ? px + drawW : px - 6;
            g2.fillRect(shadowX, 0, 6, panelH);
        }
        g2.setColor(theme.getGlassRim());
        g2.setStroke(new BasicStroke(1f));
        if (edge == FDrawerEdge.LEFT) {
            g2.drawLine(px + drawW, 0, px + drawW, panelH);
        } else {
            g2.drawLine(px, 0, px, panelH);
        }

        // Header
        g2.setFont(theme.getFont(FFontRole.TITLE));
        g2.setColor(theme.getText());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, px + 16, HEADER_H / 2f + fm.getAscent() / 2f - 3);

        // Close-Kreuz
        int cx = px + drawW - 22;
        int cy = HEADER_H / 2;
        g2.setColor(hoverClose ? theme.getText() : theme.getTextMuted());
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int s = 6;
        g2.drawLine(cx - s, cy - s, cx + s, cy + s);
        g2.drawLine(cx - s, cy + s, cx + s, cy - s);

        g2.setColor(theme.getGlassRim());
        g2.drawLine(px, HEADER_H, px + drawW, HEADER_H);

        // Items
        for (int i = 0; i < model.getItemCount(); i++) {
            paintItem(g2, theme, i, px, drawW);
        }

        g2.dispose();
    }

    private void paintItem(Graphics2D g2, FTheme theme, int index, int px, int drawW) {
        int y = HEADER_H + index * ROW_H;
        boolean selected = index == model.getSelectedIndex();
        boolean hovered = index == hoverIndex;

        if (selected) {
            g2.setColor(theme.getSelectionBackground());
            g2.fillRect(px, y, drawW, ROW_H);
            g2.setColor(theme.getPrimary());
            g2.fillRect(px, y, 3, ROW_H);
        } else if (hovered) {
            g2.setColor(theme.getGlassBody());
            g2.fillRect(px, y, drawW, ROW_H);
        }

        FDrawerItem item = model.getItem(index);
        g2.setFont(theme.getFont(FFontRole.BODY));
        g2.setColor(selected ? theme.getSelectionForeground() : theme.getText());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(item.getLabel(), px + 18, y + (ROW_H + fm.getAscent() - fm.getDescent()) / 2f);

        Integer badge = item.getBadgeCount();
        if (badge != null && badge > 0) {
            String s = badge > 99 ? "99+" : String.valueOf(badge);
            g2.setFont(theme.getFont(FFontRole.CAPTION));
            FontMetrics fm2 = g2.getFontMetrics();
            int bw = Math.max(20, fm2.stringWidth(s) + 12);
            int bh = 18;
            int bx = px + drawW - bw - 14;
            int by = y + (ROW_H - bh) / 2;
            if (bx > px + 18) {
                g2.setColor(theme.getAccent());
                g2.fill(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
                g2.setColor(Color.WHITE);
                g2.drawString(s, bx + (bw - fm2.stringWidth(s)) / 2f, by + (bh + fm2.getAscent() - fm2.getDescent()) / 2f);
            }
        }
    }
}
