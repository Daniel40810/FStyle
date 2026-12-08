package com.dan.rayphong.particles;

/**
 * <b>LeafFallEmitter</b> — herbstliches Blättertreiben mit Wind-Drift.
 *
 * <p>Erzeugt Blätter in einem zylindrischen Volumen über den Baumkronen.
 * Jedes Blatt fällt langsam, torkelt seitlich und wird vom Wind mitgerissen.
 * Die Farben wechseln von frischem Grün über Gelb und Orange bis Rot —
 * sämtliche Herbsttöne, mit zunehmendem Alpha beim Fallen (Einblenden) und
 * abnehmendem Alpha kurz vor dem Tod (Ausblenden).</p>
 *
 * <h3>Physik-Modell</h3>
 * <ul>
 *   <li>Gravitation: −0.8 m/s² (langsamer Blattfall, Luftwiderstand implizit)</li>
 *   <li>Windversatz: konstante horizontale Beschleunigung aus {@code windDirX/Z}</li>
 *   <li>Torkeln: sinus-basierte Horizontalbewegung in {@link #updateParticle}</li>
 * </ul>
 *
 * @author com.dan
 */
public final class LeafFallEmitter extends ParticleEmitter {

    // ---- Herbst-Farb-Palette (ARGB) ----------------------------------------
    private static final int[] COLORS = {
        0xFF_2E_7D_32,  // tiefes Grün
        0xFF_66_BB_6A,  // helles Grün
        0xFF_F9_A8_25,  // Goldgelb
        0xFF_FF_8F_00,  // Orange
        0xFF_E6_4A_19,  // Rostrot
        0xFF_BF_36_0C,  // Dunkelrot
        0xFF_FF_CC_02,  // Zitronengelb
    };

    // ---- Spawn-Volumen -------------------------------------------------------
    private final float centerX, centerZ;
    private final float spawnRadius;   // XZ-Radius um das Waldzentrum
    private final float spawnYMin;     // Untere Kronenhöhe
    private final float spawnYMax;     // Obere Kronenhöhe

    // ---- Wind ---------------------------------------------------------------
    private final float windX, windZ;  // Windrichtungs-Einheitsvektor * Stärke

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param centerX       Mittelpunkt des Waldes (X)
     * @param centerZ       Mittelpunkt des Waldes (Z)
     * @param spawnRadius   Radius, in dem Blätter spawnen (entspricht grob Waldgröße)
     * @param crownHeight   Typische Kronenhöhe (Blätter spawnen ±40 % darum)
     * @param windDirDeg    Windrichtung in Grad (Meteorologisch: 0=Nord, 90=Ost …)
     * @param windStrength  Wind-Stärke (0=still, 1=stark)
     * @param emissionRate  Blätter pro Sekunde
     * @param seed          RNG-Seed
     */
    public LeafFallEmitter(float centerX, float centerZ,
                           float spawnRadius, float crownHeight,
                           float windDirDeg, float windStrength,
                           float emissionRate, long seed) {
        super(emissionRate, seed);
        this.centerX     = centerX;
        this.centerZ     = centerZ;
        this.spawnRadius = spawnRadius;
        this.spawnYMin   = crownHeight * 0.60f;
        this.spawnYMax   = crownHeight * 1.40f;

        // Wind-Vektor aus Meteorologie-Grad (woher der Wind kommt) → Bewegungsrichtung
        float rad = (float) Math.toRadians(windDirDeg + 180.0);
        this.windX = (float) Math.sin(rad) * windStrength * 0.25f;
        this.windZ = (float) Math.cos(rad) * windStrength * 0.25f;
    }

    // ---------------------------------------------------------------- API

    @Override
    public void initParticle(Particle p, float t) {
        // Spawn-Position: Scheibe über dem Wald
        double angle = rng.nextDouble() * 2 * Math.PI;
        float  r     = (float)(rng.nextDouble() * spawnRadius);
        p.x = centerX + (float)(Math.cos(angle) * r);
        p.y = spawnYMin + rng.nextFloat() * (spawnYMax - spawnYMin);
        p.z = centerZ + (float)(Math.sin(angle) * r);

        // Anfangsgeschwindigkeit: leicht zufällig, hauptsächlich Wind
        p.vx = windX * (0.5f + rng.nextFloat() * 1.0f);
        p.vy = -0.15f - rng.nextFloat() * 0.25f;  // leichter Abwärtsdrall
        p.vz = windZ * (0.5f + rng.nextFloat() * 1.0f);

        // Beschleunigung: Gravitation + Wind
        p.ax = windX * 0.4f;
        p.ay = -0.8f;   // schwacher Fall (Luftwiderstand implizit)
        p.az = windZ * 0.4f;

        // Größe und Rotation
        p.size      = 0.08f + rng.nextFloat() * 0.12f;
        p.spin      = rng.nextFloat() * 6.28f;
        p.spinSpeed = (rng.nextFloat() - 0.5f) * 4f;

        // Lebenszeit: 4–9 Sekunden
        p.maxLife = 4f + rng.nextFloat() * 5f;
        p.life    = p.maxLife;

        // Farbe: zufälliger Herbstton, startet halb-transparent, verblasst am Ende
        int baseColor = COLORS[rng.nextInt(COLORS.length)];
        p.startArgb = (0xCC << 24) | (baseColor & 0x00FFFFFF);  // α=204
        // Endfarbe: etwas dunkler, fast transparent (Blatt landet)
        int eR = Math.max(0, ((baseColor >> 16) & 0xFF) - 40);
        int eG = Math.max(0, ((baseColor >>  8) & 0xFF) - 30);
        int eB = Math.max(0, ( baseColor        & 0xFF) - 20);
        p.endArgb = (0x20 << 24) | (eR << 16) | (eG << 8) | eB;  // α=32
    }

    @Override
    public void updateParticle(Particle p, float dt, float t) {
        // Torkeln: periodische XZ-Bewegung (Blatt dreht sich im Fallen)
        float torkel = (float) Math.sin(t * 1.8f + p.spin) * 0.12f;
        p.vx += torkel * dt;
        p.vz += (float) Math.cos(t * 1.4f + p.spin * 0.7f) * 0.10f * dt;

        // Basis-Euler-Integration
        super.updateParticle(p, dt, t);
    }
}
