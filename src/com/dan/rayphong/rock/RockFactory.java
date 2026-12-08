package com.dan.rayphong.rock;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>RockFactory</b> — streut Felsen per Rejection-Sampling &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.forest.ForestFactory}:
 * zuf&auml;llige Positionen im Quadrat {@code [-halfArea, +halfArea]²}, wobei
 * ein Mindestabstand ({@link #MIN_DISTANCE}) eingehalten wird. Jeder Fels
 * bekommt einen individuellen Seed, zuf&auml;llige Y-Rotation und eine
 * Skalierung im Bereich {@code [MIN_SCALE, MAX_SCALE]}.</p>
 *
 * <p>Optional wird eine {@link TerrainHeightFunction} &uuml;bergeben, sodass die
 * Felsen auf dem Gel&auml;nde aufliegen statt auf Y=0 zu schweben.</p>
 *
 * @author com.dan
 */
public final class RockFactory {

    private RockFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Fels-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE   = 2.2f;

    /** Randabstand — keine Felsen am Rand der Fl&auml;che. */
    private static final float BORDER_MARGIN  = 2.0f;

    /** Maximale Fehlversuche pro Fels, bevor aufgegeben wird. */
    private static final int   MAX_RETRIES    = 40;

    /** Minimale Skalierung. */
    private static final float MIN_SCALE      = 0.50f;

    /** Maximale Skalierung. */
    private static final float MAX_SCALE      = 1.80f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Felsen.
     *
     * @param count    gew&uuml;nschte Anzahl (tats&auml;chlich evtl. weniger bei Platzmangel)
     * @param areaSize Seitenl&auml;nge des quadratischen Streubereichs
     * @param seed     Zufallssaat
     * @param types    erlaubte Felstypen (mindestens einer)
     * @return Liste der platzierten Felsen
     */
    public static List<PlacedRock> create(int count, float areaSize, long seed,
                                          RockType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt eine Liste platzierter Felsen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y=0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Felstypen
     * @return Liste der platzierten Felsen
     */
    public static List<PlacedRock> create(int count, float areaSize,
                                          TerrainHeightFunction heightFn,
                                          long seed, RockType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein RockType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea = areaSize / 2f;
        float placeMin = -halfArea + BORDER_MARGIN;
        float placeMax =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedRock> rocks = new ArrayList<PlacedRock>();
        List<float[]>    positions = new ArrayList<float[]>();  // f&uuml;r Abstandspr&uuml;fung

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                // Mindestabstand pr&uuml;fen
                if (tooClose(x, z, positions)) continue;

                // Typ zuf&auml;llig w&auml;hlen
                RockType type = types[rnd.nextInt(types.length)];

                // Skalierung
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);

                // Y-Rotation
                float rotY = rnd.nextFloat() * (float) (2.0 * Math.PI);

                // Individueller Mesh-Seed
                long rockSeed = seed ^ ((long) i * 0x9E37_79B9L + 0xFEDC_BA98L);

                // Mesh erzeugen
                RockMesh rockMesh = RockMesh.build(type, rockSeed);

                // Y-Position: Gel&auml;ndeh&ouml;he oder 0
                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedRock rock = new PlacedRock(pos, scale, rotY, type, rockMesh);

                rocks.add(rock);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return rocks;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    /**
     * Pr&uuml;ft ob die Position (x, z) zu nah an einem bereits platzierten Fels liegt.
     */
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
