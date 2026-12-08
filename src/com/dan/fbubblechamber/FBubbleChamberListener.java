package com.dan.fbubblechamber;

import java.util.EventListener;

/**
 * Benachrichtigungen von {@link FBubbleChamber}.
 */
public interface FBubbleChamberListener extends EventListener {

    /**
     * Eine Blase wurde angeklickt (und klappt zur Detailkarte auf).
     *
     * @param item  der zugehörige Datensatz
     * @param index Position im Model
     */
    void bubbleClicked(FBubbleItem item, int index);

    /**
     * Der Hover-Zustand hat sich geändert.
     *
     * @param item  die jetzt gehovernte Blase oder {@code null} wenn keine
     * @param index Index oder -1
     */
    void bubbleHovered(FBubbleItem item, int index);
}
