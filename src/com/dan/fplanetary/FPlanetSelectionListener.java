package com.dan.fplanetary;

import java.util.EventListener;

/** Wird gefeuert, wenn ein Planet angeklickt (selektiert oder abgewählt) wird. */
public interface FPlanetSelectionListener extends EventListener {

    /**
     * @param source    die feuernde Komponente
     * @param planet    der selektierte KPI oder {@code null} bei Abwahl
     * @param index     Index im Model oder {@code -1} bei Abwahl
     */
    void planetSelected(FPlanetaryData source, FPlanetKPI planet, int index);
}
