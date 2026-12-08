package com.dan.rayphong.fjord;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedCliff</b> — Platzierungsdaten f&uuml;r eine Fjord-/Kliffformation in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.canyon.PlacedCanyon}.
 * {@link #position} liegt an der Wasserlinie — die Formation w&auml;chst von
 * dort ausschlie&szlig;lich nach oben, es gibt keinen sichtbaren Sockel
 * darunter (der liegt unter Wasser).</p>
 *
 * @author com.dan
 */
public final class PlacedCliff {

    /** Weltposition des Formations-Mittelpunkts an der Wasserlinie. */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final FjordType type;

    /** Generierter Kliff-Mesh. */
    public final CliffMesh cliffMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position  Weltposition an der Wasserlinie
     * @param scale     Einheitliche Skalierung
     * @param rotationY Rotation (Radiant)
     * @param type      Formationstyp
     * @param cliffMesh Generierter Mesh
     */
    public PlacedCliff(Vec3 position, float scale, float rotationY,
                        FjordType type, CliffMesh cliffMesh) {
        this.position    = position;
        this.scale       = scale;
        this.rotationY   = rotationY;
        this.type        = type;
        this.cliffMesh   = cliffMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
