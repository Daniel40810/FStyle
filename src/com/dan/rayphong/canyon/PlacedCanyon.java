package com.dan.rayphong.canyon;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedCanyon</b> — Platzierungsdaten f&uuml;r eine Canyon-/Mesa-Formation in der Szene.
 *
 * <p>Enth&auml;lt Position, Skalierung, Y-Rotation, Typ und Mesh sowie die
 * vorberechnete Model-Matrix. Architektur identisch zu
 * {@link com.dan.rayphong.ice.PlacedIce}.</p>
 *
 * @author com.dan
 */
public final class PlacedCanyon {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final CanyonType type;

    /** Generierter Canyon-Mesh. */
    public final CanyonMesh canyonMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position   Weltposition
     * @param scale      Einheitliche Skalierung
     * @param rotationY  Rotation (Radiant)
     * @param type       Formationstyp
     * @param canyonMesh Generierter Mesh
     */
    public PlacedCanyon(Vec3 position, float scale, float rotationY,
                         CanyonType type, CanyonMesh canyonMesh) {
        this.position    = position;
        this.scale       = scale;
        this.rotationY   = rotationY;
        this.type        = type;
        this.canyonMesh  = canyonMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
