package com.dan.rayphong.water;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec3;

import java.io.Serializable;

/**
 * <b>WaterSurface</b> &mdash; analytische Wasseroberfl&auml;che aus &uuml;berlagerten
 * {@link GerstnerWave}-Z&uuml;gen.
 *
 * <p>Die Wellenz&uuml;ge werden aus wenigen Kennzahlen ({@link #setAmplitude},
 * {@link #setWavelength}, {@link #setChoppiness}, {@link #setWindDirection},
 * {@link #setSpeed}, {@link #setWaveCount}, {@link #setSeed}) deterministisch
 * erzeugt und beim n&auml;chsten Zugriff neu aufgebaut &mdash; gleicher Seed hei&szlig;t
 * immer gleiche See.</p>
 *
 * <p><b>Parametrisierung:</b> {@link #heightAt}, {@link #normalAt} und
 * {@link #displace} nehmen die <i>Gitterkoordinate</i> (x, z), nicht die
 * verschobene Endposition. Wer einen schwimmenden K&ouml;rper bei Gitterkoordinate
 * (x, z) auf {@code displace(x, z, t)} setzt, sitzt damit exakt auf demselben
 * Punkt der Oberfl&auml;che wie das zugeh&ouml;rige Mesh-Vertex &mdash; der K&ouml;rper
 * "klebt" perfekt auf dem Wasser und wandert mit dem Kamm leicht hin und her.
 * Genau das ist gewollt (echte Bojen und Eisberge driften ebenfalls im Orbital
 * der Welle).</p>
 *
 * <p>Die Klasse ist reine Mathematik: kein Swing, keine Timer, kein Zustand
 * au&szlig;er den Wellenparametern &mdash; die Zeit kommt bei jedem Aufruf von
 * au&szlig;en. Damit ist dieselbe Oberfl&auml;che gleicherma&szlig;en f&uuml;r Bojenfelder,
 * Eisberge, Schiffsverkehr oder K&uuml;stenszenen verwendbar.</p>
 *
 * @author com.dan
 */
