package com.dan.fdataterrain;

import java.awt.Color;

/**
 * Aufgelöste Farbrampe: bildet einen normierten Wert {@code t ∈ [0,1]} auf eine Farbe ab.
 *
 * <p>Intern eine 256-Einträge-Lookup-Tabelle aus vorab interpolierten RGB-Werten. Der
 * Fragment-Shader wird pro Pixel aufgerufen — eine LUT vermeidet dort jede
 * Farbinterpolation und jede {@link Color}-Allokation.</p>
 *
 * <p>Instanzen sind unveränderlich und damit gefahrlos zwischen Renderdurchläufen
 * wiederverwendbar.</p>
 */
public final class FTerrainColorRamp {

    /** Auflösung der Lookup-Tabelle. */
    public static final int LUT_SIZE = 256;

    private final int[] lut; // 0xRRGGBB, ohne Alpha
    private final Color[] stops;
    private final float[] positions; // aufsteigend, [0]=0, [n-1]=1

    private FTerrainColorRamp(Color[] stops, float[] positions) {
        this.stops = stops;
        this.positions = positions;
        this.lut = new int[LUT_SIZE];
        buildLut();
    }

    /** Rampe aus einer eingebauten Palette (inklusive deren Stützstellen, falls definiert). */
    public static FTerrainColorRamp of(FTerrainPalette palette) {
        FTerrainPalette p = (palette == null) ? FTerrainPalette.WINE_TEAL : palette;
        return of(p.getStops(), p.getPositions());
    }

    /**
     * Rampe aus beliebigen Stützfarben — der Einstiegspunkt für ColorAdmin-Paletten
     * (siehe {@code FTerrainPaletteAdapter}).
     *
     * @param stops mindestens eine Farbe; {@code null}-Einträge werden übersprungen
     */
    public static FTerrainColorRamp of(Color[] stops) {
        return of(stops, null);
    }

    /**
     * Rampe mit frei wählbaren Stützstellen.
     *
     * <p>Ohne {@code positions} liegen die Farben gleichmäßig über {@code 0..1}. Mit
     * {@code positions} lässt sich ein Übergang gezielt platzieren — genau das braucht eine
     * Geländepalette für eine Schneegrenze: der Sprung von Fels auf Schnee soll bei einer
     * bestimmten Höhe passieren, nicht dort, wo die Anzahl der Farben ihn zufällig hinlegt.</p>
     *
     * @param stops     mindestens eine Farbe; {@code null}-Einträge werden übersprungen
     * @param positions aufsteigende Werte in {@code [0,1]}, gleiche Länge wie {@code stops};
     *                  {@code null} bedeutet gleichmäßige Verteilung
     */
    public static FTerrainColorRamp of(Color[] stops, float[] positions) {
        if (stops == null) {
            return of(FTerrainPalette.WINE_TEAL);
        }
        int n = 0;
        for (int i = 0; i < stops.length; i++) {
            if (stops[i] != null) {
                n++;
            }
        }
        if (n == 0) {
            return of(FTerrainPalette.WINE_TEAL);
        }
        Color[] clean = new Color[n];
        float[] pos = new float[n];
        int k = 0;
        for (int i = 0; i < stops.length; i++) {
            if (stops[i] == null) {
                continue;
            }
            clean[k] = stops[i];
            pos[k] = (positions != null && i < positions.length)
                    ? positions[i] : (n == 1 ? 0f : k / (float) (n - 1));
            k++;
        }
        // Stützstellen härten: Ränder festnageln und Monotonie erzwingen, damit eine
        // fehlerhafte Palette keine Division durch null oder rückwärts laufende Segmente
        // erzeugt.
        pos[0] = 0f;
        pos[n - 1] = 1f;
        for (int i = 1; i < n; i++) {
            if (pos[i] < pos[i - 1]) {
                pos[i] = pos[i - 1];
            }
        }
        return new FTerrainColorRamp(clean, pos);
    }

    private void buildLut() {
        int segments = stops.length - 1;
        for (int i = 0; i < LUT_SIZE; i++) {
            float t = (float) i / (LUT_SIZE - 1);
            int rgb;
            if (segments <= 0) {
                rgb = stops[0].getRGB() & 0xFFFFFF;
            } else {
                int idx = 0;
                while (idx < segments - 1 && t > positions[idx + 1]) {
                    idx++;
                }
                float p0 = positions[idx];
                float p1 = positions[idx + 1];
                float width = p1 - p0;
                float f = (width <= 1e-6f) ? 0f : (t - p0) / width;
                if (f < 0f) {
                    f = 0f;
                } else if (f > 1f) {
                    f = 1f;
                }
                Color a = stops[idx];
                Color b = stops[idx + 1];
                int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * f);
                int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * f);
                int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * f);
                rgb = (r << 16) | (g << 8) | bl;
            }
            lut[i] = rgb;
        }
    }

    /** Kopie der Stützstellen (Position jeder Farbe auf {@code 0..1}). */
    public float[] getPositions() {
        return positions.clone();
    }

    /** Packed {@code 0xRRGGBB} für {@code t}; {@code t} wird auf {@code [0,1]} geklemmt. */
    public int rgbAt(float t) {
        int i = (int) (t * (LUT_SIZE - 1) + 0.5f);
        if (i < 0) {
            i = 0;
        } else if (i >= LUT_SIZE) {
            i = LUT_SIZE - 1;
        }
        return lut[i];
    }

    /** Wie {@link #rgbAt(float)}, aber als AWT-Farbe (allokiert — nicht im Shader nutzen). */
    public Color colorAt(float t) {
        return new Color(rgbAt(t));
    }

    /** Kopie der Stützfarben. */
    public Color[] getStops() {
        return stops.clone();
    }
}
