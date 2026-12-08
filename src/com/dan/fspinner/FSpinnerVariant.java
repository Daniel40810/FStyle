package com.dan.fspinner;

/**
 * Visuelle Variante des {@link FSpinner}.
 *
 * <p>Steuert die maximale Deckkraft der Glasfüllung sowie die Breite der
 * Up/Down-Buttonspalte. Als Enum ist die Property im NetBeans-Property-Sheet
 * automatisch ein Dropdown.</p>
 *
 * @author com.dan
 */
public enum FSpinnerVariant {

    /** Großzügige Darstellung, volle Glasfläche (Standard). */
    STANDARD(70f, 34),

    /** Kompakter, dezentere Glasfläche und schmalere Buttons. */
    COMPACT(45f, 26),

    /** Nur Rahmen, minimale Füllung. */
    MINIMAL(20f, 30);

    /** Maximale Alpha der Glasfüllung bei vollem Hover (0..255). */
    public final float bgAlpha;

    /** Breite der Up/Down-Buttonspalte in Pixeln. */
    public final int buttonWidth;

    FSpinnerVariant(float bgAlpha, int buttonWidth) {
        this.bgAlpha     = bgAlpha;
        this.buttonWidth = buttonWidth;
    }
}
