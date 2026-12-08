package com.dan.fpropertygrid;

import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

/**
 * Tabellarischer Object-Inspector: Eigenschaftsname links, typ-bewusster
 * Editor rechts. STRING/INTEGER/DOUBLE öffnen ein inline {@link JTextField},
 * BOOLEAN togglet per Klick, ENUM und COLOR schalten per Klick durch die
 * verfügbaren Werte. Optionale Kategorien-Kopfzeilen bei Gruppenwechsel.
 */
public class FPropertyGrid extends JComponent {

    private static final Color[] COLOR_PALETTE = {
            new Color(0x00, 0xB5, 0xAD), new Color(0x8B, 0x00, 0x24), new Color(0x00, 0xCC, 0x66),
            new Color(0xFF, 0x8C, 0x00), new Color(0xB3, 0x00, 0x1B), new Color(0x1E, 0x7A, 0xFF),
            new Color(0xFF, 0x2B, 0xD6), new Color(0xEA, 0xFB, 0xFF)
    };

    private FPropertyModel model = new FPropertyModel.DefaultFPropertyModel();
    private int rowHeight = 28;
    private int headerRowHeight = 24;
    private float labelColRatio = 0.45f;

    private int hoverRow = -1;
    private JTextField editor;
    private FPropertyItem editingItem;

    private final List<Row> rows = new ArrayList<Row>();
    private final java.util.Map<FPropertyItem, Integer> itemRowIndex = new java.util.IdentityHashMap<FPropertyItem, Integer>();

    private final EventListenerListShim listeners = new EventListenerListShim();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            layoutRows();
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

