package com.dan.faquarium;

import com.dan.rayphong.Vec3;

import java.util.List;
import java.util.Random;

/**
 * Stroemungsphysik des Beckens: ein zeitabhaengiges Vektorfeld plus Integration der
 * Datenpunkte inklusive Wandabprall.
 *
 * <p>Das Feld ist eine Ueberlagerung von Sinusschwingungen unterschiedlicher Frequenz —
 * kein echtes Perlin/Curl-Noise, aber fuer eine Wasserstroemung ununterscheidbar und ohne
 * Rauschtabelle im 16&nbsp;ms-Tick berechenbar. Wichtig ist nur, dass die drei
 * Komponenten <em>voneinander unabhaengige</em> Argumente benutzen; sonst laufen alle
 * Objekte auf derselben Bahn und das Becken wirkt aufgezogen statt lebendig.</p>
 *
 * <p>Die Punkte treiben traege: die Stroemung wirkt als Kraft, nicht als Geschwindigkeit.
 * Zusammen mit der Daempfung ergibt das die charakteristische Nachlaufbewegung, wenn eine
 * Stroemung abflaut.</p>
 */
public class FAquariumCurrent {

    /** Halbe Innenmasse des Beckens; Punkte werden innerhalb dieser Grenzen gehalten. */
    private float halfWidth = 2.2f;
    private float halfHeight = 1.5f;
    private float halfDepth = 1.6f;

    /** Staerke der Stroemungskraft. */
    private float strength = 0.55f;

    /** Raeumliche Frequenz: gross = kleinteilige Wirbel, klein = grosse Walzen. */
    private float scale = 0.75f;

    /** Zeitliche Frequenz der Stroemung. */
    private float speed = 0.35f;

    /** Geschwindigkeitsdaempfung pro Sekunde (Wasserwiderstand), 0..1. */
    private float damping = 0.6f;

    /** Leichter Auftrieb, damit sich die Punkte nicht am Boden sammeln. */
    private float buoyancy = 0.12f;

    /** Maximale Geschwindigkeit — verhindert, dass Punkte durch die Wand schiessen. */
    private float maxSpeed = 1.4f;

    /** Energieverlust beim Wandabprall (0 = klebt, 1 = perfekt elastisch). */
    private float wallBounce = 0.55f;

    private float time;

    private final Random random = new Random(4711L);

    public FAquariumCurrent() {
    }

    // ---- Simulation ---------------------------------------------------

    /**
     * Verteilt alle Punkte zufaellig, aber ueberschneidungsarm im Becken. Wird beim
     * Modellwechsel aufgerufen — vorhandene Positionen gehen dabei bewusst verloren, weil
     * eine neue Datenmenge auch eine neue Verteilung braucht.
     */
    public void seed(List<FAquariumPoint> points) {
        if (points == null) {
            return;
        }
        for (int i = 0; i < points.size(); i++) {
            FAquariumPoint p = points.get(i);
            p.setPosition(new Vec3(
                    (random.nextFloat() * 2f - 1f) * (halfWidth - p.getRadius() - 0.1f),
                    (random.nextFloat() * 2f - 1f) * (halfHeight - p.getRadius() - 0.1f),
                    (random.nextFloat() * 2f - 1f) * (halfDepth - p.getRadius() - 0.1f)));
            p.setVelocity(new Vec3(
                    (random.nextFloat() - 0.5f) * 0.2f,
                    (random.nextFloat() - 0.5f) * 0.1f,
                    (random.nextFloat() - 0.5f) * 0.2f));
            p.setPhase(random.nextFloat() * 6.2832f);
            p.setSpinX(random.nextFloat() * 6.2832f);
            p.setSpinY(random.nextFloat() * 6.2832f);
            p.setSpinZ(random.nextFloat() * 6.2832f);
            p.setSpinSpeedX((random.nextFloat() - 0.5f) * 0.02f);
            p.setSpinSpeedY((random.nextFloat() - 0.5f) * 0.024f);
            p.setSpinSpeedZ((random.nextFloat() - 0.5f) * 0.012f);
        }
    }

