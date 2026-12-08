package com.dan.rayphong.weather;

import com.dan.rayphong.particles.ParticleSystem;
import com.dan.rayphong.particles.RainEmitter;
import com.dan.rayphong.particles.SnowEmitter;

import java.util.Random;

/**
 * <b>WeatherSystem</b> — Orchestrator aller Wettereffekte in der RayPhong-Szene.
 *
 * <p>Hält drei optionale Subsysteme:</p>
 * <ul>
 *   <li><b>Cloud-System</b>  — langsame Billboard-Wolken über der Szene</li>
 *   <li><b>Precip-System</b> — Regen oder Schnee (aus {@code com.dan.rayphong.particles})</li>
 *   <li><b>Blitz</b>         — aktuell aktiver {@link LightningBolt} + Countdown</li>
 * </ul>
 * <p>Außerdem liefert es {@link FogParams} für den {@link FogRenderer}-Pass.</p>
 *
 * <h3>Thread-Sicherheit</h3>
 * <p>{@link #update(float, float)} wird auf dem EDT aufgerufen. Der Render-Thread
 * greift lesend auf {@link #getCloudSystem()}, {@link #getPrecipSystem()} und
 * {@link #getLightning()} zu. Die float-Felder der Partikel können dabei getorn
 * werden — bei Partikeleffekten ist das visuell irrelevant.</p>
 *
 * @author com.dan
 */
public final class WeatherSystem {

    // ---- Subsysteme --------------------------------------------------------
    private final ParticleSystem cloudSystem;   // null, wenn kein Wolken-Typ
    private final ParticleSystem precipSystem;  // null, wenn kein Niederschlag

    // ---- Nebel -------------------------------------------------------------
    private final FogParams fog;

    // ---- Blitz -------------------------------------------------------------
    private LightningBolt  activeLightning;
    private float          lightningCountdown; // s bis zum nächsten Blitz
    private final boolean  lightningEnabled;
    private final Random   lightningRng;

    // ---- Typ ---------------------------------------------------------------
    private final WeatherType type;

    // ---------------------------------------------------------------- Konstruktor (privat)

    private WeatherSystem(WeatherType type,
                          ParticleSystem cloudSystem,
                          ParticleSystem precipSystem,
                          FogParams fog,
                          boolean lightningEnabled,
                          long seed) {
        this.type             = type;
        this.cloudSystem      = cloudSystem;
        this.precipSystem     = precipSystem;
        this.fog              = fog;
        this.lightningEnabled = lightningEnabled;
        this.lightningRng     = new Random(seed ^ 0xBEEF_DEADL);
        resetLightningCountdown();
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erstellt ein vollständiges {@code WeatherSystem} für den gegebenen Typ.
     *
     * @param type         Wettertyp
     * @param areaSize     Szenen-Ausdehnung (Seitenlänge der quadratischen Fläche)
     * @param windDirDeg   Windrichtung (Meteorologisch)
     * @param windStrength Wind-Stärke (0=still, 1=stark)
     * @param seed         Basiswert für alle RNG-Seeds
     */
    public static WeatherSystem create(WeatherType type,
                                       float areaSize,
                                       float windDirDeg,
                                       float windStrength,
                                       long seed) {
        final float cx = 0f, cz = 0f;  // Szenen-Mittelpunkt immer (0,0)
        final float r  = areaSize * 0.55f;

        // ---- Wolken --------------------------------------------------------
        ParticleSystem cloudPS = null;
        if (type.hasClouds) {
            CloudEmitter ce = CloudEmitter.forType(type, cx, cz, r, windDirDeg, windStrength, seed ^ 0x1111L);
            // Pool-Größe richtet sich nach Rate * maxLifetime (grob abgeschätzt)
            int poolSize = (int)(ce.getEmissionRate() * 80f) + 10;
            cloudPS = new ParticleSystem(ce, Math.min(poolSize, 80));
            // Vorwärmen: Pool sofort mit ~70% Wolken befüllen
            prewarm(cloudPS, 60f);
        }

        // ---- Niederschlag --------------------------------------------------
        ParticleSystem precipPS = null;
        if (type.hasPrecip) {
            if (type.isSnow) {
                float rate   = (type == WeatherType.BLIZZARD) ? 300f : 80f;
                float spawnH = (type == WeatherType.BLIZZARD) ? 22f  : 18f;
                SnowEmitter se = new SnowEmitter(cx, cz, r * 1.1f, spawnH,
                        windDirDeg, windStrength, rate, seed ^ 0x2222L);
                precipPS = new ParticleSystem(se, (int)(rate * 6));
                prewarm(precipPS, 10f);
            } else {
                float rate   = (type == WeatherType.THUNDERSTORM) ? 400f : 250f;
                RainEmitter re = new RainEmitter(cx, cz, r * 1.2f, 20f,
                        windDirDeg, windStrength, rate, seed ^ 0x3333L);
                precipPS = new ParticleSystem(re, (int)(rate * 4));
                prewarm(precipPS, 5f);
            }
        }

        // ---- Nebel ---------------------------------------------------------
        FogParams fog = FogParams.from(type);

        return new WeatherSystem(type, cloudPS, precipPS, fog, type.hasLightning, seed);
    }

    // ---------------------------------------------------------------- Update (EDT)

    /**
     * Aktualisiert alle Subsysteme. Muss auf dem EDT aufgerufen werden.
     *
     * @param dt Zeitschritt (Sekunden)
     * @param t  Simulations-Zeit (Sekunden)
     */
    public void update(float dt, float t) {
        if (cloudSystem  != null) cloudSystem.update(dt, t);
        if (precipSystem != null) precipSystem.update(dt, t);

        // Blitz-Logik
        if (lightningEnabled) {
            // Aktiven Blitz weiter-faden
            if (activeLightning != null) {
                activeLightning.update(dt);
                if (!activeLightning.active) {
                    activeLightning = null;
                }
            }

            // Countdown bis zum nächsten Blitz
            lightningCountdown -= dt;
            if (lightningCountdown <= 0f && activeLightning == null) {
                activeLightning = LightningBolt.generate(lightningRng, 10 + lightningRng.nextInt(6));
                resetLightningCountdown();
            }
        }
    }

    // ---------------------------------------------------------------- Getter

    /** @return Cloud-{@link ParticleSystem}, oder {@code null}. */
    public ParticleSystem getCloudSystem()  { return cloudSystem;  }

    /** @return Niederschlag-{@link ParticleSystem}, oder {@code null}. */
    public ParticleSystem getPrecipSystem() { return precipSystem; }

    /** @return Aktiv zuckender {@link LightningBolt}, oder {@code null}. */
    public LightningBolt  getLightning()    { return activeLightning; }

    /** @return Nebel-Parameter für den {@link FogRenderer}. */
    public FogParams       getFog()          { return fog;           }

    /** @return Der {@link WeatherType} dieses Systems. */
    public WeatherType     getType()         { return type;          }

    // ---------------------------------------------------------------- Hilfsmethoden

    /**
     * Simuliert {@code seconds} Sekunden voraus (auf dem EDT), um den Pool
     * beim ersten Render-Frame bereits befüllt zu haben.
     */
    private static void prewarm(ParticleSystem ps, float seconds) {
        final float dt    = 0.05f;
        final int   steps = (int)(seconds / dt);
        for (int i = 0; i < steps; i++) {
            ps.update(dt, i * dt);
        }
    }

    private void resetLightningCountdown() {
        // Nächster Blitz: 2–8 s nach dem letzten
        lightningCountdown = 2f + lightningRng.nextFloat() * 6f;
    }
}
