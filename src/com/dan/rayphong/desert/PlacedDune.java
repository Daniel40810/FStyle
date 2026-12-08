package com.dan.rayphong.desert;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedDune</b> — Platzierungsdaten f&uuml;r eine D&uuml;ne in der Szene.
 *
 * <p>Enth&auml;lt Position, Skalierung, Y-Rotation, Typ und Mesh sowie die
 * vorberechnete Model-Matrix. Architektur identisch zu
 * {@link com.dan.rayphong.rock.PlacedRock}.</p>
 *
 * @author com.dan
 */
public final class PlacedDune {

    /** Weltposition des D&uuml;nen-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** D&uuml;nentyp. */
    public final DesertType type;

    /** Generierter D&uuml;nen-Mesh. */
    public final DuneMesh duneMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      D&uuml;nentyp
     * @param duneMesh  Generierter Mesh
     */
    public PlacedDune(Vec3 position, float scale, float rotationY,
                      DesertType type, DuneMesh duneMesh) {
        this.position  = position;
        this.scale     = scale;
        this.rotationY = rotationY;
        this.type      = type;
        this.duneMesh  = duneMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
