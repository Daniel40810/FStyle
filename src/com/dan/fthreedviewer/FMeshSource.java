package com.dan.fthreedviewer;

/** Welche Geometrie {@link FThreeDViewer} anzeigt. */
public enum FMeshSource {
    SPHERE,
    CUBE,
    TORUS,
    /** Lädt aus {@code FThreeDViewerModel.getObjPath()} (Wavefront-OBJ). */
    OBJ
}
