package com.dan.fcollapsiblepanel;

/**
 * Zustand eines {@link FCollapsiblePanel}.
 * <p>
 * {@code TRANSITIONING} gilt fuer jeden Frame, in dem die Hoehen-Animation
 * noch nicht das Ziel erreicht hat (egal ob RISE- oder SETTLE-Phase).
 */
public enum FCollapsiblePanelState {
    COLLAPSED,
    EXPANDED,
    TRANSITIONING
}
