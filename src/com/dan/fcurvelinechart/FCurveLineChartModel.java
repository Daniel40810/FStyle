package com.dan.fcurvelinechart;

import java.util.List;
import javax.swing.event.ChangeListener;

/**
 * Daten-Kontrakt fuer den {@link FCurveLineChart}.
 *
 * <p>Das Model liefert die X-Achsen-Kategorien (Beschriftungen) und die Liste
 * der Datenreihen ({@link FCurveSeries}). Aenderungen werden ueber
 * {@link ChangeListener} signalisiert &ndash; der Chart registriert sich beim
 * {@code setModel(...)} und zeichnet bzw. animiert bei jedem Change neu.</p>
 *
 * <p>Wer ein eigenes Model implementiert, ruft bei jeder Datenmutation einen
 * {@code ChangeEvent} an alle registrierten Listener. Fuer den Normalfall
 * genuegt {@link DefaultCurveLineChartModel}.</p>
 */
public interface FCurveLineChartModel {

    /** X-Achsen-Beschriftungen, in Anzeigereihenfolge (links nach rechts). */
    List<String> getCategories();

    /** Die Datenreihen des Charts. */
    List<FCurveSeries> getSeriesList();

    /** Registriert einen Listener, der bei Datenaenderungen benachrichtigt wird. */
    void addChangeListener(ChangeListener listener);

    /** Entfernt einen zuvor registrierten Listener. */
    void removeChangeListener(ChangeListener listener);
}
