package com.dan.fcarouseldial;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FCarouselDialModel}.
 *
 * <p>Neben dem üblichen Listenaufbau gibt es zwei Bequemlichkeiten für echte
 * Skalen: {@link #ofRange(double, double, double, String)} erzeugt eine
 * numerische Skala mit Einheit, und {@link #markEveryNth(int)} macht jeden
 * n-ten Eintrag zur Hauptmarke &mdash; so entsteht das typische Bild eines
 * Zifferblatts mit langen, beschrifteten und kurzen, unbeschrifteten Strichen.</p>
 *
 * <pre>{@code
 * DefaultFCarouselDialModel m = DefaultFCarouselDialModel.ofRange(0, 100, 5, "V");
 * m.markEveryNth(4);            // jede 4. Marke wird beschriftet
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFCarouselDialModel implements FCarouselDialModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FDialEntry> entries = new ArrayList<FDialEntry>();

    private int selectedIndex = -1;

    // ============================================================ Konstruktoren

    public DefaultFCarouselDialModel() { }

    public DefaultFCarouselDialModel(String... labels) {
        if (labels != null) {
            for (String l : labels) entries.add(new FDialEntry(l));
        }
    }

    /** Bequemer Aufbau aus Beschriftungen. */
    public static DefaultFCarouselDialModel of(String... labels) {
        return new DefaultFCarouselDialModel(labels);
    }

    /**
     * Erzeugt eine numerische Skala von {@code from} bis {@code to} in Schritten
     * von {@code step}. Der Nutzwert jedes Eintrags ist ein {@link Double}.
     *
     * @param unit Einheit hinter der Zahl, z.&nbsp;B. {@code "V"}; darf
     *             {@code null} sein
     */
    public static DefaultFCarouselDialModel ofRange(double from, double to,
                                                    double step, String unit) {
        DefaultFCarouselDialModel m = new DefaultFCarouselDialModel();
        if (step <= 0) step = 1;
        double lo = Math.min(from, to);
        double hi = Math.max(from, to);
        // Nachkommastellen aus der Schrittweite ableiten
        int dec = 0;
        double s = step;
        while (dec < 4 && Math.abs(s - Math.round(s)) > 1e-9) { s *= 10; dec++; }

        int guard = 0;
        for (double v = lo; v <= hi + 1e-9 && guard < 4000; v += step, guard++) {
            String label = String.format(java.util.Locale.US, "%." + dec + "f",
                                         Double.valueOf(v));
            FDialEntry e = new FDialEntry(label, Double.valueOf(v));
            e.setUnit(unit);
            m.entries.add(e);
        }
        return m;
    }

    // ============================================================ Positionen

    public FDialEntry add(String label) {
        return add(new FDialEntry(label));
    }

    public FDialEntry add(String label, Object value) {
        return add(new FDialEntry(label, value));
    }

    public FDialEntry add(String label, Object value, String detail) {
        return add(new FDialEntry(label, value, detail));
    }

    public FDialEntry add(String label, Object value, String detail, Color color) {
        return add(new FDialEntry(label, value, detail).withColor(color));
    }

    public FDialEntry add(FDialEntry e) {
        if (e == null) return null;
        entries.add(e);
        pcs.firePropertyChange("entries", null, e);
        return e;
    }

    public void addAll(Collection<FDialEntry> c) {
        if (c == null || c.isEmpty()) return;
        entries.addAll(c);
        pcs.firePropertyChange("entries", null, c);
    }

    public void remove(int index) {
        if (index < 0 || index >= entries.size()) return;
        entries.remove(index);
        if (selectedIndex == index) selectedIndex = -1;
        else if (selectedIndex > index) selectedIndex--;
        pcs.firePropertyChange("entries", null, Integer.valueOf(index));
    }

    public void clear() {
        entries.clear();
        selectedIndex = -1;
        pcs.firePropertyChange("entries", null, null);
    }

    /**
     * Macht jeden {@code n}-ten Eintrag zur Hauptmarke, alle übrigen zur
     * Nebenmarke. {@code n <= 1} macht alle zu Hauptmarken.
     */
    public void markEveryNth(int n) {
        if (n <= 1) {
            for (int i = 0; i < entries.size(); i++) entries.get(i).setMajor(true);
        } else {
            for (int i = 0; i < entries.size(); i++) entries.get(i).setMajor(i % n == 0);
        }
        pcs.firePropertyChange("entries", null, Integer.valueOf(n));
    }

    @Override public int getEntryCount() { return entries.size(); }

    @Override
    public FDialEntry getEntry(int index) {
        if (index < 0 || index >= entries.size()) return null;
        return entries.get(index);
    }

    /** Kopie der Positionsliste. */
    public List<FDialEntry> getEntries() {
        return new ArrayList<FDialEntry>(entries);
    }

    /** Index einer Position über ihren Nutzwert; {@code -1} wenn nicht gefunden. */
    public int indexOfValue(Object value) {
        for (int i = 0; i < entries.size(); i++) {
            Object v = entries.get(i).getValue();
            if (v == null ? value == null : v.equals(value)) return i;
        }
        return -1;
    }

    // ============================================================ Auswahl

    @Override public int getSelectedIndex() { return selectedIndex; }

    @Override
    public void setSelectedIndex(int index) {
        if (index < -1 || index >= entries.size()) index = -1;
        if (index == selectedIndex) return;
        int old = selectedIndex;
        selectedIndex = index;
        pcs.firePropertyChange("selectedIndex", Integer.valueOf(old),
                                                Integer.valueOf(index));
    }

    /** Die gewählte Position oder {@code null}. */
    public FDialEntry getSelectedEntry() { return getEntry(selectedIndex); }

    /** Der Nutzwert der gewählten Position oder {@code null}. */
    public Object getSelectedValue() {
        FDialEntry e = getSelectedEntry();
        return e == null ? null : e.getValue();
    }

    // ============================================================ Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.removePropertyChangeListener(l);
    }
}
