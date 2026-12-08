package com.dan.fganttchart;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mutable Default-Implementierung des {@link FGanttChartModel}.
 * Aenderungen feuern "tasks"; das Zeitfenster wird bei Bedarf aus den
 * Tasks abgeleitet, kann aber via {@link #setRange} ueberschrieben werden.
 */
public class DefaultFGanttChartModel implements FGanttChartModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FGanttTask> tasks = new ArrayList<FGanttTask>();
    private String title = "Projektplan";

    private LocalDate rangeStartOverride;
    private LocalDate rangeEndOverride;

    public DefaultFGanttChartModel() {
    }

    public DefaultFGanttChartModel(String title) {
        if (title != null) {
            this.title = title;
        }
    }

    public void addTask(FGanttTask task) {
        if (task != null) {
            tasks.add(task);
            pcs.firePropertyChange("tasks", null, task);
        }
    }

    public void removeTask(long id) {
        FGanttTask t = findTask(id);
        if (t != null) {
            tasks.remove(t);
            pcs.firePropertyChange("tasks", t, null);
        }
    }

    public void clear() {
        if (!tasks.isEmpty()) {
            tasks.clear();
            pcs.firePropertyChange("tasks", null, null);
        }
    }

    /** Nach Bulk-Aenderungen an Task-Feldern manuell Neuzeichnung anstossen. */
    public void fireDataChanged() {
        pcs.firePropertyChange("tasks", null, tasks);
    }

    public void setTitle(String t) {
        String old = this.title;
        this.title = (t == null ? "" : t);
        pcs.firePropertyChange("title", old, this.title);
    }

    /** Erzwingt ein festes Zeitfenster (null,null = automatisch aus Tasks). */
    public void setRange(LocalDate start, LocalDate end) {
        this.rangeStartOverride = start;
        this.rangeEndOverride = end;
        pcs.firePropertyChange("tasks", null, tasks);
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public List<FGanttTask> getTasks() {
        return Collections.unmodifiableList(tasks);
    }

    @Override
    public int getTaskCount() {
        return tasks.size();
    }

    @Override
    public FGanttTask getTask(int index) {
        return tasks.get(index);
    }

    @Override
    public FGanttTask findTask(long id) {
        for (FGanttTask t : tasks) {
            if (t.getId() == id) {
                return t;
            }
        }
        return null;
    }

    @Override
    public LocalDate getRangeStart() {
        if (rangeStartOverride != null) {
            return rangeStartOverride;
        }
        LocalDate min = null;
        for (FGanttTask t : tasks) {
            if (t.getStart() != null && (min == null || t.getStart().isBefore(min))) {
                min = t.getStart();
            }
        }
        return min;
    }

    @Override
    public LocalDate getRangeEnd() {
        if (rangeEndOverride != null) {
            return rangeEndOverride;
        }
        LocalDate max = null;
        for (FGanttTask t : tasks) {
            if (t.getEnd() != null && (max == null || t.getEnd().isAfter(max))) {
                max = t.getEnd();
            }
        }
        return max;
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
