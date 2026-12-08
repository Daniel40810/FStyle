package com.dan.rayphong.canyon;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>CanyonFactory</b> — streut Canyon-/Mesa-Formationen per Rejection-Sampling
 * &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.ice.IceFactory}, mit noch
 * gr&ouml;&szlig;erem Mindestabstand ({@link #MIN_DISTANCE} = 8) — Mesas und Buttes
 * sind die gr&ouml;&szlig;ten K&ouml;rper aller RayPhong-Biome und brauchen Abstand,
 * um als eigenst&auml;ndige Tafelberge statt als verschmolzener Gebirgszug
 * zu wirken.</p>
 *
 * @author com.dan
 */
public final class CanyonFactory {

    private CanyonFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 8.0f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 4.0f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.55f;
    private static final float MAX_SCALE     = 1.35f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Canyon-Formationen (ohne Gel&auml;ndeanpassung).
     */
    public static List<PlacedCanyon> create(int count, float areaSize, long seed,
                                             CanyonType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Canyon-Formationen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 6–10)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Formationstypen
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedCanyon> create(int count, float areaSize,
                                             TerrainHeightFunction heightFn,
                                             long seed, CanyonType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein CanyonType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedCanyon> canyonList = new ArrayList<PlacedCanyon>();
        List<float[]>      positions  = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                CanyonType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long canyonSeed = seed ^ ((long) i * 0xB6E1_9F53L + 0x4D2A_71C7L);
                CanyonMesh mesh = CanyonMesh.build(type, canyonSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedCanyon canyon = new PlacedCanyon(pos, scale, rotY, type, mesh);

                canyonList.add(canyon);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return canyonList;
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
