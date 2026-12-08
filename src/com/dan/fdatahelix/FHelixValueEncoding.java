package com.dan.fdatahelix;

/**
 * Bestimmt, welche visuellen Kanäle den Messwert eines Markers kodieren.
 *
 * <p>Größe ist der genauere Kanal (Radius wächst monoton mit dem Wert), Farbe
 * der schneller erfassbare. Beide zusammen sind redundant kodiert und damit am
 * robustesten &mdash; das ist der Standard.</p>
 *
 * @author com.dan
 */
public enum FHelixValueEncoding {

    /** Nur der Kugelradius kodiert den Wert; Farbe bleibt die Strangfarbe. */
    SIZE,

    /** Nur die Farbe kodiert den Wert (Rampe Strangfarbe &rarr; Akzent); Radius konstant. */
    COLOR,

    /** Radius und Farbe kodieren den Wert (Standard, redundant und damit robust). */
    SIZE_AND_COLOR,

    /** Keine Wertkodierung &mdash; alle Marker gleich groß und in Strangfarbe. */
    NONE;

    /** Ob dieser Modus den Radius vom Wert abhängig macht. */
    public boolean encodesSize() {
        return this == SIZE || this == SIZE_AND_COLOR;
    }

    /** Ob dieser Modus die Farbe vom Wert abhängig macht. */
    public boolean encodesColor() {
        return this == COLOR || this == SIZE_AND_COLOR;
    }
}
