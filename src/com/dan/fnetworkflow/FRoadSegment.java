package com.dan.fnetworkflow;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ein Straßenabschnitt aus OGP-Straßendaten: benannte Polylinie
 * (lon/lat-Stützpunkte, WGS84) mit Straßenklasse, Kapazität und
 * aktuellem Verkehrsfluss (Fahrzeuge/Stunde).
 *
 * Unveränderlich bis auf {@link #setCurrentFlow(double)}, das den
 * Auslastungsgrad steuert (Modell feuert die Änderung).
 */
public final class FRoadSegment {

    private final long id;
    private final String name;
    private final FRoadClass roadClass;
    private final List<Point2D.Double> waypoints;
    private final double capacityVehiclesPerHour;
    private final boolean oneWay;
    private double currentFlowVehiclesPerHour;

    public FRoadSegment(long id, String name, FRoadClass roadClass,
                         List<Point2D.Double> waypoints,
                         double capacityVehiclesPerHour, boolean oneWay) {
        if (waypoints == null || waypoints.size() < 2) {
            throw new IllegalArgumentException("Mindestens 2 Stützpunkte nötig: " + name);
        }
        this.id = id;
        this.name = name;
        this.roadClass = roadClass;
        this.waypoints = Collections.unmodifiableList(new ArrayList<>(waypoints));
        this.capacityVehiclesPerHour = Math.max(1.0, capacityVehiclesPerHour);
        this.oneWay = oneWay;
    }

    public static FRoadSegment of(long id, String name, FRoadClass roadClass,
                                   List<Point2D.Double> waypoints, double capacity) {
        return new FRoadSegment(id, name, roadClass, waypoints, capacity, false);
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public FRoadClass getRoadClass() {
        return roadClass;
    }

    public List<Point2D.Double> getWaypoints() {
        return waypoints;
    }

    public double getCapacityVehiclesPerHour() {
        return capacityVehiclesPerHour;
    }

    public boolean isOneWay() {
        return oneWay;
    }

    public double getCurrentFlowVehiclesPerHour() {
        return currentFlowVehiclesPerHour;
    }

    public void setCurrentFlow(double vehiclesPerHour) {
        this.currentFlowVehiclesPerHour = Math.max(0.0, vehiclesPerHour);
    }

    /** Auslastungsgrad 0.0 (frei) .. 1.0+ (überlastet), ungeclamped nach oben. */
    public double getCongestion() {
        return currentFlowVehiclesPerHour / capacityVehiclesPerHour;
    }

    /** Länge in Metern über alle Stützpunkte via Haversine. */
    public double getLengthMeters() {
        double total = 0;
        for (int i = 1; i < waypoints.size(); i++) {
            total += haversineMeters(waypoints.get(i - 1), waypoints.get(i));
        }
        return total;
    }

    static double haversineMeters(Point2D.Double a, Point2D.Double b) {
        double r = 6371000.0;
        double lat1 = Math.toRadians(a.y);
        double lat2 = Math.toRadians(b.y);
        double dLat = Math.toRadians(b.y - a.y);
        double dLon = Math.toRadians(b.x - a.x);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.min(1.0, Math.sqrt(h)));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FRoadSegment)) return false;
        return id == ((FRoadSegment) o).id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }

    @Override
    public String toString() {
        return "FRoadSegment{" + name + ", " + roadClass + ", congestion=" +
                String.format("%.2f", getCongestion()) + "}";
    }
}
