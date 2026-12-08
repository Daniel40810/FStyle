package com.dan.freactionchamber;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Datenvertrag der {@link FReactionChamber}: eine geordnete Liste von {@link FTubeData} plus
 * gemeinsamer Wertebereich ({@code minimum}/{@code maximum}), auf den alle Füllhöhen normiert werden.
 *
 * <p>Änderungen werden über {@link PropertyChangeListener} gemeldet — die Komponente hängt sich
 * daran und startet bei jedem Ereignis ihre Blubber-/Füllanimation.</p>
 *
 * <p>Java 8 kompatibel.</p>
 */
public interface FReactionChamberModel {

    /** Property-Name, der bei jeder Struktur- oder Wertänderung gefeuert wird. */
    String PROPERTY_DATA = "data";

    int getTubeCount();

    FTubeData getTube(int index);

    double getMinimum();

    double getMaximum();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);

    /**
     * Mutierbare Standardimplementierung. Enthält im no-arg Konstruktor eine kleine
     * Beispielbestückung, damit die Komponente im NetBeans-GUI-Builder sofort etwas anzeigt.
     */
    class DefaultFReactionChamberModel implements FReactionChamberModel {

        private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
        private final List<FTubeData> tubes = new ArrayList<FTubeData>();
        private double minimum = 0d;
        private double maximum = 100d;

        public DefaultFReactionChamberModel() {
            tubes.add(new FTubeData("A1", 72d, FTubeCategory.NEUTRAL));
            tubes.add(new FTubeData("A2", 44d, FTubeCategory.ACID));
            tubes.add(new FTubeData("A3", 88d, FTubeCategory.BASE));
            tubes.add(new FTubeData("A4", 21d, FTubeCategory.SOLVENT));
            tubes.add(new FTubeData("A5", 59d, FTubeCategory.CATALYST));
        }

        /** Leeres Model ohne Beispieldaten. */
        public static DefaultFReactionChamberModel empty() {
            DefaultFReactionChamberModel m = new DefaultFReactionChamberModel();
            m.clear();
            return m;
        }

        public void add(FTubeData tube) {
            if (tube == null) {
                throw new IllegalArgumentException("tube darf nicht null sein");
            }
            tubes.add(tube);
            fireDataChanged();
        }

        public void add(String label, double value, FTubeCategory category) {
            add(new FTubeData(label, value, category));
        }

        public void remove(int index) {
            tubes.remove(index);
            fireDataChanged();
        }

        public void clear() {
            tubes.clear();
            fireDataChanged();
        }

        /** Setzt den Wert eines Glases und löst die Füll-/Blubber-Animation aus. */
        public void setValue(int index, double value) {
            tubes.get(index).setValue(value);
            fireDataChanged();
        }

        public void setCategory(int index, FTubeCategory category) {
            tubes.get(index).setCategory(category);
            fireDataChanged();
        }

        public void setMinimum(double minimum) {
            this.minimum = minimum;
            fireDataChanged();
        }

        public void setMaximum(double maximum) {
            this.maximum = maximum;
            fireDataChanged();
        }

        /** Meldet eine von außen vorgenommene Änderung an einem {@link FTubeData}-Objekt. */
        public void fireDataChanged() {
            pcs.firePropertyChange(PROPERTY_DATA, null, tubes);
        }

        @Override
        public int getTubeCount() {
            return tubes.size();
        }

        @Override
        public FTubeData getTube(int index) {
            return tubes.get(index);
        }

        @Override
        public double getMinimum() {
            return minimum;
        }

        @Override
        public double getMaximum() {
            return maximum;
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
