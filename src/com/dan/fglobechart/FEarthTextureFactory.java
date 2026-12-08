package com.dan.fglobechart;

import com.dan.fstyle.FColors;
import com.dan.rayphong.texture.Texture;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Bäckt eine äquirektangulare Erd-Diffusetextur aus den eingebetteten
 * Küstenlinien ({@link FCoastlineData}) — ohne jedes Bild-Asset, rein gemalt.
 *
 * <p>Das UV-Layout entspricht {@link com.dan.rayphong.MeshFactory#sphere},
 * also {@code u = (lon+180)/360} nach rechts und {@code v = (90-lat)/180}
 * nach unten. Die erzeugte {@link Texture} kann direkt per
 * {@link com.dan.rayphong.PhongMaterial#withDiffuseMap(Texture)} an den
 * Phong-Shader gehängt werden.</p>
 *
 * <p>Das Backen ist teuer genug, um es nicht pro Frame zu machen —
 * {@link FGlobeChart} cached das Ergebnis und erneuert es nur, wenn sich
 * Farben, Auflösung oder Gitter-Einstellungen ändern.</p>
 *
 * @author com.dan
 */
public final class FEarthTextureFactory {

    private FEarthTextureFactory() { }

    /**
     * Malt die Erdkarte in ein {@link BufferedImage}.
     *
     * @param width         Texturbreite in Pixeln (typ. 1024, sollte 2:1 zur Höhe stehen)
     * @param height        Texturhöhe in Pixeln (typ. 512)
     * @param ocean         Ozeanfarbe
     * @param land          Landfarbe
     * @param coast         Küstenlinienfarbe, {@code null} = keine Kontur
     * @param graticule     Gitternetzfarbe, {@code null} = kein Gitter
     * @param graticuleStep Gitterabstand in Grad (typ. 15 oder 30), &lt;= 0 = kein Gitter
     */
    public static BufferedImage paintEarth(int width, int height,
                                            Color ocean, Color land,
                                            Color coast, Color graticule,
                                            int graticuleStep) {
        int w = Math.max(64, width);
        int h = Math.max(32, height);

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            paintOcean(g, w, h, ocean);
            paintGraticule(g, w, h, graticule, graticuleStep);
            paintLand(g, w, h, land, coast);
            paintPolarCaps(g, w, h, ocean, land);
        } finally {
            g.dispose();
        }
        return img;
    }

    /**
     * Wie {@link #paintEarth}, liefert aber direkt eine RayPhong-{@link Texture}
     * (Wrap-Modus {@code REPEAT}, damit der Nahtübergang bei u=0/u=1 sauber ist).
     */
    public static Texture buildEarthTexture(int width, int height,
                                             Color ocean, Color land,
                                             Color coast, Color graticule,
                                             int graticuleStep) {
        BufferedImage img = paintEarth(width, height, ocean, land, coast, graticule, graticuleStep);
        return toTexture("f-globe-earth", img);
    }

    /** Kopiert ein {@link BufferedImage} in eine RayPhong-{@link Texture} (sRGB 0..1, linear kopiert). */
    public static Texture toTexture(String name, BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        Texture tex = new Texture(name, w, h);
        tex.setWrapMode(Texture.WrapMode.REPEAT);
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            img.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++) {
                int rgb = row[x];
                tex.setPixel(x, y,
                        ((rgb >> 16) & 0xFF) / 255f,
                        ((rgb >> 8) & 0xFF) / 255f,
                        (rgb & 0xFF) / 255f);
            }
        }
        return tex;
    }

    // ---------------------------------------------------------------- intern

    private static void paintOcean(Graphics2D g, int w, int h, Color ocean) {
        g.setPaint(oceanPaint(h, ocean));
        g.fillRect(0, 0, w, h);
    }

    /**
     * Tiefengradient des Ozeans: Äquator etwas heller als die Polregionen.
     * Ausgelagert, damit die Nordkappe exakt denselben Verlauf benutzen kann
     * und dort keine sichtbare Kante entsteht.
     */
    private static GradientPaint oceanPaint(int h, Color ocean) {
        Color base = ocean != null ? ocean : new Color(0x0B1B2B);
        // Bewusst schwach: ein kräftiger Verlauf legt bei Polansicht einen
        // dunklen Ring um die halbe Kugel, weil Iso-Breitengrade dort als
        // konzentrische Kreise erscheinen.
        return new GradientPaint(0, 0, FColors.darken(base, 0.12f),
                                 0, h / 2f, FColors.lighten(base, 0.05f), true);
    }

    private static void paintGraticule(Graphics2D g, int w, int h, Color graticule, int step) {
        if (graticule == null || step <= 0) {
            return;
        }
        g.setColor(graticule);
        g.setStroke(new BasicStroke(1f));
        for (int lon = -180 + step; lon < 180; lon += step) {
            float x = FGeoUtil.toU(lon) * w;
            g.drawLine(Math.round(x), 0, Math.round(x), h);
        }
        for (int lat = -90 + step; lat < 90; lat += step) {
            float y = FGeoUtil.toV(lat) * h;
            g.drawLine(0, Math.round(y), w, Math.round(y));
        }
        // Äquator und Nullmeridian kräftiger.
        g.setColor(FColors.withAlpha(graticule, Math.min(255, graticule.getAlpha() * 2)));
        g.setStroke(new BasicStroke(1.6f));
        g.drawLine(0, Math.round(h / 2f), w, Math.round(h / 2f));
        g.drawLine(Math.round(w / 2f), 0, Math.round(w / 2f), h);
    }

    private static void paintLand(Graphics2D g, int w, int h, Color land, Color coast) {
        List<double[]> polys = FCoastlineData.polygons();
        if (polys.isEmpty()) {
            return;
        }
        Color fill = land != null ? land : new Color(0x1D3D3A);
        g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        for (int p = 0; p < polys.size(); p++) {
            double[] poly = polys.get(p);
            int n = poly.length / 2;

            Path2D.Float fillPath = new Path2D.Float(Path2D.WIND_NON_ZERO, n + 1);
            // Die Kontur wird getrennt aufgebaut: Segmente, die exakt auf der
            // Datumsgrenze liegen, sind reine Schnittkanten der GSHHG-Daten und
            // keine echte Küste. Würde man sie mitzeichnen, stünde auf der Kugel
            // bei u=0/u=1 ein durchgehender senkrechter Strich (z. B. quer durch
            // die Antarktis).
            Path2D.Float coastPath = new Path2D.Float(Path2D.WIND_NON_ZERO, n + 1);
            boolean penDown = false;

            for (int i = 0; i < n; i++) {
                // Dieselbe Projektion wie die Pins: FGeoUtil ist die einzige
                // Quelle der Wahrheit für lon/lat -> u/v (inkl. Ost-West-Spiegelung).
                float x = FGeoUtil.toU(poly[i * 2]) * w;
                float y = FGeoUtil.toV(poly[i * 2 + 1]) * h;

                if (i == 0) {
                    fillPath.moveTo(x, y);
                } else {
                    fillPath.lineTo(x, y);
                }

                if (i > 0 && !(onDateline(poly[(i - 1) * 2]) && onDateline(poly[i * 2]))) {
                    if (!penDown) {
                        coastPath.moveTo(FGeoUtil.toU(poly[(i - 1) * 2]) * w,
                                         FGeoUtil.toV(poly[(i - 1) * 2 + 1]) * h);
                        penDown = true;
                    }
                    coastPath.lineTo(x, y);
                } else {
                    penDown = false;
                }
            }
            fillPath.closePath();

            g.setColor(fill);
            g.fill(fillPath);
            if (coast != null) {
                g.setColor(coast);
                g.draw(coastPath);
            }
        }
    }

    /** Liegt der Längengrad auf der Datumsgrenze (Schnittkante der GSHHG-Polygone)? */
    private static boolean onDateline(double lonDeg) {
        return Math.abs(Math.abs(lonDeg) - 180.0) < 0.02;
    }

    /** Ab diesem Breitengrad wird die Polkappe einfarbig durchgezogen. */
    private static final double CAP_LAT = 84.0;

    /**
     * Zieht Nord- und Südkappe einfarbig durch.
     *
     * <p>Nötig, weil ein äquirektangulares Bild an den Polen auf einen Punkt
     * zusammenläuft: jede Kante in den obersten/untersten Bildzeilen wird auf
     * der Kugel zu einem radialen Streifen, und die Naht bei u=0/u=1 endet als
     * harter Strich im Pol. Eine einfarbige Kappe ist an dieser Stelle nicht
     * nur hübscher, sondern auch geografisch korrekt: nördlich von 84° liegt
     * kein Land mehr, südlich von -84° ausschließlich Antarktis.</p>
     *
     * <p>Beide Kappen benutzen bewusst exakt dieselbe Farbe wie ihre Umgebung
     * (Nordkappe den Ozean-Verlauf, Südkappe die Landfarbe) — jede Abweichung
     * würde sich auf der Kugel als scharf umrissene Scheibe zeigen.</p>
     */
    private static void paintPolarCaps(Graphics2D g, int w, int h, Color ocean, Color land) {
        int capN = Math.max(1, Math.round(FGeoUtil.toV(CAP_LAT) * h));
        g.setPaint(oceanPaint(h, ocean));
        g.fillRect(0, 0, w, capN);

        int capS = Math.min(h - 1, Math.round(FGeoUtil.toV(-CAP_LAT) * h));
        g.setColor(land != null ? land : new Color(0x1D3D3A));
        g.fillRect(0, capS, w, h - capS);
    }
}
