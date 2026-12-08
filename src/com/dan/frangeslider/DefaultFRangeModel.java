package com.dan.frangeslider;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Mutable Standard-Implementierung von FRangeModel.
 *
 * Invarianten (immer erzwungen):
 *   minimum &lt;= lowValue &lt;= highValue &lt;= maximum
 *
 * Setter klemmen automatisch und wahren die Ordnung der beiden Griffe.
 */
public class DefaultFRangeModel implements FRangeModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private int minimum = 0;
    private int maximum = 100;
    private int lowValue = 20;
    private int highValue = 80;

    public DefaultFRangeModel() {
    }

    public DefaultFRangeModel(int minimum, int maximum, int lowValue, int highValue) {
        this.minimum = minimum;
        this.maximum = Math.max(minimum + 1, maximum);
        setRange(lowValue, highValue);
    }

    @Override
    public int getMinimum() {
        return minimum;
    }

    @Override
    public int getMaximum() {
        return maximum;
    }

    @Override
    public int getLowValue() {
        return lowValue;
    }

    @Override
    public int getHighValue() {
        return highValue;
    }

    @Override
    public void setLowValue(int low) {
        int clamped = clamp(low, minimum, highValue);
        if (clamped == lowValue) {
            return;
        }
        int old = lowValue;
        lowValue = clamped;
        pcs.firePropertyChange("lowValue", old, clamped);
    }

    @Override
    public void setHighValue(int high) {
        int clamped = clamp(high, lowValue, maximum);
        if (clamped == highValue) {
            return;
        }
        int old = highValue;
        highValue = clamped;
        pcs.firePropertyChange("highValue", old, clamped);
    }

    @Override
    public void setRange(int low, int high) {
        // Beide zusammen: erst grob klemmen, dann Reihenfolge sichern
        int lo = clamp(Math.min(low, high), minimum, maximum);
        int hi = clamp(Math.max(low, high), minimum, maximum);
        boolean changed = (lo != lowValue) || (hi != highValue);
        if (!changed) {
            return;
        }
        lowValue = lo;
        highValue = hi;
        // Eine Benachrichtigung fuer den kombinierten Zustand
        pcs.firePropertyChange("lowValue", null, lo);
        pcs.firePropertyChange("highValue", null, hi);
    }

    @Override
    public void setBounds(int newMin, int newMax) {
        if (newMin >= newMax) {
            throw new IllegalArgumentException("minimum (" + newMin + ") muss < maximum (" + newMax + ") sein");
        }
        int[] old = new int[]{minimum, maximum};
        minimum = newMin;
        maximum = newMax;
        lowValue = clamp(lowValue, minimum, maximum);
        highValue = clamp(highValue, lowValue, maximum);
        pcs.firePropertyChange("bounds", old, new int[]{newMin, newMax});
    }

    @Override
    public double getLowFraction() {
        return (double) (lowValue - minimum) / (double) (maximum - minimum);
    }

    @Override
    public double getHighFraction() {
        return (double) (highValue - minimum) / (double) (maximum - minimum);
    }

    private static int clamp(int v, int lo, int hi) {
        return (v < lo) ? lo : (v > hi) ? hi : v;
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
