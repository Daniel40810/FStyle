package com.dan.rayphong.particles;

/**
 * <b>SnowEmitter</b> — sanft fallende Schneeflocken.
 *
 * <p>Schneeflocken spawnen hoch über dem Terrain und fallen langsam nach unten.
 * Ein leichtes Pendeln in der horizontalen Ebene imitiert den typischen
 * Schneeschwebeeffekt. Flocken sind klein, weiß bis hellblau und fast
 * transparent (Überlagerung gibt Dichte-Eindruck).</p>
 *
 * @author com.dan
 */
public final class SnowEmitter extends ParticleEmitter {

    private final float centerX, centerZ;
    private final float spawnRadius;
    private final float spawnY;       // Spawn-Höhe
    private final float windX, windZ; // Wind-Abdrift

    /**
     * @param centerX      Mittelpunkt X
     * @param centerZ      Mittelpunkt Z
     * @param spawnRadius  Horizontaler Spawn-Radius
     * @param spawnHeight  Höhe, aus der Schnee fällt
     * @param windDirDeg   Windrichtung (Meteorologisch)
     * @param windStrength Wind-Stärke
     * @param emissionRate Flocken/Sekunde (z.B. 80–200)
     * @param seed         RNG-Seed
     */
    public SnowEmitter(float centerX, float centerZ,
                       float spawnRadius, float spawnHeight,
                       float windDirDeg, float windStrength,
                       float emissionRate, long seed) {
        super(emissionRate, seed);
        this.centerX     = centerX;
        this.centerZ     = centerZ;
        this.spawnRadius = spawnRadius;
        this.spawnY      = spawnHeight;

        float rad = (float) Math.toRadians(windDirDeg + 180.0);
        this.windX = (float) Math.sin(rad) * windStrength * 0.15f;
        this.windZ = (float) Math.cos(rad) * windStrength * 0.15f;
    }

    @Override
    public void initParticle(Particle p, float t) {
        // Spawn: zufällig auf einer Scheibe
        double angle = rng.nextDouble() * 2 * Math.PI;
        float  r     = (float)(rng.nextDouble() * spawnRadius);
        p.x = centerX + (float)(Math.cos(angle) * r);
        p.y = spawnY;
        p.z = centerZ + (float)(Math.sin(angle) * r);

        // Sehr langsamer Fall, leichte seitliche Drift
        p.vx = windX + (rng.nextFloat() - 0.5f) * 0.1f;
        p.vy = -0.6f - rng.nextFloat() * 0.4f;
        p.vz = windZ + (rng.nextFloat() - 0.5f) * 0.1f;

        // Beschleunigung: minimale Gravitation (kleine Flocken fallen langsam)
        p.ax = windX * 0.1f;
        p.ay = -0.3f;
        p.az = windZ * 0.1f;

        // Kleinere Flocken
        p.size      = 0.04f + rng.nextFloat() * 0.06f;
        p.spin      = rng.nextFloat() * 6.28f;
        p.spinSpeed = (rng.nextFloat() - 0.5f) * 1.5f;

        // Lebenszeit: je nach Fallhöhe
        p.maxLife = spawnY / (0.7f + rng.nextFloat() * 0.5f);
        p.life    = p.maxLife;

        // Farbe: weiß bis hellblau, mit sanftem Alpha
        int bright = 220 + rng.nextInt(36);  // 220–255
        int blue   = bright;
        int greenR = bright - rng.nextInt(15);
        int alpha  = 160 + rng.nextInt(60);  // halb-transparent
        p.startArgb = (alpha << 24) | (greenR << 16) | (greenR << 8) | blue;
        p.endArgb   = (0x10 << 24) | (bright << 16) | (bright << 8) | bright; // verblasst
    }

    @Override
    public void updateParticle(Particle p, float dt, float t) {
        // Sanftes Pendeln (Schneeflocken-Schwebeeffekt)
        float sway = (float) Math.sin(t * 0.9f + p.spin * 2f) * 0.08f;
        p.vx += sway * dt;
        p.vz += (float) Math.cos(t * 0.75f + p.spin) * 0.06f * dt;

        super.updateParticle(p, dt, t);
    }
}
