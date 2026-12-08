package com.dan.fpropertygrid;

/** Wiederverwendbares Preset für {@link FPropertyGrid}. */
public final class FPropertyGridStyler {

    public int rowHeight = 28;
    public float labelColRatio = 0.45f;

    public FPropertyGridStyler() {
    }

    public void apply(FPropertyGrid grid) {
        grid.setRowHeight(rowHeight);
        grid.setLabelColRatio(labelColRatio);
    }

    public static FPropertyGridStyler compact() {
        FPropertyGridStyler s = new FPropertyGridStyler();
        s.rowHeight = 22;
        return s;
    }

    public static FPropertyGridStyler wideLabels() {
        FPropertyGridStyler s = new FPropertyGridStyler();
        s.labelColRatio = 0.6f;
        return s;
    }
}
