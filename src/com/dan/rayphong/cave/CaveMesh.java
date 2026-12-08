package com.dan.rayphong.cave;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>CaveMesh</b> — prozeduraler H&ouml;hlen-Tunnel-Mesh.
 *
 * <p>Im Gegensatz zu Felsen und Bergen ist eine H&ouml;hle ein <em>konkaver</em>
 * Innenraum: der Betrachter steht drinnen, die Normalen zeigen nach innen.
 * {@link com.dan.rayphong.TerrainFactory#lofted lofted()} erzeugt konvexe
 * Au&szlig;enk&ouml;rper, deshalb baut diese Klasse die Geometrie direkt.</p>
 *
 * <h3>Aufbau</h3>
 * <ol>
 *   <li>Ein Pfad entlang der Z-Achse (gerade + leichte Kurve)</li>
 *   <li>An jedem Pfadpunkt ein Querschnittsring (je nach {@link CaveType.CrossSection})</li>
 *   <li>Ringe werden mit Dreiecken verbunden — <b>Wicklung invertiert</b>, sodass
 *       Normalen nach innen zeigen</li>
 *   <li>Sine-Harmonics-Rauschen verbeult die W&auml;nde f&uuml;r nat&uuml;rliches Aussehen</li>
 *   <li>R&uuml;ckwand (geschlossen) + Boden als separate Fl&auml;che</li>
 * </ol>
 *
 * @author com.dan
 */
public final class CaveMesh {

    // ---------------------------------------------------------------- Konfig

    /** Segmente rundum im Querschnitt. */
    private static final int SLICES = 16;

    /** Segmente entlang der Tunnelachse. */
    private static final int SEGMENTS = 20;

    // ---------------------------------------------------------------- Felder

    /** Das fertige H&ouml;hlen-Mesh (Eingang bei Z ≈ 0, Tiefe bei Z < 0). */
    public final Mesh mesh;

    /** Tunnell&auml;nge in Welt-Einheiten. */
    public final float length;

    /** Maximale Breite. */
    public final float width;

    /** Maximale H&ouml;he. */
    public final float height;

    // ---------------------------------------------------------------- Konstruktor

    private CaveMesh(Mesh mesh, float length, float width, float height) {
        this.mesh   = mesh;
        this.length = length;
        this.width  = width;
        this.height = height;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt einen prozeduralen H&ouml;hlen-Mesh.
     *
     * @param type H&ouml;hlentyp
     * @param seed Zufallssaat
     * @return fertiger {@link CaveMesh} (Eingang bei Z ≈ +length/2, Ende bei Z ≈ −length/2)
     */
    public static CaveMesh build(CaveType type, long seed) {
        Random rnd = new Random(seed);

        float len = type.length * (0.90f + rnd.nextFloat() * 0.20f);
        float w   = type.width  * (0.90f + rnd.nextFloat() * 0.20f);
        float h   = type.height * (0.90f + rnd.nextFloat() * 0.20f);

        // Rauschphase aus Seed
        float phase = (seed % 1000L) * 0.017f;

        List<Vec3>    positions = new ArrayList<Vec3>();
        List<Vec3>    normals   = new ArrayList<Vec3>();
        List<Vec2>    uvs       = new ArrayList<Vec2>();
        List<Integer> faces     = new ArrayList<Integer>();

        // ---- Tunnel-Mantel ----
        buildTunnel(type, len, w, h, phase, rnd, positions, normals, uvs, faces);

        // ---- Boden-Ebene ----
        buildFloor(len, w, positions, normals, uvs, faces);

        // ---- R&uuml;ckwand (hinteres Ende verschlossen) ----
        buildBackWall(type, len, w, h, positions, normals, uvs, faces);

        // Zum Mesh zusammenbauen
        Vec3[] pArr = positions.toArray(new Vec3[0]);
        Vec3[] nArr = normals.toArray(new Vec3[0]);
        Vec2[] uArr = uvs.toArray(new Vec2[0]);
        int[]  fArr = new int[faces.size()];
        for (int i = 0; i < fArr.length; i++) fArr[i] = faces.get(i);

        Mesh mesh = new Mesh(pArr, nArr, uArr, fArr);
        return new CaveMesh(mesh, len, w, h);
    }

    // ================================================================ Tunnel-Mantel

    private static void buildTunnel(CaveType type, float len, float w, float h,
                                    float phase, Random rnd,
                                    List<Vec3> pos, List<Vec3> nrm,
                                    List<Vec2> uvs, List<Integer> faces) {
        int segs   = SEGMENTS;
        int slices = SLICES;

        // Leichte seitliche Kurve entlang Z
        float curveAmp = 0.5f + rnd.nextFloat() * 1.0f;
        float curveFreq = 0.8f + rnd.nextFloat() * 0.4f;

        for (int seg = 0; seg <= segs; seg++) {
            float t = (float) seg / segs;                   // 0=Eingang, 1=Ende
            float z = (0.5f - t) * len;                     // Z: +len/2 ... -len/2

            // Seitliche Kurve
            float xOff = curveAmp * (float) Math.sin(t * Math.PI * curveFreq);

            // Querschnitt verjüngt sich leicht zum Ende hin
            float taper = 1f - t * 0.20f;
            float localW = w * taper;
            float localH = h * taper;

            // Am Eingang etwas weiter aufmachen
            if (t < 0.15f) {
                float flare = 1f + (1f - t / 0.15f) * 0.25f;
                localW *= flare;
                localH *= flare;
            }

            for (int sl = 0; sl <= slices; sl++) {
                float u = (float) sl / slices;
                float angle = (float)(u * 2.0 * Math.PI);

                // Querschnittsform
                float[] cs = crossSectionPoint(type.crossSection, angle, localW, localH);
                float cx = cs[0];
                float cy = cs[1];

                // Rauschen
                float noise = caveNoise(angle, t, phase, type.octaves);
                float disp  = type.roughness * noise;
                cx *= (1f + disp);
                cy *= (1f + disp * 0.6f);

                // Boden-Clamp: Y darf nicht unter 0 sinken
                if (cy < 0f) cy = 0f;

                pos.add(new Vec3(cx + xOff, cy, z));
                uvs.add(new Vec2(u, t));

                // Platzhalter-Normale (wird unten per zentrale Differenz berechnet)
                nrm.add(Vec3.ZERO);
            }
        }

        int rowLen = slices + 1;

        // Normalen per zentrale Differenz (nach innen)
        for (int seg = 0; seg <= segs; seg++) {
            for (int sl = 0; sl <= slices; sl++) {
                int idx = seg * rowLen + sl;
                Vec3 c = pos.get(idx);

                // Nachbarn entlang Tunnel-Achse
                Vec3 below = pos.get(Math.max(0, seg - 1) * rowLen + sl);
                Vec3 above = pos.get(Math.min(segs, seg + 1) * rowLen + sl);
                // Nachbarn um den Ring
                Vec3 left  = pos.get(seg * rowLen + (sl - 1 + slices) % slices);
                Vec3 right = pos.get(seg * rowLen + (sl + 1) % slices);

                Vec3 du = above.sub(below);
                Vec3 dv = right.sub(left);
                Vec3 n = du.cross(dv);
                if (n.length() < 1e-6f) {
                    // Fallback: Richtung zum Zentrum (= nach innen)
                    n = new Vec3(-c.x, -c.y + 2f, 0f);
                }
                n = n.normalize();

                // Nach innen orientieren: Normale soll zur Tunnelmitte zeigen
                // Tunnelmitte ist ungefähr bei (xOff, h*0.5, z)
                Vec3 toCenter = new Vec3(0f, 1.5f, 0f).sub(new Vec3(c.x, c.y, 0f));
                if (n.dot(toCenter) < 0f) {
                    n = n.negate();
                }

                nrm.set(idx, n);
            }
        }

        // Dreiecke — invertierte Wicklung (Innenseite sichtbar)
        for (int seg = 0; seg < segs; seg++) {
            for (int sl = 0; sl < slices; sl++) {
                int a = seg * rowLen + sl;
                int b = a + 1;
                int c = a + rowLen;
                int d = c + 1;

                // Invertiert: (a, c, b) und (b, c, d) statt (a, b, c)
                faces.add(a); faces.add(c); faces.add(b);
                faces.add(b); faces.add(c); faces.add(d);
            }
        }
    }

    // ================================================================ Boden

    private static void buildFloor(float len, float w,
                                   List<Vec3> pos, List<Vec3> nrm,
                                   List<Vec2> uvs, List<Integer> faces) {
        int baseIdx = pos.size();
        int floorSegs = 10;
        int floorSlices = 6;
        float halfW = w * 1.1f;

        // Boden-Grid bei Y = 0
        for (int row = 0; row <= floorSegs; row++) {
            float t = (float) row / floorSegs;
            float z = (0.5f - t) * len;
            for (int col = 0; col <= floorSlices; col++) {
                float u = (float) col / floorSlices;
                float x = (u * 2f - 1f) * halfW;
                // Leicht uneben
                float y = 0.05f * (float)(Math.sin(x * 1.2 + z * 0.8) * 0.5
                                        + Math.cos(x * 0.7 - z * 1.1) * 0.3);

                pos.add(new Vec3(x, y, z));
                nrm.add(new Vec3(0, 1, 0));  // Boden-Normale nach oben
                uvs.add(new Vec2(u, t));
            }
        }

        int rowLen = floorSlices + 1;
        for (int row = 0; row < floorSegs; row++) {
            for (int col = 0; col < floorSlices; col++) {
                int a = baseIdx + row * rowLen + col;
                int b = a + 1;
                int c = a + rowLen;
                int d = c + 1;
                // Normale Wicklung (Boden nach oben sichtbar)
                faces.add(a); faces.add(b); faces.add(c);
                faces.add(b); faces.add(d); faces.add(c);
            }
        }
    }

    // ================================================================ R&uuml;ckwand

    private static void buildBackWall(CaveType type, float len, float w, float h,
                                      List<Vec3> pos, List<Vec3> nrm,
                                      List<Vec2> uvs, List<Integer> faces) {
        int baseIdx = pos.size();
        float z = -len / 2f;
        float taper = 0.80f;  // verjüngter Querschnitt am Ende

        // Mittelpunkt
        pos.add(new Vec3(0, h * taper * 0.5f, z));
        nrm.add(new Vec3(0, 0, 1));  // zeigt zum Eingang
        uvs.add(new Vec2(0.5f, 0.5f));

        int slices = SLICES;
        for (int sl = 0; sl <= slices; sl++) {
            float u = (float) sl / slices;
            float angle = (float)(u * 2.0 * Math.PI);
            float[] cs = crossSectionPoint(type.crossSection, angle,
                                           w * taper, h * taper);
            pos.add(new Vec3(cs[0], Math.max(0f, cs[1]), z));
            nrm.add(new Vec3(0, 0, 1));
            uvs.add(new Vec2(0.5f + 0.5f * (float) Math.cos(angle),
                             0.5f + 0.5f * (float) Math.sin(angle)));
        }

        // Dreiecksfächer — zum Eingang gewandt
        for (int sl = 0; sl < slices; sl++) {
            faces.add(baseIdx);
            faces.add(baseIdx + 1 + sl);
            faces.add(baseIdx + 1 + sl + 1);
        }
    }

    // ================================================================ Querschnitt

    /**
     * Berechnet einen Punkt auf dem Querschnittsring f&uuml;r den gegebenen Winkel.
     *
     * @return {x, y} in lokalen Koordinaten (y = 0 ist Boden)
     */
    private static float[] crossSectionPoint(CaveType.CrossSection cs,
                                             float angle, float w, float h) {
        float cosA = (float) Math.cos(angle);
        float sinA = (float) Math.sin(angle);

        switch (cs) {
            case ARCH: {
                // Spitzbogen: oben spitzer, unten breit
                float x = w * cosA;
                float y;
                if (sinA >= 0) {
                    // Obere Hälfte: Parabel für Spitzbogen
                    float t = sinA;
                    y = h * t * (1f + 0.3f * t);  // höher in der Mitte
                } else {
                    y = h * sinA * 0.3f;  // Unterseite flach
                }
                return new float[]{ x, y + h * 0.5f };
            }
            case WIDE: {
                // Breiter als hoch — Ellipse, abgeflacht
                float x = w * 1.3f * cosA;
                float y = h * 0.7f * sinA;
                return new float[]{ x, y + h * 0.5f };
            }
            case SQUARE: {
                // Rechteckig mit abgerundeten Ecken (Superellipse n=4)
                float pCos = (float) Math.signum(cosA) * (float) Math.pow(Math.abs(cosA), 0.6);
                float pSin = (float) Math.signum(sinA) * (float) Math.pow(Math.abs(sinA), 0.6);
                float x = w * pCos;
                float y = h * pSin;
                return new float[]{ x, y + h * 0.5f };
            }
            case ROUND:
            default: {
                float x = w * cosA;
                float y = h * sinA;
                return new float[]{ x, y + h * 0.5f };
            }
        }
    }

    // ================================================================ Rauschen

    /**
     * Nahtfreies Sine-Harmonics-Rauschen f&uuml;r Tunnelw&auml;nde.
     */
    private static float caveNoise(float angle, float t, float phase, int octaves) {
        float sum = 0f;
        float amp = 1f;
        float total = 0f;
        for (int i = 0; i < octaves; i++) {
            int harmonic = 2 + i * 3;
            float f = (float)(Math.sin(angle * harmonic + phase * (i + 1) + t * (4.2f + i))
                    * 0.6 + Math.sin(angle * (harmonic + 1) - t * (3.1f + i * 1.5f) + phase) * 0.4);
            sum += f * amp;
            total += amp;
            amp *= 0.50f;
        }
        return sum / total;
    }
}
