package com.dan.ftogglebutton;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Standard-Implementierung von {@link FToggleButtonModel}. Haelt Zustand
 * und Tristate-Flag, benachrichtigt Listener ueber {@link PropertyChangeSupport}
 * fuer sowohl {@code "state"} als auch die abgeleitete boolesche
 * {@code "selected"}-Property.
 */
public class DefaultFToggleButtonModel implements FToggleButtonModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private FToggleButtonState state = FToggleButtonState.OFF;
    private boolean tristate = false;

    public DefaultFToggleButtonModel() {
    }

    public DefaultFToggleButtonModel(boolean selected) {
        this.state = selected ? FToggleButtonState.ON : FToggleButtonState.OFF;
    }

    @Override
    public boolean isSelected() {
        return state == FToggleButtonState.ON;
    }

    @Override
    public void setSelected(boolean selected) {
        setState(selected ? FToggleButtonState.ON : FToggleButtonState.OFF);
    }

    @Override
    public void toggle() {
        switch (state) {
            case OFF:
                setState(FToggleButtonState.ON);
                break;
            case ON:
                setState(tristate ? FToggleButtonState.INDETERMINATE : FToggleButtonState.OFF);
                break;
            case INDETERMINATE:
            default:
                setState(FToggleButtonState.OFF);
                break;
        }
    }

    @Override
    public FToggleButtonState getState() {
        return state;
    }

    @Override
    public void setState(FToggleButtonState newState) {
        if (newState == null) {
            throw new IllegalArgumentException("state darf nicht null sein");
        }
        if (newState == FToggleButtonState.INDETERMINATE && !tristate) {
            newState = FToggleButtonState.OFF;
        }
        FToggleButtonState old = this.state;
        if (old == newState) {
            return;
        }
        this.state = newState;
        pcs.firePropertyChange("state", old, newState);
        pcs.firePropertyChange("selected", old == FToggleButtonState.ON, newState == FToggleButtonState.ON);
    }

    @Override
    public boolean isTristate() {
        return tristate;
    }

    @Override
    public void setTristate(boolean tristate) {
        boolean old = this.tristate;
        this.tristate = tristate;
        if (old != tristate) {
            pcs.firePropertyChange("tristate", old, tristate);
        }
        if (!tristate && state == FToggleButtonState.INDETERMINATE) {
            setState(FToggleButtonState.OFF);
        }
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