    public FPropertyGrid() {
        setOpaque(true);
        setFocusable(true);
        setLayout(null);
        model.addPropertyChangeListener(modelListener);
        layoutRows();

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                int r = rowAt(e.getY());
                if (r != hoverRow) {
                    hoverRow = r;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverRow = -1;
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

    public FPropertyModel getModel() {
        return model;
    }

    public void setModel(FPropertyModel model) {
        commitEditIfAny(true);
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        model.addPropertyChangeListener(modelListener);
        layoutRows();
        revalidate();
        repaint();
    }

    public int getRowHeight() {
        return rowHeight;
    }

    public void setRowHeight(int rowHeight) {
        this.rowHeight = Math.max(20, rowHeight);
        revalidate();
        repaint();
    }

    public float getLabelColRatio() {
        return labelColRatio;
    }

    public void setLabelColRatio(float labelColRatio) {
        this.labelColRatio = Math.max(0.2f, Math.min(0.8f, labelColRatio));
        repaint();
    }

    public void addFPropertyGridListener(FPropertyGridListener l) {
        listeners.add(l);
    }

    public void removeFPropertyGridListener(FPropertyGridListener l) {
        listeners.remove(l);
    }

    // ---- Row-Modell (Header + Item, geflacht) -----------------------------

    private static final class Row {
        final boolean header;
        final String headerText;
        final FPropertyItem item;

        Row(String headerText) {
            this.header = true;
            this.headerText = headerText;
            this.item = null;
        }

        Row(FPropertyItem item) {
            this.header = false;
            this.headerText = null;
            this.item = item;
        }
    }

    private void layoutRows() {
        rows.clear();
        itemRowIndex.clear();
        String lastCategory = "\u0000__NONE__";
        boolean first = true;
        for (FPropertyItem item : model.getItems()) {
            String cat = item.getCategory();
            if (cat != null && (first || !cat.equals(lastCategory))) {
                rows.add(new Row(cat));
                lastCategory = cat;
            } else if (cat == null) {
                lastCategory = "\u0000__NONE__";
            }
            itemRowIndex.put(item, rows.size());
            rows.add(new Row(item));
            first = false;
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int h = 4;
        for (Row r : rows) {
            h += r.header ? headerRowHeight : rowHeight;
        }
        return new Dimension(280, Math.max(h, rowHeight + 4));
    }

    private int rowTop(int rowIndex) {
        int y = 2;
        for (int i = 0; i < rowIndex; i++) {
            y += rows.get(i).header ? headerRowHeight : rowHeight;
        }
        return y;
    }

    private int rowAt(int y) {
        int acc = 2;
        for (int i = 0; i < rows.size(); i++) {
            int h = rows.get(i).header ? headerRowHeight : rowHeight;
            if (y >= acc && y < acc + h) {
                return i;
            }
            acc += h;
        }
        return -1;
    }

    private int labelColWidth() {
        return (int) (getWidth() * labelColRatio);
    }

    // ---- Interaction ------------------------------------------------------

    private void handleClick(int x, int y) {
        int r = rowAt(y);
        if (r < 0 || r >= rows.size()) {
            commitEditIfAny(true);
            return;
        }
        Row row = rows.get(r);
        if (row.header) {
            commitEditIfAny(true);
            return;
        }
        FPropertyItem item = row.item;
        int lw = labelColWidth();
        boolean onValue = x >= lw;
        if (!onValue) {
            commitEditIfAny(true);
            return;
        }
        if (!item.isEditable()) {
            return;
        }
        switch (item.getType()) {
            case BOOLEAN: {
                commitEditIfAny(true);
                Object old = item.getValue();
                boolean newVal = !Boolean.TRUE.equals(old);
                item.setValue(newVal);
                model.notifyValueChanged(item, old, newVal);
                fireValueChanged(item.getName(), old, newVal);
                repaint();
                break;
            }
            case ENUM: {
                commitEditIfAny(true);
                String[] values = item.getEnumValues();
                if (values == null || values.length == 0) {
                    break;
                }
                Object old = item.getValue();
                int idx = indexOf(values, old == null ? null : old.toString());
                String newVal = values[(idx + 1) % values.length];
                item.setValue(newVal);
                model.notifyValueChanged(item, old, newVal);
                fireValueChanged(item.getName(), old, newVal);
                repaint();
                break;
            }
            case COLOR: {
                commitEditIfAny(true);
                Object old = item.getValue();
                int idx = indexOfColor(old instanceof Color ? (Color) old : null);
                Color newVal = COLOR_PALETTE[(idx + 1) % COLOR_PALETTE.length];
                item.setValue(newVal);
                model.notifyValueChanged(item, old, newVal);
                fireValueChanged(item.getName(), old, newVal);
                repaint();
                break;
            }
            case STRING:
            case INTEGER:
            case DOUBLE:
                startEdit(item, r);
                break;
            default:
                break;
        }
    }

    private static int indexOf(String[] arr, String v) {
        if (v == null) {
            return -1;
        }
        for (int i = 0; i < arr.length; i++) {
            if (arr[i].equals(v)) {
                return i;
            }
        }
        return -1;
    }

    private static int indexOfColor(Color c) {
        if (c == null) {
            return -1;
        }
        for (int i = 0; i < COLOR_PALETTE.length; i++) {
            if (COLOR_PALETTE[i].equals(c)) {
                return i;
            }
        }
        return -1;
    }

    private void startEdit(final FPropertyItem item, int rowIndex) {
        commitEditIfAny(true);
        int lw = labelColWidth();
        int top = rowTop(rowIndex);
        editor = new JTextField();
        Object v = item.getValue();
        editor.setText(v == null ? "" : String.valueOf(v));
        editor.setBounds(lw + 2, top + 2, getWidth() - lw - 6, rowHeight - 4);
        editor.setBorder(javax.swing.BorderFactory.createLineBorder(FTheme.getInstance().getPrimary()));
        editingItem = item;

        editor.addActionListener(e -> commitEditIfAny(true));
        editor.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                commitEditIfAny(true);
            }
        });
        editor.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    cancelEdit();
                }
            }
        });

        add(editor);
        revalidate();
        repaint();
        final JTextField fieldRef = editor;
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                fieldRef.requestFocusInWindow();
                fieldRef.selectAll();
            }
        });
    }

    private void cancelEdit() {
        if (editor != null) {
            remove(editor);
            editor = null;
            editingItem = null;
            repaint();
        }
    }

    /** Committet den aktiven Text-Editor, falls einer offen ist. */
    public void commitEditIfAny(boolean removeField) {
        if (editor == null || editingItem == null) {
            return;
        }
        FPropertyItem item = editingItem;
        String text = editor.getText();
        Object old = item.getValue();
        Object newVal = old;
        boolean valid = true;
        try {
            switch (item.getType()) {
                case INTEGER:
                    newVal = Integer.parseInt(text.trim());
                    break;
                case DOUBLE:
                    newVal = Double.parseDouble(text.trim());
                    break;
                default:
                    newVal = text;
                    break;
            }
        } catch (NumberFormatException ex) {
            valid = false;
        }
        if (removeField) {
            remove(editor);
            editor = null;
            editingItem = null;
        }
        if (valid && !newVal.equals(old)) {
            item.setValue(newVal);
            model.notifyValueChanged(item, old, newVal);
            fireValueChanged(item.getName(), old, newVal);
        }
        repaint();
    }

    private void fireValueChanged(String name, Object oldValue, Object newValue) {
        for (FPropertyGridListener l : listeners.list()) {
            l.valueChanged(name, oldValue, newValue);
        }
    }

    // ---- Painting -------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        FTheme theme = FTheme.getInstance();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (isOpaque()) {
            g2.setColor(theme.getSurface());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        int lw = labelColWidth();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int top = rowTop(i);
            int h = row.header ? headerRowHeight : rowHeight;

            if (row.header) {
                g2.setColor(theme.getGlassBody());
                g2.fillRect(0, top, getWidth(), h);
                g2.setFont(theme.getFont(FFontRole.CAPTION).deriveFont(Font.BOLD));
                g2.setColor(theme.getTextMuted());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(row.headerText.toUpperCase(), 8, top + (h + fm.getAscent() - fm.getDescent()) / 2f);
                continue;
            }

            if (i == hoverRow) {
                g2.setColor(theme.getGlassBody());
                g2.fillRect(0, top, getWidth(), h);
            }

            FPropertyItem item = row.item;
            g2.setFont(theme.getFont(FFontRole.BODY));
            g2.setColor(item.isEditable() ? theme.getText() : theme.getTextMuted());
            FontMetrics fm = g2.getFontMetrics();
            String label = ellipsize(g2, item.getName(), lw - 16);
            g2.drawString(label, 8, top + (h + fm.getAscent() - fm.getDescent()) / 2f);

            g2.setColor(theme.getGlassRim());
            g2.drawLine(lw, top, lw, top + h);

            if (item != editingItem) {
                paintValue(g2, theme, item, lw, top, h);
            }

            g2.setColor(theme.getGlassRim());
            g2.drawLine(0, top + h, getWidth(), top + h);
        }
        g2.dispose();
    }

    private void paintValue(Graphics2D g2, FTheme theme, FPropertyItem item, int lw, int top, int h) {
        int vx = lw + 10;
        int cy = top + h / 2;
        switch (item.getType()) {
            case BOOLEAN: {
                boolean val = Boolean.TRUE.equals(item.getValue());
                RoundRectangle2D box = new RoundRectangle2D.Float(vx, cy - 8, 16, 16, 4, 4);
                g2.setColor(val ? theme.getPrimary() : theme.getGlassBody());
                g2.fill(box);
                g2.setColor(theme.getGlassRim());
                g2.draw(box);
                if (val) {
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D check = new Path2D.Float();
                    check.moveTo(vx + 3, cy);
                    check.lineTo(vx + 6.5, cy + 4);
                    check.lineTo(vx + 13, cy - 5);
                    g2.draw(check);
                }
                break;
            }
            case COLOR: {
                Object v = item.getValue();
                Color c = v instanceof Color ? (Color) v : Color.GRAY;
                g2.setColor(c);
                Ellipse2D dot = new Ellipse2D.Float(vx, cy - 8, 16, 16);
                g2.fill(dot);
                g2.setColor(theme.getGlassRim());
                g2.draw(dot);
                g2.setFont(theme.getFont(FFontRole.CAPTION));
                g2.setColor(theme.getTextMuted());
                String hex = String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(hex, vx + 24, top + (h + fm.getAscent() - fm.getDescent()) / 2f);
                break;
            }
            case ENUM: {
                Object v = item.getValue();
                String s = v == null ? "" : v.toString();
                g2.setColor(theme.getText());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(s, vx, top + (h + fm.getAscent() - fm.getDescent()) / 2f);
                paintChevron(g2, theme, getWidth() - 16, cy);
                break;
            }
            default: {
                Object v = item.getValue();
                String s = v == null ? "" : String.valueOf(v);
                g2.setColor(theme.getText());
                FontMetrics fm = g2.getFontMetrics();
                String shown = ellipsize(g2, s, getWidth() - vx - 10);
                g2.drawString(shown, vx, top + (h + fm.getAscent() - fm.getDescent()) / 2f);
                break;
            }
        }
    }

    private void paintChevron(Graphics2D g2, FTheme theme, int cx, int cy) {
        g2.setColor(theme.getTextMuted());
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D p = new Path2D.Float();
        p.moveTo(cx - 4, cy - 3);
        p.lineTo(cx, cy + 2);
        p.lineTo(cx + 4, cy - 3);
        g2.draw(p);
    }

    private String ellipsize(Graphics2D g2, String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        FontMetrics fm = g2.getFontMetrics();
        if (maxWidth <= 0 || fm.stringWidth(text) <= maxWidth) {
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

    /** Minimaler Ersatz für javax.swing.event.EventListenerList (typ-generisch, hier auf 1 Typ begrenzt). */
    private static final class EventListenerListShim {
        private final List<FPropertyGridListener> l = new ArrayList<FPropertyGridListener>();

        void add(FPropertyGridListener listener) {
            l.add(listener);
        }

        void remove(FPropertyGridListener listener) {
            l.remove(listener);
        }

        List<FPropertyGridListener> list() {
            return l;
        }
    }
}
