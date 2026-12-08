package com.dan.fdal.color;

import com.dan.fdal.cache.FCacheLoader;
import com.dan.fdal.cache.FDataAccessCache;

import java.awt.Color;
import java.time.LocalDate;
import java.util.Map;

/**
 * Caching-Erweiterung von {@link ColorAdminDAO}: die häufig beim Rendering
 * wiederholt aufgerufenen Lesemethoden ({@link #findColorById(int)},
 * {@link #findColorByName(String)}, {@link #findPaletteByName(String)},
 * {@link #loadLayerColorMap(String)}) laufen durch einen
 * {@link FDataAccessCache} statt bei jedem Aufruf zur Datenbank zu gehen.
 *
 * <p><b>Nicht invasiv:</b> {@link ColorAdminDAO} selbst bleibt unverändert.
 * Diese Klasse überschreibt nur die genannten Lesemethoden und invalidiert
 * die betroffenen Cache-Einträge bei den zugehörigen Schreibmethoden
 * ({@link #assignColorToGeometry}, {@link #insertColor}). Alle übrigen
 * Methoden (z.&nbsp;B. {@code findAllColors()}, {@code nearestColor()})
 * verhalten sich unverändert wie in der Basisklasse (bewusst ungecacht —
 * {@code findAllColors()} ändert sich potenziell oft, {@code nearestColor()}
 * hat einen variablen RGB-Schlüsselraum, für den ein Cache wenig bringt).</p>
 *
 * <pre>{@code
 * ColorAdminDAO dao = new CachingColorAdminDAO(
 *         "jdbc:oracle:thin:@localhost:1521/PDBORCL", "schema", "pwd");
 *
 * // Erster Aufruf: echter DB-Roundtrip, danach aus dem Cache (Default-TTL 5 Min.):
 * PaletteDTO viridis = dao.findPaletteByName("Viridis");
 * PaletteDTO viridisAgain = dao.findPaletteByName("Viridis"); // aus dem Cache
 *
 * // Nach einer Änderung an genau diesem Layer wird nur dessen Eintrag invalidiert:
 * dao.assignColorToGeometry("STADTTEILE_KOELN", "ALTSTADT", steelBlueId);
 * }</pre>
 *
 * @author com.dan
 */
public class CachingColorAdminDAO extends ColorAdminDAO {

    private final FDataAccessCache<Integer, ColorDTO> colorByIdCache =
            new FDataAccessCache<Integer, ColorDTO>();
    private final FDataAccessCache<String, ColorDTO> colorByNameCache =
            new FDataAccessCache<String, ColorDTO>();
    private final FDataAccessCache<String, PaletteDTO> paletteCache =
            new FDataAccessCache<String, PaletteDTO>();
    private final FDataAccessCache<String, Map<String, Color>> layerColorMapCache =
            new FDataAccessCache<String, Map<String, Color>>();

    public CachingColorAdminDAO(ConnectionProvider connectionProvider) {
        super(connectionProvider);
    }

    public CachingColorAdminDAO(String jdbcUrl, String user, String password) {
        super(jdbcUrl, user, password);
    }

    // --- gecachte Lesemethoden ---------------------------------------------

    @Override
    public ColorDTO findColorById(final int colorId) {
        return colorByIdCache.get(colorId, new FCacheLoader<Integer, ColorDTO>() {
            @Override public ColorDTO load(Integer key) {
                return superFindColorById(key);
            }
        });
    }

    @Override
    public ColorDTO findColorByName(final String colorName) {
        return colorByNameCache.get(colorName, new FCacheLoader<String, ColorDTO>() {
            @Override public ColorDTO load(String key) {
                return superFindColorByName(key);
            }
        });
    }

    @Override
    public PaletteDTO findPaletteByName(final String paletteName) {
        return paletteCache.get(paletteName, new FCacheLoader<String, PaletteDTO>() {
            @Override public PaletteDTO load(String key) {
                return superFindPaletteByName(key);
            }
        });
    }

    @Override
    public Map<String, Color> loadLayerColorMap(final String layerName) {
        return layerColorMapCache.get(layerName, new FCacheLoader<String, Map<String, Color>>() {
            @Override public Map<String, Color> load(String key) {
                return superLoadLayerColorMap(key);
            }
        });
    }

    // Hilfsmethoden, damit die anonymen FCacheLoader oben die Basisklassen-
    // implementierung erreichen (direktes "super.methode()" ist aus einer
    // anonymen inneren Klasse heraus nicht mit dieser Syntax aufrufbar).
    private ColorDTO superFindColorById(int id)            { return super.findColorById(id); }
    private ColorDTO superFindColorByName(String name)     { return super.findColorByName(name); }
    private PaletteDTO superFindPaletteByName(String name) { return super.findPaletteByName(name); }
    private Map<String, Color> superLoadLayerColorMap(String layer) { return super.loadLayerColorMap(layer); }

    // --- Schreibmethoden: gezielt betroffene Einträge invalidieren --------

    @Override
    public int assignColorToGeometry(String layerName, String featureId, int colorId) {
        int generatedId = super.assignColorToGeometry(layerName, featureId, colorId);
        layerColorMapCache.invalidate(layerName);
        return generatedId;
    }

    @Override
    public int assignColorToGeometry(String layerName, String featureId, int colorId,
                                      LocalDate validFrom, LocalDate validTo) {
        int generatedId = super.assignColorToGeometry(layerName, featureId, colorId, validFrom, validTo);
        layerColorMapCache.invalidate(layerName);
        return generatedId;
    }

    @Override
    public int insertColor(String colorName, Color color) {
        int generatedId = super.insertColor(colorName, color);
        // Neue Farbe kann in Paletten auftauchen, deren Namen wir hier nicht
        // kennen -> sicherheitshalber den ganzen Paletten-Cache leeren.
        colorByNameCache.invalidate(colorName);
        paletteCache.invalidateAll();
        return generatedId;
    }

    // --- Cache-Verwaltung ---------------------------------------------------

    /** Setzt die TTL für alle vier internen Caches gleichzeitig. */
    public void setCacheTimeToLiveMs(long ttlMs) {
        colorByIdCache.setTimeToLiveMs(ttlMs);
        colorByNameCache.setTimeToLiveMs(ttlMs);
        paletteCache.setTimeToLiveMs(ttlMs);
        layerColorMapCache.setTimeToLiveMs(ttlMs);
    }

    /** Leert alle vier internen Caches (z.&nbsp;B. nach einem Stammdaten-Reimport). */
    public void invalidateAllCaches() {
        colorByIdCache.invalidateAll();
        colorByNameCache.invalidateAll();
        paletteCache.invalidateAll();
        layerColorMapCache.invalidateAll();
    }
}
