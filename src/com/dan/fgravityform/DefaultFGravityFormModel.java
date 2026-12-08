package com.dan.fgravityform;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Standard-Implementierung von {@link FGravityFormModel}.
 */
public class DefaultFGravityFormModel implements FGravityFormModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FGravityFormField> fields = new ArrayList<FGravityFormField>();
    private final Map<String, String> values = new LinkedHashMap<String, String>();

    public DefaultFGravityFormModel() { }

    public void addField(FGravityFormField field) {
        fields.add(field);
        values.put(field.getKey(), "");
        pcs.firePropertyChange("fields", null, field);
    }

    @Override public List<FGravityFormField> getFields() {
        return Collections.unmodifiableList(fields);
    }

    @Override public String getValue(String key) {
        String v = values.get(key);
        return v != null ? v : "";
    }

    @Override public void setValue(String key, String value) {
        String old = values.get(key);
        values.put(key, value == null ? "" : value);
        pcs.firePropertyChange("value." + key, old, value);
    }

    @Override public Map<String, String> getValues() {
        return Collections.unmodifiableMap(values);
    }

    @Override public boolean isComplete() {
        for (FGravityFormField f : fields) {
            String v = values.get(f.getKey());
            if (v == null || v.trim().isEmpty()) return false;
        }
        return !fields.isEmpty();
    }

    @Override public int getFieldCount() { return fields.size(); }

    @Override public int getCompletedCount() {
        int c = 0;
        for (FGravityFormField f : fields) {
            String v = values.get(f.getKey());
            if (v != null && !v.trim().isEmpty()) c++;
        }
        return c;
    }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
