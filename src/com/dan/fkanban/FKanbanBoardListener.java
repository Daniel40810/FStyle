package com.dan.fkanban;

import java.util.EventListener;

/** Wird benachrichtigt, wenn eine Karte per Drag in eine neue Spalte/Position bewegt wurde. */
public interface FKanbanBoardListener extends EventListener {
    void cardMoved(String cardId, String fromColumnId, String toColumnId, int toIndex);
}
