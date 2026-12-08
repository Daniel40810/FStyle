package com.dan.rayphong.volcano;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>VolcanoFactory</b> — streut Vulkanformationen per Rejection-Sampling
 * &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.canyon.CanyonFactory} — die
 * gr&ouml;&szlig;ten K&ouml;rper aller RayPhong-Biome neben den Mesas, deshalb ein
 * entsprechend gro&szlig;er Mindestabstand ({@link #MIN_DISTANCE} = 9).</p>
 *
 * @author com.dan
 */
public final class VolcanoFactory {

    private VolcanoFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 9.0f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 4.5f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.55f;
    private static final float MAX_SCALE     = 1.30f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Vulkanformationen (ohne Gel&auml;ndeanpassung).
     */
    public static List<PlacedVolcano> create(int count, float areaSize, long seed,
                                              VolcanoType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Vulkanformationen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 4–8)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Formationstypen
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedVolcano> create(int count, float areaSize,
                                              TerrainHeightFunction heightFn,
                                              long seed, VolcanoType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein VolcanoType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedVolcano> volcanoList = new ArrayList<PlacedVolcano>();
        List<float[]>       positions   = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                VolcanoType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long volcanoSeed = seed ^ ((long) i * 0xE174_2B9DL + 0x6C3F_8A57L);
                VolcanoMesh mesh = VolcanoMesh.build(type, volcanoSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedVolcano volcano = new PlacedVolcano(pos, scale, rotY, type, mesh);

                volcanoList.add(volcano);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return volcanoList;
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
