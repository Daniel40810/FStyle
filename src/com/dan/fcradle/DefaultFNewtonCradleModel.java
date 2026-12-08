package com.dan.fcradle;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Standard-Implementierung von {@link FNewtonCradleModel}.
 * <p>
 * Hält die Kugeln in einer Liste und meldet Strukturänderungen über
 * {@link PropertyChangeSupport}. Beim Vergrößern der Reihe werden neue Kugeln
 * in Ruhelage ergänzt, beim Verkleinern die überzähligen entfernt — bestehende
 * Auslenkungen bleiben also erhalten.
 *
 * @author com.dan
 */
public class DefaultFNewtonCradleModel implements FNewtonCradleModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FCradleBall> balls = new ArrayList<FCradleBall>();
    private FCradlePreset preset = FCradlePreset.LABORATORY_DARK;

    /** Erzeugt ein Model mit fünf Kugeln im Standard-Farbschema. */
    public DefaultFNewtonCradleModel() {
        this(5);
    }

    /**
     * @param count gewünschte Kugelanzahl (wird auf 2..12 begrenzt)
     */
    public DefaultFNewtonCradleModel(int count) {
        setBallCount(count);
    }

    @Override
    public int getBallCount() {
        return balls.size();
    }

    @Override
    public void setBallCount(int count) {
        int n = Math.max(2, Math.min(12, count));
        int old = balls.size();
        if (n == old) return;

        while (balls.size() > n) {
            balls.remove(balls.size() - 1);
        }
        while (balls.size() < n) {
            balls.add(new FCradleBall());
        }
        recolor();
        pcs.firePropertyChange(PROP_BALL_COUNT, old, n);
    }

    @Override
    public FCradleBall getBall(int index) {
        return balls.get(index);
    }

    @Override
    public void applyPreset(FCradlePreset p) {
        if (p == null) return;
        FCradlePreset old = this.preset;
        this.preset = p;
        recolor();
        pcs.firePropertyChange(PROP_PRESET, old, p);
    }

    /** @return das aktuell gesetzte Farbschema. */
    public FCradlePreset getPreset() {
        return preset;
    }

    @Override
    public void resetAll() {
        for (int i = 0; i < balls.size(); i++) {
            balls.get(i).rest();
        }
    }

    /** Weist allen Kugeln die Farbe aus dem aktuellen Preset zu. */
    private void recolor() {
        int n = balls.size();
        for (int i = 0; i < n; i++) {
            balls.get(i).color = preset.getBallColor(i, n);
        }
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