    /**
     * Ein Simulationsschritt.
     *
     * @param points  die zu bewegenden Datenpunkte
     * @param dt      vergangene Zeit in Sekunden (wird intern begrenzt, damit ein
     *                verschluckter Frame die Simulation nicht sprengen kann)
     */
    public void update(List<FAquariumPoint> points, float dt) {
        if (points == null || points.isEmpty()) {
            return;
        }
        // Ein hakelnder EDT darf die Physik nicht explodieren lassen: harte Obergrenze
        // statt eines beliebig grossen Integrationsschritts.
        float step = Math.min(0.05f, Math.max(0.001f, dt));
        time += step;

        for (int i = 0; i < points.size(); i++) {
            FAquariumPoint p = points.get(i);

            // Hover bremst: bei brake == 1 friert der Punkt praktisch ein.
            float mobility = 1f - p.getBrake() * 0.96f;

            Vec3 pos = p.getPosition();
            Vec3 flow = fieldAt(pos, p.getPhase());

            Vec3 vel = p.getVelocity();
            vel = vel.add(flow.scale(strength * step * mobility));
            vel = vel.add(new Vec3(0f, buoyancy * step * mobility, 0f));

            // Daempfung als exponentieller Abfall — framerateunabhaengig, im Gegensatz zu
            // einer einfachen Multiplikation pro Frame.
            float decay = (float) Math.exp(-damping * step * (1f + p.getBrake() * 6f));
            vel = vel.scale(decay);

            float speedNow = vel.length();
            if (speedNow > maxSpeed) {
                vel = vel.scale(maxSpeed / speedNow);
            }

            pos = pos.add(vel.scale(step));

            // Wandabprall an den Glasscheiben, Boden und (unsichtbarer) Wasseroberflaeche.
            float r = p.getRadius();
            float lx = halfWidth - r;
            float ly = halfHeight - r;
            float lz = halfDepth - r;

            float px = pos.x, py = pos.y, pz = pos.z;
            float vx = vel.x, vy = vel.y, vz = vel.z;

            if (px > lx) {
                px = lx;
                vx = -Math.abs(vx) * wallBounce;
            } else if (px < -lx) {
                px = -lx;
                vx = Math.abs(vx) * wallBounce;
            }
            if (py > ly) {
                py = ly;
                vy = -Math.abs(vy) * wallBounce;
            } else if (py < -ly) {
                py = -ly;
                vy = Math.abs(vy) * wallBounce;
            }
            if (pz > lz) {
                pz = lz;
                vz = -Math.abs(vz) * wallBounce;
            } else if (pz < -lz) {
                pz = -lz;
                vz = Math.abs(vz) * wallBounce;
            }

            p.setPosition(new Vec3(px, py, pz));
            p.setVelocity(new Vec3(vx, vy, vz));

            // Eigenrotation ebenfalls von der Hover-Bremse betroffen — ein "angehaltenes"
            // Objekt, das weiterrotiert, wirkt kaputt.
            p.setSpinX(p.getSpinX() + p.getSpinSpeedX() * mobility);
            p.setSpinY(p.getSpinY() + p.getSpinSpeedY() * mobility);
            p.setSpinZ(p.getSpinZ() + p.getSpinSpeedZ() * mobility);
        }
    }

    /**
     * Stroemungsvektor an einer Weltposition. Oeffentlich, weil auch das Blasensystem das
     * Feld nutzt — Blasen und Datenpunkte muessen erkennbar derselben Stroemung folgen,
     * sonst zerfaellt die Illusion eines gemeinsamen Wasserkoerpers.
     */
    public Vec3 fieldAt(Vec3 pos, float phase) {
        float t = time * speed + phase;
        float sx = pos.x * scale;
        float sy = pos.y * scale;
        float sz = pos.z * scale;

        float fx = (float) (Math.sin(sy * 1.3 + t) + 0.5 * Math.cos(sz * 2.1 - t * 0.7));
        float fy = (float) (Math.sin(sz * 1.1 - t * 0.9) + 0.4 * Math.cos(sx * 1.7 + t * 0.6)) * 0.55f;
        float fz = (float) (Math.sin(sx * 1.5 + t * 0.8) + 0.5 * Math.cos(sy * 1.9 - t));

        return new Vec3(fx, fy, fz);
    }

    /** Simulationszeit in Sekunden — vom Blasensystem und von Wellen-Effekten mitgenutzt. */
    public float getTime() {
        return time;
    }

    // ---- Bean-Properties ----------------------------------------------

    public void setBounds(float halfWidth, float halfHeight, float halfDepth) {
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;
        this.halfDepth = halfDepth;
    }

    public float getHalfWidth() {
        return halfWidth;
    }

    public float getHalfHeight() {
        return halfHeight;
    }

    public float getHalfDepth() {
        return halfDepth;
    }

    public float getStrength() {
        return strength;
    }

    public void setStrength(float strength) {
        this.strength = Math.max(0f, strength);
    }

    public float getScale() {
        return scale;
    }

    public void setScale(float scale) {
        this.scale = Math.max(0.05f, scale);
    }

    public float getSpeed() {
        return speed;
    }

    public void setSpeed(float speed) {
        this.speed = Math.max(0f, speed);
    }

    public float getDamping() {
        return damping;
    }

    public void setDamping(float damping) {
        this.damping = Math.max(0f, damping);
    }

    public float getBuoyancy() {
        return buoyancy;
    }

    public void setBuoyancy(float buoyancy) {
        this.buoyancy = buoyancy;
    }

    public float getMaxSpeed() {
        return maxSpeed;
    }

    public void setMaxSpeed(float maxSpeed) {
        this.maxSpeed = Math.max(0.01f, maxSpeed);
    }

    public float getWallBounce() {
        return wallBounce;
    }

    public void setWallBounce(float wallBounce) {
        this.wallBounce = Math.max(0f, Math.min(1f, wallBounce));
    }
}
