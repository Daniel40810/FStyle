package com.dan.fsonarscope;

import java.util.EventListener;

/**
 * Meldet Kontaktauswahl und Sweep-Durchlaeufe eines {@link FSonarScope}.
 * Alle Callbacks laufen auf dem EDT.
 */
public interface FSonarScopeListener extends EventListener {

    /**
     * Ein Kontakt wurde angeklickt oder die Auswahl aufgehoben.
     *
     * @param source  das meldende Scope
     * @param contact der neu gewaehlte Kontakt oder {@code null} bei Abwahl
     */
    void contactSelected(FSonarScope source, FSonarContact contact);

    /**
     * Der Sweep hat einen Kontakt ueberstrichen (Blip flammt auf).
     */
    void contactPainted(FSonarScope source, FSonarContact contact);

    /**
     * Der Sweep hat eine volle Umdrehung abgeschlossen.
     */
    void sweepCompleted(FSonarScope source);
}
