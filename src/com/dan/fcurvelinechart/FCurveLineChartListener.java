package com.dan.fcurvelinechart;

/**
 * Hoert auf Klicks in einem {@link FCurveLineChart}.
 *
 * <p>Gemeldet werden nur Klicks des Benutzers, nicht
 * {@link FCurveLineChart#setSelectedCategory(int)}: So lassen sich Diagramm und
 * Tabelle koppeln, ohne dass sie sich gegenseitig aufschaukeln.</p>
 *
 * @author com.dan
 */
public interface FCurveLineChartListener {

    /**
     * Der Benutzer hat eine Kategorie gewaehlt oder die Auswahl aufgehoben.
     *
     * @param source        das Diagramm
     * @param categoryIndex die gewaehlte Kategorie; -1, wenn der Klick neben die Zeichenflaeche ging
     */
    void categorySelected(FCurveLineChart source, int categoryIndex);
}
