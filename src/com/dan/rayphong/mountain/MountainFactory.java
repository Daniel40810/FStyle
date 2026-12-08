package com.dan.rayphong.mountain;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>MountainFactory</b> — streut Berge per Rejection-Sampling &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.rock.RockFactory}, aber mit
 * gr&ouml;&szlig;erem Mindestabstand ({@link #MIN_DISTANCE} = 8) und weniger Elementen
 * pro Szene. Berge &uuml;berlappen optisch etwas — das ist gew&uuml;nscht f&uuml;r den
 * Eindruck einer zusammenh&auml;ngenden Bergkette.</p>
 *
 * @author com.dan
 */
public final class MountainFactory {

    private MountainFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Berg-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE   = 8.0f;

    /** Randabstand. */
    private static final float BORDER_MARGIN  = 4.0f;

    /** Maximale Fehlversuche pro Berg. */
    private static final int   MAX_RETRIES    = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE      = 0.70f;
    private static final float MAX_SCALE      = 1.40f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Berge.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 3–8 f&uuml;r eine Bergkette)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param seed     Zufallssaat
     * @param types    erlaubte Bergtypen (mindestens einer)
     * @return Liste der platzierten Berge
     */
    public static List<PlacedMountain> create(int count, float areaSize, long seed,
                                              MountainType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Berge mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y=0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Bergtypen
     * @return Liste der platzierten Berge
     */
    public static List<PlacedMountain> create(int count, float areaSize,
                                              TerrainHeightFunction heightFn,
                                              long seed, MountainType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein MountainType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedMountain> mountains = new ArrayList<PlacedMountain>();
        List<float[]>        positions = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                MountainType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long mtSeed = seed ^ ((long) i * 0xB5C2_3D71L + 0x1234_ABCDL);
                MountainMesh mesh = MountainMesh.build(type, mtSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedMountain mt = new PlacedMountain(pos, scale, rotY, type, mesh);

                mountains.add(mt);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return mountains;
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
