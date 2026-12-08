package com.dan.rayphong.crystal;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedCrystal</b> — Platzierungsdaten f&uuml;r eine Kristallformation in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.ice.PlacedIce}.</p>
 *
 * @author com.dan
 */
public final class PlacedCrystal {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final CrystalType type;

    /** Generierter Kristall-Mesh. */
    public final CrystalMesh crystalMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position    Weltposition
     * @param scale       Einheitliche Skalierung
     * @param rotationY   Rotation (Radiant)
     * @param type        Formationstyp
     * @param crystalMesh Generierter Mesh
     */
    public PlacedCrystal(Vec3 position, float scale, float rotationY,
                          CrystalType type, CrystalMesh crystalMesh) {
        this.position     = position;
        this.scale        = scale;
        this.rotationY    = rotationY;
        this.type         = type;
        this.crystalMesh  = crystalMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
