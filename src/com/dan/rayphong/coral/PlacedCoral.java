package com.dan.rayphong.coral;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedCoral</b> — Platzierungsdaten f&uuml;r eine Korallenformation in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.swamp.PlacedSwamp}.</p>
 *
 * @author com.dan
 */
public final class PlacedCoral {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final CoralType type;

    /** Generierter Korallen-Mesh. */
    public final CoralMesh coralMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position   Weltposition
     * @param scale      Einheitliche Skalierung
     * @param rotationY  Rotation (Radiant)
     * @param type       Formationstyp
     * @param coralMesh  Generierter Mesh
     */
    public PlacedCoral(Vec3 position, float scale, float rotationY,
                        CoralType type, CoralMesh coralMesh) {
        this.position   = position;
        this.scale      = scale;
        this.rotationY  = rotationY;
        this.type       = type;
        this.coralMesh  = coralMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
