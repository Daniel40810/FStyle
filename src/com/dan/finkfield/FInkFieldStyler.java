package com.dan.finkfield;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset fuer {@link FInkField}.
 *
 * <p>Der Styler setzt in einem Aufruf alle relevanten Farb-, Geometrie- und
 * Animations-Properties und haelt die Komponente selbst schlank. Er mutiert
 * keine Models und startet keine Timer.</p>
 *
 * <pre>
 * FInkFieldStyler.compact().apply(field);
 * </pre>
 *
 * @author com.dan
 */
public final class FInkFieldStyler {

    /** Tintenvariante des Presets. */
    public FInkFieldVariant variant = FInkFieldVariant.LABORATORY;

    public Color glassBody        = new Color(180, 220, 255, 32);
    public Color glassRim         = new Color(140, 200, 255, 120);
    public Color glassHighlight   = new Color(255, 255, 255, 110);
    public Color textColor        = new Color(0xF0, 0xF6, 0xFF);
    public Color placeholderColor = new Color(190, 208, 224, 150);
    public Color errorInkColor    = new Color(0xE0, 0x2B, 0x3C);
    public Color errorTextColor   = new Color(0xFF, 0x8A, 0x96);

    public int   arc               = 16;
    public float rimStrokeWidth    = 1.8f;
    public int   horizontalPadding = 14;
    public int   padTop            = 18;
    public int   padBottom         = 14;
    public float liquidLineHeight  = 2.6f;

    public boolean inkFillEnabled    = true;
    public boolean caretTrailEnabled = true;
    public boolean particlesEnabled  = true;

    public double animationSpeed = 0.18;
    public double inkFlowSpeed   = 0.13;
    public double errorRiseSpeed = 0.34;
    public double errorCoolSpeed = 0.035;
    public float  particleEnergy = 1.0f;
    public float  trailFade      = 0.075f;

    /** JavaBean-tauglicher No-Arg-Konstruktor. */
    public FInkFieldStyler() { }

    /** Uebertraegt das Preset auf ein Feld. */
    public void apply(FInkField field) {
        if (field == null) {
            return;
        }
        field.setVariant(variant);

        field.setGlassBody(glassBody);
        field.setGlassRim(glassRim);
        field.setGlassHighlight(glassHighlight);
        field.setTextColor(textColor);
        field.setPlaceholderColor(placeholderColor);
        field.setErrorInkColor(errorInkColor);
        field.setErrorTextColor(errorTextColor);

        field.setArc(arc);
        field.setRimStrokeWidth(rimStrokeWidth);
        field.setHorizontalPadding(horizontalPadding);
        field.setPadTop(padTop);
        field.setPadBottom(padBottom);
        field.setLiquidLineHeight(liquidLineHeight);

        field.setInkFillEnabled(inkFillEnabled);
        field.setCaretTrailEnabled(caretTrailEnabled);
        field.setParticlesEnabled(particlesEnabled);

        field.setAnimationSpeed(animationSpeed);
        field.setInkFlowSpeed(inkFlowSpeed);
        field.setErrorRiseSpeed(errorRiseSpeed);
        field.setErrorCoolSpeed(errorCoolSpeed);
        field.setParticleEnergy(particleEnergy);
        field.setTrailFade(trailFade);
    }

    // =========================================================================
    //  Presets
    // =========================================================================

    /** Standard: Weinrot&rarr;Tuerkis, ruhige Tinte. */
    public static FInkFieldStyler laboratory() {
        return new FInkFieldStyler();
    }

    /** Flacher, kompakter Zuschnitt fuer dichte Formulare. */
    public static FInkFieldStyler compact() {
        FInkFieldStyler s = new FInkFieldStyler();
        s.variant = FInkFieldVariant.TEAL;
        s.arc = 10;
        s.padTop = 12;
        s.padBottom = 10;
        s.horizontalPadding = 10;
        s.liquidLineHeight = 2.0f;
        s.particleEnergy = 0.7f;
        return s;
    }

    /** Betonte Eingabe: weinrote Tinte, schnelleres Einlaufen. */
    public static FInkFieldStyler critical() {
        FInkFieldStyler s = new FInkFieldStyler();
        s.variant = FInkFieldVariant.WINE;
        s.inkFlowSpeed = 0.22;
        s.rimStrokeWidth = 2.1f;
        s.particleEnergy = 1.5f;
        return s;
    }

    /** Ruhige Sekundaerfelder: kein Partikelzerfall, dezente Spur. */
    public static FInkFieldStyler subtle() {
        FInkFieldStyler s = new FInkFieldStyler();
        s.variant = FInkFieldVariant.VIOLET;
        s.particlesEnabled = false;
        s.trailFade = 0.14f;
        s.inkFlowSpeed = 0.09;
        s.glassRim = new Color(140, 200, 255, 80);
        return s;
    }

    /** Alle Effekte aus &ndash; fuer schwache Rechner oder Barrierefreiheit. */
    public static FInkFieldStyler still() {
        FInkFieldStyler s = new FInkFieldStyler();
        s.inkFillEnabled = false;
        s.caretTrailEnabled = false;
        s.particlesEnabled = false;
        return s;
    }
}
