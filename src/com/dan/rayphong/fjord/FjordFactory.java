package com.dan.rayphong.fjord;

import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>FjordFactory</b> — streut Kliffformationen entlang zweier Ufer eines
 * Wasserkanals.
 *
 * <p>Anders als {@link com.dan.rayphong.canyon.CanyonFactory} (freie
 * Rejection-Sampling-Streuung &uuml;ber eine Fl&auml;che) ist ein Fjord kein
 * Feld, sondern ein <em>Kanal</em>: Formationen stehen abwechselnd am
 * linken und rechten Ufer, mit freiem Wasser dazwischen. Die x-Koordinate
 * ergibt sich daher nicht aus freier Streuung, sondern aus Uferseite +
 * Abstand vom Kanalrand; nur die z-Koordinate (entlang des Kanals) und der
 * Uferabstand selbst werden zuf&auml;llig gew&auml;hlt.</p>
 *
 * @author com.dan
 */
public final class FjordFactory {

    private FjordFactory() { }

    // ---------------------------------------------------------------- Konfig

    /** Mindestabstand zwischen zwei Formations-Zentren auf demselben Ufer. */
    private static final float MIN_DISTANCE  = 7.0f;

    /** Randabstand entlang des Kanals (z-Achse). */
    private static final float BORDER_MARGIN = 4.0f;

    /** Maximale Fehlversuche pro Formation. */
    private static final int   MAX_RETRIES   = 50;

    /** Skalierungsbereich. */
    private static final float MIN_SCALE     = 0.60f;
    private static final float MAX_SCALE     = 1.30f;

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt eine Liste platzierter Kliffformationen entlang beider Ufer.
     *
     * @param count        gew&uuml;nschte Gesamtanzahl (wird abwechselnd auf beide Ufer verteilt)
     * @param channelWidth Breite des freien Wasserkanals zwischen den Ufern
     * @param bankDepth    Tiefe des Streubereichs auf jedem Ufer (vom Kanalrand aus)
     * @param areaLength   L&auml;nge des Kanals (z-Achse)
     * @param seed         Zufallssaat
     * @param types        erlaubte Formationstypen (mindestens einer)
     * @return Liste der platzierten Formationen, alle an der Wasserlinie (y = 0)
     */
    public static List<PlacedCliff> create(int count, float channelWidth, float bankDepth,
                                            float areaLength, long seed, FjordType... types) {
        if (types == null || types.length == 0) {
            throw new IllegalArgumentException("Mindestens ein FjordType erforderlich");
        }

        Random rnd = new Random(seed);
        float halfChannel = channelWidth / 2f;
        float zMin = -areaLength / 2f + BORDER_MARGIN;
        float zMax =  areaLength / 2f - BORDER_MARGIN;
        float zRange = zMax - zMin;

        List<PlacedCliff> cliffList = new ArrayList<PlacedCliff>();
        // Getrennte Positionslisten je Ufer, damit der Mindestabstand nicht
        // f&auml;lschlich &uuml;ber den ganzen Kanal hinweg gepr&uuml;ft wird.
        List<float[]> leftPositions  = new ArrayList<float[]>();
        List<float[]> rightPositions = new ArrayList<float[]>();

        for (int i = 0; i < count; i++) {
            boolean leftBank = (i % 2 == 0);
            List<float[]> positions = leftBank ? leftPositions : rightPositions;
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_RETRIES && !placed; attempt++) {
                float bankOffset = rnd.nextFloat() * bankDepth;
                float x = leftBank ? -(halfChannel + bankOffset) : (halfChannel + bankOffset);
                float z = zMin + rnd.nextFloat() * zRange;

                if (tooClose(x, z, positions)) continue;

                FjordType type = types[rnd.nextInt(types.length)];
                float scale = MIN_SCALE + rnd.nextFloat() * (MAX_SCALE - MIN_SCALE);
                // Rotation bewusst nicht ganz frei: Kliffe sollen ihre Schauseite grob
                // zum Kanal richten, nicht zuf&auml;llig ins Landesinnere blicken.
                float faceAngle = leftBank ? (float)(-Math.PI / 2.0) : (float)(Math.PI / 2.0);
                float rotY = faceAngle + (rnd.nextFloat() - 0.5f) * (float)(Math.PI / 3.0);

                long cliffSeed = seed ^ ((long) i * 0xC2B2_AE3DL + 0x27D4_EB2FL);
                CliffMesh mesh = CliffMesh.build(type, cliffSeed);

                Vec3 pos = new Vec3(x, 0f, z);
                PlacedCliff cliff = new PlacedCliff(pos, scale, rotY, type, mesh);

                cliffList.add(cliff);
                positions.add(new float[]{ x, z });
                placed = true;
            }
        }

        return cliffList;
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
