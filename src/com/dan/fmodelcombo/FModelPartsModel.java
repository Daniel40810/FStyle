package com.dan.fmodelcombo;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * FModelPartsModel &mdash; Datenvertrag fuer {@link FModelPartComboBox}: die Liste der Teile
 * eines gruppierten OBJ-Modells plus der aktuell ausgewaehlte und der aktuell gehoverte Index.
 *
 * <p>Aenderungen propagieren ueber {@link PropertyChangeListener} mit den Property-Namen
 * {@code "parts"}, {@code "selectedIndex"} und {@code "hoveredIndex"}.</p>
 *
 * @author com.dan
 */
public interface FModelPartsModel {

    int getPartCount();

    FModelPart getPart(int index);

    List<FModelPart> getParts();

    int getSelectedIndex();

    void setSelectedIndex(int index);

    int getHoveredIndex();

    void setHoveredIndex(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
