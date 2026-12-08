package com.dan.fcolorchooser;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * DefaultFColorChooserModel — mutable Referenz-Implementierung von
 * {@link FColorChooserModel} mit statischen Paletten-Presets.
 *
 * <p>Auswahl wird index-basiert geführt, damit Duplikate in der Palette
 * eindeutig bleiben.</p>
 *
 * @author com.dan
 */
public class DefaultFColorChooserModel implements FColorChooserModel {

    private final List<Color> colors = new ArrayList<Color>();
    private int selectedIndex = -1;
    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    public DefaultFColorChooserModel() {
        this(cssBasicColors());
    }

    public DefaultFColorChooserModel(List<Color> initial) {
        if (initial != null) colors.addAll(initial);
    }

    // ============================================================= Palette

    @Override
    public int getColorCount() {
        return colors.size();
    }

    @Override
    public Color getColor(int index) {
        return colors.get(index);
    }

    @Override
    public List<Color> getColors() {
        return Collections.unmodifiableList(colors);
    }

    /** Ersetzt die komplette Palette, hebt die Auswahl auf. */
    public void setColors(List<Color> newColors) {
        colors.clear();
        if (newColors != null) colors.addAll(newColors);
        int oldSel = selectedIndex;
        selectedIndex = -1;
        pcs.firePropertyChange("colors", null, getColors());
        if (oldSel != -1) pcs.firePropertyChange("selectedColor", null, null);
    }

    /** Hängt eine Farbe an. */
    public void addColor(Color c) {
        if (c == null) return;
        colors.add(c);
        pcs.firePropertyChange("colors", null, getColors());
    }

    /** Entfernt die Farbe an {@code index}, korrigiert die Auswahl. */
    public void removeColor(int index) {
        if (index < 0 || index >= colors.size()) return;
        colors.remove(index);
        if (selectedIndex == index) {
            selectedIndex = -1;
            pcs.firePropertyChange("selectedColor", null, null);
        } else if (selectedIndex > index) {
            selectedIndex--;
        }
        pcs.firePropertyChange("colors", null, getColors());
    }

    // ============================================================= Auswahl

    @Override
    public Color getSelectedColor() {
        return (selectedIndex >= 0 && selectedIndex < colors.size())
                ? colors.get(selectedIndex) : null;
    }

    @Override
    public int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    public void setSelectedIndex(int index) {
        if (index < -1 || index >= colors.size()) index = -1;
        if (index == selectedIndex) return;
        Color old = getSelectedColor();
        selectedIndex = index;
        pcs.firePropertyChange("selectedColor", old, getSelectedColor());
    }

    @Override
    public void setSelectedColor(Color c) {
        if (c == null) {
            setSelectedIndex(-1);
            return;
        }
        for (int i = 0; i < colors.size(); i++) {
            if (colors.get(i).getRGB() == c.getRGB()) {
                setSelectedIndex(i);
                return;
            }
        }
        setSelectedIndex(-1);
    }

    // ============================================================= Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    // ============================================================= Presets

    /** 24 CSS-Grundfarben (Default-Palette). */
    public static List<Color> cssBasicColors() {
        return Arrays.asList(
                new Color(0xF4, 0x43, 0x36), new Color(0xE9, 0x1E, 0x63),
                new Color(0x9C, 0x27, 0xB0), new Color(0x67, 0x3A, 0xB7),
                new Color(0x3F, 0x51, 0xB5), new Color(0x21, 0x96, 0xF3),
                new Color(0x03, 0xA9, 0xF4), new Color(0x00, 0xBC, 0xD4),
                new Color(0x00, 0xB5, 0xAD), new Color(0x00, 0x96, 0x88),
                new Color(0x4C, 0xAF, 0x50), new Color(0x8B, 0xC3, 0x4A),
                new Color(0xCD, 0xDC, 0x39), new Color(0xFF, 0xEB, 0x3B),
                new Color(0xFF, 0xC1, 0x07), new Color(0xFF, 0x98, 0x00),
                new Color(0xFF, 0x57, 0x22), new Color(0x8B, 0x00, 0x24),
                new Color(0x79, 0x55, 0x48), new Color(0x9E, 0x9E, 0x9E),
                new Color(0x60, 0x7D, 0x8B), new Color(0x26, 0x32, 0x38),
                new Color(0xEC, 0xEF, 0xF1), new Color(0xFF, 0xFF, 0xFF));
    }

    /** GIS/Spatial-Palette (Layer-Farben, gedeckte Kartografie-Töne). */
    public static List<Color> spatialColors() {
        return Arrays.asList(
                new Color(0x1B, 0x9E, 0x77), new Color(0xD9, 0x5F, 0x02),
                new Color(0x75, 0x70, 0xB3), new Color(0xE7, 0x29, 0x8A),
                new Color(0x66, 0xA6, 0x1E), new Color(0xE6, 0xAB, 0x02),
                new Color(0xA6, 0x76, 0x1D), new Color(0x66, 0x66, 0x66),
                new Color(0x8D, 0xD3, 0xC7), new Color(0xBE, 0xBA, 0xDA),
                new Color(0xFB, 0x80, 0x72), new Color(0x80, 0xB1, 0xD3),
                new Color(0xFD, 0xB4, 0x62), new Color(0xB3, 0xDE, 0x69),
                new Color(0xFC, 0xCD, 0xE5), new Color(0xD9, 0xD9, 0xD9));
    }

    /** Heatmap-Verlauf (kalt → heiß, 16 Stufen). */
    public static List<Color> heatmapColors() {
        List<Color> list = new ArrayList<Color>(16);
        Color cold = new Color(0x00, 0x33, 0x66);
        Color mid  = new Color(0xFF, 0xC1, 0x07);
        Color hot  = new Color(0xB3, 0x00, 0x1B);
        for (int i = 0; i < 16; i++) {
            float t = i / 15f;
            Color a = (t < 0.5f) ? cold : mid;
            Color b = (t < 0.5f) ? mid  : hot;
            float u = (t < 0.5f) ? t * 2f : (t - 0.5f) * 2f;
            list.add(new Color(
                    (int) (a.getRed()   + (b.getRed()   - a.getRed())   * u),
                    (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * u),
                    (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * u)));
        }
        return list;
    }
}
