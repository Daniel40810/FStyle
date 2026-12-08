package com.dan.fdatamicroscope;

import java.util.EventListener;

/**
 * Benachrichtigungen von {@link FDataMicroscope}: Renderdurchlaeufe,
 * Zellauswahl, Hover-Wechsel, Fokus- und Vergroesserungsaenderungen sowie
 * abgeschlossene Zellteilungen.
 *
 * <p>Fuer partielle Implementierungen gibt es {@link Adapter}.</p>
 *
 * @author com.dan
 */
public interface FDataMicroscopeListener extends EventListener {

    /**
     * Nach jedem abgeschlossenen Renderdurchlauf.
     *
     * @param cellCount    gerenderte Zellen
     * @param renderMillis Dauer des Durchlaufs
     */
    void dishRendered(int cellCount, long renderMillis);

    /**
     * Eine Zelle wurde angeklickt.
     *
     * @param index Index im Model
     * @param cell  angeklickte Zelle
     */
    void cellSelected(int index, FCell cell);

    /**
     * Die Zelle unter dem Mauszeiger hat gewechselt.
     *
     * @param index Index im Model oder -1, wenn keine Zelle mehr darunter liegt
     * @param cell  Zelle oder {@code null}
     */
    void cellHovered(int index, FCell cell);

    /**
     * Fokusebene oder Vergroesserung haben sich geaendert (Mausrad, Drag oder
     * programmatisch).
     *
     * @param focusPlane    neue Fokusebene (-1 = Boden, +1 = Oberflaeche)
     * @param magnification neue Vergroesserung
     */
    void focusChanged(float focusPlane, float magnification);

    /**
     * Die Teilungsanimation einer neu eingetroffenen Zelle ist durchgelaufen.
     *
     * @param index Index im Model oder -1, wenn die Zelle zwischenzeitlich entfernt wurde
     * @param cell  die Tochterzelle
     */
    void cellDivided(int index, FCell cell);

    /** Leere Standardimplementierung zum selektiven Ueberschreiben. */
    class Adapter implements FDataMicroscopeListener {

        @Override
        public void dishRendered(int cellCount, long renderMillis) {
        }

        @Override
        public void cellSelected(int index, FCell cell) {
        }

        @Override
        public void cellHovered(int index, FCell cell) {
        }

        @Override
        public void focusChanged(float focusPlane, float magnification) {
        }

        @Override
        public void cellDivided(int index, FCell cell) {
        }
    }
}
