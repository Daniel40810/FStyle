package com.dan.fchargebutton;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Mutable Standard-Implementierung von {@link FChargeModel}.
 *
 * <p>Hält Pegel und Stufenzahl und feuert {@code "level"} bzw. {@code "stage"}
 * über {@link PropertyChangeSupport}. Der Pegel wird bewusst nur bei einer
 * <b>merklichen</b> Änderung gemeldet ({@value #EPS}), damit ein 60-Hz-Ladevorgang
 * die Listener nicht mit Rundungsrauschen flutet.</p>
 *
 * <p>JavaBean-tauglich: public no-arg Konstruktor, Getter/Setter.</p>
 *
 * @author com.dan
 */
public class DefaultFChargeModel implements FChargeModel {

    /** Schwelle, ab der eine Pegeländerung gemeldet wird. */
    public static final double EPS = 0.0005;

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private double level = 0.0;
    private int stages = 1;
    private int currentStage = 0;

    public DefaultFChargeModel() { }

    public DefaultFChargeModel(int stages) {
        setStages(stages);
    }

    // ============================================================== Pegel

    @Override
    public double getLevel() {
        return level;
    }

    @Override
    public void setLevel(double v) {
        double next = v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
        if (Math.abs(next - level) < EPS && next != 0.0 && next != 1.0) {
            level = next;   // still übernehmen, aber nicht melden
            return;
        }
        double old = level;
        level = next;
        if (old != next) pcs.firePropertyChange("level", old, next);
        updateStage();
    }

    // ============================================================== Stufen

    @Override
    public int getStages() {
        return stages;
    }

    @Override
    public void setStages(int n) {
        int next = Math.max(1, Math.min(12, n));
        if (next == stages) return;
        int old = stages;
        stages = next;
        pcs.firePropertyChange("stages", old, next);
        updateStage();
    }

    @Override
    public int getCurrentStage() {
        return currentStage;
    }

    @Override
    public double levelOfStage(int stage) {
        int s = Math.max(0, Math.min(stages, stage));
        return (double) s / stages;
    }

    private void updateStage() {
        // Kleine Toleranz, damit 3 * (1/3) sicher als Stufe 3 zählt.
        int next = (int) Math.floor(level * stages + 1e-9);
        if (next > stages) next = stages;
        if (next < 0) next = 0;
        if (next != currentStage) {
            int old = currentStage;
            currentStage = next;
            pcs.firePropertyChange("stage", old, next);
        }
    }

    // ============================================================== Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.removePropertyChangeListener(l);
    }

    // ============================================================== Bequemlichkeit

    /** Lädt um {@code delta} auf (negativ = entladen) und klemmt auf [0,1]. */
    public void addLevel(double delta) {
        setLevel(level + delta);
    }

    /** Setzt den Pegel exakt auf den Beginn von {@code stage}. */
    public void snapToStage(int stage) {
        setLevel(levelOfStage(stage));
    }

    /** Vollständig entladen. */
    public void clear() {
        setLevel(0.0);
    }

    @Override
    public String toString() {
        return "DefaultFChargeModel[level=" + String.format("%.3f", level)
                + ", stage=" + currentStage + "/" + stages + "]";
    }
}
