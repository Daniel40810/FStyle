package com.dan.rayphong.toxic;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedToxicFormation</b> — Platzierungsdaten f&uuml;r eine Giftsumpf-Formation
 * in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.swamp.PlacedSwamp} bzw.
 * {@link com.dan.rayphong.ruins.PlacedRuin}.</p>
 *
 * @author com.dan
 */
public final class PlacedToxicFormation {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final ToxicType type;

    /** Generierter Giftsumpf-Mesh. */
    public final ToxicMesh toxicMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      Formationstyp
     * @param toxicMesh Generierter Mesh
     */
    public PlacedToxicFormation(Vec3 position, float scale, float rotationY,
                                 ToxicType type, ToxicMesh toxicMesh) {
        this.position    = position;
        this.scale       = scale;
        this.rotationY   = rotationY;
        this.type        = type;
        this.toxicMesh   = toxicMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
