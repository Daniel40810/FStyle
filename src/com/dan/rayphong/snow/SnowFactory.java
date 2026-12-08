package com.dan.rayphong.snow;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>SnowFactory</b> — streut Schneeformationen per Rejection-Sampling &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.desert.DesertFactory},
 * mit angepasstem Mindestabstand ({@link #MIN_DISTANCE} = 4) f&uuml;r die
 * dichtere Schneelandschaft. Formationen d&uuml;rfen leicht &uuml;berlappen —
 * das erzeugt den Eindruck einer durchgehenden Schneedecke.</p>
 *
 * @author com.dan
 */
public final class SnowFactory {

    private SnowFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 4.0f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 3.0f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.55f;
    private static final float MAX_SCALE     = 1.50f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Schneeformationen (ohne Gel&auml;ndeanpassung).
     */
    public static List<PlacedSnow> create(int count, float areaSize, long seed,
                                          SnowType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Schneeformationen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 10–18)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Schneetypen
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedSnow> create(int count, float areaSize,
                                          TerrainHeightFunction heightFn,
                                          long seed, SnowType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein SnowType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedSnow> snowList  = new ArrayList<PlacedSnow>();
        List<float[]>    positions = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                SnowType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long snowSeed = seed ^ ((long) i * 0xC5A2_8E71L + 0xFE12_34ABL);
                SnowMesh mesh = SnowMesh.build(type, snowSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedSnow snow = new PlacedSnow(pos, scale, rotY, type, mesh);

                snowList.add(snow);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return snowList;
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
