package com.dan.fproductpanel;

import com.dan.fbutton.FButton;

import java.awt.Color;

/**
 * Stimmt das Farbschema eines {@link FButton} auf das einer
 * {@link FProductPanel}-Karte ab.
 *
 * <p>Die Karte trägt ihre Identität über zwei Akzentfarben (oben türkis, unten
 * weinrot — bzw. das jeweils gesetzte Schema). Dieser Styler überträgt genau
 * diese Farben auf den Verlauf des Buttons, sodass Button und Karte als
 * Einheit wirken. Zusätzlich werden Glasrand und Textfarbe passend gesetzt.</p>
 *
 * <p>Reine Utility-Klasse (keine Instanzen, kein Bean). Typische Nutzung:</p>
 *
 * <pre>{@code
 * FButton kaufen = FProductButtonStyler.createMatching(panel);
 * // oder einen bestehenden Button angleichen:
 * FProductButtonStyler.apply(panel, kaufen);
 * }</pre>
 *
 * <p>{@link FProductPanel} ruft den Styler intern selbst auf seinen
 * eingebetteten Button auf, sobald sich Akzent-, Glas- oder Textfarben ändern —
 * eine manuelle Synchronisation ist für den Standard-Button also nicht nötig.</p>
 *
 * @author ReagenzglasBar / com.dan
 */
public final class FProductButtonStyler {

    private FProductButtonStyler() {
    }

    /**
     * Überträgt das vollständige Farbschema der Karte auf den Button:
     * Verlauf (oben/unten), Glasrand und Textfarbe.
     *
     * @param panel  Quelle des Farbschemas (darf nicht {@code null} sein)
     * @param button Zielbutton (darf nicht {@code null} sein)
     */
    public static void apply(FProductPanel panel, FButton button) {
        if (panel == null || button == null) {
            return;
        }
        Color top = panel.getAccentColorTop();
        Color bottom = panel.getAccentColorBottom();

        button.setLiquidColorTop(top);
        button.setLiquidColorBottom(bottom);

        // Glasrand: leicht aufgehellte Akzentfarbe mit kräftiger Sichtbarkeit,
        // damit der Rand auf dem Verlauf nicht verschwindet (Panel-Rim ist sehr
        // transparent und eignet sich nicht direkt für den Button).
        button.setGlassRim(rim(top));

        // Ripple/Hover dezent an die obere Akzentfarbe angleichen.
        button.setRippleColor(withAlpha(brighten(top, 0.6f), 130));

        // Textfarbe von der Karte übernehmen (heller Kontrast).
        button.setNormalTextColor(panel.getTextColor());
    }

    /**
     * Erzeugt einen neuen, bereits an die Karte angeglichenen Button.
     *
     * @param panel Quelle des Farbschemas
     * @return ein neuer {@link FButton} im Farbschema der Karte
     */
    public static FButton createMatching(FProductPanel panel) {
        FButton button = new FButton();
        apply(panel, button);
        return button;
    }

    // ----- Hilfsfunktionen ----------------------------------------------

    private static Color rim(Color accent) {
        Color b = brighten(accent, 0.45f);
        return new Color(b.getRed(), b.getGreen(), b.getBlue(), 170);
    }

    private static Color brighten(Color c, float amount) {
        amount = Math.max(0f, Math.min(1f, amount));
        int r = (int) (c.getRed() + (255 - c.getRed()) * amount);
        int g = (int) (c.getGreen() + (255 - c.getGreen()) * amount);
        int b = (int) (c.getBlue() + (255 - c.getBlue()) * amount);
        return new Color(r, g, b);
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(),
                Math.max(0, Math.min(255, alpha)));
    }
}
