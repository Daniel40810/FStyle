package com.dan.fregattachart;

import com.dan.rayphong.Mesh;

/**
 * Erzeugt die gesamte Regatta-Geometrie: Rümpfe, gekrümmte Segel, Masten, Bojen,
 * Zieltor und Kielwasser-Bänder.
 *
 * <p>Lokales Bootskoordinatensystem: Bug zeigt nach <b>+X</b>, Mast nach <b>+Y</b>,
 * Steuerbord nach <b>+Z</b>, Wasserlinie bei y = 0. Damit lässt sich ein Boot allein
 * über {@code translation * rotationY(Kurs) * rotationX(Krängung) * rotationZ(Nicken)}
 * platzieren.</p>
 */
public final class FRegattaMeshFactory {

    private FRegattaMeshFactory() {
    }

    // ---- Rumpf -------------------------------------------------------

    /**
     * Segelbootrumpf: leicht stumpfes Heck, spitzer Bug, gerundeter Unterwasserbereich,
     * geschlossenes Deck mit Sprung (Deck steigt zum Bug an).
     *
     * @param length Rumpflänge (X)
     * @param beam   größte Breite (Z)
     * @param draft  Tiefgang unter der Wasserlinie
     * @param freeboard Decksüberhöhung über der Wasserlinie mittschiffs
     */
    public static Mesh hull(float length, float beam, float draft, float freeboard,
                            int sections, int ringSegments) {
        FMeshBuilder b = new FMeshBuilder();
        int ns = Math.max(6, sections);
        int nr = Math.max(4, ringSegments);

        int[][] ring = new int[ns + 1][nr + 1];
        int[] deckStar = new int[ns + 1];
        int[] deckPort = new int[ns + 1];
        int[] deckCenter = new int[ns + 1];

        for (int i = 0; i <= ns; i++) {
            float u = (float) i / ns;                 // 0 = Heck, 1 = Bug
            float x = -length * 0.5f + u * length;
            float hw = halfWidth(u) * beam * 0.5f;
            float yDeck = freeboard * (0.55f + 0.45f * (float) Math.pow(u, 1.7));
            float dr = draftAt(u) * draft;

            for (int k = 0; k <= nr; k++) {
                double a = Math.PI * k / nr;          // 0 = Steuerbord-Deckskante ... PI = Backbord
                float z = hw * (float) Math.cos(a);
                float y = yDeck - (yDeck + dr) * (float) Math.sin(a);
                ring[i][k] = b.vertex(x, y, z, u, (float) k / nr);
            }
            deckStar[i] = ring[i][0];
            deckPort[i] = ring[i][nr];
            deckCenter[i] = b.vertex(x, yDeck + freeboard * 0.10f, 0f, u, 0.5f);
        }

        // Außenhaut
        for (int i = 0; i < ns; i++) {
            for (int k = 0; k < nr; k++) {
                b.quad(ring[i][k], ring[i][k + 1], ring[i + 1][k + 1], ring[i + 1][k]);
            }
        }
        // Spiegelheck schließen (der Bug läuft geometrisch auf eine Linie zusammen und
        // braucht keinen Deckel)
        int sternCenter = b.vertex(-length * 0.5f,
                (freeboard * 0.55f - draftAt(0f) * draft) * 0.5f, 0f, 0f, 0.5f);
        for (int k = 0; k < nr; k++) {
            b.triangle(sternCenter, ring[0][k + 1], ring[0][k]);
        }

        // Deck (leicht gewölbt, Normale nach oben)
        for (int i = 0; i < ns; i++) {
            b.quad(deckStar[i], deckStar[i + 1], deckCenter[i + 1], deckCenter[i]);
            b.quad(deckCenter[i], deckCenter[i + 1], deckPort[i + 1], deckPort[i]);
        }
        return b.build();
    }

    /** Breitenverlauf: stumpfes Heck (u=0), maximale Breite bei ~55 %, spitzer Bug (u=1). */
    private static float halfWidth(float u) {
        double s = Math.sin(Math.PI * (0.14 + 0.86 * u));
        return (float) Math.pow(s, 0.75);
    }

    /** Tiefgangsverlauf: tiefster Punkt mittschiffs-achtern, Bug läuft flach aus. */
    private static float draftAt(float u) {
        double s = Math.sin(Math.PI * (0.22 + 0.78 * u));
        return (float) Math.pow(s, 0.60);
    }

    // ---- Segel -------------------------------------------------------

