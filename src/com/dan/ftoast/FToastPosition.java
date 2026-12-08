package com.dan.ftoast;

/**
 * Eck-Anker für {@link FToast}-Stapel innerhalb des Eltern-Fensters.
 * Neue Toasts erscheinen an der verankerten Kante; bestehende Toasts
 * rücken davon weg (klassisches "wächst vom Rand weg"-Verhalten).
 */
public enum FToastPosition {

    TOP_LEFT(true, true),
    TOP_RIGHT(true, false),
    BOTTOM_LEFT(false, true),
    BOTTOM_RIGHT(false, false);

    /** true = an der oberen Kante verankert (Stapel wächst nach unten). */
    public final boolean top;

    /** true = an der linken Kante verankert. */
    public final boolean left;

    FToastPosition(boolean top, boolean left) {
        this.top = top;
        this.left = left;
    }
}
