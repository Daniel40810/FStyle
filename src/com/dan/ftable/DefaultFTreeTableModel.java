package com.dan.ftable;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * TableModel, das eine {@link FTreeNode}-Hierarchie auf sichtbare Zeilen
 * abbildet ("flatten"): fuer {@link FTreeTable}.
 *
 * <p>Spalte 0 liefert ueber {@link #getValueAt(int, int)} den {@link FTreeNode}
 * selbst (nicht den Nutzwert) — {@link FTreeTableCellRenderer} liest daraus
 * Tiefe, Expand-/Leaf-Zustand fuer Einrueckung und Pfeil-Icon. Alle weiteren
 * Spalten delegieren an den {@link FTreeValueProvider}.</p>
 *
 * <p><b>Bekannte Einschraenkung (v1):</b> Kein {@code RowSorter}-Support.
 * Sortierung wuerde die Eltern-Kind-Reihenfolge zerstoeren; {@link FTreeTable}
 * deaktiviert {@code setAutoCreateRowSorter} deshalb bewusst. Eine
 * "Flat-Only"-Sortierung (nur Geschwister untereinander) ist ein moeglicher
 * Folge-Ausbau, siehe Klassenkommentar in {@link FTreeTable}.</p>
 */
public class DefaultFTreeTableModel extends AbstractTableModel {

    private FTreeNode<?> root;
    private final String[] columnNames;
    @SuppressWarnings("rawtypes")
    private final FTreeValueProvider valueProvider;
    private final boolean showRoot;

    private final List<FTreeNode<?>> visibleRows = new ArrayList<FTreeNode<?>>();

    /**
     * @param root          Wurzelknoten (kann ein synthetischer Container sein)
     * @param columnNames   Spaltentitel; Spalte 0 = Baum-Spalte
     * @param valueProvider liefert Zellwerte fuer Spalte 1..n aus dem userObject
     * @param showRoot      wenn false, wird nur die Kinder-Ebene der Wurzel angezeigt
     *                      (typisch fuer synthetische "unsichtbare" Wurzeln)
     */
    @SuppressWarnings("rawtypes")
    public DefaultFTreeTableModel(FTreeNode<?> root, String[] columnNames,
                                   FTreeValueProvider valueProvider, boolean showRoot) {
        if (root == null) {
            throw new IllegalArgumentException("root darf nicht null sein");
        }
        this.root = root;
        this.columnNames = (columnNames == null) ? new String[0] : columnNames.clone();
        this.valueProvider = valueProvider;
        this.showRoot = showRoot;
        if (!showRoot) {
            root.setExpanded(true);
        }
        rebuildVisibleRows();
    }

    @SuppressWarnings("rawtypes")
    public DefaultFTreeTableModel(FTreeNode<?> root, String[] columnNames, FTreeValueProvider valueProvider) {
        this(root, columnNames, valueProvider, true);
    }

    // ---- Rebuild -----------------------------------------------------------

    private void rebuildVisibleRows() {
        visibleRows.clear();
        if (showRoot) {
            flatten(root);
        } else {
            for (FTreeNode<?> child : root.getChildren()) {
                flatten(child);
            }
        }
    }

    private void flatten(FTreeNode<?> node) {
        visibleRows.add(node);
        if (node.isExpanded()) {
            for (FTreeNode<?> child : node.getChildren()) {
                flatten(child);
            }
        }
    }

    // ---- Expand/Collapse ---------------------------------------------------

    /** Klappt den Knoten um und aktualisiert die sichtbaren Zeilen (fireTableDataChanged). */
    public void toggleNode(FTreeNode<?> node) {
        if (node == null || node.isLeaf()) {
            return;
        }
        node.toggle();
        rebuildVisibleRows();
        fireTableDataChanged();
    }

    public void setExpanded(FTreeNode<?> node, boolean expanded) {
        if (node == null || node.isLeaf() || node.isExpanded() == expanded) {
            return;
        }
        node.setExpanded(expanded);
        rebuildVisibleRows();
        fireTableDataChanged();
    }

    public void expandAll() {
        setExpandedRecursive(root, true);
        rebuildVisibleRows();
        fireTableDataChanged();
    }

    public void collapseAll() {
        setExpandedRecursive(root, false);
        rebuildVisibleRows();
        fireTableDataChanged();
    }

    private void setExpandedRecursive(FTreeNode<?> node, boolean expanded) {
        if (!node.isLeaf()) {
            node.setExpanded(expanded);
            for (FTreeNode<?> c : node.getChildren()) {
                setExpandedRecursive(c, expanded);
            }
        }
    }

    /** Muss nach externer Strukturaenderung (add/removeChild) aufgerufen werden. */
    public void structureChanged() {
        rebuildVisibleRows();
        fireTableDataChanged();
    }

    // ---- Zeilen-Zugriff ------------------------------------------------

    public FTreeNode<?> getNodeAt(int row) {
        if (row < 0 || row >= visibleRows.size()) {
            return null;
        }
        return visibleRows.get(row);
    }

    /** Zeilenindex eines Knotens in der aktuell sichtbaren Ansicht, oder -1. */
    public int indexOfNode(FTreeNode<?> node) {
        return visibleRows.indexOf(node);
    }

    public FTreeNode<?> getRoot() {
        return root;
    }

    // ---- TableModel ------------------------------------------------------

    @Override
    public int getRowCount() {
        return visibleRows.size();
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    @Override
    public String getColumnName(int column) {
        return (column >= 0 && column < columnNames.length) ? columnNames[column] : super.getColumnName(column);
    }

    @SuppressWarnings("unchecked")
    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        FTreeNode<?> node = getNodeAt(rowIndex);
        if (node == null || valueProvider == null) {
            return null;
        }
        // Auch Spalte 0 liefert den fachlichen Wert (z.B. den Namen) — den
        // FTreeNode selbst holt sich der FTreeTableCellRenderer separat
        // ueber getNodeAt(row), fuer Tiefe/Expand-/Leaf-Zustand.
        return valueProvider.getValue(node.getUserObject(), columnIndex);
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }
}
