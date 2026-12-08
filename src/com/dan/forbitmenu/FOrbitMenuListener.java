package com.dan.forbitmenu;

/**
 * Ereignisse eines {@link FOrbitMenu}.
 *
 * <p>Alle Callbacks laufen auf dem EDT.</p>
 *
 * @author com.dan
 */
public interface FOrbitMenuListener {

    /** Ein Blatt-Item wurde ausgewählt (Item ohne Kinder). */
    void itemSelected(FOrbitMenu menu, FOrbitItem item);

    /** Das Menü hat begonnen, sich zu öffnen. */
    void menuOpened(FOrbitMenu menu);

    /** Das Menü hat begonnen, sich zu schließen. */
    void menuClosed(FOrbitMenu menu);

    /**
     * Die angezeigte Ebene hat gewechselt.
     *
     * @param parent das Item, dessen Kinder jetzt gezeigt werden,
     *               oder {@code null} für die Wurzelebene
     * @param depth  Tiefe der neuen Ebene (0 = Wurzel)
     */
    void levelChanged(FOrbitMenu menu, FOrbitItem parent, int depth);

    /**
     * Bequeme Basisklasse &mdash; überschreibt nur, was gebraucht wird.
     */
    class Adapter implements FOrbitMenuListener {
        @Override public void itemSelected(FOrbitMenu menu, FOrbitItem item) { }
        @Override public void menuOpened(FOrbitMenu menu) { }
        @Override public void menuClosed(FOrbitMenu menu) { }
        @Override public void levelChanged(FOrbitMenu menu, FOrbitItem parent, int depth) { }
    }
}
