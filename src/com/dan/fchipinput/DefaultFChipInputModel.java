package com.dan.fchipinput;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * Mutable Standard-Implementierung von {@link FChipInputModel}.
 * <p>
 * Standard-Validator verwirft leere/nur-Whitespace-Einträge. Duplikate werden
 * standardmäßig abgewiesen ({@link #setAllowDuplicates(boolean)}).
 */
public class DefaultFChipInputModel implements FChipInputModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<String> chips = new ArrayList<>();
    private boolean allowDuplicates = false;
    private Predicate<String> validator = s -> s != null && !s.trim().isEmpty();

    public DefaultFChipInputModel() {
    }

    public DefaultFChipInputModel(List<String> initial) {
        for (String s : initial) {
            addChip(s);
        }
    }

    @Override
    public List<String> getChips() {
        return Collections.unmodifiableList(chips);
    }

    public boolean isAllowDuplicates() {
        return allowDuplicates;
    }

    public void setAllowDuplicates(boolean allowDuplicates) {
        this.allowDuplicates = allowDuplicates;
    }

    public void setValidator(Predicate<String> validator) {
        this.validator = validator != null ? validator : s -> true;
    }

    /**
     * Fügt einen Chip hinzu (getrimmt). Liefert {@code false} ohne Änderung, wenn
     * der Validator ablehnt oder der Wert (ohne {@code allowDuplicates}) schon existiert.
     */
    public boolean addChip(String raw) {
        if (raw == null) {
            return false;
        }
        String value = raw.trim();
        if (!validator.test(value)) {
            return false;
        }
        if (!allowDuplicates && chips.contains(value)) {
            return false;
        }
        List<String> old = new ArrayList<>(chips);
        chips.add(value);
        pcs.firePropertyChange("chips", old, getChips());
        return true;
    }

    public boolean removeChip(String value) {
        int idx = chips.indexOf(value);
        if (idx < 0) {
            return false;
        }
        return removeChipAt(idx);
    }

    public boolean removeChipAt(int index) {
        if (index < 0 || index >= chips.size()) {
            return false;
        }
        List<String> old = new ArrayList<>(chips);
        chips.remove(index);
        pcs.firePropertyChange("chips", old, getChips());
        return true;
    }

    public void setChips(List<String> newChips) {
        List<String> old = new ArrayList<>(chips);
        chips.clear();
        for (String s : newChips) {
            if (s == null) {
                continue;
            }
            String v = s.trim();
            if (validator.test(v) && (allowDuplicates || !chips.contains(v))) {
                chips.add(v);
            }
        }
        pcs.firePropertyChange("chips", old, getChips());
    }

    public void clear() {
        if (chips.isEmpty()) {
            return;
        }
        List<String> old = new ArrayList<>(chips);
        chips.clear();
        pcs.firePropertyChange("chips", old, getChips());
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
