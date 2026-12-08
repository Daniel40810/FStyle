package com.dan.fpiechart;

import java.util.List;

/**
 * Model-Interface fuer FPieChart.
 */
public interface FPieChartModel {
    List<FPieChartSlice> getSlices();
    String getTitle();
    double getTotal();
}
