package com.dan.fganttchart;

import java.awt.Color;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Eine Aufgabe (Zeile) im FGanttChart. Zeitspanne ueber {@link LocalDate}
 * (Start inklusive, Ende inklusive). Ein Meilenstein hat start==end und
 * {@link FTaskStatus#MILESTONE}.
 *
 * Abhaengigkeiten werden ueber Task-IDs referenziert (Finish-to-Start),
 * damit das Model Verbindungslinien zeichnen kann.
 */
public final class FGanttTask {

    private final long id;
    private String name;
    private LocalDate start;
    private LocalDate end;
    private double progress;              // 0.0 .. 1.0
    private FTaskStatus status = FTaskStatus.PLANNED;
    private int lane;                     // Einrueck-/Gruppierungsebene (0 = Wurzel)
    private Color colorOverride;          // null = Status-Farbe verwenden
    private final List<Long> dependencies = new ArrayList<Long>();

    public FGanttTask(long id, String name, LocalDate start, LocalDate end) {
        this.id = id;
        this.name = name == null ? "" : name;
        this.start = start;
        this.end = end;
        if (start != null && end != null && end.isBefore(start)) {
            this.end = start;
        }
    }

    /** Meilenstein an einem einzigen Datum. */
    public static FGanttTask milestone(long id, String name, LocalDate date) {
        FGanttTask t = new FGanttTask(id, name, date, date);
        t.setStatus(FTaskStatus.MILESTONE);
        return t;
    }

    public long getId()                    { return id; }

    public String getName()                { return name; }
    public void setName(String n)          { this.name = n == null ? "" : n; }

    public LocalDate getStart()            { return start; }
    public void setStart(LocalDate s)      { this.start = s; }

    public LocalDate getEnd()              { return end; }
    public void setEnd(LocalDate e)        { this.end = e; }

    public double getProgress()            { return progress; }
    public void setProgress(double p)      { this.progress = Math.max(0.0, Math.min(1.0, p)); }

    public FTaskStatus getStatus()         { return status; }
    public void setStatus(FTaskStatus s)   { if (s != null) this.status = s; }

    public int getLane()                   { return lane; }
    public void setLane(int l)             { this.lane = Math.max(0, l); }

    public Color getColorOverride()        { return colorOverride; }
    public void setColorOverride(Color c)  { this.colorOverride = c; }

    public boolean isMilestone() {
        return status == FTaskStatus.MILESTONE
                || (start != null && start.equals(end));
    }

    public void addDependency(long taskId)     { dependencies.add(taskId); }
    public List<Long> getDependencies()        { return Collections.unmodifiableList(dependencies); }

    /** Dauer in Tagen (inkl. Endtag, mind. 1). */
    public long getDurationDays() {
        if (start == null || end == null) {
            return 1;
        }
        return Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1);
    }

    @Override
    public String toString() {
        return "FGanttTask{id=" + id + ", '" + name + "', " + start + ".." + end
                + ", " + status + ", " + Math.round(progress * 100) + "%}";
    }
}
