package com.dan.ftable;

import javax.swing.Timer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FTreeTable — hierarchische Erweiterung von {@link FTable} im
 * ReagenzglasBar-/Laboratory-Dark-Look: Expand/Collapse-Pfeile in Spalte 0,
 * Einrueckung je Ebene, animierte Pfeil-Rotation, sonst identisches Styling
 * (Stripes, Hover-Glow, Selektion) wie {@link FTable}.
 *
 * <p><b>Architektur-Hinweis (Animations-Timer):</b> {@link FTable} kapselt
 * seinen Hover-Glow-Timer privat und bietet keinen Erweiterungspunkt fuer
 * zusaetzliche Animationen. Anstatt {@code FTable} anzufassen, betreibt
 * {@code FTreeTable} einen zweiten, eigenstaendigen 16ms-Timer ausschliesslich
 * fuer die Pfeil-Rotation. Das weicht von der "ein Timer pro Komponente"-Regel
 * bewusst und dokumentiert ab; beide Timer laufen nur bei tatsaechlicher
 * Bewegung (ensureRunning-Idiom) und sind fachlich unabhaengig
 * (Hover-Glow vs. Expand-Animation).</p>
 *
 * <p><b>Bekannte Einschraenkung (v1):</b> kein {@code RowSorter}-Support
 * (siehe {@link DefaultFTreeTableModel}), keine Lazy-Loading-Schnittstelle,
 * kein Persistieren des Expand-Zustands. Alles mit ueberschaubarem Aufwand
 * nachruestbar, siehe Klassenkommentar in {@link DefaultFTreeTableModel}.</p>
 */
public class FTreeTable extends FTable {

    private final FTreeTableCellRenderer treeCellRenderer = new FTreeTableCellRenderer();

    /** Aktuelle Anzeige-Progression (0..1) je Knoten waehrend der Toggle-Animation. */
    private final Map<FTreeNode<?>, Float> toggleProgress = new HashMap<FTreeNode<?>, Float>();
    private final Timer arrowTimer;
    private static final float ARROW_EASE = 0.28f;
    private static final float ARROW_SETTLE = 0.01f;

    private boolean toggleOnDoubleClick = true;

