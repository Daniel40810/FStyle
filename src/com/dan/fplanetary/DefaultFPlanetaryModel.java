package com.dan.fplanetary;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mutable Standard-Implementierung von {@link FPlanetaryModel}. Jede Änderung feuert
 * {@code "data"}, damit {@link FPlanetaryData} Meshes/Materialien neu aufbaut.
 */
public class DefaultFPlanetaryModel implements FPlanetaryModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FPlanetKPI> planets = new ArrayList<FPlanetKPI>();

    private String centerName = "Gesamtscore";
    private double centerValue = 0.5d;
    private boolean centerAuto = true;

    public DefaultFPlanetaryModel() {
    }

    // --- Mutation --------------------------------------------------------------

    public FPlanetKPI add(String name, double value) {
        return add(name, value, 0.5d, null);
    }

    public FPlanetKPI add(String name, double value, double weight, Color color) {
        FPlanetKPI k = new FPlanetKPI(name, value, weight, color);
        add(k);
        return k;
    }

    public void add(FPlanetKPI planet) {
        if (planet == null) {
            throw new IllegalArgumentException("planet darf nicht null sein");
        }
        planets.add(planet);
        fireData();
    }

    public void set(int index, FPlanetKPI planet) {
        planets.set(index, planet);
        fireData();
    }

    public void remove(int index) {
        planets.remove(index);
        fireData();
    }

    public void clear() {
        planets.clear();
        fireData();
    }

    /** Nur den Wert eines Planeten ändern (z. B. Live-Update) und neu zeichnen lassen. */
    public void setValue(int index, double value01) {
        planets.get(index).setValue(value01);
        fireData();
    }

    /** Nach externer Mutation eines {@link FPlanetKPI} manuell auslösen. */
    public void fireDataChanged() {
        fireData();
    }

    public List<FPlanetKPI> getPlanets() {
        return Collections.unmodifiableList(planets);
    }

    // --- Zentrum ---------------------------------------------------------------

    @Override
    public String getCenterName() {
        return centerName;
    }

    public void setCenterName(String name) {
        this.centerName = name;
        fireData();
    }

    @Override
    public double getCenterValue() {
        if (centerAuto) {
            return weightedAverage();
        }
        return centerValue;
    }

    /** Setzt den Zentralwert explizit und schaltet die Auto-Berechnung ab. */
    public void setCenterValue(double value01) {
        this.centerValue = value01 < 0d ? 0d : (value01 > 1d ? 1d : value01);
        this.centerAuto = false;
        fireData();
    }

    /** {@code true} = Zentralwert ist der gewichtete Mittelwert aller Planeten. */
    public boolean isCenterAuto() {
        return centerAuto;
    }

    public void setCenterAuto(boolean auto) {
        this.centerAuto = auto;
        fireData();
    }

    private double weightedAverage() {
        double sum = 0d;
        double wsum = 0d;
        for (int i = 0; i < planets.size(); i++) {
            FPlanetKPI k = planets.get(i);
            double w = Math.max(0.0001d, k.getWeight());
            sum += k.getValue() * w;
            wsum += w;
        }
        return wsum <= 0d ? 0d : sum / wsum;
    }

    // --- FPlanetaryModel -------------------------------------------------------

    @Override
    public int getPlanetCount() {
        return planets.size();
    }

    @Override
    public FPlanetKPI getPlanet(int index) {
        return planets.get(index);
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    private void fireData() {
        pcs.firePropertyChange("data", null, planets.size());
    }
}
