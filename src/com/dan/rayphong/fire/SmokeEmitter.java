package com.dan.rayphong.fire;

import com.dan.rayphong.particles.Particle;
import com.dan.rayphong.particles.ParticleEmitter;

import java.util.Random;

/**
 * <b>SmokeEmitter</b> — emittiert langsam aufsteigende Rauchschwaden.
 *
 * <h3>Partikel-Eigenschaften</h3>
 * <ul>
 *   <li><b>Spawn-Position</b>: oberhalb der Flammenspitze (fireY + flameHeight × 0.80)</li>
 *   <li><b>Start-Farbe</b>:    halb-transparentes Dunkelgrau (0x90_44_44_44)</li>
 *   <li><b>End-Farbe</b>:      transparentes Hellgrau (0x00_A8_A8_A8)</li>
 *   <li><b>Bewegung</b>:       langsam aufwärts (0.3–0.9 m/s) mit leichtem Wind-Drift</li>
 *   <li><b>Partikelgröße</b>:  groß (0.5–1.8 m), wächst nicht</li>
 * </ul>
 *
 * <p>Paket-privat — wird nur von {@link FireSystem#create} instanziiert.</p>
 *
 * @author com.dan
 */
final class SmokeEmitter extends ParticleEmitter {

    private static final float TWO_PI = (float)(Math.PI * 2.0);

    private final float spawnX, spawnY, spawnZ;
    private final float spread;
    private final float maxSize;
    private final Random rng;

    /**
     * @param spawnX      Welt-X der Spawn-Position (Mitte des Feuers)
     * @param spawnY      Welt-Y der Spawn-Position (Flammenspitze + Offset)
     * @param spawnZ      Welt-Z der Spawn-Position
     * @param spread      Horizontaler Spawn-Radius
     * @param maxSize     Maximale Partikelgröße (m)
     * @param emissionRate Rauch-Puffs pro Sekunde
     * @param seed        Zufallssaat
     */
    SmokeEmitter(float spawnX, float spawnY, float spawnZ,
                 float spread, float maxSize,
                 float emissionRate, long seed) {
        super(emissionRate, seed);
        this.spawnX   = spawnX;
        this.spawnY   = spawnY;
        this.spawnZ   = spawnZ;
        this.spread   = spread;
        this.maxSize  = maxSize;
        this.rng      = new Random(seed ^ 0xB2C3L);
    }

    @Override
    public void initParticle(Particle p, float t) {
        // ---- Spawn leicht versetzt um die Flammenspitze ----------------------
        float theta = rng.nextFloat() * TWO_PI;
        float r     = rng.nextFloat() * spread;

        p.x = spawnX + (float) Math.cos(theta) * r;
        p.y = spawnY + rng.nextFloat() * 0.5f;
        p.z = spawnZ + (float) Math.sin(theta) * r;

        // ---- Langsam aufwärts, leichter Horizontaldrift ----------------------
        p.vx = (rng.nextFloat() - 0.5f) * 0.30f;
        p.vy = 0.30f + rng.nextFloat() * 0.60f;
        p.vz = (rng.nextFloat() - 0.5f) * 0.30f;

        // Kein Beschleunigungsvektor — Schwerkraft ignorieren für Rauch
        p.ax = 0f;
        p.ay = 0f;
        p.az = 0f;

        // ---- Größe + Spin ---------------------------------------------------
        p.size      = maxSize * (0.40f + rng.nextFloat() * 0.60f);
        p.spinSpeed = (rng.nextFloat() - 0.5f) * 0.80f;
        p.spin      = rng.nextFloat() * TWO_PI;

        // ---- Lebenszeit: länger als Flammen ----------------------------------
        p.maxLife = 2.0f + rng.nextFloat() * 3.0f;
        p.life    = p.maxLife;

        // ---- Farb-Gradient: Dunkelgrau (semi-opak) → Hellgrau (transparent) -
        p.startArgb = 0x90_44_44_44;  // 56% Alpha, Dunkelgrau
        p.endArgb   = 0x00_A8_A8_A8;  // Transparent, Hellgrau

        p.active = true;
    }
}
