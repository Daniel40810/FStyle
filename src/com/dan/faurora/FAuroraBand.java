package com.dan.faurora;

import java.awt.Color;

/**
 * Ein einzelner Aurora-Lichtvorhang.
 * <p>
 * Hält die Parameter, die einen wehenden Vorhang beschreiben: Grundfarbe,
 * horizontale Lage, Höhe, Wellenphasen und Geschwindigkeit. Die tatsächliche
 * Form entsteht in {@link FAurora} durch Überlagerung mehrerer Sinuswellen
 * (siehe {@code waveShape}). Reine Datenhaltung — kein Painting, keine Timer.
 *
 * @author com.dan
 */
public class FAuroraBand {

    /** Grundfarbe des Vorhangs (unten intensiv, oben ausblendend). */
    public Color color;

    /** Horizontale Mittenlage 0..1 (Anteil der Breite). */
    public float centerX;

    /** Breite des Vorhangs 0..1 (Anteil der Komponentenbreite). */
    public float width;

    /** Vertikale Höhe 0..1 (Anteil der Komponentenhöhe, von oben). */
    public float height;

    /** Vertikaler Startpunkt 0..1 (0 = oben). */
    public float topOffset;

    /** Aktuelle Wellenphase (rad) — läuft im Timer weiter. */
    public float phase;

    /** Phasen-Zuwachs pro Frame (rad) — Wehgeschwindigkeit. */
    public float phaseSpeed;

    /** Frequenz der Hauptwelle (Wellen über die Breite). */
    public float frequency;

    /** Amplitude der horizontalen Auslenkung 0..1. */
    public float amplitude;

    /** Momentane Helligkeit 0..1 (pulsiert). */
    public float brightness;

    /** Ziel-Helligkeit für weiches Pulsieren. */
    public float brightnessTarget;

    /** Sekundäre Phase für zweite Oberwelle. */
    public float phase2;

    /** Geschwindigkeit der zweiten Oberwelle. */
    public float phase2Speed;

    public FAuroraBand() {
        this.brightness = 0.6f;
        this.brightnessTarget = 0.8f;
    }

    /**
     * Horizontale Auslenkung an einer vertikalen Position {@code v} (0=oben..1=unten).
     * Überlagert zwei Sinuswellen für organisch-nicht-periodische Bewegung.
     * Die Auslenkung wächst nach unten (Vorhang „hängt" und schwingt am Fuß stärker).
     *
     * @param v          vertikale Position 0..1 innerhalb des Vorhangs
     * @param windOffset zusätzlicher Wind-Versatz (Maus-Einfluss)
     * @return horizontale Auslenkung in normierten Einheiten (× Breite anwenden)
     */
    public float sway(float v, float windOffset) {
        double main = Math.sin(v * frequency * Math.PI + phase);
        double over = Math.sin(v * frequency * 0.6 * Math.PI + phase2) * 0.4;
        float envelope = 0.35f + v * 0.65f;   // unten stärker
        return (float) ((main + over) * amplitude * envelope) + windOffset * v;
    }
}
