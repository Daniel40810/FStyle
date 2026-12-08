package com.dan.rayphong.moor;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>MoorFactory</b> — streut Moorformationen per Rejection-Sampling &uuml;ber
 * eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.swamp.SwampFactory}. Der
 * Mindestabstand liegt etwas h&ouml;her als bei Swamp — ein offenes Moor wirkt
 * gerade dadurch glaubw&uuml;rdig, dass zwischen den Bulten/Büschen freie Torf-
 * und Wasserfl&auml;chen sichtbar bleiben, statt geschlossen &uuml;berwuchert zu sein.</p>
 *
 * @author com.dan
 */
public final class MoorFactory {

    private MoorFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 4.5f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 3.0f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.65f;
    private static final float MAX_SCALE     = 1.35f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Moorformationen (ohne Gel&auml;ndeanpassung).
     */
    public static List<PlacedMoor> create(int count, float areaSize, long seed,
                                           MoorType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Moorformationen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 12–20)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Formationstypen
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedMoor> create(int count, float areaSize,
                                           TerrainHeightFunction heightFn,
                                           long seed, MoorType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein MoorType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedMoor> moorList  = new ArrayList<PlacedMoor>();
        List<float[]>    positions = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                MoorType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long moorSeed = seed ^ ((long) i * 0x7C42_9DE3L + 0x1B87_3355L);
                MoorMesh mesh = MoorMesh.build(type, moorSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedMoor moor = new PlacedMoor(pos, scale, rotY, type, mesh);

                moorList.add(moor);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return moorList;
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
