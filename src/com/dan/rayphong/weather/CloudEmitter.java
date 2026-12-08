package com.dan.rayphong.weather;

import com.dan.rayphong.particles.Particle;
import com.dan.rayphong.particles.ParticleEmitter;

/**
 * <b>CloudEmitter</b> — erzeugt volumetrisch wirkende Billboard-Wolken.
 *
 * <p>Jede Wolke ist ein großes, halbtransparentes weißes/graues Billboard
 * (size 2.5 – 5.0 Welteinheiten), das sehr langsam mit dem Wind treibt.
 * Die lange Lebenszeit (40 – 80 s) und niedrige Emissions-Rate sorgen dafür,
 * dass der Himmel dauerhaft bedeckt wirkt, ohne viele Partikel zu verbrauchen.</p>
 *
 * <h3>Parameter-Tipps</h3>
 * <ul>
 *   <li>CLOUDY:   rate=0.35, poolSize=25</li>
 *   <li>OVERCAST: rate=0.55, poolSize=40, dunklere Farben</li>
 *   <li>RAIN:     rate=0.60, poolSize=45, dunkelgrau</li>
 *   <li>THUNDER:  rate=0.70, poolSize=50, fast schwarz</li>
 * </ul>
 *
 * @author com.dan
 */
public final class CloudEmitter extends ParticleEmitter {

    // ---- Spawn-Volumen -------------------------------------------------------
    private final float centerX, centerZ;
    private final float spawnRadius;   // Horizontaler Radius der Spawn-Scheibe
    private final float heightMin;     // Untere Wolkengrenze (m über Terrain)
    private final float heightMax;     // Obere Wolkengrenze (m über Terrain)

    // ---- Wind-Drift ---------------------------------------------------------
    private final float windX, windZ;  // Wind-Bewegungsvektor (sehr gedämpft)

    // ---- Visuelle Parameter -------------------------------------------------
    private final int   baseArgb;      // Grundfarbe (Weiß bis Dunkelgrau je nach Typ)
    private final float minSize;       // Billboard-Mindestgröße
    private final float maxSize;       // Billboard-Höchstgröße

