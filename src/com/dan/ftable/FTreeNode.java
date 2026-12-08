package com.dan.ftable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Generischer Hierarchie-Knoten fuer {@link FTreeTable}.
 *
 * <p>Traegt ein beliebiges Nutzdaten-Objekt ({@code userObject}), eine Liste
 * von Kind-Knoten sowie den eigenen Expand-Zustand. F-Praefix gegen
 * JDK-Kollision (vgl. {@code javax.swing.tree.TreeNode}).</p>
 *
 * <p>Die {@code id} identifiziert den Knoten eindeutig ueber Rebuild-Zyklen
 * hinweg (z. B. fuer Expand-State-Persistenz oder Re-Selektion nach einem
 * {@code fireTableDataChanged()}). Wird keine {@code id} uebergeben, wird
 * eine fortlaufende erzeugt — fuer rein transiente Baeume ausreichend, fuer
 * dauerhafte Zustandsspeicherung sollte der Aufrufer eine stabile,
 * fachliche ID vergeben (z. B. Primaerschluessel).</p>
 */
public class FTreeNode<T> {

    private static final AtomicLong SEQ = new AtomicLong(0);

    private final String id;
    private T userObject;
    private FTreeNode<T> parent;
    private final List<FTreeNode<T>> children = new ArrayList<FTreeNode<T>>();
    private boolean expanded = false;

    public FTreeNode(T userObject) {
        this("node-" + SEQ.incrementAndGet(), userObject);
    }

    public FTreeNode(String id, T userObject) {
        if (id == null) {
            throw new IllegalArgumentException("id darf nicht null sein");
        }
        this.id = id;
        this.userObject = userObject;
    }

    // ---- Struktur ----------------------------------------------------

    public FTreeNode<T> addChild(FTreeNode<T> child) {
        if (child == null) {
            return this;
        }
        child.parent = this;
        children.add(child);
        return this;
    }

    public FTreeNode<T> addChildren(List<FTreeNode<T>> newChildren) {
        if (newChildren != null) {
            for (FTreeNode<T> c : newChildren) {
                addChild(c);
            }
        }
        return this;
    }

    public void removeChild(FTreeNode<T> child) {
        if (children.remove(child) && child != null) {
            child.parent = null;
        }
    }

    public void clearChildren() {
        for (FTreeNode<T> c : children) {
            c.parent = null;
        }
        children.clear();
    }

    public List<FTreeNode<T>> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public int getChildCount() {
        return children.size();
    }

    public boolean isLeaf() {
        return children.isEmpty();
    }

    public FTreeNode<T> getParent() {
        return parent;
    }

    /** Tiefe im Baum; Wurzel(en) = 0. */
    public int getDepth() {
        int depth = 0;
        FTreeNode<T> p = parent;
        while (p != null) {
            depth++;
            p = p.parent;
        }
        return depth;
    }

    // ---- Expand-Zustand ------------------------------------------------

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        if (!isLeaf()) {
            this.expanded = expanded;
        }
    }

    public void toggle() {
        setExpanded(!expanded);
    }

    // ---- Daten -----------------------------------------------------------

    public String getId() {
        return id;
    }

    public T getUserObject() {
        return userObject;
    }

    public void setUserObject(T userObject) {
        this.userObject = userObject;
    }

    @Override
    public String toString() {
        return "FTreeNode[" + id + ", " + userObject + "]";
    }
}
