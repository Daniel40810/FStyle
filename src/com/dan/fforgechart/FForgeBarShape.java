package com.dan.fforgechart;

/**
 * Körperform der Datenbalken im {@link FForgeChart}.
 *
 * <ul>
 *   <li>{@link #INGOT} &mdash; angeschrägter Barren (oben schmaler), der klassische Gussbarren</li>
 *   <li>{@link #BILLET} &mdash; gerader Quaderknüppel ohne Verjüngung</li>
 *   <li>{@link #ROD} &mdash; runder Rundstahl</li>
 * </ul>
 *
 * @author com.dan
 */
public enum FForgeBarShape {

    /** Gussbarren: Deckfläche um {@code taper} verjüngt. */
    INGOT(0.72f),
    /** Knüppel: gerade Seitenflächen. */
    BILLET(1f),
    /** Rundstahl: Zylinder. */
    ROD(1f);

    /** Verhältnis Deckfläche zu Grundfläche (1 = keine Verjüngung). */
    public final float topScale;

    FForgeBarShape(float topScale) {
        this.topScale = topScale;
    }
}
