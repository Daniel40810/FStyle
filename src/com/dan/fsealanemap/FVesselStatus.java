package com.dan.fsealanemap;

import java.awt.Color;

/**
 * Zustand eines Schiffs auf seiner Route.
 *
 * <p>Der Status f&auml;rbt Rumpf, Beschriftung und Kielwasser. Er bestimmt aber
 * <b>nicht</b> die Geschwindigkeit &mdash; die steht in den Daten. W&uuml;rde ein
 * "verz&ouml;gertes" Schiff automatisch langsamer fahren, w&auml;re die Bewegung eine
 * Illustration der Bewertung statt eine Darstellung der Messung, und man k&ouml;nnte
 * aus dem Bild nicht mehr ablesen, ob etwas wirklich langsam ist.</p>
 *
 * @author com.dan
 */
public enum FVesselStatus {

    /** Unterwegs, planm&auml;&szlig;ig. */
    UNDERWAY("Unterwegs", new Color(0x00, 0xB5, 0xAD), 0f),

    /** Langsamer als geplant. */
    DELAYED("Verz&ouml;gert", new Color(0xE8, 0xA1, 0x3A), 0.5f),

    /** Liegt auf der Route fest. */
    HELD("Festliegend", new Color(0x8B, 0x00, 0x24), 1f),

    /** Angekommen &mdash; wartet im Hafen. */
    BERTHED("Im Hafen", new Color(0x6F, 0x86, 0x9B), 0.15f);

    private final String label;
    private final Color color;
    private final float severity;

    FVesselStatus(String label, Color color, float severity) {
        this.label = label;
        this.color = color;
        this.severity = severity;
    }

    public String getLabel() { return label; }

    public Color getColor() { return color; }

    /** Schwere 0..1 &mdash; steuert Puls und Sortierung. */
    public float getSeverity() { return severity; }

    /** {@code true}, wenn das Schiff f&auml;hrt und damit ein Kielwasser zieht. */
    public boolean isMoving() {
        return this == UNDERWAY || this == DELAYED;
    }

    /** Tolerante Umwandlung aus einem Datenbankwert; unbekannt ergibt {@link #UNDERWAY}. */
    public static FVesselStatus parse(String raw) {
        if (raw == null) {
            return UNDERWAY;
        }
        String s = raw.trim().toUpperCase();
        for (FVesselStatus v : values()) {
            if (v.name().equals(s)) {
                return v;
            }
        }
        return UNDERWAY;
    }

    @Override
    public String toString() {
        return label;
    }
}
