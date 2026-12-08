package com.dan.fparticlegauge;

/**
 * Formatiert Zahlenwerte für Skalenbeschriftung und Zentralanzeige des
 * {@link FParticleGauge}.
 *
 * @author com.dan
 */
public interface FGaugeLabelFormatter {

    /**
     * @param gauge die aufrufende Komponente (für Einheit, Bereich &hellip;)
     * @param value der zu formatierende Wert
     * @param tick  {@code true} für eine Skalenmarke, {@code false} für die
     *              große Zentralanzeige &mdash; erlaubt kürzere Tick-Labels
     */
    String format(FParticleGauge gauge, double value, boolean tick);
}
