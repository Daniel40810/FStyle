package com.dan.fhistogram;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Standard-Implementierung von {@link FHistogramModel}.
 *
 * <pre>{@code
 * // fertige Klassen
 * DefaultFHistogramModel m = new DefaultFHistogramModel();
 * m.setBins(0, 10, new double[] {3, 12, 25, 9, 2});   // 0–10, 10–20, …
 *
 * // oder aus Rohwerten, mit Mittelwert und Median als Marken
 * DefaultFHistogramModel m2 = DefaultFHistogramModel.ofValues(values, 0, true);
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFHistogramModel implements FHistogramModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private double[] edges = {0, 1};
    private double[] counts = new double[0];
    private String valueTitle = "";
    private final List<String> markerLabels = new ArrayList<String>();
    private final List<Double> markerValues = new ArrayList<Double>();

    public DefaultFHistogramModel() { }

    /** Beispieldatensatz für Demos, GUI-Builder-Vorschau und Smoke-Tests. */
    public static DefaultFHistogramModel sample() {
        java.util.Random rnd = new java.util.Random(11);
        double[] v = new double[600];
        for (int i = 0; i < v.length; i++) {
            v[i] = 18 + rnd.nextGaussian() * 3.2 + (i % 5 == 0 ? 6 : 0);
        }
        DefaultFHistogramModel m = ofValues(v, 0, true);
        m.setValueTitle("Wassertemperatur °C");
        return m;
    }

    /**
     * Die Zahl der Klassen, die zu einer Zahl von Werten passt (Regel von
     * Sturges, zwischen 5 und 40).
     */
    public static int suggestBinCount(int values) {
        if (values <= 1) {
            return 5;
        }
        return Math.max(5, Math.min(40, (int) Math.ceil(Math.log(values) / Math.log(2)) + 1));
    }

    /**
     * Teilt Rohwerte in gleich breite Klassen zwischen ihrem kleinsten und
     * größten Wert. {@code NaN} und unendliche Werte bleiben außen vor.
     *
     * @param bins    Zahl der Klassen; 0 oder weniger: nach {@link #suggestBinCount(int)}
     * @param markers {@code true}: Mittelwert und Median als Marken eintragen
     */
    public static DefaultFHistogramModel ofValues(double[] values, int bins, boolean markers) {
        double[] v = new double[values == null ? 0 : values.length];
        int n = 0;
        for (int i = 0; i < v.length; i++) {
            if (!Double.isNaN(values[i]) && !Double.isInfinite(values[i])) {
                v[n++] = values[i];
            }
        }
        v = Arrays.copyOf(v, n);
        Arrays.sort(v);
        DefaultFHistogramModel m = new DefaultFHistogramModel();
        if (n == 0) {
            return m;
        }
        int k = bins > 0 ? bins : suggestBinCount(n);
        double lo = v[0];
        double hi = v[n - 1];
        if (hi <= lo) {
            hi = lo + 1;
            k = 1;
        }
        double step = (hi - lo) / k;
        double[] c = new double[k];
        double sum = 0;
        for (int i = 0; i < n; i++) {
            c[Math.max(0, Math.min(k - 1, (int) ((v[i] - lo) / step)))]++;
            sum += v[i];
        }
        m.setBins(lo, step, c);
        if (markers) {
            m.addMarker("Mittelwert", sum / n);
            m.addMarker("Median", n % 2 == 1 ? v[n / 2] : (v[n / 2 - 1] + v[n / 2]) / 2);
        }
        return m;
    }

    /** Gleich breite Klassen: Die erste beginnt bei {@code lower}, jede ist {@code step} breit. */
    public void setBins(double lower, double step, double[] binCounts) {
        int n = binCounts == null ? 0 : binCounts.length;
        double[] e = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            e[i] = lower + i * step;
        }
        setBins(e, binCounts);
    }

    /**
     * Klassen beliebiger Breite.
     *
     * @param binEdges  die Grenzen, aufsteigend; eine mehr als Klassen
     * @param binCounts die Zahl der Werte je Klasse
     */
    public void setBins(double[] binEdges, double[] binCounts) {
        int n = binCounts == null ? 0 : binCounts.length;
        if (n > 0 && (binEdges == null || binEdges.length != n + 1)) {
            throw new IllegalArgumentException("Zu " + n + " Klassen gehören " + (n + 1) + " Grenzen");
        }
        edges = n == 0 ? new double[] {0, 1} : binEdges.clone();
        counts = n == 0 ? new double[0] : binCounts.clone();
        fireDataChanged();
    }

    public void setValueTitle(String title) {
        valueTitle = title == null ? "" : title;
        fireDataChanged();
    }

    /** Trägt eine Marke auf der Werteachse ein, etwa den Mittelwert. */
    public void addMarker(String label, double value) {
        markerLabels.add(label == null ? "" : label);
        markerValues.add(Double.valueOf(value));
        fireDataChanged();
    }

    public void clearMarkers() {
        markerLabels.clear();
        markerValues.clear();
        fireDataChanged();
    }

    /** Summe über alle Klassen. */
    public double getTotal() {
        double t = 0;
        for (double c : counts) {
            t += c;
        }
        return t;
    }

    public void fireDataChanged() {
        pcs.firePropertyChange(PROP_DATA, null, this);
    }

    @Override
    public int getBinCount() { return counts.length; }

    @Override
    public double getLowerBound(int bin) { return edges[bin]; }

    @Override
    public double getUpperBound(int bin) { return edges[bin + 1]; }

    @Override
    public double getCount(int bin) { return counts[bin]; }

    @Override
    public String getValueTitle() { return valueTitle; }

    @Override
    public int getMarkerCount() { return markerLabels.size(); }

    @Override
    public String getMarkerLabel(int marker) { return markerLabels.get(marker); }

    @Override
    public double getMarkerValue(int marker) { return markerValues.get(marker).doubleValue(); }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
