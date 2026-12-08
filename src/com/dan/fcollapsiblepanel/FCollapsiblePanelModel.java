package com.dan.fcollapsiblepanel;

import java.beans.PropertyChangeListener;

/**
 * Zustands-Vertrag fuer {@link FCollapsiblePanel}. Haelt ausschliesslich den
 * logischen Expanded-Zustand; die Hoehen-Animation lebt in der Komponente
 * selbst (Praesentationsdetail, kein Modell-Zustand).
 * <p>
 * Aenderungen werden ueber {@code PropertyChangeSupport} mit dem
 * Property-Namen {@code "expanded"} propagiert.
 */
public interface FCollapsiblePanelModel {

    boolean isExpanded();

    void setExpanded(boolean expanded);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
