package com.dan.fcentrifuge;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Änderbare Standard-Implementierung von {@link FCentrifugeModel}.
 *
 * <p>Die Becherplätze liegen in einem Feld fester Länge; ein {@code null}-Eintrag
 * ist ein leerer Becher. {@link #balance()} ordnet die Proben so um, wie man es
 * im Labor tut: schwer gegen schwer, gegenüberliegend.</p>
 *
 * <pre>{@code
 * DefaultFCentrifugeModel m = new DefaultFCentrifugeModel(8, 9.5, 5000);
 * FSample s = new FSample("Probe 1", 12.4);
 * s.addFraction("Überstand", 0.62, 1.010);
 * s.addFraction("Pellet",    0.38, 1.090);
 * m.setSample(0, s);
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFCentrifugeModel implements FCentrifugeModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private FSample[] buckets;
    private double    rotorRadiusCm = 9.5;
    private double    maxRpm        = 5000;
    private String    rotorName     = "Rotor";

    public DefaultFCentrifugeModel() {
        this(8);
    }

    public DefaultFCentrifugeModel(int bucketCount) {
        buckets = new FSample[Math.max(2, Math.min(48, bucketCount))];
    }

    public DefaultFCentrifugeModel(int bucketCount, double rotorRadiusCm, double maxRpm) {
        this(bucketCount);
        setRotorRadiusCm(rotorRadiusCm);
        setMaxRpm(maxRpm);
    }

    // =============================================================== Struktur

    /** Setzt die Anzahl der Becherplätze; vorhandene Proben rutschen mit. */
    public void setBucketCount(int n) {
        int c = Math.max(2, Math.min(48, n));
        if (c == buckets.length) return;
        FSample[] next = new FSample[c];
        System.arraycopy(buckets, 0, next, 0, Math.min(c, buckets.length));
        buckets = next;
        fireStructure();
    }

    /** Legt eine Probe auf einen Platz; {@code null} leert ihn. */
    public void setSample(int bucket, FSample s) {
        if (!valid(bucket)) return;
        buckets[bucket] = s;
        fireStructure();
    }

    /** Legt eine Probe auf den ersten freien Platz. */
    public int addSample(FSample s) {
        for (int i = 0; i < buckets.length; i++) {
            if (buckets[i] == null) {
                buckets[i] = s;
                fireStructure();
                return i;
            }
        }
        return -1;
    }

    public void removeSample(int bucket) {
        setSample(bucket, null);
    }

    /** Leert alle Becher. */
    public void clear() {
        for (int i = 0; i < buckets.length; i++) buckets[i] = null;
        fireStructure();
    }

    /** Tauscht zwei Becher. */
    public void swap(int a, int b) {
        if (!valid(a) || !valid(b) || a == b) return;
        FSample t = buckets[a];
        buckets[a] = buckets[b];
        buckets[b] = t;
        fireStructure();
    }

    /** Setzt die Masse einer Probe und meldet die Änderung. */
    public void setSampleMass(int bucket, double mass) {
        FSample s = getSample(bucket);
        if (s == null) return;
        double old = s.getMass();
        s.setMass(mass);
        pcs.firePropertyChange("mass", Double.valueOf(old), Double.valueOf(s.getMass()));
    }

    /**
     * Ordnet die Proben so um, dass der Rotor möglichst rund läuft: die
     * schwerste Probe kommt auf Platz&nbsp;0, die zweitschwerste genau
     * gegenüber, die nächsten beiden auf die Achse quer dazu und so fort
     * &mdash; die Faustregel aus dem Labor.
     */
    public void balance() {
        int n = buckets.length;
        java.util.List<FSample> load = new java.util.ArrayList<FSample>();
        for (int i = 0; i < n; i++) {
            if (buckets[i] != null) load.add(buckets[i]);
        }
        java.util.Collections.sort(load, new java.util.Comparator<FSample>() {
            @Override public int compare(FSample a, FSample b) {
                return Double.compare(b.getMass(), a.getMass());
            }
        });

        FSample[] next = new FSample[n];
        int half = n / 2;
        int slot = 0;
        for (int i = 0; i < load.size(); i++) {
            int pos;
            if (i % 2 == 0) {
                pos = slot % half;
            } else {
                pos = (slot % half) + half;
                slot++;
            }
            // freien Platz suchen, falls schon belegt
            int guard = 0;
            while (next[pos] != null && guard++ < n) pos = (pos + 1) % n;
            next[pos] = load.get(i);
        }
        buckets = next;
        fireStructure();
    }

    // ================================================================= Werte

    public void setRotorRadiusCm(double cm) {
        double old = rotorRadiusCm;
        this.rotorRadiusCm = Math.max(0.5, cm);
        pcs.firePropertyChange("rotorRadiusCm",
                Double.valueOf(old), Double.valueOf(rotorRadiusCm));
    }

    public void setMaxRpm(double rpm) {
        double old = maxRpm;
        this.maxRpm = Math.max(60, rpm);
        pcs.firePropertyChange("maxRpm", Double.valueOf(old), Double.valueOf(maxRpm));
    }

    public void setRotorName(String name) {
        String old = rotorName;
        this.rotorName = name == null ? "" : name;
        pcs.firePropertyChange("rotorName", old, rotorName);
    }

    // ================================================= FCentrifugeModel

    @Override public int getBucketCount() { return buckets.length; }

    @Override public FSample getSample(int bucket) {
        return valid(bucket) ? buckets[bucket] : null;
    }

    @Override public double getRotorRadiusCm() { return rotorRadiusCm; }

    @Override public double getMaxRpm() { return maxRpm; }

    @Override public String getRotorName() { return rotorName; }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    private boolean valid(int i) { return i >= 0 && i < buckets.length; }

    private void fireStructure() {
        pcs.firePropertyChange("structure", null, Integer.valueOf(buckets.length));
    }

    // ============================================================= Beispiele

    /**
     * Blutbank-Beispiel: Vollblut trennt sich in Plasma, Buffy Coat und
     * Erythrozyten. Die Dichten sind die üblichen Literaturwerte.
     */
    public static DefaultFCentrifugeModel blood() {
        DefaultFCentrifugeModel m = new DefaultFCentrifugeModel(8, 9.5, 4000);
        m.setRotorName("Ausschwingrotor 8×15 ml");
        String[] ids = { "EDTA-1", "EDTA-2", "EDTA-3", "EDTA-4", "EDTA-5", "EDTA-6" };
        double[] mass = { 12.6, 12.4, 12.8, 12.5, 12.7, 12.3 };
        for (int i = 0; i < ids.length; i++) {
            FSample s = new FSample(ids[i], mass[i]);
            s.setAnnotation("Vollblut, 10 ml");
            s.addFraction("Plasma", 0.55, 1.025,
                    new Color(0xF2, 0xDF, 0x8A)).setAnnotation("55 % des Volumens");
            s.addFraction("Buffy Coat", 0.02, 1.070,
                    new Color(0xEC, 0xE6, 0xD6)).setAnnotation("Leukozyten, Thrombozyten");
            s.addFraction("Erythrozyten", 0.43, 1.100,
                    new Color(0xB4, 0x22, 0x2A)).setAnnotation("Hämatokrit ≈ 43 %");
            m.setSample(i, s);
        }
        return m;
    }

    /** Beispiel mit klarem Überstand und festem Pellet. */
    public static DefaultFCentrifugeModel pellet() {
        DefaultFCentrifugeModel m = new DefaultFCentrifugeModel(6, 7.5, 14000);
        m.setRotorName("Festwinkelrotor 6×2 ml");
        for (int i = 0; i < 6; i++) {
            FSample s = new FSample("Lysat " + (char) ('A' + i), 2.0 + i * 0.05);
            s.addFraction("Überstand", 0.78, 1.006);
            s.addFraction("Trübung", 0.10, 1.045);
            s.addFraction("Pellet", 0.12, 1.240);
            m.setSample(i, s);
        }
        return m;
    }

    /**
     * Dichtegradient mit vier Banden &mdash; und absichtlich unwuchtig
     * beladen, damit die Warnung zu sehen ist.
     */
    public static DefaultFCentrifugeModel gradient() {
        DefaultFCentrifugeModel m = new DefaultFCentrifugeModel(8, 11.0, 20000);
        m.setRotorName("Ausschwingrotor 8×5 ml");
        for (int i = 0; i < 3; i++) {
            FSample s = new FSample("Gradient " + (i + 1), 6.0 + i * 2.5);
            s.addFraction("Puffer", 0.30, 1.005);
            s.addFraction("Bande I", 0.18, 1.060);
            s.addFraction("Bande II", 0.22, 1.120);
            s.addFraction("Bande III", 0.16, 1.180);
            s.addFraction("Bodensatz", 0.14, 1.310);
            m.setSample(i, s);
        }
        return m;
    }

    /** Beispielrotor für den GUI-Builder: die Blutbank. */
    public static DefaultFCentrifugeModel sample() {
        return blood();
    }
}
