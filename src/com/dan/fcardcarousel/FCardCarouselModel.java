package com.dan.fcardcarousel;

import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.Map;

/**
 * Model-Interface für das FCardCarousel.
 */
public interface FCardCarouselModel {

    List<FCarouselCard> getCards();

    String getValue(String key);

    void setValue(String key, String value);

    Map<String, String> getValues();

    boolean isComplete();

    int getCardCount();

    int getCompletedCount();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
