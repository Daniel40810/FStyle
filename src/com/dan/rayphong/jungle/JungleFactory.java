package com.dan.rayphong.jungle;

import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>JungleFactory</b> — platziert eine Sammlung von {@link PlacedJungleTree}-
 * Objekten in einer quadratischen Dschungelfl&auml;che.
 *
 * <p>Rejection-Sampling wie {@link com.dan.rayphong.forest.ForestFactory},
 * nur mit deutlich kleinerem Mindestabstand — tropischer Unterwuchs steht
 * dichter als ein gem&auml;&szlig;igter Wald.</p>
 *
 * @author com.dan
 */
public final class JungleFactory {

    /** Mindestabstand zwischen zwei Pflanzen-Wurzeln (Welteinheiten). */
    public static final float MIN_DISTANCE = 1.3f;

    /** Randabstand zur Gebietsgrenze. */
    public static final float BORDER_MARGIN = 2.0f;

    /** Max. Versuche pro Pflanze beim Rejection Sampling. */
    private static final int MAX_RETRIES = 40;

    private JungleFactory() { }

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt einen Dschungel aus {@code count} Pflanzen zuf&auml;lliger Typen.
     *
     * @param count    Gew&uuml;nschte Anzahl (kann niedriger ausfallen, wenn die
     *                 Fl&auml;che voll ist)
     * @param areaSize Seitenl&auml;nge des quadratischen Gebiets (Mittelpunkt = Ursprung)
     * @param seed     Zufallssaat — gleicher Seed → identischer Dschungel
     * @param types    Erlaubte Vegetationstypen (gleichm&auml;&szlig;ige Gewichtung)
     * @return         unver&auml;nderliche Liste platzierter Pflanzen
     */
    public static List<PlacedJungleTree> create(int count, float areaSize, long seed,
                                                 JungleTreeType... types) {
        if (types == null || types.length == 0) {
            types = JungleTreeType.values();
        }

        Random rnd  = new Random(seed);
        float  half = areaSize * 0.5f - BORDER_MARGIN;
        half = Math.max(0.5f, half);

        List<Vec3> positions             = new ArrayList<Vec3>();
        List<PlacedJungleTree> jungleList = new ArrayList<PlacedJungleTree>();

        for (int i = 0; i < count; i++) {
            Vec3 pos = null;
            for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
                float x = (rnd.nextFloat() * 2f - 1f) * half;
                float z = (rnd.nextFloat() * 2f - 1f) * half;
                Vec3 candidate = new Vec3(x, 0, z);
                if (isFarEnough(candidate, positions)) {
                    pos = candidate;
                    break;
                }
            }
            if (pos == null) continue;

            positions.add(pos);

            JungleTreeType type = types[rnd.nextInt(types.length)];
            float scale = 0.75f + rnd.nextFloat() * 0.55f;
            float rotY  = rnd.nextFloat() * (float) (Math.PI * 2.0);
            float phase = rnd.nextFloat() * (float) (Math.PI * 2.0);

            long treeSeed = seed ^ ((long) i * 0x9E3779B97F4A7C15L);
            JungleTreeMesh mesh = JungleTreeMesh.build(type, treeSeed);

            jungleList.add(new PlacedJungleTree(pos, scale, rotY, phase, type, mesh));
        }

        return jungleList;
    }

    /**
     * Wie {@link #create(int, float, long, JungleTreeType...)} mit gleichm&auml;&szlig;iger
     * Mischung aller sechs Vegetationstypen.
     */
    public static List<PlacedJungleTree> create(int count, float areaSize, long seed) {
        return create(count, areaSize, seed, JungleTreeType.values());
    }

    // ---------------------------------------------------------------- Intern

    private static boolean isFarEnough(Vec3 candidate, List<Vec3> existing) {
        float minDistSq = MIN_DISTANCE * MIN_DISTANCE;
        for (Vec3 p : existing) {
            float dx = candidate.x - p.x;
            float dz = candidate.z - p.z;
            if (dx * dx + dz * dz < minDistSq) {
                return false;
            }
        }
        return true;
    }
}
