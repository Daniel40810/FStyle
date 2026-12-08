package com.dan.fparticlegauge;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FParticleGauge}.
 *
 * <p>Der Styler mutiert kein Model und startet keine Timer &mdash; er setzt
 * ausschließlich Farb-, Geometrie- und Animations-Properties.</p>
 *
 * <pre>{@code
 * FParticleGaugeStyler.reactor().apply(gauge);   // heiß, dicht, turbulent
 * FParticleGaugeStyler.cryo().apply(gauge);      // kalt, spärlich, ruhig
 * }</pre>
 *
 * @author com.dan
 */
public class FParticleGaugeStyler {

    // ---- Farben ----
    public Color trackColor     = new Color(0x0E, 0x16, 0x1F);
    public Color trackRimColor  = new Color(140, 200, 255, 90);
    public Color coolColor      = new Color(0x00, 0xB5, 0xAD);
    public Color hotColor       = new Color(0xFF, 0xE9, 0xC2);
    public Color glowColor      = new Color(0x00, 0xB5, 0xAD, 120);
    public Color meniscusColor  = new Color(0xEA, 0xFB, 0xFF);
    public Color tickColor      = new Color(140, 200, 255, 120);
    public Color tickLabelColor = new Color(0x8F, 0xA9, 0xB6);
    public Color valueTextColor = new Color(0xEA, 0xFB, 0xFF);
    public Color unitTextColor  = new Color(0x8F, 0xA9, 0xB6);
    public Color glassHighlight = new Color(255, 255, 255, 110);
    public Color shadowColor    = new Color(0, 0, 0, 90);

    // ---- Geometrie ----
    public int   padding           = 18;
    public int   bandThickness     = 26;
    public int   tickLength        = 7;
    public int   tickLabelGap      = 6;
    public int   majorTicks        = 8;
    public int   minorTicksPerMajor = 4;
    public int   zoneRingThickness = 5;
    public int   zoneRingGap       = 5;
    public float rimStrokeWidth    = 1.6f;

    // ---- Partikel und Physik ----
    public double valueStiffness = 0.115;
    public double valueDamping   = 0.360;
    public double flowEase       = 0.060;
    public int    particleCount  = 1200;
    public double particleSpeed  = 0.0016;
    public double particleSize   = 2.0;
    public double glowSpread     = 3.2;
    public double glowIntensity  = 0.55;
    public double turbulence     = 0.22;
    public double edgeSoftness   = 0.035;
    public double edgeJitter     = 0.016;
    public double sloshFactor    = 9.0;
    public double wobbleFreq     = 26.0;

    // ---- Flags ----
    public boolean glowEnabled     = true;
    public boolean ticksVisible    = true;
    public boolean tickLabelsVisible = true;
    public boolean readoutVisible  = true;
    public boolean zoneRingVisible = true;
    public boolean trackVisible    = true;
    public boolean meniscusVisible = true;

    public FParticleGaugeStyler() { }

    // ============================================================== Presets

    /** Standard: ReagenzglasBar / Laboratory Dark. */
    public static FParticleGaugeStyler laboratory() {
        return new FParticleGaugeStyler();
    }

    /**
     * Reaktor: dichter, schneller, heißer Strom mit kräftigem Bloom und
     * spürbarem Schwappen.
     */
    public static FParticleGaugeStyler reactor() {
        FParticleGaugeStyler s = new FParticleGaugeStyler();
        s.particleCount  = 2600;
        s.particleSpeed  = 0.0028;
        s.particleSize   = 2.3;
        s.glowSpread     = 4.0;
        s.glowIntensity  = 0.68;
        s.turbulence     = 0.42;
        s.edgeJitter     = 0.028;
        s.sloshFactor    = 14.0;
        s.valueDamping   = 0.270;      // deutliches Überschwingen
        s.hotColor       = new Color(0xFF, 0xD9, 0x8A);
        s.coolColor      = new Color(0x14, 0xC8, 0xBE);
        s.bandThickness  = 30;
        return s;
    }

    /** Kryo: kalter, langsamer, spärlicher Strom in Blau. */
    public static FParticleGaugeStyler cryo() {
        FParticleGaugeStyler s = new FParticleGaugeStyler();
        s.particleCount  = 800;
        s.particleSpeed  = 0.0009;
        s.particleSize   = 1.7;
        s.glowSpread     = 2.6;
        s.glowIntensity  = 0.45;
        s.turbulence     = 0.10;
        s.valueStiffness = 0.075;
        s.valueDamping   = 0.520;
        s.sloshFactor    = 4.0;
        s.coolColor      = new Color(0x2E, 0x6E, 0xD9);
        s.hotColor       = new Color(0xBF, 0xE4, 0xFF);
        s.glowColor      = new Color(0x2E, 0x9E, 0xD9, 110);
        s.meniscusColor  = new Color(0xDC, 0xF2, 0xFF);
        return s;
    }

