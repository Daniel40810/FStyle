package com.dan.fpiechart;

import java.util.ArrayList;
import java.util.List;

/**
 * Standard-Implementierung von FPieChartModel.
 *
 * Beispiel:
 *   DefaultFPieChartModel m = new DefaultFPieChartModel("Marktanteile");
 *   m.addSlice(new FPieChartSlice("Chrome", 63, new Color(0x4285F4)));
 *   chart.setModel(m);
 */
public class DefaultFPieChartModel implements FPieChartModel {

    private String title;
    private final List<FPieChartSlice> slices = new ArrayList<>();

    public DefaultFPieChartModel(String title) {
        this.title = title;
    }

    public void addSlice(FPieChartSlice s)    { if (s != null) slices.add(s); }
    public void removeSlice(FPieChartSlice s) { slices.remove(s); }
    public void removeSlice(int i)            { if (i >= 0 && i < slices.size()) slices.remove(i); }
    public void clearSlices()                 { slices.clear(); }

    @Override public List<FPieChartSlice> getSlices() { return slices; }
    @Override public String getTitle()                 { return title; }
    public void setTitle(String t)                     { this.title = t; }

    @Override
    public double getTotal() {
        double s = 0;
        for (FPieChartSlice sl : slices) s += sl.getValue();
        return s == 0 ? 1 : s;
    }
}
