package com.dan.fnixiecounter;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Änderbare Standard-Implementierung von {@link FNixieCounterModel}.
 *
 * @author com.dan
 */
public class DefaultFNixieCounterModel implements FNixieCounterModel {

    public static final String PROP_VALUE        = "value";
    public static final String PROP_DIGIT_COUNT   = "digitCount";
    public static final String PROP_LEADING_ZEROS = "leadingZeros";

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private long value;
    private int digitCount = 6;
    private boolean leadingZeros = true;

    public DefaultFNixieCounterModel() {
        this(0L);
    }

    public DefaultFNixieCounterModel(long initialValue) {
        this.value = initialValue;
    }

    @Override
    public long getValue() {
        return value;
    }

    @Override
    public void setValue(long value) {
        long old = this.value;
        if (old == value) return;
        this.value = value;
        pcs.firePropertyChange(PROP_VALUE, old, value);
    }

    /** Bequeme Kurzform für {@code setValue(getValue() + delta)}. */
    public void increment(long delta) {
        setValue(this.value + delta);
    }

    @Override
    public int getDigitCount() {
        return digitCount;
    }

    @Override
    public void setDigitCount(int digitCount) {
        int old = this.digitCount;
        int clamped = Math.max(1, Math.min(20, digitCount));
        if (old == clamped) return;
        this.digitCount = clamped;
        pcs.firePropertyChange(PROP_DIGIT_COUNT, old, clamped);
    }

    @Override
    public boolean isLeadingZeros() {
        return leadingZeros;
    }

    @Override
    public void setLeadingZeros(boolean leadingZeros) {
        boolean old = this.leadingZeros;
        if (old == leadingZeros) return;
        this.leadingZeros = leadingZeros;
        pcs.firePropertyChange(PROP_LEADING_ZEROS, old, leadingZeros);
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
