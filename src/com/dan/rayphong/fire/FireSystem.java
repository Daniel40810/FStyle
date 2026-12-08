package com.dan.rayphong.fire;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.particles.FireSparkEmitter;
import com.dan.rayphong.particles.ParticleSystem;

import java.util.Random;

/**
 * <b>FireSystem</b> — Orchestrator aller Feuereffekte in der RayPhong-Szene.
 *
 * <p>Hält drei Partikel-Subsysteme und eine dynamische, flackernde Lichtquelle:</p>
 * <ul>
 *   <li><b>Flammen</b>   — {@link FlameEmitter} → aufwärts steigende Farbpartikel</li>
 *   <li><b>Funken</b>    — {@link FireSparkEmitter} → kurz lebende Glanzpartikel</li>
 *   <li><b>Rauch</b>     — {@link SmokeEmitter} → langsam aufsteigende graue Schwaden</li>
 *   <li><b>Feuerlicht</b>— flackernde {@link PointLight} die Terrain + Bäume anstrahlt</li>
 * </ul>
 *
 * <h3>Thread-Sicherheit</h3>
 * <p>{@link #update(float, float)} wird auf dem EDT aufgerufen. Der Render-Thread
 * liest via {@link #getFireLight()}, {@link #getFlameSystem()} usw.
 * Für thread-sicheren Snapshot-Zugriff werden alle Getter im EDT-Kontext
 * (in {@code markDirty()}) aufgerufen und in den Snapshot kopiert.</p>
 *
 * @author com.dan
 */
public final class FireSystem {

    // ---- Konfiguration -------------------------------------------------------
    private final FireType type;
    private final Vec3     position;    // Weltposition der Feuerbasis

    // ---- Partikel-Subsysteme -------------------------------------------------
    private final ParticleSystem flameSystem;
    private final ParticleSystem sparkSystem;
    private final ParticleSystem smokeSystem;

    // ---- Feuerlicht ----------------------------------------------------------
    private PointLight currentLight;
    private float      lightPhase = 0f;
    private final Random lightRng;

    // ---------------------------------------------------------------- Konstruktor (privat)

