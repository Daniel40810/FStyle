package com.dan.ficebergchart;

import java.awt.Color;

/**
 * Zustand eines Eisbergs im {@link FIcebergChart}.
 *
 * <p>Der Status ist bewusst von der Kennzahl getrennt: Wie viel unter der
 * Wasserlinie steckt, sagt noch nichts dar&uuml;ber, ob das ein Problem ist. Ein
 * Posten mit gro&szlig;em verborgenem Anteil kann v&ouml;llig stabil sein, ein kleiner
 * kurz vor dem Kalben stehen. Deshalb f&auml;rbt der Status nur Kontur und
 * Beschriftung ein und ver&auml;ndert die Geometrie nicht.</p>
 *
 * @author com.dan
 */
public enum FIcebergStatus {

    /** Unauff&auml;llig, Verh&auml;ltnis bekannt und stabil. */
    STABLE("Stabil", new Color(0x00, 0xB5, 0xAD), 0f),

    /** In Bewegung &mdash; Werte &auml;ndern sich, aber ohne Alarm. */
    DRIFTING("Driftend", new Color(0x4F, 0x9B, 0xD8), 0.35f),

    /** Bricht auseinander: Teile des verborgenen Anteils werden gerade sichtbar. */
    CALVING("Kalbend", new Color(0xE8, 0xA1, 0x3A), 0.7f),

    /** Kritisch &mdash; verborgener Anteil au&szlig;er Kontrolle. */
    CRITICAL("Kritisch", new Color(0x8B, 0x00, 0x24), 1f);

    private final String label;
    private final Color color;
    private final float severity;

    FIcebergStatus(String label, Color color, float severity) {
        this.label = label;
        this.color = color;
        this.severity = severity;
    }

    /** Anzeigename in der Beschriftung. */
    public String getLabel() {
        return label;
    }

    /** Signalfarbe f&uuml;r Kontur, Marker und Tooltip-Punkt. */
    public Color getColor() {
        return color;
    }

    /** Schwere 0..1 &mdash; steuert Pulsieren und Sortierung. */
    public float getSeverity() {
        return severity;
    }

    /**
     * Tolerante Umwandlung aus einem Datenbankwert. Unbekannte oder leere
     * Eingaben ergeben {@link #STABLE}, damit ein fehlerhafter Datensatz die
     * Darstellung nicht kippt.
     */
    public static FIcebergStatus parse(String raw) {
        if (raw == null) {
            return STABLE;
        }
        String s = raw.trim().toUpperCase();
        for (FIcebergStatus st : values()) {
            if (st.name().equals(s)) {
                return st;
            }
        }
        return STABLE;
    }

    @Override
    public String toString() {
        return label;
    }
}
