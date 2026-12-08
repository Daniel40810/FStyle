package com.dan.ftabpane;

import java.awt.Component;
import java.beans.PropertyChangeListener;
import javax.swing.Icon;

/**
 * Optionales Datenmodell für {@link FTabPane}. Trennt die Tab-Daten
 * (Titel, Icon, Tooltip, Inhalt, Schließbarkeit) von der Komponente.
 *
 * <p>Die Komponente rendert weiterhin über die native {@code JTabbedPane}-API;
 * ein gesetztes Model wird beim Binden in die {@code JTabbedPane} synchronisiert
 * und bei Änderungen (Property {@code "tabs"}) neu aufgebaut.</p>
 *
 * @author com.dan
 */
public interface FTabPaneModel {

    int getTabCount();

    String getTitleAt(int index);

    /** Optionales Icon (z. B. ein gemaltes {@code FIcon} aus {@code com.dan.ficons}); darf {@code null} sein. */
    Icon getIconAt(int index);

    /** Optionaler Tooltip; darf {@code null} sein. */
    String getTooltipAt(int index);

    /** Inhalts-Komponente des Tabs. */
    Component getComponentAt(int index);

    /** Ob der Tab ein Schließen-Kreuz erhält. */
    boolean isCloseableAt(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
