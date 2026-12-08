package com.dan.ftimeline;

import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.util.List;

/** Datenvertrag für {@link FTimelineViewer} — die Komponente rendert ausschließlich hieraus. */
public interface FTimelineModel {
    String getTitle();
    List<FTimelineEvent> getEvents();
    int getEventCount();
    FTimelineEvent getEvent(int index);
    FTimelineEvent findEvent(long id);
    LocalDate getRangeStart();
    LocalDate getRangeEnd();
    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
