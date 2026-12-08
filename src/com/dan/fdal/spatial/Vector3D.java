package com.dan.fdal.spatial;

import java.io.Serializable;

/**
 * Unveraenderlicher 3D-Vektor, verwendet fuer Oberflaechennormalen des
 * generierten Meshes (siehe MeshData). Wird in Phase 3
 * (Delaunay-Triangulation / NormalCalculator) befuellt.
 */
public final class Vector3D implements Serializable {

    private static final long serialVersionUID = 1L;

    public final double x;
    public final double y;
    public final double z;

    public Vector3D(double x, double y, double z) {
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

    public double length() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    public Vector3D normalized() {
        double len = length();
        if (len < 1e-12) {
            return new Vector3D(0, 0, 0);
        }
        return new Vector3D(x / len, y / len, z / len);
    }

    public Vector3D add(Vector3D other) {
        return new Vector3D(x + other.x, y + other.y, z + other.z);
    }

    public static Vector3D cross(Vector3D a, Vector3D b) {
        return new Vector3D(
                a.y * b.z - a.z * b.y,
                a.z * b.x - a.x * b.z,
                a.x * b.y - a.y * b.x
        );
    }

    @Override
    public String toString() {
        return "Vector3D{" + x + ", " + y + ", " + z + "}";
    }
}
