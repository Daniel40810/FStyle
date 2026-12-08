package com.dan.fbubblechamber;

import java.awt.Color;

/**
 * Aussehens-Preset für {@link FBubbleChamber}.
 *
 * <pre>
 *   FBubbleChamberStyler.showcase().apply(chamber);
 * </pre>
 */
public class FBubbleChamberStyler {

    // ---- Felder ------------------------------------------------------------

    /** Hintergrundfarbe. */
    public Color backgroundColor    = new Color(0x12141E);

    /** Minimaler Blasen-Radius in px (für den kleinsten Wert). */
    public int   minRadius          = 22;

    /** Maximaler Blasen-Radius in px (für den größten Wert). */
    public int   maxRadius          = 72;

    /** Anziehungs-Stärke zur Attraktor-Position. */
    public double gravity           = 0.018;

    /** Restitutionskoeffizient bei Blasen-Kollision (0 = inelastisch, 1 = elastisch). */
    public double restitution       = 0.55;

    /** Globale Dämpfung pro Frame (< 1). */
    public double damping           = 0.90;

    /** Abstoßungs-Stärke beim Hover-Effekt (Nachbarn weichen zurück). */
    public double hoverRepel        = 0.32;

    /** Radius des Hover-Abstoßungsfeldes (Vielfaches des Blasen-Radius). */
    public double hoverRepelRadius  = 2.2;

    /** Glas-Rand-Stärke. */
    public float  rimWidth          = 2.2f;

    /** Glas-Rand-Alpha. */
    public int    rimAlpha          = 165;

    /** Glas-Körper-Alpha (Füllung). */
    public int    bodyAlpha         = 38;

    /** Glanz-Streifen-Alpha. */
    public int    shineAlpha        = 110;

    /** Schatten-Lagen. */
    public int    shadowLayers      = 4;

    /** Popup-Animations-Speed (0.05–0.35). */
    public double popupSpeed        = 0.18;

    /** Layout-Modus. */
    public FBubbleLayout layout     = FBubbleLayout.FREE;

    /** Label innerhalb der Blase anzeigen. */
    public boolean labelInside      = true;

    /** Wert-Text unterhalb des Labels anzeigen. */
    public boolean valueLabel       = true;

    /** Partikel-Wischen beim Drag aktiv. */
    public boolean trailEnabled     = true;

    public FBubbleChamberStyler() {}

    public void apply(FBubbleChamber c) {
        c.setBackgroundColor(backgroundColor);
        c.setMinRadius(minRadius);
        c.setMaxRadius(maxRadius);
        c.setGravity(gravity);
        c.setRestitution(restitution);
        c.setDamping(damping);
        c.setHoverRepel(hoverRepel);
        c.setHoverRepelRadius(hoverRepelRadius);
        c.setRimWidth(rimWidth);
        c.setRimAlpha(rimAlpha);
        c.setBodyAlpha(bodyAlpha);
        c.setShineAlpha(shineAlpha);
        c.setShadowLayers(shadowLayers);
        c.setPopupSpeed(popupSpeed);
        c.setBubbleLayout(layout);
        c.setLabelInside(labelInside);
        c.setValueLabel(valueLabel);
        c.setTrailEnabled(trailEnabled);
    }

    // ---- Statische Presets -------------------------------------------------

    /** Standard Laboratory-Dark. */
    public static FBubbleChamberStyler laboratoryDark() {
        return new FBubbleChamberStyler();
    }

    /** Showcase — große Blasen, hohe Elastizität, Cluster-Layout. */
    public static FBubbleChamberStyler showcase() {
        FBubbleChamberStyler s = new FBubbleChamberStyler();
        s.minRadius    = 28;
        s.maxRadius    = 88;
        s.restitution  = 0.72;
        s.gravity      = 0.022;
        s.hoverRepel   = 0.40;
        s.layout       = FBubbleLayout.CLUSTER;
        return s;
    }

    /** Kompakt — kleine Blasen, dichtes Packing. */
    public static FBubbleChamberStyler compact() {
        FBubbleChamberStyler s = new FBubbleChamberStyler();
        s.minRadius    = 14;
        s.maxRadius    = 44;
        s.gravity      = 0.028;
        s.damping      = 0.88;
        s.rimWidth     = 1.6f;
        s.shadowLayers = 3;
        return s;
    }

    /** Ring-Layout — Attraktoren kreisförmig, viel Freiraum. */
    public static FBubbleChamberStyler ring() {
        FBubbleChamberStyler s = new FBubbleChamberStyler();
        s.layout      = FBubbleLayout.RING;
        s.gravity     = 0.015;
        s.restitution = 0.65;
        s.minRadius   = 20;
        s.maxRadius   = 60;
        return s;
    }

    /** Ruhig / Readonly — kein Hover-Repel, leichter Glow deaktiviert. */
    public static FBubbleChamberStyler quiet() {
        FBubbleChamberStyler s = new FBubbleChamberStyler();
        s.hoverRepel  = 0.0;
        s.trailEnabled = false;
        s.damping     = 0.95;
        return s;
    }
}
