package com.dan.fconstellationtree;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag des {@link FConstellationTree}.
 *
 * <p>Die Komponente rendert ausschließlich aus dem Model und hört auf
 * {@link #PROP_TREE}, um Layout und Physik neu aufzubauen. Der Auf-/Zuklapp-
 * Zustand liegt am {@link FStarNode} selbst, damit er beim Modellwechsel
 * erhalten bleibt.</p>
 *
 * @author com.dan
 */
public interface FConstellationTreeModel {

    /** Property-Name für strukturelle Änderungen (Knoten hinzu/entfernt). */
    String PROP_TREE = "tree";

    /** Property-Name für Änderungen an den Querverbindungen. */
    String PROP_LINKS = "links";

    /** Wurzelstern; darf {@code null} sein (leere Karte). */
    FStarNode getRoot();

    /** Querverbindungen abseits der Hierarchie. Nie {@code null}. */
    List<FStarLink> getLinks();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
