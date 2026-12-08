package com.dan.ftimeline;

import java.awt.Color;

/** Wiederverwendbares Aussehens-Preset für {@link FTimelineViewer}. Mutiert kein Model. */
public final class FTimelineViewerStyler {

    public Color backgroundDark;
    public Color axisColor;
    public Color todayColor;
    public double pixelsPerDay = 6;
    public int laneHeight = 26;
    public boolean showToday = true;
    public boolean showLegend = true;

    public FTimelineViewerStyler() { }

    public void apply(FTimelineViewer v) {
        if (backgroundDark != null) v.setBackgroundDark(backgroundDark);
        if (axisColor != null) v.setAxisColor(axisColor);
        v.setPixelsPerDay(pixelsPerDay);
        v.setLaneHeight(laneHeight);
        v.setShowToday(showToday);
        v.setShowLegend(showLegend);
    }

    /** Standard-Look, mittlere Zoomstufe (Tage gut lesbar). */
    public static FTimelineViewerStyler laboratoryDark() { return new FTimelineViewerStyler(); }

    /** Projekt-Historie: kompaktere Lanes, weiter herausgezoomt für Monate/Jahre Verlauf. */
    public static FTimelineViewerStyler projectHistory() {
        FTimelineViewerStyler s = new FTimelineViewerStyler();
        s.pixelsPerDay = 2.2;
        s.laneHeight = 22;
        return s;
    }

    /** GIS-Temporal: großzügigere Lanes für Gültigkeitszeiträume (CA_GEOM_COLOR valid_from/valid_to). */
    public static FTimelineViewerStyler gisTemporal() {
        FTimelineViewerStyler s = new FTimelineViewerStyler();
        s.pixelsPerDay = 4;
        s.laneHeight = 30;
        s.showLegend = true;
        return s;
    }
}
