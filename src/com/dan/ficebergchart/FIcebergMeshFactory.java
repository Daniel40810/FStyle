package com.dan.ficebergchart;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.TerrainFactory;

/**
 * <b>FIcebergMeshFactory</b> &mdash; baut aus einem Wertepaar zwei zusammengeh&ouml;rende
 * K&ouml;rper: den Teil &uuml;ber und den Teil unter der Wasserlinie.
 *
 * <h3>Warum zwei Meshes und nicht eines</h3>
 * <p>Weil sie in verschiedene Bildlagen geh&ouml;ren. Der Teil unter Wasser muss
 * <i>hinter</i> der halbdurchl&auml;ssigen Wasseroberfl&auml;che liegen, der Teil dar&uuml;ber
 * davor. Ein einzelnes Mesh k&ouml;nnte das nur, wenn der Rasterizer w&auml;hrend eines
 * Durchlaufs mischen k&ouml;nnte &mdash; kann er bewusst nicht, er schreibt Pixel. Die
 * Trennung an der Wasserlinie l&ouml;st das ohne jeden Sonderfall im Rasterizer.</p>
 *
 * <h3>Wie aus Zahlen eine Form wird</h3>
 * <p>Das Verh&auml;ltnis der beiden Kennzahlen wird als <b>Rauminhalt</b> umgesetzt,
 * nicht als H&ouml;he. Das ist der ganze Punkt der Darstellung: Wer zwei Drittel
 * verborgen hat, dessen K&ouml;rper hat unter Wasser den doppelten Rauminhalt des
 * sichtbaren &mdash; und nicht die doppelte H&ouml;he, was optisch etwas ganz anderes
 * behaupten w&uuml;rde. N&auml;hert man den oberen Teil als Kegel
 * ({@code V = 1/3 * pi * r^2 * h}) und den unteren als volleren Rumpf
 * ({@code V ~ 2/3 * pi * r^2 * h}), folgt aus gleichem Wasserlinienradius
 * unmittelbar {@code h_oben / h_unten = 2 * sichtbar / verborgen}. Bei einem
 * echten Eisberg (rund 1:8) ergibt das die vertraute, knapp aus dem Wasser
 * ragende Spitze &mdash; ohne dass dieser Wert irgendwo fest verdrahtet w&auml;re.</p>
 *
 * <h3>Die Naht</h3>
 * <p>Beide K&ouml;rper teilen sich exakt denselben Ring bei {@code y = 0}. Erreicht
 * wird das &uuml;ber eine gemeinsame Verformungsfunktion, die in einer <i>globalen</i>
 * H&ouml;henkoordinate rechnet und genau an der Wasserlinie auf null ged&auml;mpft wird.
 * Sonst h&auml;tten beide H&auml;lften dort verschiedene Beulen und es kl&auml;ffte eine Fuge.
 * Nebenbei ist die glatte Taille auch physikalisch richtig: Wellen schleifen
 * einen realen Eisberg genau auf dieser H&ouml;he blank.</p>
 *
 * @author com.dan
 */
public final class FIcebergMeshFactory {

    private FIcebergMeshFactory() { }

    /** Ergebnis: die beiden H&auml;lften plus ihre Ma&szlig;e f&uuml;r Kamera und Beschriftung. */
    public static final class Berg {
        /** Teil oberhalb der Wasserlinie, lokaler Ursprung auf H&ouml;he der Wasserlinie. */
        public final Mesh above;
        /** Teil unterhalb der Wasserlinie, gleicher lokaler Ursprung. */
        public final Mesh below;
        /** H&ouml;he der Spitze &uuml;ber der Wasserlinie. */
        public final float freeboard;
        /** Tiefe des Kiels unter der Wasserlinie. */
        public final float draft;
        /** Radius an der Wasserlinie. */
        public final float waterlineRadius;
        /** Gr&ouml;&szlig;ter vorkommender Radius (unter Wasser, f&uuml;r Trefferpr&uuml;fung). */
        public final float maxRadius;

        Berg(Mesh above, Mesh below, float freeboard, float draft,
             float waterlineRadius, float maxRadius) {
            this.above = above;
            this.below = below;
            this.freeboard = freeboard;
            this.draft = draft;
            this.waterlineRadius = waterlineRadius;
            this.maxRadius = maxRadius;
        }
    }

    /** Gr&ouml;&szlig;ter Radius des Unterwasserteils als Vielfaches des Wasserlinienradius. */
    private static final float BELLY = 1.28f;

