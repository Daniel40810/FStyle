package com.dan.fribbon;

/**
 * Feste Dichte-Presets fuer {@link FRibbon}: Icon-Groesse und Abstaende.
 * Analog zu {@code FTableDensity} / {@code FListDensity} in der uebrigen Bibliothek.
 */
public enum FRibbonDensity {

    COMPACT(24, 4, 16),
    NORMAL(32, 8, 24),
    COMFORTABLE(40, 10, 32);

    /** Kantenlaenge der Action-Icons in Pixel. */
    public final int iconSize;
    /** Abstand zwischen zwei Actions innerhalb derselben Gruppe. */
    public final int actionGap;
    /** Abstand zwischen zwei Gruppen (Platz fuer den Trenner). */
    public final int groupGap;

    FRibbonDensity(int iconSize, int actionGap, int groupGap) {
        this.iconSize = iconSize;
        this.actionGap = actionGap;
        this.groupGap = groupGap;
    }
}
