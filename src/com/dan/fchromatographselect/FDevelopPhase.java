package com.dan.fchromatographselect;

/**
 * Animationsphasen einer {@link FChromatographSelect}-Auswahl.
 *
 * <p>Der Phasenautomat folgt dem Ablauf einer Dünnschichtchromatographie:
 * {@code CLOSED → DEVELOPING → DEVELOPED → ELUTING → CLOSING → CLOSED}.
 * Ein Abbruch ({@code ESC}, Klick ins Leere) springt aus {@link #DEVELOPING}
 * oder {@link #DEVELOPED} direkt nach {@link #CLOSING}.</p>
 *
 * @author com.dan
 */
public enum FDevelopPhase {

    /** Geschlossen &mdash; nur das Glasfeld ist sichtbar. */
    CLOSED,

    /** Die Laufmittelfront steigt, die Banden trennen sich auf. */
    DEVELOPING,

    /** Entwicklung fertig: Hover, Filter und Tastatur sind aktiv. */
    DEVELOPED,

    /** Eine Bande wurde gewählt und wird zur Basislinie hin eluiert. */
    ELUTING,

    /** Die Säulen laufen leer, der Schleier blendet aus. */
    CLOSING
}
