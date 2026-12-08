package com.dan.fshoal;

/**
 * Parametersatz der Boids-Simulation (Reynolds 1987) &mdash; reiner JavaBean ohne Zustand.
 *
 * <p>Getrennt von {@link FShoal} gehalten, damit Presets ({@link FShoalBehavior}) und der
 * NetBeans-Property-Sheet auf denselben Satz zugreifen k&ouml;nnen. Alle Radien sind in
 * Weltkoordinaten, alle Gewichte dimensionslos.</p>
 *
 * @author com.dan
 */
public class FBoidRules {

    // --- Radien ---------------------------------------------------------
    private float separationRadius = 1.1f;
    private float neighbourRadius = 4.2f;

    // --- Gewichte -------------------------------------------------------
    private float separationWeight = 1.85f;
    private float alignmentWeight = 0.85f;
    private float cohesionWeight = 0.75f;
    private float boundsWeight = 2.4f;
    private float wanderWeight = 0.35f;

    // --- Geschwindigkeit ------------------------------------------------
    private float minSpeed = 1.6f;
    private float maxSpeed = 5.2f;
    private float maxForce = 6.5f;

    /**
     * Gewicht, mit dem Fische <b>fremder</b> Kategorie in Alignment/Koh&auml;sion eingehen
     * (0 = Kategorien schwimmen getrennt, 1 = Kategorie ist irrelevant). Separation wirkt
     * immer zu 100 %, sonst durchdringen sich die Fische.
     */
    private float categoryAffinity = 0.25f;

    /**
     * Wie stark die Datenqualit&auml;t das Verhalten beeinflusst (0 = gar nicht,
     * 1 = Ausrei&szlig;er verlassen den Verband vollst&auml;ndig).
     */
    private float qualityInfluence = 1.0f;

    public FBoidRules() {
    }

    // --------------------------------------------------------- Getter/Setter

    public float getSeparationRadius() { return separationRadius; }
    public void setSeparationRadius(float v) { separationRadius = Math.max(0.01f, v); }

    public float getNeighbourRadius() { return neighbourRadius; }
    public void setNeighbourRadius(float v) { neighbourRadius = Math.max(0.02f, v); }

    public float getSeparationWeight() { return separationWeight; }
    public void setSeparationWeight(float v) { separationWeight = Math.max(0f, v); }

    public float getAlignmentWeight() { return alignmentWeight; }
    public void setAlignmentWeight(float v) { alignmentWeight = Math.max(0f, v); }

    public float getCohesionWeight() { return cohesionWeight; }
    public void setCohesionWeight(float v) { cohesionWeight = Math.max(0f, v); }

    public float getBoundsWeight() { return boundsWeight; }
    public void setBoundsWeight(float v) { boundsWeight = Math.max(0f, v); }

    public float getWanderWeight() { return wanderWeight; }
    public void setWanderWeight(float v) { wanderWeight = Math.max(0f, v); }

    public float getMinSpeed() { return minSpeed; }
    public void setMinSpeed(float v) { minSpeed = Math.max(0.01f, v); }

    public float getMaxSpeed() { return maxSpeed; }
    public void setMaxSpeed(float v) { maxSpeed = Math.max(minSpeed, v); }

    public float getMaxForce() { return maxForce; }
    public void setMaxForce(float v) { maxForce = Math.max(0.01f, v); }

    public float getCategoryAffinity() { return categoryAffinity; }
    public void setCategoryAffinity(float v) { categoryAffinity = clamp01(v); }

    public float getQualityInfluence() { return qualityInfluence; }
    public void setQualityInfluence(float v) { qualityInfluence = clamp01(v); }

    /** Kopie &mdash; damit Presets angewandt werden k&ouml;nnen, ohne das Original zu ver&auml;ndern. */
    public FBoidRules copy() {
        FBoidRules r = new FBoidRules();
        r.separationRadius = separationRadius;
        r.neighbourRadius = neighbourRadius;
        r.separationWeight = separationWeight;
        r.alignmentWeight = alignmentWeight;
        r.cohesionWeight = cohesionWeight;
        r.boundsWeight = boundsWeight;
        r.wanderWeight = wanderWeight;
        r.minSpeed = minSpeed;
        r.maxSpeed = maxSpeed;
        r.maxForce = maxForce;
        r.categoryAffinity = categoryAffinity;
        r.qualityInfluence = qualityInfluence;
        return r;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
