package com.dan.fshoal;

import java.beans.PropertyChangeListener;

/**
 * Daten-Vertrag f&uuml;r {@link FShoal}. Die Komponente rendert ausschlie&szlig;lich aus
 * diesem Model &mdash; sie h&auml;lt selbst keine Nutzdaten.
 *
 * <p>&Auml;nderungen werden per {@link PropertyChangeListener} unter dem Property-Namen
 * {@value #PROPERTY_DATA} gemeldet. {@link FShoal} baut daraufhin den Schwarm neu auf
 * (bzw. gleicht ihn ab) und rechnet die Konformit&auml;ts-Kennzahlen neu.</p>
 *
 * @author com.dan
 */
public interface FShoalModel {

    /** Property-Name, unter dem Datenaenderungen gefeuert werden. */
    String PROPERTY_DATA = "data";

    /** Anzahl der Datenpunkte (= Anzahl Fische). */
    int getPointCount();

    /** Datenpunkt an Position {@code index}, niemals {@code null}. */
    FShoalDataPoint getPoint(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
