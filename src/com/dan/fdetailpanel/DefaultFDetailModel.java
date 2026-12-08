package com.dan.fdetailpanel;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Standard-Implementierung von {@link FDetailModel}.
 */
public class DefaultFDetailModel implements FDetailModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FDetailField> fields = new ArrayList<FDetailField>();
    private String title = "";
    private String subtitle;
    private Color accentColor;

    public DefaultFDetailModel() {
    }

    public DefaultFDetailModel(String title) {
        this.title = title;
    }

    @Override public String getTitle() { return title; }
    public void setTitle(String title) {
        String old = this.title;
        this.title = (title == null) ? "" : title;
        pcs.firePropertyChange("title", old, this.title);
    }

    @Override public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) {
        String old = this.subtitle;
        this.subtitle = subtitle;
        pcs.firePropertyChange("subtitle", old, subtitle);
    }

    @Override public Color getAccentColor() { return accentColor; }
    public void setAccentColor(Color accentColor) {
        Color old = this.accentColor;
        this.accentColor = accentColor;
        pcs.firePropertyChange("accentColor", old, accentColor);
    }

    /** Fügt ein Feld ans Ende an und verdrahtet es mit diesem Modell. */
    public void addField(DefaultFDetailField field) {
        field.owner = this;
        fields.add(field);
        pcs.firePropertyChange("fields", null, field);
    }

    public void removeField(String name) {
        FDetailField f = getField(name);
        if (f != null) {
            if (f instanceof DefaultFDetailField) {
                ((DefaultFDetailField) f).owner = null;
            }
            fields.remove(f);
            pcs.firePropertyChange("fields", f, null);
        }
    }

    @Override
    public List<FDetailField> getFields() {
        return Collections.unmodifiableList(fields);
    }

    @Override
    public FDetailField getField(String name) {
        for (int i = 0; i < fields.size(); i++) {
            if (fields.get(i).getName().equals(name)) {
                return fields.get(i);
            }
        }
        return null;
    }

    @Override
    public boolean isDirty() {
        for (int i = 0; i < fields.size(); i++) {
            if (fields.get(i).isDirty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void commit() {
        for (int i = 0; i < fields.size(); i++) {
            fields.get(i).commit();
        }
        pcs.firePropertyChange("commit", false, true);
    }

    @Override
    public void revert() {
        for (int i = 0; i < fields.size(); i++) {
            fields.get(i).revert();
        }
        pcs.firePropertyChange("revert", false, true);
    }

    /** Intern: von DefaultFDetailField bei Wertänderung gerufen. */
    void fireFieldChanged(FDetailField field, Object oldValue, Object newValue) {
        pcs.firePropertyChange("field", null, field);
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
