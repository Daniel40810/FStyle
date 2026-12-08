package com.dan.fcollapsiblepanel;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Einfache Default-Implementierung von {@link FCollapsiblePanelModel}.
 */
public class DefaultFCollapsiblePanelModel implements FCollapsiblePanelModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private boolean expanded;

    public DefaultFCollapsiblePanelModel() {
        this(true);
    }

    public DefaultFCollapsiblePanelModel(boolean expanded) {
        this.expanded = expanded;
    }

    @Override
    public boolean isExpanded() {
        return expanded;
    }

    @Override
    public void setExpanded(boolean expanded) {
        if (this.expanded == expanded) {
            return;
        }
        boolean old = this.expanded;
        this.expanded = expanded;
        pcs.firePropertyChange("expanded", old, expanded);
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
