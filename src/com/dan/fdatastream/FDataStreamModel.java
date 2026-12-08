package com.dan.fdatastream;

/**
 * Datenvertrag für {@link FDataStream}.
 *
 * <p>Bewusst tabellenähnlich (Zeile/Spalte), damit ein bestehendes
 * {@link javax.swing.table.TableModel} über {@link FTableModelAdapter}
 * 1:1 umgehängt werden kann. Die visuelle Zuordnung Spalte&nbsp;→&nbsp;Darstellung
 * passiert nicht hier, sondern über {@link FLane}.</p>
 *
 * <p><b>Row-Id:</b> {@link #getRowId(int)} liefert eine stabile Identität einer
 * Zeile. Der Animator erkennt daran, welche Kapsel beim Sortieren/Filtern wohin
 * fliegt. Wird die Standardimplementierung (Zeilenindex) verwendet, funktioniert
 * alles, aber Zeilen "tauschen" beim Sortieren optisch ihren Inhalt statt ihre
 * Position.</p>
 *
 * @author com.dan
 */
public interface FDataStreamModel {

    /** Anzahl Datensätze. */
    int getRowCount();

    /** Anzahl Datenspalten. */
    int getColumnCount();

    /** Anzeigename einer Spalte (Fallback für {@link FLane#getTitle()}). */
    String getColumnName(int column);

    /** Rohwert einer Zelle. */
    Object getValueAt(int row, int column);

    /** Registriert einen Listener für Datenänderungen. */
    void addModelListener(FDataStreamModelListener l);

    /** Entfernt einen Listener. */
    void removeModelListener(FDataStreamModelListener l);

    /**
     * Stabile Identität der Zeile. Standard: der Zeilenindex.
     * Für flüssige Sort-/Filter-Animationen einen fachlichen Schlüssel liefern.
     */
    default Object getRowId(int row) {
        return Integer.valueOf(row);
    }
}
