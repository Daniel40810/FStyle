package com.dan.rayphong.moor;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedMoor</b> — Platzierungsdaten f&uuml;r eine Moorformation in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.swamp.PlacedSwamp}.</p>
 *
 * @author com.dan
 */
public final class PlacedMoor {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final MoorType type;

    /** Generierter Moor-Mesh. */
    public final MoorMesh moorMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      Formationstyp
     * @param moorMesh  Generierter Mesh
     */
    public PlacedMoor(Vec3 position, float scale, float rotationY,
                       MoorType type, MoorMesh moorMesh) {
        this.position    = position;
        this.scale       = scale;
        this.rotationY   = rotationY;
        this.type        = type;
        this.moorMesh    = moorMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