    /**
     * Baut einen Eisberg.
     *
     * @param visible   sichtbarer Anteil (&uuml;ber Wasser)
     * @param hidden    verborgener Anteil (unter Wasser)
     * @param radius    Radius an der Wasserlinie in Weltkoordinaten
     * @param rings     vertikale Unterteilungen je H&auml;lfte (&gt;= 3)
     * @param slices    Segmente rundum (&gt;= 8)
     * @param roughness Zerkl&uuml;ftung, 0 (glatt) bis etwa 0.4
     * @param seed      Formsaat &mdash; gleicher Seed, gleiche Silhouette
     */
    public static Berg build(double visible, double hidden, float radius,
                             int rings, int slices, float roughness, long seed) {
        float r = Math.max(0.02f, radius);
        int n = Math.max(3, rings);
        int s = Math.max(8, slices);

        double v = Math.max(0d, visible);
        double h = Math.max(0d, hidden);
        double total = v + h;
        double visibleShare = (total < 1e-9) ? 0.13 : v / total;

        // h_oben / h_unten = 2 * sichtbar / verborgen  (Herleitung siehe Klassenkommentar)
        double hiddenShare = 1d - visibleShare;
        double ratio = (hiddenShare < 1e-6) ? 12d : (2d * visibleShare / hiddenShare);

        float draft = r * 1.55f;
        float freeboard = (float) (draft * ratio);
        // Grenzen rein zur Lesbarkeit: eine unsichtbar flache Spitze traegt keine
        // Beschriftung mehr, ein Turm sprengt jeden Kachelausschnitt.
        freeboard = clamp(freeboard, r * 0.22f, r * 3.4f);

        // Facettiertes Rauschen: Eis bricht entlang ebener Flaechen, es verwittert
        // nicht rund. Ohne diese Stufung sieht jeder Koerper aus wie ein Kiesel.
        TerrainFactory.Displacement shared = waterlineDamped(
                TerrainFactory.faceted(TerrainFactory.fractalNoise(seed, 3), 4));

        // ---- oben: von der Wasserlinie zur Spitze
        float[] ysA = new float[n + 1];
        float[] rsA = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = (float) i / n;
            ysA[i] = freeboard * t;
            // Blockig statt spitz: Der Koerper bleibt lange breit und faellt erst
            // oben schnell ab. Ein einfacher Kegel (r*(1-t)) saehe aus wie ein
            // Segel und behauptete eine Schlankheit, die kein Eisberg hat.
            // Der Ringversatz bricht die Silhouette zusaetzlich in Absaetze auf,
            // wie sie beim Abbrechen ganzer Schollen zurueckbleiben.
            float step = 1f + 0.30f * (hash(seed * 31 + i) - 0.5f) - 0.14f * shelf(t, seed);
            rsA[i] = r * (float) Math.pow(1f - Math.pow(t, 1.9), 0.45) * step;
        }
        rsA[0] = r;
        rsA[n] = 0f;
        // Kein Boden: Die Wasserlinienflaeche gehoert der unteren Haelfte, sonst
        // stuenden dort zwei Scheiben uebereinander und man saehe von unten die
        // unbeleuchtete Unterseite der Spitze statt des Eises im Wasser.
        Mesh above = TerrainFactory.lofted(ysA, rsA, s, roughness,
                remap(shared, 0.5f, 1f), false, false);

        // ---- unten: vom Kiel zur Wasserlinie
        float[] ysB = new float[n + 1];
        float[] rsB = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = (float) i / n;              // 0 = Kiel, 1 = Wasserlinie
            ysB[i] = -draft * (1f - t);
            // Bauch kurz unter der Wasserlinie, dann zum Kiel hin verjuengt.
            float bulge = (float) Math.sin(Math.PI * Math.min(1d, t * 0.92 + 0.08));
            float step = 1f + 0.22f * (hash(seed * 17 + i * 7) - 0.5f);
            rsB[i] = r * (0.18f + 0.82f * (float) Math.pow(t, 0.55))
                    * (1f + (BELLY - 1f) * bulge) * step;
        }
        rsB[n] = r;
        rsB[0] = 0f;
        // Beidseitiger Deckel: Die Schnittflaeche an der Wasserlinie muss von oben
        // (durchs Wasser geschaut) genauso sichtbar sein wie von unten.
        Mesh below = TerrainFactory.lofted(ysB, rsB, s, roughness,
                remap(shared, 0f, 0.5f), false, true, true);

        float maxRadius = 0f;
        for (int i = 0; i <= n; i++) {
            if (rsB[i] > maxRadius) {
                maxRadius = rsB[i];
            }
        }
        maxRadius *= (1f + roughness);

        return new Berg(above, below, freeboard, draft, r, maxRadius);
    }

    // ---------------------------------------------------------------- intern

    /**
     * Bildet den lokalen H&ouml;henparameter einer H&auml;lfte auf den globalen ab
     * ({@code 0} = Kiel, {@code 0.5} = Wasserlinie, {@code 1} = Spitze).
     */
    private static TerrainFactory.Displacement remap(final TerrainFactory.Displacement d,
                                                      final float lo, final float hi) {
        return new TerrainFactory.Displacement() {
            @Override
            public float at(float theta, float t) {
                return d.at(theta, lo + (hi - lo) * t);
            }
        };
    }

    /** D&auml;mpft eine Verformung an der Wasserlinie ({@code g = 0.5}) auf null. */
    private static TerrainFactory.Displacement waterlineDamped(final TerrainFactory.Displacement d) {
        return new TerrainFactory.Displacement() {
            @Override
            public float at(float theta, float g) {
                float dist = Math.abs(g - 0.5f) / 0.5f;    // 0 an der Wasserlinie, 1 an den Enden
                float damp = smoothstep(0f, 0.34f, dist);
                return d.at(theta, g) * damp;
            }
        };
    }

    /**
     * Eine Absatzkante auf zuf&auml;lliger H&ouml;he: 0 unterhalb, 1 oberhalb. Bildet die
     * Stufe nach, die zur&uuml;ckbleibt, wenn eine ganze Scholle abbricht.
     */
    private static float shelf(float t, long seed) {
        float at = 0.28f + 0.42f * hash(seed * 7919 + 5);
        return smoothstep(at - 0.05f, at + 0.05f, t);
    }

    /** Deterministisches Rauschen in [0,1) aus einem Ganzzahlschl&uuml;ssel. */
    private static float hash(long key) {
        long x = key * 0x9E3779B97F4A7C15L;
        x ^= (x >>> 29);
        x *= 0xBF58476D1CE4E5B9L;
        x ^= (x >>> 32);
        return (float) ((x >>> 11) / (double) (1L << 53));
    }

    private static float smoothstep(float a, float b, float x) {
        float t = clamp((x - a) / (b - a), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
