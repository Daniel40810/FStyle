package com.dan.fchromatographselect;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FChromatographSelectModel}.
 *
 * <p>Hält Banden und Spuren in Listen. Sind keine Spuren definiert, wird
 * automatisch eine passende Anzahl erzeugt (abgeleitet aus dem höchsten
 * benutzten Spurindex) &mdash; das Model funktioniert daher auch mit einer
 * reinen Beschriftungsliste.</p>
 *
 * <pre>{@code
 * DefaultFChromatographSelectModel m = new DefaultFChromatographSelectModel();
 * m.add("Carotin",       "car", 0.92).withDetail("orange");
 * m.add("Chlorophyll a", "chl", 0.48).withDetail("blaugrün");
 * m.setLanes(new FCapillaryLane("Extrakt"), new FCapillaryLane("Referenz"));
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFChromatographSelectModel implements FChromatographSelectModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FCapillaryBand> bands = new ArrayList<FCapillaryBand>();
    private final List<FCapillaryLane> lanes = new ArrayList<FCapillaryLane>();

    /** Fallback-Spuren, wenn {@link #lanes} leer ist. */
    private FCapillaryLane[] autoLanes = FCapillaryLane.numbered(1);

    private int selectedIndex = -1;

    // ============================================================ Konstruktoren

    public DefaultFChromatographSelectModel() { }

    public DefaultFChromatographSelectModel(String... labels) {
        if (labels != null) {
            for (String l : labels) bands.add(new FCapillaryBand(l));
        }
    }

    /** Bequemer Aufbau aus Beschriftungen ohne Rf-Werte. */
    public static DefaultFChromatographSelectModel of(String... labels) {
        return new DefaultFChromatographSelectModel(labels);
    }

    // ============================================================ Banden

    public FCapillaryBand add(String label) {
        return add(new FCapillaryBand(label));
    }

    public FCapillaryBand add(String label, Object value) {
        return add(new FCapillaryBand(label, value));
    }

    public FCapillaryBand add(String label, Object value, double rf) {
        return add(new FCapillaryBand(label, value, rf));
    }

    public FCapillaryBand add(String label, Object value, double rf, double intensity) {
        return add(new FCapillaryBand(label, value, rf, intensity));
    }

    public FCapillaryBand add(String label, Object value, double rf,
                              double intensity, Color color) {
        return add(new FCapillaryBand(label, value, rf, intensity).withColor(color));
    }

    public FCapillaryBand add(FCapillaryBand b) {
        if (b == null) return null;
        bands.add(b);
        syncAutoLanes();
        pcs.firePropertyChange("bands", null, b);
        return b;
    }

    public void addAll(Collection<FCapillaryBand> c) {
        if (c == null || c.isEmpty()) return;
        bands.addAll(c);
        syncAutoLanes();
        pcs.firePropertyChange("bands", null, c);
    }

    public void remove(int index) {
        if (index < 0 || index >= bands.size()) return;
        bands.remove(index);
        if (selectedIndex == index) selectedIndex = -1;
        else if (selectedIndex > index) selectedIndex--;
        syncAutoLanes();
        pcs.firePropertyChange("bands", null, Integer.valueOf(index));
    }

    public void clear() {
        bands.clear();
        selectedIndex = -1;
        syncAutoLanes();
        pcs.firePropertyChange("bands", null, null);
    }

    /**
     * Verteilt alle Banden <em>ohne</em> eigenen Rf-Wert gleichmäßig über die
     * Säule &mdash; getrennt je Spur, damit sich die Spuren nicht gegenseitig
     * stören. Banden mit gesetztem Rf bleiben unangetastet.
     */
    public void spread(double from, double to) {
        int n = bands.size();
        if (n == 0) return;
        double lo = Math.max(0.0, Math.min(from, to));
        double hi = Math.min(1.0, Math.max(from, to));
        if (hi <= lo) { lo = 0.10; hi = 0.90; }

        int laneCount = getLaneCount();
        for (int lane = 0; lane < laneCount; lane++) {
            int free = 0;
            for (int i = 0; i < n; i++) {
                FCapillaryBand b = bands.get(i);
                if (laneOf(b) == lane && !b.hasRf()) free++;
            }
            if (free == 0) continue;

            int k = 0;
            for (int i = 0; i < n; i++) {
                FCapillaryBand b = bands.get(i);
                if (laneOf(b) != lane || b.hasRf()) continue;
                double t = free == 1 ? 0.5 : (double) k / (free - 1);
                b.setRf(lo + t * (hi - lo));
                k++;
            }
        }
        pcs.firePropertyChange("bands", null, Integer.valueOf(n));
    }

    /** Kurzform für {@code spread(0.10, 0.90)}. */
    public void spread() { spread(0.10, 0.90); }

    /** Verteilt die Banden reihum auf {@code laneCount} Spuren. */
    public void distributeLanes(int laneCount) {
        if (laneCount < 1) laneCount = 1;
        for (int i = 0; i < bands.size(); i++) {
            bands.get(i).setLane(i % laneCount);
        }
        syncAutoLanes();
        pcs.firePropertyChange("bands", null, Integer.valueOf(laneCount));
    }

    /** Setzt bei allen Banden eine Intensität, die mit dem Index abfällt. */
    public void decayIntensity(double first, double last) {
        int n = bands.size();
        if (n == 0) return;
        for (int i = 0; i < n; i++) {
            double t = n == 1 ? 0.0 : (double) i / (n - 1);
            bands.get(i).setIntensity(first + (last - first) * t);
        }
        pcs.firePropertyChange("bands", null, Integer.valueOf(n));
    }

    @Override public int getBandCount() { return bands.size(); }

    @Override
    public FCapillaryBand getBand(int index) {
        if (index < 0 || index >= bands.size()) return null;
        return bands.get(index);
    }

    /** Kopie der Bandenliste. */
    public List<FCapillaryBand> getBands() {
        return new ArrayList<FCapillaryBand>(bands);
    }

    /** Index einer Bande über ihren Nutzwert; {@code -1} wenn nicht gefunden. */
    public int indexOfValue(Object value) {
        for (int i = 0; i < bands.size(); i++) {
            Object v = bands.get(i).getValue();
            if (v == null ? value == null : v.equals(value)) return i;
        }
        return -1;
    }

    // ============================================================ Spuren

    public void addLane(FCapillaryLane l) {
        if (l == null) return;
        lanes.add(l);
        pcs.firePropertyChange("lanes", null, l);
    }

    public void setLanes(FCapillaryLane... l) {
        lanes.clear();
        if (l != null) {
            for (FCapillaryLane one : l) if (one != null) lanes.add(one);
        }
        pcs.firePropertyChange("lanes", null, l);
    }

    public void clearLanes() {
        lanes.clear();
        pcs.firePropertyChange("lanes", null, null);
    }

    @Override
    public int getLaneCount() {
        return lanes.isEmpty() ? autoLanes.length : lanes.size();
    }

    @Override
    public FCapillaryLane getLane(int index) {
        if (lanes.isEmpty()) {
            if (index < 0 || index >= autoLanes.length) return autoLanes[0];
            return autoLanes[index];
        }
        if (index < 0) index = 0;
        if (index >= lanes.size()) index = lanes.size() - 1;
        return lanes.get(index);
    }

    /** Erzeugt die Fallback-Spuren passend zum höchsten benutzten Spurindex. */
    private void syncAutoLanes() {
        int max = 0;
        for (int i = 0; i < bands.size(); i++) {
            max = Math.max(max, bands.get(i).getLane());
        }
        if (autoLanes.length != max + 1) {
            autoLanes = FCapillaryLane.numbered(max + 1);
        }
    }

    private int laneOf(FCapillaryBand b) {
        int max = Math.max(1, getLaneCount()) - 1;
        int l = b.getLane();
        return l < 0 ? 0 : (l > max ? max : l);
    }

    // ============================================================ Auswahl

    @Override public int getSelectedIndex() { return selectedIndex; }

    @Override
    public void setSelectedIndex(int index) {
        if (index < -1 || index >= bands.size()) index = -1;
        if (index == selectedIndex) return;
        int old = selectedIndex;
        selectedIndex = index;
        pcs.firePropertyChange("selectedIndex", Integer.valueOf(old),
                                                Integer.valueOf(index));
    }

    /** Die gewählte Bande oder {@code null}. */
    public FCapillaryBand getSelectedBand() { return getBand(selectedIndex); }

    /** Der Nutzwert der gewählten Bande oder {@code null}. */
    public Object getSelectedValue() {
        FCapillaryBand b = getSelectedBand();
        return b == null ? null : b.getValue();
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
