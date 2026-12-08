package com.dan.ftidalgauge;

import java.io.Serializable;

/**
 * Ein Hoch- oder Niedrigwasser-Ereignis: Zeitpunkt, Wasserstand und Art.
 *
 * <p>Wird von {@link FTidalGaugeModel#findEvents(long, long)} aus der Tidenkurve
 * berechnet (Extremwertsuche mit anschlie&szlig;ender parabolischer Verfeinerung) und
 * von {@link FTidalGauge} als Marke gezeichnet.</p>
 *
 * @author com.dan
 */
public final class FTideEvent implements Serializable, Comparable<FTideEvent> {

    private static final long serialVersionUID = 1L;

    private final long timeMillis;
    private final double levelMeters;
    private final FTideEventType type;
    private final boolean forecast;

    /**
     * @param timeMillis  Zeitpunkt (UTC-Millisekunden)
     * @param levelMeters Wasserstand in Metern &uuml;ber Pegelnull
     * @param type        Hoch- oder Niedrigwasser
     * @param forecast    {@code true}, wenn das Ereignis in der Zukunft liegt
     */
    public FTideEvent(long timeMillis, double levelMeters, FTideEventType type, boolean forecast) {
        if (type == null) throw new IllegalArgumentException("type == null");
        this.timeMillis = timeMillis;
        this.levelMeters = levelMeters;
        this.type = type;
        this.forecast = forecast;
    }

    public long getTimeMillis()     { return timeMillis; }
    public double getLevelMeters()  { return levelMeters; }
    public FTideEventType getType() { return type; }

    /** {@code true}, wenn das Ereignis im Vorhersagebereich liegt. */
    public boolean isForecast()     { return forecast; }

    /** {@code true} bei Hochwasser. */
    public boolean isHighWater()    { return type == FTideEventType.HIGH_WATER; }

    @Override
    public int compareTo(FTideEvent o) {
        return Long.compare(timeMillis, o.timeMillis);
    }

    @Override
    public String toString() {
        return String.format("%s %.2fm @%d%s",
                type.getShortLabel(), levelMeters, timeMillis, forecast ? " (Vorhersage)" : "");
    }
}
