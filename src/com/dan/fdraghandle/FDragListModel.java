package com.dan.fdraghandle;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Datenmodell für {@link FDragHandleList}. Die Komponente rendert
 * ausschließlich aus diesem Model, {@code moveItem} ist der zentrale
 * Reorder-Vertrag.
 */
public interface FDragListModel {

    int getItemCount();

    FDragItem getItem(int index);

    /** Verschiebt das Element an {@code fromIndex} an die Position {@code toIndex}. */
    void moveItem(int fromIndex, int toIndex);

    void addItem(FDragItem item);

    void removeItem(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);

    /** Einfaches, veränderbares Standard-Model auf Basis einer ArrayList. */
    class DefaultFDragListModel implements FDragListModel {

        private final List<FDragItem> items = new ArrayList<FDragItem>();
        private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

        public DefaultFDragListModel() {
        }

        public DefaultFDragListModel(List<FDragItem> initial) {
            items.addAll(initial);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @Override
        public FDragItem getItem(int index) {
            return items.get(index);
        }

        @Override
        public void moveItem(int fromIndex, int toIndex) {
            if (fromIndex == toIndex || fromIndex < 0 || fromIndex >= items.size()) {
                return;
            }
            toIndex = Math.max(0, Math.min(items.size() - 1, toIndex));
            FDragItem moved = items.remove(fromIndex);
            items.add(toIndex, moved);
            pcs.firePropertyChange("items", null, items);
        }

        @Override
        public void addItem(FDragItem item) {
            items.add(item);
            pcs.firePropertyChange("items", null, items);
        }

        @Override
        public void removeItem(int index) {
            if (index < 0 || index >= items.size()) {
                return;
            }
            items.remove(index);
            pcs.firePropertyChange("items", null, items);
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
}
