package com.dan.fsealanemap;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Mutable Standard-Implementierung von {@link FSeaLaneMapModel}.
 *
 * <p>Trennt die beiden Ereignisarten sauber: {@link #fireDataChanged()} f&uuml;r
 * Positionsmeldungen (billig, h&auml;ufig), {@link #fireTopologyChanged()} f&uuml;r
 * H&auml;fen und Routen (teuer, selten). Die Komponente wirft nur beim zweiten
 * ihre Meshes und Linien weg.</p>
 *
 * @author com.dan
 */
public class DefaultFSeaLaneMapModel implements FSeaLaneMapModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FPort> ports = new ArrayList<FPort>();
    private final List<FLane> lanes = new ArrayList<FLane>();
    private final List<FVessel> vessels = new ArrayList<FVessel>();

    private String cargoUnit;
    private boolean maxValid;
    private double maxCargo;

    public DefaultFSeaLaneMapModel() { }

    // ------------------------------------------------------------ H&auml;fen

    @Override
    public int getPortCount() { return ports.size(); }

    @Override
    public FPort getPort(int index) { return ports.get(index); }

    public List<FPort> getPorts() { return Collections.unmodifiableList(ports); }

    public DefaultFSeaLaneMapModel addPort(FPort p) {
        if (p != null) {
            ports.add(p);
            fireTopologyChanged();
        }
        return this;
    }

    /** Kurzweg; die Lage verteilt sp&auml;ter {@link #layoutPorts(float)}. */
    public DefaultFSeaLaneMapModel addPort(String name) {
        return addPort(new FPort(name));
    }

    public DefaultFSeaLaneMapModel addPort(String name, float x, float z) {
        return addPort(new FPort(name, x, z));
    }

    /** Index eines Hafens nach Namen, oder -1. */
    public int indexOfPort(String name) {
        for (int i = 0; i < ports.size(); i++) {
            if (ports.get(i).getName() != null && ports.get(i).getName().equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Verteilt alle H&auml;fen ohne eigene Lage gleichm&auml;&szlig;ig auf einem Kreis.
     *
     * <p>Der Kreis ist die einzige Anordnung, bei der jede Route dieselbe
     * Chance hat, sichtbar zu sein: Kein Hafen liegt in der Mitte und verdeckt
     * die anderen, und keine Verbindung ist systematisch l&auml;nger als eine
     * andere. Wer echte Geografie hat, setzt die Lagen selbst.</p>
     */
    public DefaultFSeaLaneMapModel layoutPorts(float radius) {
        int n = ports.size();
        if (n == 0) {
            return this;
        }
        int unplaced = 0;
        for (int i = 0; i < n; i++) {
            if (!ports.get(i).isPlaced()) {
                unplaced++;
            }
        }
        if (unplaced == 0) {
            return this;
        }
        int k = 0;
        for (int i = 0; i < n; i++) {
            FPort p = ports.get(i);
            if (p.isPlaced()) {
                continue;
            }
            // -PI/2 als Startwinkel: der erste Hafen liegt oben, wo man ihn sucht.
            double a = -Math.PI * 0.5 + 2 * Math.PI * k / unplaced;
            p.setPosition((float) (Math.cos(a) * radius), (float) (Math.sin(a) * radius));
            k++;
        }
        fireTopologyChanged();
        return this;
    }

    // ------------------------------------------------------------ Routen

    @Override
    public int getLaneCount() { return lanes.size(); }

    @Override
    public FLane getLane(int index) { return lanes.get(index); }

    public List<FLane> getLanes() { return Collections.unmodifiableList(lanes); }

    public DefaultFSeaLaneMapModel addLane(FLane l) {
        if (l != null) {
            lanes.add(l);
            fireTopologyChanged();
        }
        return this;
    }

    /** Kurzweg &uuml;ber Hafennamen; unbekannte Namen werden ignoriert. */
    public DefaultFSeaLaneMapModel addLane(String name, String from, String to, float bow) {
        int a = indexOfPort(from);
        int b = indexOfPort(to);
        if (a >= 0 && b >= 0) {
            addLane(new FLane(name, a, b, bow));
        }
        return this;
    }

    /** Index einer Route nach Namen, oder -1. */
    public int indexOfLane(String name) {
        for (int i = 0; i < lanes.size(); i++) {
            if (lanes.get(i).getName() != null && lanes.get(i).getName().equals(name)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------ Schiffe

    @Override
    public int getVesselCount() { return vessels.size(); }

    @Override
    public FVessel getVessel(int index) { return vessels.get(index); }

    public List<FVessel> getVessels() { return Collections.unmodifiableList(vessels); }

    public DefaultFSeaLaneMapModel addVessel(FVessel v) {
        if (v != null) {
            vessels.add(v);
            fireDataChanged();
        }
        return this;
    }

    public DefaultFSeaLaneMapModel addVessel(String label, String laneName,
                                              float progress, float speed, double cargo,
                                              FVesselStatus status) {
        int l = indexOfLane(laneName);
        if (l < 0) {
            return this;
        }
        FVessel v = new FVessel(label, null, l, progress, speed, cargo, status);
        return addVessel(v);
    }

    public DefaultFSeaLaneMapModel addAllVessels(Collection<FVessel> list) {
        if (list != null && !list.isEmpty()) {
            vessels.addAll(list);
            fireDataChanged();
        }
        return this;
    }

    public void removeVessel(int index) {
        vessels.remove(index);
        fireDataChanged();
    }

    public void clearVessels() {
        if (!vessels.isEmpty()) {
            vessels.clear();
            fireDataChanged();
        }
    }

    // ------------------------------------------------------------ Ableitungen

    @Override
    public double getMaxCargo() {
        ensureMax();
        return maxCargo;
    }

    @Override
    public String getCargoUnit() { return cargoUnit; }

    public void setCargoUnit(String unit) {
        this.cargoUnit = unit;
        fireDataChanged();
    }

    public Set<String> getCategories() {
        Set<String> out = new LinkedHashSet<String>();
        for (int i = 0; i < vessels.size(); i++) {
            String c = vessels.get(i).getCategory();
            if (c != null && !c.isEmpty()) {
                out.add(c);
            }
        }
        return out;
    }

    /** Summe der Ladung aller fahrenden Schiffe. */
    public double cargoUnderway() {
        double s = 0;
        for (int i = 0; i < vessels.size(); i++) {
            FVessel v = vessels.get(i);
            if (v.getStatus().isMoving()) {
                s += v.getCargo();
            }
        }
        return s;
    }

    public int countWithStatus(FVesselStatus status) {
        int n = 0;
        for (int i = 0; i < vessels.size(); i++) {
            if (vessels.get(i).getStatus() == status) {
                n++;
            }
        }
        return n;
    }

    /** Schlechtester Zustand der Flotte. */
    public FVesselStatus worstStatus() {
        FVesselStatus worst = FVesselStatus.UNDERWAY;
        for (int i = 0; i < vessels.size(); i++) {
            FVesselStatus s = vessels.get(i).getStatus();
            if (s.getSeverity() > worst.getSeverity()) {
                worst = s;
            }
        }
        return worst;
    }

    // ------------------------------------------------------------ Ereignisse

    /** Positionen oder Zust&auml;nde haben sich ge&auml;ndert (billig). */
    public void fireDataChanged() {
        maxValid = false;
        pcs.firePropertyChange(PROP_DATA, null, vessels.size());
    }

    /** H&auml;fen oder Routen haben sich ge&auml;ndert (teuer &mdash; Meshes und Linien neu). */
    public void fireTopologyChanged() {
        maxValid = false;
        pcs.firePropertyChange(PROP_TOPOLOGY, null, ports.size() + lanes.size());
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    private void ensureMax() {
        if (maxValid) {
            return;
        }
        double m = 0;
        for (int i = 0; i < vessels.size(); i++) {
            double c = vessels.get(i).getCargo();
            if (c > m) {
                m = c;
            }
        }
        maxCargo = (m < 1e-9) ? 1d : m;
        maxValid = true;
    }
}
