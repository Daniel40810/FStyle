package com.dan.rayphong.lod;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.Vec3;

/**
 * <b>LodObject</b> — Ein LOD-fähiges Szenenobjekt.
 *
 * <p>Verbindet ein {@link LodMesh} (das mehrere Detailstufen hält) mit einer
 * Welt-Transform-Matrix, einem Weltmittelpunkt für die Distanzmessung und einem
 * Phong-Material für die Beleuchtung.</p>
 *
 * <p>Instanzen sind unveränderlich und thread-sicher lesbar.</p>
 *
 * @author com.dan
 * @see LodMesh
 * @see LodMeshBuilder
 * @see LodRenderer
 */
public final class LodObject {

    /** LOD-Mesh mit allen Detailstufen. */
    public final LodMesh      lodMesh;

    /**
     * Modell-Matrix (World-Transform) — wird unverändert an den Rasterizer übergeben.
     * Typischerweise T * Ry * S.
     */
    public final Mat4         modelMatrix;

    /**
     * Weltposition des Objektmittelpunkts — wird von {@link LodSelector} zur
     * Kameradistanzmessung verwendet.
     */
    public final Vec3         worldCenter;

    /** Phong-Material (Diffus, Spekular, Ambient, Shininess). */
    public final PhongMaterial material;

    // ----------------------------------------------------------------

    /**
     * Erstellt ein LOD-Objekt.
     *
     * @param lodMesh      Mesh mit allen Detailstufen (nicht {@code null})
     * @param modelMatrix  Welt-Transform-Matrix (nicht {@code null})
     * @param worldCenter  Weltmittelpunkt des Objekts für Distanzmessung
     * @param material     Phong-Material (nicht {@code null})
     */
    public LodObject(LodMesh lodMesh, Mat4 modelMatrix,
                     Vec3 worldCenter, PhongMaterial material) {
        this.lodMesh     = lodMesh;
        this.modelMatrix = modelMatrix;
        this.worldCenter = worldCenter;
        this.material    = material;
    }
}
