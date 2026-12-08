package com.dan.fganttchart;

import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.util.List;

/**
 * Datenvertrag des FGanttChart: geordnete Aufgabenliste plus Titel.
 * Zeitfenster wird aus den Tasks abgeleitet (oder explizit gesetzt).
 */
public interface FGanttChartModel {

    String getTitle();

    List<FGanttTask> getTasks();

    int getTaskCount();

    FGanttTask getTask(int index);

    FGanttTask findTask(long id);

    /** Frühestes Startdatum aller Tasks (oder null bei leerem Model). */
    LocalDate getRangeStart();

    /** Spätestes Enddatum aller Tasks (oder null bei leerem Model). */
    LocalDate getRangeEnd();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
