package com.dan.fcradle;

/**
 * Styler für {@link FNewtonCradle} — kapselt wiederverwendbare Aussehens- und
 * Physik-Presets.
 * <p>
 * Kombiniert ein {@link FCradlePreset} (Farben) mit passenden Physik- und
 * Darstellungsparametern zu einem kompletten Charakter. Die Komponente selbst
 * bleibt schlank. Als JavaBean nutzbar (no-arg Konstruktor + public Felder).
 *
 * @author com.dan
 */
public final class FNewtonCradleStyler {

    public FCradlePreset preset      = FCradlePreset.LABORATORY_DARK;
    public int     ballCount         = 5;
    public double  gravity           = 2000.0;
    public double  damping           = 0.99995;
    public double  restitution       = 0.999;
    public float   ballShine         = 1.0f;
    public float   rimStrokeWidth    = 1.6f;
    public boolean rigVisible        = true;
    public boolean shadowsVisible    = true;
    public boolean impactEffects     = true;
    public boolean energyMeterVisible = false;

    public FNewtonCradleStyler() { }

    /** Wendet alle Preset-Werte auf die Komponente an. */
    public void apply(FNewtonCradle cradle) {
        cradle.setBallCountProperty(ballCount);
        cradle.setPreset(preset);
        cradle.setGravity(gravity);
        cradle.setDamping(damping);
        cradle.setRestitution(restitution);
        cradle.setBallShine(ballShine);
        cradle.setRimStrokeWidth(rimStrokeWidth);
        cradle.setRigVisible(rigVisible);
        cradle.setShadowsVisible(shadowsVisible);
        cradle.setImpactEffects(impactEffects);
        cradle.setEnergyMeterVisible(energyMeterVisible);
    }

    /** Erzeugt ein gestyltes FNewtonCradle in einem Schritt. */
    public FNewtonCradle build() {
        FNewtonCradle c = new FNewtonCradle();
        apply(c);
        return c;
    }

    // ── Factory-Presets ─────────────────────────────────────────────────

    /** Standard: fünf Türkis/Weinrot-Glaskugeln, nahezu verlustfrei. */
    public static FNewtonCradleStyler laboratory() {
        return new FNewtonCradleStyler();
    }

    /** Klassisches Schreibtisch-Spielzeug: polierter Stahl, ruhiges Schwingen. */
    public static FNewtonCradleStyler desktopToy() {
        FNewtonCradleStyler s = new FNewtonCradleStyler();
        s.preset      = FCradlePreset.CHROME;
        s.ballCount   = 5;
        s.gravity     = 1800.0;
        s.damping     = 0.99992;
        s.restitution = 0.995;
        s.ballShine   = 1.35f;
        return s;
    }

    /** Grelles Neon: sieben Kugeln, starke Aufprall-Blitze, Energieanzeige an. */
    public static FNewtonCradleStyler cyberpunk() {
        FNewtonCradleStyler s = new FNewtonCradleStyler();
        s.preset             = FCradlePreset.NEON_CYBERPUNK;
        s.ballCount          = 7;
        s.gravity            = 2400.0;
        s.ballShine          = 1.5f;
        s.rimStrokeWidth     = 2.0f;
        s.energyMeterVisible = true;
        return s;
    }

    /** Schwere Messingkugeln: träges Pendeln, spürbarer Energieverlust. */
    public static FNewtonCradleStyler heavyBrass() {
        FNewtonCradleStyler s = new FNewtonCradleStyler();
        s.preset      = FCradlePreset.SOLAR_BRASS;
        s.ballCount   = 5;
        s.gravity     = 1200.0;         // langsameres Schwingen
        s.damping     = 0.9998;         // spürbare, aber gemächliche Reibung
        s.restitution = 0.992;
        s.ballShine   = 0.85f;
        return s;
    }

    /** Physik-Demonstration: ideal elastisch, keine Reibung, Energieanzeige an. */
    public static FNewtonCradleStyler idealPhysics() {
        FNewtonCradleStyler s = new FNewtonCradleStyler();
        s.preset             = FCradlePreset.DEEP_OCEAN;
        s.ballCount          = 5;
        s.damping            = 1.0;     // keine Luftreibung
        s.restitution        = 1.0;     // ideal elastischer Stoß
        s.energyMeterVisible = true;
        return s;
    }
}
