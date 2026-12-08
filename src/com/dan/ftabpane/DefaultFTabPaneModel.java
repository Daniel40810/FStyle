package com.dan.ftabpane;

import java.awt.Component;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Icon;

/**
 * Standard-Implementierung von {@link FTabPaneModel}. Hält die Tab-Daten in
 * Listen und propagiert Änderungen über {@link PropertyChangeSupport} mit dem
 * Property-Namen {@code "tabs"}.
 *
 * @author com.dan
 */
public class DefaultFTabPaneModel implements FTabPaneModel {

    private static final class Entry {
        String title;
        Icon icon;
        String tooltip;
        Component comp;
        boolean closeable;
    }

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<Entry> entries = new ArrayList<Entry>();

    public DefaultFTabPaneModel() {
    }

    public void addTab(String title, Component comp) {
        addTab(title, null, null, comp, true);
    }

    public void addTab(String title, Icon icon, Component comp) {
        addTab(title, icon, null, comp, true);
    }

    public void addTab(String title, Icon icon, String tooltip, Component comp, boolean closeable) {
        Entry e = new Entry();
        e.title = title;
        e.icon = icon;
        e.tooltip = tooltip;
        e.comp = comp;
        e.closeable = closeable;
        entries.add(e);
        pcs.firePropertyChange("tabs", null, title);
    }

    public void removeTab(int index) {
        if (index >= 0 && index < entries.size()) {
            entries.remove(index);
            pcs.firePropertyChange("tabs", index, null);
        }
    }

    public void clear() {
        entries.clear();
        pcs.firePropertyChange("tabs", null, null);
    }

    @Override public int getTabCount() { return entries.size(); }
    @Override public String getTitleAt(int index) { return entries.get(index).title; }
    @Override public Icon getIconAt(int index) { return entries.get(index).icon; }
    @Override public String getTooltipAt(int index) { return entries.get(index).tooltip; }
    @Override public Component getComponentAt(int index) { return entries.get(index).comp; }
    @Override public boolean isCloseableAt(int index) { return entries.get(index).closeable; }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) { pcs.addPropertyChangeListener(l); }
    @Override public void removePropertyChangeListener(PropertyChangeListener l) { pcs.removePropertyChangeListener(l); }
}
