package com.dan.fsonarscope;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FSonarScope}: ein rechteckiges Bathymetrie-Raster
 * (Tiefen in Metern) plus eine Liste von Kontakten.
 *
 * <p>Das Raster deckt das Quadrat ab, das den Scope-Kreis umschreibt. Zeile 0 liegt
 * im Norden (oben), Spalte 0 im Westen (links).</p>
 */
public interface FSonarScopeModel {

    /** Anzahl Rasterzeilen (Nord nach Sued), mindestens 2. */
    int getRowCount();

    /** Anzahl Rasterspalten (West nach Ost), mindestens 2. */
    int getColumnCount();

    /** Wassertiefe an der Rasterstelle in Metern, positiv nach unten. */
    double getDepth(int row, int col);

    /** Radius der Scope-Abdeckung in Metern (Mitte bis Aussenrand). */
    double getRangeMeters();

    int getContactCount();

    FSonarContact getContact(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
