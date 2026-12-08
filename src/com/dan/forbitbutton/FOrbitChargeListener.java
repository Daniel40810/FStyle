package com.dan.forbitbutton;

import java.util.EventListener;

/**
 * Beobachtet den Ladevorgang eines {@link FOrbitButton} mit
 * {@code chargeRequired == true}.
 *
 * <p>Ablauf eines vollständigen Zyklus:</p>
 * <pre>
 *   chargeStarted   -> chargeProgress* -> chargeCompleted   (Zündung, ActionEvent folgt)
 *   chargeStarted   -> chargeProgress* -> chargeAborted     (zu früh losgelassen, kein ActionEvent)
 * </pre>
 *
 * <p>Alle Methoden sind {@code default} und leer &mdash; ein Adapter ist deshalb
 * unnötig, und man kann einzelne Callbacks als Lambda registrieren.</p>
 *
 * @author com.dan
 */
public interface FOrbitChargeListener extends EventListener {

    /** Der Nutzer hat begonnen zu laden (Maus/Leertaste gedrückt gehalten). */
    default void chargeStarted(FOrbitButton source) { }

    /**
     * Fortschritt des Ladevorgangs.
     *
     * @param progress 0.0 (leer) bis knapp unter 1.0
     */
    default void chargeProgress(FOrbitButton source, double progress) { }

    /**
     * Der Bogen ist voll: der Button zündet. Unmittelbar danach feuert der
     * Button sein reguläres {@code ActionEvent} an alle {@code ActionListener}.
     */
    default void chargeCompleted(FOrbitButton source) { }

    /**
     * Vorzeitig losgelassen &mdash; die Ladung fließt zurück, es wird
     * <b>kein</b> {@code ActionEvent} gefeuert.
     *
     * @param progress Ladestand zum Zeitpunkt des Abbruchs
     */
    default void chargeAborted(FOrbitButton source, double progress) { }
}
