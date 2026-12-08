package com.dan.fdepthsounder;

import java.awt.Color;

/**
 * Zustand einer Messspur im {@link FDepthSounder}.
 *
 * <p>Der Status f&auml;rbt Beschriftung und Randlinie einer Spur, nicht ihre
 * Geometrie. Das ist Absicht: Die H&ouml;he des Grundes und die Dichte der Schw&auml;rme
 * sind Messwerte und d&uuml;rfen nicht davon abh&auml;ngen, wie jemand sie bewertet hat.
 * W&uuml;rde der Status die Form ver&auml;ndern, k&ouml;nnte man aus dem Bild nicht mehr
 * ablesen, was gemessen wurde &mdash; nur noch, was jemand darüber denkt.</p>
 *
 * @author com.dan
 */
public enum FTrackStatus {

    /** Unauff&auml;llig. */
    CLEAR("Frei", new Color(0x00, 0xB5, 0xAD), 0f),

    /** Beobachten &mdash; der Grund kommt herauf. */
    WATCH("Beobachten", new Color(0x6F, 0xC9, 0x7A), 0.35f),

    /** Untiefe &mdash; wenig freies Wasser &uuml;ber dem Grund. */
    SHOAL("Untiefe", new Color(0xE8, 0xA1, 0x3A), 0.7f),

    /** Grundber&uuml;hrung &mdash; die Spitzen sto&szlig;en an die Oberfl&auml;che. */
    AGROUND("Grundber&uuml;hrung", new Color(0x8B, 0x00, 0x24), 1f);

    private final String label;
    private final Color color;
    private final float severity;

    FTrackStatus(String label, Color color, float severity) {
        this.label = label;
        this.color = color;
        this.severity = severity;
    }

    public String getLabel() { return label; }

    public Color getColor() { return color; }

    /** Schwere 0..1 &mdash; steuert Puls und Sortierung. */
    public float getSeverity() { return severity; }

    /**
     * Leitet den Zustand aus dem geringsten freien Wasser &uuml;ber dem Grund ab.
     *
     * <p>Die Schwellen sind bewusst grob und in <i>Anteilen</i> der vollen
     * S&auml;ule ausgedr&uuml;ckt, nicht in absoluten Werten: Eine Spur mit kleinen
     * Zahlen soll denselben Ma&szlig;stab bekommen wie eine mit gro&szlig;en, sonst h&auml;tte
     * jede Reihe ihren eigenen Alarmbegriff.</p>
     *
     * @param minClearance kleinster freier Anteil der Wassers&auml;ule, 0..1
     */
    public static FTrackStatus fromClearance(float minClearance) {
        if (minClearance <= 0.02f) {
            return AGROUND;
        }
        if (minClearance < 0.15f) {
            return SHOAL;
        }
        if (minClearance < 0.32f) {
            return WATCH;
        }
        return CLEAR;
    }

    /** Tolerante Umwandlung aus einem Datenbankwert; unbekannt ergibt {@link #CLEAR}. */
    public static FTrackStatus parse(String raw) {
        if (raw == null) {
            return CLEAR;
        }
        String s = raw.trim().toUpperCase();
        for (FTrackStatus t : values()) {
            if (t.name().equals(s)) {
                return t;
            }
        }
        return CLEAR;
    }

    @Override
    public String toString() {
        return label;
    }
}