    public FTreeTable() {
        super();
        arrowTimer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { arrowTick(); }
        });
        configureTree();
    }

    public FTreeTable(DefaultFTreeTableModel model) {
        super(model);
        arrowTimer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { arrowTick(); }
        });
        configureTree();
    }

    private void configureTree() {
        // Sortierung deaktiviert (siehe Klassenkommentar) — Eltern-Kind-
        // Reihenfolge darf nicht durch einen RowSorter verwuerfelt werden.
        super.setAutoCreateRowSorter(false);

        MouseAdapter toggleListener = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { handleToggleClick(e); }
        };
        addMouseListener(toggleListener);
    }

    /**
     * Ueberschrieben, um Sortierung dauerhaft zu unterbinden (siehe
     * Klassenkommentar). Aufruf ist ein bewusstes No-Op.
     */
    @Override
    public void setAutoCreateRowSorter(boolean autoCreateRowSorter) {
        // No-Op: FTreeTable unterstuetzt in v1 keinen RowSorter.
    }

    // ----------------------------------------------------------------------
    //  Renderer-Delegation (Spalte 0 -> Baum-Renderer)
    // ----------------------------------------------------------------------

    @Override
    public TableCellRenderer getCellRenderer(int row, int column) {
        TableColumn col = getColumnModel().getColumn(column);
        TableCellRenderer custom = col.getCellRenderer();
        if (custom != null) {
            return custom;
        }
        if (column == 0) {
            return treeCellRenderer;
        }
        return super.getCellRenderer(row, column);
    }

    // ----------------------------------------------------------------------
    //  Klick-Handling: Toggle bei Klick auf den Pfeil-Bereich
    // ----------------------------------------------------------------------

    private void handleToggleClick(MouseEvent e) {
        int row = rowAtPoint(e.getPoint());
        if (row < 0) {
            return;
        }
        FTreeNode<?> node = getNodeForRow(row);
        if (node == null || node.isLeaf()) {
            return;
        }
        int col = columnAtPoint(e.getPoint());
        if (col != 0) {
            return;
        }

        Rectangle cellRect = getCellRect(row, 0, false);
        int leftBorder = 10; // muss mit FTreeTableCellRenderer-Border uebereinstimmen
        int indent = node.getDepth() * FTreeTableCellRenderer.INDENT_PER_LEVEL;
        int toggleStart = cellRect.x + leftBorder + indent;
        int toggleEnd = toggleStart + FTreeTableCellRenderer.TOGGLE_WIDTH;

        boolean onArrow = e.getX() >= toggleStart && e.getX() <= toggleEnd;
        boolean doubleClickAnywhere = toggleOnDoubleClick && e.getClickCount() == 2;

        if (onArrow || doubleClickAnywhere) {
            toggleNode(node);
        }
    }

    // ----------------------------------------------------------------------
    //  Expand/Collapse — oeffentliche API (delegiert an das Model)
    // ----------------------------------------------------------------------

    /** Klappt einen Knoten um und startet die Pfeil-Rotationsanimation. */
    public void toggleNode(FTreeNode<?> node) {
        if (node == null || node.isLeaf() || !(getModel() instanceof DefaultFTreeTableModel)) {
            return;
        }
        float startProgress = getToggleProgress(node);
        ((DefaultFTreeTableModel) getModel()).toggleNode(node);
        toggleProgress.put(node, startProgress);
        ensureArrowTimerRunning();
    }

    public void expandNode(FTreeNode<?> node) {
        setNodeExpanded(node, true);
    }

    public void collapseNode(FTreeNode<?> node) {
        setNodeExpanded(node, false);
    }

    private void setNodeExpanded(FTreeNode<?> node, boolean expanded) {
        if (node == null || node.isLeaf() || node.isExpanded() == expanded
                || !(getModel() instanceof DefaultFTreeTableModel)) {
            return;
        }
        float startProgress = getToggleProgress(node);
        ((DefaultFTreeTableModel) getModel()).setExpanded(node, expanded);
        toggleProgress.put(node, startProgress);
        ensureArrowTimerRunning();
    }

    public void expandAll() {
        if (getModel() instanceof DefaultFTreeTableModel) {
            ((DefaultFTreeTableModel) getModel()).expandAll();
            toggleProgress.clear();
            repaint();
        }
    }

    public void collapseAll() {
        if (getModel() instanceof DefaultFTreeTableModel) {
            ((DefaultFTreeTableModel) getModel()).collapseAll();
            toggleProgress.clear();
            repaint();
        }
    }

    public boolean isToggleOnDoubleClick() {
        return toggleOnDoubleClick;
    }

    public void setToggleOnDoubleClick(boolean toggleOnDoubleClick) {
        this.toggleOnDoubleClick = toggleOnDoubleClick;
    }

    /** Aktuell selektierter Knoten, oder null. */
    public FTreeNode<?> getSelectedNode() {
        int row = getSelectedRow();
        return (row < 0) ? null : getNodeForRow(row);
    }

    // ----------------------------------------------------------------------
    //  Fuer FTreeTableCellRenderer (package-private, analog getGlowRow() in FTable)
    // ----------------------------------------------------------------------

    FTreeNode<?> getNodeForRow(int row) {
        TableModel m = getModel();
        if (m instanceof DefaultFTreeTableModel) {
            return ((DefaultFTreeTableModel) m).getNodeAt(row);
        }
        return null;
    }

    float getToggleProgress(FTreeNode<?> node) {
        Float p = toggleProgress.get(node);
        if (p != null) {
            return p;
        }
        return node.isExpanded() ? 1f : 0f;
    }

    // ----------------------------------------------------------------------
    //  Animations-Tick (siehe Klassenkommentar: eigenstaendiger Timer)
    // ----------------------------------------------------------------------

    private void ensureArrowTimerRunning() {
        if (arrowTimer != null && !arrowTimer.isRunning()) {
            arrowTimer.start();
        }
    }

    private void arrowTick() {
        boolean stillAnimating = false;
        List<FTreeNode<?>> settled = new ArrayList<FTreeNode<?>>();

        for (Map.Entry<FTreeNode<?>, Float> entry : toggleProgress.entrySet()) {
            FTreeNode<?> node = entry.getKey();
            float target = node.isExpanded() ? 1f : 0f;
            float progress = entry.getValue();
            progress += (target - progress) * ARROW_EASE;
            if (Math.abs(target - progress) < ARROW_SETTLE) {
                progress = target;
                settled.add(node);
            } else {
                stillAnimating = true;
            }
            entry.setValue(progress);
        }
        for (FTreeNode<?> node : settled) {
            toggleProgress.remove(node);
        }
        repaint();
        if (!stillAnimating) {
            arrowTimer.stop();
        }
    }
}
