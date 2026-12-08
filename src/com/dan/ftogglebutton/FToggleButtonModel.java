package com.dan.ftogglebutton;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag fuer {@link FToggleButton}. Die Komponente rendert und
 * reagiert ausschliesslich auf dieses Model.
 *
 * <p>Property-Namen fuer {@code PropertyChangeListener}: {@code "state"}
 * (Werte vom Typ {@link FToggleButtonState}) und {@code "selected"}
 * (boolean-Kurzform, wird bei jeder Zustandsaenderung mitgefeuert).</p>
 */
public interface FToggleButtonModel {

    /** @return {@code true} genau dann, wenn der Zustand {@link FToggleButtonState#ON} ist */
    boolean isSelected();

    /** Setzt den Zustand direkt auf {@link FToggleButtonState#ON} bzw. {@link FToggleButtonState#OFF}. */
    void setSelected(boolean selected);

    /**
     * Schaltet weiter: OFF → ON → OFF, oder im Tristate-Modus
     * OFF → ON → INDETERMINATE → OFF.
     */
    void toggle();

    FToggleButtonState getState();

    void setState(FToggleButtonState state);

    boolean isTristate();

    /**
     * Aktiviert/deaktiviert den dritten Zustand. Wird waehrend eines
     * aktiven {@link FToggleButtonState#INDETERMINATE} auf {@code false}
     * gesetzt, springt der Zustand automatisch auf {@link FToggleButtonState#OFF}.
     */
    void setTristate(boolean tristate);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
