package com.dan.fparticlegauge;

/**
 * Ereignisse des {@link FParticleGauge}.
 *
 * <p>Alle Callbacks laufen auf dem EDT.</p>
 *
 * @author com.dan
 */
public interface FParticleGaugeListener {

    /** Der Messwert hat sich geändert (Modell-seitig, nicht die Animation). */
    void valueChanged(FParticleGauge gauge, double oldValue, double newValue);

    /**
     * Der Wert hat eine Zonengrenze überschritten.
     *
     * @param from vorherige Zone, kann {@code null} sein
     * @param to   neue Zone, kann {@code null} sein
     */
    void zoneChanged(FParticleGauge gauge, FGaugeZone from, FGaugeZone to);

    /** Der Zeiger hat sein Ziel erreicht und ausgeschwungen. */
    void settled(FParticleGauge gauge, double value);

    /** Bequeme Basisklasse &mdash; überschreibt nur, was gebraucht wird. */
    class Adapter implements FParticleGaugeListener {
        @Override public void valueChanged(FParticleGauge g, double o, double n) { }
        @Override public void zoneChanged(FParticleGauge g, FGaugeZone f, FGaugeZone t) { }
        @Override public void settled(FParticleGauge g, double v) { }
    }
}
