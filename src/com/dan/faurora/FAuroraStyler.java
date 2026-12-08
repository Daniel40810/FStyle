package com.dan.faurora;

/**
 * Styler für {@link FAurora} — kapselt wiederverwendbare Stimmungs-Presets.
 * <p>
 * Kombiniert ein {@link FAuroraPreset} (Farben) mit passenden
 * Animations- und Dichte-Parametern zu einer kompletten „Stimmung".
 * Die Komponente selbst bleibt schlank; das Aussehen wird extern gesetzt.
 * Als JavaBean nutzbar (no-arg Konstruktor + public Felder).
 *
 * @author com.dan
 */
public final class FAuroraStyler {

    public FAuroraPreset preset      = FAuroraPreset.LABORATORY_DARK;
    public int     bandCount         = 4;
    public int     starCount         = 90;
    public float   intensity         = 1.0f;
    public float   windResponse      = 1.0f;
    public float   weaveSpeed        = 1.0f;
    public boolean starsEnabled      = true;
    public boolean shootingStars     = true;
    public boolean reflectionEnabled = true;
    public float   horizonGlow       = 1.0f;

    public FAuroraStyler() { }

    /** Wendet alle Preset-Werte auf die Komponente an. */
    public void apply(FAurora aurora) {
        aurora.setPreset(preset);
        aurora.setBandCount(bandCount);
        aurora.setStarCount(starCount);
        aurora.setIntensity(intensity);
        aurora.setWindResponse(windResponse);
        aurora.setWeaveSpeed(weaveSpeed);
        aurora.setStarsEnabled(starsEnabled);
        aurora.setShootingStars(shootingStars);
        aurora.setReflectionEnabled(reflectionEnabled);
        aurora.setHorizonGlow(horizonGlow);
    }

    /** Erzeugt ein gestyltes FAurora in einem Schritt. */
    public FAurora build() {
        FAurora a = new FAurora();
        apply(a);
        return a;
    }

    // ── Factory-Presets ─────────────────────────────────────────────────

    /** Standard: ruhiges Labor-Nordlicht in Türkis/Weinrot. */
    public static FAuroraStyler laboratory() {
        return new FAuroraStyler();
    }

    /** Klassische Polarnacht: dichte Sterne, sanftes grünes Weben. */
    public static FAuroraStyler polarNight() {
        FAuroraStyler s = new FAuroraStyler();
        s.preset       = FAuroraPreset.POLAR_NIGHT;
        s.bandCount    = 5;
        s.starCount    = 160;
        s.intensity    = 1.1f;
        s.weaveSpeed   = 0.7f;
        s.horizonGlow  = 1.2f;
        return s;
    }

    /** Grelles Neon-Spektakel: viele Bänder, schnelles Weben, starke Reaktion. */
    public static FAuroraStyler cyberpunk() {
        FAuroraStyler s = new FAuroraStyler();
        s.preset        = FAuroraPreset.NEON_CYBERPUNK;
        s.bandCount     = 6;
        s.starCount     = 70;
        s.intensity     = 1.4f;
        s.windResponse  = 1.6f;
        s.weaveSpeed    = 1.6f;
        s.horizonGlow   = 1.5f;
        return s;
    }

    /** Warmer Sonnenaufgang: wenige breite Bänder, kaum Sterne, starker Horizont. */
    public static FAuroraStyler solarDawn() {
        FAuroraStyler s = new FAuroraStyler();
        s.preset        = FAuroraPreset.SOLAR_DAWN;
        s.bandCount     = 3;
        s.starCount     = 30;
        s.intensity     = 1.2f;
        s.weaveSpeed    = 0.6f;
        s.horizonGlow   = 1.8f;
        s.shootingStars = false;
        return s;
    }

    /** Unheimlich-fahles Geisterlicht: dünn, langsam, kein Spiegelbild. */
    public static FAuroraStyler specter() {
        FAuroraStyler s = new FAuroraStyler();
        s.preset             = FAuroraPreset.SPECTER;
        s.bandCount          = 3;
        s.starCount          = 50;
        s.intensity          = 0.85f;
        s.weaveSpeed         = 0.5f;
        s.windResponse       = 0.6f;
        s.horizonGlow        = 0.7f;
        s.reflectionEnabled  = false;
        return s;
    }
}
