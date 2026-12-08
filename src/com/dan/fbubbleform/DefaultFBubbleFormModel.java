package com.dan.fbubbleform;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Standard-Implementierung von {@link FBubbleFormModel}.
 */
public class DefaultFBubbleFormModel implements FBubbleFormModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FBubbleFormField> fields = new ArrayList<FBubbleFormField>();
    private final Map<String, String> values = new LinkedHashMap<String, String>();

    public DefaultFBubbleFormModel() { }

    public void addField(FBubbleFormField field) {
        fields.add(field);
        values.put(field.getKey(), "");
        pcs.firePropertyChange("fields", null, field);
    }

    @Override
    public List<FBubbleFormField> getFields() {
        return Collections.unmodifiableList(fields);
    }

    @Override
    public String getValue(String key) {
        String v = values.get(key);
        return v != null ? v : "";
    }

    @Override
    public void setValue(String key, String value) {
        String old = values.get(key);
        values.put(key, value == null ? "" : value);
        pcs.firePropertyChange("value." + key, old, value);
    }

    @Override
    public Map<String, String> getValues() {
        return Collections.unmodifiableMap(values);
    }

    @Override
    public boolean isComplete() {
        for (FBubbleFormField f : fields) {
            String v = values.get(f.getKey());
            if (v == null || v.trim().isEmpty()) return false;
        }
        return !fields.isEmpty();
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
