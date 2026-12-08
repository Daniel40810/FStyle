package com.dan.fsealanemap;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>FVesselMeshFactory</b> &mdash; Rumpf, Aufbau und Mole.
 *
 * <p>Aufbau und Schornstein kommen aus {@link MeshFactory}; eigen ist nur der
 * <b>Rumpf</b>. Er ist kein Rotationsk&ouml;rper: Ein Schiff ist l&auml;ngs
 * unsymmetrisch (spitzer Bug, breites Heck), und quer hat es einen flachen
 * Boden mit senkrechten Seiten. Beides zusammen l&auml;sst sich weder mit
 * {@code frustum} noch mit {@code lofted} bauen.</p>
 *
 * <p>Der Rumpf entsteht deshalb aus <b>Spanten</b>, wie beim echten Schiffbau:
 * eine Reihe von Querschnitten vom Bug zum Heck, jeder mit eigener Breite,
 * verbunden zu einer Au&szlig;enhaut. Die Wasserlinie liegt bei {@code y = 0}; alles
 * darunter ist Tiefgang und wird von der Wasserfl&auml;che verdeckt &mdash; das
 * &uuml;bernimmt der Z-Puffer, es braucht keine Sonderbehandlung.</p>
 *
 * @author com.dan
 */
public final class FVesselMeshFactory {

    private FVesselMeshFactory() { }

    /** Ein Schiff in seine Bauteile zerlegt. */
    public static final class Hull {
        /** Au&szlig;enhaut, L&auml;ngsachse entlang +Z (Fahrtrichtung), Wasserlinie bei {@code y = 0}. */
        public final Mesh body;
        /**
         * Deckfl&auml;che &mdash; eigenes Netz, damit sie ein eigenes Material bekommt.
         *
         * <p>Das ist der Unterschied zwischen einem Schiff und einer Planke: Von
         * oben, und genau so sieht man eine Seekarte an, ist das Deck die einzige
         * Fl&auml;che, die man &uuml;berhaupt zu sehen bekommt. Steckt sie im selben Netz
         * wie die Bordwand, bekommt sie deren Farbe, und der Rumpf wird zum
         * dunklen Strich.</p>
         */
        public final Mesh deck;
        /** Deckshaus. */
        public final Mesh house;
        /** Schornstein. */
        public final Mesh funnel;
        /** Ein Ladungsblock &mdash; wird je nach Ladung mehrfach gesetzt. */
        public final Mesh cargoBlock;

        public final float length;
        public final float beam;
        public final float draft;
        public final float freeboard;
        /** Lage des Deckshauses auf der L&auml;ngsachse. */
        public final float houseZ;
        public final float houseY;
        public final float funnelY;

        private float[] stationZ;
        private float[] stationHalfBeam;

        /**
         * Halbe Rumpfbreite an der L&auml;ngsposition {@code z}.
         *
         * <p>Wer etwas auf das Deck stellt, muss wissen, wie breit das Deck dort
         * &uuml;berhaupt ist &mdash; sonst h&auml;ngt die Ladung &uuml;ber die Bordwand.</p>
         */
        public float halfBeamAt(float z) {
            float[] zs = stationZ;
            if (zs == null || zs.length < 2) {
                return beam * 0.5f;
            }
            if (z <= zs[0]) {
                return stationHalfBeam[0];
            }
            if (z >= zs[zs.length - 1]) {
                return stationHalfBeam[zs.length - 1];
            }
            for (int i = 0; i + 1 < zs.length; i++) {
                if (z <= zs[i + 1]) {
                    float t = (z - zs[i]) / (zs[i + 1] - zs[i]);
                    return stationHalfBeam[i] + (stationHalfBeam[i + 1] - stationHalfBeam[i]) * t;
                }
            }
            return beam * 0.5f;
        }

        /** Vorderes Ende des Laderaums auf der L&auml;ngsachse. */
        public final float holdFore;
        /** Hinteres Ende des Laderaums (vor dem Deckshaus). */
        public final float holdAft;

