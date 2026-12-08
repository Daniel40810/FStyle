package com.dan.fsplitpane;

/**
 * Wird benachrichtigt, wenn sich die Divider-Position einer {@link FSplitPane}
 * ändert — sowohl bei manuellem Ziehen (bei {@code continuousLayout == true}
 * bei jedem Zwischenschritt, sonst erst beim Loslassen) als auch bei
 * programmatischen Änderungen ({@code setDividerPosition}/{@code setDividerPositionPixel})
 * und bei One-Touch-Collapse/Expand.
 */
@FunctionalInterface
public interface FDividerListener {

    /**
     * @param pane                 die auslösende FSplitPane
     * @param newPositionPx        neue Divider-Position in Pixeln (entlang der Split-Achse)
     * @param newPositionNormalized neue Divider-Position normiert, 0.0 .. 1.0
     */
    void dividerMoved(FSplitPane pane, int newPositionPx, double newPositionNormalized);
}
