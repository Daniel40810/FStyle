package com.dan.fscatterchart;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Standard-Implementierung von {@link FScatterChartModel}.
 *
 * <pre>{@code
 * DefaultFScatterChartModel m = new DefaultFScatterChartModel();
 * m.setXTitle("Länge");
 * m.setYTitle("Fahrzeit");
 * int a = m.addSeries("Autobahn");
 * m.addPoint(a, 12.5, 7.0, "A1 Abschnitt 4");
 * chart.setModel(m);
 * }</pre>
 *
 * <p>Wer viele Punkte auf einmal lädt, schaltet mit {@link #setAdjusting(boolean)}
 * die Meldungen ab und ruft am Ende {@link #fireDataChanged()}.</p>
 *
 * @author com.dan
 */
public class DefaultFScatterChartModel implements FScatterChartModel {

    /** Eine Reihe: Felder, die mit den Punkten wachsen. */
    private static final class Series {
        String name;
        Color color;
        double[] x = new double[16];
        double[] y = new double[16];
        String[] label = new String[16];
        int size;
    }

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<Series> series = new ArrayList<Series>();
    private String xTitle = "";
    private String yTitle = "";
    private boolean adjusting;

    public DefaultFScatterChartModel() { }

    /** Beispieldatensatz für Demos, GUI-Builder-Vorschau und Smoke-Tests. */
    public static DefaultFScatterChartModel sample() {
        DefaultFScatterChartModel m = new DefaultFScatterChartModel();
        m.setXTitle("Wassertemperatur °C");
        m.setYTitle("Badegäste");
        m.setAdjusting(true);
        int a = m.addSeries("Niendorf");
        int b = m.addSeries("Scharbeutz");
        java.util.Random rnd = new java.util.Random(7);
        for (int i = 0; i < 48; i++) {
            double t = 12 + i * 0.25;
            m.addPoint(a, t, 40 + t * 9 + rnd.nextGaussian() * 22, "Tag " + (i + 1));
            m.addPoint(b, t + 0.1, 90 + t * 14 + rnd.nextGaussian() * 30, "Tag " + (i + 1));
        }
        m.setAdjusting(false);
        return m;
    }

    /** @return Index der neuen Reihe */
    public int addSeries(String name) {
        return addSeries(name, null);
    }

    /** @param color Farbe der Reihe; {@code null}: aus dem Thema */
    public int addSeries(String name, Color color) {
        Series s = new Series();
        s.name = name == null ? "" : name;
        s.color = color;
        series.add(s);
        fire();
        return series.size() - 1;
    }

    public void addPoint(int seriesIndex, double x, double y) {
        addPoint(seriesIndex, x, y, null);
    }

    public void addPoint(int seriesIndex, double x, double y, String label) {
        Series s = series.get(seriesIndex);
        if (s.size == s.x.length) {
            int n = s.size * 2;
            s.x = Arrays.copyOf(s.x, n);
            s.y = Arrays.copyOf(s.y, n);
            s.label = Arrays.copyOf(s.label, n);
        }
        s.x[s.size] = x;
        s.y[s.size] = y;
        s.label[s.size] = label;
        s.size++;
        fire();
    }

    public void setSeriesColor(int seriesIndex, Color color) {
        series.get(seriesIndex).color = color;
        fire();
    }

    public void clear() {
        series.clear();
        fire();
    }

    public void setXTitle(String title) {
        xTitle = title == null ? "" : title;
        fire();
    }

    public void setYTitle(String title) {
        yTitle = title == null ? "" : title;
        fire();
    }

    /** {@code true}: Änderungen sammeln, ohne sie zu melden; {@code false} meldet einmal. */
    public void setAdjusting(boolean adjusting) {
        boolean was = this.adjusting;
        this.adjusting = adjusting;
        if (was && !adjusting) {
            fireDataChanged();
        }
    }

    /** Meldet eine Datenänderung, etwa nach dem Laden vieler Punkte. */
    public void fireDataChanged() {
        pcs.firePropertyChange(PROP_DATA, null, this);
    }

    private void fire() {
        if (!adjusting) {
            fireDataChanged();
        }
    }

    @Override
    public int getSeriesCount() { return series.size(); }

    @Override
    public String getSeriesName(int s) { return series.get(s).name; }

    @Override
    public Color getSeriesColor(int s) { return series.get(s).color; }

    @Override
    public int getPointCount(int s) { return series.get(s).size; }

    @Override
    public double getX(int s, int index) { return series.get(s).x[index]; }

    @Override
    public double getY(int s, int index) { return series.get(s).y[index]; }

    @Override
    public String getLabel(int s, int index) { return series.get(s).label[index]; }

    @Override
    public String getXTitle() { return xTitle; }

    @Override
    public String getYTitle() { return yTitle; }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
