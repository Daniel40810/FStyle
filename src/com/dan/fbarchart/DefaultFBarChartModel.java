package com.dan.fbarchart;

import java.util.ArrayList;
import java.util.List;

/**
 * Standard-Implementierung von FBarChartModel.
 * Datasets können dynamisch hinzugefügt und entfernt werden.
 *
 * Beispiel:
 *   DefaultFBarChartModel model = new DefaultFBarChartModel("Quartalszahlen",
 *       new String[]{"Q1","Q2","Q3","Q4"});
 *   model.addDataset(new FBarChartDataset("Umsatz", Color.CYAN, new double[]{12,18,15,22}));
 *   chart.setModel(model);
 */
public class DefaultFBarChartModel implements FBarChartModel {

    private String title;
    private String[] categoryNames;
    private final List<FBarChartDataset> datasets = new ArrayList<>();

    public DefaultFBarChartModel(String title, String[] categoryNames) {
        this.title         = title;
        this.categoryNames = categoryNames != null ? categoryNames.clone() : new String[0];
    }

    public void addDataset(FBarChartDataset ds) {
        if (ds != null) datasets.add(ds);
    }

    public void removeDataset(FBarChartDataset ds) {
        datasets.remove(ds);
    }

    public void removeDataset(int index) {
        if (index >= 0 && index < datasets.size()) datasets.remove(index);
    }

    public void clearDatasets() { datasets.clear(); }

    @Override public List<FBarChartDataset> getDatasets() { return datasets; }

    @Override public String[] getCategoryNames() { return categoryNames.clone(); }

    public void setCategoryNames(String[] names) {
        this.categoryNames = names != null ? names.clone() : new String[0];
    }

    @Override public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    @Override
    public double getMaxValue() {
        double max = 0;
        for (FBarChartDataset ds : datasets) {
            for (int i = 0; i < ds.getValueCount(); i++) {
                max = Math.max(max, ds.getValue(i));
            }
        }
        return max == 0 ? 1 : max;
    }
}
