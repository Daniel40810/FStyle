package com.dan.fprismchart;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Mutable Standardimplementierung von {@link FPrismChartModel}.
 *
 * <p>JavaBean-tauglich: public no-arg Konstruktor, keine Seiteneffekte. Jede Datenänderung
 * feuert {@link FPrismChartModel#PROPERTY_DATA}.</p>
 *
 * @author com.dan
 */
public class DefaultFPrismChartModel implements FPrismChartModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private final List<String> labels = new ArrayList<String>();
    private final List<Double> values = new ArrayList<Double>();
    private final List<Color> colors = new ArrayList<Color>();

    public DefaultFPrismChartModel() {
    }

    /** Beispieldatensatz für Demos, GUI-Builder-Vorschau und Smoke-Tests. */
    public static DefaultFPrismChartModel sample() {
        DefaultFPrismChartModel m = new DefaultFPrismChartModel();
        m.add("Infrarot-Sensorik", 24.0);
        m.add("Spektralanalyse", 18.5);
        m.add("Optik-Fertigung", 15.0);
        m.add("Laserkalibrierung", 12.0);
        m.add("Materialprüfung", 9.5);
        m.add("Sonstiges", 6.0);
        return m;
    }

    public void add(String label, double value) {
        add(label, value, null);
    }

    public void add(String label, double value, Color color) {
        labels.add(label == null ? "" : label);
        values.add(Double.valueOf(value));
        colors.add(color);
        fireData();
    }

    public void setValue(int index, double value) {
        values.set(index, Double.valueOf(value));
        fireData();
    }

    public void setLabel(int index, String label) {
        labels.set(index, label == null ? "" : label);
        fireData();
    }

    public void setColor(int index, Color color) {
        colors.set(index, color);
        fireData();
    }

    public void remove(int index) {
        labels.remove(index);
        values.remove(index);
        colors.remove(index);
        fireData();
    }

    public void clear() {
        labels.clear();
        values.clear();
        colors.clear();
        fireData();
    }

    @Override
    public int getSegmentCount() {
        return labels.size();
    }

    @Override
    public String getLabel(int index) {
        return labels.get(index);
    }

    @Override
    public double getValue(int index) {
        return values.get(index).doubleValue();
    }

    @Override
    public Color getColor(int index) {
        return colors.get(index);
    }

    @Override
    public double getTotal() {
        double sum = 0;
        for (int i = 0; i < values.size(); i++) {
            double v = values.get(i).doubleValue();
            if (v > 0) {
                sum += v;
            }
        }
        return sum;
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    private void fireData() {
        pcs.firePropertyChange(PROPERTY_DATA, null, Integer.valueOf(labels.size()));
    }
}
