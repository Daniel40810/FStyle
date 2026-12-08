package com.dan.fnixiecounter;

/**
 * Übergangsart, wenn sich die Ziffer einer Röhre ändert.
 *
 * @author com.dan
 */
public enum FNixieTransitionMode {

    /** Weiche Überblendung zwischen alter und neuer Ziffer (mit Ghosting). */
    CROSSFADE,

    /** Mechanisches Odometer-Rollen durch die Zwischenziffern (Zähler-Look). */
    ODOMETER,

    /**
     * Wählt automatisch: kleine, einstellige Sprünge (bis
     * {@link FNixieCounter#getMaxRollSteps()}) rollen wie ein Odometer,
     * größere/willkürliche Sprünge blenden über.
     */
    AUTO
}
