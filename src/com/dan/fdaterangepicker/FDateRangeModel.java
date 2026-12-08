package com.dan.fdaterangepicker;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalDate;

/** Datenmodell für {@link FDateRangepicker}: Start- und Enddatum eines Zeitbereichs. */
public interface FDateRangeModel {

    LocalDate getStartDate();

    LocalDate getEndDate();

    /** Setzt beide Grenzen in einem Aufruf (ein einziges Änderungsereignis). */
    void setRange(LocalDate start, LocalDate end);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);

    class DefaultFDateRangeModel implements FDateRangeModel {

        private LocalDate start;
        private LocalDate end;
        private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

        public DefaultFDateRangeModel() {
        }

        public DefaultFDateRangeModel(LocalDate start, LocalDate end) {
            this.start = start;
            this.end = end;
        }

        @Override
        public LocalDate getStartDate() {
            return start;
        }

        @Override
        public LocalDate getEndDate() {
            return end;
        }

        @Override
        public void setRange(LocalDate newStart, LocalDate newEnd) {
            LocalDate oldStart = start;
            LocalDate oldEnd = end;
            start = newStart;
            end = newEnd;
            pcs.firePropertyChange("range", oldStart == null && oldEnd == null,
                    new Object[]{start, end});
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
}
