package com.dan.fdatepicker;

import java.beans.PropertyChangeListener;
import java.time.LocalDate;

/**
 * Datenvertrag fuer {@link FDatePicker}. Die Komponente rendert und
 * validiert ausschliesslich gegen dieses Model.
 *
 * <p>Property-Namen fuer {@code PropertyChangeListener}:
 * {@code "selectedDate"}, {@code "minDate"}, {@code "maxDate"}.</p>
 */
public interface FDatePickerModel {

    /**
     * @return das aktuell ausgewaehlte Datum, oder {@code null} wenn keine
     *         Auswahl getroffen wurde
     */
    LocalDate getSelectedDate();

    /**
     * Setzt das ausgewaehlte Datum. {@code null} loescht die Auswahl.
     * Liegt das Datum ausserhalb von [{@link #getMinDate()}, {@link #getMaxDate()}],
     * wird die Auswahl auf den naechstgelegenen erlaubten Wert geklemmt.
     */
    void setSelectedDate(LocalDate date);

    /** @return untere Schranke, {@code null} = unbegrenzt */
    LocalDate getMinDate();

    /** @return obere Schranke, {@code null} = unbegrenzt */
    LocalDate getMaxDate();

    /** Setzt beide Schranken in einem Aufruf (eine einzige Benachrichtigung). */
    void setDateRange(LocalDate min, LocalDate max);

    /** @return {@code true} wenn {@code date} innerhalb der erlaubten Spanne liegt */
    boolean isInRange(LocalDate date);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
