package com.dan.fmobiletree;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ein Knoten im FMobileTree-Mobile.
 *
 * <p>Ein Knoten ist sowohl Datenbehälter als auch Baum-Element:
 * Er kennt seine Kinder, seinen Label-Text, einen numerischen Wert
 * (steuert das Gewicht auf dem Balken → beeinflusst die Balance)
 * und eine optionale Farbe für die Knotenkugel.
 *
 * <p>Strukturelle Änderungen (addChild/removeChild) feuern PropertyChange "children".
 * Wertänderungen feuern PropertyChange "value".
 */
public class FMobileNode {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private String          label;
    private double          value;      // >0: beeinflusst Balkenbalance
    private Color           color;      // null = Theme-gesteuert
    private String          detail;     // Hover-Tooltip-Text
    private boolean         expanded    = true;
    private FMobileNode     parent;
    private final List<FMobileNode> children = new ArrayList<>();

    /** Einfacher Konstruktor. */
    public FMobileNode(String label) {
        this.label = label != null ? label : "";
        this.value = 1.0;
    }

    /** Konstruktor mit Wert. */
    public FMobileNode(String label, double value) {
        this(label);
        this.value = Math.max(0.01, value);
    }

    /** Vollständiger Konstruktor. */
    public FMobileNode(String label, double value, Color color, String detail) {
        this(label, value);
        this.color  = color;
        this.detail = detail;
    }

    // ---- Baum-Manipulation ------------------------------------------------

    public FMobileNode addChild(FMobileNode child) {
        if (child == null) throw new IllegalArgumentException("child must not be null");
        if (child.parent != null) child.parent.removeChild(child);
        child.parent = this;
        children.add(child);
        pcs.firePropertyChange("children", null, Collections.unmodifiableList(children));
        return this; // fluent
    }

    public boolean removeChild(FMobileNode child) {
        boolean ok = children.remove(child);
        if (ok) {
            child.parent = null;
            pcs.firePropertyChange("children", null, Collections.unmodifiableList(children));
        }
        return ok;
    }

    public void toggle() {
        setExpanded(!expanded);
    }

    // ---- Getters / Setters -----------------------------------------------

    public String getLabel()                  { return label; }
    public void   setLabel(String l)          {
        String old = label; label = l != null ? l : "";
        pcs.firePropertyChange("label", old, label);
    }

    public double getValue()                  { return value; }
    public void   setValue(double v)          {
        double old = value; value = Math.max(0.01, v);
        pcs.firePropertyChange("value", old, value);
    }

    public Color  getColor()                  { return color; }
    public void   setColor(Color c)           { color = c; pcs.firePropertyChange("color", null, c); }

    public String getDetail()                 { return detail; }
    public void   setDetail(String d)         { detail = d; }

    public boolean isExpanded()               { return expanded; }
    public void    setExpanded(boolean e)     {
        boolean old = expanded; expanded = e;
        pcs.firePropertyChange("expanded", old, expanded);
    }

    public boolean isLeaf()                   { return children.isEmpty(); }
    public FMobileNode getParent()            { return parent; }
    public List<FMobileNode> getChildren()    { return Collections.unmodifiableList(children); }
    public int getChildCount()                { return children.size(); }

    /** Gesamtgewicht dieses Teilbaums (Summe aller Werte). */
    public double getTotalWeight() {
        if (children.isEmpty()) return value;
        double sum = value;
        for (FMobileNode c : children) sum += c.getTotalWeight();
        return sum;
    }

    /** Tiefe im Baum (Wurzel = 0). */
    public int getDepth() {
        return parent == null ? 0 : parent.getDepth() + 1;
    }

    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    @Override public String toString() {
        return "FMobileNode[" + label + " v=" + value + " children=" + children.size() + "]";
    }
}
