package com.dan.ftidalgauge;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag des {@link FTidalGauge}.
 *
 * <p>Das Model kennt die ortsspezifischen harmonischen Konstanten einer Pegelstation
 * und liefert daraus den Wasserstand zu jedem Zeitpunkt sowie die daraus abgeleiteten
 * Hoch-/Niedrigwasser-Ereignisse. Die Komponente rendert ausschlie&szlig;lich aus dem
 * Model &mdash; sie rechnet selbst keine Gezeiten.</p>
 *
 * <p>Alle H&ouml;hen in <b>Metern &uuml;ber Pegelnull</b> (PNP), alle Zeiten in
 * <b>UTC-Millisekunden</b> seit Epoch.</p>
 *
 * @author com.dan
 */
public interface FTidalGaugeModel {

    /** Name der Pegelstation, z.&nbsp;B. {@code "Cuxhaven Steubenhoeft"}. */
    String getStationName();

    /** Mittleres Wasser {@code Z0} in Metern &uuml;ber Pegelnull. */
    double getDatumMeters();

    /** Alle harmonischen Terme der Station (nie {@code null}). */
    List<FTidalHarmonic> getHarmonics();

    /**
     * Wasserstand in Metern &uuml;ber Pegelnull zum gegebenen Zeitpunkt.
     *
     * @param epochMillis UTC-Millisekunden
     */
    double getLevelAt(long epochMillis);

    /**
     * Sucht alle Hoch- und Niedrigwasser im angegebenen Zeitfenster.
     *
     * @param fromMillis Beginn (einschlie&szlig;lich)
     * @param toMillis   Ende (einschlie&szlig;lich)
     * @return chronologisch sortierte Liste, nie {@code null}
     */
    List<FTideEvent> findEvents(long fromMillis, long toMillis);

    /** Sturmflut-Schwellen, aufsteigend nach H&ouml;he (nie {@code null}). */
    List<FStormThreshold> getStormThresholds();

    /** Historische H&ouml;chstmarke in Metern &uuml;ber Pegelnull. */
    double getHistoricHighMeters();

    /** Beschriftung der historischen H&ouml;chstmarke, z.&nbsp;B. {@code "HHThw 1976"}. */
    String getHistoricHighLabel();

    /**
     * Zeitpunkt, ab dem die Kurve als Vorhersage gilt (ged&auml;mpfte Darstellung).
     * &Uuml;blicherweise {@code System.currentTimeMillis()}.
     */
    long getForecastStartMillis();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
