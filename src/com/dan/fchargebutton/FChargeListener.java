package com.dan.fchargebutton;

import java.util.EventListener;

/**
 * Beobachtet den Energiehaushalt eines {@link FChargeButton}.
 *
 * <p>Alle Methoden sind {@code default} und leer &mdash; ein Adapter ist
 * unnötig, einzelne Callbacks lassen sich als Lambda registrieren.</p>
 *
 * @author com.dan
 */
public interface FChargeListener extends EventListener {

    /** Der Ladepegel hat sich geändert (0..1). */
    default void levelChanged(FChargeButton source, double level) { }

    /**
     * Eine Raststufe wurde erreicht.
     *
     * @param stage      1-basierte Stufe
     * @param totalStages Gesamtzahl der Stufen
     */
    default void stageReached(FChargeButton source, int stage, int totalStages) { }

    /** Der Zustand hat gewechselt. */
    default void stateChanged(FChargeButton source, FChargeState state) { }

    /**
     * Der Kondensator zündet: unmittelbar danach feuert der Button sein
     * reguläres {@code ActionEvent} an alle {@code ActionListener}.
     */
    default void ignited(FChargeButton source) { }

    /** Die Entladung ist abgeschlossen, der Pegel steht wieder auf 0. */
    default void discharged(FChargeButton source) { }
}
