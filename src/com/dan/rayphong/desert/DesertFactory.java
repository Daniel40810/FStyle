package com.dan.rayphong.desert;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>DesertFactory</b> — streut D&uuml;nen per Rejection-Sampling &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.mountain.MountainFactory},
 * mit angepasstem Mindestabstand ({@link #MIN_DISTANCE} = 5) f&uuml;r die dichtere
 * D&uuml;nenstreuung. D&uuml;nen d&uuml;rfen optisch leicht &uuml;berlappen — das erzeugt
 * den Eindruck eines zusammenh&auml;ngenden D&uuml;nenfeldes.</p>
 *
 * @author com.dan
 */
public final class DesertFactory {

    private DesertFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei D&uuml;nen-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 5.0f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 3.0f;

    /** Maximale Fehlversuche pro D&uuml;ne. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.60f;
    private static final float MAX_SCALE     = 1.50f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter D&uuml;nen (ohne Gel&auml;ndeanpassung, Y = 0).
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 8–15 f&uuml;r ein D&uuml;nenfeld)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param seed     Zufallssaat
     * @param types    erlaubte D&uuml;nentypen (mindestens einer)
     * @return Liste der platzierten D&uuml;nen
     */
    public static List<PlacedDune> create(int count, float areaSize, long seed,
                                          DesertType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt D&uuml;nen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte D&uuml;nentypen
     * @return Liste der platzierten D&uuml;nen
     */
    public static List<PlacedDune> create(int count, float areaSize,
                                          TerrainHeightFunction heightFn,
                                          long seed, DesertType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein DesertType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedDune> dunes     = new ArrayList<PlacedDune>();
        List<float[]>    positions = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                DesertType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long duneSeed = seed ^ ((long) i * 0xD5A2_4E71L + 0x5678_DCBAL);
                DuneMesh mesh = DuneMesh.build(type, duneSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedDune dune = new PlacedDune(pos, scale, rotY, type, mesh);

                dunes.add(dune);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return dunes;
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
