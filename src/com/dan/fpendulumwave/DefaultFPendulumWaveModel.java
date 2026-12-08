package com.dan.fpendulumwave;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Standard-Implementierung von {@link FPendulumWaveModel}.
 *
 * <h3>Der physikalische Kern</h3>
 * Eine Pendelwelle „funktioniert", weil die Schwingungszahlen der Pendel je
 * Zyklus <b>aufeinanderfolgende ganze Zahlen</b> sind. Läuft der Zyklus über
 * {@code cycleSeconds} Sekunden und macht das langsamste Pendel dabei
 * {@code baseOscillations} Schwingungen, so macht Pendel {@code i}
 * <pre>    n_i = baseOscillations + i    volle Schwingungen.</pre>
 * Daraus folgt die Frequenz jedes Pendels
 * <pre>    f_i = n_i / cycleSeconds</pre>
 * und — da für ein Fadenpendel {@code f = 1/(2π)·√(g/L)} gilt — die zugehörige
 * Seillänge
 * <pre>    L_i = g / (2π·f_i)²  .</pre>
 * Weil alle {@code n_i} ganzzahlig sind, stehen nach genau {@code cycleSeconds}
 * <b>alle</b> Pendel wieder gleichzeitig am Ausgangspunkt — die Welle setzt sich
 * exakt periodisch fort (synchron → Wandern → Schlange → Chaos → synchron).
 *
 * <p>Die hier berechnete Länge {@code L_i} ist zunächst physikalisch (relativ
 * zueinander korrekt). {@link FPendulumWave} skaliert sie beim Rendern linear
 * auf den verfügbaren Platz — die <i>Verhältnisse</i> bleiben erhalten, und nur
 * die zählen für das Muster.
 *
 * @author com.dan
 */
public class DefaultFPendulumWaveModel implements FPendulumWaveModel {

    /** Bezugs-Erdbeschleunigung für die Längenberechnung (rein relativ genutzt). */
    private static final double G = 9.81;

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FWavePendulum> pendulums = new ArrayList<FWavePendulum>();

    private FPendulumWavePreset preset = FPendulumWavePreset.LABORATORY_DARK;
    private double cycleSeconds    = 30.0;
    private int    baseOscillations = 40;

    /** Erzeugt ein Model mit 15 Pendeln im Standard-Farbschema. */
    public DefaultFPendulumWaveModel() {
        this(15);
    }

    /**
     * @param count gewünschte Pendelanzahl (wird auf 2..40 begrenzt)
     */
    public DefaultFPendulumWaveModel(int count) {
        int n = clampCount(count);
        for (int i = 0; i < n; i++) {
            pendulums.add(new FWavePendulum());
        }
        recompute();
        recolor();
    }

    private static int clampCount(int c) {
        return Math.max(2, Math.min(40, c));
    }

    // ── Frequenz-/Längenberechnung ──────────────────────────────────────

    /**
     * Rechnet Frequenz und Seillänge jedes Pendels aus Zykluszeit und
     * Grundschwingungszahl neu. Kernstück der Pendelwelle.
     */
    private void recompute() {
        int n = pendulums.size();
        for (int i = 0; i < n; i++) {
            FWavePendulum p = pendulums.get(i);
            double oscillations = baseOscillations + i;      // ganze Zahl!
            double f = oscillations / cycleSeconds;          // Hz
            p.frequency = f;
            double omega = 2.0 * Math.PI * f;                // Kreisfrequenz
            p.length = G / (omega * omega);                  // L = g/ω²  (relativ)
        }
    }

    private void recolor() {
        int n = pendulums.size();
        for (int i = 0; i < n; i++) {
            pendulums.get(i).color = preset.getBallColor(i, n);
        }
    }

    // ── Model-API ───────────────────────────────────────────────────────

    @Override
    public int getPendulumCount() {
        return pendulums.size();
    }

    @Override
    public void setPendulumCount(int count) {
        int n = clampCount(count);
        int old = pendulums.size();
        if (n == old) return;
        while (pendulums.size() > n) pendulums.remove(pendulums.size() - 1);
        while (pendulums.size() < n) pendulums.add(new FWavePendulum());
        recompute();
        recolor();
        pcs.firePropertyChange(PROP_PENDULUM_COUNT, old, n);
    }

    @Override
    public FWavePendulum getPendulum(int index) {
        return pendulums.get(index);
    }

    @Override
    public double getCycleSeconds() {
        return cycleSeconds;
    }

    @Override
    public void setCycleSeconds(double seconds) {
        double s = Math.max(5.0, Math.min(300.0, seconds));
        if (s == cycleSeconds) return;
        cycleSeconds = s;
        recompute();
        pcs.firePropertyChange(PROP_TIMING, null, s);
    }

    @Override
    public int getBaseOscillations() {
        return baseOscillations;
    }

    @Override
    public void setBaseOscillations(int oscillations) {
        int o = Math.max(5, Math.min(200, oscillations));
        if (o == baseOscillations) return;
        baseOscillations = o;
        recompute();
        pcs.firePropertyChange(PROP_TIMING, null, o);
    }

    @Override
    public void applyPreset(FPendulumWavePreset p) {
        if (p == null) return;
        FPendulumWavePreset old = this.preset;
        this.preset = p;
        recolor();
        pcs.firePropertyChange(PROP_PRESET, old, p);
    }

    /** @return das aktuell gesetzte Farbschema. */
    public FPendulumWavePreset getPreset() {
        return preset;
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
