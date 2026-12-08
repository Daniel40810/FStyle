package com.dan.fnixiecounter;

/** Standard-Größenstufen für {@link FNixieCounter} (Glaskolben-Breite/-Höhe in px). */
public enum FNixieTubeSize {

    SMALL(34, 62),
    MEDIUM(46, 84),
    LARGE(60, 110),
    HUGE(78, 142);

    /** Breite des Glaskolbens in px. */
    public final int tubeWidth;
    /** Höhe des Glaskolbens in px (ohne Sockel-Pins/Bodenplatte). */
    public final int tubeHeight;

    FNixieTubeSize(int tubeWidth, int tubeHeight) {
        this.tubeWidth = tubeWidth;
        this.tubeHeight = tubeHeight;
    }

    public int getTubeWidth() {
        return tubeWidth;
    }

    public int getTubeHeight() {
        return tubeHeight;
    }

    /** Nächstliegende Standardgröße zu einer gewünschten Röhrenhöhe. */
    public static FNixieTubeSize nearest(int height) {
        FNixieTubeSize best = MEDIUM;
        int bestDiff = Integer.MAX_VALUE;
        for (FNixieTubeSize s : values()) {
            int diff = Math.abs(s.tubeHeight - height);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = s;
            }
        }
        return best;
    }
}
