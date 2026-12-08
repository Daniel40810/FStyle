package com.dan.fregattachart;

/**
 * Form der Regattabahn. Bestimmt, wie stark eine Bahn seitlich (in Z) vom
 * geraden Kurs abweicht — als Vielfaches der Bahnbreite.
 */
public enum FRegattaCourse {

    /** Gerader Kurs: alle Boote fahren auf ihrer Bahn geradeaus. */
    STRAIGHT("Gerade") {
        @Override
        public float lateralOffset(float progress, int lane, int laneCount) {
            return 0f;
        }
    },

    /** Leicht auffächernder Kurs — die Boote driften mit dem Fortschritt auseinander. */
    DIAGONAL("Diagonal") {
        @Override
        public float lateralOffset(float progress, int lane, int laneCount) {
            float centered = laneCount <= 1 ? 0f : (lane - (laneCount - 1) / 2f) / ((laneCount - 1) / 2f);
            return centered * progress * 0.45f;
        }
    },

    /** Kreuzkurs: sanftes Auf und Ab quer zur Bahn (Am-Wind-Schläge). */
    SERPENTINE("Kreuzkurs") {
        @Override
        public float lateralOffset(float progress, int lane, int laneCount) {
            float phase = lane * 0.35f;
            return (float) Math.sin(progress * Math.PI * 2.0 + phase) * 0.42f;
        }
    };

    private final String displayName;

    FRegattaCourse(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Seitlicher Versatz der Bahn an dieser Stelle, in Vielfachen der Bahnbreite.
     *
     * @param progress  0..1 entlang der Bahn
     * @param lane      Bahnindex des Boots
     * @param laneCount Gesamtzahl der Bahnen
     */
    public abstract float lateralOffset(float progress, int lane, int laneCount);

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
