package com.dan.fpendulumwave;

/**
 * Styler für {@link FPendulumWave} — kapselt wiederverwendbare Aussehens- und
 * Timing-Presets.
 * <p>
 * Kombiniert ein {@link FPendulumWavePreset} (Farben) mit Pendelanzahl,
 * Zyklus- und Darstellungsparametern zu einem kompletten Charakter. Die
 * Komponente bleibt schlank. Als JavaBean nutzbar (no-arg Konstruktor + public
 * Felder).
 *
 * @author com.dan
 */
public final class FPendulumWaveStyler {

    public FPendulumWavePreset preset = FPendulumWavePreset.LABORATORY_DARK;
    public int     pendulumCount   = 15;
    public double  cycleSeconds    = 30.0;
    public int     baseOscillations = 40;
    public double  amplitudeDeg    = 26.0;
    public double  timeScale       = 1.0;
    public float   ballRadiusScale = 1.0f;
    public float   ballShine       = 1.0f;
    public float   rimStrokeWidth  = 1.4f;
    public boolean stringsVisible  = true;
    public boolean pivotBarVisible = true;
    public boolean glowTrails      = true;
    public boolean phaseLabelVisible = false;

    public FPendulumWaveStyler() { }

    /** Wendet alle Preset-Werte auf die Komponente an. */
    public void apply(FPendulumWave wave) {
        // erst Timing/Anzahl (rechnet Frequenzen), dann Rest
        wave.setPendulumCount(pendulumCount);
        wave.setCycleSeconds(cycleSeconds);
        wave.setBaseOscillations(baseOscillations);
        wave.setPreset(preset);
        wave.setAmplitudeDeg(amplitudeDeg);
        wave.setTimeScale(timeScale);
        wave.setBallRadiusScale(ballRadiusScale);
        wave.setBallShine(ballShine);
        wave.setRimStrokeWidth(rimStrokeWidth);
        wave.setStringsVisible(stringsVisible);
        wave.setPivotBarVisible(pivotBarVisible);
        wave.setGlowTrails(glowTrails);
        wave.setPhaseLabelVisible(phaseLabelVisible);
        wave.restart();
    }

    /** Erzeugt eine gestylte FPendulumWave in einem Schritt. */
    public FPendulumWave build() {
        FPendulumWave w = new FPendulumWave();
        apply(w);
        return w;
    }

    // ── Factory-Presets ─────────────────────────────────────────────────

    /** Standard: 15 Türkis→Weinrot-Pendel, 30-s-Zyklus. */
    public static FPendulumWaveStyler laboratory() {
        return new FPendulumWaveStyler();
    }

    /** Klassische Physik-Demo: viele Pendel, Regenbogen, Zyklusanzeige. */
    public static FPendulumWaveStyler classicSpectrum() {
        FPendulumWaveStyler s = new FPendulumWaveStyler();
        s.preset            = FPendulumWavePreset.SPECTRUM;
        s.pendulumCount     = 24;
        s.cycleSeconds      = 60.0;
        s.baseOscillations  = 51;           // typischer Aufbau (51..74 Schwingungen)
        s.phaseLabelVisible = true;
        s.ballRadiusScale   = 0.9f;
        return s;
    }

    /** Neon-Cyberpunk: kräftiges Leuchten, kürzerer Zyklus, mehr Puls. */
    public static FPendulumWaveStyler cyberpunk() {
        FPendulumWaveStyler s = new FPendulumWaveStyler();
        s.preset          = FPendulumWavePreset.NEON_CYBERPUNK;
        s.pendulumCount   = 18;
        s.cycleSeconds    = 20.0;
        s.baseOscillations = 30;
        s.amplitudeDeg    = 30.0;
        s.ballShine       = 1.5f;
        s.rimStrokeWidth  = 1.8f;
        return s;
    }

    /** Sonnenuntergang: wenige große Kugeln, langsam und meditativ. */
    public static FPendulumWaveStyler sunset() {
        FPendulumWaveStyler s = new FPendulumWaveStyler();
        s.preset           = FPendulumWavePreset.SUNSET;
        s.pendulumCount    = 12;
        s.cycleSeconds     = 45.0;
        s.baseOscillations = 24;
        s.amplitudeDeg     = 22.0;
        s.ballRadiusScale  = 1.25f;
        s.timeScale        = 0.85;
        return s;
    }

    /** Schnelle Vorschau: Zeitraffer, damit der ganze Zyklus rasch sichtbar wird. */
    public static FPendulumWaveStyler fastPreview() {
        FPendulumWaveStyler s = new FPendulumWaveStyler();
        s.preset            = FPendulumWavePreset.DEEP_OCEAN;
        s.pendulumCount     = 15;
        s.cycleSeconds      = 30.0;
        s.baseOscillations  = 40;
        s.timeScale         = 4.0;          // 4× Zeitraffer
        s.phaseLabelVisible = true;
        return s;
    }
}
