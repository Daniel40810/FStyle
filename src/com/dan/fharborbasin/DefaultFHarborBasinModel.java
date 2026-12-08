package com.dan.fharborbasin;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mutable Standard-Implementierung von {@link FHarborBasinModel} inklusive einer schlanken
 * Verkehrs-Zustandsmaschine: Schiffe warten auf der Reede, laufen ein, schlagen um, laufen aus.
 *
 * <p>Die Zustandsmaschine läuft nur, wenn {@link #tick(float)} gerufen wird — das übernimmt
 * {@link FHarborBasin}, wenn {@code animated} und {@code simulationEnabled} gesetzt sind.
 * Wer die Daten aus einer echten Quelle speist, ruft {@code tick} einfach nie und setzt
 * Zustände direkt über {@link FShip#setState(FShipState)}.</p>
 *
 * <p>Ereignisse werden über {@link PropertyChangeSupport} gemeldet:
 * {@code "data"} (Struktur geändert), {@code "shipArrived"} (newValue = {@link FShip}),
 * {@code "shipDeparted"} (newValue = {@link FShip}).</p>
 */
public class DefaultFHarborBasinModel implements FHarborBasinModel {

    /** Property-Name: Struktur oder Kennzahlen haben sich geändert. */
    public static final String PROP_DATA = "data";
    /** Property-Name: Schiff hat den Liegeplatz erreicht. */
    public static final String PROP_SHIP_ARRIVED = "shipArrived";
    /** Property-Name: Schiff hat das Becken verlassen. */
    public static final String PROP_SHIP_DEPARTED = "shipDeparted";

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FShip> ships = new ArrayList<FShip>();
    private final List<FBerth> berths = new ArrayList<FBerth>();

    /** Sekunden für eine komplette Ein- bzw. Ausfahrt. */
    private float approachSeconds = 9f;
    /** Sekunden Liegezeit ohne Umschlag (vor und nach dem Umschlag je zur Hälfte). */
    private float mooringSeconds = 2.5f;
    /** Sekunden Umschlagdauer bei voller Auslastung. */
    private float handlingSeconds = 14f;
    /** Mittlere Wartezeit auf der Reede. */
    private float queueSeconds = 6f;

    private final Random random = new Random(20260809L);
    private final List<Float> phaseTimer = new ArrayList<Float>();

    public DefaultFHarborBasinModel() {
    }

    // ------------------------------------------------------------------ Daten

    public void addBerth(FBerth berth) {
        if (berth != null) {
            berths.add(berth);
            pcs.firePropertyChange(PROP_DATA, null, berth);
        }
    }

    public void addShip(FShip ship) {
        if (ship != null) {
            ships.add(ship);
            phaseTimer.add(Float.valueOf(random.nextFloat() * queueSeconds));
            pcs.firePropertyChange(PROP_DATA, null, ship);
        }
    }

    public void removeShip(FShip ship) {
        int idx = ships.indexOf(ship);
        if (idx >= 0) {
            ships.remove(idx);
            phaseTimer.remove(idx);
            pcs.firePropertyChange(PROP_DATA, ship, null);
        }
    }

    public void clear() {
        ships.clear();
        berths.clear();
        phaseTimer.clear();
        pcs.firePropertyChange(PROP_DATA, null, null);
    }

    /** Meldet der Komponente, dass sich Kennzahlen geändert haben (Neuzeichnen erzwingen). */
    public void fireDataChanged() {
        pcs.firePropertyChange(PROP_DATA, null, this);
    }

    @Override
    public int getShipCount() {
        return ships.size();
    }

    @Override
    public FShip getShip(int index) {
        return ships.get(index);
    }

    @Override
    public int getBerthCount() {
        return berths.size();
    }

    @Override
    public FBerth getBerth(int index) {
        return berths.get(index);
    }

    @Override
    public FBerth getBerthById(String berthId) {
        if (berthId == null) {
            return null;
        }
        for (int i = 0; i < berths.size(); i++) {
            if (berthId.equals(berths.get(i).getId())) {
                return berths.get(i);
            }
        }
        return null;
    }

    // ------------------------------------------------------- Zustandsmaschine

    @Override
    public void tick(float dt) {
        if (dt <= 0f || ships.isEmpty()) {
            return;
        }
        for (int i = 0; i < ships.size(); i++) {
            FShip ship = ships.get(i);
            float t = phaseTimer.get(i).floatValue() - dt;

            switch (ship.getState()) {
                case QUEUED:
                    if (t <= 0f) {
                        FBerth free = findFreeBerth();
                        if (free != null) {
                            ship.setBerthId(free.getId());
                            ship.setState(FShipState.APPROACHING);
                            ship.setVoyageProgress(0f);
                            t = 0f;
                        } else {
                            t = 1.5f; // gleich nochmal probieren
                        }
                    }
                    break;

                case APPROACHING: {
                    float p = ship.getVoyageProgress() + dt / Math.max(0.5f, approachSeconds);
                    if (p >= 1f) {
                        ship.setVoyageProgress(1f);
                        ship.setState(FShipState.BERTHED);
                        t = mooringSeconds * 0.5f;
                        pcs.firePropertyChange(PROP_SHIP_ARRIVED, null, ship);
                    } else {
                        ship.setVoyageProgress(p);
                    }
                    break;
                }

                case BERTHED:
                    if (t <= 0f) {
                        FBerth b = getBerthById(ship.getBerthId());
                        boolean canHandle = b != null && b.getCraneCount() > 0;
                        if (canHandle) {
                            ship.setState(FShipState.LOADING);
                            t = handlingSeconds * (0.55f + (float) ship.getUtilization() * 0.75f);
                        } else {
                            ship.setState(FShipState.DEPARTING);
                            t = 0f;
                        }
                    }
                    break;

                case LOADING:
                    if (t <= 0f) {
                        // Umschlag beendet: Ladung ist von Bord, das Schiff liegt höher im Wasser.
                        ship.setUtilization(0.15 + random.nextDouble() * 0.2);
                        ship.setState(FShipState.DEPARTING);
                        t = 0f;
                    }
                    break;

                case DEPARTING: {
                    float p = ship.getVoyageProgress() - dt / Math.max(0.5f, approachSeconds);
                    if (p <= 0f) {
                        ship.setVoyageProgress(0f);
                        ship.setState(FShipState.QUEUED);
                        ship.setBerthId(null);
                        // Neue Fracht für die nächste Reise.
                        ship.setVolume(0.18 + random.nextDouble() * 0.82);
                        ship.setUtilization(0.35 + random.nextDouble() * 0.65);
                        ship.setThroughput(40 + random.nextDouble() * 260);
                        t = queueSeconds * (0.4f + random.nextFloat());
                        pcs.firePropertyChange(PROP_SHIP_DEPARTED, null, ship);
                    } else {
                        ship.setVoyageProgress(p);
                    }
                    break;
                }

                default:
                    break;
            }
            phaseTimer.set(i, Float.valueOf(t));
        }
    }

    private FBerth findFreeBerth() {
        for (int i = 0; i < berths.size(); i++) {
            FBerth b = berths.get(i);
            if (!b.isActive()) {
                continue;
            }
            boolean taken = false;
            for (int j = 0; j < ships.size(); j++) {
                if (b.getId().equals(ships.get(j).getBerthId())) {
                    taken = true;
                    break;
                }
            }
            if (!taken) {
                return b;
            }
        }
        return null;
    }

    // ----------------------------------------------------------- Properties

    public float getApproachSeconds() {
        return approachSeconds;
    }

    public void setApproachSeconds(float v) {
        this.approachSeconds = Math.max(0.5f, v);
    }

    public float getMooringSeconds() {
        return mooringSeconds;
    }

    public void setMooringSeconds(float v) {
        this.mooringSeconds = Math.max(0f, v);
    }

    public float getHandlingSeconds() {
        return handlingSeconds;
    }

    public void setHandlingSeconds(float v) {
        this.handlingSeconds = Math.max(0.5f, v);
    }

    public float getQueueSeconds() {
        return queueSeconds;
    }

    public void setQueueSeconds(float v) {
        this.queueSeconds = Math.max(0.5f, v);
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    // ------------------------------------------------------------ Demo-Daten

    /**
     * Fertig bestücktes Beispiel-Becken: 8 Liegeplätze (je 4 pro Kai) und 9 Schiffe in
     * gemischten Zuständen — für Demo, Palette-Vorschau und Smoke-Test.
     */
    public static DefaultFHarborBasinModel demoModel() {
        DefaultFHarborBasinModel m = new DefaultFHarborBasinModel();

        FQuaySide[] sides = { FQuaySide.WEST, FQuaySide.EAST };
        for (int s = 0; s < sides.length; s++) {
            for (int slot = 0; slot < 4; slot++) {
                String id = (sides[s] == FQuaySide.WEST ? "W" : "E") + (slot + 1);
                int cranes = (slot == 1) ? 2 : 1;
                m.addBerth(new FBerth(id, "Liegeplatz " + id, sides[s], slot, cranes));
            }
        }

        String[] names = {
            "MS Delta-Ingest", "MS Kafka-Star", "MS Parquet Bay", "MS Snowline",
            "MS Redshift", "MS Lakehouse", "MS Streamline", "MS Batchrunner", "MS Vault-7"
        };
        FShipCategory[] cats = {
            FShipCategory.CONTAINER, FShipCategory.BULK, FShipCategory.TANKER,
            FShipCategory.REEFER, FShipCategory.CONTAINER, FShipCategory.GENERAL,
            FShipCategory.TANKER, FShipCategory.BULK, FShipCategory.TUG
        };
        double[] volumes = { 0.92, 0.61, 0.78, 0.35, 0.85, 0.47, 0.70, 0.55, 0.16 };
        double[] utils = { 0.88, 0.52, 0.94, 0.41, 0.66, 0.73, 0.30, 0.60, 0.45 };
        String[] details = {
            "Ingest-Pipeline EU-West", "Nightly Batch", "Change-Data-Capture",
            "Realtime-Feed", "Bulk-Export", "Ad-hoc-Lieferung",
            "Event-Stream", "Reprocessing", "Wartungsjob"
        };

        for (int i = 0; i < names.length; i++) {
            FShip ship = new FShip("S" + (i + 1), names[i], cats[i], volumes[i], utils[i]);
            ship.setThroughput(40 + volumes[i] * 280);
            ship.setDetail(details[i]);
            if (i < 5) {
                ship.setBerthId(m.getBerth(i).getId());
                ship.setState(i % 2 == 0 ? FShipState.LOADING : FShipState.BERTHED);
                ship.setVoyageProgress(1f);
            } else if (i == 5) {
                ship.setBerthId(m.getBerth(5).getId());
                ship.setState(FShipState.APPROACHING);
                ship.setVoyageProgress(0.45f);
            } else {
                ship.setState(FShipState.QUEUED);
                ship.setVoyageProgress(0f);
            }
            m.addShip(ship);
        }
        return m;
    }
}
