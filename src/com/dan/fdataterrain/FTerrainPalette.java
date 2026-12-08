package com.dan.fdataterrain;

import java.awt.Color;

/**
 * Eingebaute Farbrampen für {@link FDataTerrain} — ohne Datenbank nutzbar und damit der
 * Default im NetBeans-GUI-Builder. Jede Rampe ist eine Liste von Stützfarben, zwischen
 * denen {@link FTerrainColorRamp} linear interpoliert.
 *
 * <p>Für Paletten aus der ColorAdmin-Datenbank siehe
 * {@link FTerrainColorRamp#of(Color[])} in Verbindung mit
 * {@code FTerrainPaletteAdapter.stopsOf(PaletteDTO)}.</p>
 */
public enum FTerrainPalette {

    /** Weinrot → Türkis: die Hausfarben der F-Bibliothek, dunkel bis leuchtend. */
    WINE_TEAL(new Color[]{
        new Color(0x2A, 0x00, 0x0B),
        new Color(0x8B, 0x00, 0x24),
        new Color(0xC4, 0x3A, 0x3A),
        new Color(0x4E, 0x8A, 0x8A),
        new Color(0x00, 0xB5, 0xAD),
        new Color(0xA8, 0xF5, 0xF0)
    }),

    /** Wahrnehmungsgleichmäßige Blau→Grün→Gelb-Rampe (Viridis-Charakter). */
    VIRIDIS(new Color[]{
        new Color(0x44, 0x01, 0x54),
        new Color(0x41, 0x44, 0x87),
        new Color(0x2A, 0x78, 0x8E),
        new Color(0x22, 0xA8, 0x84),
        new Color(0x7A, 0xD1, 0x51),
        new Color(0xFD, 0xE7, 0x25)
    }),

    /** Klassische Geländefarben: Tiefsee → Küste → Wiese → Fels → Schnee. */
    TERRAIN(new Color[]{
        new Color(0x08, 0x25, 0x50),
        new Color(0x1B, 0x6C, 0xA8),
        new Color(0xE0, 0xD2, 0xA0),
        new Color(0x4F, 0x8F, 0x3E),
        new Color(0x7A, 0x6A, 0x50),
        new Color(0xF2, 0xF4, 0xF7)
    }),

    /** Schwarz → Rot → Gelb → Weiß, für Intensitäts-Heatmaps. */
    HEAT(new Color[]{
        new Color(0x10, 0x06, 0x12),
        new Color(0x7A, 0x0F, 0x2E),
        new Color(0xD1, 0x3D, 0x1E),
        new Color(0xF2, 0x93, 0x11),
        new Color(0xFA, 0xDD, 0x6A),
        new Color(0xFF, 0xFF, 0xF0)
    }),

    /** Kühle Eisrampe für Werte, die "niedrig ist gut" bedeuten. */
    ICE(new Color[]{
        new Color(0x05, 0x12, 0x22),
        new Color(0x0E, 0x3A, 0x5C),
        new Color(0x1F, 0x74, 0x9B),
        new Color(0x56, 0xB4, 0xC9),
        new Color(0xA9, 0xE2, 0xEB),
        new Color(0xEE, 0xFA, 0xFC)
    }),

    /**
     * Divergierend Weinrot ← neutral → Türkis. Gedacht für Korrelationen bzw. jede
     * Matrix mit sinnvoller Mitte (Wertebereich symmetrisch um 0 setzen).
     */
    DIVERGING(new Color[]{
        // Bewusst symmetrisch und in der Mitte HELL: bei einer divergierenden Rampe muss
        // die Helligkeit von beiden Enden zur neutralen Mitte hin monoton zunehmen, sonst
        // sind starke negative und starke positive Werte nicht auseinanderzuhalten.
        new Color(0x6E, 0x00, 0x18),
        new Color(0xB0, 0x3A, 0x4A),
        new Color(0xDD, 0xA8, 0xA6),
        new Color(0xE9, 0xE4, 0xDC),
        new Color(0x74, 0xC4, 0xBF),
        new Color(0x00, 0x8E, 0x88)
    }),

    /**
     * Deutsches Mittelgebirge mit Schneegrenze — die einzige Palette mit ungleichmäßig
     * verteilten Stützstellen.
     *
     * <p>Der Grund: Schnee soll bei einer bestimmten <i>Höhe</i> einsetzen, nicht dort, wo
     * die Anzahl der Farben den Übergang zufällig hinlegt. Fels endet bei {@code t = 0.82},
     * darüber liegen erste Flecken und ab {@code t = 0.93} geschlossene Decke. Beim
     * mitgelieferten Datensatz ({@code FTerrainSamples.mittelgebirge()}, 178–1121 m)
     * entspricht das der Schneegrenze bei rund 950 m und weniger als 5 % Schneefläche.</p>
     */
    MITTELGEBIRGE(new Color[]{
        // Der Talgrund ist bewusst nicht schwarzgrün: bei Umgebungslicht um 0.4 fällt eine
        // so dunkle Fläche im Gegenlicht optisch ganz aus, und die Ränder der Karte lesen
        // sich dann als Loch statt als Land.
        new Color(0x27, 0x40, 0x2C), // Talgrund, feuchtes Dunkelgrün
        new Color(0x33, 0x58, 0x33), // Nadelwald
        new Color(0x39, 0x62, 0x3A), // Mischwald
        new Color(0x4E, 0x6B, 0x40), // lichter Wald, Bergwiesen
        new Color(0x6B, 0x6B, 0x4C), // Heide und Grasrücken
        new Color(0x7E, 0x76, 0x69), // verwitterter Fels, Baumgrenze
        new Color(0x95, 0x8F, 0x89), // kahler Fels
        new Color(0xC2, 0xC9, 0xCE), // erste Schneeflecken
        new Color(0xE8, 0xEE, 0xF2), // geschlossene Schneedecke
        new Color(0xFF, 0xFF, 0xFF)  // Gipfelschnee
    }, new float[]{0f, 0.14f, 0.34f, 0.52f, 0.66f, 0.76f, 0.82f, 0.86f, 0.93f, 1f});

    private final Color[] stops;
    private final float[] positions;

    FTerrainPalette(Color[] stops) {
        this(stops, null);
    }

    FTerrainPalette(Color[] stops, float[] positions) {
        this.stops = stops;
        this.positions = positions;
    }

    /** Kopie der Stützfarben in Reihenfolge von {@code t=0} bis {@code t=1}. */
    public Color[] getStops() {
        return stops.clone();
    }

    /**
     * Position jeder Stützfarbe auf {@code 0..1}, oder {@code null} bei gleichmäßiger
     * Verteilung (der Normalfall).
     */
    public float[] getPositions() {
        return (positions == null) ? null : positions.clone();
    }
}
