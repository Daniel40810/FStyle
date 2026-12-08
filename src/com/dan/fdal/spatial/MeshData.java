package com.dan.fdal.spatial;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;

/**
 * Ergebnis der Delaunay-Triangulation (Phase 3): Dreiecks-Indizes (in die
 * Vertex-Reihenfolge der zugehoerigen SDO_GEOMETRY-Ordinaten) plus
 * Oberflaechennormalen pro Vertex.
 * <p>
 * Wird als Java-Serialisierung in F3D_GEOMETRY.MESH_DATA (BLOB) abgelegt,
 * damit der Editor beim Laden nicht erneut triangulieren muss.
 */
public final class MeshData implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Je Dreieck ein int[3] mit Indizes in das Vertex-Array. */
    private final int[][] triangles;

    /** Eine Normale pro Vertex (gleiche Laenge/Reihenfolge wie Vertex-Array). */
    private final Vector3D[] normals;

    public MeshData(int[][] triangles, Vector3D[] normals) {
        this.triangles = triangles == null ? new int[0][] : triangles;
        this.normals = normals == null ? new Vector3D[0] : normals;
    }

    public int[][] getTriangles() {
        return triangles;
    }

    public Vector3D[] getNormals() {
        return normals;
    }

    public int getTriangleCount() {
        return triangles.length;
    }

    public boolean isEmpty() {
        return triangles.length == 0;
    }

    /** Serialisiert dieses MeshData fuer die Ablage in einer BLOB-Spalte. */
    public byte[] toBytes() throws IOException {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(this);
            oos.flush();
            return bos.toByteArray();
        }
    }

    /** Rekonstruiert MeshData aus BLOB-Bytes. Liefert ein leeres MeshData bei null/leer. */
    public static MeshData fromBytes(byte[] data) throws IOException, ClassNotFoundException {
        if (data == null || data.length == 0) {
            return new MeshData(new int[0][], new Vector3D[0]);
        }
        try (ByteArrayInputStream bis = new ByteArrayInputStream(data);
             ObjectInputStream ois = new ObjectInputStream(bis)) {
            return (MeshData) ois.readObject();
        }
    }

    @Override
    public String toString() {
        return "MeshData{triangles=" + triangles.length + ", normals=" + normals.length + "}";
    }
}
