package com.dan.freactionchamber;

import java.util.EventListener;

/**
 * Ereignisse der {@link FReactionChamber}. Alle Methoden werden auf dem EDT gerufen.
 *
 * <p>Java 8 kompatibel.</p>
 */
public interface FReactionChamberListener extends EventListener {

    /** Ein Reagenzglas wurde angeklickt. {@code index} ist -1, wenn die Auswahl aufgehoben wurde. */
    void tubeSelected(int index, FTubeData tube);

    /** Die Füllanimation eines Glases hat ihren Endwert erreicht (nach Overshoot + Settle). */
    void fillSettled(int index, FTubeData tube);

    /** Ein 3D-Frame wurde fertig gerendert — nützlich für Performance-Messungen. */
    void frameRendered(int triangleCount, long renderMillis);
}
