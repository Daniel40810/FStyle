package com.dan.f3deditor;

import com.dan.fdal.spatial.MeshData;
import com.dan.fdal.spatial.Point3D;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

public class DefaultF3DEditorModel implements F3DEditorModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<Point3D> vertices = new ArrayList<>();
    private MeshData mesh;

    @Override
    public int getVertexCount() {
        return vertices.size();
    }

    @Override
    public Point3D getVertex(int index) {
        return vertices.get(index);
    }

    @Override
    public Point3D[] getVertices() {
        return vertices.toArray(new Point3D[0]);
    }

    @Override
    public void addVertex(Point3D p) {
        if (p == null) {
            return;
        }
        vertices.add(p);
        pcs.firePropertyChange("vertices", null, getVertices());
    }

    @Override
    public void removeLastVertex() {
        if (vertices.isEmpty()) {
            return;
        }
        vertices.remove(vertices.size() - 1);
        pcs.firePropertyChange("vertices", null, getVertices());
    }

    @Override
    public void clearVertices() {
        if (vertices.isEmpty() && mesh == null) {
            return;
        }
        vertices.clear();
        MeshData old = mesh;
        mesh = null;
        pcs.firePropertyChange("vertices", null, getVertices());
        pcs.firePropertyChange("mesh", old, null);
    }

    @Override
    public MeshData getMesh() {
        return mesh;
    }

    @Override
    public void setMesh(MeshData mesh) {
        MeshData old = this.mesh;
        this.mesh = mesh;
        pcs.firePropertyChange("mesh", old, mesh);
    }

    @Override
    public void loadFrom(Point3D[] loadedVertices, MeshData loadedMesh) {
        vertices.clear();
        if (loadedVertices != null) {
            for (Point3D p : loadedVertices) {
                vertices.add(p);
            }
        }
        MeshData oldMesh = this.mesh;
        this.mesh = loadedMesh;
        pcs.firePropertyChange("vertices", null, getVertices());
        pcs.firePropertyChange("mesh", oldMesh, loadedMesh);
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
