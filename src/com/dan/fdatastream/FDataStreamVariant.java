package com.dan.fdatastream;

/**
 * Erscheinungsbild-Varianten von {@link FDataStream}.
 *
 * <p>Die Variante steuert Geometrie und Materialdichte, nicht die Farben —
 * Farben kommen aus dem {@link com.dan.fstyle.FTheme} bzw. dem
 * {@link FDataStreamStyler}.</p>
 *
 * @author com.dan
 */
public enum FDataStreamVariant {

    /** Volles Glas: Schatten, Rim, Shine, Kapselradius. */
    GLASS("Glas", 34, 8, 999, 1f, true, true),

    /** Reduziert: flache Zeilen, nur Hairline, kein Schatten. */
    MINIMAL("Minimal", 30, 4, 10, 0.35f, false, false),

    /** Kompakt für große Datenmengen. */
    DENSE("Dicht", 24, 3, 999, 0.7f, false, true);

    /** Anzeigename. */
    public final String  displayName;
    /** Kapselhöhe in px. */
    public final int     rowHeight;
    /** Abstand zwischen Kapseln in px. */
    public final int     rowGap;
    /** Eckenradius (999 = Pille). */
    public final int     arc;
    /** Deckkraft-Faktor der Glasfüllung. */
    public final float   fillFactor;
    /** Schlagschatten unter der Kapsel. */
    public final boolean shadow;
    /** Glanzlicht auf der oberen Kapselhälfte. */
    public final boolean shine;

    FDataStreamVariant(String displayName, int rowHeight, int rowGap, int arc,
                       float fillFactor, boolean shadow, boolean shine) {
        this.displayName = displayName;
        this.rowHeight   = rowHeight;
        this.rowGap      = rowGap;
        this.arc         = arc;
        this.fillFactor  = fillFactor;
        this.shadow      = shadow;
        this.shine       = shine;
    }

    @Override public String toString() { return displayName; }
}
