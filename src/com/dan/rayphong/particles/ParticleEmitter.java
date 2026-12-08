package com.dan.rayphong.particles;

import java.util.Random;

/**
 * <b>ParticleEmitter</b> — abstrakte Basisklasse für alle Partikel-Emitter.
 *
 * <p>Ein Emitter beschreibt, <em>wie</em> Partikel erzeugt und physikalisch
 * aktualisiert werden. Die konkrete Unterklasse bestimmt Form, Farbe,
 * Anfangsgeschwindigkeit und Beschleunigung eines frischen Partikels sowie
 * die pro-Frame-Physik (z.B. Gravitation, Windeinfluss).</p>
 *
 * <h3>Nutzung</h3>
 * <pre>
 *   ParticleEmitter emitter = new LeafFallEmitter(...);
 *   ParticleSystem  ps      = new ParticleSystem(emitter, 500);
 *   // Im Animations-Loop:
 *   ps.update(dt, t);
 *   // Im Render-Schritt:
 *   ParticlesRenderer.render(ps, cam, view, proj, img, zBuf);
 * </pre>
 *
 * @author com.dan
 * @see ParticleSystem
 */
public abstract class ParticleEmitter {

    // ---------------------------------------------------------------- Felder

    /**
     * Emissionsrate in Partikel pro Sekunde.
     * {@link ParticleSystem#update} verwendet diesen Wert, um zu entscheiden,
     * wie viele neue Partikel pro Frame gespawnt werden.
     */
    protected float emissionRate;

    /**
     * Zufallsgenerator, den Unterklassen in {@link #initParticle} verwenden.
     * Wird beim Konstruktor mit einem festen Seed initialisiert, sodass
     * identische Emitter deterministisch bleiben.
     */
    protected final Random rng;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param emissionRate Partikel/Sekunde (z.B. 30 = dreißig Partikel pro Sekunde)
     * @param seed         RNG-Seed für reproduzierbares Verhalten
     */
    protected ParticleEmitter(float emissionRate, long seed) {
        this.emissionRate = emissionRate;
        this.rng          = new Random(seed);
    }

    // ---------------------------------------------------------------- Abstrakte API

    /**
     * Initialisiert ein (reaktiviertes) Pool-Partikel vollständig neu.
     *
     * <p>Die Implementierung muss mindestens setzen:</p>
     * <ul>
     *   <li>{@link Particle#x}, {@link Particle#y}, {@link Particle#z} — Spawn-Position</li>
     *   <li>{@link Particle#vx}, {@link Particle#vy}, {@link Particle#vz} — Anfangsgeschwindigkeit</li>
     *   <li>{@link Particle#ax}, {@link Particle#ay}, {@link Particle#az} — Beschleunigung</li>
     *   <li>{@link Particle#size}</li>
     *   <li>{@link Particle#spin}, {@link Particle#spinSpeed}</li>
     *   <li>{@link Particle#life} (== {@link Particle#maxLife})</li>
     *   <li>{@link Particle#maxLife}</li>
     *   <li>{@link Particle#startArgb}, {@link Particle#endArgb}</li>
     * </ul>
     * <p>{@link Particle#active} wird von {@link ParticleSystem} auf {@code true} gesetzt,
     * nachdem diese Methode zurückkehrt — nicht hier.</p>
     *
     * @param p  Das zu initialisierende Partikel (Felder beliebig überschreiben)
     * @param t  Aktuelle Simulations-Zeit (Sekunden) — kann für positions-abhängige
     *           Spawn-Logik genutzt werden
     */
    public abstract void initParticle(Particle p, float t);

    /**
     * Aktualisiert ein aktives Partikel um einen Zeitschritt {@code dt}.
     *
     * <p>Die Basisimplementierung integriert Position und Geschwindigkeit per
     * Euler-Methode. Unterklassen können diese Methode überschreiben, um z.B.
     * Windverwirbelung, Auftrieb oder Turbulenzen hinzuzufügen, und danach
     * {@code super.updateParticle(p, dt, t)} aufrufen (oder die Integration
     * selbst übernehmen).</p>
     *
     * @param p   Das aktive Partikel
     * @param dt  Zeitschritt (Sekunden), typisch ~0.016 s bei 60 fps
     * @param t   Aktuelle Simulations-Zeit (Sekunden)
     */
    public void updateParticle(Particle p, float dt, float t) {
        // Euler-Integration: v += a*dt, pos += v*dt
        p.vx += p.ax * dt;
        p.vy += p.ay * dt;
        p.vz += p.az * dt;

        p.x += p.vx * dt;
        p.y += p.vy * dt;
        p.z += p.vz * dt;

        p.spin += p.spinSpeed * dt;
    }

    // ---------------------------------------------------------------- Getter/Setter

    /** @return Aktuelle Emissionsrate (Partikel/Sekunde). */
    public float getEmissionRate() { return emissionRate; }

    /**
     * Emissionsrate zur Laufzeit ändern — z.B. um Wind-Stärke abzubilden.
     * @param rate Neue Rate (Partikel/Sekunde); negative Werte werden auf 0 gesetzt.
     */
    public void setEmissionRate(float rate) {
        this.emissionRate = rate < 0f ? 0f : rate;
    }
}
