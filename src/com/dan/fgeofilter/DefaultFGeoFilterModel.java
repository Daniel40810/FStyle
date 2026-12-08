package com.dan.fgeofilter;

import java.awt.geom.Point2D;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Mutable Standard-Implementierung von {@link FGeoFilterModel}.
 * Änderungen feuern {@code PropertyChangeEvent}s ("mode", "bounds", "radius",
 * "polygon", "srid"), damit gebundene Komponenten neu zeichnen können.
 */
public class DefaultFGeoFilterModel implements FGeoFilterModel {

    /** WGS84-Standard-SRID, konsistent mit dem übrigen com.dan-Ökosystem. */
    public static final int DEFAULT_SRID = 8307;

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private FGeoFilterMode mode = FGeoFilterMode.BOUNDS;

    private double minX = 10.75, minY = 53.95, maxX = 10.85, maxY = 54.05;

    private double centerX = 10.80, centerY = 54.00, radiusMeters = 2000;

    private final List<Point2D.Double> polygonPoints = new ArrayList<Point2D.Double>();

    private int srid = DEFAULT_SRID;

    // --- Mode -------------------------------------------------------------

    @Override
    public FGeoFilterMode getMode() {
        return mode;
    }

    @Override
    public void setMode(FGeoFilterMode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("mode darf nicht null sein");
        }
        FGeoFilterMode old = this.mode;
        this.mode = mode;
        pcs.firePropertyChange("mode", old, mode);
    }

    // --- Bounds -------------------------------------------------------------

    @Override
    public double getMinX() {
        return minX;
    }

    @Override
    public double getMinY() {
        return minY;
    }

    @Override
    public double getMaxX() {
        return maxX;
    }

    @Override
    public double getMaxY() {
        return maxY;
    }

    @Override
    public void setBounds(double minX, double minY, double maxX, double maxY) {
        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
        pcs.firePropertyChange("bounds", null, this);
    }

    // --- Radius -------------------------------------------------------------

    @Override
    public double getCenterX() {
        return centerX;
    }

    @Override
    public double getCenterY() {
        return centerY;
    }

    @Override
    public double getRadiusMeters() {
        return radiusMeters;
    }

    @Override
    public void setRadius(double centerX, double centerY, double radiusMeters) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.radiusMeters = radiusMeters;
        pcs.firePropertyChange("radius", null, this);
    }

    // --- Polygon -------------------------------------------------------------

    @Override
    public List<Point2D.Double> getPolygonPoints() {
        return Collections.unmodifiableList(polygonPoints);
    }

    @Override
    public void setPolygonPoints(List<Point2D.Double> points) {
        polygonPoints.clear();
        if (points != null) {
            for (Point2D.Double p : points) {
                polygonPoints.add(new Point2D.Double(p.x, p.y));
            }
        }
        pcs.firePropertyChange("polygon", null, this);
    }

    @Override
    public void addPolygonPoint(double x, double y) {
        polygonPoints.add(new Point2D.Double(x, y));
        pcs.firePropertyChange("polygon", null, this);
    }

    @Override
    public void removeLastPolygonPoint() {
        if (!polygonPoints.isEmpty()) {
            polygonPoints.remove(polygonPoints.size() - 1);
            pcs.firePropertyChange("polygon", null, this);
        }
    }

    @Override
    public void clearPolygonPoints() {
        if (!polygonPoints.isEmpty()) {
            polygonPoints.clear();
            pcs.firePropertyChange("polygon", null, this);
        }
    }

    // --- SRID -------------------------------------------------------------

    @Override
    public int getSrid() {
        return srid;
    }

    @Override
    public void setSrid(int srid) {
        int old = this.srid;
        this.srid = srid;
        pcs.firePropertyChange("srid", old, srid);
    }

    // --- Validierung -------------------------------------------------------------

    @Override
    public boolean isValid() {
        switch (mode) {
            case BOUNDS:
                return isValidLon(minX) && isValidLon(maxX)
                        && isValidLat(minY) && isValidLat(maxY)
                        && minX < maxX && minY < maxY;
            case RADIUS:
                return isValidLon(centerX) && isValidLat(centerY) && radiusMeters > 0;
            case POLYGON:
                if (polygonPoints.size() < 3) {
                    return false;
                }
                for (Point2D.Double p : polygonPoints) {
                    if (!isValidLon(p.x) || !isValidLat(p.y)) {
                        return false;
                    }
                }
                return true;
            default:
                return false;
        }
    }

    private static boolean isValidLon(double v) {
        return v >= -180.0 && v <= 180.0;
    }

    private static boolean isValidLat(double v) {
        return v >= -90.0 && v <= 90.0;
    }

    // --- SQL-Generierung -------------------------------------------------------------

    @Override
    public String toSdoGeometry() {
        switch (mode) {
            case BOUNDS:
                return buildPolygon(new double[]{
                        minX, minY,
                        maxX, minY,
                        maxX, maxY,
                        minX, maxY,
                        minX, minY
                });
            case POLYGON:
                return buildPolygon(closedRing());
            case RADIUS:
                return buildPoint(centerX, centerY);
            default:
                return "";
        }
    }

    @Override
    public String toWhereClause(String geometryColumn) {
        if (geometryColumn == null || geometryColumn.trim().isEmpty()) {
            throw new IllegalArgumentException("geometryColumn darf nicht leer sein");
        }
        String col = geometryColumn.trim();
        switch (mode) {
            case BOUNDS:
            case POLYGON:
                return "SDO_RELATE(" + col + ", " + toSdoGeometry()
                        + ", 'mask=ANYINTERACT') = 'TRUE'";
            case RADIUS:
                return "SDO_WITHIN_DISTANCE(" + col + ", " + toSdoGeometry()
                        + ", 'distance=" + fmt(radiusMeters) + " unit=METER') = 'TRUE'";
            default:
                return "1 = 0";
        }
    }

    // --- Helfer -------------------------------------------------------------

    /** Liefert die Polygon-Punkte als geschlossenen Ring (erster Punkt = letzter Punkt). */
    private double[] closedRing() {
        int n = polygonPoints.size();
        boolean alreadyClosed = n > 0
                && polygonPoints.get(0).equals(polygonPoints.get(n - 1));
        int total = alreadyClosed ? n : n + 1;
        double[] ords = new double[total * 2];
        for (int i = 0; i < n; i++) {
            Point2D.Double p = polygonPoints.get(i);
            ords[i * 2] = p.x;
            ords[i * 2 + 1] = p.y;
        }
        if (!alreadyClosed && n > 0) {
            Point2D.Double first = polygonPoints.get(0);
            ords[n * 2] = first.x;
            ords[n * 2 + 1] = first.y;
        }
        return ords;
    }

    private String buildPolygon(double[] ordinates) {
        StringBuilder ords = new StringBuilder();
        for (int i = 0; i < ordinates.length; i++) {
            if (i > 0) {
                ords.append(',');
            }
            ords.append(fmt(ordinates[i]));
        }
        return "SDO_GEOMETRY(2003, " + srid + ", NULL, "
                + "SDO_ELEM_INFO_ARRAY(1,1003,1), "
                + "SDO_ORDINATE_ARRAY(" + ords + "))";
    }

    private String buildPoint(double x, double y) {
        return "SDO_GEOMETRY(2001, " + srid + ", "
                + "SDO_POINT_TYPE(" + fmt(x) + "," + fmt(y) + ", NULL), NULL, NULL)";
    }

    private static String fmt(double v) {
        return String.format(Locale.US, "%.6f", v);
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
