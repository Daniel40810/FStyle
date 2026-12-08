package com.dan.rayphong.ruins;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>RuinFactory</b> — streut Ruinenformationen per Rejection-Sampling
 * &uuml;ber eine Fl&auml;che.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.canyon.CanyonFactory}.
 * Anders als bei organischen Biomen variiert die Fu&szlig;abdruckgr&ouml;&szlig;e hier
 * stark (eine S&auml;ule braucht kaum Platz, ein Stufensockel viel) — der feste
 * {@link #MIN_DISTANCE} ist ein Kompromiss, genau wie bei Canyon.</p>
 *
 * @author com.dan
 */
public final class RuinFactory {

    private RuinFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren (Welt-Einheiten). */
    private static final float MIN_DISTANCE  = 6.5f;

    /** Randabstand. */
    private static final float BORDER_MARGIN = 4.0f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.70f;
    private static final float MAX_SCALE     = 1.25f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Ruinenformationen (ohne Gel&auml;ndeanpassung).
     */
    public static List<PlacedRuin> create(int count, float areaSize, long seed,
                                           RuinType... types) {
        return create(count, areaSize, null, seed, types);
    }

    /**
     * Erzeugt Ruinenformationen mit Gel&auml;ndeanpassung.
     *
     * @param count    gew&uuml;nschte Anzahl (typisch 8–14)
     * @param areaSize Seitenl&auml;nge des Streubereichs
     * @param heightFn Gel&auml;ndeh&ouml;he (oder {@code null} f&uuml;r Y = 0)
     * @param seed     Zufallssaat
     * @param types    erlaubte Formationstypen
     * @return Liste der platzierten Formationen
     */
    public static List<PlacedRuin> create(int count, float areaSize,
                                           TerrainHeightFunction heightFn,
                                           long seed, RuinType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein RuinType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfArea   = areaSize / 2f;
        float placeMin   = -halfArea + BORDER_MARGIN;
        float placeMax   =  halfArea - BORDER_MARGIN;
        float placeRange = placeMax - placeMin;

        List<PlacedRuin> ruinList  = new ArrayList<PlacedRuin>();
        List<float[]>    positions = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float x = placeMin + rnd.nextFloat() * placeRange;
                float z = placeMin + rnd.nextFloat() * placeRange;

                if (tooClose(x, z, positions)) continue;

                RuinType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                float rotY  = rnd.nextFloat() * (float)(2.0 * Math.PI);

                long ruinSeed = seed ^ ((long) i * 0x9E37_79B9L + 0x85EB_CA6BL);
                RuinMesh mesh = RuinMesh.build(type, ruinSeed);

                float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

                Vec3 pos = new Vec3(x, y, z);
                PlacedRuin ruin = new PlacedRuin(pos, scale, rotY, type, mesh);

                ruinList.add(ruin);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return ruinList;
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
