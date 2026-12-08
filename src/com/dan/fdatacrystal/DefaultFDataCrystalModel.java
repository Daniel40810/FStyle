package com.dan.fdatacrystal;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Mutable Standard-Implementierung von {@link FDataCrystalModel}. Hält die Datenpunkte in einer
 * Liste und feuert bei jeder Änderung ein {@code "data"}-PropertyChange, damit {@link FDataCrystal}
 * neu rendert bzw. animiert.
 *
 * <p>Alle mutierenden Methoden feuern auf dem aufrufenden Thread — für async-Beladung sollte der
 * Aufrufer per {@code SwingWorker} arbeiten und die {@code add/set}-Aufrufe auf dem EDT tätigen.</p>
 */
public class DefaultFDataCrystalModel implements FDataCrystalModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FCrystalDatum> data = new ArrayList<FCrystalDatum>();

    public DefaultFDataCrystalModel() {
    }

    /** Fügt einen Kristall hinzu und benachrichtigt Listener. */
    public void add(FCrystalDatum datum) {
        data.add(datum);
        pcs.firePropertyChange("data", null, datum);
    }

    /** Bequemlichkeit: Kristall aus Rohwerten anlegen und hinzufügen. */
    public void add(String label, double value, int category, double gloss) {
        add(new FCrystalDatum(label, value, category, gloss));
    }

    /**
     * Setzt den Datenwert (Größe) eines bestehenden Kristalls neu — löst das animierte
     * Wachsen/Schrumpfen in {@link FDataCrystal} aus.
     */
    public void setValue(int index, double value) {
        FCrystalDatum d = data.get(index);
        double old = d.getValue();
        d.setValue(value);
        pcs.firePropertyChange("data", old, value);
    }

    /** Setzt den Glanzwert (0..1) eines bestehenden Kristalls neu. */
    public void setGloss(int index, double gloss) {
        FCrystalDatum d = data.get(index);
        double old = d.getGloss();
        d.setGloss(gloss);
        pcs.firePropertyChange("data", old, gloss);
    }

    /** Entfernt alle Kristalle. */
    public void clear() {
        data.clear();
        pcs.firePropertyChange("data", null, null);
    }

    @Override
    public int getCrystalCount() {
        return data.size();
    }

    @Override
    public FCrystalDatum getCrystal(int index) {
        return data.get(index);
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
