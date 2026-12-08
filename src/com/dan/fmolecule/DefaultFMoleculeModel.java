package com.dan.fmolecule;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Standard-Implementierung von {@link FMoleculeModel}.
 *
 * <p>Alle mutierenden Methoden feuern ein PropertyChangeEvent, damit das
 * {@link FMoleculeMenu} sich ohne Zutun des Aufrufers neu zeichnet.</p>
 *
 * @author com.dan
 */
public class DefaultFMoleculeModel implements FMoleculeModel {

    private final List<FMoleculeAtom> roots = new ArrayList<FMoleculeAtom>();
    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    public DefaultFMoleculeModel() {
    }

    public DefaultFMoleculeModel(FMoleculeAtom... atoms) {
        if (atoms != null) {
            roots.addAll(Arrays.asList(atoms));
        }
    }

    @Override
    public List<FMoleculeAtom> getRootAtoms() {
        return Collections.unmodifiableList(roots);
    }

    @Override
    public FMoleculeAtom findById(String id) {
        for (int i = 0; i < roots.size(); i++) {
            FMoleculeAtom hit = roots.get(i).findById(id);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    /** Fuegt Wurzel-Atome hinzu und feuert {@link #PROP_ATOMS}. */
    public void add(FMoleculeAtom... atoms) {
        if (atoms == null || atoms.length == 0) {
            return;
        }
        roots.addAll(Arrays.asList(atoms));
        pcs.firePropertyChange(PROP_ATOMS, null, atoms);
    }

    /** Entfernt ein Wurzel-Atom nach Id. */
    public boolean remove(String id) {
        for (int i = 0; i < roots.size(); i++) {
            if (roots.get(i).getId().equals(id)) {
                roots.remove(i);
                pcs.firePropertyChange(PROP_ATOMS, id, null);
                return true;
            }
        }
        return false;
    }

    public void clear() {
        if (roots.isEmpty()) {
            return;
        }
        roots.clear();
        pcs.firePropertyChange(PROP_ATOMS, null, null);
    }

    /**
     * Setzt den Badge-Zaehler eines Atoms im gesamten Baum.
     *
     * @return {@code true}, wenn ein Atom mit dieser Id existiert
     */
    public boolean setBadgeCount(String id, int count) {
        FMoleculeAtom a = findById(id);
        if (a == null) {
            return false;
        }
        int old = a.getBadgeCount();
        a.setBadgeCount(count);
        pcs.firePropertyChange(PROP_BADGE, old, a.getBadgeCount());
        return true;
    }

    /** Aktiviert/deaktiviert ein Atom im gesamten Baum. */
    public boolean setEnabled(String id, boolean enabled) {
        FMoleculeAtom a = findById(id);
        if (a == null) {
            return false;
        }
        boolean old = a.isEnabled();
        a.setEnabled(enabled);
        pcs.firePropertyChange(PROP_ENABLED, old, enabled);
        return true;
    }

    /** Meldet eine von aussen vorgenommene Aenderung nach (z. B. Label-Umbenennung). */
    public void notifyStructureChanged() {
        pcs.firePropertyChange(PROP_ATOMS, null, roots);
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
