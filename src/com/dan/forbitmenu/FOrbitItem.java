package com.dan.forbitmenu;

import com.dan.ficons.FIcon;
import com.dan.ficons.FIconType;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ein Satellit des {@link FOrbitMenu} &mdash; reiner Daten-Container.
 *
 * <p>Ein Item trägt ein Symbol ({@link FIcon}, üblicherweise ein
 * {@link FIconType}), eine Beschriftung, optional einen Badge-Zähler, eine
 * eigene Tönung und beliebig viele <b>Kinder</b>. Items mit Kindern öffnen beim
 * Anklicken die nächste Orbit-Ebene (Drill-Down), statt eine Auswahl
 * auszulösen.</p>
 *
 * <p>JavaBean: public no-arg Konstruktor, Getter/Setter für alle Properties.</p>
 *
 * @author com.dan
 */
public class FOrbitItem {

    private String id;
    private String label = "";
    private String tooltip;
    private FIcon icon;
    private boolean enabled = true;
    private int badgeCount;
    private Color tint;
    private Object userObject;

    private final List<FOrbitItem> children = new ArrayList<FOrbitItem>();

    /** Elternknoten &mdash; wird von {@link #addChild(FOrbitItem)} gesetzt. */
    private FOrbitItem parent;

    public FOrbitItem() { }

    public FOrbitItem(String label, FIcon icon) {
        this.label = label;
        this.icon = icon;
    }

    public FOrbitItem(String id, String label, FIcon icon) {
        this.id = id;
        this.label = label;
        this.icon = icon;
    }

    // ============================================================== Kinder

    /** Hängt {@code child} an und liefert <b>dieses</b> Item (Fluent-Aufbau). */
    public FOrbitItem addChild(FOrbitItem child) {
        if (child != null && child != this) {
            child.parent = this;
            children.add(child);
        }
        return this;
    }

    /** Bequemer Kurzweg: legt ein Kind an und liefert das <b>Kind</b> zurück. */
    public FOrbitItem child(String label, FIcon icon) {
        FOrbitItem c = new FOrbitItem(label, icon);
        addChild(c);
        return c;
    }

    public void removeChild(FOrbitItem child) {
        if (child != null && children.remove(child)) {
            child.parent = null;
        }
    }

    public void clearChildren() {
        for (FOrbitItem c : children) {
            c.parent = null;
        }
        children.clear();
    }

    /** Unveränderliche Sicht auf die Kinder. */
    public List<FOrbitItem> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public int getChildCount() { return children.size(); }

    public boolean isLeaf() { return children.isEmpty(); }

    public FOrbitItem getParent() { return parent; }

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

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /** Zahl im Badge; {@code <= 0} blendet das Badge aus. */
    public int getBadgeCount() { return badgeCount; }
    public void setBadgeCount(int badgeCount) { this.badgeCount = badgeCount; }

    /** Individuelle Tönung; {@code null} = Farbe aus dem Styler/Theme. */
    public Color getTint() { return tint; }
    public void setTint(Color tint) { this.tint = tint; }

    public Object getUserObject() { return userObject; }
    public void setUserObject(Object userObject) { this.userObject = userObject; }

    @Override
    public String toString() { return label; }
}
