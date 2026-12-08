package com.dan.fregattachart;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Datenmodell der {@link FRegattaChart}: die Boote (Teilnehmer) und die Bojen
 * (Meilensteine) sowie der Zielwert der Bahn.
 *
 * <p>Alle Änderungen werden über {@link PropertyChangeListener} gemeldet; die
 * Komponente rendert ausschließlich aus dem Model.</p>
 */
public interface FRegattaChartModel {

    int getBoatCount();

    FRegattaBoat getBoat(int index);

    int getMilestoneCount();

    FRegattaMilestone getMilestone(int index);

    /**
     * Wert, der der Ziellinie entspricht. Werte &lt;= 0 bedeuten "automatisch"
     * (größter Bootswert mit etwas Luft).
     */
    double getMaxValue();

    void setMaxValue(double maxValue);

    /** Effektiver Zielwert — nie 0, berücksichtigt Auto-Modus. */
    double getEffectiveMaxValue();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);

    /** Mutable Standard-Implementierung. */
    class DefaultFRegattaChartModel implements FRegattaChartModel {

        /** Standard-Palette im F-Stil (Türkis → Weinrot mit Zwischentönen). */
        public static final Color[] DEFAULT_PALETTE = {
                new Color(0x00, 0xB5, 0xAD),
                new Color(0xF2, 0x8C, 0x28),
                new Color(0x6C, 0x9E, 0xE8),
                new Color(0xB3, 0x00, 0x1B),
                new Color(0x7E, 0xD3, 0x21),
                new Color(0xC9, 0x6C, 0xE0),
                new Color(0xE8, 0xC7, 0x3A),
                new Color(0x2E, 0xC4, 0x7B)
        };

        private final List<FRegattaBoat> boats = new ArrayList<FRegattaBoat>();
        private final List<FRegattaMilestone> milestones = new ArrayList<FRegattaMilestone>();
        private double maxValue = 0d;
        private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

        public DefaultFRegattaChartModel() {
        }

        /** Fügt ein Boot mit automatisch vergebener Palettenfarbe hinzu. */
        public FRegattaBoat addBoat(String label, double value) {
            Color c = DEFAULT_PALETTE[boats.size() % DEFAULT_PALETTE.length];
            return addBoat(new FRegattaBoat(label, value, c));
        }

        public FRegattaBoat addBoat(String label, double value, Color color) {
            return addBoat(new FRegattaBoat(label, value, color));
        }

        public FRegattaBoat addBoat(FRegattaBoat boat) {
            if (boat != null) {
                boats.add(boat);
                fire();
            }
            return boat;
        }

        public void removeBoat(FRegattaBoat boat) {
            if (boats.remove(boat)) {
                fire();
            }
        }

        public void clearBoats() {
            boats.clear();
            fire();
        }

        /** Setzt den Wert eines Boots und löst die Animation aus. */
        public void setValue(int index, double value) {
            if (index >= 0 && index < boats.size()) {
                boats.get(index).setValue(value);
                fire();
            }
        }

        public void setValue(String label, double value) {
            for (int i = 0; i < boats.size(); i++) {
                if (boats.get(i).getLabel().equals(label)) {
                    setValue(i, value);
                    return;
                }
            }
        }

        public FRegattaMilestone addMilestone(String label, double value) {
            return addMilestone(new FRegattaMilestone(label, value));
        }

        public FRegattaMilestone addMilestone(FRegattaMilestone milestone) {
            if (milestone != null) {
                milestones.add(milestone);
                fire();
            }
            return milestone;
        }

        public void clearMilestones() {
            milestones.clear();
            fire();
        }

        public List<FRegattaBoat> getBoats() {
            return Collections.unmodifiableList(boats);
        }

        public List<FRegattaMilestone> getMilestones() {
            return Collections.unmodifiableList(milestones);
        }

        /** Meldet eine externe Änderung an Boot-/Bojenobjekten (z. B. nach setValue am Boot selbst). */
        public void fireDataChanged() {
            fire();
        }

        private void fire() {
            pcs.firePropertyChange("data", null, this);
        }

        @Override
        public int getBoatCount() {
            return boats.size();
        }

        @Override
        public FRegattaBoat getBoat(int index) {
            return boats.get(index);
        }

        @Override
        public int getMilestoneCount() {
            return milestones.size();
        }

        @Override
        public FRegattaMilestone getMilestone(int index) {
            return milestones.get(index);
        }

        @Override
        public double getMaxValue() {
            return maxValue;
        }

        @Override
        public void setMaxValue(double maxValue) {
            this.maxValue = maxValue;
            fire();
        }

        @Override
        public double getEffectiveMaxValue() {
            if (maxValue > 0d) {
                return maxValue;
            }
            double max = 0d;
            for (int i = 0; i < boats.size(); i++) {
                max = Math.max(max, boats.get(i).getValue());
            }
            for (int i = 0; i < milestones.size(); i++) {
                max = Math.max(max, milestones.get(i).getValue());
            }
            return max <= 0d ? 1d : max * 1.15d;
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
}
