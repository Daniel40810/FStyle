package com.dan.ftimeline;

import java.time.LocalDate;

public interface FTimelineViewerListener {
    void eventSelected(FTimelineEvent event);
    void eventDeselected();
    /** Feuert nach Pan/Zoom/FitToRange mit dem aktuell sichtbaren Datumsfenster. */
    void visibleRangeChanged(LocalDate visibleStart, LocalDate visibleEnd);
}
