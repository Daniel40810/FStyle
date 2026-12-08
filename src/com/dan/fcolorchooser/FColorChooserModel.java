package com.dan.fcolorchooser;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * FColorChooserModel — Datenvertrag für {@link FColorChooser}.
 *
 * <p>Die Komponente rendert ausschließlich aus diesem Model.
 * Änderungen werden über {@code PropertyChangeSupport} propagiert:</p>
 * <ul>
 *   <li>{@code "colors"} — Palette wurde verändert (add/remove/setColors)</li>
 *   <li>{@code "selectedColor"} — Auswahl hat sich geändert</li>
 * </ul>
 *
 * @author com.dan
 */
public interface FColorChooserModel {

    /** @return Anzahl der Farben in der Palette. */
    int getColorCount();

    /** @return Farbe an Index {@code index}. */
    Color getColor(int index);

    /** @return alle Farben als Liste (Reihenfolge = Grid-Reihenfolge). */
    List<Color> getColors();

    /** @return aktuell gewählte Farbe oder {@code null}. */
    Color getSelectedColor();

    /** @return Index der gewählten Farbe oder {@code -1}. */
    int getSelectedIndex();

    /** Wählt die Farbe an {@code index} ({@code -1} = Auswahl aufheben). */
    void setSelectedIndex(int index);

    /** Wählt {@code c}, sofern in der Palette enthalten; sonst Auswahl aufheben. */
    void setSelectedColor(Color c);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
