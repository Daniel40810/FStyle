package com.dan.frangeslider;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag der FRangeSlider: ein Wertebereich [min .. max] und
 * zwei Griffe (lowValue, highValue) darin, mit lowValue &lt;= highValue.
 *
 * Aenderungen propagieren ueber PropertyChangeSupport mit den
 * Property-Namen "lowValue", "highValue" und "bounds".
 */
public interface FRangeModel {

    int getMinimum();

    int getMaximum();

    /** Unterer Griff, immer &gt;= minimum und &lt;= highValue. */
    int getLowValue();

    /** Oberer Griff, immer &lt;= maximum und &gt;= lowValue. */
    int getHighValue();

    void setLowValue(int low);

    void setHighValue(int high);

    /** Setzt beide Griffe atomar (eine Benachrichtigung, korrekt geordnet). */
    void setRange(int low, int high);

    void setBounds(int minimum, int maximum);

    /** Normierte Position 0..1 des unteren Griffs im Bereich. */
    double getLowFraction();

    /** Normierte Position 0..1 des oberen Griffs im Bereich. */
    double getHighFraction();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
