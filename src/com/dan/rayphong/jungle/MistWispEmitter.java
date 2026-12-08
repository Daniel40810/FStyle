package com.dan.rayphong.jungle;

import com.dan.rayphong.particles.Particle;
import com.dan.rayphong.particles.ParticleEmitter;

/**
 * <b>MistWispEmitter</b> — bodennahe, treibende Nebelschwaden zwischen den
 * Stammf&uuml;&szlig;en.
 *
 * <p>Architektur bewusst analog zu {@link com.dan.rayphong.weather.CloudEmitter}
 * (gro&szlig;e, halbtransparente Billboards, sehr langsame Bewegung, lange
 * Lebenszeit) — nur mit dem Spawn-Volumen auf Bodenh&ouml;he statt am Himmel und
 * einem sanften vertikalen "Atmen" nahe der Erde statt Wolkendrift in der
 * H&ouml;he. Zusammen mit {@link com.dan.rayphong.weather.FogParams}/{@link
 * com.dan.rayphong.weather.FogRenderer} (dichter, bodennaher Dunst als
 * Post-Process) ergibt das den namensgebenden "Nebeldschungel"-Look: der
 * Dunst-Pass sorgt f&uuml;r die gleichm&auml;&szlig;ige Tiefenw&auml;sche, die
 * Nebelschwaden f&uuml;r sichtbare, sich bewegende Struktur zwischen den
 * St&auml;mmen.</p>
 *
 * @author com.dan
 */
public final class MistWispEmitter extends ParticleEmitter {

    // ---- Spawn-Volumen -------------------------------------------------------
    private final float centerX, centerZ;
    private final float spawnRadius;
    private final float heightMin;
    private final float heightMax;

    // ---- Wind-Drift ---------------------------------------------------------
    private final float windX, windZ;

    // ---- Visuelle Parameter ---------------------------------------------------
    private final int   baseArgb;
    private final float minSize;
    private final float maxSize;

    // ---- Lebenszeit -----------------------------------------------------------
    private final float lifeMin;
    private final float lifeMax;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param centerX      Szenen-Mittelpunkt X
     * @param centerZ      Szenen-Mittelpunkt Z
     * @param spawnRadius  Horizontaler Spawn-Radius
     * @param heightMin    Untere Schwaden-H&ouml;he (m &uuml;ber Terrain, meist knapp &uuml;ber 0)
     * @param heightMax    Obere Schwaden-H&ouml;he (m)
     * @param windDirDeg   Windrichtung (meteorologisch)
     * @param windStrength Wind-St&auml;rke (0–1) — Nebel treibt deutlich langsamer als der
     *                     Baumwind aus {@link com.dan.rayphong.forest.WindField}
     * @param baseArgb     Basisfarbe ({@code 0xAARRGGBB})
     * @param minSize      Mindest-Billboard-Gr&ouml;&szlig;e
     * @param maxSize      H&ouml;chst-Billboard-Gr&ouml;&szlig;e
     * @param lifeMin      Minimale Lebenszeit (s)
     * @param lifeMax      Maximale Lebenszeit (s)
     * @param emissionRate Partikel/Sekunde
     * @param seed         RNG-Seed
     */
    public MistWispEmitter(float centerX, float centerZ,
                           float spawnRadius, float heightMin, float heightMax,
                           float windDirDeg, float windStrength,
                           int baseArgb, float minSize, float maxSize,
                           float lifeMin, float lifeMax,
                           float emissionRate, long seed) {
        super(emissionRate, seed);
        this.centerX     = centerX;
        this.centerZ     = centerZ;
        this.spawnRadius = spawnRadius;
        this.heightMin   = heightMin;
        this.heightMax   = heightMax;
        this.baseArgb    = baseArgb;
        this.minSize     = minSize;
        this.maxSize     = maxSize;
        this.lifeMin      = lifeMin;
        this.lifeMax      = lifeMax;

        float rad = (float) Math.toRadians(windDirDeg + 180.0);
        this.windX = (float) Math.sin(rad) * windStrength * 0.05f;
        this.windZ = (float) Math.cos(rad) * windStrength * 0.05f;
    }

    // ---------------------------------------------------------------- ParticleEmitter

    @Override
    public void initParticle(Particle p, float t) {
        double angle = rng.nextDouble() * 2.0 * Math.PI;
        float  r     = (float)(rng.nextDouble() * spawnRadius);
        p.x = centerX + (float)(Math.cos(angle) * r);
        p.y = heightMin + rng.nextFloat() * (heightMax - heightMin);
        p.z = centerZ + (float)(Math.sin(angle) * r);

        p.vx = windX + (rng.nextFloat() - 0.5f) * 0.015f;
        p.vy = (rng.nextFloat() - 0.5f) * 0.01f;
        p.vz = windZ + (rng.nextFloat() - 0.5f) * 0.015f;

        p.ax = 0f;
        p.ay = 0f;
        p.az = 0f;

        p.size      = minSize + rng.nextFloat() * (maxSize - minSize);
        p.spin      = rng.nextFloat() * 6.28f;
        p.spinSpeed = (rng.nextFloat() - 0.5f) * 0.02f;

        p.maxLife = lifeMin + rng.nextFloat() * (lifeMax - lifeMin);
        p.life    = p.maxLife;

        int bA = (baseArgb >> 24) & 0xFF;
        int bR = (baseArgb >> 16) & 0xFF;
        int bG = (baseArgb >>  8) & 0xFF;
        int bB =  baseArgb        & 0xFF;
        int d  = rng.nextInt(20) - 10;
        // Wie CloudEmitter: startet halbtransparent sichtbar, verblasst zum Lebensende hin.
        p.startArgb = ((bA - 30) << 24) | (clamp(bR + d) << 16) | (clamp(bG + d) << 8) | clamp(bB + d);
        p.endArgb   = (0x08 << 24) | (clamp(bR + d) << 16) | (clamp(bG + d) << 8) | clamp(bB + d);
    }

    @Override
    public void updateParticle(Particle p, float dt, float t) {
        // Sehr sanftes Wogen, wie am Boden treibender Dunst.
        p.vy = (float) Math.sin(t * 0.10f + p.spin) * 0.015f;
        super.updateParticle(p, dt, t);
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
