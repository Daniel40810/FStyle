package com.dan.fpropertygrid;

import java.util.EventListener;

/** Wird benachrichtigt, sobald ein Editor-Wert im Grid committet wurde. */
public interface FPropertyGridListener extends EventListener {
    void valueChanged(String propertyName, Object oldValue, Object newValue);
}
