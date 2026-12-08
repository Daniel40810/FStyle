package com.dan.fbreadcrumb;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag für {@link FBreadcrumb}. Die Komponente rendert ausschließlich
 * aus diesem Model; jede Änderung wird über {@link PropertyChangeListener}
 * ("items") propagiert, damit die Komponente neu zeichnet.
 */
public interface FBreadcrumbModel {

    List<FBreadcrumbItem> getItems();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
