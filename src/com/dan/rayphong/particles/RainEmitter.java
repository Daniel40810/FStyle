package com.dan.rayphong.particles;

/**
 * <b>RainEmitter</b> — schräg fallender Regen mit Windversatz.
 *
 * <p>Regentropfen sind sehr klein, fast unsichtbar einzeln, erzeugen aber in
 * Masse den typischen Regen-Schleier. Sie fallen schnell (3–6 m/s) und werden
 * vom Wind leicht schräg getrieben. Farbe: weiß-blau, halbdurchsichtig.</p>
 *
 * @author com.dan
 */
public final class RainEmitter extends ParticleEmitter {

    private final float centerX, centerZ;
    private final float spawnRadius;
    private final float spawnY;
    private final float windX, windZ;

    /**
     * @param centerX      Mittelpunkt X
     * @param centerZ      Mittelpunkt Z
     * @param spawnRadius  Horizontaler Spawn-Radius (etwas größer als Szene)
     * @param spawnHeight  Höhe, aus der Regen fällt
     * @param windDirDeg   Windrichtung (Meteorologisch)
     * @param windStrength Wind-Stärke (0–1)
     * @param emissionRate Tropfen/Sekunde (z.B. 200–600 für dichten Regen)
     * @param seed         RNG-Seed
     */
    public RainEmitter(float centerX, float centerZ,
                       float spawnRadius, float spawnHeight,
                       float windDirDeg, float windStrength,
                       float emissionRate, long seed) {
        super(emissionRate, seed);
        this.centerX     = centerX;
        this.centerZ     = centerZ;
        this.spawnRadius = spawnRadius;
        this.spawnY      = spawnHeight;

        float rad = (float) Math.toRadians(windDirDeg + 180.0);
        // Regen: Wind treibt stärker als Schnee
        this.windX = (float) Math.sin(rad) * windStrength * 0.9f;
        this.windZ = (float) Math.cos(rad) * windStrength * 0.9f;
    }

    @Override
    public void initParticle(Particle p, float t) {
        // Spawn auf Scheibe, leicht luvseitig versetzt damit Wind-Abdrift szeneintern bleibt
        double angle = rng.nextDouble() * 2 * Math.PI;
        float  r     = (float)(rng.nextDouble() * spawnRadius);
        p.x = centerX + (float)(Math.cos(angle) * r);
        p.y = spawnY + rng.nextFloat() * 2f;  // leichte Höhenvariation
        p.z = centerZ + (float)(Math.sin(angle) * r);

        // Schneller Fall, Wind-getriebene Horizontalkomponente
        float fallSpeed = 3.0f + rng.nextFloat() * 3.0f;
        p.vx = windX + (rng.nextFloat() - 0.5f) * 0.2f;
        p.vy = -fallSpeed;
        p.vz = windZ + (rng.nextFloat() - 0.5f) * 0.2f;

        // Starke Gravitation → sehr schneller Fall
        p.ax = windX * 0.05f;
        p.ay = -9.8f;
        p.az = windZ * 0.05f;

        // Sehr kleine, fast punktförmige Tropfen
        p.size      = 0.025f + rng.nextFloat() * 0.025f;
        p.spin      = 0f;
        p.spinSpeed = 0f;

        // Lebenszeit: kurz (Tropfen verschwinden auf Bodenhöhe)
        p.maxLife = (spawnY + 2f) / (fallSpeed + 4f);
        p.life    = p.maxLife;

        // Weiß-blau, stark semi-transparent (Masse macht den Effekt)
        int alpha = 80 + rng.nextInt(60);
        p.startArgb = (alpha  << 24) | 0x00_C8_D8_FF;
        p.endArgb   = (0x08   << 24) | 0x00_A0_C0_FF;
    }

    // Regen fällt geradlinig → Standard-Euler genügt
}
