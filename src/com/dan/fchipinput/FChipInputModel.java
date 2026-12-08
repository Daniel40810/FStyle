package com.dan.fchipinput;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag für {@link FChipInput}. Die Komponente rendert ausschließlich
 * aus diesem Model; Änderungen propagieren über {@link PropertyChangeListener}
 * ("chips").
 */
public interface FChipInputModel {

    List<String> getChips();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
