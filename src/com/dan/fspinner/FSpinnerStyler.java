package com.dan.fspinner;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FSpinner}.
 *
 * <p>Setzt in einem Aufruf alle relevanten Farb-/Geometrie-Properties einer
 * Spinner-Instanz. Mutiert kein Model und startet keine Timer — ruft nur die
 * Setter der Komponente auf (die ihrerseits {@code repaint()} auslösen).</p>
 *
 * <pre>{@code
 *   FSpinnerStyler.neon().apply(spinner);
 * }</pre>
 *
 * @author com.dan
 */
public final class FSpinnerStyler {

    public Color liquidColorTop    = new Color(0x00, 0xB5, 0xAD);
    public Color liquidColorBottom = new Color(0x8B, 0x00, 0x24);
    public Color glassRim          = new Color(140, 200, 255, 160);
    public Color textColor         = new Color(0x99, 0x00, 0x33);
    public int   arc               = 16;
    public FSpinnerVariant variant = FSpinnerVariant.STANDARD;

    public FSpinnerStyler() { }

    /** Wendet das Preset auf den Spinner an. */
    public void apply(FSpinner s) {
        s.setVariant(variant);                 // setzt zugleich bgAlpha
        s.setLiquidColorTop(liquidColorTop);
        s.setLiquidColorBottom(liquidColorBottom);
        s.setGlassRim(glassRim);
        s.setTextColor(textColor);
        s.setArc(arc);
    }

    // ---- benannte Presets ----

    /** Laboratory-Dark-Look (Türkis → Weinrot). */
    public static FSpinnerStyler laboratory() {
        return new FSpinnerStyler();
    }

    /** Violett-Neon. */
    public static FSpinnerStyler neon() {
        FSpinnerStyler s = new FSpinnerStyler();
        s.liquidColorTop    = new Color(0x99, 0x33, 0xFF);
        s.liquidColorBottom = new Color(0x22, 0x00, 0x55);
        s.glassRim          = new Color(180, 140, 255, 160);
        s.textColor         = new Color(255, 0, 255);
        return s;
    }

    /** Orange/Feuer. */
    public static FSpinnerStyler fire() {
        FSpinnerStyler s = new FSpinnerStyler();
        s.liquidColorTop    = new Color(0xFF, 0x8C, 0x00);
        s.liquidColorBottom = new Color(0x8B, 0x00, 0x24);
        s.glassRim          = new Color(255, 180, 100, 160);
        s.textColor         = new Color(204, 0, 0);
        return s;
    }

    /** Grün/Smaragd. */
    public static FSpinnerStyler emerald() {
        FSpinnerStyler s = new FSpinnerStyler();
        s.liquidColorTop    = new Color(0x00, 0xCC, 0x66);
        s.liquidColorBottom = new Color(0x00, 0x44, 0x22);
        s.glassRim          = new Color(140, 255, 200, 160);
        s.textColor         = new Color(0, 204, 204);
        return s;
    }

    /** Kompakter Minimal-Stil. */
    public static FSpinnerStyler minimal() {
        FSpinnerStyler s = new FSpinnerStyler();
        s.variant = FSpinnerVariant.MINIMAL;
        return s;
    }
}
