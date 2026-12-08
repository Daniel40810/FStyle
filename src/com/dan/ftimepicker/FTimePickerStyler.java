package com.dan.ftimepicker;

import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset fuer {@link FTimePicker}. Setzt in
 * einem Aufruf alle relevanten F-Properties; mutiert kein Model, startet
 * keine Timer und ruft selbst kein {@code repaint()} (das erledigen die
 * Setter der Komponente).
 */
public final class FTimePickerStyler {

    public Color hourColor = new Color(0x00, 0xB5, 0xAD);   // Türkis
    public Color minuteColor = new Color(0x8B, 0x00, 0x24);  // Weinrot
    public Color secondColor = new Color(0xC0, 0xC0, 0xC0);  // Silber
    public Color glowColor = FTheme.getInstance().getPrimary();
    public boolean showSeconds = false;
    public boolean animated = true;

    public FTimePickerStyler() {
    }

    /** Wendet dieses Preset auf {@code picker} an. */
    public void apply(FTimePicker picker) {
        picker.setHourColor(hourColor);
        picker.setMinuteColor(minuteColor);
        picker.setSecondColor(secondColor);
        picker.setGlowColor(glowColor);
        picker.setShowSeconds(showSeconds);
        picker.setAnimated(animated);
    }

    /** Standard-Erscheinungsbild (Laboratory-Dark-Palette aus {@link FTheme}). */
    public static FTimePickerStyler laboratory() {
        return new FTimePickerStyler();
    }

    /** Kompakteres Ziffernblatt fuer dichte Formulare/Toolbars. */
    public static FTimePickerStyler compact() {
        FTimePickerStyler s = new FTimePickerStyler();
        s.showSeconds = false;
        return s;
    }

    /** Grosszuegigeres Ziffernblatt mit Sekundenzeiger fuer Dialoge. */
    public static FTimePickerStyler spacious() {
        FTimePickerStyler s = new FTimePickerStyler();
        s.showSeconds = true;
        return s;
    }
}