    /** Neon-Cyberpunk: Magenta nach Cyan, harter Bloom. */
    public static FParticleGaugeStyler neon() {
        FParticleGaugeStyler s = reactor();
        s.coolColor      = new Color(0xFF, 0x2B, 0xD6);
        s.hotColor       = new Color(0x16, 0xF2, 0xE6);
        s.glowColor      = new Color(0xFF, 0x2B, 0xD6, 140);
        s.meniscusColor  = new Color(0xF5, 0xE9, 0xFF);
        s.trackColor     = new Color(0x14, 0x08, 0x1C);
        s.tickColor      = new Color(255, 120, 230, 130);
        s.tickLabelColor = new Color(0xB8, 0x9A, 0xD6);
        s.valueTextColor = new Color(0xF5, 0xE9, 0xFF);
        return s;
    }

    /**
     * Sachlich: wenige Partikel, kein Bloom, kaum Turbulenz &mdash; für dichte
     * Dashboards mit vielen Instrumenten.
     */
    public static FParticleGaugeStyler minimal() {
        FParticleGaugeStyler s = new FParticleGaugeStyler();
        s.particleCount   = 450;
        s.particleSize    = 1.5;
        s.glowEnabled     = false;
        s.glowIntensity   = 0.50;
        s.turbulence      = 0.06;
        s.valueStiffness  = 0.230;
        s.valueDamping    = 0.720;
        s.sloshFactor     = 2.0;
        s.bandThickness   = 16;
        s.majorTicks      = 4;
        s.minorTicksPerMajor = 2;
        s.tickLabelsVisible = false;
        s.zoneRingThickness = 3;
        return s;
    }

    /** Zieht Farben, Geometrie und Easing aus dem globalen {@link FTheme}. */
    public static FParticleGaugeStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FParticleGaugeStyler s = new FParticleGaugeStyler();
        s.trackColor     = FColors.darken(t.getSurface(), 0.35f);
        s.trackRimColor  = FColors.withAlpha(t.getGlassRim(), 0.55f);
        s.coolColor      = t.getPrimary();
        s.hotColor       = FColors.lighten(t.getPrimary(), 0.75f);
        s.glowColor      = t.getGlow();
        s.meniscusColor  = t.getText();
        s.tickColor      = FColors.withAlpha(t.getGlassRim(), 0.70f);
        s.tickLabelColor = t.getTextMuted();
        s.valueTextColor = t.getText();
        s.unitTextColor  = t.getTextMuted();
        s.glassHighlight = t.getGlassHighlight();
        s.shadowColor    = t.getShadow();

        FAnimationConfig a = t.getAnimationConfig();
        s.flowEase = a.hoverEaseIn * 0.35;

        FGeometryConfig g = t.getGeometryConfig();
        s.rimStrokeWidth = g.rimStrokeWidth;
        s.padding        = g.padX + 6;
        return s;
    }

    // ============================================================== apply

    /** Überträgt dieses Preset vollständig auf {@code g}. */
    public void apply(FParticleGauge g) {
        if (g == null) return;

        g.setTrackColor(trackColor);
        g.setTrackRimColor(trackRimColor);
        g.setCoolColor(coolColor);
        g.setHotColor(hotColor);
        g.setGlowColor(glowColor);
        g.setMeniscusColor(meniscusColor);
        g.setTickColor(tickColor);
        g.setTickLabelColor(tickLabelColor);
        g.setValueTextColor(valueTextColor);
        g.setUnitTextColor(unitTextColor);
        g.setGlassHighlight(glassHighlight);
        g.setShadowColor(shadowColor);

        g.setPadding(padding);
        g.setBandThickness(bandThickness);
        g.setTickLength(tickLength);
        g.setTickLabelGap(tickLabelGap);
        g.setMajorTicks(majorTicks);
        g.setMinorTicksPerMajor(minorTicksPerMajor);
        g.setZoneRingThickness(zoneRingThickness);
        g.setZoneRingGap(zoneRingGap);
        g.setRimStrokeWidth(rimStrokeWidth);

        g.setValueStiffness(valueStiffness);
        g.setValueDamping(valueDamping);
        g.setFlowEase(flowEase);
        g.setParticleCount(particleCount);
        g.setParticleSpeed(particleSpeed);
        g.setParticleSize(particleSize);
        g.setGlowSpread(glowSpread);
        g.setGlowIntensity(glowIntensity);
        g.setTurbulence(turbulence);
        g.setEdgeSoftness(edgeSoftness);
        g.setEdgeJitter(edgeJitter);
        g.setSloshFactor(sloshFactor);
        g.setWobbleFreq(wobbleFreq);

        g.setGlowEnabled(glowEnabled);
        g.setTicksVisible(ticksVisible);
        g.setTickLabelsVisible(tickLabelsVisible);
        g.setReadoutVisible(readoutVisible);
        g.setZoneRingVisible(zoneRingVisible);
        g.setTrackVisible(trackVisible);
        g.setMeniscusVisible(meniscusVisible);
    }
}
