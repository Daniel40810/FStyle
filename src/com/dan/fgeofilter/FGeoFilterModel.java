package com.dan.fgeofilter;

import java.awt.geom.Point2D;
import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag für {@link FGeoFilterPanel}: hält die Filter-Geometrie
 * (Rechteck, Radius oder Polygon) und erzeugt daraus Oracle-Spatial-
 * taugliche SQL-Fragmente ({@code SDO_GEOMETRY}, SRID 8307 / WGS84).
 *
 * <p>Die Komponente rendert und liest ausschließlich über dieses Interface;
 * {@code setModel(...)} auf {@link FGeoFilterPanel} ist der primäre
 * Daten-API-Vertrag.</p>
 */
public interface FGeoFilterModel {

    FGeoFilterMode getMode();

    void setMode(FGeoFilterMode mode);

    // --- BOUNDS ---------------------------------------------------------

    double getMinX();

    double getMinY();

    double getMaxX();

    double getMaxY();

    void setBounds(double minX, double minY, double maxX, double maxY);

    // --- RADIUS -----------------------------------------------------------

    double getCenterX();

    double getCenterY();

    double getRadiusMeters();

    void setRadius(double centerX, double centerY, double radiusMeters);

    // --- POLYGON ----------------------------------------------------------

    /** Unveränderliche Sicht auf die aktuellen Eckpunkte (Reihenfolge = Zeichenreihenfolge). */
    List<Point2D.Double> getPolygonPoints();

    void setPolygonPoints(List<Point2D.Double> points);

    void addPolygonPoint(double x, double y);

    void removeLastPolygonPoint();

    void clearPolygonPoints();

    // --- Gemeinsam ----------------------------------------------------------

    int getSrid();

    void setSrid(int srid);

    /** Grobe Plausibilitätsprüfung (WGS84-Bereich, Mindestpunktzahl, min &lt; max). */
    boolean isValid();

    /**
     * Die reine Geometrie als {@code SDO_GEOMETRY(...)}-Ausdruck:
     * Polygon bei BOUNDS/POLYGON, Punkt bei RADIUS.
     */
    String toSdoGeometry();

    /**
     * Vollständiges SQL-WHERE-Fragment für die gegebene Geometriespalte,
     * inkl. passendem Oracle-Spatial-Operator
     * ({@code SDO_RELATE}/{@code SDO_WITHIN_DISTANCE}).
     */
    String toWhereClause(String geometryColumn);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
