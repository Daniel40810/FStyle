package com.dan.fdraghandle;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FDragHandleList}.
 * Mutiert kein Model, startet keine Timer.
 */
public final class FDragHandleListStyler {

    public int rowHeight = 44;
    public FGripStyle gripStyle = FGripStyle.DOTS;
    public int arc = 12;

    public FDragHandleListStyler() {
    }

    public void apply(FDragHandleList list) {
        list.setRowHeight(rowHeight);
        list.setGripStyle(gripStyle);
        list.setArc(arc);
    }

    public static FDragHandleListStyler compact() {
        FDragHandleListStyler s = new FDragHandleListStyler();
        s.rowHeight = 32;
        s.arc = 8;
        s.gripStyle = FGripStyle.LINES;
        return s;
    }

    public static FDragHandleListStyler spacious() {
        FDragHandleListStyler s = new FDragHandleListStyler();
        s.rowHeight = 56;
        s.arc = 16;
        s.gripStyle = FGripStyle.DOTS;
        return s;
    }
}
