package com.dan.forbitdashboard;

import java.util.EventListener;

/**
 * Benachrichtigungen vom {@link FOrbitDashboard}.
 */
public interface FOrbitDashboardListener extends EventListener {

    /**
     * Ein Planet wurde angeklickt.
     * @param body  der zugehörige Datensatz
     * @param index Position im Model
     */
    void bodyClicked(FOrbitBody body, int index);

    /**
     * Hover-Zustand geändert.
     * @param body  gehoverter Planet oder {@code null}
     * @param index Index oder -1
     */
    void bodyHovered(FOrbitBody body, int index);
}
