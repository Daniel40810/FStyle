package com.dan.fnetwork;

import java.util.List;

/**
 * Ereignis-Vertrag fuer {@link FNetworkGraph}.
 *
 * <p>Alle Methoden sind Java-8-Default-Methoden mit leerem Rumpf &mdash;
 * Implementierer ueberschreiben nur, was sie brauchen (kein Adapter-Kopie-Bloat
 * wie bei {@code MouseAdapter}, direkt als Lambda oder anonyme Klasse nutzbar).</p>
 */
public interface FNetworkGraphListener {

    /** Ein Knoten wurde per Klick ausgewaehlt (nicht bei Drag/Pan). */
    default void nodeClicked(FNetworkNode node) { }

    /** Der Hover-Knoten hat gewechselt (auch bei {@code null}, wenn Hover endet). */
    default void nodeHovered(FNetworkNode node) { }

    /** Die Selektion hat gewechselt. {@code oldNode}/{@code newNode} koennen {@code null} sein. */
    default void selectionChanged(FNetworkNode oldNode, FNetworkNode newNode) { }

    /**
     * Die Routen-Hervorhebung (siehe {@link FNetworkGraph#animateRoute(List)})
     * ist vollstaendig ausgeblendet und wurde entfernt.
     */
    default void routeAnimationFinished(List<FNetworkEdge> route) { }
}
