package com.dan.fkanban;

import com.dan.fstyle.FTheme;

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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Kanban-Board: Spalten nebeneinander, Karten darin per Drag umsortier-
 * und spaltenübergreifend verschiebbar. An {@link FTheme} gebunden (Farben,
 * Schrift) — reagiert live auf Preset-Wechsel.
 */
public class FKanbanBoard extends JComponent {

    private FKanbanModel model = new FKanbanModel.DefaultFKanbanModel();

    private int columnWidth = 220;
    private int columnGap = 14;
    private int marginLeft = 10;
    private int headerHeight = 36;
    private int cardHeight = 76;
    private int cardGap = 8;
    private int cardPad = 10;
    private int arc = 12;
    private double animationSpeed = 0.24;

    private final Map<FKanbanCard, Point2D.Float> animPos = new IdentityHashMap<FKanbanCard, Point2D.Float>();
    private final Timer timer;
    private final EventListenerList listenerList = new EventListenerList();

    private FKanbanCard draggingCard = null;
    private String dragSourceColumnId = null;
    private float dragMouseX, dragMouseY;
    private int dragOffsetX, dragOffsetY;
    private String hoverColumnId = null;
    private FKanbanCard hoverCard = null;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            ensureRunning();
            revalidate();
            repaint();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            repaint();
        }
    };

    public FKanbanBoard() {
        setOpaque(true);
        setFocusable(true);
        model.addPropertyChangeListener(modelListener);

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                FKanbanCard card = cardAt(e.getX(), e.getY());
                if (card == null) {
                    return;
                }
                draggingCard = card;
                dragSourceColumnId = columnIdOf(card);
                Point2D.Float pos = animPos.get(card);
                dragOffsetX = e.getX() - (int) (pos != null ? pos.x : 0);
                dragOffsetY = e.getY() - (int) (pos != null ? pos.y : 0);
                dragMouseX = e.getX() - dragOffsetX;
                dragMouseY = e.getY() - dragOffsetY;
                ensureRunning();
                repaint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (draggingCard == null) {
                    return;
                }
                dragMouseX = e.getX() - dragOffsetX;
                dragMouseY = e.getY() - dragOffsetY;
                int colIdx = columnIndexAt(e.getX());
                List<FKanbanColumn> columns = model.getColumns();
                if (colIdx >= 0 && colIdx < columns.size()) {
                    FKanbanColumn targetCol = columns.get(colIdx);
                    hoverColumnId = targetCol.getId();
                    int rowIdx = rowIndexInColumn(targetCol, dragMouseY + cardHeight / 2f, draggingCard);
                    model.moveCard(draggingCard.getId(), targetCol.getId(), rowIdx);
                }
                ensureRunning();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (draggingCard == null) {
                    return;
                }
                String finalColumnId = columnIdOf(draggingCard);
                int finalIndex = indexInColumn(draggingCard, finalColumnId);
                FKanbanCard card = draggingCard;
                String from = dragSourceColumnId;
                draggingCard = null;
                dragSourceColumnId = null;
                hoverColumnId = null;
                if (finalColumnId != null && !(finalColumnId.equals(from) && finalIndex < 0)) {
                    fireCardMoved(card.getId(), from, finalColumnId, Math.max(0, finalIndex));
                }
                ensureRunning();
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

    public FKanbanModel getModel() {
        return model;
    }

    public void setModel(FKanbanModel model) {
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        model.addPropertyChangeListener(modelListener);
        animPos.clear();
        revalidate();
        repaint();
    }

    public int getColumnWidth() {
        return columnWidth;
    }

    public void setColumnWidth(int columnWidth) {
        this.columnWidth = Math.max(120, columnWidth);
        revalidate();
        repaint();
    }

    public int getCardHeight() {
        return cardHeight;
    }

    public void setCardHeight(int cardHeight) {
        this.cardHeight = Math.max(40, cardHeight);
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

    public double getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(double animationSpeed) {
        this.animationSpeed = animationSpeed;
    }

    public void addFKanbanBoardListener(FKanbanBoardListener l) {
        listenerList.add(FKanbanBoardListener.class, l);
    }

    public void removeFKanbanBoardListener(FKanbanBoardListener l) {
        listenerList.remove(FKanbanBoardListener.class, l);
    }

    private void fireCardMoved(String cardId, String from, String to, int toIndex) {
        for (FKanbanBoardListener l : listenerList.getListeners(FKanbanBoardListener.class)) {
            l.cardMoved(cardId, from, to, toIndex);
        }
    }

    // ---- Layout / Hit-Test ---------------------------------------------

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int cols = model.getColumns().size();
        int w = marginLeft + cols * (columnWidth + columnGap);
        int maxCards = 1;
        for (FKanbanColumn c : model.getColumns()) {
            maxCards = Math.max(maxCards, c.getCards().size());
        }
        int h = headerHeight + maxCards * (cardHeight + cardGap) + 40;
        return new Dimension(Math.max(w, 200), Math.max(h, 200));
    }

    private int columnIndexAt(int x) {
        int idx = (x - marginLeft) / (columnWidth + columnGap);
        return Math.max(0, Math.min(model.getColumns().size() - 1, idx));
    }

    private int columnX(int index) {
        return marginLeft + index * (columnWidth + columnGap);
    }

    private FKanbanColumn columnAt(int x, int y) {
        if (y < 0) {
            return null;
        }
        List<FKanbanColumn> columns = model.getColumns();
        for (int i = 0; i < columns.size(); i++) {
            int cx = columnX(i);
            if (x >= cx && x < cx + columnWidth) {
                return columns.get(i);
            }
        }
        return null;
    }

    private FKanbanCard cardAt(int x, int y) {
        FKanbanColumn col = columnAt(x, y);
        if (col == null || y < headerHeight) {
            return null;
        }
        int row = (y - headerHeight) / (cardHeight + cardGap);
        List<FKanbanCard> cards = col.getCards();
        if (row < 0 || row >= cards.size()) {
            return null;
        }
        return cards.get(row);
    }

    private String columnIdOf(FKanbanCard card) {
        for (FKanbanColumn col : model.getColumns()) {
            if (col.getCards().contains(card)) {
                return col.getId();
            }
        }
        return null;
    }

    private int indexInColumn(FKanbanCard card, String columnId) {
        for (FKanbanColumn col : model.getColumns()) {
            if (col.getId().equals(columnId)) {
                return col.getCards().indexOf(card);
            }
        }
        return -1;
    }

    private int rowIndexInColumn(FKanbanColumn column, float mouseY, FKanbanCard excluding) {
        int count = column.getCards().size();
        boolean containsExcluded = column.getCards().contains(excluding);
        int effectiveCount = containsExcluded ? count - 1 : count;
        int idx = (int) Math.round((mouseY - headerHeight) / (cardHeight + cardGap)) - 1;
        return Math.max(0, Math.min(effectiveCount, idx));
    }

    private void ensureInitialPositions(List<FKanbanColumn> columns) {
        for (int ci = 0; ci < columns.size(); ci++) {
            List<FKanbanCard> cards = columns.get(ci).getCards();
            for (int ri = 0; ri < cards.size(); ri++) {
                FKanbanCard card = cards.get(ri);
                if (card == draggingCard) {
                    continue;
                }
                if (!animPos.containsKey(card)) {
                    animPos.put(card, new Point2D.Float(columnX(ci), headerHeight + ri * (cardHeight + cardGap)));
                }
            }
        }
    }

    // ---- Animation -------------------------------------------------------

    private void ensureRunning() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean moving = draggingCard != null;
        List<FKanbanColumn> columns = model.getColumns();
        for (int ci = 0; ci < columns.size(); ci++) {
            FKanbanColumn col = columns.get(ci);
            List<FKanbanCard> cards = col.getCards();
            for (int ri = 0; ri < cards.size(); ri++) {
                FKanbanCard card = cards.get(ri);
                float targetX = columnX(ci);
                float targetY = headerHeight + ri * (cardHeight + cardGap);
                if (card == draggingCard) {
                    animPos.put(card, new Point2D.Float(dragMouseX, dragMouseY));
                    continue;
                }
                Point2D.Float cur = animPos.get(card);
                if (cur == null) {
                    cur = new Point2D.Float(targetX, targetY);
                }
                float nx = cur.x + (targetX - cur.x) * (float) animationSpeed;
                float ny = cur.y + (targetY - cur.y) * (float) animationSpeed;
                if (Math.abs(targetX - nx) < 0.4f && Math.abs(targetY - ny) < 0.4f) {
                    nx = targetX;
                    ny = targetY;
                } else {
                    moving = true;
                }
                animPos.put(card, new Point2D.Float(nx, ny));
            }
        }
        repaint();
        if (!moving) {
            timer.stop();
        }
    }

    // ---- Painting -------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        FTheme theme = FTheme.getInstance();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (isOpaque()) {
            g2.setColor(theme.getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        List<FKanbanColumn> columns = model.getColumns();
        ensureInitialPositions(columns);
        for (int i = 0; i < columns.size(); i++) {
            paintColumnBody(g2, theme, columns.get(i), i);
        }
        for (int i = 0; i < columns.size(); i++) {
            paintColumnHeader(g2, theme, columns.get(i), i);
        }

        // Karten: erst normale, gezogene zuletzt (Elevation)
        for (FKanbanColumn col : columns) {
            for (FKanbanCard card : col.getCards()) {
                if (card != draggingCard) {
                    paintCard(g2, theme, card, false);
                }
            }
        }
        if (draggingCard != null) {
            paintCard(g2, theme, draggingCard, true);
        }

        g2.dispose();
    }

    private void paintColumnBody(Graphics2D g2, FTheme theme, FKanbanColumn col, int index) {
        int x = columnX(index);
        int h = getHeight() - 8;
        RoundRectangle2D body = new RoundRectangle2D.Float(x, 4, columnWidth, h, arc, arc);
        g2.setColor(theme.getSurface());
        g2.fill(body);
        boolean isDropTarget = col.getId().equals(hoverColumnId) && draggingCard != null;
        g2.setColor(isDropTarget ? theme.getPrimary() : theme.getGlassRim());
        g2.setStroke(new BasicStroke(isDropTarget ? 2f : 1.1f));
        g2.draw(body);
    }

    private void paintColumnHeader(Graphics2D g2, FTheme theme, FKanbanColumn col, int index) {
        int x = columnX(index);
        g2.setFont(theme.getFont(com.dan.fstyle.FFontRole.LABEL).deriveFont(Font.BOLD));
        g2.setColor(theme.getText());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(col.getTitle(), x + cardPad, headerHeight / 2f + fm.getAscent() / 2f - 2);

        // Zähler-Badge
        String count = String.valueOf(col.getCards().size());
        int bw = Math.max(20, fm.stringWidth(count) + 12);
        int bh = 18;
        int bx = x + columnWidth - bw - 8;
        int by = (headerHeight - bh) / 2;
        g2.setColor(theme.getGlassBody());
        g2.fill(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
        g2.setColor(theme.getTextMuted());
        g2.setFont(theme.getFont(com.dan.fstyle.FFontRole.CAPTION));
        FontMetrics fm2 = g2.getFontMetrics();
        g2.drawString(count, bx + (bw - fm2.stringWidth(count)) / 2f, by + (bh + fm2.getAscent() - fm2.getDescent()) / 2f);
    }

    private void paintCard(Graphics2D g2, FTheme theme, FKanbanCard card, boolean dragged) {
        Point2D.Float pos = animPos.get(card);
        float x = pos != null ? pos.x : 0;
        float y = pos != null ? pos.y : 0;
        int w = columnWidth - 2 * (cardGap - 2);
        int cx = (int) x + (cardGap - 2);
        int cy = (int) y;

        RoundRectangle2D shape = new RoundRectangle2D.Float(cx, cy, w, cardHeight - cardGap, arc - 2, arc - 2);

        if (dragged) {
            g2.setColor(theme.getShadow());
            g2.fill(new RoundRectangle2D.Float(cx + 2, cy + 5, w, cardHeight - cardGap, arc - 2, arc - 2));
        }

        boolean hover = card == hoverCard && !dragged;
        g2.setColor(dragged || hover ? lighten(theme.getGlassBody(), theme.getSurface()) : theme.getGlassBody());
        g2.fill(shape);
        g2.setColor(theme.getBackground());
        g2.fill(new RoundRectangle2D.Float(cx + 1, cy + 1, w - 2, cardHeight - cardGap - 2, arc - 3, arc - 3));
        g2.setColor(theme.getGlassRim());
        g2.setStroke(new BasicStroke(dragged ? 1.6f : 1f));
        g2.draw(shape);

        // Prioritäts-Streifen
        FCardPriority prio = card.getPriority();
        if (prio != null && prio.color != null) {
            g2.setColor(prio.color);
            g2.fill(new RoundRectangle2D.Float(cx, cy, 4, cardHeight - cardGap, 4, 4));
        }

        // Titel
        g2.setFont(theme.getFont(com.dan.fstyle.FFontRole.BODY).deriveFont(Font.BOLD));
        g2.setColor(theme.getText());
        FontMetrics fm = g2.getFontMetrics();
        String title = ellipsize(g2, card.getTitle(), w - cardPad * 2 - 6);
        g2.drawString(title, cx + cardPad, cy + fm.getAscent() + 6);

        // Beschreibung
        if (card.getDescription() != null && !card.getDescription().isEmpty()) {
            g2.setFont(theme.getFont(com.dan.fstyle.FFontRole.CAPTION));
            g2.setColor(theme.getTextMuted());
            FontMetrics fm2 = g2.getFontMetrics();
            String desc = ellipsize(g2, card.getDescription(), w - cardPad * 2 - 6);
            g2.drawString(desc, cx + cardPad, cy + fm.getAscent() + fm2.getHeight() + 8);
        }
    }

    private static Color lighten(Color base, Color towards) {
        int r = (base.getRed() + towards.getRed()) / 2;
        int g = (base.getGreen() + towards.getGreen()) / 2;
        int b = (base.getBlue() + towards.getBlue()) / 2;
        return new Color(r, g, b, Math.min(255, base.getAlpha() + 40));
    }

    private String ellipsize(Graphics2D g2, String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        FontMetrics fm = g2.getFontMetrics();
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int lo = 0, hi = text.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (fm.stringWidth(text.substring(0, mid) + ellipsis) <= maxWidth) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return text.substring(0, lo) + ellipsis;
    }

    @Override
    public void setCursor(Cursor cursor) {
        super.setCursor(cursor);
    }
}
