package com.dan.fscatterchart;

/**
 * Hört auf Maus und Klicks in einem {@link FScatterChart}.
 *
 * <p>{@link #pointSelected} meldet nur Klicks des Benutzers, nicht
 * {@link FScatterChart#setSelectedPoint(int, int)}: So lassen sich Diagramm
 * und Tabelle koppeln, ohne dass sie sich gegenseitig aufschaukeln.</p>
 *
 * @author com.dan
 */
public interface FScatterChartListener {

    /** Die Maus steht über einem Punkt; -1/-1, wenn über keinem mehr. */
    void pointHovered(FScatterChart source, int series, int index);

    /** Der Benutzer hat einen Punkt gewählt; -1/-1, wenn der Klick ins Leere ging. */
    void pointSelected(FScatterChart source, int series, int index);
}
