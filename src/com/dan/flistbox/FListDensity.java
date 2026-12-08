package com.dan.flistbox;

/**
 * Zeilen-Dichte einer {@link FListBox} (Padding + Mindesthöhe).
 *
 * <p>Die effektive Zeilenhöhe ergibt sich aus Schrifthöhe + 2&times;{@link #padY},
 * mindestens jedoch {@link #minHeight}.</p>
 *
 * @author com.dan
 */
public enum FListDensity {

    COMPACT(4, 26),
    REGULAR(7, 34),
    COMFORTABLE(11, 44);

    /** vertikales Innen-Padding der Zeile (px). */
    public final int padY;
    /** Mindest-Zeilenhöhe (px). */
    public final int minHeight;

    FListDensity(int padY, int minHeight) {
        this.padY = padY;
        this.minHeight = minHeight;
    }
}
