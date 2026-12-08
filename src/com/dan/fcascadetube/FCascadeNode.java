package com.dan.fcascadetube;

import com.dan.ficons.FIconType;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ein Knoten der {@link FCascadeTube}-Hierarchie &mdash; eine Flüssigkeitsschicht
 * im Röhrchen.
 *
 * <p>Knoten mit Kindern sind Ordner: ihre Auswahl lässt einen Tropfen ins nächste
 * Röhrchen laufen, das dann die Kinder als neue Schichten zeigt. Knoten ohne
 * Kinder sind Blätter und schließen die Auswahl ab.</p>
 *
 * <p>{@link #getVolume()} steuert die relative Schichtdicke &mdash; so lassen
 * sich wichtige Einträge dicker gießen als Randfälle.</p>
 *
 * <pre>{@code
 * FCascadeNode root = new FCascadeNode("Wurzel");
 * FCascadeNode säuren = root.addChild("Säuren").withIcon(FIconType.DATABASE);
 * säuren.addChild("Salzsäure", "HCl").withDetail("stark");
 * säuren.addChild("Essigsäure", "AcOH").withDetail("schwach");
 * }</pre>
 *
 * @author com.dan
 */
public class FCascadeNode {

    private String    label   = "";
    private Object    value;
    private String    detail;
    private FIconType icon;
    private Color     color;
    private double    volume  = 1.0;
    private boolean   enabled = true;

    private final List<FCascadeNode> children = new ArrayList<FCascadeNode>();
    private transient FCascadeNode parent;

    // ============================================================ Konstruktoren

    public FCascadeNode() { }

    public FCascadeNode(String label) {
        this(label, label);
    }

    public FCascadeNode(String label, Object value) {
        this.label = label == null ? "" : label;
        this.value = value;
    }

    // ============================================================ Baumaufbau

    /** Hängt {@code child} an und gibt <b>das Kind</b> zurück (Fluent-Aufbau). */
    public FCascadeNode addChild(FCascadeNode child) {
        if (child == null || child == this) return child;
        child.parent = this;
        children.add(child);
        return child;
    }

    /** Legt ein Kind mit Beschriftung an und gibt es zurück. */
    public FCascadeNode addChild(String label) {
        return addChild(new FCascadeNode(label));
    }

    /** Legt ein Kind mit Beschriftung und Nutzwert an und gibt es zurück. */
    public FCascadeNode addChild(String label, Object value) {
        return addChild(new FCascadeNode(label, value));
    }

    /** Legt mehrere Blätter auf einmal an und gibt <b>diesen</b> Knoten zurück. */
    public FCascadeNode addLeaves(String... labels) {
        if (labels != null) {
            for (String l : labels) addChild(new FCascadeNode(l));
        }
        return this;
    }

    /** Entfernt ein Kind. */
    public void removeChild(FCascadeNode child) {
        if (child == null) return;
        if (children.remove(child)) child.parent = null;
    }

    /** Entfernt alle Kinder. */
    public void clearChildren() {
        for (int i = 0; i < children.size(); i++) children.get(i).parent = null;
        children.clear();
    }

    /** Unveränderliche Sicht auf die Kinder. */
    public List<FCascadeNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public int getChildCount() { return children.size(); }

    /** Kind an {@code index} oder {@code null}. */
    public FCascadeNode getChild(int index) {
        if (index < 0 || index >= children.size()) return null;
        return children.get(index);
    }

    /** Position von {@code child} unter den Kindern; {@code -1} wenn nicht enthalten. */
    public int indexOfChild(FCascadeNode child) {
        return children.indexOf(child);
    }

    /** {@code true}, wenn der Knoten keine Kinder hat. */
    public boolean isLeaf() { return children.isEmpty(); }

    /** Elternknoten oder {@code null} bei der Wurzel. */
    public FCascadeNode getParent() { return parent; }

    /** Tiefe im Baum; die Wurzel liefert 0. */
    public int getDepth() {
        int d = 0;
        FCascadeNode p = parent;
        while (p != null) { d++; p = p.getParent(); }
        return d;
    }

    /** Pfad von der Wurzel bis zu diesem Knoten (inklusive). */
    public List<FCascadeNode> getPath() {
        List<FCascadeNode> out = new ArrayList<FCascadeNode>();
        FCascadeNode n = this;
        while (n != null) { out.add(0, n); n = n.getParent(); }
        return out;
    }

    // ============================================================ Fluent-API

    public FCascadeNode withDetail(String detail) {
        this.detail = detail;
        return this;
    }

    public FCascadeNode withIcon(FIconType icon) {
        this.icon = icon;
        return this;
    }

    public FCascadeNode withColor(Color color) {
        this.color = color;
        return this;
    }

    public FCascadeNode withValue(Object value) {
        this.value = value;
        return this;
    }

    /** Setzt die relative Schichtdicke und gibt {@code this} zurück. */
    public FCascadeNode withVolume(double v) {
        setVolume(v);
        return this;
    }

    // ============================================================ Properties

    /** Sichtbare Beschriftung. */
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Nutzwert; fällt auf {@link #getLabel()} zurück, wenn nicht gesetzt. */
    public Object getValue() { return value != null ? value : label; }
    public void setValue(Object value) { this.value = value; }

    /** Zweite Zeile im Chip und im Readout (optional). */
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    /** Optionales Glyph auf der Schicht. */
    public FIconType getIcon() { return icon; }
    public void setIcon(FIconType icon) { this.icon = icon; }

    /** Eigenfarbe; {@code null} überlässt die Farbe dem {@link FCascadeTint}. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    /** Relative Schichtdicke, sinnvoll 0.3&ndash;4.0. */
    public double getVolume() { return volume; }
    public void setVolume(double v) {
        this.volume = v < 0.15 ? 0.15 : (v > 5.0 ? 5.0 : v);
    }

    /** Deaktivierte Knoten werden gezeichnet, sind aber nicht wählbar. */
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /** {@code true}, wenn {@code needle} (bereits kleingeschrieben) passt. */
    public boolean matches(String needle) {
        if (needle == null || needle.length() == 0) return true;
        if (label.toLowerCase().contains(needle)) return true;
        if (detail != null && detail.toLowerCase().contains(needle)) return true;
        Object v = getValue();
        return v != null && String.valueOf(v).toLowerCase().contains(needle);
    }

    @Override
    public String toString() { return label; }
}
