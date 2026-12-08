package com.dan.fcarouseldial;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FCarouselDial}.
 *
 * <p>Setzt in einem Aufruf ({@link #apply(FCarouselDial)}) alle Farb-, Glow-,
 * Geometrie- und Fahrverhalten-Properties einer Instanz. Der Styler mutiert kein
 * Model und startet keine Timer.</p>
 *
 * <pre>{@code
 * FCarouselDialStyler.precision().apply(dial);
 * }</pre>
 *
 * @author com.dan
 */
public class FCarouselDialStyler {

    // ---- Farben ----------------------------------------------------------
    /** Farbe des Lichtstrahls auf der aktiven Position. */
    public Color beamColor   = new Color(0xEA, 0xFB, 0xFF);
    /** Farbe des additiven Blooms. */
    public Color glowColor   = new Color(0x00, 0xE5, 0xD0);
    /** Farbe der Tick-Marken und der Skalenbeschriftung. */
    public Color tickColor   = new Color(0x7A, 0xE8, 0xE0);
    /** Farbe des Auswahlmarkers und des Rast-Blitzes. */
    public Color lockColor   = new Color(0xFF, 0xD9, 0x6B);
    /** Farbe des Scheibenkörpers. */
    public Color plateColor  = new Color(0x14, 0x22, 0x2E);
    /** Farbe des Glasrings über der Scheibe. */
    public Color glassColor  = new Color(0xB4, 0xDC, 0xFF);
    /** Abdunkelung des Hintergrunds hinter dem Zifferblatt. */
    public Color veilColor   = new Color(0x05, 0x0A, 0x10);

    // ---- Geometrie -------------------------------------------------------
    /** Radius der Scheibe in px. */
    public int dialRadius    = 210;
    /** Länge einer Hauptmarke in px. */
    public int majorTick     = 20;
    /** Länge einer Nebenmarke in px. */
    public int minorTick     = 10;
    /** Radius der Nabe in der Scheibenmitte. */
    public int hubRadius     = 54;
    /** Eckenradius der Kammer. */
    public int panelArc      = 20;
    /** Strichbreite der Marken. */
    public float tickStroke  = 2.0f;

    // ---- Intensitäten ----------------------------------------------------
    /** Maximale Deckkraft des Schleiers, 0..1. */
    public float veilAlpha   = 0.82f;
    /** Bloom-Stärke, 0..1. */
    public float bloomAlpha  = 0.82f;
    /** Deckkraft des Glasrings, 0..1. */
    public float glassAlpha  = 0.18f;
    /** Restdeckkraft herausgefilterter Positionen, 0..1. */
    public float dimAlpha    = 0.14f;
    /** Tiefenwirkung: wie stark entfernte Positionen schrumpfen, 0..1. */
    public float depthAmount = 0.55f;

    // ---- Verhalten -------------------------------------------------------
    /** Farbgebung der Positionen. */
    public FDialTint tint = FDialTint.INSTRUMENT;
    /** Bauform des Zifferblatts. */
    public FDialMode mode = FDialMode.ROTARY;
    /** Reibung beim Auslaufen, 0.80&ndash;0.99; kleiner = bremst schneller. */
    public double friction   = 0.935;
    /** Steifigkeit der Rastfeder, 0.02&ndash;0.40. */
    public double detentGrip = 0.16;
    /** Winkel pro Mausrad-Rastung, in Vielfachen des Positionsabstands. */
    public double wheelStep  = 1.0;
    /** Additives Leuchten aktiv. */
    public boolean bloom       = true;
    /** Lichtstrahl auf der aktiven Position zeichnen. */
    public boolean beam        = true;
    /** Skalenbeschriftung an den Hauptmarken zeichnen. */
    public boolean scaleLabels = true;
    /** Nabe mit großem Wert in der Mitte zeichnen. */
    public boolean hub         = true;
    /** Fühlbares Ticken durch kurzes Aufblitzen der passierten Marke. */
    public boolean tickFlash   = true;
    /** Tippen filtert die Positionen live. */
    public boolean typeAhead   = true;

    public FCarouselDialStyler() { }

    // ============================================================ Presets

    /** Laboratory-Dark-Standard: Rundskala, Messgerätfarben. */
    public static FCarouselDialStyler defaults() {
        return new FCarouselDialStyler();
    }

    /** Bezieht Tick-, Glow- und Lock-Farbe aus dem globalen {@link FTheme}. */
    public static FCarouselDialStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FCarouselDialStyler s = new FCarouselDialStyler();
        s.tickColor = FColors.lighten(t.getPrimary(), 0.35f);
        s.glowColor = t.getGlow();
        s.lockColor = t.getAccent();
        s.veilColor = t.getBackground();
        s.plateColor = FColors.darken(t.getSurface(), 0.30f);
        s.tint = FDialTint.HOUSE;
        return s;
    }

    /** Präzisionsschalter: strenge Rastung, wenig Auslauf, feine Marken. */
    public static FCarouselDialStyler precision() {
        FCarouselDialStyler s = new FCarouselDialStyler();
        s.friction    = 0.86;
        s.detentGrip  = 0.26;
        s.tickStroke  = 1.6f;
        s.majorTick   = 24;
        s.minorTick   = 11;
        s.depthAmount = 0.45f;
        s.bloomAlpha  = 0.62f;
        return s;
    }

    /** Schwungrad: lange Auslaufzeit, weiche Rastung, großer Radius. */
    public static FCarouselDialStyler flywheel() {
        FCarouselDialStyler s = new FCarouselDialStyler();
        s.friction    = 0.975;
        s.detentGrip  = 0.10;
        s.dialRadius  = 250;
        s.depthAmount = 0.68f;
        s.bloomAlpha  = 1.0f;
        return s;
    }

    /** Messgerät mit Anschlag: Segmentskala, Bernsteinlicht. */
    public static FCarouselDialStyler gauge() {
        FCarouselDialStyler s = new FCarouselDialStyler();
        s.mode       = FDialMode.GAUGE;
        s.tint       = FDialTint.AMBER;
        s.beamColor  = new Color(0xFF, 0xD0, 0x80);
        s.glowColor  = new Color(0xF0, 0xB8, 0x44);
        s.tickColor  = new Color(0xE8, 0xC0, 0x84);
        s.lockColor  = new Color(0xFF, 0xF2, 0xD0);
        s.friction   = 0.90;
        s.detentGrip = 0.20;
        return s;
    }

    /** Trommel: schmaler Ausschnitt, starke Tiefenwirkung, Phosphorgrün. */
    public static FCarouselDialStyler drum() {
        FCarouselDialStyler s = new FCarouselDialStyler();
        s.mode        = FDialMode.DRUM;
        s.tint        = FDialTint.PHOSPHOR;
        s.beamColor   = new Color(0xB4, 0xFF, 0xB0);
        s.glowColor   = new Color(0x2E, 0xB8, 0x44);
        s.tickColor   = new Color(0x9C, 0xE0, 0x9C);
        s.depthAmount = 0.80f;
        s.dialRadius  = 230;
        s.hubRadius   = 44;
        return s;
    }

    /** Reduziert: kein Bloom, kein Strahl, keine Nabe, harte Rastung. */
    public static FCarouselDialStyler minimal() {
        FCarouselDialStyler s = new FCarouselDialStyler();
        s.tint        = FDialTint.MONO;
        s.bloom       = false;
        s.beam        = false;
        s.hub         = false;
        s.tickFlash   = false;
        s.friction    = 0.78;
        s.detentGrip  = 0.34;
        s.depthAmount = 0.30f;
        s.glassAlpha  = 0.10f;
        s.dialRadius  = 180;
        return s;
    }

    // ============================================================ Anwenden

    /** Überträgt alle Werte auf {@code c}. */
    public void apply(FCarouselDial c) {
        if (c == null) return;
        c.setBeamColor(beamColor);
        c.setGlowColor(glowColor);
        c.setTickColor(tickColor);
        c.setLockColor(lockColor);
        c.setPlateColor(plateColor);
        c.setGlassColor(glassColor);
        c.setVeilColor(veilColor);

        c.setDialRadius(dialRadius);
        c.setMajorTick(majorTick);
        c.setMinorTick(minorTick);
        c.setHubRadius(hubRadius);
        c.setPanelArc(panelArc);
        c.setTickStroke(tickStroke);

        c.setVeilAlpha(veilAlpha);
        c.setBloomAlpha(bloomAlpha);
        c.setGlassAlpha(glassAlpha);
        c.setDimAlpha(dimAlpha);
        c.setDepthAmount(depthAmount);

        c.setTint(tint);
        c.setMode(mode);
        c.setFriction(friction);
        c.setDetentGrip(detentGrip);
        c.setWheelStep(wheelStep);
        c.setBloomEnabled(bloom);
        c.setBeamVisible(beam);
        c.setScaleLabelsVisible(scaleLabels);
        c.setHubVisible(hub);
        c.setTickFlashEnabled(tickFlash);
        c.setTypeAheadEnabled(typeAhead);
    }

    /** Tiefe Kopie. */
    public FCarouselDialStyler copy() {
        FCarouselDialStyler s = new FCarouselDialStyler();
        s.beamColor = beamColor;
        s.glowColor = glowColor;
        s.tickColor = tickColor;
        s.lockColor = lockColor;
        s.plateColor = plateColor;
        s.glassColor = glassColor;
        s.veilColor = veilColor;
        s.dialRadius = dialRadius;
        s.majorTick = majorTick;
        s.minorTick = minorTick;
        s.hubRadius = hubRadius;
        s.panelArc = panelArc;
        s.tickStroke = tickStroke;
        s.veilAlpha = veilAlpha;
        s.bloomAlpha = bloomAlpha;
        s.glassAlpha = glassAlpha;
        s.dimAlpha = dimAlpha;
        s.depthAmount = depthAmount;
        s.tint = tint;
        s.mode = mode;
        s.friction = friction;
        s.detentGrip = detentGrip;
        s.wheelStep = wheelStep;
        s.bloom = bloom;
        s.beam = beam;
        s.scaleLabels = scaleLabels;
        s.hub = hub;
        s.tickFlash = tickFlash;
        s.typeAhead = typeAhead;
        return s;
    }
}
