package com.dan.fbadgeavatar;

import java.awt.Color;

/** Fester Status-Zustand, gerendert als farbiger Punkt am Avatar-Rand. */
public enum FAvatarStatus {
    NONE(null),
    ONLINE(new Color(0x00, 0xCC, 0x66)),
    AWAY(new Color(0xFF, 0x8C, 0x00)),
    BUSY(new Color(0xB3, 0x00, 0x1B)),
    OFFLINE(new Color(0x5A, 0x62, 0x70));

    public final Color color;

    FAvatarStatus(Color color) {
        this.color = color;
    }
}
