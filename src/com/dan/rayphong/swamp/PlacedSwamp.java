package com.dan.rayphong.swamp;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedSwamp</b> — Platzierungsdaten f&uuml;r eine Sumpf-/Dschungelformation in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.canyon.PlacedCanyon}.</p>
 *
 * @author com.dan
 */
public final class PlacedSwamp {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final SwampType type;

    /** Generierter Sumpf-Mesh. */
    public final SwampMesh swampMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      Formationstyp
     * @param swampMesh Generierter Mesh
     */
    public PlacedSwamp(Vec3 position, float scale, float rotationY,
                        SwampType type, SwampMesh swampMesh) {
        this.position    = position;
        this.scale       = scale;
        this.rotationY   = rotationY;
        this.type        = type;
        this.swampMesh   = swampMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