    private FireSystem(FireType type, Vec3 position,
                       ParticleSystem flameSystem,
                       ParticleSystem sparkSystem,
                       ParticleSystem smokeSystem,
                       long seed) {
        this.type        = type;
        this.position    = position;
        this.flameSystem = flameSystem;
        this.sparkSystem = sparkSystem;
        this.smokeSystem = smokeSystem;
        this.lightRng    = new Random(seed ^ 0xF1C3_BEEFL);

        // Initiallicht vor dem ersten update()-Aufruf
        this.currentLight = new PointLight(
                new Vec3(position.x, position.y + type.flameHeight * 0.55f, position.z),
                type.lightColor,
                type.baseLightIntensity);
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erstellt ein vollständiges {@link FireSystem} für den gegebenen Typ.
     *
     * @param type Feuertyp
     * @param x    Weltkoordinate X der Feuerbasis
     * @param y    Weltkoordinate Y der Feuerbasis
     * @param z    Weltkoordinate Z der Feuerbasis
     * @param seed Zufallssaat
     * @return Initialisiertes und vorgewärmtes FireSystem
     */
    public static FireSystem create(FireType type, float x, float y, float z, long seed) {
        Vec3 pos = new Vec3(x, y, z);

        // ---- Flammen --------------------------------------------------------
        float maxLifetime = type.flameHeight / 1.5f;           // CAMPFIRE ~1.0 s
        float maxSize     = type.flameSpread * 1.8f + 0.12f;   // min 0.12 m
        FlameEmitter fe = new FlameEmitter(x, y, z,
                type.flameSpread, maxLifetime, maxSize,
                type.flameRate, seed ^ 0x1111L);
        int flamePool = (int)(type.flameRate * maxLifetime * 1.3f) + 15;
        ParticleSystem flameSys = new ParticleSystem(fe, Math.min(flamePool, 500));
        prewarm(flameSys, maxLifetime * 1.2f);

        // ---- Funken ---------------------------------------------------------
        ParticleSystem sparkSys = null;
        if (type.sparkRate > 0f) {
            FireSparkEmitter se = new FireSparkEmitter(
                    x, y, z, type.flameSpread * 1.3f, type.sparkRate, seed ^ 0x2222L);
            int sparkPool = (int)(type.sparkRate * 1.8f) + 10;
            sparkSys = new ParticleSystem(se, Math.min(sparkPool, 300));
            prewarm(sparkSys, 0.6f);
        }

        // ---- Rauch ----------------------------------------------------------
        ParticleSystem smokeSys = null;
        if (type.smokeRate > 0f) {
            float smokeSpawnY   = y + type.flameHeight * 0.82f;
            float smokeSpread   = type.flameSpread * 1.4f;
            float smokeMaxSize  = type.flameSpread * 2.8f + 0.5f;
            SmokeEmitter sme = new SmokeEmitter(
                    x, smokeSpawnY, z, smokeSpread, smokeMaxSize,
                    type.smokeRate, seed ^ 0x3333L);
            int smokePool = (int)(type.smokeRate * 4.5f) + 10;
            smokeSys = new ParticleSystem(sme, Math.min(smokePool, 200));
            prewarm(smokeSys, 5.0f);
        }

        return new FireSystem(type, pos, flameSys, sparkSys, smokeSys, seed);
    }

    // ---------------------------------------------------------------- Update (EDT)

    /**
     * Aktualisiert alle Subsysteme und das flackernde Feuer-Licht.
     *
     * @param dt Delta-Zeit (Sekunden)
     * @param t  Simulations-Zeit (Sekunden)
     */
    public void update(float dt, float t) {
        if (flameSystem != null) flameSystem.update(dt, t);
        if (sparkSystem != null) sparkSystem.update(dt, t);
        if (smokeSystem != null) smokeSystem.update(dt, t);

        // ---- Flackerndes Feuerlicht ----------------------------------------
        lightPhase += dt;

        // Mehrere Sinus-Harmonische für organisches Flackern
        float f1 = (float) Math.sin(lightPhase *  9.1f) * 0.20f;
        float f2 = (float) Math.sin(lightPhase * 14.7f) * 0.10f;
        float f3 = (float) Math.sin(lightPhase * 23.1f) * 0.05f;
        float f4 = (float) Math.sin(lightPhase *  3.3f) * 0.08f; // langsame Welle
        float intensityMult = 1.0f + f1 + f2 + f3 + f4;
        intensityMult = Math.max(0.60f, intensityMult); // nie ganz dunkel

        // Leichte Positionsjitter
        float jX = (float) Math.sin(lightPhase *  7.3f) * type.flameSpread * 0.35f;
        float jZ = (float) Math.cos(lightPhase *  6.1f) * type.flameSpread * 0.35f;
        Vec3 lPos = new Vec3(
                position.x + jX,
                position.y + type.flameHeight * 0.55f,
                position.z + jZ);

        currentLight = new PointLight(lPos, type.lightColor,
                type.baseLightIntensity * intensityMult);
    }

    // ---------------------------------------------------------------- Getter

    /** Gibt das aktuell flackernde Feuer-Licht zurück. */
    public PointLight        getFireLight()    { return currentLight;  }

    /** @return Flammen-{@link ParticleSystem}. */
    public ParticleSystem    getFlameSystem()  { return flameSystem;   }

    /** @return Funken-{@link ParticleSystem} (kann {@code null} sein). */
    public ParticleSystem    getSparkSystem()  { return sparkSystem;   }

    /** @return Rauch-{@link ParticleSystem} (kann {@code null} sein). */
    public ParticleSystem    getSmokeSystem()  { return smokeSystem;   }

    /** @return Weltposition der Feuerbasis. */
    public Vec3              getPosition()     { return position;      }

    /** @return Feuertyp dieses Systems. */
    public FireType          getType()         { return type;          }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static void prewarm(ParticleSystem ps, float seconds) {
        final float dt    = 0.05f;
        final int   steps = (int)(seconds / dt);
        for (int i = 0; i < steps; i++) {
            ps.update(dt, i * dt);
        }
    }
}
