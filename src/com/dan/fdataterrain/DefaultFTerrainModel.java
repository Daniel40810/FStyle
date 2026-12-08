package com.dan.fdataterrain;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Random;

/**
 * Mutable Standard-Implementierung von {@link FTerrainModel} auf Basis eines
 * {@code double[rows][cols]}-Arrays.
 *
 * <p>Die Wertegrenzen werden standardmäßig automatisch aus den Daten bestimmt
 * ({@link #setAutoRange(boolean) autoRange} = {@code true}). Mit
 * {@link #setValueRange(double, double)} lassen sie sich fixieren — sinnvoll z. B. für
 * Korrelationsmatrizen, die immer auf {@code -1 .. 1} skaliert werden sollen.</p>
 */
public class DefaultFTerrainModel implements FTerrainModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private double[][] values = new double[0][0];
    private String[] rowLabels = new String[0];
    private String[] columnLabels = new String[0];

    private boolean autoRange = true;
    private double valueMin = 0.0;
    private double valueMax = 1.0;

    public DefaultFTerrainModel() {
    }

    public DefaultFTerrainModel(double[][] values) {
        setValues(values);
    }

    // ---- Daten -------------------------------------------------------

    /**
     * Setzt die komplette Matrix. Das Array wird defensiv kopiert; kürzere Zeilen werden
     * mit {@link Double#NaN} aufgefüllt.
     */
    public void setValues(double[][] values) {
        if (values == null) {
            this.values = new double[0][0];
        } else {
            int rows = values.length;
            int cols = 0;
            for (int r = 0; r < rows; r++) {
                if (values[r] != null && values[r].length > cols) {
                    cols = values[r].length;
                }
            }
            double[][] copy = new double[rows][cols];
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    copy[r][c] = (values[r] != null && c < values[r].length)
                            ? values[r][c] : Double.NaN;
                }
            }
            this.values = copy;
        }
        recomputeRange();
        pcs.firePropertyChange("values", null, this.values);
    }

    /** Einzelwert setzen; erweitert die Matrix nicht. */
    public void setValueAt(int row, int col, double value) {
        if (row < 0 || row >= getRowCount() || col < 0 || col >= getColumnCount()) {
            return;
        }
        double old = values[row][col];
        values[row][col] = value;
        recomputeRange();
        pcs.firePropertyChange("value", Double.valueOf(old), Double.valueOf(value));
    }

    public void setRowLabels(String[] labels) {
        this.rowLabels = (labels == null) ? new String[0] : labels.clone();
        pcs.firePropertyChange("rowLabels", null, this.rowLabels);
    }

    public void setColumnLabels(String[] labels) {
        this.columnLabels = (labels == null) ? new String[0] : labels.clone();
        pcs.firePropertyChange("columnLabels", null, this.columnLabels);
    }

    // ---- Wertebereich ------------------------------------------------

    public boolean isAutoRange() {
        return autoRange;
    }

    public void setAutoRange(boolean autoRange) {
        this.autoRange = autoRange;
        recomputeRange();
        pcs.firePropertyChange("autoRange", !autoRange, autoRange);
    }

    /** Fixiert den Wertebereich und schaltet {@code autoRange} ab. */
    public void setValueRange(double min, double max) {
        this.autoRange = false;
        this.valueMin = min;
        this.valueMax = (max > min) ? max : min + 1e-9;
        pcs.firePropertyChange("valueRange", null, Double.valueOf(max));
    }

    private void recomputeRange() {
        if (!autoRange) {
            return;
        }
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (int r = 0; r < values.length; r++) {
            for (int c = 0; c < values[r].length; c++) {
                double v = values[r][c];
                if (Double.isNaN(v) || Double.isInfinite(v)) {
                    continue;
                }
                if (v < min) {
                    min = v;
                }
                if (v > max) {
                    max = v;
                }
            }
        }
        if (min > max) {
            min = 0.0;
            max = 1.0;
        }
        if (max - min < 1e-12) {
            max = min + 1e-9;
        }
        this.valueMin = min;
        this.valueMax = max;
    }

    // ---- FTerrainModel -----------------------------------------------

    @Override
    public int getRowCount() {
        return values.length;
    }

    @Override
    public int getColumnCount() {
        return (values.length == 0) ? 0 : values[0].length;
    }

    @Override
    public double getValueAt(int row, int col) {
        if (row < 0 || row >= getRowCount() || col < 0 || col >= getColumnCount()) {
            return Double.NaN;
        }
        return values[row][col];
    }

    @Override
    public String getRowLabel(int row) {
        if (row >= 0 && row < rowLabels.length) {
            return rowLabels[row];
        }
        return null;
    }

    @Override
    public String getColumnLabel(int col) {
        if (col >= 0 && col < columnLabels.length) {
            return columnLabels[col];
        }
        return null;
    }

    @Override
    public double getValueMin() {
        return valueMin;
    }

    @Override
    public double getValueMax() {
        return valueMax;
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    // ---- Fabriken für Demo/Palette-Vorschau ---------------------------

    /**
     * Erzeugt eine glatte, hügelige Beispiel-Landschaft (Summe aus Sinus-Wellen und
     * gedämpftem Rauschen). Wird von der Komponente als Platzhalter genutzt, damit im
     * NetBeans-GUI-Builder sofort etwas Sinnvolles zu sehen ist.
     */
    public static DefaultFTerrainModel sampleLandscape(int rows, int cols, long seed) {
        double[][] v = new double[rows][cols];
        Random rnd = new Random(seed);
        double[][] noise = new double[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                noise[r][c] = rnd.nextDouble() - 0.5;
            }
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double x = (cols <= 1) ? 0 : (double) c / (cols - 1);
                double y = (rows <= 1) ? 0 : (double) r / (rows - 1);
                double h = 0.55 * Math.sin(x * Math.PI * 1.7) * Math.cos(y * Math.PI * 1.3)
                        + 0.28 * Math.sin((x + y) * Math.PI * 3.1)
                        + 0.14 * Math.cos((x - y) * Math.PI * 5.3);
                // 3x3-geglättetes Rauschen: Struktur ohne Nadelspitzen
                double n = 0;
                int cnt = 0;
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        int rr = r + dr;
                        int cc = c + dc;
                        if (rr >= 0 && rr < rows && cc >= 0 && cc < cols) {
                            n += noise[rr][cc];
                            cnt++;
                        }
                    }
                }
                h += 0.18 * (n / Math.max(1, cnt));
                v[r][c] = h;
            }
        }
        DefaultFTerrainModel m = new DefaultFTerrainModel(v);
        String[] rl = new String[rows];
        for (int r = 0; r < rows; r++) {
            rl[r] = "R" + (r + 1);
        }
        String[] cl = new String[cols];
        for (int c = 0; c < cols; c++) {
            cl[c] = "C" + (c + 1);
        }
        m.setRowLabels(rl);
        m.setColumnLabels(cl);
        return m;
    }
}
