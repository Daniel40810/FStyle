package com.dan.fmaptiles;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Unveränderliches Ergebnis einer Kachel-Auswahl — direkt als Prefetch-Auftrag
 * für einen Tile-Cache-Loader (z. B. gegen {@code ServerMapTileFactory}) nutzbar.
 * <p>
 * Wird über {@link FMapTileSelector#getCacheConfig(String)} erzeugt, nicht selbst
 * konstruiert (Fabrikmethode kapselt Bounding-Box-Berechnung aus der Auswahl).
 */
public final class FTileCacheConfig {

    private final String layerName;
    private final int zoom;
    private final List<FTileCoord> tiles;
    private final int minX, maxX, minY, maxY;
    private final long estimatedBytes;

    private FTileCacheConfig(String layerName, int zoom, List<FTileCoord> tiles,
                              int minX, int maxX, int minY, int maxY, long estimatedBytes) {
        this.layerName = layerName;
        this.zoom = zoom;
        this.tiles = tiles;
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
        this.estimatedBytes = estimatedBytes;
    }

    /**
     * Baut die Konfiguration aus einer Menge ausgewählter Kacheln (muss alle
     * denselben Zoom haben, sonst {@link IllegalArgumentException}).
     *
     * @param avgTileBytes durchschnittliche Kachelgröße in Byte für die Größenschätzung (z. B. 18_000)
     */
    public static FTileCacheConfig fromSelection(String layerName, Set<FTileCoord> selection, long avgTileBytes) {
        if (selection == null || selection.isEmpty()) {
            return new FTileCacheConfig(layerName, 0, Collections.<FTileCoord>emptyList(), 0, 0, 0, 0, 0L);
        }
        List<FTileCoord> tiles = new ArrayList<FTileCoord>(selection);
        int z = tiles.get(0).getZ();
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (FTileCoord t : tiles) {
            if (t.getZ() != z) {
                throw new IllegalArgumentException("Alle Kacheln einer Cache-Config müssen denselben Zoom haben: "
                        + t + " != z" + z);
            }
            minX = Math.min(minX, t.getX());
            maxX = Math.max(maxX, t.getX());
            minY = Math.min(minY, t.getY());
            maxY = Math.max(maxY, t.getY());
        }
        return new FTileCacheConfig(layerName, z, tiles, minX, maxX, minY, maxY, tiles.size() * avgTileBytes);
    }

    public String getLayerName() { return layerName; }
    public int getZoom() { return zoom; }
    public List<FTileCoord> getTiles() { return Collections.unmodifiableList(tiles); }
    public int getTileCount() { return tiles.size(); }
    public int getMinX() { return minX; }
    public int getMaxX() { return maxX; }
    public int getMinY() { return minY; }
    public int getMaxY() { return maxY; }
    public long getEstimatedBytes() { return estimatedBytes; }

    @Override
    public String toString() {
        return "FTileCacheConfig[layer=" + layerName + ", z=" + zoom + ", tiles=" + tiles.size()
                + ", bbox=(" + minX + ".." + maxX + ", " + minY + ".." + maxY + ")"
                + ", ~" + (estimatedBytes / 1024) + " KB]";
    }
}
