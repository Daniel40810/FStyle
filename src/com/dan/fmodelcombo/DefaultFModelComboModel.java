package com.dan.fmodelcombo;

import javax.swing.AbstractListModel;
import java.util.ArrayList;
import java.util.List;

/**
 * DefaultFModelComboModel &mdash; Standard-Implementierung von {@link FModelComboModel}: eine
 * einfache, ver&auml;nderliche Liste von {@link FModelEntry}s.
 *
 * @author com.dan
 */
public class DefaultFModelComboModel extends AbstractListModel<FModelEntry> implements FModelComboModel {

    private final List<FModelEntry> entries = new ArrayList<FModelEntry>();
    private FModelEntry selected;

    public DefaultFModelComboModel() {
    }

    public DefaultFModelComboModel(FModelEntry[] initial) {
        if (initial != null) {
            for (FModelEntry e : initial) {
                entries.add(e);
            }
            if (!entries.isEmpty()) {
                selected = entries.get(0);
            }
        }
    }

    @Override
    public void addEntry(FModelEntry entry) {
        if (entry == null) {
            return;
        }
        entries.add(entry);
        int idx = entries.size() - 1;
        fireIntervalAdded(this, idx, idx);
        if (selected == null) {
            setSelectedItem(entry);
        }
    }

    @Override
    public void removeEntry(FModelEntry entry) {
        int idx = entries.indexOf(entry);
        if (idx < 0) {
            return;
        }
        entries.remove(idx);
        fireIntervalRemoved(this, idx, idx);
        if (selected == entry) {
            setSelectedItem(entries.isEmpty() ? null : entries.get(0));
        }
    }

    @Override
    public int size() {
        return entries.size();
    }

    @Override
    public FModelEntry entryAt(int i) {
        return entries.get(i);
    }

    // -------------------------------------------------------------- ComboBoxModel

    @Override
    public void setSelectedItem(Object anItem) {
        FModelEntry e = (FModelEntry) anItem;
        if (selected == e) {
            return;
        }
        selected = e;
        fireContentsChanged(this, -1, -1);
    }

    @Override
    public Object getSelectedItem() {
        return selected;
    }

    // ------------------------------------------------------------------ ListModel

    @Override
    public int getSize() {
        return entries.size();
    }

    @Override
    public FModelEntry getElementAt(int index) {
        return entries.get(index);
    }

    /** Loest ein "geaendert"-Event fuer einen einzelnen Eintrag aus (z. B. nach Thumbnail-Update). */
    public void fireEntryChanged(FModelEntry entry) {
        int idx = entries.indexOf(entry);
        if (idx >= 0) {
            fireContentsChanged(this, idx, idx);
        }
    }
}
