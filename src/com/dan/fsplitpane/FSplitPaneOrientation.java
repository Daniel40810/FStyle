package com.dan.fsplitpane;

/**
 * Ausrichtung des Splitters innerhalb einer {@link FSplitPane}.
 * <p>
 * {@code HORIZONTAL} bedeutet: die Trennlinie selbst ist vertikal, die beiden
 * Komponenten sitzen nebeneinander (links/rechts) — analog zu
 * {@code JSplitPane.HORIZONTAL_SPLIT}.
 * <p>
 * {@code VERTICAL} bedeutet: die Trennlinie ist horizontal, die Komponenten
 * sitzen übereinander (oben/unten) — analog zu {@code JSplitPane.VERTICAL_SPLIT}.
 */
public enum FSplitPaneOrientation {
    HORIZONTAL,
    VERTICAL
}
