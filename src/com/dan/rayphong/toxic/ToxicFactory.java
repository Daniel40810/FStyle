package com.dan.rayphong.toxic;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>ToxicFactory</b> — streut Giftsumpf-Formationen per Rejection-Sampling
 * &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.swamp.SwampFactory}.</p>
 *
 * @author com.dan
 */
public final class ToxicFactory {

    private ToxicFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 5.5f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 4.0f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.75f;
    private static final float MAX_SCALE     = 1.30f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Giftsumpf-Formationen (ohne Gel&auml;ndeanpassung).
     */
    public static List<PlacedToxicFormation> create(int count, float areaSize, long seed,
                                                      ToxicType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Giftsumpf-Formationen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 8–14)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Formationstypen
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedToxicFormation> create(int count, float areaSize,
                                                      TerrainHeightFunction heightFn,
                                                      long seed, ToxicType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein ToxicType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedToxicFormation> formationList = new ArrayList<PlacedToxicFormation>();
        List<float[]>              positions     = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                ToxicType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long formSeed = seed ^ ((long) i * 0x9E37_79B9L + 0x2545_F491L);
                ToxicMesh mesh = ToxicMesh.build(type, formSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedToxicFormation formation = new PlacedToxicFormation(pos, scale, rotY, type, mesh);

                formationList.add(formation);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return formationList;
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
