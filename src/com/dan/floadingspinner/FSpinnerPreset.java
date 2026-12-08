package com.dan.floadingspinner;

/**
 * Vorkonfiguriertes Aussehens-Preset fuer {@link FLoadingSpinner} (Styler-Muster).
 * Setzt nur Groesse/Geschwindigkeit/Glow-Properties, mutiert kein Model und
 * startet keine Timer selbst.
 */
public enum FSpinnerPreset {

    /** Klein, langsam, ohne Glow – dezente Lade-Info (z. B. Statusbar). */
    SUBTLE(24, 4.0f, false, 0.4f),

    /** Klassischer Standard-Look. */
    DEFAULT(32, 6.0f, true, 0.6f),

    /** Gross, schnell, glühend – fuer Modal-Dialoge. */
    PROMINENT(48, 9.0f, true, 0.85f),

    /** Sehr klein, ruhig, ohne Glow – fuer Toolbars/Statuszeilen. */
    MINIMAL(18, 3.5f, false, 0.0f);

    public final int diameter;
    public final float speed;
    public final boolean glowEnabled;
    public final float glowIntensity;

    FSpinnerPreset(int diameter, float speed, boolean glowEnabled, float glowIntensity) {
        this.diameter = diameter;
        this.speed = speed;
        this.glowEnabled = glowEnabled;
        this.glowIntensity = glowIntensity;
    }

    /** Wendet dieses Preset auf eine bestehende Spinner-Instanz an. */
    public void apply(FLoadingSpinner spinner) {
        spinner.setDiameter(diameter);
        spinner.setSpeed(speed);
        spinner.setGlowEnabled(glowEnabled);
        spinner.setGlowIntensity(glowIntensity);
    }

    /** Erzeugt einen neuen Spinner mit dieser Variante, gestylt mit diesem Preset. */
    public FLoadingSpinner build(FSpinnerVariant variant) {
        FLoadingSpinner spinner = new FLoadingSpinner(variant);
        apply(spinner);
        return spinner;
    }
}
