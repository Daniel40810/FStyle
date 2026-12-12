package com.dan.ftuberack;

import java.util.EventListener;

/**
 * Benachrichtigungen vom {@link FTubeRack}.
 * Registrierung über {@code addTubeRackListener} /
 * {@code removeTubeRackListener}.
 */
public interface FTubeRackListener extends EventListener {

    /**
     * Ein Glas wurde angeklickt.
     *
     * @param index  Position im Rack (0-basiert)
     * @param tube   Zugehöriges Model
     */
    void tubeClicked(int index, FTubeModel tube);

    /**
     * Der Mauszeiger schwebt über einem Glas.
     *
     * @param index  Position oder -1 wenn keines gehovered ist
     * @param tube   Zugehöriges Model oder null
     */
    void tubeHovered(int index, FTubeModel tube);

    /** Ein Klick neben die Gläser hat die Auswahl aufgehoben. */
    default void selectionCleared() { }
}