    // ---- Lebenszeit ---------------------------------------------------------
    private final float lifeMin;
    private final float lifeMax;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param centerX      Szenen-Mittelpunkt X
     * @param centerZ      Szenen-Mittelpunkt Z
     * @param spawnRadius  Horizontaler Spawn-Radius
     * @param heightMin    Untere Wolkenhöhe (m)
     * @param heightMax    Obere Wolkenhöhe (m)
     * @param windDirDeg   Windrichtung (Meteorologisch)
     * @param windStrength Wind-Stärke (0–1)
     * @param baseArgb     Basisfarbe ({@code 0xAARRGGBB}); α bestimmt maximale Deckkraft
     * @param minSize      Mindest-Billboard-Größe (Welteinheiten)
     * @param maxSize      Höchst-Billboard-Größe (Welteinheiten)
     * @param lifeMin      Minimale Lebenszeit (s)
     * @param lifeMax      Maximale Lebenszeit (s)
     * @param emissionRate Partikel/Sekunde
     * @param seed         RNG-Seed
     */
    public CloudEmitter(float centerX, float centerZ,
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
        this.lifeMin     = lifeMin;
        this.lifeMax     = lifeMax;

        // Wind: Wolken treiben sehr viel langsamer als Partikel-Niederschlag
        float rad = (float) Math.toRadians(windDirDeg + 180.0);
        this.windX = (float) Math.sin(rad) * windStrength * 0.08f;
        this.windZ = (float) Math.cos(rad) * windStrength * 0.08f;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erstellt einen {@code CloudEmitter} passend zum übergebenen {@link WeatherType}.
     *
     * @param type         Wettertyp (bestimmt Farbe und Dichte)
     * @param centerX      Szenen-Mittelpunkt X
     * @param centerZ      Szenen-Mittelpunkt Z
     * @param areaRadius   Grobe Szenenausdehnung (Spawn-Radius = areaRadius * 0.8)
     * @param windDirDeg   Windrichtung
     * @param windStrength Wind-Stärke
     * @param seed         RNG-Seed
     */
    public static CloudEmitter forType(WeatherType type,
                                       float centerX, float centerZ,
                                       float areaRadius,
                                       float windDirDeg, float windStrength,
                                       long seed) {
        // Farbgebung: je nach Wettertyp heller oder dunkler
        int baseArgb;
        float rate;
        float minS, maxS;
        switch (type) {
            case CLEAR:
                baseArgb = 0xBE_F0_F4_F8; // 75% opak, eisweiß
                rate = 0.25f; minS = 3.0f; maxS = 5.5f;
                break;
            case CLOUDY:
                baseArgb = 0xC8_E0_E4_E8; // 78%, hellgrau
                rate = 0.40f; minS = 2.8f; maxS = 5.0f;
                break;
            case OVERCAST:
                baseArgb = 0xD0_90_98_A2; // 82%, mittelgrau
                rate = 0.55f; minS = 2.5f; maxS = 4.5f;
                break;
            case RAIN:
                baseArgb = 0xD0_60_68_72; // 82%, dunkelgrau-blau
                rate = 0.65f; minS = 2.0f; maxS = 4.0f;
                break;
            case THUNDERSTORM:
                baseArgb = 0xD8_30_34_40; // 85%, fast schwarz
                rate = 0.75f; minS = 2.0f; maxS = 4.0f;
                break;
            default: // SNOW
                baseArgb = 0xC0_D8_DC_E2; // 75%, weißlich-grau
                rate = 0.45f; minS = 2.8f; maxS = 5.0f;
                break;
        }

        return new CloudEmitter(
                centerX, centerZ,
                areaRadius * 0.85f,
                14f, 24f,           // Wolkenhöhe 14–24 m
                windDirDeg, windStrength,
                baseArgb, minS, maxS,
                40f, 80f,           // Lebenszeit 40–80 s
                rate, seed);
    }

    // ---------------------------------------------------------------- ParticleEmitter

    @Override
    public void initParticle(Particle p, float t) {
        // Position: Scheibe in Wolkenhöhe
        double angle = rng.nextDouble() * 2.0 * Math.PI;
        float  r     = (float)(rng.nextDouble() * spawnRadius);
        p.x = centerX + (float)(Math.cos(angle) * r);
        p.y = heightMin + rng.nextFloat() * (heightMax - heightMin);
        p.z = centerZ + (float)(Math.sin(angle) * r);

        // Wind-Drift (keine Gravitation für Wolken)
        p.vx = windX + (rng.nextFloat() - 0.5f) * 0.03f;
        p.vy = (rng.nextFloat() - 0.5f) * 0.02f;  // leichtes vertikales Wogen
        p.vz = windZ + (rng.nextFloat() - 0.5f) * 0.03f;

        // Keine Beschleunigung — Wolken schwebend
        p.ax = 0f;
        p.ay = 0f;
        p.az = 0f;

        // Größe und Rotation
        p.size      = minSize + rng.nextFloat() * (maxSize - minSize);
        p.spin      = rng.nextFloat() * 6.28f;
        p.spinSpeed = (rng.nextFloat() - 0.5f) * 0.04f;  // sehr langsam

        // Lebenszeit
        p.maxLife = lifeMin + rng.nextFloat() * (lifeMax - lifeMin);
        p.life    = p.maxLife;

        // Farbe: leicht zufällige Aufhellung/Abdunkelung der Basisfarbe
        int bA = (baseArgb >> 24) & 0xFF;
        int bR = (baseArgb >> 16) & 0xFF;
        int bG = (baseArgb >>  8) & 0xFF;
        int bB =  baseArgb        & 0xFF;
        int d  = rng.nextInt(25) - 12;   // ±12 Variation
        p.startArgb = ((bA - 40) << 24) | (clamp(bR + d) << 16) | (clamp(bG + d) << 8) | clamp(bB + d);
        p.endArgb   = (0x10 << 24) | (clamp(bR + d) << 16) | (clamp(bG + d) << 8) | clamp(bB + d);
    }

    @Override
    public void updateParticle(Particle p, float dt, float t) {
        // Sehr sanftes vertikales Wogen (Wolke atmet)
        p.vy = (float) Math.sin(t * 0.12f + p.spin) * 0.04f;
        super.updateParticle(p, dt, t);
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
