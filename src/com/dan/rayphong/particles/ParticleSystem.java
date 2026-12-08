package com.dan.rayphong.particles;

/**
 * <b>ParticleSystem</b> — Pool-Manager für {@link Particle}-Objekte.
 *
 * <p>Hält einen festen Array von {@link Particle}-Instanzen vor und reaktiviert
 * inaktive Partikel, anstatt neue Objekte zu erzeugen. Dadurch entstehen keine
 * GC-Pausen im Render-Loop.</p>
 *
 * <h3>Update-Modell</h3>
 * <ol>
 *   <li>Alle aktiven Partikel werden um {@code dt} Sekunden physikalisch
 *       weitergeführt ({@code emitter.updateParticle}).</li>
 *   <li>Partikel, deren {@link Particle#life} ≤ 0 geworden ist, werden deaktiviert.</li>
 *   <li>Basierend auf {@link ParticleEmitter#getEmissionRate()} werden so viele
 *       inaktive Pool-Plätze neu initialisiert, wie laut Emissions-Akku fällig sind.</li>
 * </ol>
 *
 * <h3>Thread-Sicherheit</h3>
 * <p>{@link #update} darf nur auf dem EDT (oder einem dedizierten Simulations-Thread)
 * aufgerufen werden. Der Render-Thread greift lesend auf {@link #pool()} zu — da die
 * Partikel-Positionen {@code float}-Felder sind, kann es im schlimmsten Fall zu einem
 * torn-read kommen, was bei Partikeleffekten visuell nicht relevant ist. Für höhere
 * Korrektheit sollte der Aufrufer eine Snapshot-Kopie anlegen.</p>
 *
 * @author com.dan
 */
public final class ParticleSystem {

    // ---------------------------------------------------------------- Pool

    private final Particle[]      pool;
    private final ParticleEmitter emitter;

    /** Akkumulierter Überschuss-Spawn-Anteil aus dem letzten Frame. */
    private float spawnAccumulator;

    /** Simulations-Zeit (Sekunden), für Emitter-interne Logik. */
    private float time;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param emitter   Emitter, der Partikel initialisiert und aktualisiert
     * @param poolSize  Maximale Anzahl gleichzeitig aktiver Partikel;
     *                  wird nie überschritten (Emissions-Überlauf wird verworfen).
     */
    public ParticleSystem(ParticleEmitter emitter, int poolSize) {
        if (poolSize < 1) throw new IllegalArgumentException("poolSize must be >= 1");
        this.emitter = emitter;
        this.pool    = new Particle[poolSize];
        for (int i = 0; i < poolSize; i++) {
            pool[i] = new Particle();
        }
    }

    // ---------------------------------------------------------------- Update

    /**
     * Führt einen Simulations-Schritt durch.
     *
     * @param dt Zeitschritt in Sekunden (typisch 0.016 bei 60 fps)
     * @param t  Aktuelle Simulations-Zeit in Sekunden
     */
    public void update(float dt, float t) {
        this.time = t;
        if (dt <= 0f) return;

        // 1. Aktive Partikel aktualisieren & ggf. deaktivieren
        for (Particle p : pool) {
            if (!p.active) continue;
            p.life -= dt;
            if (p.life <= 0f) {
                p.active = false;
            } else {
                emitter.updateParticle(p, dt, t);
            }
        }

        // 2. Neue Partikel spawnen
        spawnAccumulator += emitter.getEmissionRate() * dt;
        int toSpawn = (int) spawnAccumulator;
        spawnAccumulator -= toSpawn;

        if (toSpawn > 0) {
            int spawned = 0;
            for (int i = 0; i < pool.length && spawned < toSpawn; i++) {
                if (!pool[i].active) {
                    emitter.initParticle(pool[i], t);
                    pool[i].active = true;
                    spawned++;
                }
            }
            // Nicht gespawnte werden verworfen (Pool voll)
        }
    }

    // ---------------------------------------------------------------- Zustand

    /**
     * Gibt den internen Pool zurück (nur lesen!).
     * Das Render-System iteriert über diesen Array und prüft {@link Particle#active}.
     *
     * @return Unveränderlicher Verweis auf den Pool-Array
     */
    public Particle[] pool() {
        return pool;
    }

    /** @return Anzahl aktiver Partikel. */
    public int activeCount() {
        int n = 0;
        for (Particle p : pool) {
            if (p.active) n++;
        }
        return n;
    }

    /** @return Gesamt-Pool-Kapazität. */
    public int capacity() {
        return pool.length;
    }

    /** @return Der diesem System zugeordnete Emitter. */
    public ParticleEmitter getEmitter() {
        return emitter;
    }

    /**
     * Deaktiviert alle Partikel sofort (Soft-Reset ohne neue Heap-Allokation).
     */
    public void clear() {
        for (Particle p : pool) {
            p.active = false;
        }
        spawnAccumulator = 0f;
    }
}
