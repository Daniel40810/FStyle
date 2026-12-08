package com.dan.fdatastream;

import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;

/**
 * Mutable Standard-Implementierung von {@link FDataStreamModel}.
 *
 * <p>Hält die Daten als Liste von {@code Object[]}-Zeilen. Alle Mutatoren
 * benachrichtigen die Listener auf dem EDT (asynchron per
 * {@link SwingUtilities#invokeLater}, falls von einem Worker-Thread gerufen),
 * damit auch {@code SwingWorker}-Ergebnisse gefahrlos eingespielt werden können.</p>
 *
 * @author com.dan
 */
public class DefaultFDataStreamModel implements FDataStreamModel {

    private final List<Object[]> rows = new ArrayList<Object[]>();
    private final List<Object>   ids  = new ArrayList<Object>();
    private String[] columnNames = new String[0];
    private int idColumn = -1;

    private final List<FDataStreamModelListener> listeners =
            new ArrayList<FDataStreamModelListener>();

    /** Leeres Model (Palette-tauglicher no-arg Konstruktor). */
    public DefaultFDataStreamModel() { }

    /** Model mit Spaltennamen. */
    public DefaultFDataStreamModel(String... columnNames) {
        setColumnNames(columnNames);
    }

    // ------------------------------------------------------------ Struktur

    /** Setzt die Spaltennamen und leert die Daten nicht. */
    public final void setColumnNames(String... names) {
        this.columnNames = (names == null) ? new String[0] : names.clone();
        fireRowsChanged();
    }

    public String[] getColumnNames() { return columnNames.clone(); }

    /**
     * Spalte, deren Wert als stabile Row-Id dient (-1 = Zeilenindex).
     * Empfohlen: eine fachliche ID-Spalte, damit Sortier-Animationen die
     * Kapseln wirklich verschieben statt nur ihren Inhalt zu tauschen.
     */
    public int getIdColumn() { return idColumn; }

    public void setIdColumn(int idColumn) { this.idColumn = idColumn; }

    // ---------------------------------------------------------------- CRUD

    /** Hängt eine Zeile an. */
    public void addRow(Object... values) {
        insertRow(rows.size(), values);
    }

    /** Fügt eine Zeile an Position {@code index} ein. */
    public void insertRow(int index, Object... values) {
        Object[] copy = new Object[Math.max(columnNames.length, values == null ? 0 : values.length)];
        if (values != null) {
            System.arraycopy(values, 0, copy, 0, values.length);
        }
        rows.add(index, copy);
        ids.add(index, nextId());
        fireRowsChanged();
    }

    /** Entfernt eine Zeile. */
    public void removeRow(int index) {
        if (index < 0 || index >= rows.size()) return;
        rows.remove(index);
        ids.remove(index);
        fireRowsChanged();
    }

    /** Entfernt alle Zeilen. */
    public void clear() {
        rows.clear();
        ids.clear();
        fireRowsChanged();
    }

    /** Setzt einen Einzelwert — löst Puls + Wert-Animation aus, kein Re-Layout. */
    public void setValueAt(Object value, int row, int column) {
        if (row < 0 || row >= rows.size()) return;
        Object[] r = rows.get(row);
        if (column < 0) return;
        if (column >= r.length) {
            Object[] grown = new Object[column + 1];
            System.arraycopy(r, 0, grown, 0, r.length);
            rows.set(row, grown);
            r = grown;
        }
        r[column] = value;
        fireValueChanged(row, column);
    }

    // --------------------------------------------------- FDataStreamModel

    @Override
    public int getRowCount() { return rows.size(); }

    @Override
    public int getColumnCount() { return columnNames.length; }

    @Override
    public String getColumnName(int column) {
        return (column >= 0 && column < columnNames.length) ? columnNames[column] : "";
    }

    @Override
    public Object getValueAt(int row, int column) {
        if (row < 0 || row >= rows.size()) return null;
        Object[] r = rows.get(row);
        return (column >= 0 && column < r.length) ? r[column] : null;
    }

    @Override
    public Object getRowId(int row) {
        if (row < 0 || row >= rows.size()) return Integer.valueOf(row);
        if (idColumn >= 0) {
            Object v = getValueAt(row, idColumn);
            if (v != null) return v;
        }
        return ids.get(row);
    }

    @Override
    public void addModelListener(FDataStreamModelListener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    @Override
    public void removeModelListener(FDataStreamModelListener l) {
        listeners.remove(l);
    }

    // ------------------------------------------------------------ intern

    private long idSeq = 0L;

    private Object nextId() {
        idSeq++;
        return "row#" + idSeq;
    }

    /** Meldet ein vollständiges Re-Layout. */
    protected void fireRowsChanged() {
        onEdt(new Runnable() {
            @Override public void run() {
                for (FDataStreamModelListener l : new ArrayList<FDataStreamModelListener>(listeners)) {
                    l.rowsChanged(DefaultFDataStreamModel.this);
                }
            }
        });
    }

    /** Meldet eine Einzelwert-Änderung. */
    protected void fireValueChanged(final int row, final int column) {
        onEdt(new Runnable() {
            @Override public void run() {
                for (FDataStreamModelListener l : new ArrayList<FDataStreamModelListener>(listeners)) {
                    l.valueChanged(DefaultFDataStreamModel.this, row, column);
                }
            }
        });
    }

    private static void onEdt(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            SwingUtilities.invokeLater(r);
        }
    }
}
