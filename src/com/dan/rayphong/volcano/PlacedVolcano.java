package com.dan.rayphong.volcano;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedVolcano</b> — Platzierungsdaten f&uuml;r eine Vulkanformation in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.crystal.PlacedCrystal}.</p>
 *
 * @author com.dan
 */
public final class PlacedVolcano {

    /** Weltposition des Formations-Mittelpunkts (Basis). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final VolcanoType type;

    /** Generierter Vulkan-Mesh. */
    public final VolcanoMesh volcanoMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position     Weltposition
     * @param scale        Einheitliche Skalierung
     * @param rotationY    Rotation (Radiant)
     * @param type         Formationstyp
     * @param volcanoMesh  Generierter Mesh
     */
    public PlacedVolcano(Vec3 position, float scale, float rotationY,
                          VolcanoType type, VolcanoMesh volcanoMesh) {
        this.position     = position;
        this.scale        = scale;
        this.rotationY    = rotationY;
        this.type         = type;
        this.volcanoMesh  = volcanoMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }

    /**
     * Weltposition der Kraterspitze — Basis f&uuml;r Hitzeflimmern und Rauch.
     * F&uuml;r Typen ohne Krater ({@link com.dan.rayphong.volcano.VolcanoType.VolcanoShape#DOME},
     * {@link com.dan.rayphong.volcano.VolcanoType.VolcanoShape#WALL}) die schlichte Spitze.
     */
    public Vec3 craterPosition() {
        return new Vec3(position.x,
                position.y + volcanoMesh.actualHeight * scale,
                position.z);
    }
}
