package com.dan.forbitmenu;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FOrbitMenu}.
 *
 * <p>Der Styler mutiert kein Model und startet keine Timer &mdash; er setzt
 * ausschließlich Farb-, Geometrie- und Animations-Properties und überlässt das
 * {@code repaint()} den Settern der Komponente.</p>
 *
 * <pre>{@code
 * FOrbitMenuStyler.playful().apply(menu);          // verspielt, weiter Schwung
 * FOrbitMenuStyler.fromTheme().apply(menu);        // Farben aus FTheme ziehen
 * }</pre>
 *
 * @author com.dan
 */
public class FOrbitMenuStyler {

    // ---- Farben ----
    public Color liquidColorTop    = new Color(0x00, 0xB5, 0xAD);
    public Color liquidColorBottom = new Color(0x8B, 0x00, 0x24);
    public Color coreColorTop      = new Color(0x14, 0xD8, 0xCB);
    public Color coreColorBottom   = new Color(0x5E, 0x00, 0x1B);
    public Color glassRim          = new Color(140, 200, 255, 160);
    public Color glassBody         = new Color(180, 220, 255, 35);
    public Color glassHighlight    = new Color(255, 255, 255, 110);
    public Color shadowColor       = new Color(0, 0, 0, 90);
    public Color glowColor         = new Color(0x00, 0xB5, 0xAD, 120);
    public Color rippleColor       = new Color(200, 240, 255, 200);
    public Color connectorColor    = new Color(150, 225, 255, 90);
    public Color orbitRingColor    = new Color(140, 200, 255, 45);
    public Color textColor         = new Color(0xCF, 0xE9, 0xF2);
    public Color badgeColor        = new Color(0xB3, 0x00, 0x1B);
    public Color badgeTextColor    = new Color(0xFF, 0xF2, 0xF5);
    public Color veilColor         = new Color(0x08, 0x0C, 0x14, 150);

    // ---- Geometrie ----
    public int   coreRadius        = 30;
    public int   satelliteRadius   = 23;
    public int   orbitRadius       = 108;
    public int   innerOrbitRadius  = 68;
    public float rimStrokeWidth    = 1.6f;
    public int   labelArc          = 14;
    public int   labelGap          = 10;

    // ---- Animation ----
    public double springStiffness  = 0.115;
    public double springDamping    = 0.255;
    public int    staggerFrames    = 3;
    public double swirlAngle       = 1.15;   // Radiant Vorlauf beim Ausschwärmen
    public double orbitSpeed       = 0.0032; // Radiant pro Frame
    public double hoverEaseIn      = 0.20;
    public double hoverEaseOut     = 0.14;
    public int    trailLength      = 14;
    public int    particleCount    = 26;

    // ---- Flags ----
    public boolean trailsVisible     = true;
    public boolean particlesVisible  = true;
    public boolean orbitRingVisible  = true;
    public boolean connectorsVisible = true;
    public boolean labelsVisible     = true;

    public FOrbitMenuStyler() { }

    // ============================================================== Presets

    /** Standard: ReagenzglasBar / Laboratory Dark. */
    public static FOrbitMenuStyler laboratory() {
        return new FOrbitMenuStyler();
    }

    /** Verspielt: weiter Schwung, lange Trails, weiche Federn. */
    public static FOrbitMenuStyler playful() {
        FOrbitMenuStyler s = new FOrbitMenuStyler();
        s.springStiffness = 0.085;
        s.springDamping   = 0.165;   // deutlich mehr Überschwingen
        s.staggerFrames   = 5;
        s.swirlAngle      = 2.10;
        s.orbitSpeed      = 0.0055;
        s.trailLength     = 22;
        s.particleCount   = 42;
        s.orbitRadius     = 124;
        return s;
    }

    /** Sachlich: kaum Überschwingen, keine Trails/Partikel. */
    public static FOrbitMenuStyler minimal() {
        FOrbitMenuStyler s = new FOrbitMenuStyler();
        s.springStiffness   = 0.240;
        s.springDamping     = 0.560;
        s.staggerFrames     = 1;
        s.swirlAngle        = 0.25;
        s.orbitSpeed        = 0.0;
        s.trailsVisible     = false;
        s.particlesVisible  = false;
        s.orbitRingVisible  = false;
        return s;
    }

