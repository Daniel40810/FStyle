package com.dan.fpendulumwave;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FPendulumWave}: die Pendelreihe.
 * <p>
 * Das Model hält Anzahl, Frequenzen, Längen und Farben aller Pendel. Der
 * physikalische Kniff steckt in der Frequenzwahl: Damit sich das Wellenmuster
 * exakt periodisch wiederholt (synchron → Schlange → Chaos → synchron), führt
 * das langsamste Pendel während der Zykluszeit {@code cycleSeconds} genau
 * {@code baseOscillations} volle Schwingungen aus, jedes weitere eine mehr.
 * <p>
 * Strukturänderungen werden über {@link PropertyChangeListener} propagiert.
 *
 * @author com.dan
 */
public interface FPendulumWaveModel {

    /** Property bei geänderter Pendelanzahl. */
    String PROP_PENDULUM_COUNT = "pendulumCount";

    /** Property bei geänderten Frequenz-/Zyklusparametern. */
    String PROP_TIMING = "timing";

    /** Property bei geändertem Farbschema. */
    String PROP_PRESET = "preset";

    /** @return Anzahl der Pendel (mindestens 2). */
    int getPendulumCount();

    /** Setzt die Pendelanzahl und rechnet Frequenzen/Längen neu. */
    void setPendulumCount(int count);

    /**
     * @param index Pendelindex, 0 = längstes/langsamstes Pendel
     * @return das Pendel an dieser Position
     */
    FWavePendulum getPendulum(int index);

    /**
     * Zykluszeit in Sekunden, nach der alle Pendel wieder synchron sind.
     * Nach dieser Zeit beginnt das Muster von vorn.
     */
    double getCycleSeconds();

    /** Setzt die Zykluszeit und rechnet alle Frequenzen neu. */
    void setCycleSeconds(double seconds);

    /**
     * Anzahl voller Schwingungen des langsamsten Pendels je Zyklus.
     * Jedes folgende Pendel schwingt einmal öfter.
     */
    int getBaseOscillations();

    /** Setzt die Grundschwingungszahl und rechnet alle Frequenzen neu. */
    void setBaseOscillations(int oscillations);

    /** Färbt alle Kugeln gemäß dem Preset ein. */
    void applyPreset(FPendulumWavePreset preset);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
