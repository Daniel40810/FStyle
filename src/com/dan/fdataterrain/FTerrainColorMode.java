package com.dan.fdataterrain;

/**
 * Woraus die Oberflächenfarbe von {@link FDataTerrain} abgeleitet wird. Die Höhe der
 * Geländezellen bleibt in allen Modi identisch — nur die Einfärbung ändert sich.
 */
public enum FTerrainColorMode {

    /** Farbe aus dem normierten Datenwert (= Höhe). Der klassische Höhenkarten-Look. */
    HEIGHT,

    /**
     * Farbe aus der lokalen Steigung: flache Plateaus am unteren Ende der Rampe, steile
     * Flanken am oberen. Hebt Bruchkanten und Übergänge in den Daten hervor.
     */
    SLOPE,

    /** Einheitliche Materialfarbe; die Struktur kommt allein aus Licht und Schatten. */
    SOLID
}
