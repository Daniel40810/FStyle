package com.dan.fbadge;

import java.awt.Color;

/**
 * Kapselt ein wiederverwendbares Aussehens-Preset für {@link FBadge}.
 * Mutiert kein Model, startet keine Timer, ruft kein repaint() (das
 * erledigen die Setter der Komponente selbst).
 */
public final class FBadgeStyler {

    public FBadgeVariant variant = FBadgeVariant.NOTIFICATION;
    public FBadgeSize size = FBadgeSize.SIZE_24;
    public Color backgroundColor = new Color(0x8B, 0x00, 0x24);
    public Color textColor = Color.WHITE;
    public Color glassRim = new Color(140, 200, 255, 150);
    public boolean pulseOnChange = true;
    public boolean fadeOnVisibilityChange = true;

    public FBadgeStyler() {
    }

    public void apply(FBadge badge) {
        badge.setVariant(variant);
        badge.setBadgeSize(size);
        badge.setBackgroundColor(backgroundColor);
        badge.setTextColor(textColor);
        badge.setGlassRim(glassRim);
        badge.setPulseOnChange(pulseOnChange);
        badge.setFadeOnVisibilityChange(fadeOnVisibilityChange);
    }

    public FBadge build(String value) {
        FBadge b = new FBadge(value);
        apply(b);
        return b;
    }

    /** Kräftige Weinrot-Blase für Zähler auf Buttons/Icons. */
    public static FBadgeStyler notification() {
        FBadgeStyler s = new FBadgeStyler();
        s.variant = FBadgeVariant.NOTIFICATION;
        s.backgroundColor = new Color(0x8B, 0x00, 0x24);
        s.textColor = Color.WHITE;
        s.size = FBadgeSize.SIZE_20;
        return s;
    }

    /** Kleiner Statuspunkt, Farbe kommt aus {@link FBadgeStatus}. */
    public static FBadgeStyler status() {
        FBadgeStyler s = new FBadgeStyler();
        s.variant = FBadgeVariant.STATUS;
        s.size = FBadgeSize.SIZE_16;
        s.pulseOnChange = false;
        return s;
    }

    /** Dezentes Label mit Glas-Look, z. B. für Tab-Beschriftungen. */
    public static FBadgeStyler label() {
        FBadgeStyler s = new FBadgeStyler();
        s.variant = FBadgeVariant.LABEL;
        s.backgroundColor = new Color(0x00, 0xB5, 0xAD);
        s.textColor = Color.WHITE;
        s.size = FBadgeSize.SIZE_24;
        return s;
    }

    /** Kompakte Pillenform für Tag-Listen. */
    public static FBadgeStyler tag() {
        FBadgeStyler s = new FBadgeStyler();
        s.variant = FBadgeVariant.TAG;
        s.backgroundColor = new Color(180, 220, 255, 40);
        s.textColor = new Color(0xEA, 0xFB, 0xFF);
        s.size = FBadgeSize.SIZE_20;
        s.pulseOnChange = false;
        return s;
    }
}
