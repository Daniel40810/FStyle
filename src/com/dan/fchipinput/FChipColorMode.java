package com.dan.fchipinput;

/** Feste Auswahl, wie einzelne Chips eingefärbt werden. */
public enum FChipColorMode {
    /** Alle Chips einheitlich in gedämpftem Glas-Grau (Standard). */
    NEUTRAL,
    /** Alle Chips in der Theme-Primärfarbe (Türkis) getönt. */
    ACCENT,
    /** Farbe pro Chip aus dem String-Hash abgeleitet (stabil, wiedererkennbar je Tag). */
    HASH
}
