package com.dan.fprismchart;

/**
 * Beschriftung an der Spitze jedes gebrochenen Strahls.
 *
 * @author com.dan
 */
public enum FRayLabelMode {

    /** Keine Beschriftung — nur Hover-Overlay. */
    NONE,
    /** Nur die Kategoriebezeichnung. */
    LABEL,
    /** Nur der Zahlenwert. */
    VALUE,
    /** Bezeichnung und Wert. */
    LABEL_VALUE,
    /** Bezeichnung und prozentualer Anteil. */
    LABEL_PERCENT
}
