package com.dan.fbubblechart;

import java.awt.Color;

/**
 * Styler for {@link FGravityBubbleChart} — bundles physics + visual tuning
 * into reusable presets. Follows the Model/Enum/Styler separation: sets only
 * properties, never starts timers or mutates the model.
 */
public final class FGravityBubbleChartStyler {

    // ── Physics ──────────────────────────────────────────────────
    public float clusterStrength = 0.010f;
    public float repulsion       = 0.9f;
    public float centerGravity   = 0.0016f;
    public float damping         = 0.94f;
    public float jitter          = 0.03f;
    public float mouseAttraction = 0.05f;

    // ── Sizing / visuals ─────────────────────────────────────────
    public int   minRadius          = 22;
    public int   maxRadius          = 74;
    public int   particlesPerBubble = 6;
    public boolean showLabels       = true;
    public boolean showParticles    = true;
    public boolean clusterAttraction = true;

    public Color backgroundFill = new Color(0x10, 0x12, 0x1C);
    public Color glassRim       = new Color(180, 225, 255, 150);
    public Color labelColor     = new Color(0xEA, 0xFB, 0xFF);

    public FGravityBubbleChartStyler() { }

    public void apply(FGravityBubbleChart chart) {
        chart.setClusterStrength(clusterStrength);
        chart.setRepulsion(repulsion);
        chart.setCenterGravity(centerGravity);
        chart.setDamping(damping);
        chart.setJitter(jitter);
        chart.setMouseAttraction(mouseAttraction);
        chart.setMaxRadius(maxRadius);
        chart.setMinRadius(minRadius);
        chart.setParticlesPerBubble(particlesPerBubble);
        chart.setShowLabels(showLabels);
        chart.setShowParticles(showParticles);
        chart.setClusterAttraction(clusterAttraction);
        chart.setBackgroundFill(backgroundFill);
        chart.setGlassRim(glassRim);
        chart.setLabelColor(labelColor);
    }

    // ══════════════════════════════════════════════════════════════
    //  PRESETS
    // ══════════════════════════════════════════════════════════════

    /** Laboratory Dark default — balanced, lively clustering. */
    public static FGravityBubbleChartStyler laboratory() {
        return new FGravityBubbleChartStyler();
    }

    /** Calm — heavy damping, gentle motion, soft clusters. */
    public static FGravityBubbleChartStyler calm() {
        FGravityBubbleChartStyler s = new FGravityBubbleChartStyler();
        s.damping = 0.975f;
        s.jitter = 0.012f;
        s.clusterStrength = 0.006f;
        s.centerGravity = 0.0012f;
        s.particlesPerBubble = 4;
        return s;
    }

    /** Energetic — bouncy, fast, strong clustering and lots of particles. */
    public static FGravityBubbleChartStyler energetic() {
        FGravityBubbleChartStyler s = new FGravityBubbleChartStyler();
        s.damping = 0.90f;
        s.jitter = 0.06f;
        s.repulsion = 1.2f;
        s.clusterStrength = 0.018f;
        s.mouseAttraction = 0.08f;
        s.particlesPerBubble = 10;
        return s;
    }

    /** Cluster-focus — strong same-group attraction to form tight blobs. */
    public static FGravityBubbleChartStyler clustered() {
        FGravityBubbleChartStyler s = new FGravityBubbleChartStyler();
        s.clusterStrength = 0.030f;
        s.centerGravity = 0.0009f;
        s.damping = 0.95f;
        return s;
    }

    /** Minimal — no particles, no labels: clean bubbles only. */
    public static FGravityBubbleChartStyler minimal() {
        FGravityBubbleChartStyler s = new FGravityBubbleChartStyler();
        s.showParticles = false;
        s.showLabels = false;
        s.glassRim = new Color(200, 235, 255, 120);
        return s;
    }
}
