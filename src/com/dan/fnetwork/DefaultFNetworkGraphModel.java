package com.dan.fnetwork;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mutable Standard-Implementierung von {@link FNetworkGraphModel}.
 *
 * <p>Haelt Knoten und Kanten in Einfuegereihenfolge und pflegt zwei Indizes:</p>
 * <ul>
 *   <li>{@code nodeById} &ndash; O(1)-Lookup fuer {@link #findNode(long)}.</li>
 *   <li>{@code adjacency} &ndash; {@code Map<nodeId, List<FNetworkEdge>>} fuer
 *       O(1)-Zugriff auf die Kanten eines Knotens (Routing, Hover).</li>
 * </ul>
 *
 * <p>Aenderungen propagieren ueber {@link PropertyChangeSupport}:</p>
 * <ul>
 *   <li>{@code addNode/addNodes} &rarr; {@code "nodes"}</li>
 *   <li>{@code addEdge/addEdges} &rarr; {@code "edges"}</li>
 *   <li>{@code clear} &rarr; {@code "data"}</li>
 * </ul>
 *
 * <p>Bei asynchroner Beladung (SwingWorker) sollten {@code addNodes(...)} /
 * {@code addEdges(...)} auf dem EDT gerufen werden, damit die gebundene
 * Komponente korrekt neu zeichnet.</p>
 */
public class DefaultFNetworkGraphModel implements FNetworkGraphModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private final List<FNetworkNode> nodes = new ArrayList<FNetworkNode>();
    private final List<FNetworkEdge> edges = new ArrayList<FNetworkEdge>();

    private final Map<Long, FNetworkNode> nodeById = new HashMap<Long, FNetworkNode>();
    private final Map<Long, List<FNetworkEdge>> adjacency = new HashMap<Long, List<FNetworkEdge>>();

    // ---------------------------------------------------------------------
    // Mutation
    // ---------------------------------------------------------------------

    /**
     * Fuegt einen Knoten hinzu. Bereits vorhandene IDs werden ignoriert
     * (Idempotenz, keine Duplikate im Adjazenz-Index).
     *
     * @return {@code this} (fluent)
     */
    public DefaultFNetworkGraphModel addNode(FNetworkNode node) {
        if (node == null || nodeById.containsKey(node.getId())) {
            return this;
        }
        nodes.add(node);
        nodeById.put(node.getId(), node);
        adjacency.put(node.getId(), new ArrayList<FNetworkEdge>());
        pcs.firePropertyChange("nodes", null, node);
        return this;
    }

    /** Fuegt mehrere Knoten hinzu und feuert ein einziges {@code "nodes"}-Event. */
    public DefaultFNetworkGraphModel addNodes(List<FNetworkNode> list) {
        if (list == null || list.isEmpty()) {
            return this;
        }
        for (int i = 0; i < list.size(); i++) {
            FNetworkNode n = list.get(i);
            if (n != null && !nodeById.containsKey(n.getId())) {
                nodes.add(n);
                nodeById.put(n.getId(), n);
                adjacency.put(n.getId(), new ArrayList<FNetworkEdge>());
            }
        }
        pcs.firePropertyChange("nodes", null, list);
        return this;
    }

    /**
     * Fuegt eine Kante hinzu. Die Endknoten muessen bereits im Model sein;
     * andernfalls werden sie implizit registriert, damit der Adjazenz-Index
     * konsistent bleibt.
     *
     * @return {@code this} (fluent)
     */
    public DefaultFNetworkGraphModel addEdge(FNetworkEdge edge) {
        if (edge == null) {
            return this;
        }
        ensureNode(edge.getFrom());
        ensureNode(edge.getTo());
        edges.add(edge);
        index(edge);
        pcs.firePropertyChange("edges", null, edge);
        return this;
    }

    /** Fuegt mehrere Kanten hinzu und feuert ein einziges {@code "edges"}-Event. */
    public DefaultFNetworkGraphModel addEdges(List<FNetworkEdge> list) {
        if (list == null || list.isEmpty()) {
            return this;
        }
        for (int i = 0; i < list.size(); i++) {
            FNetworkEdge e = list.get(i);
            if (e != null) {
                ensureNode(e.getFrom());
                ensureNode(e.getTo());
                edges.add(e);
                index(e);
            }
        }
        pcs.firePropertyChange("edges", null, list);
        return this;
    }

    /** Leert Knoten, Kanten und alle Indizes; feuert {@code "data"}. */
    public void clear() {
        nodes.clear();
        edges.clear();
        nodeById.clear();
        adjacency.clear();
        pcs.firePropertyChange("data", null, null);
    }

    /**
     * Signalisiert eine reine Fluss-Aenderung (Kanten-{@code flow} von aussen
     * mutiert), ohne die Topologie zu veraendern. Loest bei der Komponente ein
     * Repaint aus, ohne Bounds/Layout neu zu berechnen.
     */
    public void fireFlowChanged() {
        pcs.firePropertyChange("flow", null, null);
    }

    // --- interne Index-Pflege --------------------------------------------

    private void ensureNode(FNetworkNode n) {
        if (!nodeById.containsKey(n.getId())) {
            nodes.add(n);
            nodeById.put(n.getId(), n);
            adjacency.put(n.getId(), new ArrayList<FNetworkEdge>());
        }
    }

    private void index(FNetworkEdge e) {
        adjacency.get(e.getFrom().getId()).add(e);
        // Ungerichtete Kanten liegen an beiden Knoten; gerichtete werden fuer
        // die Hover-/Nachbarschaftsanzeige ebenfalls beidseitig indiziert, die
        // Routing-Semantik (Richtung) entscheidet der Aufrufer ueber isDirected().
        if (!e.getFrom().equals(e.getTo())) {
            adjacency.get(e.getTo().getId()).add(e);
        }
    }

    // ---------------------------------------------------------------------
    // FNetworkGraphModel
    // ---------------------------------------------------------------------

    @Override
    public int getNodeCount() {
        return nodes.size();
    }

    @Override
    public FNetworkNode getNode(int index) {
        return nodes.get(index);
    }

    @Override
    public List<FNetworkNode> getNodes() {
        return Collections.unmodifiableList(nodes);
    }

    @Override
    public FNetworkNode findNode(long id) {
        return nodeById.get(id);
    }

    @Override
    public int getEdgeCount() {
        return edges.size();
    }

    @Override
    public FNetworkEdge getEdge(int index) {
        return edges.get(index);
    }

    @Override
    public List<FNetworkEdge> getEdges() {
        return Collections.unmodifiableList(edges);
    }

    @Override
    public List<FNetworkEdge> edgesOf(FNetworkNode node) {
        if (node == null) {
            return Collections.emptyList();
        }
        List<FNetworkEdge> list = adjacency.get(node.getId());
        if (list == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(list);
    }

    @Override
    public List<FNetworkNode> neighborsOf(FNetworkNode node) {
        if (node == null) {
            return Collections.emptyList();
        }
        List<FNetworkEdge> inc = adjacency.get(node.getId());
        if (inc == null || inc.isEmpty()) {
            return Collections.emptyList();
        }
        // LinkedHashSet: deterministische Reihenfolge, keine Duplikate bei
        // Mehrfachkanten zwischen denselben Knoten.
        Set<FNetworkNode> out = new LinkedHashSet<FNetworkNode>();
        for (int i = 0; i < inc.size(); i++) {
            out.add(inc.get(i).other(node));
        }
        return new ArrayList<FNetworkNode>(out);
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
