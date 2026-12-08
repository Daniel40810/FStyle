package com.dan.fganttplus;

import java.awt.Color;
import com.dan.fganttchart.FGanttTimeScale;

/**
 * Wiederverwendbares Aussehens-/Verhaltens-Preset für {@link FGanttPlus}.
 * Mutiert kein Model, startet keinen Timer — setzt nur Farb-/Geometrie-/Verhaltens-Properties.
 */
public final class FGanttPlusStyler {

    public Color backgroundDark;
    public Color glassRim;
    public Color todayColor;
    public Color depLineColor;
    public Color handleColor;
    public FGanttTimeScale timeScale = FGanttTimeScale.DAYS;
    public double dayWidth = 26;
    public int rowHeight = 36;
    public boolean showWeekends = true;
    public boolean showToday = true;
    public boolean showDependencies = true;
    public boolean editable = true;
    public boolean respectDependencies = true;
    public boolean cascadeDependents = true;

    public FGanttPlusStyler() { }

    public void apply(FGanttPlus g) {
        if (backgroundDark != null) g.setBackgroundDark(backgroundDark);
        if (depLineColor != null) g.setDepLineColor(depLineColor);
        if (handleColor != null) g.setHandleColor(handleColor);
        g.setTimeScale(timeScale);
        g.setDayWidth(dayWidth);
        g.setRowHeight(rowHeight);
        g.setShowWeekends(showWeekends);
        g.setShowToday(showToday);
        g.setShowDependencies(showDependencies);
        g.setEditable(editable);
        g.setRespectDependencies(respectDependencies);
        g.setCascadeDependents(cascadeDependents);
    }

    /** Standard-Look, voll editierbar, Terminlogik aktiv (Tagesansicht). */
    public static FGanttPlusStyler laboratoryDark() {
        return new FGanttPlusStyler();
    }

    /** Grobe Wochenansicht für lange Projektpläne, weiterhin voll editierbar. */
    public static FGanttPlusStyler planning() {
        FGanttPlusStyler s = new FGanttPlusStyler();
        s.timeScale = FGanttTimeScale.WEEKS;
        s.dayWidth = 14;
        s.rowHeight = 32;
        return s;
    }

    /** Nur Betrachten: keine Drag-Interaktion, Kanten bleiben sichtbar. */
    public static FGanttPlusStyler readOnly() {
        FGanttPlusStyler s = new FGanttPlusStyler();
        s.editable = false;
        s.respectDependencies = false;
        s.cascadeDependents = false;
        return s;
    }
}
