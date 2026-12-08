package com.dan.fdal.spatial;

import java.io.Serializable;

/**
 * Unveraenderlicher 3D-Punkt (X/Y/Z), verwendet fuer die Rohpunkte einer
 * F3D_GEOMETRY-Zeile (Editor-Eingabe) und als Vertex-Referenz im Mesh.
 */
public final class Point3D implements Serializable {

    private static final long serialVersionUID = 1L;

    public final double x;
    public final double y;
    public final double z;

    public Point3D(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public double distanceTo(Point3D other) {
        double dx = other.x - x;
        double dy = other.y - y;
        double dz = other.z - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Point3D)) {
            return false;
        }
        Point3D p = (Point3D) o;
        return Double.compare(p.x, x) == 0
                && Double.compare(p.y, y) == 0
                && Double.compare(p.z, z) == 0;
    }

    @Override
    public int hashCode() {
        int result = Double.hashCode(x);
        result = 31 * result + Double.hashCode(y);
        result = 31 * result + Double.hashCode(z);
        return result;
    }

    @Override
    public String toString() {
        return "Point3D{" + x + ", " + y + ", " + z + "}";
    }
}