        Hull(Mesh body, Mesh deck, Mesh house, Mesh funnel, Mesh cargoBlock,
             float length, float beam,
             float draft, float freeboard, float houseZ, float houseY, float funnelY,
             float holdAft, float holdFore) {
            this.body = body;
            this.deck = deck;
            this.house = house;
            this.funnel = funnel;
            this.cargoBlock = cargoBlock;
            this.holdAft = holdAft;
            this.holdFore = holdFore;
            this.length = length;
            this.beam = beam;
            this.draft = draft;
            this.freeboard = freeboard;
            this.houseZ = houseZ;
            this.houseY = houseY;
            this.funnelY = funnelY;
        }
    }

    /**
     * Baut ein Schiff.
     *
     * @param length    L&auml;nge &uuml;ber alles
     * @param beam      gr&ouml;&szlig;te Breite
     * @param draft     Tiefgang unter der Wasserlinie
     * @param freeboard H&ouml;he des Decks &uuml;ber der Wasserlinie
     * @param stations  Anzahl Spanten (&gt;= 5)
     */
    public static Hull hull(float length, float beam, float draft, float freeboard, int stations) {
        int n = Math.max(5, stations);
        float halfL = length * 0.5f;

        // Spantenbreite: vorn spitz, mittschiffs voll, achtern etwas schmaler.
        // Die Potenz vorn macht den Bug schlank, ohne ihn zur Nadel zu ziehen.
        float[] zs = new float[n];
        float[] halfBeam = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1);          // 0 = Heck, 1 = Bug
            zs[i] = -halfL + length * t;
            float w;
            if (t > 0.62f) {
                float u = (1f - t) / 0.38f;          // 1 mittschiffs -> 0 am Bug
                w = (float) Math.pow(u, 0.62);
            } else {
                float u = t / 0.62f;                 // 0 am Heck -> 1 mittschiffs
                w = 0.72f + 0.28f * u;
            }
            halfBeam[i] = beam * 0.5f * w;
        }

        // Sprung (Sheer): Das Deck steigt zum Bug hin an, achtern nur wenig.
        // Ohne ihn ist der Rumpf ein Brett -- und aus der Entfernung, in der eine
        // Karte gelesen wird, ist genau diese Linie das Einzige, woran man vorn
        // von hinten unterscheidet.
        float[] deckY = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1);
            float u = 2f * t - 1f;                  // -1 Heck, +1 Bug
            float rise = 0.10f * u * u + ((u > 0f) ? 0.52f * u * u : 0f);
            deckY[i] = freeboard * (1f + rise);
        }

        List<Vec3> pos = new ArrayList<Vec3>();
        List<Vec3> nrm = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // Drei Laengsreihen je Seite: Kiel, Wasserlinie, Deckskante.
        // Mehr braucht es nicht - ein Frachter ist im Querschnitt fast ein Kasten.
        int rows = 3;
        int base = pos.size();
        for (int side = 0; side < 2; side++) {
            float sgn = (side == 0) ? -1f : 1f;
            for (int r = 0; r < rows; r++) {
                for (int i = 0; i < n; i++) {
                    // Der Kiel laeuft schmaler als die Wasserlinie: flacher Boden.
                    float k = (r == 0) ? 0.55f : 1f;
                    float y = (r == 0) ? -draft : ((r == 1) ? 0f : deckY[i]);
                    pos.add(new Vec3(sgn * halfBeam[i] * k, y, zs[i]));
                    nrm.add(new Vec3(sgn, (r == 0) ? -0.4f : 0.1f, 0f).normalize());
                    uvs.add(new Vec2((float) i / (n - 1), (float) r / (rows - 1)));
                }
            }
        }
        // Aussenhaut je Seite
        for (int side = 0; side < 2; side++) {
            int off = base + side * rows * n;
            for (int r = 0; r < rows - 1; r++) {
                for (int i = 0; i < n - 1; i++) {
                    int a = off + r * n + i;
                    int b = a + 1;
                    int c = a + n;
                    int d = c + 1;
                    if (side == 1) {
                        faces.add(a); faces.add(c); faces.add(b);
                        faces.add(b); faces.add(c); faces.add(d);
                    } else {
                        faces.add(a); faces.add(b); faces.add(c);
                        faces.add(b); faces.add(d); faces.add(c);
                    }
                }
            }
        }

        // Spiegelheck: die letzte Spantflaeche schliessen
        int stern = pos.size();
        float hb = halfBeam[0];
        pos.add(new Vec3(-hb, deckY[0], zs[0]));      nrm.add(new Vec3(0, 0, -1)); uvs.add(new Vec2(0, 0));
        pos.add(new Vec3(hb, deckY[0], zs[0]));       nrm.add(new Vec3(0, 0, -1)); uvs.add(new Vec2(1, 0));
        pos.add(new Vec3(hb * 0.55f, -draft, zs[0])); nrm.add(new Vec3(0, 0, -1)); uvs.add(new Vec2(1, 1));
        pos.add(new Vec3(-hb * 0.55f, -draft, zs[0])); nrm.add(new Vec3(0, 0, -1)); uvs.add(new Vec2(0, 1));
        faces.add(stern); faces.add(stern + 1); faces.add(stern + 2);
        faces.add(stern); faces.add(stern + 2); faces.add(stern + 3);

        Mesh body = toMesh(pos, nrm, uvs, faces);

        // ---- Deck als eigenes Netz: eigene Farbe, eigene Glanzstaerke.
        List<Vec3> dp = new ArrayList<Vec3>();
        List<Vec3> dn = new ArrayList<Vec3>();
        List<Vec2> du = new ArrayList<Vec2>();
        List<Integer> df = new ArrayList<Integer>();
        for (int side = 0; side < 2; side++) {
            float sgn = (side == 0) ? -1f : 1f;
            for (int i = 0; i < n; i++) {
                dp.add(new Vec3(sgn * halfBeam[i], deckY[i], zs[i]));
                // Die Normale folgt dem Sprung, sonst wirkt das Deck flach
                // aufgeklebt statt gewoelbt.
                float slope = (i == 0) ? (deckY[1] - deckY[0]) / (zs[1] - zs[0])
                        : (i == n - 1) ? (deckY[n - 1] - deckY[n - 2]) / (zs[n - 1] - zs[n - 2])
                        : (deckY[i + 1] - deckY[i - 1]) / (zs[i + 1] - zs[i - 1]);
                dn.add(new Vec3(0, 1, -slope).normalize());
                du.add(new Vec2((float) i / (n - 1), side));
            }
        }
        // Wicklung gegen die Vertexnormale geprueft, nicht gegen das Bild:
        // a=(-hb,z_i), b=(-hb,z_i+1), c=(+hb,z_i). Kante b-a zeigt nach +Z,
        // Kante c-a nach +X, und Z x X = +Y -- das Deck schaut nach oben.
        for (int i = 0; i < n - 1; i++) {
            int a = i;                 // Backbord
            int b = a + 1;
            int c = n + i;             // Steuerbord
            int d = c + 1;
            df.add(a); df.add(b); df.add(c);
            df.add(b); df.add(d); df.add(c);
        }
        Mesh deck = toMesh(dp, dn, du, df);

        float houseZ = -length * 0.30f;
        float houseY = freeboard;
        Mesh house = MeshFactory.cube(1f);
        Mesh funnel = MeshFactory.cylinder(0.5f, 1f, 10);
        Mesh cargoBlock = MeshFactory.cube(1f);
        float funnelY = freeboard + beam * 0.52f;

        // Laderaum: zwischen Deckshaus und Back. Nur hier duerfen Container stehen.
        float holdAft = houseZ + length * 0.09f;
        float holdFore = length * 0.34f;

        Hull out = new Hull(body, deck, house, funnel, cargoBlock, length, beam, draft, freeboard,
                houseZ, houseY, funnelY, holdAft, holdFore);
        out.stationZ = zs;
        out.stationHalfBeam = halfBeam;
        return out;
    }

    /**
     * Eine Hafenmole: flache Scheibe auf der Wasserlinie mit einem Sockel
     * darunter.
     *
     * @param radius Radius der Mole
     * @param height H&ouml;he &uuml;ber der Wasserlinie
     */
    public static Mesh quay(float radius, float height) {
        return MeshFactory.frustum(radius * 1.12f, radius, height + 0.5f, 18, false, true);
    }

    private static Mesh toMesh(List<Vec3> pos, List<Vec3> nrm, List<Vec2> uvs, List<Integer> faces) {
        Vec3[] p = pos.toArray(new Vec3[0]);
        Vec3[] nn = nrm.toArray(new Vec3[0]);
        Vec2[] u = uvs.toArray(new Vec2[0]);
        int[] f = new int[faces.size()];
        for (int i = 0; i < f.length; i++) {
            f[i] = faces.get(i).intValue();
        }
        return new Mesh(p, nn, u, f);
    }
}
