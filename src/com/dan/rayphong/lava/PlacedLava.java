package com.dan.rayphong.lava;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedLava</b> — Platzierungsdaten f&uuml;r eine Lavaformation in der Szene.
 *
 * <p>Enth&auml;lt Position, Skalierung, Y-Rotation, Typ und Mesh sowie die
 * vorberechnete Model-Matrix. Architektur identisch zu
 * {@link com.dan.rayphong.snow.PlacedSnow}.</p>
 *
 * @author com.dan
 */
public final class PlacedLava {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Lava-Typ. */
    public final LavaType type;

    /** Generierter Lava-Mesh. */
    public final LavaMesh lavaMesh;

    /** Vorberechnete Model-Matrix (Translation &times; RotationY &times; Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      Lava-Typ
     * @param lavaMesh  Generierter Mesh
     */
    public PlacedLava(Vec3 position, float scale, float rotationY,
                      LavaType type, LavaMesh lavaMesh) {
        this.position  = position;
        this.scale     = scale;
        this.rotationY = rotationY;
        this.type      = type;
        this.lavaMesh  = lavaMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
