package com.dan.fganttplus;

import java.time.LocalDate;
import com.dan.fganttchart.FGanttTask;

/**
 * Rückmeldungen aus interaktiven Editier-Gesten von {@link FGanttPlus}
 * (Verschieben/Größe ändern per Maus, Abhängigkeitskanten anlegen/löschen).
 * Alle Callbacks feuern NACHDEM das Model bereits aktualisiert wurde.
 */
public interface FGanttPlusListener {

    /** Task wurde per Drag verschoben oder per Resize-Handle in der Dauer geändert. */
    void taskChanged(FGanttTask task, LocalDate oldStart, LocalDate oldEnd);

    /** Neue Abhängigkeit angelegt: {@code successor} hängt jetzt von {@code predecessor} ab. */
    void dependencyAdded(long predecessorId, long successorId);

    /** Abhängigkeit per Doppelklick/Entf-Taste entfernt. */
    void dependencyRemoved(long predecessorId, long successorId);
}
