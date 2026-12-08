package com.dan.fbarchart;

import java.util.List;

/**
 * Model-Interface für FBarChart.
 * Implementiere dieses Interface oder nutze DefaultFBarChartModel.
 */
public interface FBarChartModel {

    /** Alle Datasets (je einer pro Balkengruppe / Farbe). */
    List<FBarChartDataset> getDatasets();

    /** Kategorienamen auf der X-Achse. */
    String[] getCategoryNames();

    /** Optionaler Titel des Modells (z.B. für ComboBox-Anzeige). */
    String getTitle();

    /** Maximaler Wert über alle Datasets (für Y-Achsen-Skalierung). */
    double getMaxValue();
}
