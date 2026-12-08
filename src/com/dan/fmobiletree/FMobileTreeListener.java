package com.dan.fmobiletree;

import java.util.EventListener;

/**
 * Benachrichtigungen vom {@link FMobileTree}.
 */
public interface FMobileTreeListener extends EventListener {

    /**
     * Ein Knoten wurde angeklickt (expandiert/kollabiert oder selektiert).
     * @param node      betroffener Knoten
     * @param expanded  neuer Expand-Zustand (false = kollabiert)
     */
    void nodeToggled(FMobileNode node, boolean expanded);

    /**
     * Hover-Zustand geändert.
     * @param node  gehoverter Knoten oder {@code null}
     */
    void nodeHovered(FMobileNode node);

    /**
     * Ein Knoten wurde selektiert (z.B. Doppelklick oder einfacher Klick auf Blatt).
     * @param node  selektierter Knoten
     */
    void nodeSelected(FMobileNode node);
}
