package com.dan.fseachart;

/**
 * Erzeugt ein synthetisches, aber plausibles Nordsee-/Wattenmeer-Höhenraster im Stil der
 * schleswig-holsteinischen Küste — ohne Datenbank, rein prozedural und deterministisch
 * (seed-basiert). Damit läuft die {@link FSeaChart3D}-Demo sofort und ohne JDBC-Treiber.
 * <p>
 * Modellierte Merkmale:
 * <ul>
 *   <li>Landmasse im Nordwesten (Marsch + Dünen), offene See im Südosten,</li>
 *   <li>flaches Watt mit Prielen zwischen Küste und Fahrrinne,</li>
 *   <li>eine ausgebaggerte, mäandrierende Fahrrinne (Fahrwasser) zum Hafen,</li>
 *   <li>ein tieferes Seebecken vor der Küste,</li>
 *   <li>fraktales Detailrauschen (mehrere Oktaven Value-Noise).</li>
 * </ul>
 * Höhen sind in Metern relativ zum Meeresspiegel (Land positiv, Meeresboden negativ).
 *
 * @author com.dan
 */
public final class FSyntheticSeaData {

    private FSyntheticSeaData() {
    }

    /** Bequeme Standard-Szene: 160×160-Raster, fester Seed, mit Datenpunkten. */
    public static DefaultFSeaChartModel northSeaCoast() {
        return build(160, 160, 20250808L, true);
    }

    /**
     * Baut ein Modell.
     *
     * @param cols        Rasterspalten (&ge; 2)
     * @param rows        Rasterzeilen (&ge; 2)
     * @param seed        Zufalls-Seed (reproduzierbar)
     * @param withMarkers ob Messstationen/Schiffe/Häfen als Marker gesetzt werden
     */
    public static DefaultFSeaChartModel build(int cols, int rows, long seed, boolean withMarkers) {
        DefaultFSeaChartModel model = new DefaultFSeaChartModel(cols, rows);
        model.setWorldSize(11f, 11f);

        int[] perm = buildPermutation(seed);
        float[] grid = new float[cols * rows];

        for (int r = 0; r < rows; r++) {
            float ny = r / (float) (rows - 1); // 0 = Nord, 1 = Süd
            for (int c = 0; c < cols; c++) {
                float nx = c / (float) (cols - 1); // 0 = West, 1 = Ost

                grid[r * cols + c] = elevationAt(nx, ny, perm);
            }
        }

        model.setElevationGrid(grid);

        if (withMarkers) {
            // Messstationen sitzen auf Watt/Prielen, Häfen am Landrand, Schiffe im Fahrwasser.
            model.addMarker(new FSeaMarker("Pegel Nordwatt", 0.30f, 0.34f, FPinType.STATION));
            model.addMarker(new FSeaMarker("Boje Priel-Ost", 0.55f, 0.52f, FPinType.STATION));
            model.addMarker(new FSeaMarker("Pegel Außensee", 0.78f, 0.72f, FPinType.STATION));
            model.addMarker(new FSeaMarker("Hafen Deichkoog", 0.18f, 0.20f, FPinType.PORT));
            model.addMarker(new FSeaMarker("MS Nordstern", 0.62f, 0.60f, FPinType.VESSEL, 135f));
            model.addMarker(new FSeaMarker("MS Wattläufer", 0.44f, 0.44f, FPinType.VESSEL, 300f));
            model.addMarker(new FSeaMarker("Wrack Untiefe", 0.70f, 0.40f, FPinType.HAZARD));
        }

        return model;
    }

