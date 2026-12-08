package com.dan.f3deditor;

import com.dan.fdal.spatial.MeshData;
import com.dan.fdal.spatial.Point3D;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag fuer {@link F3DEditor}: haelt die vom Nutzer gesetzten
 * Rohpunkte plus das (optionale) generierte Mesh. Die Komponente rendert
 * ausschliesslich aus diesem Model (siehe f-style-swing-Skill Abschnitt 2.1).
 * <p>
 * Aenderungen propagieren ueber PropertyChangeListener mit den Property-Namen
 * {@code "vertices"} und {@code "mesh"}.
 */
public interface F3DEditorModel {

    int getVertexCount();

    Point3D getVertex(int index);

    Point3D[] getVertices();

    void addVertex(Point3D p);

    void removeLastVertex();

    void clearVertices();

    MeshData getMesh();

    void setMesh(MeshData mesh);

    /** Ersetzt Vertices+Mesh komplett (z.B. nach GeometryPersistenceController.load()), feuert PropertyChange fuer beide. */
    void loadFrom(Point3D[] vertices, MeshData mesh);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
