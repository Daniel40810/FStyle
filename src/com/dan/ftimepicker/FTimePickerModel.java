package com.dan.ftimepicker;

import java.beans.PropertyChangeListener;
import java.time.LocalTime;

/**
 * Datenvertrag fuer {@link FTimePicker}. Die Komponente rendert und
 * validiert ausschliesslich gegen dieses Model — analog zu
 * {@code FDatePickerModel} in {@code com.dan.fdatepicker}, damit sich beide
 * spaeter leicht zu einem FDateTimePicker kombinieren lassen.
 *
 * <p>Property-Namen fuer {@code PropertyChangeListener}:
 * {@code "time"}, {@code "minTime"}, {@code "maxTime"}.</p>
 */
public interface FTimePickerModel {

    /** @return die aktuell gewaehlte Uhrzeit, oder {@code null} wenn keine Auswahl getroffen wurde */
    LocalTime getTime();

    /**
     * Setzt die gewaehlte Uhrzeit. {@code null} loescht die Auswahl.
     * Liegt die Zeit ausserhalb von [{@link #getMinTime()}, {@link #getMaxTime()}],
     * wird sie auf den naechstgelegenen erlaubten Wert geklemmt.
     */
    void setTime(LocalTime time);

    /** @return untere Schranke, {@code null} = unbegrenzt */
    LocalTime getMinTime();

    /** @return obere Schranke, {@code null} = unbegrenzt */
    LocalTime getMaxTime();

    /** Setzt beide Schranken in einem Aufruf (eine einzige Benachrichtigung). */
    void setTimeRange(LocalTime min, LocalTime max);

    /** @return {@code true} wenn {@code time} innerhalb der erlaubten Spanne liegt */
    boolean isInRange(LocalTime time);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
