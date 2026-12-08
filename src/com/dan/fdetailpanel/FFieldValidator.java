package com.dan.fdetailpanel;

/**
 * Prüft einen Feldwert vor dem Setzen. Ungültige Werte lösen im
 * {@link FDetailPanel} die Wiggle-Animation + Fehlermeldung aus.
 */
public interface FFieldValidator {

    /** @return true, wenn der Wert akzeptiert wird. */
    boolean isValid(Object value);

    /** Fehlermeldung für den abgelehnten Wert (Tooltip/Statuszeile). */
    String getErrorMessage(Object value);

    /** Validator, der alles akzeptiert. */
    FFieldValidator ACCEPT_ALL = new FFieldValidator() {
        @Override public boolean isValid(Object value) { return true; }
        @Override public String getErrorMessage(Object value) { return ""; }
    };

    /** Validator: String darf nicht leer sein. */
    FFieldValidator NOT_EMPTY = new FFieldValidator() {
        @Override public boolean isValid(Object value) {
            return value != null && value.toString().trim().length() > 0;
        }
        @Override public String getErrorMessage(Object value) {
            return "Wert darf nicht leer sein";
        }
    };
}