    /**
     * Kombiniert Küstengradient, Fahrrinne, Seebecken und Fraktalrauschen zu einer Höhe (Meter).
     */
    private static float elevationAt(float nx, float ny, int[] perm) {
        // 1) Grundgradient: Land im Nordwesten (hoch), offene See im Südosten (tief).
        //    coast in [0..1]: Diagonale von NW (0) nach SO (1).
        float coast = 0.5f * (nx + ny);
        // Grundhöhe von +6 m (Land) bis -14 m (offene See), leicht nichtlinear für flaches Watt.
        float base = lerp(6.5f, -14f, smooth(coast));

        // 2) Fraktales Detail (Dünen an Land, Sandbänke/Rippel im Watt).
        float detail = fbm(nx * 5.5f, ny * 5.5f, perm, 5);
        // Detail an Land stärker (Dünen), im tiefen Wasser gedämpft.
        float landFactor = clamp01((base + 4f) / 10f);
        float detailAmp = lerp(1.4f, 3.2f, landFactor);
        base += detail * detailAmp;

        // 3) Watt-Plateau: Höhen knapp unter/über Null im mittleren Küstenband glätten,
        //    damit ein ausgedehntes flaches Wattenmeer entsteht.
        float wattBand = 1f - Math.min(1f, Math.abs(base) / 2.2f); // 1 nahe Meeresspiegel
        base -= wattBand * 0.9f;

        // 4) Fahrrinne (Fahrwasser): mäandrierende Kurve vom Hafen (NW) in die offene See (SO),
        //    entlang derer der Boden auf ~ -16 m ausgebaggert ist.
        float channelCenter = 0.28f + 0.16f * (float) Math.sin((ny) * 6.2831853f * 0.9f + 0.7f);
        float distToChannel = Math.abs(nx - channelCenter);
        float channel = (float) Math.exp(-(distToChannel * distToChannel) / (2f * 0.035f * 0.035f));
        // Nur im wasserbedeckten Teil ausbaggern (nicht durchs Land schneiden).
        float seaMask = clamp01((0.15f - base) / 6f);
        base = lerp(base, Math.min(base, -16.5f), channel * seaMask);

        // 5) Tieferes Seebecken im Südosten.
        float basin = clamp01((coast - 0.72f) / 0.28f);
        base -= smooth(basin) * 4.5f;

        return base;
    }

    // ---------- Value-Noise / fBm (Java 8, keine externen Libs) ----------

    /** Fraktales Brownsches Rauschen: mehrere Oktaven Value-Noise, Ergebnis etwa in [-1,1]. */
    private static float fbm(float x, float y, int[] perm, int octaves) {
        float sum = 0f;
        float amp = 0.5f;
        float freq = 1f;
        float norm = 0f;
        for (int i = 0; i < octaves; i++) {
            sum += amp * valueNoise(x * freq, y * freq, perm);
            norm += amp;
            amp *= 0.5f;
            freq *= 2.0f;
        }
        return norm > 0f ? (sum / norm) * 2f - 1f : 0f; // [0,1] -> [-1,1]
    }

    /** Bilinear interpoliertes Gitter-Value-Noise, Ergebnis in [0,1]. */
    private static float valueNoise(float x, float y, int[] perm) {
        int xi = fastFloor(x);
        int yi = fastFloor(y);
        float xf = x - xi;
        float yf = y - yi;

        float v00 = hashValue(xi, yi, perm);
        float v10 = hashValue(xi + 1, yi, perm);
        float v01 = hashValue(xi, yi + 1, perm);
        float v11 = hashValue(xi + 1, yi + 1, perm);

        float u = smooth(xf);
        float v = smooth(yf);
        float a = lerp(v00, v10, u);
        float b = lerp(v01, v11, u);
        return lerp(a, b, v);
    }

    /** Pseudozufälliger Gitterwert in [0,1] aus zwei Ganzzahlen über die Permutationstabelle. */
    private static float hashValue(int x, int y, int[] perm) {
        int h = perm[(perm[x & 255] + y) & 255];
        return h / 255f;
    }

    private static int[] buildPermutation(long seed) {
        int[] perm = new int[256];
        for (int i = 0; i < 256; i++) {
            perm[i] = i;
        }
        // Deterministischer Fisher-Yates-Shuffle mit einfachem LCG.
        long state = seed == 0 ? 0x9E3779B97F4A7C15L : seed;
        for (int i = 255; i > 0; i--) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            int j = (int) ((state >>> 33) % (i + 1));
            int tmp = perm[i];
            perm[i] = perm[j];
            perm[j] = tmp;
        }
        return perm;
    }

    // ---------- kleine Mathe-Helfer ----------

    private static int fastFloor(float v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    private static float smooth(float t) {
        // Smoothstep 3t²-2t³
        return t * t * (3f - 2f * t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp01(float v) {
        if (v < 0f) {
            return 0f;
        }
        if (v > 1f) {
            return 1f;
        }
        return v;
    }
}
