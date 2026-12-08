package com.dan.rayphong.salt;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>SaltFactory</b> — streut Salzkrusten-Formationen per Rejection-Sampling
 * &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.desert.DesertFactory},
 * mit kleinerem Mindestabstand ({@link #MIN_DISTANCE} = 3) — die Formationen
 * selbst sind viel kleiner als D&uuml;nen und stehen typischerweise verstreut
 * &uuml;ber die riesige, ansonsten leere Salzfl&auml;che, nicht dicht gedr&auml;ngt.</p>
 *
 * @author com.dan
 */
public final class SaltFactory {

    private SaltFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 3.0f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 2.0f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.65f;
    private static final float MAX_SCALE     = 1.45f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Salzformationen (ohne Gel&auml;ndeanpassung, Y = 0).
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 10–20 f&uuml;r verstreute Akzente)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param seed     Zufallssaat
     * @param types    erlaubte Formationstypen (mindestens einer)
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedSaltFormation> create(int count, float areaSize, long seed,
                                                     SaltType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Salzformationen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Formationstypen
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedSaltFormation> create(int count, float areaSize,
                                                     TerrainHeightFunction heightFn,
                                                     long seed, SaltType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein SaltType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedSaltFormation> formations = new ArrayList<PlacedSaltFormation>();
        List<float[]>             positions  = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                SaltType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long formSeed = seed ^ ((long) i * 0xA17C_5B2FL + 0x1EAD_5A17L);
                SaltMoundMesh mesh = SaltMoundMesh.build(type, formSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedSaltFormation formation = new PlacedSaltFormation(pos, scale, rotY, type, mesh);

                formations.add(formation);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return formations;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static boolean tooClose(float x, float z, List<float[]> placed) {
        float minDist2 = MIN_DISTANCE * MIN_DISTANCE;
        for (int i = 0, n = placed.size(); i < n; i++) {
            float[] p = placed.get(i);
            float dx = x - p[0];
            float dz = z - p[1];
            if (dx * dx + dz * dz < minDist2) return true;
        }
        return false;
    }
}
