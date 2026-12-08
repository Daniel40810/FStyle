package com.dan.rayphong.forest;

import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>ForestFactory</b> — platziert eine Sammlung von {@link PlacedTree}-Objekten
 * in einer quadratischen Waldfläche.
 *
 * <h3>Platzierungs-Strategie</h3>
 * <p>Statt eines echten Poisson-Disk-Samplings (aufwändig) wird hier ein einfaches
 * Wiederholungs-Verfahren (Rejection Sampling) genutzt: Zufallspositionen werden so
 * lange gezogen, bis der Mindestabstand zu allen bereits platzierten Bäumen eingehalten
 * ist oder das Versuchs-Kontingent aufgebraucht ist. Für Waldgrößen bis ~200 Bäume
 * auf normalen Flächen ist das schnell und liefert optisch ansprechende Verteilungen.</p>
 *
 * <h3>Randstreifen</h3>
 * <p>Bäume werden nur innerhalb eines um {@link #BORDER_MARGIN} eingerückten
 * Innenbereichs gesetzt, damit am Rand keine halb herausragenden Stämme entstehen.</p>
 *
 * @author com.dan
 */
public final class ForestFactory {

    /** Mindestabstand zwischen zwei Baumwurzeln (Welteinheiten). */
    public static final float MIN_DISTANCE = 1.8f;

    /** Randabstand zur Gebietsgrenze — Bäume landen nicht am äußersten Rand. */
    public static final float BORDER_MARGIN = 2.5f;

    /** Max. Versuche pro Baum beim Rejection Sampling. */
    private static final int MAX_RETRIES = 40;

    private ForestFactory() { }

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt einen Wald aus {@code count} Bäumen zufälliger Typen.
     *
     * @param count    Gewünschte Baumanzahl (tatsächliche Anzahl kann niedriger sein,
     *                 wenn die Fläche voll ist)
     * @param areaSize Seitenlänge des quadratischen Forstgebiets (Mittelpunkt = Ursprung)
     * @param seed     Zufallssaat — gleicher Seed → identischer Wald
     * @param types    Erlaubte Baumtypen (Gewichtung gleichmäßig)
     * @return         unveränderliche Liste platzierter Bäume
     */
    public static List<PlacedTree> create(int count, float areaSize, long seed,
                                          TreeType... types) {
        if (types == null || types.length == 0) {
            types = TreeType.values();
        }

        Random rnd   = new Random(seed);
        float  half  = areaSize * 0.5f - BORDER_MARGIN;
        half = Math.max(0.5f, half);

        List<Vec3>      positions = new ArrayList<Vec3>();
        List<PlacedTree> trees   = new ArrayList<PlacedTree>();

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
            if (pos == null) {
                continue; // Fläche zu voll — Baum überspringen
            }

            positions.add(pos);

            // Baumtyp gleichmäßig verteilt
            TreeType type = types[rnd.nextInt(types.length)];

            // Zufällige Skala (0.75 … 1.30) und Y-Rotation
            float scale   = 0.75f + rnd.nextFloat() * 0.55f;
            float rotY    = rnd.nextFloat() * (float) (Math.PI * 2.0);

            // Phasenversatz: jeder Baum schwingt in seinem eigenen Rhythmus
            float phase   = rnd.nextFloat() * (float) (Math.PI * 2.0);

            // Mesh einmalig erzeugen (Ruhepose), Seed eindeutig pro Baum
            long treeSeed = seed ^ ((long) i * 0x9E3779B97F4A7C15L);
            TreeMesh mesh = TreeMesh.build(type, treeSeed);

            trees.add(new PlacedTree(pos, scale, rotY, phase, type, mesh));
        }

        return trees;
    }

    /**
     * Wie {@link #create(int, float, long, TreeType...)} mit gleichmäßiger Mischung
     * aller vier Baumtypen.
     */
    public static List<PlacedTree> create(int count, float areaSize, long seed) {
        return create(count, areaSize, seed, TreeType.values());
    }

    /**
     * Erzeugt einen Wald ausschließlich aus Nadelbäumen (FIR + PINE).
     */
    public static List<PlacedTree> createConiferForest(int count, float areaSize, long seed) {
        return create(count, areaSize, seed, TreeType.FIR, TreeType.PINE);
    }

    /**
     * Erzeugt einen Wald ausschließlich aus Laubbäumen (OAK + BIRCH).
     */
    public static List<PlacedTree> createDeciduousForest(int count, float areaSize, long seed) {
        return create(count, areaSize, seed, TreeType.OAK, TreeType.BIRCH);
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
