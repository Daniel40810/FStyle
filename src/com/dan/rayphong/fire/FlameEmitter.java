package com.dan.rayphong.fire;

import com.dan.rayphong.particles.Particle;
import com.dan.rayphong.particles.ParticleEmitter;

import java.util.Random;

/**
 * <b>FlameEmitter</b> — emittiert aufwärts steigende Flammenpartikel.
 *
 * <h3>Partikel-Eigenschaften</h3>
 * <ul>
 *   <li><b>Start-Farbe</b>: helles Gelb-Weiß (0xFF_FF_EE_66, voll opak)</li>
 *   <li><b>End-Farbe</b>:   transparentes Dunkelrot (0x00_BB_22_00)</li>
 *   <li><b>Bewegung</b>:    aufwärts 0.9–2.3 m/s + leichter Outward-Drift + leichte Aufwärts-Konvektion</li>
 *   <li><b>Spawn-Bereich</b>: Kreisscheibe mit Radius {@code spread} um die Feuerposition</li>
 * </ul>
 *
 * <p>Paket-privat — wird nur von {@link FireSystem#create} instanziiert.</p>
 *
 * @author com.dan
 */
final class FlameEmitter extends ParticleEmitter {

    private static final float TWO_PI = (float)(Math.PI * 2.0);

    private final float fireX, fireY, fireZ;
    private final float spread;
    private final float maxLifetime;
    private final float maxSize;
    private final Random rng;

    FlameEmitter(float fireX, float fireY, float fireZ,
                 float spread, float maxLifetime, float maxSize,
                 float emissionRate, long seed) {
        super(emissionRate, seed);
        this.fireX       = fireX;
        this.fireY       = fireY;
        this.fireZ       = fireZ;
        this.spread      = spread;
        this.maxLifetime = maxLifetime;
        this.maxSize     = maxSize;
        this.rng         = new Random(seed ^ 0xF1A7L);
    }

    @Override
    public void initParticle(Particle p, float t) {
        // ---- Spawn in kreisförmiger Basis-Fläche (gleichmäßig verteilt) ------
        float theta = rng.nextFloat() * TWO_PI;
        float r     = (float) Math.sqrt(rng.nextFloat()) * spread;
        float ox    = (float) Math.cos(theta) * r;
        float oz    = (float) Math.sin(theta) * r;

        p.x = fireX + ox;
        p.y = fireY;
        p.z = fireZ + oz;

        // ---- Geschwindigkeit: hauptsächlich aufwärts, leichter Outward-Drift --
        float nx = (r > 0.001f) ? ox / r : 0f;
        float nz = (r > 0.001f) ? oz / r : 0f;

        p.vx = nx * 0.28f + (rng.nextFloat() - 0.5f) * 0.22f;
        p.vy = 0.90f + rng.nextFloat() * 1.40f;
        p.vz = nz * 0.28f + (rng.nextFloat() - 0.5f) * 0.22f;

        // Leichte Konvektion nach oben (heiße Luft steigt)
        p.ax = 0f;
        p.ay = 0.12f;
        p.az = 0f;

        // ---- Größe + Spin ---------------------------------------------------
        p.size      = maxSize * (0.45f + rng.nextFloat() * 0.55f);
        p.spinSpeed = (rng.nextFloat() - 0.5f) * 4.5f;
        p.spin      = rng.nextFloat() * TWO_PI;

        // ---- Lebenszeit -----------------------------------------------------
        p.maxLife = 0.30f + rng.nextFloat() * maxLifetime;
        p.life    = p.maxLife;

        // ---- Farb-Gradient: Gelb-Weiß → transparentes Dunkelrot --------------
        p.startArgb = 0xFF_FF_EE_66;  // voll opakes, helles Gelb (Geburt)
        p.endArgb   = 0x00_BB_22_00;  // transparentes Dunkelrot  (Tod)

        p.active = true;
    }
}
