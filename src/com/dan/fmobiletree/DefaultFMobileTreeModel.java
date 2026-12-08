package com.dan.fmobiletree;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Standard-Implementierung von {@link FMobileTreeModel}.
 */
public class DefaultFMobileTreeModel implements FMobileTreeModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private FMobileNode root;

    public DefaultFMobileTreeModel(FMobileNode root) {
        if (root == null) throw new IllegalArgumentException("root must not be null");
        this.root = root;
        // Alle Änderungen im Baum nach oben propagieren
        installListeners(root);
    }

    /** Bequemer Fabrik-Konstruktor mit einfachem Wurzel-Label. */
    public static DefaultFMobileTreeModel ofLabel(String rootLabel) {
        return new DefaultFMobileTreeModel(new FMobileNode(rootLabel));
    }

    private void installListeners(FMobileNode node) {
        node.addPropertyChangeListener(evt -> {
            pcs.firePropertyChange(evt.getPropertyName(), evt.getOldValue(), evt.getNewValue());
            // Bei Strukturänderungen auch Kinder abdecken
            if ("children".equals(evt.getPropertyName())) {
                for (FMobileNode child : node.getChildren()) installListeners(child);
            }
        });
        for (FMobileNode child : node.getChildren()) installListeners(child);
    }

    @Override public FMobileNode getRoot() { return root; }

    public void setRoot(FMobileNode newRoot) {
        if (newRoot == null) throw new IllegalArgumentException("root must not be null");
        this.root = newRoot;
        installListeners(newRoot);
        pcs.firePropertyChange("root", null, newRoot);
    }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }
    @Override public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
