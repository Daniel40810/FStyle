package com.dan.fflowfunnel;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Datenvertrag für {@link FFlowFunnel}.
 * Strukturelle Änderungen feuern PropertyChange "stages".
 * Werteänderungen feuern PropertyChange "value".
 */
public interface FFlowFunnelModel {
    /** Alle Kammern in Pipeline-Reihenfolge. */
    List<FFunnelStage> getStages();
    int getStageCount();
    FFunnelStage getStage(int index);

    /** Maximaler total-Wert über alle Kammern (für Breitenberechnung). */
    double getMaxTotal();

    /** Titel der Pipeline (optional, erscheint als Überschrift). */
    String getTitle();

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
