package com.dan.fshatterpanel;

import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Zerlegt ein Rechteck in Voronoi-Zellen und liefert daraus die Glasscherben
 * fuer {@link FShatterPanel}.
 *
 * <p>Verfahren: fuer jeden Saatpunkt startet die Zelle als volles Rechteck und
 * wird gegen die Mittelsenkrechte zu jedem anderen Saatpunkt geschnitten
 * (Halbebenen-Clipping nach Sutherland&ndash;Hodgman). Das ist O(n^2), bei den
 * ueblichen 20&ndash;120 Scherben aber deutlich unter einer Millisekunde und
 * kommt ohne Fremdbibliothek aus.</p>
 *
 * <p>Die Klasse ist ein JavaBean: No-Arg-Konstruktor, Properties fuer
 * Scherbenzahl, Muster und Zufallssaat.</p>
 *
 * @author com.dan
 */
public final class FVoronoiShatter {

    /** Zellen mit kleinerer Flaeche werden verworfen (Pixel^2). */
    private static final float MIN_AREA = 6f;

    private int shardCount = 42;
    private FShatterPattern pattern = FShatterPattern.RADIAL;
    /** 0 = bei jedem Aufruf ein neues Bruchbild. */
    private long randomSeed = 0L;

    public FVoronoiShatter() { }

    public FVoronoiShatter(int shardCount, FShatterPattern pattern) {
        setShardCount(shardCount);
        setPattern(pattern);
    }

    // =========================================================================
    //  Hauptmethode
    // =========================================================================

    /**
     * Zerlegt das Rechteck {@code 0,0,w,h}.
     *
     * @param w       Breite in Pixeln
     * @param h       Hoehe in Pixeln
     * @param impactX X-Koordinate des Einschlagpunkts
     * @param impactY Y-Koordinate des Einschlagpunkts
     * @return Scherben in Ruhelage; nie {@code null}, ggf. leer
     */
    public List<FShatterFragment> shatter(float w, float h, float impactX, float impactY) {
        List<FShatterFragment> out = new ArrayList<FShatterFragment>();
        if (w <= 2f || h <= 2f) {
            return out;
        }

        Random rnd = (randomSeed == 0L) ? new Random() : new Random(randomSeed);

        int n = Math.max(2, shardCount);
        float[] sx = new float[n];
        float[] sy = new float[n];
        int count = seeds(sx, sy, n, w, h, impactX, impactY, rnd);

        // Arbeitspuffer: jeder Schnitt fuegt hoechstens einen Punkt hinzu.
        int cap = count + 16;
        float[] px = new float[cap];
        float[] py = new float[cap];
        float[] qx = new float[cap];
        float[] qy = new float[cap];

        for (int i = 0; i < count; i++) {
            px[0] = 0f;  py[0] = 0f;
            px[1] = w;   py[1] = 0f;
            px[2] = w;   py[2] = h;
            px[3] = 0f;  py[3] = h;
            int np = 4;

            for (int j = 0; j < count && np >= 3; j++) {
                if (i == j) {
                    continue;
                }
                float nx = sx[j] - sx[i];
                float ny = sy[j] - sy[i];
                if (nx == 0f && ny == 0f) {
                    continue;
                }
                float ax = (sx[i] + sx[j]) * 0.5f;
                float ay = (sy[i] + sy[j]) * 0.5f;

                np = clipHalfPlane(px, py, np, ax, ay, nx, ny, qx, qy);

                // Ergebnis zurueckkopieren
                for (int k = 0; k < np; k++) {
                    px[k] = qx[k];
                    py[k] = qy[k];
                }
            }

            if (np < 3) {
                continue;
            }

            float area = polygonArea(px, py, np);
            if (Math.abs(area) < MIN_AREA) {
                continue;
            }

            Path2D.Float path = new Path2D.Float(Path2D.WIND_NON_ZERO, np + 1);
            path.moveTo(px[0], py[0]);
            for (int k = 1; k < np; k++) {
                path.lineTo(px[k], py[k]);
            }
            path.closePath();

            float[] c = centroid(px, py, np, area);
            FShatterFragment f = new FShatterFragment(path, c[0], c[1]);
            f.impactDistance = (float) Math.hypot(c[0] - impactX, c[1] - impactY);
            out.add(f);
        }

        return out;
    }

    // =========================================================================
    //  Saatpunkte
    // =========================================================================

    private int seeds(float[] sx, float[] sy, int n, float w, float h,
                      float ix, float iy, Random rnd) {
        switch (pattern) {
            case RANDOM:
                return seedsRandom(sx, sy, n, w, h, rnd);
            case GRID_JITTER:
                return seedsGrid(sx, sy, n, w, h, rnd);
            case SPIDER_WEB:
                return seedsWeb(sx, sy, n, w, h, ix, iy, rnd);
            case RADIAL:
            default:
                return seedsRadial(sx, sy, n, w, h, ix, iy, rnd);
        }
    }

    private int seedsRandom(float[] sx, float[] sy, int n, float w, float h, Random rnd) {
        for (int i = 0; i < n; i++) {
            sx[i] = rnd.nextFloat() * w;
            sy[i] = rnd.nextFloat() * h;
        }
        return n;
    }

    private int seedsRadial(float[] sx, float[] sy, int n, float w, float h,
                            float ix, float iy, Random rnd) {
        float maxR = (float) Math.hypot(Math.max(ix, w - ix), Math.max(iy, h - iy));
        // Erster Saatpunkt genau am Einschlag: dort entsteht die feinste Scherbe.
        sx[0] = clamp(ix, 1f, w - 1f);
        sy[0] = clamp(iy, 1f, h - 1f);
        for (int i = 1; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2.0;
            // Exponent > 1 draengt die Punkte zum Einschlag hin.
            double r = maxR * Math.pow(rnd.nextDouble(), 1.7);
            sx[i] = clamp((float) (ix + Math.cos(a) * r), 0.5f, w - 0.5f);
            sy[i] = clamp((float) (iy + Math.sin(a) * r), 0.5f, h - 0.5f);
        }
        return n;
    }

