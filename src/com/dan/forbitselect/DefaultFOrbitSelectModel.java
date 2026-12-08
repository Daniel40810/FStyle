package com.dan.forbitselect;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FOrbitSelectModel}.
 *
 * <p>Hält Elemente und Schalen in Listen. Sind keine Schalen definiert, wird
 * automatisch eine passende Kaskade über {@link FOrbitShell#cascade(int)}
 * erzeugt &mdash; so funktioniert das Model auch mit reiner Elementliste
 * ohne jede Geometrie-Konfiguration.</p>
 *
 * <pre>{@code
 * DefaultFOrbitSelectModel m = new DefaultFOrbitSelectModel();
 * m.add("Wasserstoff", "H");
 * m.add("Helium",      "He");
 * m.distribute(4);          // 4 Elemente je Schale, Schalen automatisch
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFOrbitSelectModel implements FOrbitSelectModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FOrbitElement> elements = new ArrayList<FOrbitElement>();
    private final List<FOrbitShell>   shells   = new ArrayList<FOrbitShell>();

    /** Fallback-Schalen, wenn {@link #shells} leer ist. */
    private FOrbitShell[] autoShells = FOrbitShell.cascade(1);

    private int selectedIndex = -1;

    // ============================================================ Konstruktoren

    public DefaultFOrbitSelectModel() { }

    public DefaultFOrbitSelectModel(String... labels) {
        if (labels != null) {
            for (String l : labels) elements.add(new FOrbitElement(l));
            distribute(0);
        }
    }

    /** Bequemer Aufbau aus Beschriftungen mit automatischer Schalenverteilung. */
    public static DefaultFOrbitSelectModel of(String... labels) {
        return new DefaultFOrbitSelectModel(labels);
    }

    // ============================================================ Elemente

    public FOrbitElement add(String label) {
        return add(new FOrbitElement(label));
    }

    public FOrbitElement add(String label, Object value) {
        return add(new FOrbitElement(label, value));
    }

    public FOrbitElement add(String label, Object value, int shell) {
        return add(new FOrbitElement(label, value, shell));
    }

    public FOrbitElement add(String label, Object value, int shell, Color color) {
        return add(new FOrbitElement(label, value, shell).withColor(color));
    }

    public FOrbitElement add(FOrbitElement e) {
        if (e == null) return null;
        elements.add(e);
        syncAutoShells();
        pcs.firePropertyChange("elements", null, e);
        return e;
    }

    public void addAll(Collection<FOrbitElement> c) {
        if (c == null || c.isEmpty()) return;
        elements.addAll(c);
        syncAutoShells();
        pcs.firePropertyChange("elements", null, c);
    }

    public void remove(int index) {
        if (index < 0 || index >= elements.size()) return;
        elements.remove(index);
        if (selectedIndex == index) selectedIndex = -1;
        else if (selectedIndex > index) selectedIndex--;
        syncAutoShells();
        pcs.firePropertyChange("elements", null, Integer.valueOf(index));
    }

    public void clear() {
        elements.clear();
        selectedIndex = -1;
        syncAutoShells();
        pcs.firePropertyChange("elements", null, null);
    }

    /**
     * Verteilt alle Elemente reihum auf Schalen.
     *
     * @param perShell Elemente je Schale; {@code <= 0} wählt automatisch eine
     *                 ausgewogene Aufteilung (max. 8 je Schale)
     */
    public void distribute(int perShell) {
        int n = elements.size();
        if (n == 0) return;

        if (perShell <= 0) {
            perShell = n <= 6 ? n : (int) Math.ceil(n / Math.ceil(n / 8.0));
            if (perShell < 1) perShell = 1;
        }
        for (int i = 0; i < n; i++) {
            elements.get(i).setShell(i / perShell);
        }
        syncAutoShells();
        pcs.firePropertyChange("elements", null, Integer.valueOf(perShell));
    }

    @Override public int getElementCount() { return elements.size(); }

    @Override
    public FOrbitElement getElement(int index) {
        if (index < 0 || index >= elements.size()) return null;
        return elements.get(index);
    }

    /** Unveränderliche Sicht auf die Elementliste. */
    public List<FOrbitElement> getElements() {
        return new ArrayList<FOrbitElement>(elements);
    }

    /** Index eines Elements über seinen Nutzwert; {@code -1} wenn nicht gefunden. */
    public int indexOfValue(Object value) {
        for (int i = 0; i < elements.size(); i++) {
            Object v = elements.get(i).getValue();
            if (v == null ? value == null : v.equals(value)) return i;
        }
        return -1;
    }

    // ============================================================ Schalen

    public void addShell(FOrbitShell s) {
        if (s == null) return;
        shells.add(s);
        pcs.firePropertyChange("shells", null, s);
    }

    public void setShells(FOrbitShell... s) {
        shells.clear();
        if (s != null) {
            for (FOrbitShell one : s) if (one != null) shells.add(one);
        }
        pcs.firePropertyChange("shells", null, s);
    }

    public void clearShells() {
        shells.clear();
        pcs.firePropertyChange("shells", null, null);
    }

    @Override
    public int getShellCount() {
        return shells.isEmpty() ? autoShells.length : shells.size();
    }

    @Override
    public FOrbitShell getShell(int index) {
        if (shells.isEmpty()) {
            if (index < 0 || index >= autoShells.length) return autoShells[0];
            return autoShells[index];
        }
        if (index < 0) index = 0;
        if (index >= shells.size()) index = shells.size() - 1;
        return shells.get(index);
    }

    /** Erzeugt die Fallback-Kaskade passend zum höchsten benutzten Schalenindex. */
    private void syncAutoShells() {
        int max = 0;
        for (int i = 0; i < elements.size(); i++) {
            max = Math.max(max, elements.get(i).getShell());
        }
        if (autoShells.length != max + 1) {
            autoShells = FOrbitShell.cascade(max + 1);
        }
    }

    // ============================================================ Auswahl

    @Override public int getSelectedIndex() { return selectedIndex; }

    @Override
    public void setSelectedIndex(int index) {
        if (index < -1 || index >= elements.size()) index = -1;
        if (index == selectedIndex) return;
        int old = selectedIndex;
        selectedIndex = index;
        pcs.firePropertyChange("selectedIndex", Integer.valueOf(old),
                                                Integer.valueOf(index));
    }

    /** Das gewählte Element oder {@code null}. */
    public FOrbitElement getSelectedElement() { return getElement(selectedIndex); }

    /** Der Nutzwert des gewählten Elements oder {@code null}. */
    public Object getSelectedValue() {
        FOrbitElement e = getSelectedElement();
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
