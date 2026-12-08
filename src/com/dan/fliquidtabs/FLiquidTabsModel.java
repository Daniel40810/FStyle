package com.dan.fliquidtabs;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag der {@link FLiquidTabBar} und des {@link FLiquidTabs}-Containers.
 *
 * <p>Die Komponenten rendern ausschließlich aus dem Model und hören auf
 * {@link #PROP_TABS}, um ihr Tab-Layout neu zu berechnen. Die <b>Auswahl</b>
 * liegt bewusst nicht im Model, sondern in der Komponente &mdash; ein Model
 * lässt sich damit gefahrlos von mehreren Leisten teilen.</p>
 *
 * @author com.dan
 */
public interface FLiquidTabsModel {

    /** Property-Name, der bei jeder strukturellen Änderung gefeuert wird. */
    String PROP_TABS = "tabs";

    int getTabCount();

    FLiquidTab getTab(int index);

    /** Unveränderliche Sicht auf alle Tabs. Nie {@code null}. */
    List<FLiquidTab> getTabs();

    /** Index von {@code tab} oder {@code -1}. */
    int indexOf(FLiquidTab tab);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
