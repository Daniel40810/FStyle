package com.dan.fdatepicker;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalDate;

/**
 * Standard-Implementierung von {@link FDatePickerModel}. Haelt Auswahl und
 * Gueltigkeitsbereich, klemmt eingehende Werte automatisch auf den erlaubten
 * Bereich und benachrichtigt Listener ueber {@link PropertyChangeSupport}.
 */
public class DefaultFDatePickerModel implements FDatePickerModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private LocalDate selectedDate;
    private LocalDate minDate;
    private LocalDate maxDate;

    public DefaultFDatePickerModel() {
    }

    public DefaultFDatePickerModel(LocalDate initialDate) {
        this.selectedDate = initialDate;
    }

    @Override
    public LocalDate getSelectedDate() {
        return selectedDate;
    }

    @Override
    public void setSelectedDate(LocalDate date) {
        LocalDate clamped = clamp(date);
        LocalDate old = this.selectedDate;
        if (java.util.Objects.equals(old, clamped)) {
            return;
        }
        this.selectedDate = clamped;
        pcs.firePropertyChange("selectedDate", old, clamped);
    }

    @Override
    public LocalDate getMinDate() {
        return minDate;
    }

    @Override
    public LocalDate getMaxDate() {
        return maxDate;
    }

    @Override
    public void setDateRange(LocalDate min, LocalDate max) {
        if (min != null && max != null && min.isAfter(max)) {
            throw new IllegalArgumentException("minDate liegt nach maxDate: " + min + " > " + max);
        }
        LocalDate oldMin = this.minDate;
        LocalDate oldMax = this.maxDate;
        this.minDate = min;
        this.maxDate = max;

        boolean changed = !java.util.Objects.equals(oldMin, min) || !java.util.Objects.equals(oldMax, max);
        if (changed) {
            pcs.firePropertyChange("minDate", oldMin, min);
            pcs.firePropertyChange("maxDate", oldMax, max);
        }

        // Bestehende Auswahl ggf. in den neuen Bereich klemmen.
        if (selectedDate != null) {
            setSelectedDate(selectedDate);
        }
    }

    @Override
    public boolean isInRange(LocalDate date) {
        if (date == null) {
            return false;
        }
        if (minDate != null && date.isBefore(minDate)) {
            return false;
        }
        if (maxDate != null && date.isAfter(maxDate)) {
            return false;
        }
        return true;
    }

    private LocalDate clamp(LocalDate date) {
        if (date == null) {
            return null;
        }
        LocalDate result = date;
        if (minDate != null && result.isBefore(minDate)) {
            result = minDate;
        }
        if (maxDate != null && result.isAfter(maxDate)) {
            result = maxDate;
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
