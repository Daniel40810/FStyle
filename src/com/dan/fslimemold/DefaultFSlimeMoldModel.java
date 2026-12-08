package com.dan.fslimemold;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Änderbare Standard-Implementierung von {@link FSlimeMoldModel} mit
 * Layout-Helfern.
 *
 * <pre>{@code
 * DefaultFSlimeMoldModel m = new DefaultFSlimeMoldModel();
 * m.addNode("Zentrale", 0.5, 0.5, 3.0, FSlimeNodeType.HUB);
 * m.addNode("Nord", 0.5, 0.15, 1.0);
 * m.circleLayout(0.36);      // alle außer dem ersten Knoten auf einen Ring
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFSlimeMoldModel implements FSlimeMoldModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FSlimeNode> nodes = new ArrayList<FSlimeNode>();

    public DefaultFSlimeMoldModel() { }

    // ============================================================== Struktur

    /** Hängt einen fertigen Knoten an und liefert ihn zurück. */
    public FSlimeNode addNode(FSlimeNode node) {
        if (node == null) return null;
        nodes.add(node);
        fireStructure();
        return node;
    }

    public FSlimeNode addNode(String label, double x, double y) {
        return addNode(new FSlimeNode(label, x, y));
    }

    public FSlimeNode addNode(String label, double x, double y, double value) {
        return addNode(new FSlimeNode(label, x, y, value));
    }

    public FSlimeNode addNode(String label, double x, double y, double value,
                              FSlimeNodeType type) {
        return addNode(new FSlimeNode(label, x, y, value, type));
    }

    public void removeNode(int index) {
        if (!valid(index)) return;
        nodes.remove(index);
        fireStructure();
    }

    public void clear() {
        nodes.clear();
        fireStructure();
    }

    // ================================================================ Werte

    /** Verschiebt einen Knoten und meldet die Änderung. */
    public void setNodePosition(int index, double x, double y) {
        FSlimeNode n = getNode(index);
        if (n == null) return;
        n.setX(x);
        n.setY(y);
        pcs.firePropertyChange("nodePosition", null, n);
    }

    /** Setzt das Gewicht eines Knotens und meldet die Änderung. */
    public void setNodeValue(int index, double value) {
        FSlimeNode n = getNode(index);
        if (n == null) return;
        double old = n.getValue();
        if (old == value) return;
        n.setValue(value);
        pcs.firePropertyChange("nodeValue", Double.valueOf(old), Double.valueOf(value));
    }

    /** Setzt die Rolle eines Knotens und meldet die Änderung. */
    public void setNodeType(int index, FSlimeNodeType type) {
        FSlimeNode n = getNode(index);
        if (n == null) return;
        n.setType(type);
        pcs.firePropertyChange("nodeType", null, type);
    }

    // =============================================================== Layout

    /**
     * Verteilt alle Knoten gleichmäßig auf einen Kreis um die Mitte.
     *
     * @param radius normierter Radius, sinnvoll 0.2&ndash;0.45
     */
    public void circleLayout(double radius) {
        circleLayout(radius, 0, nodes.size());
    }

    /**
     * Verteilt einen Teilbereich der Knoten auf einen Kreis &mdash; praktisch,
     * um einen zentralen Hub auszunehmen.
     *
     * @param radius normierter Radius
     * @param from   erster betroffener Index (inklusive)
     * @param to     letzter betroffener Index (exklusiv)
     */
    public void circleLayout(double radius, int from, int to) {
        int lo = Math.max(0, from);
        int hi = Math.min(nodes.size(), to);
        int n = hi - lo;
        if (n <= 0) return;
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + i * 2 * Math.PI / n;
            FSlimeNode node = nodes.get(lo + i);
            node.setX(0.5 + Math.cos(a) * radius);
            node.setY(0.5 + Math.sin(a) * radius);
        }
        pcs.firePropertyChange("layout", null, Integer.valueOf(n));
    }

    /** Ordnet alle Knoten in einem Raster an. */
    public void gridLayout(int columns, double inset) {
        int n = nodes.size();
        if (n == 0 || columns <= 0) return;
        int rows = (int) Math.ceil(n / (double) columns);
        double span = 1.0 - 2 * inset;
        for (int i = 0; i < n; i++) {
            int c = i % columns;
            int r = i / columns;
            double fx = columns == 1 ? 0.5 : c / (double) (columns - 1);
            double fy = rows == 1 ? 0.5 : r / (double) (rows - 1);
            nodes.get(i).setX(inset + fx * span);
            nodes.get(i).setY(inset + fy * span);
        }
        pcs.firePropertyChange("layout", null, Integer.valueOf(n));
    }

    // ================================================== FSlimeMoldModel

    @Override public int getNodeCount() { return nodes.size(); }

    @Override public FSlimeNode getNode(int index) {
        return valid(index) ? nodes.get(index) : null;
    }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    private boolean valid(int index) {
        return index >= 0 && index < nodes.size();
    }

    private void fireStructure() {
        pcs.firePropertyChange("structure", null, Integer.valueOf(nodes.size()));
    }

    // ============================================================= Beispiel

    /**
     * Beispielfeld nach dem berühmten Physarum-Experiment: eine große Zentrale
     * und neun Außenstationen. Wird vom no-arg-Konstruktor der Komponente
     * benutzt, damit im GUI-Builder sofort etwas wächst.
     */
    public static DefaultFSlimeMoldModel sample() {
        DefaultFSlimeMoldModel m = new DefaultFSlimeMoldModel();
        m.addNode("Zentrale", 0.50, 0.50, 3.0, FSlimeNodeType.HUB);
        m.addNode("Nord",     0.50, 0.14, 1.6);
        m.addNode("Nordost",  0.78, 0.24, 1.1);
        m.addNode("Ost",      0.88, 0.52, 1.5);
        m.addNode("Südost",   0.76, 0.80, 1.0);
        m.addNode("Süd",      0.48, 0.88, 1.7);
        m.addNode("Südwest",  0.22, 0.79, 0.9, FSlimeNodeType.OUTPOST);
        m.addNode("West",     0.12, 0.50, 1.4);
        m.addNode("Nordwest", 0.23, 0.23, 1.0, FSlimeNodeType.OUTPOST);
        m.addNode("Depot",    0.63, 0.38, 0.8, FSlimeNodeType.OUTPOST);
        return m;
    }
}
