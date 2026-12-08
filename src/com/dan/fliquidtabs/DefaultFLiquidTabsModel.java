package com.dan.fliquidtabs;

import com.dan.ficons.FIcon;
import com.dan.ficons.FIconType;

import java.awt.Component;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FLiquidTabsModel}.
 *
 * <pre>{@code
 * DefaultFLiquidTabsModel m = new DefaultFLiquidTabsModel();
 * m.add("Übersicht", FIconType.GEO, overviewPanel);
 * m.add("Daten",     FIconType.DATABASE, dataPanel).setBadgeCount(12);
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFLiquidTabsModel implements FLiquidTabsModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FLiquidTab> tabs = new ArrayList<FLiquidTab>();

    public DefaultFLiquidTabsModel() { }

    public DefaultFLiquidTabsModel(FLiquidTab... items) {
        if (items != null) tabs.addAll(Arrays.asList(items));
    }

    // ============================================================== Aufbau

    public FLiquidTab add(String label, FIcon icon) {
        return add(label, icon, null);
    }

    public FLiquidTab add(String label, FIcon icon, Component content) {
        FLiquidTab t = new FLiquidTab(label, icon, content);
        add(t);
        return t;
    }

    public void add(FLiquidTab tab) {
        if (tab == null) return;
        tabs.add(tab);
        fireChanged();
    }

    public void insert(int index, FLiquidTab tab) {
        if (tab == null) return;
        int i = Math.max(0, Math.min(tabs.size(), index));
        tabs.add(i, tab);
        fireChanged();
    }

    public void remove(FLiquidTab tab) {
        if (tab != null && tabs.remove(tab)) fireChanged();
    }

    public void remove(int index) {
        if (index >= 0 && index < tabs.size()) {
            tabs.remove(index);
            fireChanged();
        }
    }

    public void clear() {
        tabs.clear();
        fireChanged();
    }

    /** Ersetzt alle Tabs in einem Rutsch (eine Benachrichtigung). */
    public void setTabs(List<FLiquidTab> list) {
        tabs.clear();
        if (list != null) tabs.addAll(list);
        fireChanged();
    }

    /**
     * Kleines Beispiel-Model &mdash; damit die Palette-Instanz im GUI-Builder
     * nicht leer aussieht.
     */
    public static DefaultFLiquidTabsModel sample() {
        DefaultFLiquidTabsModel m = new DefaultFLiquidTabsModel();
        m.add("Übersicht", FIconType.GEO);
        m.add("Daten", FIconType.DATABASE);
        m.add("Suche", FIconType.SEARCH);
        m.add("Einstellungen", FIconType.SETTINGS);
        return m;
    }

    // ============================================================== Vertrag

    @Override
    public int getTabCount() { return tabs.size(); }

    @Override
    public FLiquidTab getTab(int index) {
        return index >= 0 && index < tabs.size() ? tabs.get(index) : null;
    }

    @Override
    public List<FLiquidTab> getTabs() {
        return Collections.unmodifiableList(tabs);
    }

    @Override
    public int indexOf(FLiquidTab tab) { return tabs.indexOf(tab); }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.removePropertyChangeListener(l);
    }

    /**
     * Meldet eine strukturelle Änderung &mdash; nach direkten Änderungen an
     * bereits eingehängten {@link FLiquidTab}s manuell aufrufen.
     */
    public void fireChanged() {
        pcs.firePropertyChange(PROP_TABS, null, tabs);
    }
}
