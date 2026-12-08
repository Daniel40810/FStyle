package com.dan.fwizard;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag für {@link FWizard}. Die Komponente rendert ausschließlich aus
 * diesem Model; Änderungen propagieren über {@link PropertyChangeListener}
 * ("steps" bei Struktur-, "currentIndex" bei Navigationsänderung).
 */
public interface FWizardModel {

    List<FWizardStep> getSteps();

    int getCurrentIndex();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
