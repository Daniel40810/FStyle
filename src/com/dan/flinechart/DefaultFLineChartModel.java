package com.dan.flinechart;

import java.util.ArrayList;
import java.util.List;

/**
 * Standard-Implementierung von FLineChartModel.
 *
 * Beispiel:
 *   DefaultFLineChartModel m = new DefaultFLineChartModel("Temperatur",
 *       new String[]{"Jan","Feb","Mär"});
 *   m.addSeries(new FLineChartSeries("Berlin", Color.CYAN, new double[]{0.5,1.8,5.6}));
 *   chart.setModel(m);
 */
public class DefaultFLineChartModel implements FLineChartModel {

    private String   title;
    private String[] categoryNames;
    private final List<FLineChartSeries> series = new ArrayList<>();
    private boolean autoMinZero = true;  // Min immer bei 0 verankern wenn alle Werte >= 0

    public DefaultFLineChartModel(String title, String[] categoryNames) {
        this.title         = title;
        this.categoryNames = categoryNames != null ? categoryNames.clone() : new String[0];
    }

    public void addSeries(FLineChartSeries s)    { if (s != null) series.add(s); }
    public void removeSeries(FLineChartSeries s)  { series.remove(s); }
    public void removeSeries(int i)               { if (i >= 0 && i < series.size()) series.remove(i); }
    public void clearSeries()                      { series.clear(); }

    @Override public List<FLineChartSeries> getSeries()       { return series; }
    @Override public String[]               getCategoryNames(){ return categoryNames.clone(); }
    @Override public String                 getTitle()        { return title; }

    public void setTitle(String t)                { this.title = t; }
    public void setCategoryNames(String[] names)  { this.categoryNames = names != null ? names.clone() : new String[0]; }
    public void setAutoMinZero(boolean b)         { this.autoMinZero = b; }

    @Override
    public double getMaxValue() {
        double max = Double.NEGATIVE_INFINITY;
        for (FLineChartSeries s : series)
            for (int i = 0; i < s.getValueCount(); i++) max = Math.max(max, s.getValue(i));
        return max == Double.NEGATIVE_INFINITY ? 1 : max;
    }

    @Override
    public double getMinValue() {
        double min = Double.POSITIVE_INFINITY;
        for (FLineChartSeries s : series)
            for (int i = 0; i < s.getValueCount(); i++) min = Math.min(min, s.getValue(i));
        if (min == Double.POSITIVE_INFINITY) return 0;
        if (autoMinZero && min >= 0) return 0;
        return min;
    }
}
