package com.dan.fspectrumpicker;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FSpectrumPickerModel}.
 *
 * <p>Hält Linien und Bänder in Listen. Einträge ohne Wellenlänge werden von der
 * Komponente automatisch über die Skala verteilt &mdash; das Model funktioniert
 * daher auch mit einer reinen Beschriftungsliste.</p>
 *
 * <pre>{@code
 * DefaultFSpectrumPickerModel m = new DefaultFSpectrumPickerModel();
 * m.add("Natrium D", "Na", 589.3, 1.00).withDetail("Dublett 589,0 / 589,6 nm");
 * m.add("H-alpha",   "Ha", 656.3, 0.82);
 * m.setBands(FSpectrumBand.optical());
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFSpectrumPickerModel implements FSpectrumPickerModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FSpectralEntry> entries = new ArrayList<FSpectralEntry>();
    private final List<FSpectrumBand>  bands   = new ArrayList<FSpectrumBand>();

    private int selectedIndex = -1;

    // ============================================================ Konstruktoren

    public DefaultFSpectrumPickerModel() { }

    public DefaultFSpectrumPickerModel(String... labels) {
        if (labels != null) {
            for (String l : labels) entries.add(new FSpectralEntry(l));
        }
    }

    /** Bequemer Aufbau aus Beschriftungen ohne Wellenlängen. */
    public static DefaultFSpectrumPickerModel of(String... labels) {
        return new DefaultFSpectrumPickerModel(labels);
    }

    // ============================================================ Linien

    public FSpectralEntry add(String label) {
        return add(new FSpectralEntry(label));
    }

    public FSpectralEntry add(String label, Object value) {
        return add(new FSpectralEntry(label, value));
    }

    public FSpectralEntry add(String label, Object value, double wavelength) {
        return add(new FSpectralEntry(label, value, wavelength));
    }

    public FSpectralEntry add(String label, Object value, double wavelength, double intensity) {
        return add(new FSpectralEntry(label, value, wavelength, intensity));
    }

    public FSpectralEntry add(String label, Object value, double wavelength,
                              double intensity, Color color) {
        return add(new FSpectralEntry(label, value, wavelength, intensity).withColor(color));
    }

    public FSpectralEntry add(FSpectralEntry e) {
        if (e == null) return null;
        entries.add(e);
        pcs.firePropertyChange("entries", null, e);
        return e;
    }

    public void addAll(Collection<FSpectralEntry> c) {
        if (c == null || c.isEmpty()) return;
        entries.addAll(c);
        pcs.firePropertyChange("entries", null, c);
    }

    public void remove(int index) {
        if (index < 0 || index >= entries.size()) return;
        entries.remove(index);
        if (selectedIndex == index) selectedIndex = -1;
        else if (selectedIndex > index) selectedIndex--;
        pcs.firePropertyChange("entries", null, Integer.valueOf(index));
    }

    public void clear() {
        entries.clear();
        selectedIndex = -1;
        pcs.firePropertyChange("entries", null, null);
    }

    /**
     * Verteilt alle Linien <em>ohne</em> eigene Wellenlänge gleichmäßig über
     * {@code from}&ndash;{@code to}. Linien mit gesetzter Wellenlänge bleiben
     * unangetastet.
     */
    public void spread(double from, double to) {
        int n = entries.size();
        if (n == 0) return;
        double lo = Math.min(from, to), hi = Math.max(from, to);
        double inset = (hi - lo) * 0.06;
        lo += inset;
        hi -= inset;

        int free = 0;
        for (int i = 0; i < n; i++) if (!entries.get(i).hasWavelength()) free++;
        if (free == 0) return;

        int k = 0;
        for (int i = 0; i < n; i++) {
            FSpectralEntry e = entries.get(i);
            if (e.hasWavelength()) continue;
            double t = free == 1 ? 0.5 : (double) k / (free - 1);
            e.setWavelength(lo + t * (hi - lo));
            k++;
        }
        pcs.firePropertyChange("entries", null, Integer.valueOf(free));
    }

    /** Setzt bei allen Linien eine Intensität, die mit dem Index abfällt. */
    public void decayIntensity(double first, double last) {
        int n = entries.size();
        if (n == 0) return;
        for (int i = 0; i < n; i++) {
            double t = n == 1 ? 0.0 : (double) i / (n - 1);
            entries.get(i).setIntensity(first + (last - first) * t);
        }
        pcs.firePropertyChange("entries", null, Integer.valueOf(n));
    }

    @Override public int getEntryCount() { return entries.size(); }

    @Override
    public FSpectralEntry getEntry(int index) {
        if (index < 0 || index >= entries.size()) return null;
        return entries.get(index);
    }

    /** Kopie der Linienliste. */
    public List<FSpectralEntry> getEntries() {
        return new ArrayList<FSpectralEntry>(entries);
    }

    /** Index einer Linie über ihren Nutzwert; {@code -1} wenn nicht gefunden. */
    public int indexOfValue(Object value) {
        for (int i = 0; i < entries.size(); i++) {
            Object v = entries.get(i).getValue();
            if (v == null ? value == null : v.equals(value)) return i;
        }
        return -1;
    }

    /** Kleinste hinterlegte Wellenlänge oder {@link Double#NaN}. */
    public double getMinWavelength() {
        double min = Double.NaN;
        for (int i = 0; i < entries.size(); i++) {
            FSpectralEntry e = entries.get(i);
            if (!e.hasWavelength()) continue;
            if (Double.isNaN(min) || e.getWavelength() < min) min = e.getWavelength();
        }
        return min;
    }

    /** Größte hinterlegte Wellenlänge oder {@link Double#NaN}. */
    public double getMaxWavelength() {
        double max = Double.NaN;
        for (int i = 0; i < entries.size(); i++) {
            FSpectralEntry e = entries.get(i);
            if (!e.hasWavelength()) continue;
            if (Double.isNaN(max) || e.getWavelength() > max) max = e.getWavelength();
        }
        return max;
    }

    // ============================================================ Bänder

    public void addBand(FSpectrumBand b) {
        if (b == null) return;
        bands.add(b);
        pcs.firePropertyChange("bands", null, b);
    }

    public void setBands(FSpectrumBand... b) {
        bands.clear();
        if (b != null) {
            for (FSpectrumBand one : b) if (one != null) bands.add(one);
        }
        pcs.firePropertyChange("bands", null, b);
    }

    public void clearBands() {
        bands.clear();
        pcs.firePropertyChange("bands", null, null);
    }

    @Override public int getBandCount() { return bands.size(); }

    @Override
    public FSpectrumBand getBand(int index) {
        if (index < 0 || index >= bands.size()) return null;
        return bands.get(index);
    }

    // ============================================================ Auswahl

    @Override public int getSelectedIndex() { return selectedIndex; }

    @Override
    public void setSelectedIndex(int index) {
        if (index < -1 || index >= entries.size()) index = -1;
        if (index == selectedIndex) return;
        int old = selectedIndex;
        selectedIndex = index;
        pcs.firePropertyChange("selectedIndex", Integer.valueOf(old),
                                                Integer.valueOf(index));
    }

    /** Die gewählte Linie oder {@code null}. */
    public FSpectralEntry getSelectedEntry() { return getEntry(selectedIndex); }

    /** Der Nutzwert der gewählten Linie oder {@code null}. */
    public Object getSelectedValue() {
        FSpectralEntry e = getSelectedEntry();
        return e == null ? null : e.getValue();
    }

    // ============================================================ Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.removePropertyChangeListener(l);
    }
}
