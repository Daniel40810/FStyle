package com.dan.rayphong.ice;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedIce</b> — Platzierungsdaten f&uuml;r eine Eisformation in der Szene.
 *
 * <p>Enth&auml;lt Position, Skalierung, Y-Rotation, Typ und Mesh sowie die
 * vorberechnete Model-Matrix. Architektur identisch zu
 * {@link com.dan.rayphong.snow.PlacedSnow}.</p>
 *
 * @author com.dan
 */
public final class PlacedIce {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Eistyp. */
    public final IceType type;

    /** Generierter Eis-Mesh. */
    public final IceMesh iceMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      Eistyp
     * @param iceMesh   Generierter Mesh
     */
    public PlacedIce(Vec3 position, float scale, float rotationY,
                      IceType type, IceMesh iceMesh) {
        this.position  = position;
        this.scale     = scale;
        this.rotationY = rotationY;
        this.type      = type;
        this.iceMesh   = iceMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
