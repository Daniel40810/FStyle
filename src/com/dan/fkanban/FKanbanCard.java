package com.dan.fkanban;

/** Eine einzelne Karte im Kanban-Board. */
public interface FKanbanCard {

    String getId();

    String getTitle();

    /** Darf {@code null} liefern (keine Beschreibung). */
    String getDescription();

    FCardPriority getPriority();

    class DefaultFKanbanCard implements FKanbanCard {
        private final String id;
        private final String title;
        private final String description;
        private final FCardPriority priority;

        public DefaultFKanbanCard(String id, String title) {
            this(id, title, null, FCardPriority.NONE);
        }

        public DefaultFKanbanCard(String id, String title, String description, FCardPriority priority) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.priority = priority == null ? FCardPriority.NONE : priority;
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
        public String getDescription() {
            return description;
        }

        @Override
        public FCardPriority getPriority() {
            return priority;
        }
    }
}
