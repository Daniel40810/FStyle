package com.dan.rayphong.salt;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedSaltFormation</b> — Platzierungsdaten f&uuml;r eine Salzkrusten-Formation
 * in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.desert.PlacedDune}.</p>
 *
 * @author com.dan
 */
public final class PlacedSaltFormation {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final SaltType type;

    /** Generierter Formations-Mesh. */
    public final SaltMoundMesh moundMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      Formationstyp
     * @param moundMesh Generierter Mesh
     */
    public PlacedSaltFormation(Vec3 position, float scale, float rotationY,
                                SaltType type, SaltMoundMesh moundMesh) {
        this.position    = position;
        this.scale       = scale;
        this.rotationY   = rotationY;
        this.type        = type;
        this.moundMesh   = moundMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
