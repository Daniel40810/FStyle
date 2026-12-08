package com.dan.fbubblechart;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Data contract for {@link FGravityBubbleChart}.
 * <p>
 * The chart renders exclusively from the model. Mutations fire a
 * {@code PropertyChangeEvent} named {@link #PROP_DATA} (structural change,
 * e.g. add/remove) or {@link #PROP_VALUE} (a single entry's value changed),
 * so the component can spawn / implode / resize bubbles with animation.
 * </p>
 */
public interface FGravityBubbleChartModel {

    /** Fired on add / remove / clear (structure changed). */
    String PROP_DATA = "data";
    /** Fired when a single entry's value changed. */
    String PROP_VALUE = "value";

    int getEntryCount();
    FBubbleEntry getEntry(int index);
    List<FBubbleEntry> getEntries();

    /** Largest value across entries (for size normalization). Returns 1.0 if empty. */
    double getMaxValue();

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
