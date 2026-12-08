package com.dan.fbeaconcoast;

import java.awt.Color;

/**
 * Betriebszustand eines Leuchtfeuers im {@link FBeaconCoast}.
 *
 * <p>Der Status f&auml;rbt das Feuer und bestimmt, ob es &uuml;berhaupt brennt. Er ist
 * bewusst von den beiden Kennzahlen getrennt: Ein voll ausgelastetes System mit
 * hohem Durchsatz kann kerngesund sein, ein leerlaufendes im Alarm. W&uuml;rde der
 * Status aus Auslastung und Durchsatz abgeleitet, w&auml;re die Darstellung eine
 * Tautologie &mdash; man s&auml;he nur noch dieselbe Zahl dreimal.</p>
 *
 * <p>{@link #isLit()} ist der einzige Zustand, der die Geometrie ver&auml;ndert: Ein
 * erloschenes Feuer ist auf einen Blick als solches erkennbar, auch aus dem
 * Augenwinkel und auch dann, wenn niemand die Farben gelernt hat. Genau daf&uuml;r
 * gibt es Leuchtt&uuml;rme.</p>
 *
 * @author com.dan
 */
public enum FBeaconStatus {

    /** Normalbetrieb. */
    OPERATIONAL("In Betrieb", new Color(0x00, 0xB5, 0xAD), 0f, true),

    /** L&auml;uft, aber mit Einschr&auml;nkung &mdash; das Feuer brennt matter. */
    DEGRADED("Eingeschr&auml;nkt", new Color(0x6F, 0xC9, 0x7A), 0.35f, true),

    /** Warnung: das Feuer pulsiert zus&auml;tzlich zu seiner Kennung. */
    WARNING("Warnung", new Color(0xE8, 0xA1, 0x3A), 0.7f, true),

    /** Ausfall &mdash; das Feuer ist erloschen. */
    OUTAGE("Ausfall", new Color(0x8B, 0x00, 0x24), 1f, false);

    private final String label;
    private final Color color;
    private final float severity;
    private final boolean lit;

    FBeaconStatus(String label, Color color, float severity, boolean lit) {
        this.label = label;
        this.color = color;
        this.severity = severity;
        this.lit = lit;
    }

    /** Anzeigename f&uuml;r Beschriftung und Tooltip. */
    public String getLabel() {
        return label;
    }

    /** Farbe des Feuers und seines Strahls. */
    public Color getColor() {
        return color;
    }

    /** Schwere 0..1 &mdash; steuert Alarmpuls und Sortierung. */
    public float getSeverity() {
        return severity;
    }

    /** {@code false} nur bei {@link #OUTAGE}: Das Feuer brennt nicht. */
    public boolean isLit() {
        return lit;
    }

    /**
     * Zus&auml;tzlicher Alarmpuls &uuml;ber der Kennung, 0..1.
     *
     * <p>Erst ab {@link #WARNING} sp&uuml;rbar. Ein Puls auf allen Feuern w&auml;re
     * Unruhe ohne Aussage; er soll die Aufmerksamkeit genau dorthin ziehen, wo
     * etwas nicht stimmt.</p>
     */
    public float pulseAt(float timeSeconds) {
        if (severity < 0.5f) {
            return 0f;
        }
        float speed = 2.2f + 2.4f * severity;
        return severity * (0.5f + 0.5f * (float) Math.sin(timeSeconds * speed));
    }

    /**
     * Tolerante Umwandlung aus einem Datenbankwert. Unbekannte oder leere
     * Eingaben ergeben {@link #OPERATIONAL}, damit ein fehlerhafter Datensatz
     * nicht f&auml;lschlich einen Ausfall meldet.
     */
    public static FBeaconStatus parse(String raw) {
        if (raw == null) {
            return OPERATIONAL;
        }
        String s = raw.trim().toUpperCase();
        for (FBeaconStatus st : values()) {
            if (st.name().equals(s)) {
                return st;
            }
        }
        return OPERATIONAL;
    }

    @Override
    public String toString() {
        return label;
    }
}
