package com.dan.fganttchart;

/**
 * Granularitaet der Zeitachse. Bestimmt die Spaltenbreite und die
 * Beschriftung der Kopfzeile im FGanttChart.
 */
public enum FGanttTimeScale {

    DAYS("Tage"),
    WEEKS("Wochen"),
    MONTHS("Monate");

    private final String label;

    FGanttTimeScale(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
