package com.dan.ffrostpanel;

/**
 * Wo die Vereisung ansetzt.
 *
 * <p>Echte Fensterblumen wachsen vom kalten Rahmen nach innen &mdash; das ist
 * {@link #EDGES} und der Standard. Die übrigen Startbilder ergeben andere
 * Erzählungen: ein Kältepunkt in der Mitte, vier Ecken, verstreute Keime oder
 * die Stelle, an der zuletzt die Maus war.</p>
 *
 * @author com.dan
 */
public enum FFrostSeed {

    /** Vom ganzen Rand nach innen. */
    EDGES("Rand"),

    /** Aus den vier Ecken. */
    CORNERS("Ecken"),

    /** Von einem Kältepunkt in der Mitte. */
    CENTER("Mitte"),

    /** Aus verstreuten Keimen über die Fläche. */
    RANDOM("Verstreut"),

    /** Von der letzten Mausposition aus (sonst Mitte). */
    POINTER("Zeiger");

    private final String displayName;

    FFrostSeed(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
