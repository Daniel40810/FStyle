package com.dan.fcradle;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FNewtonCradle}: die Kugelreihe.
 * <p>
 * Das Model hält Anzahl, Farben und den Zustand ({@code theta}/{@code omega})
 * aller Kugeln. Die Integration der Bewegungsgleichung und das Rendering
 * übernimmt die Komponente — das Model ist reiner Datenhalter.
 * <p>
 * Strukturänderungen (Kugelzahl, Farbschema) werden über
 * {@link PropertyChangeListener} propagiert, damit die Komponente neu
 * layouten und zeichnen kann.
 *
 * @author com.dan
 */
public interface FNewtonCradleModel {

    /** Property-Name bei geänderter Kugelanzahl. */
    String PROP_BALL_COUNT = "ballCount";

    /** Property-Name bei geändertem Farbschema. */
    String PROP_PRESET = "preset";

    /** @return Anzahl der Kugeln (mindestens 2). */
    int getBallCount();

    /** Setzt die Kugelanzahl; bestehende Kugeln bleiben nach Möglichkeit erhalten. */
    void setBallCount(int count);

    /**
     * @param index Kugelindex, 0 = ganz links
     * @return die Kugel an dieser Position
     */
    FCradleBall getBall(int index);

    /** Färbt alle Kugeln gemäß dem Preset ein. */
    void applyPreset(FCradlePreset preset);

    /** Setzt alle Kugeln in die Ruhelage. */
    void resetAll();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
