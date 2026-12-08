package com.dan.fmobiletree;

import java.awt.Color;

/**
 * Aussehens-Preset für {@link FMobileTree}.
 *
 * <pre>
 *   FMobileTreeStyler.showcase().apply(tree);
 * </pre>
 */
public class FMobileTreeStyler {

    // ---- Felder ------------------------------------------------------------

    /** Hintergrundfarbe. */
    public Color  backgroundColor  = new Color(0x12141E);

    /** Aufhängepunkt-Farbe (oberer Anker). */
    public Color  anchorColor      = new Color(0x00B5AD);

    /** Balkenfarbe. */
    public Color  beamColor        = new Color(0x1E2B3C);

    /** Balken-Randfarbe (Metallic-Glanz). */
    public Color  beamRimColor     = new Color(0x00B5AD);

    /** Fadenstärke (Aufhängefäden). */
    public float  threadWidth      = 0.9f;

    /** Fadenfarbe. */
    public Color  threadColor      = new Color(0x334455);

    /** Knotenradius (Blätter). */
    public int    leafRadius        = 14;

    /** Knotenradius (innere Knoten). */
    public int    innerRadius       = 18;

    /** Balkendicke in Pixel. */
    public int    beamThickness     = 7;

    /** Balkenlänge-Skalierung (Basiswert, wird durch Gewicht moduliert). */
    public double beamLengthScale   = 1.0;

    /** Vertikaler Abstand zwischen Ebenen. */
    public int    levelSpacing      = 95;

    /** Maximale Balken-Halbbreite (px). */
    public int    maxBeamHalf       = 130;

    /** Minimale Balken-Halbbreite (px). */
    public int    minBeamHalf       = 28;

    /** Torsions-Federkonstante für Pendeln. */
    public double torsionStiffness  = 0.055;

    /** Dämpfung des Torsionspendels. */
    public double torsionDamping    = 0.88;

    /** Aufklapp-Luftzug-Amplitude (rad). */
    public double expandImpulse     = 0.14;

    /** Glow-Schichten bei Hover. */
    public int    glowLayers        = 5;

    /** Label-Schriftgröße. */
    public float  labelFontSize     = 11f;

    /** Wert-Label unterhalb des Knotens anzeigen. */
    public boolean showValues       = true;

    /** Verbindungslinien als Kurven (QuadCurve) statt Geraden. */
    public boolean curvedThreads    = true;

    public FMobileTreeStyler() {}

    public void apply(FMobileTree t) {
        t.setBackgroundColor(backgroundColor);
        t.setAnchorColor(anchorColor);
        t.setBeamColor(beamColor);
        t.setBeamRimColor(beamRimColor);
        t.setThreadWidth(threadWidth);
        t.setThreadColor(threadColor);
        t.setLeafRadius(leafRadius);
        t.setInnerRadius(innerRadius);
        t.setBeamThickness(beamThickness);
        t.setBeamLengthScale(beamLengthScale);
        t.setLevelSpacing(levelSpacing);
        t.setMaxBeamHalf(maxBeamHalf);
        t.setMinBeamHalf(minBeamHalf);
        t.setTorsionStiffness(torsionStiffness);
        t.setTorsionDamping(torsionDamping);
        t.setExpandImpulse(expandImpulse);
        t.setGlowLayers(glowLayers);
        t.setLabelFontSize(labelFontSize);
        t.setShowValues(showValues);
        t.setCurvedThreads(curvedThreads);
    }

    // ---- Statische Presets -------------------------------------------------

    /** Standard Laboratory-Dark. */
    public static FMobileTreeStyler laboratoryDark() {
        return new FMobileTreeStyler();
    }

    /** Showcase — große Knoten, lange Balken, viel Schwung. */
    public static FMobileTreeStyler showcase() {
        FMobileTreeStyler s = new FMobileTreeStyler();
        s.leafRadius        = 18;
        s.innerRadius       = 22;
        s.beamThickness     = 8;
        s.levelSpacing      = 110;
        s.maxBeamHalf       = 155;
        s.expandImpulse     = 0.18;
        s.glowLayers        = 7;
        s.torsionStiffness  = 0.048;
        s.torsionDamping    = 0.87;
        return s;
    }

    /** Kompakt — kleine Knoten, enge Balken. */
    public static FMobileTreeStyler compact() {
        FMobileTreeStyler s = new FMobileTreeStyler();
        s.leafRadius    = 10;
        s.innerRadius   = 13;
        s.beamThickness = 5;
        s.levelSpacing  = 72;
        s.maxBeamHalf   = 90;
        s.minBeamHalf   = 20;
        s.glowLayers    = 3;
        s.threadWidth   = 0.7f;
        return s;
    }

    /** Symmetrisch — alle Balken gleich lang (Hebelgesetz deaktiviert). */
    public static FMobileTreeStyler symmetric() {
        FMobileTreeStyler s = new FMobileTreeStyler();
        s.beamLengthScale = 0.0; // Gewichte ignorieren → alle Seiten gleich lang
        return s;
    }

    /** Starr — fast keine Pendel-Bewegung. */
    public static FMobileTreeStyler rigid() {
        FMobileTreeStyler s = new FMobileTreeStyler();
        s.torsionStiffness = 0.25;
        s.torsionDamping   = 0.75;
        s.expandImpulse    = 0.04;
        return s;
    }
}
