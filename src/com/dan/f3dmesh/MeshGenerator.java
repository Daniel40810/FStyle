package com.dan.f3dmesh;

import com.dan.fdal.spatial.MeshData;
import com.dan.fdal.spatial.Point3D;

/**
 * Erzeugt ein {@link MeshData} aus einer Punktwolke. {@link F3DEditor}
 * kennt nur dieses Interface - die konkrete Implementierung (Phase 2:
 * {@link NaiveFanMeshGenerator} als Platzhalter, Phase 3:
 * Bowyer-Watson-Delaunay) ist austauschbar.
 */
@FunctionalInterface
public interface MeshGenerator {
    MeshData generate(Point3D[] vertices);
}
