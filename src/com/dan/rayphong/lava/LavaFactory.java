package com.dan.rayphong.lava;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>LavaFactory</b> — streut Lavaformationen per Rejection-Sampling &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.snow.SnowFactory},
 * mit angepasstem Mindestabstand ({@link #MIN_DISTANCE} = 5) f&uuml;r
 * die breiten Lavastr&ouml;me. Formationen d&uuml;rfen leicht &uuml;berlappen —
 * das erzeugt den Eindruck eines zusammenh&auml;ngenden Lavafeldes.</p>
 *
 * @author com.dan
 */
public final class LavaFactory {

    private LavaFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 5.0f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 3.0f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.60f;
    private static final float MAX_SCALE     = 1.45f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Lavaformationen (ohne Gel&auml;ndeanpassung).
     */
    public static List<PlacedLava> create(int count, float areaSize, long seed,
                                          LavaType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Lavaformationen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 8–14)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Lava-Typen
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedLava> create(int count, float areaSize,
                                          TerrainHeightFunction heightFn,
                                          long seed, LavaType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein LavaType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedLava> lavaList  = new ArrayList<PlacedLava>();
        List<float[]>    positions = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                LavaType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long lavaSeed = seed ^ ((long) i * 0xBA5A_1E71L + 0xAF12_C4DBL);
                LavaMesh mesh = LavaMesh.build(type, lavaSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedLava lava = new PlacedLava(pos, scale, rotY, type, mesh);

                lavaList.add(lava);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return lavaList;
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
