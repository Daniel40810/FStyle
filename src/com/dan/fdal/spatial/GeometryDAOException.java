package com.dan.fdal.spatial;

/**
 * Unchecked Exception fuer Fehler in {@link GeometryDAO}. Kapselt
 * SQLException/IOException-Ursachen (JDBC, SDO_GEOMETRY-Konvertierung,
 * Mesh-Serialisierung).
 */
public class GeometryDAOException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public GeometryDAOException(String message) {
        super(message);
    }

    public GeometryDAOException(String message, Throwable cause) {
        super(message, cause);
    }
}
