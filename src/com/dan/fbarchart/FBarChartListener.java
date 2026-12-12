package com.dan.fbarchart;

/**
 * Hört auf Klicks in einem {@link FBarChart}.
 *
 * <p>Gemeldet werden nur Klicks des Benutzers, nicht
 * {@link FBarChart#setSelectedCategory(int)}: So lassen sich Diagramm und
 * Tabelle koppeln, ohne dass sie sich gegenseitig aufschaukeln.</p>
 *
 * @author com.dan
 */
public interface FBarChartListener {

    /**
     * Der Benutzer hat eine Kategorie gewählt oder die Auswahl aufgehoben.
     *
     * @param source        das Diagramm
     * @param datasetIndex  der getroffene Datensatz; -1, wenn der Klick neben die Balken ging
     * @param categoryIndex die gewählte Kategorie; -1, wenn der Klick ins Leere ging
     */
    void barSelected(FBarChart source, int datasetIndex, int categoryIndex);
}
