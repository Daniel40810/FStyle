package com.dan.forbitmenu;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag des {@link FOrbitMenu}.
 *
 * <p>Die Komponente rendert ausschließlich aus dem Model. Änderungen werden über
 * {@link PropertyChangeListener} propagiert; die Komponente hört auf das
 * Property {@link #PROP_ITEMS} und baut ihre Satelliten neu auf.</p>
 *
 * @author com.dan
 */
public interface FOrbitMenuModel {

    /** Property-Name, der bei jeder strukturellen Änderung gefeuert wird. */
    String PROP_ITEMS = "items";

    /** Wurzel-Items (die erste Orbit-Ebene). Nie {@code null}. */
    List<FOrbitItem> getRootItems();

    /** Kinder von {@code parent}; bei {@code null} die Wurzel-Items. */
    List<FOrbitItem> getChildren(FOrbitItem parent);

    /** Das Symbol des Kerns, wenn keine Ebene aufgeklappt ist. */
    FOrbitItem getRootItem();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
