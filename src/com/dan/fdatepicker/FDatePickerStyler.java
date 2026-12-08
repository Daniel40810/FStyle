package com.dan.fdatepicker;

import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset fuer {@link FDatePicker}. Setzt in
 * einem Aufruf alle relevanten F-Properties; mutiert kein Model, startet
 * keine Timer und ruft selbst kein {@code repaint()} (das erledigen die
 * Setter der Komponente).
 */
public final class FDatePickerStyler {

    public Color hoverColor = FTheme.getInstance().getPrimary();
    public Color selectionColor = FTheme.getInstance().getAccent();
    public Color todayGlowColor = new Color(0x00, 0xB5, 0xAD);
    public int cellArc = 12;
    public int gridGap = 4;
    public boolean animated = true;

    public FDatePickerStyler() {
    }

    /** Wendet dieses Preset auf {@code picker} an. */
    public void apply(FDatePicker picker) {
        picker.setHoverColor(hoverColor);
        picker.setSelectionColor(selectionColor);
        picker.setTodayGlowColor(todayGlowColor);
        picker.setCellArc(cellArc);
        picker.setGridGap(gridGap);
        picker.setAnimated(animated);
    }

    /** Standard-Erscheinungsbild (Laboratory-Dark-Palette aus {@link FTheme}). */
    public static FDatePickerStyler laboratory() {
        return new FDatePickerStyler();
    }

    /** Kompakteres Grid fuer dichte Formulare/Toolbars. */
    public static FDatePickerStyler compact() {
        FDatePickerStyler s = new FDatePickerStyler();
        s.gridGap = 2;
        s.cellArc = 8;
        return s;
    }

    /** Grosszuegigeres Grid fuer Dialoge/Karten. */
    public static FDatePickerStyler spacious() {
        FDatePickerStyler s = new FDatePickerStyler();
        s.gridGap = 6;
        s.cellArc = 16;
        return s;
    }
}
