package com.dan.rayphong.crystal;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>CrystalFactory</b> — streut Kristallformationen per Rejection-Sampling
 * &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.ice.IceFactory}, mit
 * mittlerem Mindestabstand ({@link #MIN_DISTANCE} = 4.5) — Kristallb&uuml;schel
 * d&uuml;rfen dichter stehen als Eisberge, aber nicht so dicht wie
 * &uuml;berwucherte Sumpfformationen.</p>
 *
 * @author com.dan
 */
public final class CrystalFactory {

    private CrystalFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 4.5f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 3.0f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.55f;
    private static final float MAX_SCALE     = 1.40f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Kristallformationen (ohne Gel&auml;ndeanpassung).
     */
    public static List<PlacedCrystal> create(int count, float areaSize, long seed,
                                              CrystalType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Kristallformationen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 12–18)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Formationstypen
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedCrystal> create(int count, float areaSize,
                                              TerrainHeightFunction heightFn,
                                              long seed, CrystalType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein CrystalType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedCrystal> crystalList = new ArrayList<PlacedCrystal>();
        List<float[]>       positions   = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                CrystalType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long crystalSeed = seed ^ ((long) i * 0x9D2C_5EAFL + 0x3B7A_84D1L);
                CrystalMesh mesh = CrystalMesh.build(type, crystalSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedCrystal crystal = new PlacedCrystal(pos, scale, rotY, type, mesh);

                crystalList.add(crystal);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return crystalList;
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
