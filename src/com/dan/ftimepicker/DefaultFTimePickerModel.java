package com.dan.ftimepicker;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Standard-Implementierung von {@link FTimePickerModel}. Haelt Auswahl und
 * Gueltigkeitsbereich, klemmt eingehende Werte automatisch auf den erlaubten
 * Bereich und benachrichtigt Listener ueber {@link PropertyChangeSupport}.
 */
public class DefaultFTimePickerModel implements FTimePickerModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private LocalTime time;
    private LocalTime minTime;
    private LocalTime maxTime;

    public DefaultFTimePickerModel() {
    }

    public DefaultFTimePickerModel(LocalTime initialTime) {
        this.time = initialTime;
    }

    @Override
    public LocalTime getTime() {
        return time;
    }

    @Override
    public void setTime(LocalTime time) {
        LocalTime clamped = clamp(time);
        LocalTime old = this.time;
        if (Objects.equals(old, clamped)) {
            return;
        }
        this.time = clamped;
        pcs.firePropertyChange("time", old, clamped);
    }

    @Override
    public LocalTime getMinTime() {
        return minTime;
    }

    @Override
    public LocalTime getMaxTime() {
        return maxTime;
    }

    @Override
    public void setTimeRange(LocalTime min, LocalTime max) {
        if (min != null && max != null && min.isAfter(max)) {
            throw new IllegalArgumentException("minTime liegt nach maxTime: " + min + " > " + max);
        }
        LocalTime oldMin = this.minTime;
        LocalTime oldMax = this.maxTime;
        this.minTime = min;
        this.maxTime = max;

        boolean changed = !Objects.equals(oldMin, min) || !Objects.equals(oldMax, max);
        if (changed) {
            pcs.firePropertyChange("minTime", oldMin, min);
            pcs.firePropertyChange("maxTime", oldMax, max);
        }

        if (time != null) {
            setTime(time);
        }
    }

    @Override
    public boolean isInRange(LocalTime t) {
        if (t == null) {
            return false;
        }
        if (minTime != null && t.isBefore(minTime)) {
            return false;
        }
        if (maxTime != null && t.isAfter(maxTime)) {
            return false;
        }
        return true;
    }

    private LocalTime clamp(LocalTime t) {
        if (t == null) {
            return null;
        }
        LocalTime result = t;
        if (minTime != null && result.isBefore(minTime)) {
            result = minTime;
        }
        if (maxTime != null && result.isAfter(maxTime)) {
            result = maxTime;
        }
        return result;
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
