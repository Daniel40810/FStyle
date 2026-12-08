package com.dan.fbreadcrumb;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mutable Standard-Implementierung von {@link FBreadcrumbModel}.
 * <p>
 * Typische Nutzung: eine Instanz pro Navigationskontext (z. B. Layer-Panel,
 * Datei-Explorer), {@link #push(String)}/{@link #pop()} bei Navigation,
 * {@link #popTo(int)} bei Klick auf einen älteren Eintrag.
 */
public class DefaultFBreadcrumbModel implements FBreadcrumbModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FBreadcrumbItem> items = new ArrayList<>();

    public DefaultFBreadcrumbModel() {
    }

    public DefaultFBreadcrumbModel(List<FBreadcrumbItem> initial) {
        this.items.addAll(initial);
    }

    @Override
    public List<FBreadcrumbItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    /** Ersetzt die komplette Spur (z. B. beim Öffnen eines neuen Kontexts). */
    public void setItems(List<FBreadcrumbItem> newItems) {
        List<FBreadcrumbItem> old = new ArrayList<>(items);
        items.clear();
        items.addAll(newItems);
        pcs.firePropertyChange("items", old, getItems());
    }

    /** Hängt einen weiteren Eintrag ans Ende an (z. B. beim Hineinnavigieren). */
    public void push(String label) {
        push(new FBreadcrumbItem(label));
    }

    public void push(FBreadcrumbItem item) {
        List<FBreadcrumbItem> old = new ArrayList<>(items);
        items.add(item);
        pcs.firePropertyChange("items", old, getItems());
    }

    /** Entfernt den letzten Eintrag (z. B. "Zurück"). Kein Effekt wenn leer. */
    public void pop() {
        if (items.isEmpty()) {
            return;
        }
        List<FBreadcrumbItem> old = new ArrayList<>(items);
        items.remove(items.size() - 1);
        pcs.firePropertyChange("items", old, getItems());
    }

    /**
     * Kürzt die Spur auf die ersten {@code index + 1} Einträge — das Standard-
     * verhalten bei Klick auf einen Breadcrumb-Eintrag ("zurück zu diesem Punkt").
     */
    public void popTo(int index) {
        if (index < 0 || index >= items.size() - 1) {
            return;
        }
        List<FBreadcrumbItem> old = new ArrayList<>(items);
        while (items.size() > index + 1) {
            items.remove(items.size() - 1);
        }
        pcs.firePropertyChange("items", old, getItems());
    }

    public void clear() {
        if (items.isEmpty()) {
            return;
        }
        List<FBreadcrumbItem> old = new ArrayList<>(items);
        items.clear();
        pcs.firePropertyChange("items", old, getItems());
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
