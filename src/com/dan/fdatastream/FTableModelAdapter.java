package com.dan.fdatastream;

import java.util.ArrayList;
import java.util.List;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.TableModel;

/**
 * Hängt ein bestehendes {@link TableModel} 1:1 an {@link FDataStream}.
 *
 * <p>Damit lässt sich jede vorhandene {@code JTable} ohne Umbau der Datenschicht
 * auf die Kapsel-Darstellung umstellen:</p>
 *
 * <pre>
 * FDataStream stream = new FDataStream();
 * stream.setTableModel(meineJTable.getModel());   // Convenience, nutzt intern diesen Adapter
 * </pre>
 *
 * <p>Der Adapter übersetzt {@link TableModelEvent}s: Ein Event, das genau eine
 * Zelle betrifft, wird zu {@code valueChanged} (Puls + Wert-Animation), alles
 * andere zu {@code rowsChanged} (Re-Layout mit Spring-Sort).</p>
 *
 * <p><b>Achtung Speicher:</b> Der Adapter registriert sich am {@code TableModel}.
 * Wird er nicht mehr gebraucht, {@link #dispose()} rufen (macht
 * {@link FDataStream} beim Modellwechsel automatisch, wenn er den Adapter
 * selbst erzeugt hat).</p>
 *
 * @author com.dan
 */
public class FTableModelAdapter implements FDataStreamModel {

    private final TableModel table;
    private int idColumn = -1;

    private final List<FDataStreamModelListener> listeners =
            new ArrayList<FDataStreamModelListener>();

    private final TableModelListener bridge = new TableModelListener() {
        @Override public void tableChanged(TableModelEvent e) {
            if (e != null
                    && e.getType() == TableModelEvent.UPDATE
                    && e.getFirstRow() >= 0
                    && e.getFirstRow() == e.getLastRow()
                    && e.getColumn() != TableModelEvent.ALL_COLUMNS) {
                fireValueChanged(e.getFirstRow(), e.getColumn());
            } else {
                fireRowsChanged();
            }
        }
    };

    /** Wrappt {@code table} und beginnt sofort zu lauschen. */
    public FTableModelAdapter(TableModel table) {
        if (table == null) throw new IllegalArgumentException("table == null");
        this.table = table;
        this.table.addTableModelListener(bridge);
    }

    /** Das gewrappte Original-Model. */
    public TableModel getTableModel() { return table; }

    /** Meldet den Adapter vom {@code TableModel} ab. */
    public void dispose() {
        table.removeTableModelListener(bridge);
        listeners.clear();
    }

    /** Spalte, deren Wert als stabile Row-Id dient (-1 = Zeilenindex). */
    public int getIdColumn() { return idColumn; }

    public void setIdColumn(int idColumn) { this.idColumn = idColumn; }

    // --------------------------------------------------- FDataStreamModel

    @Override public int getRowCount()    { return table.getRowCount(); }
    @Override public int getColumnCount() { return table.getColumnCount(); }

    @Override public String getColumnName(int column) {
        return (column >= 0 && column < table.getColumnCount())
                ? table.getColumnName(column) : "";
    }

    @Override public Object getValueAt(int row, int column) {
        if (row < 0 || row >= table.getRowCount())       return null;
        if (column < 0 || column >= table.getColumnCount()) return null;
        return table.getValueAt(row, column);
    }

    @Override public Object getRowId(int row) {
        if (idColumn >= 0) {
            Object v = getValueAt(row, idColumn);
            if (v != null) return v;
        }
        return Integer.valueOf(row);
    }

    @Override public void addModelListener(FDataStreamModelListener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    @Override public void removeModelListener(FDataStreamModelListener l) {
        listeners.remove(l);
    }

    // -------------------------------------------------------- Lane-Ableitung

    /**
     * Leitet aus den Spaltenklassen des {@code TableModel} passende
     * {@link FLane}s ab — Zahlen werden zu Liquid-Säulen, {@code Boolean} und
     * {@code Enum} zu Badges, {@code double[]}/{@code List} zu Sparklines,
     * alles andere zu Text.
     */
    public FLane[] createLanes() {
        int n = table.getColumnCount();
        FLane[] lanes = new FLane[n];
        for (int c = 0; c < n; c++) {
            lanes[c] = new FLane(table.getColumnName(c), c, guessType(c));
            if (lanes[c].getType() == FLaneType.LIQUID_BAR) {
                double[] mm = minMax(c);
                lanes[c].setMinValue(mm[0]);
                lanes[c].setMaxValue(mm[1]);
            }
            if (c == 0) lanes[c].setWeight(1.4f);
        }
        return lanes;
    }

    private FLaneType guessType(int column) {
        Class<?> cls = null;
        try {
            cls = table.getColumnClass(column);
        } catch (RuntimeException ignore) {
            // manche Models werfen hier — dann per Stichprobe raten
        }
        if (cls == null) cls = sampleClass(column);
        if (cls == null) return FLaneType.TEXT;

        if (Number.class.isAssignableFrom(cls))  return FLaneType.LIQUID_BAR;
        if (Boolean.class.isAssignableFrom(cls)) return FLaneType.BADGE;
        if (Enum.class.isAssignableFrom(cls))    return FLaneType.BADGE;
        if (double[].class.equals(cls)
                || float[].class.equals(cls)
                || int[].class.equals(cls))      return FLaneType.SPARKLINE;
        if (java.util.List.class.isAssignableFrom(cls)) return FLaneType.SPARKLINE;
        if (com.dan.ficons.FIcon.class.isAssignableFrom(cls)) return FLaneType.ICON;
        return FLaneType.TEXT;
    }

    private Class<?> sampleClass(int column) {
        int rows = Math.min(table.getRowCount(), 8);
        for (int r = 0; r < rows; r++) {
            Object v = getValueAt(r, column);
            if (v != null) return v.getClass();
        }
        return null;
    }

    private double[] minMax(int column) {
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        int rows = table.getRowCount();
        for (int r = 0; r < rows; r++) {
            Object v = getValueAt(r, column);
            if (v instanceof Number) {
                double d = ((Number) v).doubleValue();
                if (d < min) min = d;
                if (d > max) max = d;
            }
        }
        if (min > max) return new double[] { 0d, 100d };
        if (min > 0d)  min = 0d;
        if (max == min) max = min + 1d;
        return new double[] { min, max };
    }

    // ------------------------------------------------------------- intern

    private void fireRowsChanged() {
        for (FDataStreamModelListener l : new ArrayList<FDataStreamModelListener>(listeners)) {
            l.rowsChanged(this);
        }
    }

    private void fireValueChanged(int row, int column) {
        for (FDataStreamModelListener l : new ArrayList<FDataStreamModelListener>(listeners)) {
            l.valueChanged(this, row, column);
        }
    }
}
