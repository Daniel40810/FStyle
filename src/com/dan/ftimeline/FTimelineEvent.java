package com.dan.ftimeline;

import java.awt.Color;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Ein Ereignis auf der Zeitachse — entweder ein Zeitpunkt (nur {@code date} gesetzt,
 * z. B. Release, Vorfall) oder ein Zeitraum/eine Ära ({@code endDate} zusätzlich gesetzt,
 * z. B. Projektphase oder eine Gültigkeitsperiode aus {@code CA_GEOM_COLOR.valid_from/valid_to}).
 */
public final class FTimelineEvent {

    private final long id;
    private String label;
    private LocalDate date;
    private LocalDate endDate;
    private FEventCategory category;
    private String description;
    private Color colorOverride;

    /** Zeitpunkt-Ereignis. */
    public FTimelineEvent(long id, String label, LocalDate date) {
        this.id = id;
        this.label = label;
        this.date = date;
        this.category = FEventCategory.INFO;
    }

    /** Zeitraum-Ereignis (Ära/Periode/Gültigkeitsfenster). */
    public static FTimelineEvent period(long id, String label, LocalDate start, LocalDate end) {
        FTimelineEvent e = new FTimelineEvent(id, label, start);
        e.endDate = end;
        return e;
    }

    public long getId() { return id; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public FEventCategory getCategory() { return category; }
    public void setCategory(FEventCategory category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Color getColorOverride() { return colorOverride; }
    public void setColorOverride(Color colorOverride) { this.colorOverride = colorOverride; }

    public boolean isPeriod() { return endDate != null; }

    public long getDurationDays() {
        if (date == null) return 0;
        LocalDate end = endDate != null ? endDate : date;
        return ChronoUnit.DAYS.between(date, end);
    }

    @Override public String toString() {
        return "FTimelineEvent{" + id + ", " + label + ", " + date + (endDate != null ? "→" + endDate : "") + "}";
    }
}
