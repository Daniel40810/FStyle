package com.dan.fproductpanel;

/**
 * Eine einzelne Feature-Zeile einer Produktkarte.
 *
 * <p>Unveränderliches Datenobjekt: ein Anzeigetext plus ein Flag, ob das
 * Feature im Produkt enthalten ist ({@code included == true} → Häkchen,
 * {@code false} → Kreuz). Bewusst schlank gehalten, damit es als reines
 * Modell-Element dient und nicht selbst zeichnet.</p>
 *
 * @author ReagenzglasBar / com.dan
 */
public class FProductFeature {

    private final boolean included;
    private final String text;

    /**
     * @param included {@code true} = enthalten (Häkchen), {@code false} = nicht enthalten (Kreuz)
     * @param text     Anzeigetext der Zeile (z. B. {@code "Unbegrenzte Projekte"})
     */
    public FProductFeature(boolean included, String text) {
        this.included = included;
        this.text = text == null ? "" : text;
    }

    public boolean isIncluded() {
        return included;
    }

    public String getText() {
        return text;
    }

    @Override
    public String toString() {
        return (included ? "[x] " : "[ ] ") + text;
    }
}
