package com.dan.fcardcarousel;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Standard-Implementierung von {@link FCardCarouselModel}.
 */
public class DefaultFCardCarouselModel implements FCardCarouselModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FCarouselCard> cards = new ArrayList<FCarouselCard>();
    private final Map<String, String> values = new LinkedHashMap<String, String>();

    public DefaultFCardCarouselModel() { }

    public void addCard(FCarouselCard card) {
        cards.add(card);
        values.put(card.getKey(), "");
        pcs.firePropertyChange("cards", null, card);
    }

    @Override
    public List<FCarouselCard> getCards() {
        return Collections.unmodifiableList(cards);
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
        for (FCarouselCard c : cards) {
            String v = values.get(c.getKey());
            if (v == null || v.trim().isEmpty()) return false;
        }
        return !cards.isEmpty();
    }

    @Override
    public int getCardCount() {
        return cards.size();
    }

    @Override
    public int getCompletedCount() {
        int count = 0;
        for (FCarouselCard c : cards) {
            String v = values.get(c.getKey());
            if (v != null && !v.trim().isEmpty()) count++;
        }
        return count;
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
