package com.dan.fchromatograph;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Änderbare Standard-Implementierung von {@link FChromatographModel}.
 *
 * <p>Ohne explizit gesetzte Grenzen arbeitet das Model im
 * {@link #isAutoRange() Auto-Range}: Minimum und Maximum ergeben sich mit
 * etwas Luft aus den vorhandenen Banden und wachsen mit, wenn neue dazukommen.</p>
 *
 * <pre>{@code
 * DefaultFChromatographModel m = new DefaultFChromatographModel("kDa");
 * int a = m.addLane("Probe A");
 * m.addBand(a, "Aktin", 42);
 * m.addBand(a, "Tubulin", 55, 0.7);
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFChromatographModel implements FChromatographModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private final List<String> laneNames = new ArrayList<String>();
    private final List<List<FGelBand>> lanes = new ArrayList<List<FGelBand>>();

    private String  unit      = "kDa";
    private boolean autoRange = true;
    private double  minimum   = 1;
    private double  maximum   = 100;

    public DefaultFChromatographModel() { }

    public DefaultFChromatographModel(String unit) {
        setUnit(unit);
    }

    public DefaultFChromatographModel(String unit, double minimum, double maximum) {
        setUnit(unit);
        setRange(minimum, maximum);
    }

    // ============================================================== Struktur

    /**
     * Hängt eine Spur an.
     *
     * @return Index der neuen Spur
     */
    public int addLane(String name) {
        laneNames.add(name == null ? "" : name);
        lanes.add(new ArrayList<FGelBand>());
        fireStructure();
        return laneNames.size() - 1;
    }

    /** Benennt eine Spur um. */
    public void setLaneName(int lane, String name) {
        if (!validLane(lane)) return;
        laneNames.set(lane, name == null ? "" : name);
        pcs.firePropertyChange("laneName", null, name);
    }

    /** Entfernt eine Spur samt Banden. */
    public void removeLane(int lane) {
        if (!validLane(lane)) return;
        laneNames.remove(lane);
        lanes.remove(lane);
        fireStructure();
    }

    /** Leert das gesamte Gel. */
    public void clear() {
        laneNames.clear();
        lanes.clear();
        fireStructure();
    }

    // ================================================================ Banden

    /** Fügt eine fertige Bande ein. */
    public FGelBand addBand(int lane, FGelBand band) {
        if (!validLane(lane) || band == null) return band;
        lanes.get(lane).add(band);
        recomputeRange();
        fireStructure();
        return band;
    }

    /** Kurzform: Bande mit voller Intensität. */
    public FGelBand addBand(int lane, String label, double value) {
        return addBand(lane, new FGelBand(label, value));
    }

    /** Kurzform: Bande mit eigener Intensität. */
    public FGelBand addBand(int lane, String label, double value, double intensity) {
        return addBand(lane, new FGelBand(label, value, intensity));
    }

    /** Setzt den Wert einer Bande und meldet die Änderung. */
    public void setBandValue(int lane, int index, double value) {
        FGelBand b = getBand(lane, index);
        if (b == null) return;
        double old = b.getValue();
        if (old == value) return;
        b.setValue(value);
        recomputeRange();
        pcs.firePropertyChange("bandValue", old, value);
    }

    /** Setzt die Intensität einer Bande und meldet die Änderung. */
    public void setBandIntensity(int lane, int index, double intensity) {
        FGelBand b = getBand(lane, index);
        if (b == null) return;
        double old = b.getIntensity();
        b.setIntensity(intensity);
        pcs.firePropertyChange("bandIntensity", old, b.getIntensity());
    }

    /** Entfernt eine Bande. */
    public void removeBand(int lane, int index) {
        if (!validBand(lane, index)) return;
        lanes.get(lane).remove(index);
        recomputeRange();
        fireStructure();
    }

    // ================================================================ Skala

    /** Feste Skalengrenzen; schaltet {@link #isAutoRange() Auto-Range} ab. */
    public void setRange(double minimum, double maximum) {
        this.autoRange = false;
        this.minimum = Math.min(minimum, maximum);
        this.maximum = Math.max(minimum, maximum);
        pcs.firePropertyChange("range", null, this.maximum);
    }

    /** {@code true}, wenn die Grenzen automatisch aus den Banden folgen. */
    public boolean isAutoRange() { return autoRange; }

    public void setAutoRange(boolean autoRange) {
        this.autoRange = autoRange;
        if (autoRange) recomputeRange();
        pcs.firePropertyChange("autoRange", !autoRange, autoRange);
    }

    public void setUnit(String unit) {
        String old = this.unit;
        this.unit = unit == null ? "" : unit;
        pcs.firePropertyChange("unit", old, this.unit);
    }

    private void recomputeRange() {
        if (!autoRange) return;
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (int l = 0; l < lanes.size(); l++) {
            List<FGelBand> band = lanes.get(l);
            for (int i = 0; i < band.size(); i++) {
                double v = band.get(i).getValue();
                if (v < lo) lo = v;
                if (v > hi) hi = v;
            }
        }
        if (lo > hi) { minimum = 1; maximum = 100; return; }
        if (hi - lo < 1e-9) { lo = lo * 0.5; hi = hi * 1.5 + 1; }
        // etwas Luft, damit die äußersten Banden nicht auf Tasche/Front kleben
        double padLo = lo > 0 ? lo * 0.80 : lo - (hi - lo) * 0.10;
        double padHi = hi > 0 ? hi * 1.20 : hi + (hi - lo) * 0.10;
        minimum = padLo;
        maximum = padHi;
    }

    // ================================================== FChromatographModel

    @Override public int getLaneCount() { return laneNames.size(); }

    @Override public String getLaneName(int lane) {
        return validLane(lane) ? laneNames.get(lane) : "";
    }

    @Override public int getBandCount(int lane) {
        return validLane(lane) ? lanes.get(lane).size() : 0;
    }

    @Override public FGelBand getBand(int lane, int index) {
        return validBand(lane, index) ? lanes.get(lane).get(index) : null;
    }

    @Override public double getMinimum() { return minimum; }

    @Override public double getMaximum() { return maximum; }

    @Override public String getUnit() { return unit; }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    // =============================================================== Helfer

    private boolean validLane(int lane) {
        return lane >= 0 && lane < lanes.size();
    }

    private boolean validBand(int lane, int index) {
        return validLane(lane) && index >= 0 && index < lanes.get(lane).size();
    }

    private void fireStructure() {
        pcs.firePropertyChange("structure", null, Integer.valueOf(laneNames.size()));
    }

    // ============================================================ Beispiel

    /**
     * Beispielgel im Proteinmaßstab: Marker-Leiter, zwei Proben, eine
     * Kontrolle. Wird vom no-arg-Konstruktor der Komponente benutzt, damit im
     * GUI-Builder sofort etwas zu sehen ist.
     */
    public static DefaultFChromatographModel sample() {
        DefaultFChromatographModel m = new DefaultFChromatographModel("kDa");
        m.setRange(9, 260);

        int marker = m.addLane("Marker");
        double[] ladder = { 250, 130, 95, 72, 55, 36, 28, 17, 11 };
        for (int i = 0; i < ladder.length; i++) {
            m.addBand(marker, ((int) ladder[i]) + " kDa", ladder[i], 0.62);
        }

        int a = m.addLane("Probe A");
        m.addBand(a, "Myosin", 205, 0.55);
        m.addBand(a, "BSA", 66, 1.00);
        m.addBand(a, "Aktin", 42, 0.80);
        m.addBand(a, "Lysozym", 14, 0.45);

        int b = m.addLane("Probe B");
        m.addBand(b, "Transferrin", 78, 0.72);
        m.addBand(b, "BSA", 66, 0.95);
        m.addBand(b, "GAPDH", 36, 0.60);
        m.addBand(b, "Fragment", 19, 0.85);

        int c = m.addLane("Kontrolle");
        m.addBand(c, "BSA", 66, 0.40);
        m.addBand(c, "Aktin", 42, 0.30);

        return m;
    }
}
