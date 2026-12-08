package com.dan.fcarouseldial;

/**
 * Animationsphasen einer {@link FCarouselDial}-Auswahl.
 *
 * <p>Der Automat bildet das Verhalten eines echten Präzisions-Drehschalters ab:
 * nach dem Aufziehen läuft die Scheibe in {@link #SPINNING} frei mit Trägheit
 * aus, fällt bei geringer Restdrehzahl in {@link #SETTLING} in die nächste
 * Rastung und wartet dort in {@link #IDLE} auf die nächste Eingabe.</p>
 *
 * <pre>
 * CLOSED → OPENING → IDLE ⇄ SPINNING → SETTLING → IDLE
 *                      ↓
 *                  LOCKING → CLOSING → CLOSED
 * </pre>
 *
 * @author com.dan
 */
public enum FDialPhase {

    /** Geschlossen &mdash; nur das Glasfeld ist sichtbar. */
    CLOSED,

    /** Die Scheibe fährt auf und rastet zum ersten Mal ein. */
    OPENING,

    /** Ruhezustand: eingerastet, Hover, Filter und Tastatur sind aktiv. */
    IDLE,

    /** Die Scheibe dreht frei &mdash; gezogen, geschwungen oder per Mausrad. */
    SPINNING,

    /** Die Scheibe rastet mit Überschwingen in die nächste Position ein. */
    SETTLING,

    /** Eine Position wurde gewählt: der Lichtstrahl flammt auf. */
    LOCKING,

    /** Die Scheibe fährt zusammen, der Schleier blendet aus. */
    CLOSING
}
