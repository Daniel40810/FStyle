package com.dan.fganttchart;

import java.awt.Color;

/**
 * Styler-Preset fuer FGanttChart: setzt Farb-/Anzeige-Properties in einem
 * Aufruf, ohne Model oder Timer anzufassen (Skill-Konvention 2.3).
 */
public final class FGanttChartStyler {

    public Color backgroundDark = new Color(0x10, 0x16, 0x1E);
    public Color glassRim       = new Color(140, 200, 255, 160);
    public Color todayColor     = new Color(0xFF, 0x6B, 0x4A);
    public FGanttTimeScale timeScale = FGanttTimeScale.DAYS;
    public double dayWidth = 26.0;
    public boolean showWeekends = true;
    public boolean showToday = true;
    public boolean showDependencies = true;
    public float animationSpeed = 0.16f;

    public FGanttChartStyler() {
    }

    public void apply(FGanttChart chart) {
        chart.setBackgroundDark(backgroundDark);
        chart.setGlassRim(glassRim);
        chart.setTodayColor(todayColor);
        chart.setTimeScale(timeScale);
        chart.setDayWidth(dayWidth);
        chart.setShowWeekends(showWeekends);
        chart.setShowToday(showToday);
        chart.setShowDependencies(showDependencies);
        chart.setAnimationSpeed(animationSpeed);
    }

    /** Laboratory Dark (Standard). */
    public static FGanttChartStyler laboratoryDark() {
        return new FGanttChartStyler();
    }

    /** Kompakte Wochen-Ansicht fuer lange Projekte. */
    public static FGanttChartStyler compactWeeks() {
        FGanttChartStyler s = new FGanttChartStyler();
        s.timeScale = FGanttTimeScale.WEEKS;
        s.dayWidth = 30.0;
        return s;
    }

    /** Roadmap-Ansicht in Monaten. */
    public static FGanttChartStyler roadmap() {
        FGanttChartStyler s = new FGanttChartStyler();
        s.timeScale = FGanttTimeScale.MONTHS;
        s.dayWidth = 34.0;
        s.showWeekends = false;
        return s;
    }
}
