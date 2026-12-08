package com.dan.fshoal;

import java.util.EventListener;

/**
 * Benachrichtigung &uuml;ber Auswahl-&Auml;nderungen in {@link FShoal}.
 *
 * <p>Ein Klick auf einen Fisch friert ihn ein und feuert
 * {@link #fishSelected(FShoal, FBoid)}; ein Klick ins Leere (oder
 * {@code setSelectedBoid(null)}) feuert {@link #selectionCleared(FShoal)}.</p>
 *
 * @author com.dan
 */
public interface FShoalListener extends EventListener {

    /** Ein Fisch wurde angeklickt und eingefroren. */
    void fishSelected(FShoal source, FBoid boid);

    /** Die Auswahl wurde aufgehoben, der Fisch schwimmt wieder mit. */
    void selectionCleared(FShoal source);
}
