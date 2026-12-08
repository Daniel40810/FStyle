package com.dan.fdbconnection;

/**
 * Zustand der Verbindungsvalidierung in {@link FDatabaseConnectionPanel}.
 *
 * <p>Wird von {@link DatabaseConnectionValidator} gesetzt und von
 * {@link FValidationIndicator} animiert dargestellt.</p>
 */
public enum FConnectionState {

    /** Noch kein Test durchgeführt oder Felder seit letztem Test geändert. */
    IDLE,

    /** Test läuft im Hintergrund (SwingWorker), Spinner dreht. */
    TESTING,

    /** Letzter Test war erfolgreich. */
    VALID,

    /** Letzter Test ist fehlgeschlagen (siehe Fehlermeldung im Panel). */
    INVALID
}
