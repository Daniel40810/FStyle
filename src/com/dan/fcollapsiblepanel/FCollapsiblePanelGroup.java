package com.dan.fcollapsiblepanel;

import java.util.ArrayList;
import java.util.List;

/**
 * Leichtgewichtiger Accordion-Koordinator: haelt eine Gruppe von
 * {@link FCollapsiblePanel}s im Single-Expand-Modus - wird eines
 * expandiert, klappen alle anderen in der Gruppe automatisch zu.
 * <p>
 * Mutiert keine Panel-Geometrie selbst, sondern nutzt ausschliesslich
 * {@link FCollapsiblePanel#setExpanded(boolean)} und reagiert auf
 * {@link FCollapsiblePanelListener}.
 */
public final class FCollapsiblePanelGroup {

    private final List<FCollapsiblePanel> panels = new ArrayList<>();
    private boolean allowAllCollapsed = true;
    private boolean updating;

    private final FCollapsiblePanelListener listener = (panel, expanded) -> {
        if (updating) {
            return;
        }
        if (expanded) {
            collapseOthers(panel);
        } else if (!allowAllCollapsed && noneExpanded()) {
            updating = true;
            panel.setExpanded(true);
            updating = false;
        }
    };

    public FCollapsiblePanelGroup() {
    }

    public FCollapsiblePanelGroup(boolean allowAllCollapsed) {
        this.allowAllCollapsed = allowAllCollapsed;
    }

    public void add(FCollapsiblePanel panel) {
        if (panels.contains(panel)) {
            return;
        }
        panels.add(panel);
        panel.addFCollapsiblePanelListener(listener);
        if (panel.isExpanded()) {
            collapseOthers(panel);
        }
    }

    public void remove(FCollapsiblePanel panel) {
        panels.remove(panel);
        panel.removeFCollapsiblePanelListener(listener);
    }

    public List<FCollapsiblePanel> getPanels() {
        return new ArrayList<>(panels);
    }

    public boolean isAllowAllCollapsed() {
        return allowAllCollapsed;
    }

    public void setAllowAllCollapsed(boolean allowAllCollapsed) {
        this.allowAllCollapsed = allowAllCollapsed;
    }

    private void collapseOthers(FCollapsiblePanel keepExpanded) {
        updating = true;
        for (FCollapsiblePanel p : panels) {
            if (p != keepExpanded && p.isExpanded()) {
                p.setExpanded(false);
            }
        }
        updating = false;
    }

    private boolean noneExpanded() {
        for (FCollapsiblePanel p : panels) {
            if (p.isExpanded()) {
                return false;
            }
        }
        return true;
    }
}
