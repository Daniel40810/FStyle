package com.dan.fkanban;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Datenmodell für {@link FKanbanBoard}. {@code moveCard} ist der zentrale
 * Vertrag für Drag&amp;Drop-Umsortierung, auch spaltenübergreifend.
 */
public interface FKanbanModel {

    List<FKanbanColumn> getColumns();

    void addColumn(FKanbanColumn column);

    /** Verschiebt eine Karte (per ID gesucht) in eine Zielspalte an eine Zielposition. */
    void moveCard(String cardId, String toColumnId, int toIndex);

    void addCard(String columnId, FKanbanCard card);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);

    class DefaultFKanbanModel implements FKanbanModel {

        private final List<FKanbanColumn> columns = new ArrayList<FKanbanColumn>();
        private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

        public DefaultFKanbanModel() {
        }

        @Override
        public List<FKanbanColumn> getColumns() {
            return columns;
        }

        @Override
        public void addColumn(FKanbanColumn column) {
            columns.add(column);
            pcs.firePropertyChange("columns", null, columns);
        }

        @Override
        public void moveCard(String cardId, String toColumnId, int toIndex) {
            FKanbanCard moving = null;
            FKanbanColumn source = null;
            for (FKanbanColumn col : columns) {
                for (FKanbanCard c : col.getCards()) {
                    if (c.getId().equals(cardId)) {
                        moving = c;
                        source = col;
                        break;
                    }
                }
                if (moving != null) {
                    break;
                }
            }
            if (moving == null) {
                return;
            }
            FKanbanColumn target = findColumn(toColumnId);
            if (target == null) {
                return;
            }
            source.getCards().remove(moving);
            int idx = Math.max(0, Math.min(target.getCards().size(), toIndex));
            // Wenn innerhalb derselben Spalte nach hinten verschoben wird, wurde die
            // Quellposition durch das obige remove() bereits "verbraucht" — kein
            // gesonderter Ausgleich nötig, da toIndex sich auf die Liste NACH dem remove bezieht.
            target.getCards().add(idx, moving);
            pcs.firePropertyChange("cardMoved", source.getId(), target.getId());
        }

        @Override
        public void addCard(String columnId, FKanbanCard card) {
            FKanbanColumn col = findColumn(columnId);
            if (col == null) {
                return;
            }
            col.getCards().add(card);
            pcs.firePropertyChange("cards", null, card);
        }

        private FKanbanColumn findColumn(String id) {
            for (FKanbanColumn col : columns) {
                if (col.getId().equals(id)) {
                    return col;
                }
            }
            return null;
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
