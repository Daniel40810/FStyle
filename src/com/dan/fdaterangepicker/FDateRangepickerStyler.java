package com.dan.fdaterangepicker;

/** Wiederverwendbares Aussehens-Preset für {@link FDateRangepicker}. */
public final class FDateRangepickerStyler {

    public boolean startOpen = false;

    public FDateRangepickerStyler() {
    }

    public void apply(FDateRangepicker picker) {
        picker.setOpen(startOpen);
    }

    public static FDateRangepickerStyler collapsed() {
        return new FDateRangepickerStyler();
    }

    public static FDateRangepickerStyler expanded() {
        FDateRangepickerStyler s = new FDateRangepickerStyler();
        s.startOpen = true;
        return s;
    }
}
