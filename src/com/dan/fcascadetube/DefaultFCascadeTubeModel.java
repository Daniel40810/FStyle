package com.dan.fcascadetube;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FCascadeTubeModel}.
 *
 * <p>Hält einen {@link FCascadeNode}-Baum und meldet Strukturänderungen über
 * {@link #refresh()}. Für den schnellen Aufbau gibt es {@link #addTop(String)}
 * und {@link #ofPaths(String, String...)}, das eine flache Pfadliste
 * (&bdquo;A/B/C&ldquo;) in einen Baum übersetzt.</p>
 *
 * <pre>{@code
 * DefaultFCascadeTubeModel m = DefaultFCascadeTubeModel.ofPaths("/",
 *     "Säuren/Salzsäure", "Säuren/Essigsäure", "Basen/Natronlauge");
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFCascadeTubeModel implements FCascadeTubeModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private FCascadeNode root;

    public DefaultFCascadeTubeModel() {
        this.root = new FCascadeNode("Wurzel");
    }

    public DefaultFCascadeTubeModel(FCascadeNode root) {
        this.root = root != null ? root : new FCascadeNode("Wurzel");
    }

    /**
     * Baut einen Baum aus Pfadangaben.
     *
     * @param separator Trennzeichen, z.&nbsp;B. {@code "/"}
     * @param paths     Pfade wie {@code "Säuren/Salzsäure"}; leere Segmente
     *                  werden übersprungen
     */
    public static DefaultFCascadeTubeModel ofPaths(String separator, String... paths) {
        DefaultFCascadeTubeModel m = new DefaultFCascadeTubeModel();
        if (paths == null) return m;
        String sep = (separator == null || separator.length() == 0) ? "/" : separator;

        for (String p : paths) {
            if (p == null || p.length() == 0) continue;
            FCascadeNode cur = m.root;
            int from = 0;
            while (from <= p.length()) {
                int idx = p.indexOf(sep, from);
                String seg = idx < 0 ? p.substring(from) : p.substring(from, idx);
                if (seg.length() > 0) {
                    FCascadeNode next = findChild(cur, seg);
                    cur = next != null ? next : cur.addChild(seg);
                }
                if (idx < 0) break;
                from = idx + sep.length();
            }
        }
        return m;
    }

    /** Flache Liste ohne Hierarchie &mdash; alle Einträge im ersten Röhrchen. */
    public static DefaultFCascadeTubeModel of(String... labels) {
        DefaultFCascadeTubeModel m = new DefaultFCascadeTubeModel();
        if (labels != null) {
            for (String l : labels) m.root.addChild(l);
        }
        return m;
    }

    private static FCascadeNode findChild(FCascadeNode parent, String label) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            FCascadeNode c = parent.getChild(i);
            if (c != null && c.getLabel().equals(label)) return c;
        }
        return null;
    }

    // ============================================================ Aufbau

    /** Legt einen Knoten direkt unter der Wurzel an und gibt ihn zurück. */
    public FCascadeNode addTop(String label) {
        FCascadeNode n = root.addChild(label);
        refresh();
        return n;
    }

    /** Legt einen Knoten direkt unter der Wurzel an und gibt ihn zurück. */
    public FCascadeNode addTop(String label, Object value) {
        FCascadeNode n = root.addChild(label, value);
        refresh();
        return n;
    }

    /** Meldet eine Strukturänderung an alle Listener. */
    public void refresh() {
        pcs.firePropertyChange("root", null, root);
    }

    /** Anzahl aller Knoten unterhalb der Wurzel (ohne die Wurzel selbst). */
    public int getTotalNodeCount() {
        return count(root) - 1;
    }

    private static int count(FCascadeNode n) {
        if (n == null) return 0;
        int c = 1;
        for (int i = 0; i < n.getChildCount(); i++) c += count(n.getChild(i));
        return c;
    }

    /** Größte Tiefe des Baums; eine reine Blattliste liefert 1. */
    public int getMaxDepth() {
        return depth(root);
    }

    private static int depth(FCascadeNode n) {
        if (n == null || n.getChildCount() == 0) return 0;
        int max = 0;
        for (int i = 0; i < n.getChildCount(); i++) {
            max = Math.max(max, depth(n.getChild(i)));
        }
        return max + 1;
    }

    /**
     * Sucht den ersten Knoten, dessen Nutzwert {@code value} entspricht
     * (Tiefensuche); {@code null} wenn nicht gefunden.
     */
    public FCascadeNode findByValue(Object value) {
        return findByValue(root, value);
    }

    private static FCascadeNode findByValue(FCascadeNode n, Object value) {
        if (n == null) return null;
        for (int i = 0; i < n.getChildCount(); i++) {
            FCascadeNode c = n.getChild(i);
            Object v = c.getValue();
            if (v == null ? value == null : v.equals(value)) return c;
            FCascadeNode deep = findByValue(c, value);
            if (deep != null) return deep;
        }
        return null;
    }

    /** Alle Blätter des Baums in Dokumentreihenfolge. */
    public List<FCascadeNode> getLeaves() {
        List<FCascadeNode> out = new ArrayList<FCascadeNode>();
        collectLeaves(root, out);
        return out;
    }

    private static void collectLeaves(FCascadeNode n, List<FCascadeNode> out) {
        if (n == null) return;
        for (int i = 0; i < n.getChildCount(); i++) {
            FCascadeNode c = n.getChild(i);
            if (c.isLeaf()) out.add(c); else collectLeaves(c, out);
        }
    }

    // ============================================================ Properties

    @Override public FCascadeNode getRoot() { return root; }

    public void setRoot(FCascadeNode r) {
        this.root = r != null ? r : new FCascadeNode("Wurzel");
        refresh();
    }

    // ============================================================ Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.removePropertyChangeListener(l);
    }
}
