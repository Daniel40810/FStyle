package com.dan.fmobiletree;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Datenvertrag für {@link FMobileTree}.
 * Hält nur den Wurzelknoten; die Baumstruktur steckt in den
 * {@link FMobileNode}-Objekten selbst.
 *
 * Strukturelle Änderungen propagieren über die Knoten-eigene
 * PropertyChangeSupport-Kette. Der Model-Listener auf dem
 * Wurzelknoten wird vom Tree registriert.
 */
public interface FMobileTreeModel {
    /** Wurzelknoten. Nie null. */
    FMobileNode getRoot();

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
