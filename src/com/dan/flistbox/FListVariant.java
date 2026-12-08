package com.dan.flistbox;

/**
 * Erscheinungsbild der Zeilen einer {@link FListBox}.
 *
 * <ul>
 *   <li>{@link #PLAIN} &mdash; randlose Zeilen über die volle Breite, dünne Trennlinien.</li>
 *   <li>{@link #CARD} &mdash; jede Zeile als abgerundete Glas-Karte mit Abstand.</li>
 *   <li>{@link #PILL} &mdash; kompakte, stark abgerundete Pillen.</li>
 * </ul>
 *
 * @author com.dan
 */
public enum FListVariant {

    PLAIN(0, 0, false, true),
    CARD (8, 4, false, false),
    PILL (10, 3, true, false);

    /** horizontaler Innen-Rand der gemalten Form (px). */
    public final int hMargin;
    /** vertikaler Innen-Rand der gemalten Form (px). */
    public final int vMargin;
    /** Pillenform: Eckenradius = Zeilenhöhe (voll rund). */
    public final boolean pill;
    /** dünne Trennlinie zwischen Zeilen zeichnen. */
    public final boolean separators;

    FListVariant(int hMargin, int vMargin, boolean pill, boolean separators) {
        this.hMargin = hMargin;
        this.vMargin = vMargin;
        this.pill = pill;
        this.separators = separators;
    }
}
