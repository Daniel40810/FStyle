package com.dan.fkanban;

import java.util.ArrayList;
import java.util.List;

/** Eine Spalte des Kanban-Boards (z. B. "Offen" / "In Arbeit" / "Fertig"). */
public interface FKanbanColumn {

    String getId();

    String getTitle();

    List<FKanbanCard> getCards();

    class DefaultFKanbanColumn implements FKanbanColumn {
        private final String id;
        private final String title;
        private final List<FKanbanCard> cards = new ArrayList<FKanbanCard>();

        public DefaultFKanbanColumn(String id, String title) {
            this.id = id;
            this.title = title;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public String getTitle() {
            return title;
        }

        @Override
        public List<FKanbanCard> getCards() {
            return cards;
        }
    }
}
