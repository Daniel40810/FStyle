package com.dan.fspectrometer;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Änderbare Standard-Implementierung von {@link FSpectrometerModel} &mdash; mit
 * fertigen Linienlisten echter Lichtquellen.
 *
 * <p>Die Wellenlängen der Fabrikmethoden sind Literaturwerte (Luft, in
 * Nanometern); die Intensitäten sind auf 1.0 für die jeweils stärkste Linie
 * normiert und geben die visuelle Auffälligkeit wieder, nicht die
 * Übergangswahrscheinlichkeit.</p>
 *
 * <pre>{@code
 * FSpectrometer s = new FSpectrometer(DefaultFSpectrometerModel.hydrogen());
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFSpectrometerModel implements FSpectrometerModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FSpectralLine> lines = new ArrayList<FSpectralLine>();

    private String  sourceName = "Quelle";
    private boolean autoRange  = true;
    private double  minimum    = FWavelength.VISIBLE_MIN;
    private double  maximum    = FWavelength.VISIBLE_MAX;

    public DefaultFSpectrometerModel() { }

    public DefaultFSpectrometerModel(String sourceName) {
        setSourceName(sourceName);
    }

    // =============================================================== Struktur

    public FSpectralLine addLine(FSpectralLine line) {
        if (line == null) return null;
        lines.add(line);
        recomputeRange();
        fireStructure();
        return line;
    }

    public FSpectralLine addLine(String label, double wavelength) {
        return addLine(new FSpectralLine(label, wavelength));
    }

    public FSpectralLine addLine(String label, double wavelength, double intensity) {
        return addLine(new FSpectralLine(label, wavelength, intensity));
    }

    public FSpectralLine addLine(String label, double wavelength,
                                 double intensity, double width) {
        return addLine(new FSpectralLine(label, wavelength, intensity, width));
    }

    public void removeLine(int index) {
        if (!valid(index)) return;
        lines.remove(index);
        recomputeRange();
        fireStructure();
    }

    public void clear() {
        lines.clear();
        recomputeRange();
        fireStructure();
    }

    // ================================================================== Werte

    /** Setzt die Intensität einer Linie und meldet die Änderung. */
    public void setLineIntensity(int index, double intensity) {
        FSpectralLine l = getLine(index);
        if (l == null) return;
        double old = l.getIntensity();
        l.setIntensity(intensity);
        pcs.firePropertyChange("lineIntensity",
                Double.valueOf(old), Double.valueOf(l.getIntensity()));
    }

    /** Setzt die Wellenlänge einer Linie und meldet die Änderung. */
    public void setLineWavelength(int index, double wavelength) {
        FSpectralLine l = getLine(index);
        if (l == null) return;
        double old = l.getWavelength();
        if (old == wavelength) return;
        l.setWavelength(wavelength);
        recomputeRange();
        pcs.firePropertyChange("lineWavelength",
                Double.valueOf(old), Double.valueOf(wavelength));
    }

    public void setSourceName(String name) {
        String old = sourceName;
        this.sourceName = name == null ? "" : name;
        pcs.firePropertyChange("sourceName", old, this.sourceName);
    }

    /** Feste Rohwertgrenzen; schaltet {@link #isAutoRange() Auto-Range} ab. */
    public void setRange(double minimum, double maximum) {
        this.autoRange = false;
        this.minimum = Math.min(minimum, maximum);
        this.maximum = Math.max(minimum, maximum);
        pcs.firePropertyChange("range", null, Double.valueOf(this.maximum));
    }

    public boolean isAutoRange() { return autoRange; }

    public void setAutoRange(boolean autoRange) {
        this.autoRange = autoRange;
        if (autoRange) recomputeRange();
        pcs.firePropertyChange("autoRange", !autoRange, autoRange);
    }

    private void recomputeRange() {
        if (!autoRange) return;
        if (lines.isEmpty()) {
            minimum = FWavelength.VISIBLE_MIN;
            maximum = FWavelength.VISIBLE_MAX;
            return;
        }
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (int i = 0; i < lines.size(); i++) {
            double v = lines.get(i).getWavelength();
            if (v < lo) lo = v;
            if (v > hi) hi = v;
        }
        if (hi - lo < 1e-9) { lo -= 1; hi += 1; }
        minimum = lo;
        maximum = hi;
    }

    // ============================================== FSpectrometerModel

    @Override public int getLineCount() { return lines.size(); }

    @Override public FSpectralLine getLine(int index) {
        return valid(index) ? lines.get(index) : null;
    }

    @Override public String getSourceName() { return sourceName; }

    @Override public double getMinimum() { return minimum; }

    @Override public double getMaximum() { return maximum; }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    private boolean valid(int index) {
        return index >= 0 && index < lines.size();
    }

    private void fireStructure() {
        pcs.firePropertyChange("structure", null, Integer.valueOf(lines.size()));
    }

    // ========================================================= Lichtquellen

    /** Wasserstoff &mdash; die Balmer-Serie, das Lehrbuchspektrum. */
    public static DefaultFSpectrometerModel hydrogen() {
        DefaultFSpectrometerModel m = new DefaultFSpectrometerModel("Wasserstoff");
        m.addLine("Hα", 656.28, 1.00).setAnnotation("Balmer, n=3→2");
        m.addLine("Hβ", 486.13, 0.62).setAnnotation("Balmer, n=4→2");
        m.addLine("Hγ", 434.05, 0.38).setAnnotation("Balmer, n=5→2");
        m.addLine("Hδ", 410.17, 0.24).setAnnotation("Balmer, n=6→2");
        m.addLine("Hε", 397.01, 0.15).setAnnotation("Balmer, n=7→2");
        return m;
    }

    /** Helium &mdash; entdeckt in der Sonne, bevor es auf der Erde gefunden wurde. */
    public static DefaultFSpectrometerModel helium() {
        DefaultFSpectrometerModel m = new DefaultFSpectrometerModel("Helium");
        m.addLine("He 447", 447.15, 0.50);
        m.addLine("He 471", 471.31, 0.28);
        m.addLine("He 492", 492.19, 0.34);
        m.addLine("He 502", 501.57, 0.60);
        m.addLine("D3", 587.56, 1.00).setAnnotation("die Sonnenlinie von 1868");
        m.addLine("He 668", 667.82, 0.70);
        m.addLine("He 707", 706.52, 0.40);
        return m;
    }

    /** Natrium &mdash; das gelbe Doppel, das jede Straßenlaterne kennt. */
    public static DefaultFSpectrometerModel sodium() {
        DefaultFSpectrometerModel m = new DefaultFSpectrometerModel("Natrium");
        m.addLine("Na 498", 498.28, 0.10);
        m.addLine("Na 569", 568.82, 0.16);
        m.addLine("D2", 588.99, 1.00).setAnnotation("3p → 3s");
        m.addLine("D1", 589.59, 0.88).setAnnotation("3p → 3s, Feinstruktur");
        m.addLine("Na 615", 615.42, 0.20);
        return m;
    }

    /** Neon &mdash; das rot-orange Liniendickicht der Leuchtreklame. */
    public static DefaultFSpectrometerModel neon() {
        DefaultFSpectrometerModel m = new DefaultFSpectrometerModel("Neon");
        double[][] d = {
                {585.25, 1.00}, {588.19, 0.48}, {594.48, 0.58}, {597.55, 0.38},
                {603.00, 0.40}, {607.43, 0.50}, {614.31, 0.60}, {616.36, 0.48},
                {621.73, 0.50}, {626.65, 0.52}, {633.44, 0.72}, {638.30, 0.62},
                {640.22, 0.92}, {650.65, 0.70}, {659.90, 0.58}, {667.83, 0.46},
                {692.95, 0.60}, {703.24, 0.68}
        };
        for (int i = 0; i < d.length; i++) {
            m.addLine("Ne " + (int) d[i][0], d[i][0], d[i][1]);
        }
        return m;
    }

    /** Quecksilber &mdash; die kalten Linien einer Leuchtstoffröhre. */
    public static DefaultFSpectrometerModel mercury() {
        DefaultFSpectrometerModel m = new DefaultFSpectrometerModel("Quecksilber");
        m.addLine("Hg 405", 404.66, 0.52);
        m.addLine("Hg 408", 407.78, 0.20);
        m.addLine("Hg 436", 435.83, 0.90).setAnnotation("g-Linie");
        m.addLine("Hg 492", 491.60, 0.26);
        m.addLine("Hg 546", 546.07, 1.00).setAnnotation("e-Linie, Referenznormal");
        m.addLine("Hg 577", 576.96, 0.58);
        m.addLine("Hg 579", 579.07, 0.60);
        return m;
    }

    /**
     * Sonnenlicht mit den Fraunhofer-Linien &mdash; gedacht für
     * {@link FSpectrumMode#ABSORPTION}: dunkle Lücken im Farbband, jede davon
     * ein Element in der Sonnenatmosphäre.
     */
    public static DefaultFSpectrometerModel solar() {
        DefaultFSpectrometerModel m = new DefaultFSpectrometerModel("Sonne");
        m.addLine("K", 393.37, 0.95).setAnnotation("Ca II");
        m.addLine("H", 396.85, 0.90).setAnnotation("Ca II");
        m.addLine("h", 410.17, 0.40).setAnnotation("Hδ");
        m.addLine("G", 430.79, 0.60).setAnnotation("Fe, Ca");
        m.addLine("F", 486.13, 0.70).setAnnotation("Hβ");
        m.addLine("b1", 518.36, 0.55).setAnnotation("Mg");
        m.addLine("E", 526.96, 0.45).setAnnotation("Fe");
        m.addLine("D2", 588.99, 0.85).setAnnotation("Na");
        m.addLine("D1", 589.59, 0.80).setAnnotation("Na");
        m.addLine("C", 656.28, 0.75).setAnnotation("Hα");
        m.addLine("B", 686.72, 0.50).setAnnotation("O₂ der Erdatmosphäre");
        m.addLine("A", 759.37, 0.65).setAnnotation("O₂ der Erdatmosphäre");
        return m;
    }

    /** Beispielquelle für den GUI-Builder: Neon. */
    public static DefaultFSpectrometerModel sample() {
        return neon();
    }
}
