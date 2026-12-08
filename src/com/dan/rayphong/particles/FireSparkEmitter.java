package com.dan.rayphong.particles;

/**
 * <b>FireSparkEmitter</b> — aufsteigende Funken und Glut eines Lagerfeuers.
 *
 * <p>Funken starten nah an einer Feuer-Position und steigen nach oben, während
 * sie nach außen abweichen (Konvektionszug). Die Farbe verläuft von hellem
 * Gelb-Weiß über Orange und Rot zu dunklem Rot — wie echte Glut, die abkühlt.
 * Funken mit kurzer Lebenszeit (Spitzen) und längere Glutstücke sind gemischt.</p>
 *
 * <h3>Farb-Verlauf</h3>
 * <pre>
 *   start: 0xFF_FF_EE_80 (heißes Gelb-Weiß)
 *   end:   0x00_50_00_00 (dunkelrot, α=0 = Funke erlischt)
 * </pre>
 *
 * @author com.dan
 */
public final class FireSparkEmitter extends ParticleEmitter {

    private final float fireX, fireY, fireZ;
    private final float spread;    // Horizontaler Spawn-Radius

    /**
     * @param fireX        Feuerposition X
     * @param fireY        Feuerposition Y (Basis der Flamme)
     * @param fireZ        Feuerposition Z
     * @param spread       Horizontaler Spawn-Radius (typisch 0.2–0.5 m)
     * @param emissionRate Funken/Sekunde (z.B. 40–120)
     * @param seed         RNG-Seed
     */
    public FireSparkEmitter(float fireX, float fireY, float fireZ,
                            float spread,
                            float emissionRate, long seed) {
        super(emissionRate, seed);
        this.fireX  = fireX;
        this.fireY  = fireY;
        this.fireZ  = fireZ;
        this.spread = spread;
    }

    @Override
    public void initParticle(Particle p, float t) {
        // Spawn um die Feuerbasis
        double angle = rng.nextDouble() * 2 * Math.PI;
        float  r     = rng.nextFloat() * spread;
        p.x = fireX + (float)(Math.cos(angle) * r);
        p.y = fireY + rng.nextFloat() * 0.2f;   // leicht über Basis
        p.z = fireZ + (float)(Math.sin(angle) * r);

        // Hauptbewegung: nach oben + leichte Seitwärts-Divergenz
        float upSpeed  = 0.8f + rng.nextFloat() * 2.0f;
        float sideK    = rng.nextFloat() * 0.5f;
        p.vx = (float)(Math.cos(angle) * sideK);
        p.vy = upSpeed;
        p.vz = (float)(Math.sin(angle) * sideK);

        // Auftrieb: Funken bremsen und werden seitlich abgetrieben
        p.ax = (rng.nextFloat() - 0.5f) * 0.6f;  // leichte Turbulenz
        p.ay = -1.2f;   // Schwerkraft überwiegt nach oben-Schwung
        p.az = (rng.nextFloat() - 0.5f) * 0.6f;

        // Kleine Funken
        p.size      = 0.035f + rng.nextFloat() * 0.055f;
        p.spin      = rng.nextFloat() * 6.28f;
        p.spinSpeed = (rng.nextFloat() - 0.5f) * 8f;

        // Gemischte Lebenszeiten: kurze Funken (0.3–0.7 s) + lange Glutteile (1–2.5 s)
        if (rng.nextFloat() < 0.6f) {
            // Funke
            p.maxLife = 0.3f + rng.nextFloat() * 0.5f;
        } else {
            // Glutstück
            p.maxLife = 1.0f + rng.nextFloat() * 1.5f;
        }
        p.life = p.maxLife;

        // Farbe: heißes Gelb → Orange → Rot → dunkel/transparent
        // Start leicht zufällig zwischen Gelb-Weiß und Orange
        float t01 = rng.nextFloat();
        int sR = 255;
        int sG = (int)(160 + t01 * 95);   // 160–255
        int sB = (int)(t01 * 80);          // 0–80
        p.startArgb = (0xFF << 24) | (sR << 16) | (sG << 8) | sB;

        // Endfarbe: dunkles Rot, erlischt (α→0)
        p.endArgb = (0x00 << 24) | (0x60 << 16) | (0x00 << 8) | 0x00;
    }

    @Override
    public void updateParticle(Particle p, float dt, float t) {
        // Turbulente Strömung: schnelle, kleine zufällige Änderung
        // (kein rng hier → deterministisch per sin/cos aus Spin als Pseudo-Zufall)
        float turb = (float) Math.sin(t * 7.3f + p.spin) * 0.15f;
        p.ax += turb * dt;
        p.az += (float) Math.cos(t * 5.1f + p.spin * 1.3f) * 0.12f * dt;

        super.updateParticle(p, dt, t);
    }
}
