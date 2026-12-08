package com.dan.fglobechart;

import com.dan.rayphong.Vec3;

/**
 * Geodätische Hilfsfunktionen für {@link FGlobeChart}.
 *
 * <p>Die Konvention ist exakt auf das UV-Layout von
 * {@link com.dan.rayphong.MeshFactory#sphere(float, int, int)} abgestimmt:
 * {@code u = (180 - lon) / 360} (Längengrad) und {@code v = (90 - lat) / 180}
 * (Breitengrad, Nordpol = 0). Dadurch liegt ein Pin an einer Geo-Koordinate
 * exakt über dem passenden Texel der äquirektangularen Erdtextur.</p>
 *
 * <p><b>Warum {@code 180 - lon} und nicht {@code lon + 180}?</b> Die
 * Kugelparametrisierung von {@code MeshFactory} läuft mit steigendem {@code u}
 * von {@code +X} über {@code +Z} nach {@code -X}. Die Kamera von FGlobeChart
 * blickt entlang {@code -Z}, sieht also {@code +X} rechts. Mit der naiven
 * Zuordnung {@code u = (lon+180)/360} würde der Längengrad nach rechts
 * <i>abnehmen</i> — der Globus erschiene spiegelverkehrt. Die Umkehrung dreht
 * die Händigkeit gerade um, sodass Osten wie auf einem echten Globus rechts
 * liegt. {@link FEarthTextureFactory} malt die Karte mit derselben Funktion,
 * beide bleiben also zwangsläufig konsistent.</p>
 *
 * <p>Reine Utility-Klasse — nicht instanziierbar.</p>
 *
 * @author com.dan
 */
public final class FGeoUtil {

    private FGeoUtil() { }

    /**
     * Wandelt eine Geo-Koordinate in eine kartesische Position auf einer Kugel
     * mit Mittelpunkt im Ursprung.
     *
     * @param latDeg Breitengrad in Grad, -90 (Südpol) .. +90 (Nordpol)
     * @param lonDeg Längengrad in Grad, -180 .. +180 (wird normalisiert)
     * @param radius Kugelradius
     */
    public static Vec3 toVec3(double latDeg, double lonDeg, float radius) {
        double phi = Math.toRadians(90.0 - clampLat(latDeg));       // 0 am Nordpol
        double theta = toU(lonDeg) * 2.0 * Math.PI;                  // identisch zum Mesh-UV
        double ring = Math.sin(phi);
        return new Vec3(
                (float) (radius * ring * Math.cos(theta)),
                (float) (radius * Math.cos(phi)),
                (float) (radius * ring * Math.sin(theta)));
    }

    /** Einheits-Normale (nach außen) an der Geo-Koordinate. */
    public static Vec3 normalAt(double latDeg, double lonDeg) {
        return toVec3(latDeg, lonDeg, 1f);
    }

    /**
     * Texturkoordinate u (0..1) für einen Längengrad. Bewusst gespiegelt
     * ({@code 180 - lon}), damit Osten auf dem Globus rechts liegt — siehe
     * Klassenkommentar.
     */
    public static float toU(double lonDeg) {
        return (float) ((180.0 - wrapLonKeepingEdges(lonDeg)) / 360.0);
    }

    /**
     * Faltet einen Längengrad nach [-180, +180] und lässt dabei {@code +180}
     * ausdrücklich stehen (im Gegensatz zu {@link #normalizeLon(double)}, das
     * daraus {@code -180} macht).
     *
     * <p>Für einen einzelnen Punkt sind beide Werte derselbe Meridian, für ein
     * Polygon aber nicht: die GSHHG-Küstenlinien sind an der Datumsgrenze
     * getrennt, die Osthälfte endet auf {@code +180} und die Westhälfte auf
     * {@code -180}. Würden beide auf dieselbe Texturkante fallen, liefe die
     * Osthälfte der Antarktis einmal quer über die ganze Karte und ihre Füllung
     * bräche zusammen — sichtbar als dunkler Keil am Südpol.</p>
     */
    private static double wrapLonKeepingEdges(double lonDeg) {
        double l = lonDeg % 360.0;
        if (l > 180.0) {
            l -= 360.0;
        } else if (l < -180.0) {
            l += 360.0;
        }
        return l;
    }

    /** Texturkoordinate v (0..1) für einen Breitengrad, Nordpol = 0. */
    public static float toV(double latDeg) {
        return (float) ((90.0 - clampLat(latDeg)) / 180.0);
    }

    /** Klemmt einen Breitengrad auf -90..+90. */
    public static double clampLat(double latDeg) {
        return latDeg < -90.0 ? -90.0 : (latDeg > 90.0 ? 90.0 : latDeg);
    }

    /** Normalisiert einen Längengrad auf das Intervall [-180, 180). */
    public static double normalizeLon(double lonDeg) {
        double l = (lonDeg + 180.0) % 360.0;
        if (l < 0) {
            l += 360.0;
        }
        return l - 180.0;
    }

    /**
     * Großkreis-Distanz zwischen zwei Geo-Koordinaten in Kilometern
     * (Haversine, mittlerer Erdradius 6371 km).
     */
    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double p1 = Math.toRadians(clampLat(lat1));
        double p2 = Math.toRadians(clampLat(lat2));
        double dp = p2 - p1;
        double dl = Math.toRadians(normalizeLon(lon2) - normalizeLon(lon1));
        double a = Math.sin(dp / 2) * Math.sin(dp / 2)
                + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return 2 * 6371.0 * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    /** Formatiert eine Koordinate als {@code "48.14° N, 11.58° O"}. */
    public static String format(double latDeg, double lonDeg) {
        double la = clampLat(latDeg);
        double lo = normalizeLon(lonDeg);
        return String.format("%.2f° %s, %.2f° %s",
                Math.abs(la), la >= 0 ? "N" : "S",
                Math.abs(lo), lo >= 0 ? "O" : "W");
    }
}
