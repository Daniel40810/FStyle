package com.dan.fdatachessboard;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Rasterbasierte Standardimplementierung von {@link FDataChessboardModel}: eine feste
 * Zeilen-/Spaltenmatrix aus {@link FChessboardCell}-Objekten, deren Einträge auch
 * {@code null} (leeres Feld) sein dürfen.
 *
 * <p>Min/Max werden lazy aus den belegten Feldern berechnet und bei jeder Änderung
 * invalidiert; sie können über {@link #setValueRange(double, double)} auch fest vorgegeben
 * werden, damit mehrere Bretter dieselbe Skala teilen.</p>
 *
 * @author com.dan
 */
public class DefaultFDataChessboardModel implements FDataChessboardModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private FChessboardCell[][] cells;
    private String[] rowLabels;
    private String[] columnLabels;
    private String valueUnit;

    private boolean rangeFixed;
    private double fixedMin;
    private double fixedMax;

    private boolean rangeValid;
    private double cachedMin;
    private double cachedMax;

    /** Leeres 8x8-Brett — der no-arg Konstruktor, den der GUI-Builder braucht. */
    public DefaultFDataChessboardModel() {
        this(8, 8);
    }

    public DefaultFDataChessboardModel(int rowCount, int columnCount) {
        setSize(rowCount, columnCount);
    }

    /**
     * Bequemer Konstruktor aus einer Wertematrix. {@code Double.NaN} lässt ein Feld leer.
     *
     * @param matrix {@code matrix[row][column]}, nicht {@code null}
     */
    public DefaultFDataChessboardModel(double[][] matrix) {
        setMatrix(matrix, null);
    }

    /**
     * Bequemer Konstruktor aus Wertematrix und Materialmatrix (dritte Dimension).
     *
     * @param matrix {@code matrix[row][column]}; {@code Double.NaN} lässt ein Feld leer
     * @param materials gleich dimensioniert wie {@code matrix} oder {@code null}
     */
    public DefaultFDataChessboardModel(double[][] matrix, FPieceMaterial[][] materials) {
        setMatrix(matrix, materials);
    }

    /** Verwirft alle Daten und legt ein leeres Raster der gewünschten Größe an. */
    public final void setSize(int rowCount, int columnCount) {
        int r = Math.max(0, rowCount);
        int c = Math.max(0, columnCount);
        this.cells = new FChessboardCell[r][c];
        this.rowLabels = new String[r];
        this.columnLabels = new String[c];
        invalidateAndFire();
    }

    /**
     * Übernimmt eine komplette Wertematrix. Bestehende Materialien und Formen gehen dabei
     * verloren — für die dritte Dimension anschließend {@link #setMaterial(int, int, FPieceMaterial)}
     * nutzen oder {@link #setMatrix(double[][], FPieceMaterial[][])} verwenden.
     *
     * @param matrix {@code matrix[row][column]}; {@code Double.NaN} = leeres Feld
     */
    public final void setMatrix(double[][] matrix) {
        setMatrix(matrix, null);
    }

    /**
     * Wie {@link #setMatrix(double[][])}, setzt zusätzlich die Materialdimension.
     *
     * @param materials gleich dimensioniert wie {@code matrix} oder {@code null}
     */
    public final void setMatrix(double[][] matrix, FPieceMaterial[][] materials) {
        if (matrix == null) {
            setSize(0, 0);
            return;
        }
        int r = matrix.length;
        int c = 0;
        for (int i = 0; i < r; i++) {
            if (matrix[i] != null && matrix[i].length > c) {
                c = matrix[i].length;
            }
        }
        this.cells = new FChessboardCell[r][c];
        this.rowLabels = new String[r];
        this.columnLabels = new String[c];
        for (int i = 0; i < r; i++) {
            if (matrix[i] == null) {
                continue;
            }
            for (int j = 0; j < matrix[i].length; j++) {
                double v = matrix[i][j];
                if (Double.isNaN(v)) {
                    continue;
                }
                FPieceMaterial m = FPieceMaterial.MATTE;
                if (materials != null && i < materials.length
                        && materials[i] != null && j < materials[i].length
                        && materials[i][j] != null) {
                    m = materials[i][j];
                }
                cells[i][j] = new FChessboardCell(i, j, v, m);
            }
        }
        invalidateAndFire();
    }

    /** Setzt (oder überschreibt) den Wert eines Feldes und behält Material/Form bei. */
    public void setValue(int row, int column, double value) {
        checkBounds(row, column);
        FChessboardCell cell = cells[row][column];
        if (cell == null) {
            cell = new FChessboardCell(row, column, value);
            cells[row][column] = cell;
        } else {
            cell.setValue(value);
        }
        invalidateAndFire();
    }

    /** Setzt die dritte Dimension eines Feldes. Leere Felder bleiben leer. */
    public void setMaterial(int row, int column, FPieceMaterial material) {
        checkBounds(row, column);
        FChessboardCell cell = cells[row][column];
        if (cell != null) {
            cell.setMaterial(material);
            invalidateAndFire();
        }
    }

    /** Setzt die Formkodierung eines Feldes ({@code null} = Standardform der Komponente). */
    public void setShape(int row, int column, FPieceShape shape) {
        checkBounds(row, column);
        FChessboardCell cell = cells[row][column];
        if (cell != null) {
            cell.setShape(shape);
            invalidateAndFire();
        }
    }

    /** Ersetzt den kompletten Datenpunkt; {@code null} leert das Feld. */
    public void setCell(int row, int column, FChessboardCell cell) {
        checkBounds(row, column);
        if (cell != null) {
            cell.setRow(row);
            cell.setColumn(column);
        }
        cells[row][column] = cell;
        invalidateAndFire();
    }

    /** Entfernt alle Figuren, behält aber Größe und Beschriftungen. */
    public void clear() {
        for (int i = 0; i < cells.length; i++) {
            for (int j = 0; j < cells[i].length; j++) {
                cells[i][j] = null;
            }
        }
        invalidateAndFire();
    }

    public void setRowLabels(String[] labels) {
        for (int i = 0; i < rowLabels.length; i++) {
            rowLabels[i] = labels != null && i < labels.length ? labels[i] : null;
        }
        pcs.firePropertyChange(PROP_DATA, null, rowLabels);
    }

    public void setColumnLabels(String[] labels) {
        for (int i = 0; i < columnLabels.length; i++) {
            columnLabels[i] = labels != null && i < labels.length ? labels[i] : null;
        }
        pcs.firePropertyChange(PROP_DATA, null, columnLabels);
    }

    public void setRowLabel(int row, String label) {
        if (row >= 0 && row < rowLabels.length) {
            rowLabels[row] = label;
            pcs.firePropertyChange(PROP_DATA, null, label);
        }
    }

    public void setColumnLabel(int column, String label) {
        if (column >= 0 && column < columnLabels.length) {
            columnLabels[column] = label;
            pcs.firePropertyChange(PROP_DATA, null, label);
        }
    }

    public void setValueUnit(String valueUnit) {
        this.valueUnit = valueUnit;
        pcs.firePropertyChange(PROP_DATA, null, valueUnit);
    }

    /**
     * Fixiert die Skala. Nützlich, wenn mehrere Bretter vergleichbar bleiben sollen oder
     * eine Korrelationsmatrix immer auf {@code -1..+1} laufen soll.
     */
    public void setValueRange(double min, double max) {
        this.rangeFixed = true;
        this.fixedMin = Math.min(min, max);
        this.fixedMax = Math.max(min, max);
        pcs.firePropertyChange(PROP_DATA, null, Double.valueOf(fixedMax));
    }

    /** Hebt eine per {@link #setValueRange(double, double)} fixierte Skala wieder auf. */
    public void clearValueRange() {
        this.rangeFixed = false;
        invalidateAndFire();
    }

    @Override
    public int getRowCount() {
        return cells.length;
    }

    @Override
    public int getColumnCount() {
        return cells.length == 0 ? 0 : cells[0].length;
    }

    @Override
    public String getRowLabel(int row) {
        return row >= 0 && row < rowLabels.length ? rowLabels[row] : null;
    }

    @Override
    public String getColumnLabel(int column) {
        return column >= 0 && column < columnLabels.length ? columnLabels[column] : null;
    }

    @Override
    public FChessboardCell getCell(int row, int column) {
        checkBounds(row, column);
        return cells[row][column];
    }

    @Override
    public double getMinValue() {
        if (rangeFixed) {
            return fixedMin;
        }
        recomputeRangeIfNeeded();
        return cachedMin;
    }

    @Override
    public double getMaxValue() {
        if (rangeFixed) {
            return fixedMax;
        }
        recomputeRangeIfNeeded();
        return cachedMax;
    }

    @Override
    public String getValueUnit() {
        return valueUnit;
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    private void recomputeRangeIfNeeded() {
        if (rangeValid) {
            return;
        }
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < cells.length; i++) {
            for (int j = 0; j < cells[i].length; j++) {
                FChessboardCell cell = cells[i][j];
                if (cell == null) {
                    continue;
                }
                double v = cell.getValue();
                if (v < min) {
                    min = v;
                }
                if (v > max) {
                    max = v;
                }
            }
        }
        if (min > max) { // kein einziges belegtes Feld
            min = 0d;
            max = 1d;
        }
        cachedMin = min;
        cachedMax = max;
        rangeValid = true;
    }

    private void invalidateAndFire() {
        rangeValid = false;
        pcs.firePropertyChange(PROP_DATA, null, cells);
    }

    private void checkBounds(int row, int column) {
        if (row < 0 || row >= getRowCount() || column < 0 || column >= getColumnCount()) {
            throw new IndexOutOfBoundsException("Feld " + row + "/" + column
                    + " außerhalb von " + getRowCount() + "x" + getColumnCount());
        }
    }
}
