package com.dan.fbubbleform;

import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.Map;

/**
 * Model-Interface für FBubbleForm.
 */
public interface FBubbleFormModel {

    List<FBubbleFormField> getFields();

    String getValue(String key);

    void setValue(String key, String value);

    Map<String, String> getValues();

    boolean isComplete();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
