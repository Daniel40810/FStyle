package com.dan.fhelixinput;

import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.Map;

public interface FHelixInputModel {

    List<FHelixFormField> getFields();

    String getValue(String key);

    void setValue(String key, String value);

    Map<String, String> getValues();

    boolean isComplete();

    int getFieldCount();

    int getCompletedCount();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
