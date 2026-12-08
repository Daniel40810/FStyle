package com.dan.fparticlegauge;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag des {@link FParticleGauge}.
 *
 * <p>Trennt bewusst zwei Größen: {@link #getValue()} bestimmt den
 * <b>Füllstand</b> (wie weit der Bogen belegt ist und wie viele Partikel
 * leuchten), {@link #getFlowRate()} unabhängig davon den <b>Durchsatz</b> (wie
 * schnell und unruhig sie zirkulieren). So lässt sich &bdquo;Tank zu 30 % voll,
 * aber Durchsatz am Anschlag&ldquo; darstellen.</p>
 *
 * @author com.dan
 */
public interface FParticleGaugeModel {

    String PROP_VALUE = "value";
    String PROP_RANGE = "range";
    String PROP_FLOW  = "flowRate";
    String PROP_ZONES = "zones";

    double getMinimum();

    double getMaximum();

    double getValue();

    /** Durchsatz 0.0&ndash;1.0; steuert Umlaufgeschwindigkeit und Turbulenz. */
    double getFlowRate();

    /** Einheit für die Zentralanzeige, z.&nbsp;B. {@code "bar"}. Darf leer sein. */
    String getUnit();

    /** Alle Zonen. Nie {@code null}. */
    List<FGaugeZone> getZones();

    /** Die Zone, in der {@code value} liegt, oder {@code null}. */
    FGaugeZone getZoneFor(double value);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
