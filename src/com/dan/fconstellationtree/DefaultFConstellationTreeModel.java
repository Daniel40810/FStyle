package com.dan.fconstellationtree;

import com.dan.ficons.FIconType;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FConstellationTreeModel}.
 *
 * <pre>{@code
 * FStarNode root = new FStarNode("System", FIconType.DATABASE);
 * FStarNode geo  = root.child("Geometrie", FIconType.GEO);
 * geo.child("Punkte", FIconType.LOCATION);
 *
 * DefaultFConstellationTreeModel m = new DefaultFConstellationTreeModel(root);
 * m.link(geo, root.getChildren().get(1), 0.7);
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFConstellationTreeModel implements FConstellationTreeModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FStarLink> links = new ArrayList<FStarLink>();

    private FStarNode root;

    public DefaultFConstellationTreeModel() { }

    public DefaultFConstellationTreeModel(FStarNode root) {
        this.root = root;
    }

    // ============================================================== Vertrag

    @Override
    public FStarNode getRoot() { return root; }

    @Override
    public List<FStarLink> getLinks() { return Collections.unmodifiableList(links); }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.removePropertyChangeListener(l);
    }

    // ============================================================== Aufbau

    public void setRoot(FStarNode root) {
        this.root = root;
        links.clear();
        fireTreeChanged();
    }

    /** Legt eine Querverbindung an und liefert sie zurück. */
    public FStarLink link(FStarNode a, FStarNode b, double strength) {
        FStarLink l = new FStarLink(a, b);
        l.setStrength(strength);
        addLink(l);
        return l;
    }

    public void addLink(FStarLink l) {
        if (l == null || !l.isValid()) return;
        links.add(l);
        pcs.firePropertyChange(PROP_LINKS, null, links);
    }

    public void removeLink(FStarLink l) {
        if (l != null && links.remove(l)) {
            pcs.firePropertyChange(PROP_LINKS, null, links);
        }
    }

    public void clearLinks() {
        links.clear();
        pcs.firePropertyChange(PROP_LINKS, null, links);
    }

    /**
     * Meldet eine strukturelle Änderung &mdash; nach direkten Änderungen an
     * bereits eingehängten {@link FStarNode}s manuell aufrufen.
     */
    public void fireTreeChanged() {
        pcs.firePropertyChange(PROP_TREE, null, root);
    }

    // ============================================================== Beispiel

    /**
     * Beispielkarte für den GUI-Builder: drei Ebenen mit ein paar
     * Querverbindungen, Wurzel bereits aufgeklappt.
     */
    public static DefaultFConstellationTreeModel sample() {
        FStarNode root = new FStarNode("root", "System", FIconType.DATABASE);
        root.setMagnitude(1.0);
        root.setExpanded(true);

        FStarNode geo = root.child("Geometrie", FIconType.GEO);
        geo.setMagnitude(0.8);
        geo.setExpanded(true);
        FStarNode punkte = geo.child("Punkte", FIconType.LOCATION);
        FStarNode netze  = geo.child("Netze", FIconType.PARK);
        geo.child("Raster", FIconType.MAXIMIZE);

        FStarNode daten = root.child("Daten", FIconType.DATABASE);
        daten.setMagnitude(0.8);
        daten.setExpanded(true);
        FStarNode importN = daten.child("Import", FIconType.UPLOAD);
        daten.child("Export", FIconType.DOWNLOAD);
        daten.child("Abgleich", FIconType.REFRESH);

        FStarNode ui = root.child("Oberfläche", FIconType.SETTINGS);
        ui.setMagnitude(0.7);
        ui.child("Themen", FIconType.EDIT);
        ui.child("Palette", FIconType.ADD);

        FStarNode netz = root.child("Netzwerk", FIconType.HARBOR);
        netz.setMagnitude(0.6);
        netz.child("Knoten", FIconType.LOCATION);
        netz.child("Kanten", FIconType.BUS_STOP);

        DefaultFConstellationTreeModel m = new DefaultFConstellationTreeModel(root);
        m.link(punkte, importN, 0.7);
        m.link(netze, netz, 0.5);
        m.link(geo, daten, 0.35);
        return m;
    }
}
