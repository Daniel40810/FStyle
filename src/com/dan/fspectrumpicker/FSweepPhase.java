package com.dan.fspectrumpicker;

/**
 * Animationsphasen einer {@link FSpectrumPicker}-Auswahl.
 *
 * <p>Der Phasenautomat läuft vorwärts:
 * {@code CLOSED → SWEEPING → ARMED → LOCKING → CLOSING → CLOSED}.
 * Ein Abbruch ({@code ESC}, Klick ins Leere) springt aus {@link #SWEEPING} oder
 * {@link #ARMED} direkt nach {@link #CLOSING}.</p>
 *
 * @author com.dan
 */
public enum FSweepPhase {

    /** Geschlossen &mdash; nur das Glasfeld ist sichtbar. */
    CLOSED,

    /** Der Scan-Balken läuft durch und "entdeckt" die Emissionslinien nacheinander. */
    SWEEPING,

    /** Analyse fertig: alle Linien stehen, Hover, Filter und Tastatur sind aktiv. */
    ARMED,

    /** Eine Linie wurde gewählt: Sweep rastet auf ihr ein, sie flammt auf. */
    LOCKING,

    /** Das Instrumentenfeld fährt zusammen, der Schleier blendet aus. */
    CLOSING
}
