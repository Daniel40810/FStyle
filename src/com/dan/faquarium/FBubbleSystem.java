package com.dan.faquarium;

import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Aufsteigende Luftblasen im Becken — das bekannte Blasensystem der ReagenzglasBar,
 * hier von 2D auf Weltkoordinaten gehoben.
 *
 * <p>Zwei Entscheidungen, die das Ergebnis tragen:</p>
 * <ul>
 *   <li><b>Blasen leben in 3D, werden aber in 2D gezeichnet.</b> Position und Radius sind
 *       Weltgroessen und werden mit derselben Kamera projiziert wie die Datenpunkte —
 *       dadurch stimmen Perspektive und Groessenstaffelung. Gezeichnet werden sie
 *       anschliessend als Java2D-Kreise mit Glanzpunkt: eine Blase besteht optisch fast
 *       nur aus Rand und Highlight, ein Phong-Mesh waere dafuer reine Rechenzeit.</li>
 *   <li><b>Blasen folgen derselben Stroemung wie die Datenpunkte</b>, nur schwaecher.
 *       Wuerden sie senkrecht aufsteigen, waehrend die Objekte driften, sieht man sofort
 *       zwei getrennte Systeme statt eines Wasserkoerpers.</li>
 * </ul>
 */
public class FBubbleSystem {

    /** Eine einzelne Blase. Bewusst mutierbar, siehe Allokations-Argument in FAquariumPoint. */
    public static class Bubble {
        public Vec3 position = Vec3.ZERO;
        public float radius = 0.03f;
        public float riseSpeed = 0.35f;
        public float wobblePhase;
        public float wobbleAmount = 0.12f;
        /** 0..1, blendet am oberen Rand aus, damit Blasen nicht abrupt verschwinden. */
        public float alpha = 1f;
    }

    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private final Random random = new Random(1337L);

    private int count = 46;
    private float minRadius = 0.012f;
    private float maxRadius = 0.045f;
    private float minRiseSpeed = 0.22f;
    private float maxRiseSpeed = 0.62f;
    private boolean enabled = true;

    private float halfWidth = 2.2f;
    private float halfHeight = 1.5f;
    private float halfDepth = 1.6f;

    public FBubbleSystem() {
        rebuild();
    }

    /** Erzeugt die Blasenmenge neu und verteilt sie ueber die gesamte Beckenhoehe. */
    public final void rebuild() {
        bubbles.clear();
        for (int i = 0; i < count; i++) {
            Bubble b = new Bubble();
            respawn(b);
            // Startverteilung ueber die volle Hoehe statt alle am Boden — sonst steigt beim
            // ersten Frame eine geschlossene Blasenwand auf.
            b.position = new Vec3(b.position.x,
                    (random.nextFloat() * 2f - 1f) * halfHeight,
                    b.position.z);
            bubbles.add(b);
        }
    }

    /**
     * Ein Schritt.
     *
     * @param current Stroemungsfeld; darf {@code null} sein (dann steigen die Blasen gerade auf)
     * @param dt      Zeitschritt in Sekunden
     */
    public void update(FAquariumCurrent current, float dt) {
        if (!enabled) {
            return;
        }
        float step = Math.min(0.05f, Math.max(0.001f, dt));

        for (int i = 0; i < bubbles.size(); i++) {
            Bubble b = bubbles.get(i);

            float driftX = 0f;
            float driftZ = 0f;
            if (current != null) {
                Vec3 flow = current.fieldAt(b.position, b.wobblePhase);
                driftX = flow.x * 0.18f;
                driftZ = flow.z * 0.18f;
            }

            // Eigenes Zick-Zack: eine reale Blase steigt nie exakt senkrecht.
            b.wobblePhase += step * 2.4f;
            float wobble = (float) Math.sin(b.wobblePhase) * b.wobbleAmount;

            float nx = b.position.x + (driftX + wobble) * step;
            float ny = b.position.y + b.riseSpeed * step;
            float nz = b.position.z + driftZ * step;

            // Sanftes Ausblenden im obersten Fuenftel der Beckenhoehe.
            float fadeStart = halfHeight * 0.6f;
            if (ny > fadeStart) {
                b.alpha = Math.max(0f, 1f - (ny - fadeStart) / Math.max(0.001f, halfHeight - fadeStart));
            } else {
                b.alpha = 1f;
            }

            if (ny > halfHeight) {
                respawn(b);
                continue;
            }

            nx = clamp(nx, -halfWidth + b.radius, halfWidth - b.radius);
            nz = clamp(nz, -halfDepth + b.radius, halfDepth - b.radius);
            b.position = new Vec3(nx, ny, nz);
        }
    }

    private void respawn(Bubble b) {
        b.radius = minRadius + random.nextFloat() * Math.max(0f, maxRadius - minRadius);
        b.riseSpeed = minRiseSpeed + random.nextFloat() * Math.max(0f, maxRiseSpeed - minRiseSpeed);
        b.wobblePhase = random.nextFloat() * 6.2832f;
        b.wobbleAmount = 0.06f + random.nextFloat() * 0.14f;
        b.alpha = 1f;
        b.position = new Vec3(
                (random.nextFloat() * 2f - 1f) * (halfWidth * 0.9f),
                -halfHeight + b.radius,
                (random.nextFloat() * 2f - 1f) * (halfDepth * 0.9f));
    }

    /** Unveraenderliche Sicht fuer den Zeichen-Pass. */
    public List<Bubble> getBubbles() {
        return bubbles;
    }

    public void setBounds(float halfWidth, float halfHeight, float halfDepth) {
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;
        this.halfDepth = halfDepth;
        rebuild();
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = Math.max(0, count);
        rebuild();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public float getMinRadius() {
        return minRadius;
    }

    public void setMinRadius(float minRadius) {
        this.minRadius = Math.max(0.001f, minRadius);
    }

    public float getMaxRadius() {
        return maxRadius;
    }

    public void setMaxRadius(float maxRadius) {
        this.maxRadius = Math.max(0.001f, maxRadius);
    }

    public float getMinRiseSpeed() {
        return minRiseSpeed;
    }

    public void setMinRiseSpeed(float v) {
        this.minRiseSpeed = Math.max(0.01f, v);
    }

    public float getMaxRiseSpeed() {
        return maxRiseSpeed;
    }

    public void setMaxRiseSpeed(float v) {
        this.maxRiseSpeed = Math.max(0.01f, v);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