    private int seedsGrid(float[] sx, float[] sy, int n, float w, float h, Random rnd) {
        double ratio = w / (double) h;
        int cols = Math.max(2, (int) Math.round(Math.sqrt(n * ratio)));
        int rows = Math.max(2, (int) Math.ceil(n / (double) cols));
        float cw = w / cols;
        float ch = h / rows;

        int i = 0;
        for (int r = 0; r < rows && i < n; r++) {
            for (int c = 0; c < cols && i < n; c++) {
                float jx = (rnd.nextFloat() - 0.5f) * cw * 0.7f;
                float jy = (rnd.nextFloat() - 0.5f) * ch * 0.7f;
                sx[i] = clamp(cw * (c + 0.5f) + jx, 0.5f, w - 0.5f);
                sy[i] = clamp(ch * (r + 0.5f) + jy, 0.5f, h - 0.5f);
                i++;
            }
        }
        return i;
    }

    private int seedsWeb(float[] sx, float[] sy, int n, float w, float h,
                         float ix, float iy, Random rnd) {
        float maxR = (float) Math.hypot(Math.max(ix, w - ix), Math.max(iy, h - iy));
        int rings = Math.max(2, (int) Math.round(Math.sqrt(n / 2.0)));
        int spokes = Math.max(3, n / rings);

        sx[0] = clamp(ix, 1f, w - 1f);
        sy[0] = clamp(iy, 1f, h - 1f);
        int i = 1;
        double spokeOffset = rnd.nextDouble() * Math.PI * 2.0;

        for (int r = 1; r <= rings && i < n; r++) {
            double rr = maxR * Math.pow(r / (double) rings, 1.35);
            for (int s = 0; s < spokes && i < n; s++) {
                double a = spokeOffset + (s / (double) spokes) * Math.PI * 2.0
                        + (rnd.nextDouble() - 0.5) * 0.18;
                double rj = rr * (0.88 + rnd.nextDouble() * 0.24);
                sx[i] = clamp((float) (ix + Math.cos(a) * rj), 0.5f, w - 0.5f);
                sy[i] = clamp((float) (iy + Math.sin(a) * rj), 0.5f, h - 0.5f);
                i++;
            }
        }
        return i;
    }

    // =========================================================================
    //  Geometrie
    // =========================================================================

    /**
     * Schneidet ein Polygon gegen die Halbebene
     * {@code (p - a) * n <= 0} (Sutherland&ndash;Hodgman).
     *
     * @return Anzahl der Punkte im Ergebnis (in {@code ox}/{@code oy})
     */
    private static int clipHalfPlane(float[] xs, float[] ys, int n,
                                     float ax, float ay, float nx, float ny,
                                     float[] ox, float[] oy) {
        int m = 0;
        for (int i = 0; i < n; i++) {
            int k = (i + 1) % n;
            float x1 = xs[i], y1 = ys[i];
            float x2 = xs[k], y2 = ys[k];

            float d1 = (x1 - ax) * nx + (y1 - ay) * ny;
            float d2 = (x2 - ax) * nx + (y2 - ay) * ny;

            boolean in1 = d1 <= 0f;
            boolean in2 = d2 <= 0f;

            if (in1) {
                if (m < ox.length) {
                    ox[m] = x1; oy[m] = y1; m++;
                }
            }
            if (in1 != in2) {
                float denom = d1 - d2;
                if (denom != 0f && m < ox.length) {
                    float t = d1 / denom;
                    ox[m] = x1 + (x2 - x1) * t;
                    oy[m] = y1 + (y2 - y1) * t;
                    m++;
                }
            }
        }
        return m;
    }

    /** Vorzeichenbehaftete Flaeche (Shoelace). */
    private static float polygonArea(float[] xs, float[] ys, int n) {
        float a = 0f;
        for (int i = 0; i < n; i++) {
            int k = (i + 1) % n;
            a += xs[i] * ys[k] - xs[k] * ys[i];
        }
        return a * 0.5f;
    }

    /** Flaechenschwerpunkt; faellt bei entarteten Zellen auf den Mittelwert zurueck. */
    private static float[] centroid(float[] xs, float[] ys, int n, float area) {
        if (Math.abs(area) < 1e-4f) {
            float mx = 0f, my = 0f;
            for (int i = 0; i < n; i++) {
                mx += xs[i];
                my += ys[i];
            }
            return new float[] { mx / n, my / n };
        }
        float cx = 0f, cy = 0f;
        for (int i = 0; i < n; i++) {
            int k = (i + 1) % n;
            float cross = xs[i] * ys[k] - xs[k] * ys[i];
            cx += (xs[i] + xs[k]) * cross;
            cy += (ys[i] + ys[k]) * cross;
        }
        float f = 1f / (6f * area);
        return new float[] { cx * f, cy * f };
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // =========================================================================
    //  JavaBean-Properties
    // =========================================================================

    public int getShardCount() { return shardCount; }
    public void setShardCount(int n) { this.shardCount = Math.max(2, Math.min(400, n)); }

    public FShatterPattern getPattern() { return pattern; }
    public void setPattern(FShatterPattern p) {
        this.pattern = (p == null) ? FShatterPattern.RADIAL : p;
    }

    public long getRandomSeed() { return randomSeed; }
    /** {@code 0} = bei jedem Bruch ein neues Muster, sonst reproduzierbar. */
    public void setRandomSeed(long seed) { this.randomSeed = seed; }
}
