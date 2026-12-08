package com.dan.fkompass;

/**
 * Detailgrad der Kompass-Rose (Anzahl der Teilstriche).
 */
public enum FKompassRoseDetail {

    /** N/O/S/W — 4 Hauptpunkte */
    CARDINAL(4),
    /** N/NO/O/SO/S/SW/W/NW — 8 Punkte (Standard) */
    INTERCARDINAL(8),
    /** 16 Punkte, feinere Teilung */
    FINE(16),
    /** volle 32er-Kompassrose */
    COMPASS_32(32);

    public final int points;

    FKompassRoseDetail(int points) {
        this.points = points;
    }

    public int getPoints() {
        return points;
    }
}
