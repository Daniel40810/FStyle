package com.dan.fregattachart;

import java.util.EventListener;
import java.util.List;

/** Ereignisse der {@link FRegattaChart}: Zieleinlauf, Rangwechsel, Auswahl. */
public interface FRegattaChartListener extends EventListener {

    /** Ein Boot hat die Ziellinie erreicht. {@code rank} ist 1-basiert. */
    void boatFinished(FRegattaBoat boat, int rank);

    /** Die Rangliste hat sich geändert. Liste ist absteigend nach Wert sortiert. */
    void rankingChanged(List<FRegattaBoat> ranking);

    /** Ein Boot wurde angeklickt. {@code null} = Auswahl aufgehoben. */
    void boatSelected(FRegattaBoat boat);
}
