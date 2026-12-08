package com.dan.fspectrometer;

/**
 * Art des dargestellten Spektrums.
 *
 * <p>Der Unterschied ist nicht kosmetisch, sondern der zwischen einer
 * leuchtenden Gasentladung und dem Licht eines Sterns, das durch dessen
 * Atmosphäre gelaufen ist.</p>
 *
 * @author com.dan
 */
public enum FSpectrumMode {

    /**
     * Emission &mdash; dunkler Untergrund, helle Linien. So sieht eine
     * Gasentladungslampe aus (Neon, Natrium, Wasserstoff).
     */
    EMISSION("Emission", false, true),

    /**
     * Absorption &mdash; durchgehendes Farbband mit dunklen Lücken. So sieht
     * Sonnenlicht aus, dessen Fraunhofer-Linien von Atomen verschluckt wurden.
     */
    ABSORPTION("Absorption", true, true),

    /** Kontinuum &mdash; reines Farbband ohne Linien, wie ein Glühfaden. */
    CONTINUUM("Kontinuum", true, false);

    private final String  displayName;
    private final boolean continuum;
    private final boolean lines;

    FSpectrumMode(String displayName, boolean continuum, boolean lines) {
        this.displayName = displayName;
        this.continuum   = continuum;
        this.lines       = lines;
    }

    /** {@code true}, wenn der Untergrund ein volles Farbband ist. */
    public boolean hasContinuum() { return continuum; }

    /** {@code true}, wenn Spektrallinien gezeichnet werden. */
    public boolean hasLines() { return lines; }

    /** {@code true}, wenn die Linien dunkler als der Untergrund sind. */
    public boolean isDarkLines() { return this == ABSORPTION; }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