public class WaterSurface implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Exponent der Randdehnung &mdash; je h&ouml;her, desto l&auml;nger bleibt der Kern linear. */
    private static final float WARP_POWER = 16f;

    /** Ab diesem Anteil der halben Kantenl&auml;nge ebbt der Seegang zum Rand hin ab. */
    private static final float CALM_START = 0.68f;

    // ------------------------------------------------------------ Parameter

    private float amplitude = 0.16f;
    private float wavelength = 5.2f;
    private float choppiness = 0.62f;
    private float speed = 1.15f;
    private float windDirection = 32f;   // Grad, 0 = +Z
    private float spread = 46f;          // Grad, Streuung der Zugrichtungen um den Wind
    private int waveCount = 5;
    private long seed = 20240808L;

    private transient GerstnerWave[] waves;

    /** Erzeugt eine mittlere See mit Standardparametern. */
    public WaterSurface() { }

    // ------------------------------------------------------------ Properties

    public float getAmplitude() { return amplitude; }

    /** H&ouml;he des l&auml;ngsten Wellenzugs in Weltkoordinaten. K&uuml;rzere Z&uuml;ge sind anteilig flacher. */
    public void setAmplitude(float amplitude) {
        this.amplitude = Math.max(0f, amplitude);
        waves = null;
    }

    public float getWavelength() { return wavelength; }

    /** Wellenl&auml;nge des l&auml;ngsten Zugs in Weltkoordinaten (Abstand Kamm zu Kamm). */
    public void setWavelength(float wavelength) {
        this.wavelength = Math.max(0.2f, wavelength);
        waves = null;
    }

    public float getChoppiness() { return choppiness; }

    /**
     * Steilheit der K&auml;mme, 0..1. 0 ergibt weiche Sinuswellen, Werte gegen 1
     * spitze K&auml;mme mit breiten T&auml;lern. &Uuml;ber etwa 1 w&uuml;rde sich die Oberfl&auml;che
     * selbst durchdringen &mdash; deshalb geklemmt.
     */
    public void setChoppiness(float choppiness) {
        this.choppiness = clamp(choppiness, 0f, 1f);
        waves = null;
    }

    public float getSpeed() { return speed; }

    /** Globaler Tempofaktor der Wellenbewegung. */
    public void setSpeed(float speed) {
        this.speed = Math.max(0f, speed);
        waves = null;
    }

    public float getWindDirection() { return windDirection; }

    /** Hauptausbreitungsrichtung in Grad (0 = entlang +Z, 90 = entlang +X). */
    public void setWindDirection(float degrees) {
        this.windDirection = degrees;
        waves = null;
    }

    public float getSpread() { return spread; }

    /** Streuung der einzelnen Zugrichtungen um die Windrichtung, in Grad. */
    public void setSpread(float degrees) {
        this.spread = clamp(degrees, 0f, 90f);
        waves = null;
    }

    public int getWaveCount() { return waveCount; }

    /** Anzahl &uuml;berlagerter Wellenz&uuml;ge, 1..12. Mehr Z&uuml;ge = unruhigere See, mehr Rechenzeit. */
    public void setWaveCount(int waveCount) {
        this.waveCount = (int) clamp(waveCount, 1, 12);
        waves = null;
    }

    public long getSeed() { return seed; }

    /** Zufallssaat der Zugverteilung &mdash; gleicher Seed erzeugt immer dieselbe See. */
    public void setSeed(long seed) {
        this.seed = seed;
        waves = null;
    }

    /** Die aktuell wirksamen Wellenz&uuml;ge (lazy erzeugt). */
    public GerstnerWave[] getWaves() {
        return ensureWaves().clone();
    }

    // ------------------------------------------------------------ Auswertung

    /**
     * Vertikale Auslenkung an der Gitterkoordinate {@code (x, z)} zur Zeit {@code t}
     * (Sekunden).
     */
    public float heightAt(float x, float z, float t) {
        GerstnerWave[] ws = ensureWaves();
        float y = 0f;
        for (int i = 0; i < ws.length; i++) {
            GerstnerWave w = ws[i];
            float theta = w.k * (w.dirX * x + w.dirZ * z) - w.omega * t + w.phase;
            y += w.amplitude * (float) Math.sin(theta);
        }
        return y;
    }

    /**
     * Vollst&auml;ndige Gerstner-Position (inklusive horizontaler Verschiebung) f&uuml;r
     * die Gitterkoordinate {@code (x, z)}.
     */
    public Vec3 displace(float x, float z, float t) {
        GerstnerWave[] ws = ensureWaves();
        float px = x;
        float py = 0f;
        float pz = z;
        for (int i = 0; i < ws.length; i++) {
            GerstnerWave w = ws[i];
            float theta = w.k * (w.dirX * x + w.dirZ * z) - w.omega * t + w.phase;
            float sin = (float) Math.sin(theta);
            float cos = (float) Math.cos(theta);
            float q = w.steepness * w.amplitude;
            px += q * w.dirX * cos;
            pz += q * w.dirZ * cos;
            py += w.amplitude * sin;
        }
        return new Vec3(px, py, pz);
    }

    /**
     * Exakte Oberfl&auml;chennormale an der Gitterkoordinate {@code (x, z)}.
     *
     * <p>Analytisch aus den partiellen Ableitungen der Gerstner-Summe gebildet
     * (kein finites Differenzenschema) &mdash; dadurch bleibt die Normale auch bei
     * grobem Mesh und steilen K&auml;mmen glatt und rauschfrei.</p>
     */
    public Vec3 normalAt(float x, float z, float t) {
        GerstnerWave[] ws = ensureWaves();

        // Tangenten der Oberflaeche in x- und z-Richtung, beginnend bei der Ebene.
        float txx = 1f, txy = 0f, txz = 0f;   // dP/dx
        float tzx = 0f, tzy = 0f, tzz = 1f;   // dP/dz

        for (int i = 0; i < ws.length; i++) {
            GerstnerWave w = ws[i];
            float theta = w.k * (w.dirX * x + w.dirZ * z) - w.omega * t + w.phase;
            float sin = (float) Math.sin(theta);
            float cos = (float) Math.cos(theta);
            float qa = w.steepness * w.amplitude * w.k;
            float ak = w.amplitude * w.k;

            txx -= qa * w.dirX * w.dirX * sin;
            txy += ak * w.dirX * cos;
            txz -= qa * w.dirX * w.dirZ * sin;

            tzx -= qa * w.dirX * w.dirZ * sin;
            tzy += ak * w.dirZ * cos;
            tzz -= qa * w.dirZ * w.dirZ * sin;
        }

        // n = normalize(dP/dz x dP/dx) - diese Reihenfolge zeigt bei ruhiger See nach +Y.
        float nx = tzy * txz - tzz * txy;
        float ny = tzz * txx - tzx * txz;
        float nz = tzx * txy - tzy * txx;
        return new Vec3(nx, ny, nz).normalize();
    }

    // ------------------------------------------------------------ Mesh

    /**
     * Baut ein quadratisches Wassernetz mit Kantenl&auml;nge {@code size}, zentriert
     * um den Ursprung.
     *
     * <p>Bewusst <b>ohne</b> UV-Koordinaten: Wasser wird uniform beschattet, und
     * ein UV-Layout w&uuml;rde in {@link Mesh} zus&auml;tzlich eine Tangentenberechnung
     * &uuml;ber alle Dreiecke ausl&ouml;sen &mdash; bei einem Netz, das jeden Frame neu
     * entsteht, reine Verschwendung.</p>
     *
     * @param size       Kantenl&auml;nge des Feldes in Weltkoordinaten
     * @param resolution Unterteilungen pro Kante (Vertices = (resolution+1)&sup2;)
     * @param t          Zeit in Sekunden
     */
    public Mesh buildMesh(float size, int resolution, float t) {
        return buildMesh(size, resolution, t, 1f);
    }

    /**
     * Wie {@link #buildMesh(float, int, float)}, dehnt das Netz zum Rand hin aber
     * um den Faktor {@code reach} weiter hinaus.
     *
     * <p><b>Warum nicht einfach ein gr&ouml;&szlig;eres Netz?</b> Ein endliches Wassernetz
     * h&ouml;rt irgendwo auf, und diese Kante liegt aus flacher Kameraperspektive
     * mitten im Bild &mdash; ein Riss zwischen Wasser und Himmel. Sie durch ein
     * gleichm&auml;&szlig;ig gr&ouml;&szlig;eres Netz aus dem Bild zu schieben, kostet quadratisch
     * Dreiecke und macht ausgerechnet den nahen Bereich grob.</p>
     *
     * <p>Stattdessen werden die Gitterlinien ungleichm&auml;&szlig;ig verteilt: Die inneren
     * rund 80&nbsp;% bleiben praktisch linear (voller Wellendetail dort, wo die
     * Objekte liegen), die &auml;u&szlig;eren Ringe dehnen sich mit hoher Potenz bis zum
     * {@code reach}-fachen hinaus. Gleichzeitig ebbt der Seegang nach au&szlig;en auf
     * eine glatte Fl&auml;che ab, damit die dort sehr gro&szlig;en Dreiecke nicht als
     * Riesenwellen auffallen. Ergebnis: dieselbe Dreieckszahl, aber eine
     * Wasserkante, die so weit weg liegt, dass sie im Horizontdunst verschwindet.</p>
     *
     * @param reach Dehnung des &auml;u&szlig;ersten Rings, 1 = keine Dehnung
     */
    public Mesh buildMesh(float size, int resolution, float t, float reach) {
        int n = Math.max(2, resolution);
        int side = n + 1;
        int vertexCount = side * side;

        Vec3[] positions = new Vec3[vertexCount];
        Vec3[] normals = new Vec3[vertexCount];

        float half = size * 0.5f;
        float stretch = Math.max(0f, reach - 1f);

        // Gitterparameter und daraus die gedehnte Weltkoordinate einmal vorab.
        float[] params = new float[side];
        float[] coords = new float[side];
        for (int i = 0; i < side; i++) {
            float u = -1f + 2f * i / n;
            params[i] = u;
            coords[i] = half * warp(u, stretch);
        }

        Vec3 up = new Vec3(0, 1, 0);
        for (int iz = 0; iz < side; iz++) {
            float z = coords[iz];
            for (int ix = 0; ix < side; ix++) {
                float x = coords[ix];
                int idx = iz * side + ix;

                float edge = Math.max(Math.abs(params[ix]), Math.abs(params[iz]));
                float calm = smoothstep(CALM_START, 1f, edge);   // 0 = voller Seegang, 1 = glatt

                if (calm >= 0.999f) {
                    positions[idx] = new Vec3(x, 0f, z);
                    normals[idx] = up;
                } else if (calm <= 0.001f) {
                    positions[idx] = displace(x, z, t);
                    normals[idx] = normalAt(x, z, t);
                } else {
                    float k = 1f - calm;
                    Vec3 p = displace(x, z, t);
                    positions[idx] = new Vec3(x + (p.x - x) * k, p.y * k, z + (p.z - z) * k);
                    normals[idx] = Vec3.lerp(up, normalAt(x, z, t), k).normalize();
                }
            }
        }

        int[] faces = new int[n * n * 6];
        int f = 0;
        for (int iz = 0; iz < n; iz++) {
            for (int ix = 0; ix < n; ix++) {
                int a = iz * side + ix;
                int b = a + 1;
                int c = a + side;
                int d = c + 1;
                // Wicklung gegen den Uhrzeigersinn von oben gesehen -> Normale nach +Y
                faces[f++] = a;
                faces[f++] = c;
                faces[f++] = b;
                faces[f++] = b;
                faces[f++] = c;
                faces[f++] = d;
            }
        }
        return new Mesh(positions, normals, faces);
    }

    // ------------------------------------------------------------ intern

    private GerstnerWave[] ensureWaves() {
        GerstnerWave[] ws = waves;
        if (ws == null) {
            ws = GerstnerWave.spectrum(waveCount, amplitude, wavelength, choppiness,
                    speed, windDirection, spread, seed);
            waves = ws;
        }
        return ws;
    }

    /**
     * Bildet den Gitterparameter {@code u} in [-1,1] auf einen Faktor der halben
     * Kantenl&auml;nge ab: nahe 0 nahezu identisch, am Rand um {@code stretch} gedehnt.
     */
    private static float warp(float u, float stretch) {
        if (stretch <= 0f) {
            return u;
        }
        float a = Math.abs(u);
        float f = a + stretch * (float) Math.pow(a, WARP_POWER);
        return (u < 0) ? -f : f;
    }

    /** Klassische Hermite-Blende: 0 unterhalb {@code a}, 1 oberhalb {@code b}. */
    private static float smoothstep(float a, float b, float x) {
        float t = clamp((x - a) / (b - a), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
