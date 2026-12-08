package com.dan.rayphong.snow;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedSnow</b> — Platzierungsdaten f&uuml;r eine Schneeformation in der Szene.
 *
 * <p>Enth&auml;lt Position, Skalierung, Y-Rotation, Typ und Mesh sowie die
 * vorberechnete Model-Matrix. Architektur identisch zu
 * {@link com.dan.rayphong.desert.PlacedDune}.</p>
 *
 * @author com.dan
 */
public final class PlacedSnow {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Schneetyp. */
    public final SnowType type;

    /** Generierter Schnee-Mesh. */
    public final SnowMesh snowMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      Schneetyp
     * @param snowMesh  Generierter Mesh
     */
    public PlacedSnow(Vec3 position, float scale, float rotationY,
                      SnowType type, SnowMesh snowMesh) {
        this.position  = position;
        this.scale     = scale;
        this.rotationY = rotationY;
        this.type      = type;
        this.snowMesh  = snowMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
