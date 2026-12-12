package com.dan.fpiechart;

/**
 * Hoert auf Klicks in einem {@link FPieChart}.
 *
 * <p>Gemeldet werden nur Klicks des Benutzers, nicht
 * {@link FPieChart#setSelectedIndex(int)}: So lassen sich Diagramm und Tabelle
 * koppeln, ohne dass sie sich gegenseitig aufschaukeln.</p>
 *
 * @author com.dan
 */
public interface FPieChartListener {

    /**
     * Der Benutzer hat ein Segment gewaehlt oder die Auswahl aufgehoben.
     *
     * @param source das Diagramm
     * @param index  das gewaehlte Segment; -1, wenn der Klick ins Leere ging
     */
    void sliceSelected(FPieChart source, int index);
}
