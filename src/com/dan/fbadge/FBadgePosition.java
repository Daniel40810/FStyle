package com.dan.fbadge;

/**
 * Anker-Position für das Overlay-Andocken via {@link FBadge#attachTo}.
 * Der Mittelpunkt des Badges wird auf den entsprechenden Ankerpunkt des
 * Ziel-Components gelegt — für Ecken entsteht dadurch der klassische
 * halb-überlappende Notification-Bubble-Effekt.
 */
public enum FBadgePosition {

    TOP_LEFT(0f, 0f),
    TOP_RIGHT(1f, 0f),
    BOTTOM_LEFT(0f, 1f),
    BOTTOM_RIGHT(1f, 1f),
    CENTER(0.5f, 0.5f);

    /** Ankerpunkt als Anteil (0..1) von Breite/Höhe des Ziel-Components. */
    public final float anchorX;
    public final float anchorY;

    FBadgePosition(float anchorX, float anchorY) {
        this.anchorX = anchorX;
        this.anchorY = anchorY;
    }
}
