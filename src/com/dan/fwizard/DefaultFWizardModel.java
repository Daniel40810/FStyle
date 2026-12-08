package com.dan.fwizard;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mutable Standard-Implementierung von {@link FWizardModel}.
 * <p>
 * Verfolgt zusätzlich {@code highestReached} — den am weitesten validierten
 * Schritt-Index. Rückwärts-Navigation ({@link #goTo(int)} mit kleinerem Index)
 * ist immer frei möglich; vorwärts erlaubt {@link #goTo(int)} nur bis
 * {@code highestReached} (bereits validierte Schritte). Darüber hinaus geht es
 * nur sequenziell über {@link #next()}.
 */
public class DefaultFWizardModel implements FWizardModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FWizardStep> steps = new ArrayList<>();
    private int currentIndex = 0;
    private int highestReached = 0;

    public DefaultFWizardModel() {
    }

    public DefaultFWizardModel(List<FWizardStep> initialSteps) {
        this.steps.addAll(initialSteps);
    }

    public void addStep(FWizardStep step) {
        List<FWizardStep> old = new ArrayList<>(steps);
        steps.add(step);
        pcs.firePropertyChange("steps", old, getSteps());
    }

    @Override
    public List<FWizardStep> getSteps() {
        return Collections.unmodifiableList(steps);
    }

    @Override
    public int getCurrentIndex() {
        return currentIndex;
    }

    public int getHighestReached() {
        return highestReached;
    }

    public boolean isFirstStep() {
        return currentIndex == 0;
    }

    public boolean isLastStep() {
        return currentIndex == steps.size() - 1;
    }

    public FWizardStep getCurrentStep() {
        return steps.isEmpty() ? null : steps.get(currentIndex);
    }

    /** {@code null} wenn der aktuelle Schritt gültig ist, sonst die Fehlermeldung. */
    public String validateCurrent() {
        FWizardStep step = getCurrentStep();
        return step == null ? null : step.validate();
    }

    /**
     * Validiert den aktuellen Schritt; bei Erfolg einen Schritt vor.
     * Liefert {@code false} (kein Fortschritt) bei Validierungsfehler oder
     * wenn bereits der letzte Schritt aktiv ist.
     */
    public boolean next() {
        if (isLastStep()) {
            return false;
        }
        if (validateCurrent() != null) {
            return false;
        }
        int old = currentIndex;
        currentIndex++;
        highestReached = Math.max(highestReached, currentIndex);
        pcs.firePropertyChange("currentIndex", old, currentIndex);
        return true;
    }

    /** Ohne Validierung einen Schritt zurück. Kein Effekt beim ersten Schritt. */
    public boolean previous() {
        if (isFirstStep()) {
            return false;
        }
        int old = currentIndex;
        currentIndex--;
        pcs.firePropertyChange("currentIndex", old, currentIndex);
        return true;
    }

    /**
     * Direkter Sprung — rückwärts immer frei, vorwärts nur bis
     * {@link #getHighestReached()}. Keine Validierung beim Rückwärtssprung.
     */
    public boolean goTo(int index) {
        if (index < 0 || index >= steps.size() || index == currentIndex) {
            return false;
        }
        if (index > highestReached) {
            return false;
        }
        int old = currentIndex;
        currentIndex = index;
        pcs.firePropertyChange("currentIndex", old, currentIndex);
        return true;
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
