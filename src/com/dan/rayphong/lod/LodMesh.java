package com.dan.rayphong.lod;

import com.dan.rayphong.Mesh;

/**
 * <b>LodMesh</b> — Container für alle Detailstufen eines Meshs.
 *
 * <p>Hält für jede {@link LodLevel}-Stufe einen {@link Mesh} vor.
 * Die Meshes werden über {@link LodMeshBuilder} erzeugt und einmalig
 * gecached — weder {@link LodRenderer} noch {@link LodViewport} kennen
 * die interne Struktur dieses Containers.</p>
 *
 * <p>Paket-intern konstruierbar; von außen nur über {@link LodMeshBuilder}
 * zugänglich.</p>
 *
 * @author com.dan
 * @see LodMeshBuilder
 */
public final class LodMesh {

    /** Meshes indexiert nach {@link LodLevel#ordinal()}. */
    private final Mesh[] meshes;

    /** Hüllkugel-Radius des Objekts (Welteinheiten). */
    public final float boundingSphereRadius;

    // ----------------------------------------------------------------

    LodMesh(Mesh[] meshes, float boundingSphereRadius) {
        this.meshes               = meshes;
        this.boundingSphereRadius = boundingSphereRadius;
    }

    // ---------------------------------------------------------------- API

    /**
     * Gibt den {@link Mesh} für die angegebene Detailstufe zurück.
     *
     * @param level Detailstufe
     * @return entsprechender Mesh (nie {@code null}, wenn korrekt über den Builder erzeugt)
     */
    public Mesh getMesh(LodLevel level) {
        return meshes[level.ordinal()];
    }

    /**
     * Gibt die Dreiecksanzahl für die angegebene Detailstufe zurück.
     *
     * @param level Detailstufe
     * @return Anzahl Dreiecke
     */
    public int getTriangleCount(LodLevel level) {
        Mesh m = getMesh(level);
        return (m == null || m.faces == null) ? 0 : m.faces.length / 3;
    }
}
