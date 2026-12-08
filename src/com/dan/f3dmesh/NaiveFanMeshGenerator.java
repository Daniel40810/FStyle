package com.dan.f3dmesh;

import com.dan.fdal.spatial.MeshData;
import com.dan.fdal.spatial.Point3D;
import com.dan.fdal.spatial.Vector3D;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * PLATZHALTER fuer Phase 2 - KEIN echtes 3D-Delaunay. Erzeugt einen simplen
 * Dreiecksfaecher ausgehend vom ersten Punkt (Punkt 0 - i - i+1), nur damit
 * "Mesh regenerieren" im F3DEditor bereits ein sichtbares Ergebnis liefert
 * und die Rendering-Pipeline (SOLID/WIREFRAME) getestet werden kann.
 * <p>
 * Wird in Phase 3 durch einen echten Bowyer-Watson-Delaunay-Generator ersetzt
 * (gleiches {@link MeshGenerator}-Interface, in {@link F3DEditor} nur die
 * Instanz austauschen).
 */
public final class NaiveFanMeshGenerator implements MeshGenerator {

    @Override
    public MeshData generate(Point3D[] vertices) {
        if (vertices == null || vertices.length < 3) {
            return new MeshData(new int[0][], new Vector3D[0]);
        }
        List<int[]> triangles = new ArrayList<>();
        for (int i = 1; i < vertices.length - 1; i++) {
            triangles.add(new int[]{0, i, i + 1});
        }
        Vector3D[] normals = new Vector3D[vertices.length];
        Arrays.fill(normals, new Vector3D(0, 0, 1));

        return new MeshData(triangles.toArray(new int[0][]), normals);
    }
}
