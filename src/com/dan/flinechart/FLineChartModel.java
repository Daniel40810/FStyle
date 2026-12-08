package com.dan.flinechart;

import java.util.List;

/**
 * Model-Interface fuer FLineChart.
 */
public interface FLineChartModel {
    List<FLineChartSeries> getSeries();
    String[]               getCategoryNames();
    String                 getTitle();
    double                 getMaxValue();
    double                 getMinValue();
}
