package com.dan.fchromatograph;

/**
 * Ereignisse des {@link FChromatograph}.
 *
 * <p>Alle Callbacks laufen auf dem EDT.</p>
 *
 * @author com.dan
 */
public interface FChromatographListener {

    /** Die Spannung wurde angelegt, der Lauf beginnt. */
    void runStarted(FChromatograph gel);

    /** Der Lauf hat die Phase gewechselt. */
    void phaseChanged(FChromatograph gel, FRunPhase from, FRunPhase to);

    /** Färbung abgeschlossen &mdash; alle Banden stehen. */
    void runFinished(FChromatograph gel);

    /**
     * Eine Bande wurde angeklickt.
     *
     * @param lane  Spur, {@code -1} wenn die Auswahl aufgehoben wurde
     * @param index Bandenindex innerhalb der Spur, {@code -1} bei Aufhebung
     * @param band  gewählte Bande oder {@code null}
     */
    void bandSelected(FChromatograph gel, int lane, int index, FGelBand band);

    /** Bequeme Basisklasse &mdash; überschreibt nur, was gebraucht wird. */
    class Adapter implements FChromatographListener {
        @Override public void runStarted(FChromatograph g) { }
        @Override public void phaseChanged(FChromatograph g, FRunPhase f, FRunPhase t) { }
        @Override public void runFinished(FChromatograph g) { }
        @Override public void bandSelected(FChromatograph g, int l, int i, FGelBand b) { }
    }
}
