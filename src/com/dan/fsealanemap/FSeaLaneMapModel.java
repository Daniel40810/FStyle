package com.dan.fsealanemap;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag f&uuml;r {@link FSeaLaneMap}: H&auml;fen, Routen und Schiffe. Die
 * Komponente rendert ausschlie&szlig;lich aus dem Model und zeichnet neu, sobald ein
 * {@code PropertyChangeEvent} mit dem Namen {@link #PROP_DATA} eintrifft.
 *
 * <p>Die drei Ebenen sind bewusst getrennt: H&auml;fen &auml;ndern sich selten, Routen
 * gelegentlich, Schiffe st&auml;ndig. Ein Model, das alles in einer Liste f&uuml;hrt,
 * m&uuml;sste bei jeder Positionsmeldung die ganze Karte neu aufbauen.</p>
 *
 * @author com.dan
 */
public interface FSeaLaneMapModel {

    /** Property-Name f&uuml;r Daten&auml;nderungen an Schiffen (h&auml;ufig). */
    String PROP_DATA = "data";

    /** Property-Name f&uuml;r &Auml;nderungen an H&auml;fen oder Routen (selten, teurer). */
    String PROP_TOPOLOGY = "topology";

    int getPortCount();

    FPort getPort(int index);

    int getLaneCount();

    FLane getLane(int index);

    int getVesselCount();

    FVessel getVessel(int index);

    /**
     * Gr&ouml;&szlig;te Ladung im Datensatz &mdash; gemeinsamer Ma&szlig;stab f&uuml;r Rumpfgr&ouml;&szlig;e
     * und Kielwasserbreite.
     */
    double getMaxCargo();

    /** Einheit der Ladung f&uuml;r Tooltips, z.&nbsp;B. {@code "Vorg."}; darf {@code null} sein. */
    String getCargoUnit();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
