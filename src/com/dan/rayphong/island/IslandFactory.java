package com.dan.rayphong.island;

import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>IslandFactory</b> — streut schwebende Inseln per Rejection-Sampling
 * in einem Luftvolumen.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.crystal.CrystalFactory},
 * aber ohne Gel&auml;ndeanpassung: statt einer {@code x/z}-Fl&auml;che mit
 * gemeinsamer H&ouml;henfunktion wird ein {@code x/y/z}-Luftraum bef&uuml;llt, und
 * der Mindestabstand wird im vollen 3D-Raum gepr&uuml;ft — zwei Inseln sollen
 * sich auch dann nicht durchdringen, wenn sie auf unterschiedlicher
 * Flugh&ouml;he liegen, aber horizontal nah beieinander sind.</p>
 *
 * @author com.dan
 */
public final class IslandFactory {

    private IslandFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Inselzentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 9.0f;

    /** Randabstand in der Horizontalen. */
    private static final float BORDER_MARGIN = 3.0f;

    /** Maximale Fehlversuche pro Insel. */
    private static final int   MAX_RETRIES   = 60;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.55f;
    private static final float MAX_SCALE     = 1.35f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste schwebender Inseln in einem quaderf&ouml;rmigen Luftraum.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 8–14)
     * @param areaSize Seitenl&auml;nge des horizontalen Streubereichs
     * @param minY     tiefste erlaubte Plateauh&ouml;he
     * @param maxY     h&ouml;chste erlaubte Plateauh&ouml;he
     * @param seed     Zufallssaat
     * @param types    erlaubte Formationstypen
     * @return Liste der platzierten Inseln
     */
    public static List<PlacedIsland> create(int count, float areaSize,
                                             float minY, float maxY,
                                             long seed, IslandType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein IslandType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;
        float yRange     = Math.max(0.01f, maxY - minY);

        List<PlacedIsland> islandList = new ArrayList<PlacedIsland>();
        List<float[]>       positions = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float y = minY + rnd.nextFloat() * yRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, y, z, positions)) continue;

                IslandType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long islandSeed = seed ^ ((long) i * 0x9D2C_5EAFL + 0x3B7A_84D1L);
                IslandMesh mesh = IslandMesh.build(type, islandSeed);

                Vec3 pos = new Vec3(x, y, z);
                PlacedIsland island = new PlacedIsland(pos, scale, rotY, type, mesh);

                islandList.add(island);
                positions.add(new float[]{ x, y, z });
                placed = true;
            }
        }

        return islandList;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static boolean tooClose(float x, float y, float z, List<float[]> placed) {
        float minDist2 = MIN_DISTANCE * MIN_DISTANCE;
        for (int i = 0, n = placed.size(); i < n; i++) {
            float[] p = placed.get(i);
            float dx = x - p[0];
            float dy = y - p[1];
            float dz = z - p[2];
            if (dx * dx + dy * dy + dz * dz < minDist2) return true;
        }
        return false;
    }
}
