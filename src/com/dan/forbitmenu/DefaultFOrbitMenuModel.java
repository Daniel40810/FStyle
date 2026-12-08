package com.dan.forbitmenu;

import com.dan.ficons.FIcon;
import com.dan.ficons.FIconType;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FOrbitMenuModel}.
 *
 * <pre>{@code
 * DefaultFOrbitMenuModel m = new DefaultFOrbitMenuModel();
 * m.add("Suchen",  FIconType.SEARCH);
 * FOrbitItem geo = m.add("Geo", FIconType.GEO);
 * geo.child("Standort", FIconType.LOCATION);
 * geo.child("Hafen",    FIconType.HARBOR);
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFOrbitMenuModel implements FOrbitMenuModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FOrbitItem> roots = new ArrayList<FOrbitItem>();

    private FOrbitItem rootItem = new FOrbitItem("root", "Menü", FIconType.MENU);

    public DefaultFOrbitMenuModel() { }

    public DefaultFOrbitMenuModel(FOrbitItem... items) {
        if (items != null) {
            roots.addAll(Arrays.asList(items));
        }
    }

    // ============================================================== Aufbau

    /** Legt ein Wurzel-Item an und liefert es zurück. */
    public FOrbitItem add(String label, FIcon icon) {
        FOrbitItem it = new FOrbitItem(label, icon);
        add(it);
        return it;
    }

    public void add(FOrbitItem item) {
        if (item == null) return;
        roots.add(item);
        fireChanged();
    }

    public void remove(FOrbitItem item) {
        if (item != null && roots.remove(item)) {
            fireChanged();
        }
    }

    public void clear() {
        roots.clear();
        fireChanged();
    }

    /** Ersetzt alle Wurzel-Items in einem Rutsch (eine Benachrichtigung). */
    public void setRootItems(List<FOrbitItem> items) {
        roots.clear();
        if (items != null) roots.addAll(items);
        fireChanged();
    }

    /**
     * Baut ein kleines Beispiel-Menü &mdash; nützlich für den GUI-Builder,
     * damit die Palette-Instanz nicht leer aussieht.
     */
    public static DefaultFOrbitMenuModel sample() {
        DefaultFOrbitMenuModel m = new DefaultFOrbitMenuModel();
        m.add("Suchen", FIconType.SEARCH);
        m.add("Hinzufügen", FIconType.ADD);
        m.add("Bearbeiten", FIconType.EDIT);
        m.add("Speichern", FIconType.SAVE);
        m.add("Löschen", FIconType.DELETE);
        m.add("Einstellungen", FIconType.SETTINGS);
        return m;
    }

    // ============================================================== Vertrag

    @Override
    public List<FOrbitItem> getRootItems() {
        return Collections.unmodifiableList(roots);
    }

    @Override
    public List<FOrbitItem> getChildren(FOrbitItem parent) {
        return parent == null ? getRootItems() : parent.getChildren();
    }

    @Override
    public FOrbitItem getRootItem() { return rootItem; }

    public void setRootItem(FOrbitItem item) {
        this.rootItem = item;
        fireChanged();
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.removePropertyChangeListener(l);
    }

    /**
     * Meldet eine strukturelle Änderung &mdash; nach direkten Änderungen an
     * bereits eingehängten {@link FOrbitItem}s manuell aufrufen.
     */
    public void fireChanged() {
        pcs.firePropertyChange(PROP_ITEMS, null, roots);
    }
}