    /**
     * Großsegel als gekrümmtes Mesh. Die Bauchtiefe (Camber) skaliert direkt mit
     * {@code bulge}: 1 = pralles Segel eines schnellen Aufsteigers, 0 = schlaffes,
     * flatterndes Tuch eines Nachzüglers.
     *
     * @param mastX     X-Position des Mastes (Vorliek)
     * @param footY     Höhe des Baums über der Wasserlinie
     * @param height    Höhe des Segels über dem Baum
     * @param foot      Länge des Unterlieks nach achtern
     * @param bulge     0..1 Blähung
     * @param flutter   Flatterphase (Sekunden * Frequenz), nur bei kleinem bulge sichtbar
     */
    public static Mesh mainsail(float mastX, float footY, float height, float foot,
                                float bulge, float flutter, int nu, int nv) {
        FMeshBuilder b = new FMeshBuilder();
        int cu = Math.max(4, nu);
        int cv = Math.max(4, nv);
        int[][] g = new int[cv + 1][cu + 1];

        float slack = 1f - clamp01(bulge);
        for (int j = 0; j <= cv; j++) {
            float s = (float) j / cv;                       // 0 = Baum, 1 = Masttop
            float chord = foot * (float) Math.pow(1.0 - s, 0.82);   // Achterliek mit Rundung
            for (int i = 0; i <= cu; i++) {
                float c = (float) i / cu;                   // 0 = Mast, 1 = Achterliek
                float x = mastX - c * chord;
                float y = footY + s * height;
                float camber = (float) (Math.sin(Math.PI * Math.pow(c, 0.80))
                        * Math.sin(Math.PI * (0.10 + 0.85 * s)));
                float z = bulge * foot * 0.34f * camber;
                // Schlaffes Segel: leichtes Flattern und Durchhängen statt sauberem Profil
                z += slack * foot * 0.075f * (float) Math.sin(c * 5.5 + s * 3.1 + flutter);
                y -= slack * height * 0.045f * (float) Math.sin(c * 3.2 + flutter * 0.7);
                g[j][i] = b.vertex(x, y, z, c, s);
            }
        }
        for (int j = 0; j < cv; j++) {
            for (int i = 0; i < cu; i++) {
                b.quadDoubleSided(g[j][i], g[j][i + 1], g[j + 1][i + 1], g[j + 1][i]);
            }
        }
        return b.build();
    }

    /**
     * Vorsegel (Fock): dreieckiges Tuch zwischen Bug und Mast. Gleiche Blähungslogik
     * wie das Großsegel, nur kleiner und mit Vorliek vom Bug zum Masttop.
     */
    public static Mesh jib(float bowX, float mastX, float footY, float topY,
                           float bulge, float flutter, int nu, int nv) {
        FMeshBuilder b = new FMeshBuilder();
        int cu = Math.max(3, nu);
        int cv = Math.max(3, nv);
        int[][] g = new int[cv + 1][cu + 1];

        float slack = 1f - clamp01(bulge);
        float span = bowX - mastX;
        for (int j = 0; j <= cv; j++) {
            float s = (float) j / cv;
            // Vorliek läuft vom Bug (unten vorn) schräg zum Masttop
            float luffX = bowX - s * span * 0.55f;
            float chord = (luffX - mastX) * (float) Math.pow(1.0 - s, 0.75);
            float y = footY + s * (topY - footY);
            for (int i = 0; i <= cu; i++) {
                float c = (float) i / cu;
                float x = luffX - c * chord;
                float camber = (float) (Math.sin(Math.PI * Math.pow(c, 0.85))
                        * Math.sin(Math.PI * (0.12 + 0.82 * s)));
                float z = bulge * Math.abs(span) * 0.30f * camber;
                z += slack * Math.abs(span) * 0.07f * (float) Math.sin(c * 6.2 + s * 2.4 + flutter * 1.2);
                g[j][i] = b.vertex(x, y, z, c, s);
            }
        }
        for (int j = 0; j < cv; j++) {
            for (int i = 0; i < cu; i++) {
                b.quadDoubleSided(g[j][i], g[j][i + 1], g[j + 1][i + 1], g[j + 1][i]);
            }
        }
        return b.build();
    }

