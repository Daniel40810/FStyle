package com.dan.fcascadetube;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag der {@link FCascadeTube}.
 *
 * <p>Das Model liefert einen Wurzelknoten; die Kinder der Wurzel bilden das
 * erste Röhrchen. Den <em>Pfad</em> durch den Baum hält nicht das Model, sondern
 * die Komponente &mdash; so kann dasselbe Model gefahrlos an mehreren Stellen
 * hängen.</p>
 *
 * <p>Änderungen werden über {@link PropertyChangeListener} gemeldet; verwendeter
 * Property-Name: {@code "root"}.</p>
 *
 * @author com.dan
 */
public interface FCascadeTubeModel {

    /** Wurzelknoten; darf {@code null} sein (leeres Model). */
    FCascadeNode getRoot();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
