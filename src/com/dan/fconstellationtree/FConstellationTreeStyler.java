package com.dan.fconstellationtree;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FConstellationTree}.
 *
 * <p>Der Styler mutiert kein Model und startet keine Timer &mdash; er setzt
 * ausschließlich Farb-, Geometrie- und Physik-Properties.</p>
 *
 * <pre>{@code
 * FConstellationTreeStyler.deepSpace().apply(tree);   // dunkel, weit, viele Sterne
 * FConstellationTreeStyler.nebula().apply(tree);      // dicht, bunt, träge
 * }</pre>
 *
 * @author com.dan
 */
public class FConstellationTreeStyler {

    // ---- Farben ----
    public Color spaceColor          = new Color(0x08, 0x0B, 0x14);
    public Color starCoreColor       = new Color(0xEA, 0xFB, 0xFF);
    public Color starInnerColor      = new Color(0x14, 0xD8, 0xCB);
    public Color starOuterColor      = new Color(0x8B, 0x00, 0x24);
    public Color edgeColor           = new Color(150, 225, 255, 90);
    public Color pulseColor          = new Color(0xEA, 0xFB, 0xFF);
    public Color linkColor           = new Color(0xE8, 0xA3, 0x1C, 110);
    public Color selectionColor      = new Color(0x00, 0xB5, 0xAD);
    public Color backgroundStarColor = new Color(190, 220, 255);
    public Color labelColor          = new Color(0xCF, 0xE9, 0xF2);
    public Color labelBackground     = new Color(180, 220, 255, 35);
    public Color glassRim            = new Color(140, 200, 255, 160);
    public Color glassHighlight      = new Color(255, 255, 255, 110);
    public Color shadowColor         = new Color(0, 0, 0, 110);
    public Color badgeColor          = new Color(0xB3, 0x00, 0x1B);
    public Color badgeTextColor      = new Color(0xFF, 0xF2, 0xF5);

    // ---- Geometrie ----
    public double ringGap        = 130.0;
    public double baseStarRadius = 9.0;
    public double depthFalloff   = 0.16;
    public double edgeBow        = 0.13;
    public double glowSpread     = 3.6;
    public double glowIntensity  = 0.62;
    public int    labelArc       = 12;
    public float  rimStrokeWidth = 1.4f;

    // ---- Physik ----
    public double anchorStiffness = 0.020;
    public double linkStiffness   = 0.012;
    public double repulsion       = 900.0;
    public double repulsionRadius = 110.0;
    public double damping         = 0.860;
    public double spawnImpulse    = 7.0;
    public double fadeSpeed       = 0.070;
    public double spiralTwist     = 0.34;
    public double cameraEase      = 0.18;

    // ---- Sternenfeld und Impulse ----
    public int    starfieldCount = 320;
    public double parallaxMin    = 0.15;
    public double parallaxMax    = 0.65;
    public double pulseSpeed     = 0.0055;
    public int    pulsesPerEdge  = 2;

    // ---- Flags ----
    public boolean starfieldVisible     = true;
    public boolean linksVisible         = true;
    public boolean edgesVisible         = true;
    public boolean pulsesVisible        = true;
    public boolean iconsVisible         = true;
    public boolean badgesVisible        = true;
    public boolean selectionPathVisible = true;

    public FConstellationTreeStyler() { }

    // ============================================================== Presets

    /** Standard: ReagenzglasBar / Laboratory Dark. */
    public static FConstellationTreeStyler laboratory() {
        return new FConstellationTreeStyler();
    }

    /**
     * Tiefer Raum: weite Ringe, viele Hintergrundsterne, kräftige Parallaxe,
     * lose Federn &mdash; die Karte atmet deutlich.
     */
    public static FConstellationTreeStyler deepSpace() {
        FConstellationTreeStyler s = new FConstellationTreeStyler();
        s.spaceColor       = new Color(0x05, 0x07, 0x0E);
        s.ringGap          = 165.0;
        s.starfieldCount   = 620;
        s.parallaxMin      = 0.08;
        s.parallaxMax      = 0.80;
        s.anchorStiffness  = 0.013;
        s.damping          = 0.895;
        s.spawnImpulse     = 10.0;
        s.glowSpread       = 4.4;
        s.glowIntensity    = 0.70;
        s.edgeBow          = 0.17;
        return s;
    }

    /**
     * Nebel: dichte, träge Karte in warmen Farben mit langsamen Impulsen.
     */
    public static FConstellationTreeStyler nebula() {
        FConstellationTreeStyler s = new FConstellationTreeStyler();
        s.spaceColor          = new Color(0x0E, 0x08, 0x14);
        s.starInnerColor      = new Color(0xFF, 0xC8, 0x6E);
        s.starOuterColor      = new Color(0x7A, 0x1E, 0x6B);
        s.edgeColor           = new Color(255, 190, 150, 90);
        s.linkColor           = new Color(0x9C, 0x6B, 0xFF, 120);
        s.selectionColor      = new Color(0xFF, 0xB0, 0x4A);
        s.backgroundStarColor = new Color(255, 220, 200);
        s.ringGap             = 115.0;
        s.anchorStiffness     = 0.030;
        s.damping             = 0.820;
        s.pulseSpeed          = 0.0032;
        s.glowSpread          = 5.0;
        s.starfieldCount      = 420;
        return s;
    }

