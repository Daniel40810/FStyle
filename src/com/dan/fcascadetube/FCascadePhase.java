package com.dan.fcascadetube;

/**
 * Animationsphasen einer {@link FCascadeTube}-Auswahl.
 *
 * <p>Anders als bei einer linearen Auswahl ist der Automat zyklisch: aus
 * {@link #READY} führt jeder Schritt tiefer über {@link #POURING} und jeder
 * Schritt zurück über {@link #DRAINING} wieder nach {@link #READY}. Erst die
 * endgültige Wahl eines Blatts wechselt nach {@link #COMMITTING}.</p>
 *
 * <pre>
 * CLOSED → OPENING → READY ⇄ POURING
 *                      ⇅
 *                   DRAINING
 *                      ↓
 *                 COMMITTING → CLOSING → CLOSED
 * </pre>
 *
 * @author com.dan
 */
public enum FCascadePhase {

    /** Geschlossen &mdash; nur das Glasfeld ist sichtbar. */
    CLOSED,

    /** Die Kammer fährt auf, das erste Röhrchen füllt sich. */
    OPENING,

    /** Ruhezustand: Hover, Filter und Tastatur sind aktiv. */
    READY,

    /** Ein Tropfen läuft durch die Rohrleitung, das nächste Röhrchen füllt sich. */
    POURING,

    /** Ein oder mehrere Röhrchen laufen leer, die Kaskade wird kürzer. */
    DRAINING,

    /** Ein Blatt wurde gewählt: die Kaskade entleert sich, der Blitz geht auf. */
    COMMITTING,

    /** Die Kammer fährt zusammen, der Schleier blendet aus. */
    CLOSING
}
