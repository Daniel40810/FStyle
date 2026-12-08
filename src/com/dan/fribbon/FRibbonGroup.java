package com.dan.fribbon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Eine semantische Gruppe von {@link FRibbonAction}s innerhalb eines {@link FRibbon}
 * (z. B. "Datei", "Bearbeiten", "Ansicht"). Reine Datenstruktur ohne Swing-Bezug.
 */
public class FRibbonGroup {

    private String label;
    private final List<FRibbonAction> actions = new ArrayList<>();
    private boolean dividerAfter = true;
    private boolean enabled = true;

    public FRibbonGroup(String label) {
        this.label = label;
    }

    public FRibbonGroup(String label, List<FRibbonAction> actions) {
        this.label = label;
        if (actions != null) {
            this.actions.addAll(actions);
        }
    }

    public FRibbonGroup addAction(FRibbonAction action) {
        if (action == null) {
            throw new IllegalArgumentException("action darf nicht null sein");
        }
        actions.add(action);
        return this;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public List<FRibbonAction> getActions() {
        return Collections.unmodifiableList(actions);
    }

    /** Ob nach dieser Gruppe ein vertikaler Trenner gezeichnet wird (ignoriert bei der letzten Gruppe). */
    public boolean isDividerAfter() {
        return dividerAfter;
    }

    public void setDividerAfter(boolean dividerAfter) {
        this.dividerAfter = dividerAfter;
    }

    /** Deaktiviert alle Actions dieser Gruppe visuell (40% Alpha, keine Events) in FRibbon. */
    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
