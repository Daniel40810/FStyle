package com.dan.fdataterrain;

import com.dan.fdal.color.ColorAdminDAO;
import com.dan.fdal.color.PaletteDTO;

import java.awt.Color;
import java.util.List;

/**
 * Optionale Brücke zwischen der ColorAdmin-Datenbank ({@code com.dan.fdal.color}) und
 * {@link FTerrainColorRamp}.
 *
 * <p><b>Bewusst als eigene Klasse ausgelagert:</b> {@link FDataTerrain} selbst referenziert
 * {@code com.dan.fdal} nirgends. Wer die Komponente ohne DAL-JAR einsetzt, lädt diesen
 * Adapter einfach nie — die Komponente läuft dann mit den eingebauten
 * {@link FTerrainPalette}-Rampen weiter.</p>
 *
 * <pre>
 * ColorAdminDAO dao = new ColorAdminDAO(url, user, pw);
 * terrain.setColorRamp(FTerrainPaletteAdapter.rampOf(dao, "TERRAIN_DEEP"));
 * </pre>
 */
public final class FTerrainPaletteAdapter {

    private FTerrainPaletteAdapter() {
    }

    /** Stützfarben einer Palette in Reihenfolge; {@code null} bei leerer/fehlender Palette. */
    public static Color[] stopsOf(PaletteDTO palette) {
        if (palette == null || palette.size() == 0) {
            return null;
        }
        List<Color> colors = palette.toAwtColors();
        return colors.toArray(new Color[colors.size()]);
    }

    /** Rampe aus einer bereits geladenen Palette; fällt auf {@code fallback} zurück. */
    public static FTerrainColorRamp rampOf(PaletteDTO palette, FTerrainPalette fallback) {
        Color[] stops = stopsOf(palette);
        if (stops == null) {
            return FTerrainColorRamp.of(fallback);
        }
        return FTerrainColorRamp.of(stops);
    }

    /**
     * Lädt die Palette per Name aus der Datenbank. Schlägt der Zugriff fehl oder ist die
     * Palette unbekannt, wird still auf {@link FTerrainPalette#WINE_TEAL} zurückgefallen —
     * eine Visualisierung soll wegen einer fehlenden DB-Verbindung nicht ausfallen.
     */
    public static FTerrainColorRamp rampOf(ColorAdminDAO dao, String paletteName) {
        if (dao == null || paletteName == null) {
            return FTerrainColorRamp.of(FTerrainPalette.WINE_TEAL);
        }
        try {
            return rampOf(dao.findPaletteByName(paletteName), FTerrainPalette.WINE_TEAL);
        } catch (RuntimeException ex) {
            return FTerrainColorRamp.of(FTerrainPalette.WINE_TEAL);
        }
    }
}
