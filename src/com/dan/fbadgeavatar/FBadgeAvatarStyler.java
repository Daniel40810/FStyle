package com.dan.fbadgeavatar;

import java.awt.Color;

/** Wiederverwendbares Aussehens-Preset für {@link FBadgeAvatar}. */
public final class FBadgeAvatarStyler {

    public int diameter = 40;
    public Color colorTop = new Color(0x00, 0xB5, 0xAD);
    public Color colorBottom = new Color(0x8B, 0x00, 0x24);
    public FAvatarShape shape = FAvatarShape.CIRCLE;

    public FBadgeAvatarStyler() {
    }

    public void apply(FBadgeAvatar avatar) {
        avatar.setDiameter(diameter);
        avatar.setColorTop(colorTop);
        avatar.setColorBottom(colorBottom);
        avatar.setShape(shape);
    }

    public static FBadgeAvatarStyler small() {
        FBadgeAvatarStyler s = new FBadgeAvatarStyler();
        s.diameter = 28;
        return s;
    }

    public static FBadgeAvatarStyler large() {
        FBadgeAvatarStyler s = new FBadgeAvatarStyler();
        s.diameter = 64;
        return s;
    }

    public static FBadgeAvatarStyler square() {
        FBadgeAvatarStyler s = new FBadgeAvatarStyler();
        s.shape = FAvatarShape.ROUNDED_SQUARE;
        return s;
    }
}
