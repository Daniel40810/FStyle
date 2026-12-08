package com.dan.fnetwork;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag fuer {@code FNetworkGraph}.
 *
 * <p>Analog zu {@code com.dan.fgeochart.FGeoChartModel}: Die Komponente rendert
 * ausschliesslich aus diesem Model und lauscht ueber
 * {@link PropertyChangeListener} auf Datenaenderungen. Ueber die reine
 * Knoten-/Kanten-Auflistung hinaus stellt das Netzwerk-Model eine
 * <b>Adjazenz-Abfrage</b> ({@link #edgesOf(FNetworkNode)} /
 * {@link #neighborsOf(FNetworkNode)}) bereit, die kuerzeste-Wege-Berechnungen
 * (Dijkstra) und Hover-Hervorhebung ohne linearen Scan aller Kanten
 * ermoeglicht.</p>
 *
 * <p>Erwartete Property-Namen bei {@code firePropertyChange}:
 * {@code "nodes"}, {@code "edges"}, {@code "flow"}, {@code "data"}.</p>
 */
public interface FNetworkGraphModel {

    // --- Knoten -----------------------------------------------------------

    int getNodeCount();

    FNetworkNode getNode(int index);

    List<FNetworkNode> getNodes();

    /** Knoten per ID oder {@code null}, wenn nicht vorhanden. */
    FNetworkNode findNode(long id);

    // --- Kanten -----------------------------------------------------------

    int getEdgeCount();

    FNetworkEdge getEdge(int index);

    List<FNetworkEdge> getEdges();

    // --- Adjazenz (Routing / Hover) --------------------------------------

    /**
     * Alle Kanten, die den Knoten beruehren. Reihenfolge unspezifiziert.
     * Fuer nicht vorhandene Knoten eine leere Liste (nie {@code null}).
     */
    List<FNetworkEdge> edgesOf(FNetworkNode node);

    /**
     * Alle direkt benachbarten Knoten. Bei gerichteten Kanten liefert die
     * Standard-Implementierung die ueber ausgehende <em>und</em> eingehende
     * Kanten erreichbaren Nachbarn (ungerichtete Traversierung); ein
     * routing-spezifischer Filter bleibt dem Aufrufer ueberlassen.
     */
    List<FNetworkNode> neighborsOf(FNetworkNode node);

    // --- Listener ---------------------------------------------------------

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
