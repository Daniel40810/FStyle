package com.dan.fkanban;

/** Wiederverwendbares Aussehens-Preset für {@link FKanbanBoard}. */
public final class FKanbanBoardStyler {

    public int columnWidth = 220;
    public int cardHeight = 76;
    public int arc = 12;

    public FKanbanBoardStyler() {
    }

    public void apply(FKanbanBoard board) {
        board.setColumnWidth(columnWidth);
        board.setCardHeight(cardHeight);
        board.setArc(arc);
    }

    public static FKanbanBoardStyler compact() {
        FKanbanBoardStyler s = new FKanbanBoardStyler();
        s.columnWidth = 180;
        s.cardHeight = 60;
        s.arc = 8;
        return s;
    }

    public static FKanbanBoardStyler spacious() {
        FKanbanBoardStyler s = new FKanbanBoardStyler();
        s.columnWidth = 260;
        s.cardHeight = 92;
        s.arc = 16;
        return s;
    }
}
