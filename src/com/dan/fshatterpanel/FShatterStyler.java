package com.dan.fshatterpanel;

import java.awt.Color;

/**
 * Wiederverwendbares Preset fuer {@link FShatterPanel}: Bruchbild, Physik und
 * Kantenoptik in einem Aufruf.
 *
 * <pre>
 * FShatterStyler.explosive().apply(panel);
 * </pre>
 *
 * @author com.dan
 */
public final class FShatterStyler {

    public FShatterTransition transition = FShatterTransition.SHATTER_AND_HEAL;
    public FShatterPattern pattern = FShatterPattern.RADIAL;
    public int shardCount = 42;

    public float gravity     = 0.55f;
    public float drag        = 0.988f;
    public float fadeSpeed   = 0.020f;
    public float impactSpeed = 9.0f;
    public float impactLift  = 2.4f;
    public float spin        = 0.22f;

    public float springStiffness = 0.16f;
    public float springDamping   = 0.78f;
    public float healSpread      = 0.75f;
    public float healSpin        = 0.9f;
    public float healAppear      = 0.10f;

    public Color edgeColorTop    = new Color(0x00, 0xB5, 0xAD);
    public Color edgeColorBottom = new Color(0x8B, 0x00, 0x24);
    public float edgeWidth       = 1.2f;
    public int   sheenAlpha      = 34;

    /** JavaBean-tauglicher No-Arg-Konstruktor. */
    public FShatterStyler() { }

    /** Uebertraegt das Preset auf ein Panel. */
    public void apply(FShatterPanel panel) {
        if (panel == null) {
            return;
        }
        panel.setTransition(transition);
        panel.setPattern(pattern);
        panel.setShardCount(shardCount);

        panel.setGravity(gravity);
        panel.setDrag(drag);
        panel.setFadeSpeed(fadeSpeed);
        panel.setImpactSpeed(impactSpeed);
        panel.setImpactLift(impactLift);
        panel.setSpin(spin);

        panel.setSpringStiffness(springStiffness);
        panel.setSpringDamping(springDamping);
        panel.setHealSpread(healSpread);
        panel.setHealSpin(healSpin);
        panel.setHealAppear(healAppear);

        panel.setEdgeColorTop(edgeColorTop);
        panel.setEdgeColorBottom(edgeColorBottom);
        panel.setEdgeWidth(edgeWidth);
        panel.setSheenAlpha(sheenAlpha);
    }

    // =========================================================================
    //  Presets
    // =========================================================================

    /** Standard: Einschlagmuster, zerspringen und heilen. */
    public static FShatterStyler laboratory() {
        return new FShatterStyler();
    }

    /** Wenige grosse Scherben, viel Wucht &ndash; fuer grosse Flaechen. */
    public static FShatterStyler explosive() {
        FShatterStyler s = new FShatterStyler();
        s.shardCount = 22;
        s.impactSpeed = 15f;
        s.impactLift = 4.5f;
        s.spin = 0.34f;
        s.gravity = 0.72f;
        s.fadeSpeed = 0.016f;
        return s;
    }

    /** Viele feine Splitter, ruhiges Rieseln &ndash; fuer kleine Panels. */
    public static FShatterStyler frost() {
        FShatterStyler s = new FShatterStyler();
        s.pattern = FShatterPattern.SPIDER_WEB;
        s.shardCount = 90;
        s.impactSpeed = 5.5f;
        s.gravity = 0.32f;
        s.spin = 0.12f;
        s.fadeSpeed = 0.026f;
        s.edgeWidth = 0.9f;
        s.sheenAlpha = 48;
        return s;
    }

    /** Nur Heilen, weiche Feder &ndash; fuer Inhalte, die "aufgebaut" werden. */
    public static FShatterStyler assemble() {
        FShatterStyler s = new FShatterStyler();
        s.transition = FShatterTransition.HEAL_IN;
        s.pattern = FShatterPattern.GRID_JITTER;
        s.shardCount = 36;
        s.springStiffness = 0.13f;
        s.springDamping = 0.72f;   // mehr Ueberschwingen
        s.healSpread = 1.0f;
        s.healSpin = 1.3f;
        return s;
    }

    /** Schnell und sachlich: nur zerspringen, straffe Physik. */
    public static FShatterStyler brisk() {
        FShatterStyler s = new FShatterStyler();
        s.transition = FShatterTransition.SHATTER_OUT;
        s.shardCount = 30;
        s.impactSpeed = 12f;
        s.fadeSpeed = 0.038f;
        s.gravity = 0.85f;
        return s;
    }
}
