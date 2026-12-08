package com.dan.ftuberack;

import java.awt.Color;

/**
 * Aussehens-Preset für {@link FTubeRack}.
 * Kapselt Hintergrundfarbe, Tube-Abstand, Glasdicke, Animations-Flags
 * und Hover-Kipp-Winkel in einem wiederverwendbaren Objekt.
 *
 * <pre>
 *   FTubeRackStyler.showcase().apply(rack);
 * </pre>
 */
public class FTubeRackStyler {

    // ---- Felder ------------------------------------------------------------

    /** Hintergrundfarbe des Ständers (Sockel). */
    public Color  backgroundColor  = new Color(0x12141E);

    /** Farbe des Ständer-Sockels (Balken unter den Gläsern). */
    public Color  rackColor        = new Color(0x1E2232);

    /** Farbe der Ständer-Seitenteile. */
    public Color  rackRimColor     = new Color(0x00B5AD);

    /** Glas-Breite in Pixel. */
    public int    tubeWidth        = 48;

    /** Glas-Höhe in Pixel. */
    public int    tubeHeight       = 180;

    /** Abstand zwischen den Gläsern in Pixel. */
    public int    tubeGap          = 20;

    /** Randabstand links/rechts. */
    public int    padX             = 24;

    /** Randabstand oben/unten. */
    public int    padY             = 20;

    /** Sockel-Höhe unter den Gläsern. */
    public int    rackBaseHeight   = 18;

    /** Maximaler Kipp-Winkel in Grad beim Hover. */
    public double tiltAngleDeg     = 7.0;

    /** Überschwing-Faktor (0.0 = kein Overshoot). */
    public double overshootFactor  = 0.10;

    /** Wellensimulations-Segmente (höher = glattere Kurve, mehr CPU). */
    public int    waveSamples      = 60;

    /** Blasen-Simulation aktiv. */
    public boolean bubblesEnabled  = true;

    /** Schaumkrone aktiv. */
    public boolean foamEnabled     = true;

    /** Hover-Tilt aktiv. */
    public boolean tiltEnabled     = true;

    /** Wert-Label unterhalb des Glases anzeigen. */
    public boolean labelVisible    = true;

    public FTubeRackStyler() {}

    /** Wendet alle Properties auf {@code rack} an. */
    public void apply(FTubeRack rack) {
        rack.setBackgroundColor(backgroundColor);
        rack.setRackColor(rackColor);
        rack.setRackRimColor(rackRimColor);
        rack.setTubeWidth(tubeWidth);
        rack.setTubeHeight(tubeHeight);
        rack.setTubeGap(tubeGap);
        rack.setPadX(padX);
        rack.setPadY(padY);
        rack.setRackBaseHeight(rackBaseHeight);
        rack.setTiltAngleDeg(tiltAngleDeg);
        rack.setOvershootFactor(overshootFactor);
        rack.setWaveSamples(waveSamples);
        rack.setBubblesEnabled(bubblesEnabled);
        rack.setFoamEnabled(foamEnabled);
        rack.setTiltEnabled(tiltEnabled);
        rack.setLabelVisible(labelVisible);
    }

    // ---- Statische Presets -------------------------------------------------

    /** Standard Laboratory-Dark-Preset (Türkis/Weinrot). */
    public static FTubeRackStyler laboratoryDark() {
        return new FTubeRackStyler();  // Defaults passen zum Theme
    }

    /** Kompaktes Preset für Dashboards mit vielen Gläsern. */
    public static FTubeRackStyler compact() {
        FTubeRackStyler s = new FTubeRackStyler();
        s.tubeWidth   = 32;
        s.tubeHeight  = 120;
        s.tubeGap     = 12;
        s.padX        = 16;
        s.padY        = 12;
        s.rackBaseHeight = 12;
        s.tiltAngleDeg   = 5.0;
        s.waveSamples    = 40;
        return s;
    }

    /** Großes Showcase-Preset — maximale Sichtbarkeit aller Effekte. */
    public static FTubeRackStyler showcase() {
        FTubeRackStyler s = new FTubeRackStyler();
        s.tubeWidth      = 60;
        s.tubeHeight     = 220;
        s.tubeGap        = 28;
        s.padX           = 30;
        s.padY           = 24;
        s.rackBaseHeight = 22;
        s.tiltAngleDeg   = 9.0;
        s.overshootFactor = 0.13;
        s.waveSamples     = 80;
        return s;
    }

    /** Readonly-Preset — keine Hover-Effekte, keine Blasen, ruhige Wellen. */
    public static FTubeRackStyler readOnly() {
        FTubeRackStyler s = new FTubeRackStyler();
        s.tiltEnabled   = false;
        s.bubblesEnabled = false;
        s.overshootFactor = 0.0;
        return s;
    }
}
