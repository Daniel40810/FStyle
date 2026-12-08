package com.dan.fcollapsiblepanel;

import java.util.EventListener;

/**
 * Benachrichtigt ueber abgeschlossene Expand-/Collapse-Uebergaenge eines
 * {@link FCollapsiblePanel}. Wird erst gefeuert, wenn die Hoehen-Animation
 * ihr Ziel erreicht hat (nicht bei jedem Animations-Tick).
 */
public interface FCollapsiblePanelListener extends EventListener {
    void expansionChanged(FCollapsiblePanel panel, boolean expanded);
}
