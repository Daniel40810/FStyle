package com.dan.fbadge;

import java.awt.Color;

/** Statuswerte für {@link FBadgeVariant#STATUS}, jeweils mit fester Signalfarbe. */
public enum FBadgeStatus {

    ONLINE("Online", new Color(0x00, 0xC8, 0x53)),
    OFFLINE("Offline", new Color(0x6B, 0x72, 0x80)),
    IDLE("Abwesend", new Color(0xFF, 0xB3, 0x00)),
    BUSY("Besch\u00E4ftigt", new Color(0xE5, 0x39, 0x35));

    private final String label;
    private final Color color;

    FBadgeStatus(String label, Color color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() {
        return label;
    }

    public Color getColor() {
        return color;
    }

    @Override
    public String toString() {
        return label;
    }
}