    /** Neon-Cyberpunk: Magenta/Cyan, harte Bahnen, schnelle Impulse. */
    public static FConstellationTreeStyler neon() {
        FConstellationTreeStyler s = new FConstellationTreeStyler();
        s.spaceColor          = new Color(0x0A, 0x07, 0x10);
        s.starInnerColor      = new Color(0xFF, 0x2B, 0xD6);
        s.starOuterColor      = new Color(0x16, 0xF2, 0xE6);
        s.starCoreColor       = new Color(0xF5, 0xE9, 0xFF);
        s.edgeColor           = new Color(0x16, 0xF2, 0xE6, 110);
        s.pulseColor          = new Color(0xFF, 0x8A, 0xE8);
        s.linkColor           = new Color(0xFF, 0x2B, 0xD6, 120);
        s.selectionColor      = new Color(0x16, 0xF2, 0xE6);
        s.backgroundStarColor = new Color(230, 200, 255);
        s.labelColor          = new Color(0xF5, 0xE9, 0xFF);
        s.badgeColor          = new Color(0x16, 0xF2, 0xE6);
        s.badgeTextColor      = new Color(0x10, 0x06, 0x18);
        s.pulseSpeed          = 0.0095;
        s.pulsesPerEdge       = 3;
        s.glowIntensity       = 0.75;
        return s;
    }

    /**
     * Sachlich: enge Ringe, straffe Federn, kein Sternenfeld und keine Impulse
     * &mdash; für dichte Strukturansichten.
     */
    public static FConstellationTreeStyler minimal() {
        FConstellationTreeStyler s = new FConstellationTreeStyler();
        s.ringGap            = 92.0;
        s.anchorStiffness    = 0.075;
        s.damping            = 0.740;
        s.spawnImpulse       = 2.0;
        s.glowSpread         = 2.2;
        s.glowIntensity      = 0.45;
        s.edgeBow            = 0.05;
        s.starfieldVisible   = false;
        s.pulsesVisible      = false;
        s.starfieldCount     = 90;
        s.baseStarRadius     = 7.0;
        return s;
    }

    /** Zieht Farben, Geometrie und Easing aus dem globalen {@link FTheme}. */
    public static FConstellationTreeStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FConstellationTreeStyler s = new FConstellationTreeStyler();
        s.spaceColor          = t.getBackground();
        s.starInnerColor      = FColors.lighten(t.getPrimary(), 0.15f);
        s.starOuterColor      = t.getAccent();
        s.starCoreColor       = t.getText();
        s.edgeColor           = FColors.withAlpha(t.getGlassRim(), 0.38f);
        s.pulseColor          = t.getRipple();
        s.linkColor           = FColors.withAlpha(t.getAccent(), 0.45f);
        s.selectionColor      = t.getPrimary();
        s.backgroundStarColor = FColors.lighten(t.getGlassRim(), 0.35f);
        s.labelColor          = t.getText();
        s.labelBackground     = t.getGlassBody();
        s.glassRim            = t.getGlassRim();
        s.glassHighlight      = t.getGlassHighlight();
        s.shadowColor         = t.getShadow();
        s.badgeColor          = t.getAccent();
        s.badgeTextColor      = t.getText();

        FAnimationConfig a = t.getAnimationConfig();
        s.cameraEase = a.hoverEaseIn;

        FGeometryConfig g = t.getGeometryConfig();
        s.rimStrokeWidth = g.rimStrokeWidth;
        s.labelArc       = g.arc;
        return s;
    }

    // ============================================================== apply

    /** Überträgt dieses Preset vollständig auf {@code t}. */
    public void apply(FConstellationTree t) {
        if (t == null) return;

        t.setSpaceColor(spaceColor);
        t.setStarCoreColor(starCoreColor);
        t.setStarInnerColor(starInnerColor);
        t.setStarOuterColor(starOuterColor);
        t.setEdgeColor(edgeColor);
        t.setPulseColor(pulseColor);
        t.setLinkColor(linkColor);
        t.setSelectionColor(selectionColor);
        t.setBackgroundStarColor(backgroundStarColor);
        t.setLabelColor(labelColor);
        t.setLabelBackground(labelBackground);
        t.setGlassRim(glassRim);
        t.setGlassHighlight(glassHighlight);
        t.setShadowColor(shadowColor);
        t.setBadgeColor(badgeColor);
        t.setBadgeTextColor(badgeTextColor);

        t.setRingGap(ringGap);
        t.setBaseStarRadius(baseStarRadius);
        t.setDepthFalloff(depthFalloff);
        t.setEdgeBow(edgeBow);
        t.setGlowSpread(glowSpread);
        t.setGlowIntensity(glowIntensity);
        t.setLabelArc(labelArc);
        t.setRimStrokeWidth(rimStrokeWidth);

        t.setAnchorStiffness(anchorStiffness);
        t.setLinkStiffness(linkStiffness);
        t.setRepulsion(repulsion);
        t.setRepulsionRadius(repulsionRadius);
        t.setDamping(damping);
        t.setSpawnImpulse(spawnImpulse);
        t.setFadeSpeed(fadeSpeed);
        t.setSpiralTwist(spiralTwist);
        t.setCameraEase(cameraEase);

        t.setParallaxMin(parallaxMin);
        t.setParallaxMax(parallaxMax);
        t.setStarfieldCount(starfieldCount);
        t.setPulseSpeed(pulseSpeed);
        t.setPulsesPerEdge(pulsesPerEdge);

        t.setStarfieldVisible(starfieldVisible);
        t.setLinksVisible(linksVisible);
        t.setEdgesVisible(edgesVisible);
        t.setPulsesVisible(pulsesVisible);
        t.setIconsVisible(iconsVisible);
        t.setBadgesVisible(badgesVisible);
        t.setSelectionPathVisible(selectionPathVisible);

        t.setFont(FTheme.getInstance().getFont(FFontRole.LABEL));
    }
}
