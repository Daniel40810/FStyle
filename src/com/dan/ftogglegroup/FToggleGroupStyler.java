package com.dan.ftogglegroup;

/** Wiederverwendbares Aussehens-Preset für {@link FToggleGroup}. */
public final class FToggleGroupStyler {

    public int arc = 16;
    public int segmentHeight = 32;

    public FToggleGroupStyler() {
    }

    public void apply(FToggleGroup group) {
        group.setArc(arc);
        group.setSegmentHeight(segmentHeight);
    }

    public static FToggleGroupStyler compact() {
        FToggleGroupStyler s = new FToggleGroupStyler();
        s.segmentHeight = 24;
        s.arc = 12;
        return s;
    }

    public static FToggleGroupStyler pill() {
        FToggleGroupStyler s = new FToggleGroupStyler();
        s.segmentHeight = 36;
        s.arc = 18;
        return s;
    }
}
