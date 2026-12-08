package com.dan.fchipinput;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FChipInput}. Mutiert keine
 * Models, startet keine Timer — setzt nur Bean-Properties in einem Aufruf.
 */
public final class FChipInputStyler {

    public FChipColorMode colorMode = FChipColorMode.NEUTRAL;
    public String placeholder = "";
    public boolean allowDuplicates = false;

    public FChipInputStyler() {
    }

    public void apply(FChipInput input) {
        input.setColorMode(colorMode);
        input.setPlaceholder(placeholder);
        if (input.getModel() instanceof DefaultFChipInputModel) {
            ((DefaultFChipInputModel) input.getModel()).setAllowDuplicates(allowDuplicates);
        }
    }

    public FChipInput build() {
        FChipInput input = new FChipInput();
        apply(input);
        return input;
    }

    /** Neutrale Glas-Chips, z. B. für generische Mehrfachwerte. */
    public static FChipInputStyler neutral() {
        FChipInputStyler s = new FChipInputStyler();
        s.placeholder = "Wert eingeben, Enter zum Bestätigen…";
        return s;
    }

    /** Türkis-akzentuiert, für Tag-Editoren (z. B. ColorAdmin-Tags). */
    public static FChipInputStyler tags() {
        FChipInputStyler s = new FChipInputStyler();
        s.colorMode = FChipColorMode.ACCENT;
        s.placeholder = "Tag hinzufügen…";
        return s;
    }

    /** Farbe pro Chip aus dem Text abgeleitet — gut für Kategorien/Labels mit vielen Werten. */
    public static FChipInputStyler categorical() {
        FChipInputStyler s = new FChipInputStyler();
        s.colorMode = FChipColorMode.HASH;
        return s;
    }
}
