package com.dan.ftimeline;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class DefaultFTimelineModel implements FTimelineModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FTimelineEvent> events = new ArrayList<>();
    private String title;
    private LocalDate rangeStartOverride;
    private LocalDate rangeEndOverride;

    public DefaultFTimelineModel() { this("Timeline"); }
    public DefaultFTimelineModel(String title) { this.title = title; }

    public void addEvent(FTimelineEvent e) {
        events.add(e);
        pcs.firePropertyChange("data", null, e);
    }

    public void removeEvent(long id) {
        events.removeIf(e -> e.getId() == id);
        pcs.firePropertyChange("data", null, id);
    }

    public void clear() {
        events.clear();
        pcs.firePropertyChange("data", null, null);
    }

    /** Nach externer Mutation eines FTimelineEvent (Datum/Kategorie geändert) aufrufen. */
    public void fireDataChanged() { pcs.firePropertyChange("data", null, null); }

    public void setTitle(String title) { this.title = title; pcs.firePropertyChange("title", null, title); }

    /** Überschreibt den automatisch aus den Ereignissen berechneten Anzeigebereich. */
    public void setRange(LocalDate start, LocalDate end) {
        this.rangeStartOverride = start;
        this.rangeEndOverride = end;
        pcs.firePropertyChange("range", null, null);
    }

    @Override public String getTitle() { return title; }

    @Override public List<FTimelineEvent> getEvents() {
        List<FTimelineEvent> sorted = new ArrayList<>(events);
        sorted.sort(Comparator.comparing(FTimelineEvent::getDate));
        return sorted;
    }

    @Override public int getEventCount() { return events.size(); }

    @Override public FTimelineEvent getEvent(int index) { return getEvents().get(index); }

    @Override public FTimelineEvent findEvent(long id) {
        for (FTimelineEvent e : events) if (e.getId() == id) return e;
        return null;
    }

    @Override public LocalDate getRangeStart() {
        if (rangeStartOverride != null) return rangeStartOverride;
        LocalDate min = null;
        for (FTimelineEvent e : events) if (min == null || e.getDate().isBefore(min)) min = e.getDate();
        return min != null ? min : LocalDate.now().minusMonths(1);
    }

    @Override public LocalDate getRangeEnd() {
        if (rangeEndOverride != null) return rangeEndOverride;
        LocalDate max = null;
        for (FTimelineEvent e : events) {
            LocalDate d = e.isPeriod() ? e.getEndDate() : e.getDate();
            if (max == null || d.isAfter(max)) max = d;
        }
        return max != null ? max : LocalDate.now().plusMonths(1);
    }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) { pcs.addPropertyChangeListener(l); }
    @Override public void removePropertyChangeListener(PropertyChangeListener l) { pcs.removePropertyChangeListener(l); }
}
