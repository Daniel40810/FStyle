package com.dan.fbadge;

/**
 * Feste Erscheinungsform eines {@link FBadge}. Bestimmt Form, Standardfarben
 * und ob Text/Icon gemalt wird.
 */
public enum FBadgeVariant {

    /** Runde/pillenförmige Zähler-Blase (z. B. Postfach-Zähler), Standard: Weinrot. */
    NOTIFICATION,

    /** Kleiner Statuspunkt ohne Text, Farbe aus {@link FBadgeStatus}. */
    STATUS,

    /** Rechteckiges Label mit optionalem Icon + Text, dezenter Glas-Look. */
    LABEL,

    /** Kompakte Pillenform für Tag-Listen, sehr dezent. */
    TAG
}
