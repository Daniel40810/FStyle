package com.dan.fconstellationtree;

import com.dan.ficons.FIcon;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ein Stern in der {@link FConstellationTree}-Karte &mdash; reiner
 * Daten-Container.
 *
 * <p>Sterne bilden eine Hierarchie. {@link #getMagnitude() magnitude} bestimmt
 * die Leuchtkraft (Größe und Helligkeit), {@link #getTint() tint} die
 * Eigenfarbe. Ein Stern mit Kindern lässt sich auf- und zuklappen; beim
 * Aufklappen werden die Kinder mit einem Impuls nach außen geworfen und pendeln
 * sich über die Federsimulation ein.</p>
 *
 * <p>JavaBean: public no-arg Konstruktor, Getter/Setter für alle Properties.</p>
 *
 * @author com.dan
 */
public class FStarNode {

    private String id;
    private String label = "";
    private String tooltip;
    private FIcon icon;
    private Color tint;
    private double magnitude = 0.5;
    private int badgeCount;
    private boolean expanded;
    private boolean enabled = true;
    private Object userObject;

    private final List<FStarNode> children = new ArrayList<FStarNode>();
    private FStarNode parent;

    public FStarNode() { }

    public FStarNode(String label) {
        this.label = label == null ? "" : label;
    }

    public FStarNode(String label, FIcon icon) {
        this(label);
        this.icon = icon;
    }

    public FStarNode(String id, String label, FIcon icon) {
        this(label, icon);
        this.id = id;
    }

    // ============================================================== Hierarchie

    /** Hängt {@code child} an und liefert <b>diesen</b> Stern (Fluent-Aufbau). */
    public FStarNode addChild(FStarNode child) {
        if (child != null && child != this && child.parent == null) {
            child.parent = this;
            children.add(child);
        }
        return this;
    }

    /** Legt ein Kind an und liefert das <b>Kind</b> zurück. */
    public FStarNode child(String label, FIcon icon) {
        FStarNode c = new FStarNode(label, icon);
        addChild(c);
        return c;
    }

    public void removeChild(FStarNode child) {
        if (child != null && children.remove(child)) child.parent = null;
    }

    public void clearChildren() {
        for (int i = 0; i < children.size(); i++) children.get(i).parent = null;
        children.clear();
    }

    /** Unveränderliche Sicht auf die Kinder. */
    public List<FStarNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public int getChildCount() { return children.size(); }

    public boolean isLeaf() { return children.isEmpty(); }

    public FStarNode getParent() { return parent; }

    /** Tiefe im Baum; die Wurzel hat 0. */
    public int getDepth() {
        int d = 0;
        FStarNode p = parent;
        while (p != null) { d++; p = p.parent; }
        return d;
    }

    // ============================================================== Properties

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Hover-Text; fällt auf {@link #getLabel()} zurück, wenn nicht gesetzt. */
    public String getTooltip() { return tooltip != null ? tooltip : label; }
    public void setTooltip(String tooltip) { this.tooltip = tooltip; }

    public FIcon getIcon() { return icon; }
    public void setIcon(FIcon icon) { this.icon = icon; }

    /** Eigenfarbe; {@code null} = Farbe aus dem Styler, abhängig von der Tiefe. */
    public Color getTint() { return tint; }
    public void setTint(Color tint) { this.tint = tint; }

    /** Leuchtkraft 0..1 &mdash; steuert Radius und Helligkeit des Sterns. */
    public double getMagnitude() { return magnitude; }
    public void setMagnitude(double m) {
        this.magnitude = m < 0 ? 0 : (m > 1 ? 1 : m);
    }

    /** Zahl im Badge; {@code <= 0} blendet das Badge aus. */
    public int getBadgeCount() { return badgeCount; }
    public void setBadgeCount(int badgeCount) { this.badgeCount = badgeCount; }

    /** Ob die Kinder dieses Sterns sichtbar sind. */
    public boolean isExpanded() { return expanded; }
    public void setExpanded(boolean expanded) { this.expanded = expanded; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Object getUserObject() { return userObject; }
    public void setUserObject(Object userObject) { this.userObject = userObject; }

    @Override
    public String toString() { return label; }
}
