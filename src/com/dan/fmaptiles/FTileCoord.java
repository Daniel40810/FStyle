package com.dan.fmaptiles;

/**
 * Unveränderliche Kachel-Koordinate (Slippy-Map-Schema: x, y, Zoomstufe z).
 * <p>
 * Reine Datenklasse ohne Rendering-Bezug. {@link #equals(Object)}/{@link #hashCode()}
 * sind wertbasiert, damit Instanzen als {@code Map}/{@code Set}-Schlüssel taugen.
 */
public final class FTileCoord {

    private final int x;
    private final int y;
    private final int z;

    public FTileCoord(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }

    /** Anzahl Kacheln pro Achse bei dieser Zoomstufe (2^z). */
    public static int tilesPerAxis(int zoom) {
        return 1 << zoom;
    }

    /** Wandelt WGS84 lat/lon (Grad) bei gegebenem Zoom in eine Kachel-Koordinate um (Slippy-Map-Formel). */
    public static FTileCoord fromLatLon(double lat, double lon, int zoom) {
        int n = tilesPerAxis(zoom);
        double latRad = Math.toRadians(lat);
        int x = (int) Math.floor((lon + 180.0) / 360.0 * n);
        int y = (int) Math.floor((1.0 - Math.log(Math.tan(latRad) + 1.0 / Math.cos(latRad)) / Math.PI) / 2.0 * n);
        x = clamp(x, 0, n - 1);
        y = clamp(y, 0, n - 1);
        return new FTileCoord(x, y, zoom);
    }

    /** Nordwest-Ecke (lat, lon) dieser Kachel in Grad. Rückgabe: {@code double[]{lat, lon}}. */
    public double[] toLatLonNW() {
        int n = tilesPerAxis(z);
        double lon = x / (double) n * 360.0 - 180.0;
        double latRad = Math.atan(Math.sinh(Math.PI * (1.0 - 2.0 * y / (double) n)));
        double lat = Math.toDegrees(latRad);
        return new double[] { lat, lon };
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FTileCoord)) return false;
        FTileCoord other = (FTileCoord) o;
        return x == other.x && y == other.y && z == other.z;
    }

    @Override
    public int hashCode() {
        int h = 17;
        h = 31 * h + x;
        h = 31 * h + y;
        h = 31 * h + z;
        return h;
    }

    @Override
    public String toString() {
        return "z" + z + "/" + x + "/" + y;
    }
}
