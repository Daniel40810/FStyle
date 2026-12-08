package com.dan.rayphong;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>TerrainFactory</b> &mdash; unregelm&auml;&szlig;ige Naturk&ouml;rper aus gestapelten Ringen.
 *
 * <p>Klippen, Inseln, Felsen, Eisberge und D&uuml;nen sind geometrisch dasselbe:
 * ein Stapel waagerechter Ringe mit vorgegebenem Radius, dessen Mantel
 * anschlie&szlig;end verbeult wird. Genau das ist {@link #lofted}. Was einen Felsen
 * von einem Eisberg unterscheidet, steckt nicht in der Bauweise, sondern in
 * Profil und Rauschen &mdash; beides gibt der Aufrufer vor.</p>
 *
 * <p><b>Warum kein Rauschen aus einer Bibliothek?</b> Ein Perlin- oder
 * Simplex-Generator br&auml;uchte Gradiententabellen und w&auml;re hier ma&szlig;los
 * &uuml;berdimensioniert: Auf einem Ring mit zwei bis drei Dutzend Segmenten reicht
 * eine Summe weniger Sinusglieder, um Beulen ohne erkennbare Periode zu
 * erzeugen. Entscheidend ist nur, dass das Rauschen in {@code theta}
 * <i>periodisch</i> ist, sonst klafft an der Naht eine Kante &mdash; deshalb
 * gehen ausschlie&szlig;lich ganzzahlige Vielfache von {@code theta} ein.</p>
 *
 * <p>Die Normalen entstehen nicht aus der Formel, sondern aus zentralen
 * Differenzen der Nachbarpunkte im Gitter. Das ist der einzige Weg, der bei
 * beliebigem Rauschen korrekt bleibt, und er schlie&szlig;t die Naht sauber, weil
 * der Nachbar &uuml;ber die Ringgrenze hinweg gesucht wird.</p>
 *
 * @author com.dan
 */
public final class TerrainFactory {

    private TerrainFactory() { }

    /**
     * Radiale Verformung des Mantels.
     *
     * @see #fractalNoise(long, int)
     */
    public interface Displacement {
        /**
         * @param theta Winkel rundum in Radiant (muss periodisch behandelt werden)
         * @param t     H&ouml;henparameter 0..1 von unten nach oben
         * @return Verformung in [-1, 1]
         */
        float at(float theta, float t);
    }

    /**
     * Deterministisches, nahtfreies Fraktalrauschen aus &uuml;berlagerten Sinusgliedern.
     *
     * @param seed    Zufallssaat &mdash; gleicher Seed ergibt immer denselben K&ouml;rper
     * @param octaves Anzahl Oktaven, 1..5 (jede weitere feiner und schw&auml;cher)
     */
    public static Displacement fractalNoise(final long seed, final int octaves) {
        final int oct = Math.max(1, Math.min(5, octaves));
        final float phase = (seed % 1000L) * 0.017f;
        return new Displacement() {
            @Override
            public float at(float theta, float t) {
                float sum = 0f;
                float amp = 1f;
                float total = 0f;
                for (int i = 0; i < oct; i++) {
                    int harmonic = 2 + i * 3;      // ganzzahlig -> periodisch in theta
                    float f = (float) (Math.sin(theta * harmonic + phase * (i + 1) + t * (3.1f + i))
                            * 0.6 + Math.sin(theta * (harmonic + 1) - t * (2.3f + i * 1.7f) + phase) * 0.4);
                    sum += f * amp;
                    total += amp;
                    amp *= 0.52f;
                }
                return sum / total;
            }
        };
    }

    /**
     * Quantisiert eine Verformung auf wenige Stufen und erzeugt damit ebene
     * Facetten statt weicher Beulen.
     *
     * <p>Der Unterschied zwischen einem Findling und einem Eisbrocken liegt
     * genau hier: Fels verwittert rund, kristallines Material bricht entlang
     * ebener Fl&auml;chen. Eine Stufenfunktion auf demselben Rauschen liefert
     * diesen Charakter, ohne dass ein zweites Verfahren n&ouml;tig w&auml;re.</p>
     *
     * @param levels Anzahl Stufen je Vorzeichen, 2..12
     */
    public static Displacement faceted(final Displacement d, final int levels) {
        final int n = Math.max(2, Math.min(12, levels));
        return new Displacement() {
            @Override
            public float at(float theta, float t) {
                float v = d.at(theta, t);
                float q = Math.round(v * n) / (float) n;
                // Ein Rest des weichen Verlaufs bleibt stehen, sonst wirken die
                // Facetten wie ein Treppenartefakt statt wie Bruchflaechen.
                return q * 0.78f + v * 0.22f;
            }
        };
    }

    /**
     * Baut einen Rotationsk&ouml;rper aus vorgegebenen Ringen und verbeult seinen Mantel.
     *
     * <p>{@code ys} und {@code radii} m&uuml;ssen gleich lang sein und beschreiben das
     * Profil von unten nach oben. Ein Radius von 0 an einem Ende erzeugt eine
     * Spitze; der zugeh&ouml;rige Deckel entf&auml;llt dann automatisch.</p>
     *
     * @param ys         H&ouml;hen der Ringe (aufsteigend)
     * @param radii      Radien der Ringe
     * @param slices     Segmente rundum (&gt;= 6)
     * @param roughness  St&auml;rke der Verformung, 0 = glatter Rotationsk&ouml;rper
     * @param d          Verformungsfunktion, {@code null} = glatt
     * @param capBottom  Boden schlie&szlig;en
     * @param capTop     Deckel schlie&szlig;en
     */
    public static Mesh lofted(float[] ys, float[] radii, int slices, float roughness,
                              Displacement d, boolean capBottom, boolean capTop) {
        return lofted(ys, radii, slices, roughness, d, capBottom, capTop, false);
    }

    /**
     * Wie {@link #lofted(float[], float[], int, float, Displacement, boolean, boolean)},
     * erzeugt die Deckel auf Wunsch aber <b>beidseitig</b>.
     *
     * <p>Ein normaler Deckel ist einseitig und damit von hinten unsichtbar &mdash;
     * richtig f&uuml;r einen geschlossenen K&ouml;rper, falsch f&uuml;r eine Schnittfl&auml;che,
     * an der zwei K&ouml;rper aneinanderstossen und die je nach Standpunkt von oben
     * <i>oder</i> von unten zu sehen sein muss. Genau das ist die Wasserlinie
     * eines Eisbergs.</p>
     *
     * <p>Erzeugt werden zwei deckungsgleiche Dreiecksf&auml;cher mit
     * entgegengesetzter Wicklung. Das flimmert nicht: Von jedem Standpunkt aus
     * verwirft das R&uuml;ckseiten-Culling immer genau einen der beiden, sie
     * konkurrieren also nie um denselben Pixel.</p>
     *
     * @param doubleSided Deckel zus&auml;tzlich mit umgekehrter Wicklung erzeugen
     */
    public static Mesh lofted(float[] ys, float[] radii, int slices, float roughness,
                              Displacement d, boolean capBottom, boolean capTop,
                              boolean doubleSided) {
        if (ys == null || radii == null || ys.length != radii.length || ys.length < 2) {
            throw new IllegalArgumentException("ys und radii muessen gleich lang und >= 2 sein");
        }
        if (slices < 6) {
            slices = 6;
        }
        int rings = ys.length - 1;
        int rowLen = slices + 1;

        Vec3[][] grid = new Vec3[rings + 1][rowLen];
        for (int i = 0; i <= rings; i++) {
            float t = (float) i / rings;
            for (int j = 0; j < slices; j++) {
                float theta = (float) (2 * Math.PI * j / slices);
                float n = (d == null || roughness == 0f) ? 0f : d.at(theta, t);
                float r = radii[i] * (1f + roughness * n);
                if (r < 0f) {
                    r = 0f;
                }
                // Etwas vertikale Mitnahme: rein radiale Beulen wirken gedrechselt.
                float y = ys[i] + roughness * n * 0.18f * heightSpan(ys);
                grid[i][j] = new Vec3((float) Math.cos(theta) * r, y, (float) Math.sin(theta) * r);
            }
            grid[i][slices] = grid[i][0];   // Naht schliessen
        }

        List<Vec3> pos = new ArrayList<Vec3>();
        List<Vec3> nrm = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        for (int i = 0; i <= rings; i++) {
            for (int j = 0; j <= slices; j++) {
                pos.add(grid[i][j]);
                nrm.add(gridNormal(grid, i, j, rings, slices));
                uvs.add(new Vec2((float) j / slices, (float) i / rings));
            }
        }
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < slices; j++) {
                int a = i * rowLen + j;
                int b = a + rowLen;
                int c = a + 1;
                int dd = b + 1;
                faces.add(a); faces.add(c); faces.add(b);
                faces.add(c); faces.add(dd); faces.add(b);
            }
        }

        if (capTop && radii[rings] > 1e-4f) {
            int center = pos.size();
            pos.add(new Vec3(0f, ys[rings], 0f));
            nrm.add(new Vec3(0f, 1f, 0f));
            uvs.add(new Vec2(0.5f, 0.5f));
            int base = rings * rowLen;
            // (Mitte, j+1, j) ergibt bei aufsteigendem Winkel die Flaechennormale +Y.
            // Andersherum waere der Deckel von oben unsichtbar und man saehe in den
            // Koerper hinein - was zufaellig nach einer dunklen Silhouette aussieht
            // und deshalb lange nicht auffaellt.
            for (int j = 0; j < slices; j++) {
                faces.add(center); faces.add(base + j + 1); faces.add(base + j);
                if (doubleSided) {
                    faces.add(center); faces.add(base + j); faces.add(base + j + 1);
                }
            }
        }
        if (capBottom && radii[0] > 1e-4f) {
            int center = pos.size();
            pos.add(new Vec3(0f, ys[0], 0f));
            nrm.add(new Vec3(0f, -1f, 0f));
            uvs.add(new Vec2(0.5f, 0.5f));
            for (int j = 0; j < slices; j++) {
                faces.add(center); faces.add(j); faces.add(j + 1);
                if (doubleSided) {
                    faces.add(center); faces.add(j + 1); faces.add(j);
                }
            }
        }
        return MeshFactory.toMesh(pos, nrm, uvs, faces);
    }

    /**
     * Prozedural verformte Felsklippe: ein nach unten zulaufender Block mit
     * flachem Plateau bei {@code y = 0}.
     *
     * @param topRadius    Radius des Plateaus
     * @param bottomRadius Radius am Fu&szlig; (typisch gr&ouml;&szlig;er)
     * @param height       Tiefe nach unten (positiv)
     * @param rings        vertikale Unterteilungen (&gt;= 2)
     * @param slices       Segmente rundum (&gt;= 6)
     * @param roughness    Ausbeulung, 0 (glatt) bis etwa 0.5 (zerkl&uuml;ftet)
     * @param seed         Zufallssaat
     */
    public static Mesh cliff(float topRadius, float bottomRadius, float height,
                             int rings, int slices, float roughness, long seed) {
        int n = Math.max(2, rings);
        float[] ys = new float[n + 1];
        float[] radii = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = (float) i / n;          // 0 = Fuss, 1 = Plateau
            ys[i] = -height * (1f - t);
            radii[i] = bottomRadius + (topRadius - bottomRadius) * t;
        }
        // Facettiert statt weich: Eine Klippe bricht, sie verwittert nicht zu
        // Huegeln. Am Plateau ausgedaempft, damit oben ebener Grund entsteht.
        final Displacement base = faceted(fractalNoise(seed, 3), 3);
        Displacement damped = new Displacement() {
            @Override
            public float at(float theta, float t) {
                float damp = Math.min(1f, (1f - t) * 2.4f);
                return base.at(theta, t) * damp;
            }
        };
        return lofted(ys, radii, slices, roughness, damped, true, true);
    }

    // ---------------------------------------------------------------- intern

    private static float heightSpan(float[] ys) {
        float min = ys[0];
        float max = ys[0];
        for (int i = 1; i < ys.length; i++) {
            if (ys[i] < min) { min = ys[i]; }
            if (ys[i] > max) { max = ys[i]; }
        }
        float span = max - min;
        return span < 1e-4f ? 1f : span;
    }

    /** Normale aus den vier Gitternachbarn (zentrale Differenzen, nahtsicher). */
    private static Vec3 gridNormal(Vec3[][] grid, int i, int j, int rings, int slices) {
        Vec3 c = grid[i][j];
        Vec3 below = grid[Math.max(0, i - 1)][j];
        Vec3 above = grid[Math.min(rings, i + 1)][j];
        Vec3 left = grid[i][(j - 1 + slices) % slices];
        Vec3 right = grid[i][(j + 1) % slices];
        Vec3 du = above.sub(below);
        Vec3 dv = right.sub(left);
        Vec3 n = du.cross(dv);
        if (n.length() < 1e-6f) {
            n = new Vec3(c.x, 0.4f, c.z);
        }
        n = n.normalize();
        // Nach aussen orientieren.
        if (n.dot(new Vec3(c.x, 0f, c.z)) < 0f) {
            n = n.negate();
        }
        return n;
    }
}
