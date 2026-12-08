package com.dan.rayphong.mountain;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedMountain</b> — ein konkret platzierter Berg in der Szene.
 *
 * <p>Analog zu {@link com.dan.rayphong.rock.PlacedRock}: enth&auml;lt Position,
 * Skalierung, Rotation und den vorberechneten {@link MountainMesh}. Die
 * Modell-Matrix ist vorberechnet (T × Ry × S).</p>
 *
 * <p>Berge sind statisch — keine Animation. Die Skalierung f&auml;llt gr&ouml;&szlig;er aus
 * als bei Felsen (0.8–1.5 typisch), damit eine Bergkette natürlich gestaffelt wirkt.</p>
 *
 * @author com.dan
 */
public final class PlacedMountain {

    /** Weltposition des Berg-Mittelpunkts am Boden (y = Gel&auml;ndeh&ouml;he). */
    public final Vec3 position;

    /** Gleichm&auml;&szlig;ige Skalierung. */
    public final float scale;

    /** Zuf&auml;llige Y-Rotation in Radiant. */
    public final float rotationY;

    /** Bergtyp — bestimmt Zonen, Farben und Profil. */
    public final MountainType type;

    /** Generierte Geometrie. */
    public final MountainMesh mountainMesh;

    /**
     * Vorberechnete Modell-Matrix: T(position) × Ry(rotationY) × S(scale).
     */
    public final Mat4 modelMatrix;

    // ---------------------------------------------------------------- Konstruktor

    PlacedMountain(Vec3 position, float scale, float rotationY,
                   MountainType type, MountainMesh mountainMesh) {
        this.position     = position;
        this.scale        = scale;
        this.rotationY    = rotationY;
        this.type         = type;
        this.mountainMesh = mountainMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
