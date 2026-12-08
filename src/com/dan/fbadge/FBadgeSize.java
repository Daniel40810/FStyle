package com.dan.fbadge;

/** Standard-Größenstufen für {@link FBadge} (Höhe in px + passende Schriftgröße). */
public enum FBadgeSize {

    SIZE_16(16, 9.5f),
    SIZE_20(20, 10.5f),
    SIZE_24(24, 11.5f),
    SIZE_32(32, 13.5f),
    SIZE_40(40, 16f);

    public final int px;
    public final float fontSize;

    FBadgeSize(int px, float fontSize) {
        this.px = px;
        this.fontSize = fontSize;
    }

    public int getPx() {
        return px;
    }

    public float getFontSize() {
        return fontSize;
    }

    /** Nächstliegende Standardgröße zu einem Pixel-Wert. */
    public static FBadgeSize nearest(int px) {
        FBadgeSize best = SIZE_24;
        int bestDiff = Integer.MAX_VALUE;
        for (FBadgeSize s : values()) {
            int diff = Math.abs(s.px - px);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = s;
            }
        }
        return best;
    }
}
