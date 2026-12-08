package com.dan.rayphong.ruins;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedRuin</b> — Platzierungsdaten f&uuml;r eine Ruinenformation in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.canyon.PlacedCanyon}.</p>
 *
 * @author com.dan
 */
public final class PlacedRuin {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Bauwerkstyp. */
    public final RuinType type;

    /** Generierter Ruinen-Mesh. */
    public final RuinMesh ruinMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      Bauwerkstyp
     * @param ruinMesh  Generierter Mesh
     */
    public PlacedRuin(Vec3 position, float scale, float rotationY,
                       RuinType type, RuinMesh ruinMesh) {
        this.position    = position;
        this.scale       = scale;
        this.rotationY   = rotationY;
        this.type        = type;
        this.ruinMesh    = ruinMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
