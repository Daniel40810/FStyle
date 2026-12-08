package com.dan.forbitselect;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FOrbitSelect}.
 *
 * <p>Setzt in einem Aufruf ({@link #apply(FOrbitSelect)}) alle Farb-, Glow- und
 * Geometrie-Properties einer Instanz. Der Styler mutiert kein Model und startet
 * keine Timer &mdash; er setzt ausschließlich Properties.</p>
 *
 * <pre>{@code
 * FOrbitSelectStyler.plasma().apply(orbitSelect);
 * }</pre>
 *
 * @author com.dan
 */
public class FOrbitSelectStyler {

    // ---- Farben ----------------------------------------------------------
    /** Farbe des Kerns (Nukleus) im Zentrum. */
    public Color nucleusColor  = new Color(0x8B, 0x00, 0x24);
    /** Grundfarbe der Elektronen ohne Eigenfarbe. */
    public Color electronColor = new Color(0x00, 0xB5, 0xAD);
    /** Farbe der Bahnlinien. */
    public Color trackColor    = new Color(0x7A, 0xE8, 0xE0);
    /** Farbe des additiven Blooms. */
    public Color glowColor     = new Color(0x00, 0xE5, 0xD0);
    /** Farbe des Energieblitzes beim Einfangen. */
    public Color captureColor  = new Color(0xFF, 0xD9, 0x6B);
    /** Abdunkelung des Hintergrunds hinter der Orbitalansicht. */
    public Color veilColor     = new Color(0x05, 0x0A, 0x10);

    // ---- Geometrie -------------------------------------------------------
    /** Außenradius der äußersten Bahn in px. */
    public int   orbitRadius    = 190;
    /** Basisradius eines Elektrons in px. */
    public int   particleRadius = 11;
    /** Strichbreite der Bahnlinien. */
    public float trackStroke    = 1.4f;
    /** Radius des Kerns in px. */
    public int   nucleusRadius  = 22;

    // ---- Intensitäten ----------------------------------------------------
    /** Maximale Deckkraft des Schleiers, 0..1. */
    public float veilAlpha    = 0.80f;
    /** Deckkraft der Bahnlinien in der vorderen Hälfte, 0..1. */
    public float trackAlpha   = 0.42f;
    /** Bloom-Stärke, 0..1. */
    public float bloomAlpha   = 0.85f;
    /** Länge der Kometenschweife in Radiant; 0 schaltet sie ab. */
    public double trailLength = 0.55;

    // ---- Verhalten -------------------------------------------------------
    /** Globaler Tempofaktor der Rotation. */
    public double spinFactor  = 1.0;
    /** Additives Leuchten aktiv. */
    public boolean bloom      = true;
    /** Kern im Zentrum zeichnen. */
    public boolean nucleus    = true;
    /** Schweife zeichnen. */
    public boolean trails     = true;
    /** Beschriftungs-Chip beim Überfliegen einblenden. */
    public boolean hoverChip  = true;
    /** Alle Beschriftungen dauerhaft anzeigen (statt nur beim Hover). */
    public boolean alwaysLabels = false;
    /** Tippen filtert die Elemente live. */
    public boolean typeAhead  = true;

    public FOrbitSelectStyler() { }

    // ============================================================ Presets

    /** Laboratory-Dark-Standard: Türkis-Elektronen, weinroter Kern. */
    public static FOrbitSelectStyler defaults() {
        return new FOrbitSelectStyler();
    }

    /** Bezieht Nukleus-, Elektronen- und Glow-Farbe aus dem globalen {@link FTheme}. */
    public static FOrbitSelectStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FOrbitSelectStyler s = new FOrbitSelectStyler();
        s.nucleusColor  = t.getAccent();
        s.electronColor = t.getPrimary();
        s.trackColor    = FColors.lighten(t.getPrimary(), 0.35f);
        s.glowColor     = t.getGlow();
        s.veilColor     = t.getBackground();
        return s;
    }

    /** Heiß, hell, energiereich &mdash; starkes Bloom und lange Schweife. */
    public static FOrbitSelectStyler plasma() {
        FOrbitSelectStyler s = new FOrbitSelectStyler();
        s.nucleusColor  = new Color(0xFF, 0x4E, 0x2A);
        s.electronColor = new Color(0x4F, 0xC3, 0xFF);
        s.trackColor    = new Color(0x9C, 0xE0, 0xFF);
        s.glowColor     = new Color(0x66, 0xD9, 0xFF);
        s.captureColor  = new Color(0xFF, 0xF0, 0xB0);
        s.bloomAlpha    = 1.0f;
        s.trailLength   = 0.95;
        s.spinFactor    = 1.25;
        s.particleRadius = 12;
        return s;
    }

    /** Ruhig und sachlich: kein Bloom, kurze Schweife, gedämpfte Bahnen. */
    public static FOrbitSelectStyler calm() {
        FOrbitSelectStyler s = new FOrbitSelectStyler();
        s.bloom       = false;
        s.trailLength = 0.22;
        s.trackAlpha  = 0.26f;
        s.spinFactor  = 0.55;
        s.veilAlpha   = 0.68f;
        return s;
    }

    /** Reduziert: keine Schweife, kein Kern, permanente Beschriftungen. */
    public static FOrbitSelectStyler minimal() {
        FOrbitSelectStyler s = new FOrbitSelectStyler();
        s.bloom        = false;
        s.trails       = false;
        s.nucleus      = false;
        s.alwaysLabels = true;
        s.trackAlpha   = 0.20f;
        s.spinFactor   = 0.35;
        s.particleRadius = 9;
        return s;
    }

    /** Groß und verspielt: weiter Radius, dicke Partikel, schnelle Rotation. */
    public static FOrbitSelectStyler playful() {
        FOrbitSelectStyler s = new FOrbitSelectStyler();
        s.orbitRadius    = 240;
        s.particleRadius = 14;
        s.nucleusRadius  = 26;
        s.trailLength    = 0.85;
        s.spinFactor     = 1.45;
        s.bloomAlpha     = 1.0f;
        return s;
    }

    // ============================================================ Anwenden

    /** Überträgt alle Werte auf {@code c}. */
    public void apply(FOrbitSelect c) {
        if (c == null) return;
        c.setNucleusColor(nucleusColor);
        c.setElectronColor(electronColor);
        c.setTrackColor(trackColor);
        c.setGlowColor(glowColor);
        c.setCaptureColor(captureColor);
        c.setVeilColor(veilColor);

        c.setOrbitRadius(orbitRadius);
        c.setParticleRadius(particleRadius);
        c.setTrackStroke(trackStroke);
        c.setNucleusRadius(nucleusRadius);

        c.setVeilAlpha(veilAlpha);
        c.setTrackAlpha(trackAlpha);
        c.setBloomAlpha(bloomAlpha);
        c.setTrailLength(trailLength);

        c.setSpinFactor(spinFactor);
        c.setBloomEnabled(bloom);
        c.setNucleusVisible(nucleus);
        c.setTrailsVisible(trails);
        c.setHoverChipVisible(hoverChip);
        c.setAlwaysShowLabels(alwaysLabels);
        c.setTypeAheadEnabled(typeAhead);
    }

    /** Tiefe Kopie. */
    public FOrbitSelectStyler copy() {
        FOrbitSelectStyler s = new FOrbitSelectStyler();
        s.nucleusColor = nucleusColor;
        s.electronColor = electronColor;
        s.trackColor = trackColor;
        s.glowColor = glowColor;
        s.captureColor = captureColor;
        s.veilColor = veilColor;
        s.orbitRadius = orbitRadius;
        s.particleRadius = particleRadius;
        s.trackStroke = trackStroke;
        s.nucleusRadius = nucleusRadius;
        s.veilAlpha = veilAlpha;
        s.trackAlpha = trackAlpha;
        s.bloomAlpha = bloomAlpha;
        s.trailLength = trailLength;
        s.spinFactor = spinFactor;
        s.bloom = bloom;
        s.nucleus = nucleus;
        s.trails = trails;
        s.hoverChip = hoverChip;
        s.alwaysLabels = alwaysLabels;
        s.typeAhead = typeAhead;
        return s;
    }
}