    /** Mast plus Baum als schlanke Zylinder. */
    public static Mesh rig(float mastX, float deckY, float mastHeight, float boomLength, float radius) {
        FMeshBuilder b = new FMeshBuilder();
        b.cylinder(mastX, 0f, deckY - 0.02f, deckY + mastHeight, radius, 8);
        // Baum: als flacher Zylinder entlang X gibt es nicht direkt -> schmaler Quader
        float y0 = deckY + mastHeight * 0.10f;
        float r = radius * 0.85f;
        float x0 = mastX - boomLength;
        int a0 = b.vertex(x0, y0 - r, -r);
        int a1 = b.vertex(mastX, y0 - r, -r);
        int a2 = b.vertex(mastX, y0 - r, r);
        int a3 = b.vertex(x0, y0 - r, r);
        int b0 = b.vertex(x0, y0 + r, -r);
        int b1 = b.vertex(mastX, y0 + r, -r);
        int b2 = b.vertex(mastX, y0 + r, r);
        int b3 = b.vertex(x0, y0 + r, r);
        b.quad(b3, b2, b1, b0);          // oben  (+Y)
        b.quad(a0, a1, a2, a3);          // unten (-Y)
        b.quad(b0, b1, a1, a0);          // -Z
        b.quad(b2, b3, a3, a2);          // +Z
        b.quad(b1, b2, a2, a1);          // vorn  (+X)
        b.quad(b3, b0, a0, a3);          // achtern (-X)
        return b.build();
    }

    // ---- Bojen und Ziel ----------------------------------------------

    /** Boje: Kegelkörper mit Stange — markiert einen Meilenstein auf der Bahn. */
    public static Mesh buoy(float radius, float height) {
        FMeshBuilder b = new FMeshBuilder();
        b.cone(0f, 0f, -radius * 0.55f, height, radius, 14);
        b.cylinder(0f, 0f, height, height + radius * 1.6f, radius * 0.13f, 6);
        return b.build();
    }

    /** Zieltor: zwei Pfosten mit Banner dazwischen. */
    public static Mesh finishGate(float spanHalf, float height, float bannerHeight) {
        FMeshBuilder b = new FMeshBuilder();
        b.cylinder(0f, spanHalf, -0.3f, height, height * 0.035f, 8);
        b.cylinder(0f, -spanHalf, -0.3f, height, height * 0.035f, 8);
        float top = height;
        float bot = height - bannerHeight;
        int v0 = b.vertex(0f, bot, spanHalf, 0f, 0f);
        int v1 = b.vertex(0f, bot, -spanHalf, 1f, 0f);
        int v2 = b.vertex(0f, top, -spanHalf, 1f, 1f);
        int v3 = b.vertex(0f, top, spanHalf, 0f, 1f);
        b.quadDoubleSided(v0, v1, v2, v3);
        return b.build();
    }

    /** Weiche Schattenscheibe unter einem Boot. */
    public static Mesh shadowDisc(float radius) {
        FMeshBuilder b = new FMeshBuilder();
        b.disc(0f, 0f, 0f, radius, 16);
        return b.build();
    }

    // ---- Kielwasser ---------------------------------------------------

    /**
     * Kielwasser-Band entlang der bisher gefahrenen Strecke. Die Punkte laufen vom
     * ältesten (Start, Breite 0) bis zum jüngsten (Heck des Boots, volle Breite) —
     * das Auslaufen auf Breite 0 ersetzt das im Rasterizer nicht verfügbare
     * Alpha-Blending und liest sich als verwehende Spur.
     *
     * @param xs     Weltkoordinaten X
     * @param zs     Weltkoordinaten Z
     * @param ys     Weltkoordinaten Y (Wellenhöhe + kleiner Offset)
     * @param widths Halbe Bandbreite je Punkt
     */
    public static Mesh wake(float[] xs, float[] zs, float[] ys, float[] widths) {
        int n = Math.min(xs.length, Math.min(zs.length, Math.min(ys.length, widths.length)));
        if (n < 2) {
            return null;
        }
        FMeshBuilder b = new FMeshBuilder();
        int[] left = new int[n];
        int[] right = new int[n];
        for (int i = 0; i < n; i++) {
            int i0 = Math.max(0, i - 1);
            int i1 = Math.min(n - 1, i + 1);
            float dx = xs[i1] - xs[i0];
            float dz = zs[i1] - zs[i0];
            float len = (float) Math.sqrt(dx * dx + dz * dz);
            if (len < 1e-5f) {
                dx = 1f;
                dz = 0f;
                len = 1f;
            }
            dx /= len;
            dz /= len;
            float px = -dz;          // Normale in der XZ-Ebene
            float pz = dx;
            float w = widths[i];
            float t = (float) i / (n - 1);
            left[i] = b.vertex(xs[i] + px * w, ys[i], zs[i] + pz * w, 0f, t);
            right[i] = b.vertex(xs[i] - px * w, ys[i], zs[i] - pz * w, 1f, t);
        }
        for (int i = 0; i < n - 1; i++) {
            b.quad(left[i], left[i + 1], right[i + 1], right[i]);
        }
        return b.build();
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
