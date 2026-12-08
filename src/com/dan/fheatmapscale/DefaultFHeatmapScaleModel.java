package com.dan.fheatmapscale;

import com.dan.fdal.color.PaletteDTO;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mutable Standard-Implementierung von FHeatmapScaleModel.
 *
 * Ohne DB-Anbindung startet das Model mit einer eingebauten
 * Viridis-aehnlichen Fallback-Rampe, damit der no-arg Konstruktor
 * der Komponente im NetBeans-GUI-Builder sofort etwas Sinnvolles zeigt.
 *
 * Mit DB: setPalette(dao.findPaletteByName("Viridis")) uebernimmt
 * die Farben einer COLOR_ADMIN-Palette in einem Aufruf.
 */
public class DefaultFHeatmapScaleModel implements FHeatmapScaleModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private List<Color> colors = defaultRamp();
    private double minimum = 0.0;
    private double maximum = 1.0;
    private double value = 0.5;

    /** Eingebaute Viridis-aehnliche Fallback-Rampe (5 Stuetzstellen). */
    private static List<Color> defaultRamp() {
        List<Color> ramp = new ArrayList<Color>(5);
        ramp.add(new Color(0x44, 0x01, 0x54));   // Dunkelviolett
        ramp.add(new Color(0x3B, 0x52, 0x8B));   // Blau
        ramp.add(new Color(0x21, 0x91, 0x8C));   // Tuerkisgruen
        ramp.add(new Color(0x5E, 0xC9, 0x62));   // Gruen
        ramp.add(new Color(0xFD, 0xE7, 0x25));   // Gelb
        return ramp;
    }

    public DefaultFHeatmapScaleModel() {
    }

    public DefaultFHeatmapScaleModel(List<Color> colors, double min, double max, double value) {
        setColors(colors);
        setRange(min, max);
        setValue(value);
    }

    // ------------------------------------------------------------------
    // Daten-API
    // ------------------------------------------------------------------

    @Override
    public List<Color> getColors() {
        return Collections.unmodifiableList(colors);
    }

    /** Setzt die Farbrampe. Mindestens eine Farbe; bei einer Farbe wird sie dupliziert. */
    public void setColors(List<Color> newColors) {
        if (newColors == null || newColors.isEmpty()) {
            throw new IllegalArgumentException("colors darf nicht leer sein");
        }
        List<Color> copy = new ArrayList<Color>(newColors);
        if (copy.size() == 1) {
            copy.add(copy.get(0));  // LinearGradientPaint braucht >= 2 Stops
        }
        List<Color> old = this.colors;
        this.colors = copy;
        pcs.firePropertyChange("colors", old, copy);
    }

    /**
     * Uebernimmt alle Farben einer COLOR_ADMIN-Palette (com.dan.fdal.color).
     * Reihenfolge = sort_order der Palette, Index 0 = Minimum.
     */
    public void setPalette(PaletteDTO palette) {
        if (palette == null) {
            throw new IllegalArgumentException("palette darf nicht null sein");
        }
        setColors(palette.toAwtColors());
    }

    @Override
    public double getMinimum() {
        return minimum;
    }

    @Override
    public double getMaximum() {
        return maximum;
    }

    /** Setzt den Realwert-Bereich; min muss kleiner als max sein. Wert wird eingeklemmt. */
    public void setRange(double min, double max) {
        if (min >= max) {
            throw new IllegalArgumentException("min (" + min + ") muss < max (" + max + ") sein");
        }
        double[] old = new double[]{this.minimum, this.maximum};
        this.minimum = min;
        this.maximum = max;
        this.value = clamp(this.value, min, max);
        pcs.firePropertyChange("range", old, new double[]{min, max});
    }

    @Override
    public double getValue() {
        return value;
    }

    @Override
    public void setValue(double newValue) {
        double clamped = clamp(newValue, minimum, maximum);
        double old = this.value;
        if (old == clamped) {
            return;
        }
        this.value = clamped;
        pcs.firePropertyChange("value", old, clamped);
    }

    @Override
    public double getNormalizedValue() {
        return (value - minimum) / (maximum - minimum);
    }

    /** Diskrete Farbauswahl wie PaletteDTO.colorAt: t 0..1 auf Rampenindex gemappt. */
    @Override
    public Color colorAt(double t) {
        double tt = clamp(t, 0.0, 1.0);
        int idx = (int) Math.round(tt * (colors.size() - 1));
        return colors.get(idx);
    }

    private static double clamp(double v, double lo, double hi) {
        return (v < lo) ? lo : (v > hi) ? hi : v;
    }

    // ------------------------------------------------------------------
    // Listener
    // ------------------------------------------------------------------

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