    /** Neon-Cyberpunk: Magenta/Cyan, harte Glows. */
    public static FOrbitMenuStyler neon() {
        FOrbitMenuStyler s = new FOrbitMenuStyler();
        s.liquidColorTop    = new Color(0xFF, 0x2B, 0xD6);
        s.liquidColorBottom = new Color(0x16, 0xF2, 0xE6);
        s.coreColorTop      = new Color(0xFF, 0x66, 0xE4);
        s.coreColorBottom   = new Color(0x0B, 0xB8, 0xB0);
        s.glowColor         = new Color(0xFF, 0x2B, 0xD6, 140);
        s.connectorColor    = new Color(0x16, 0xF2, 0xE6, 110);
        s.orbitRingColor    = new Color(0xFF, 0x2B, 0xD6, 55);
        s.rippleColor       = new Color(255, 180, 250, 210);
        s.textColor         = new Color(0xF5, 0xE9, 0xFF);
        s.veilColor         = new Color(0x0A, 0x07, 0x10, 170);
        s.badgeColor        = new Color(0x16, 0xF2, 0xE6);
        s.badgeTextColor    = new Color(0x10, 0x06, 0x18);
        return s;
    }

    /** Zieht Farben, Geometrie und Easing aus dem globalen {@link FTheme}. */
    public static FOrbitMenuStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FOrbitMenuStyler s = new FOrbitMenuStyler();
        s.liquidColorTop    = t.getPrimary();
        s.liquidColorBottom = t.getAccent();
        s.coreColorTop      = FColors.lighten(t.getPrimary(), 0.20f);
        s.coreColorBottom   = FColors.darken(t.getAccent(), 0.25f);
        s.glassRim          = t.getGlassRim();
        s.glassBody         = t.getGlassBody();
        s.glassHighlight    = t.getGlassHighlight();
        s.shadowColor       = t.getShadow();
        s.glowColor         = t.getGlow();
        s.rippleColor       = t.getRipple();
        s.textColor         = t.getText();
        s.connectorColor    = FColors.withAlpha(t.getGlassRim(), 0.38f);
        s.orbitRingColor    = FColors.withAlpha(t.getGlassRim(), 0.20f);
        s.badgeColor        = t.getAccent();
        s.badgeTextColor    = t.getText();
        s.veilColor         = FColors.withAlpha(t.getBackground(), 0.62f);

        FAnimationConfig a = t.getAnimationConfig();
        s.hoverEaseIn  = a.hoverEaseIn;
        s.hoverEaseOut = a.hoverEaseOut;

        FGeometryConfig g = t.getGeometryConfig();
        s.rimStrokeWidth = g.rimStrokeWidth;
        s.labelArc       = g.arc;
        return s;
    }

    // ============================================================== apply

    /** Überträgt dieses Preset vollständig auf {@code m}. */
    public void apply(FOrbitMenu m) {
        if (m == null) return;

        m.setLiquidColorTop(liquidColorTop);
        m.setLiquidColorBottom(liquidColorBottom);
        m.setCoreColorTop(coreColorTop);
        m.setCoreColorBottom(coreColorBottom);
        m.setGlassRim(glassRim);
        m.setGlassBody(glassBody);
        m.setGlassHighlight(glassHighlight);
        m.setShadowColor(shadowColor);
        m.setGlowColor(glowColor);
        m.setRippleColor(rippleColor);
        m.setConnectorColor(connectorColor);
        m.setOrbitRingColor(orbitRingColor);
        m.setTextColor(textColor);
        m.setBadgeColor(badgeColor);
        m.setBadgeTextColor(badgeTextColor);
        m.setVeilColor(veilColor);

        m.setCoreRadius(coreRadius);
        m.setSatelliteRadius(satelliteRadius);
        m.setOrbitRadius(orbitRadius);
        m.setInnerOrbitRadius(innerOrbitRadius);
        m.setRimStrokeWidth(rimStrokeWidth);
        m.setLabelArc(labelArc);
        m.setLabelGap(labelGap);

        m.setSpringStiffness(springStiffness);
        m.setSpringDamping(springDamping);
        m.setStaggerFrames(staggerFrames);
        m.setSwirlAngle(swirlAngle);
        m.setOrbitSpeed(orbitSpeed);
        m.setHoverEaseIn(hoverEaseIn);
        m.setHoverEaseOut(hoverEaseOut);
        m.setTrailLength(trailLength);
        m.setParticleCount(particleCount);

        m.setTrailsVisible(trailsVisible);
        m.setParticlesVisible(particlesVisible);
        m.setOrbitRingVisible(orbitRingVisible);
        m.setConnectorsVisible(connectorsVisible);
        m.setLabelsVisible(labelsVisible);

        m.setFont(FTheme.getInstance().getFont(FFontRole.LABEL));
    }
}
