package com.dan.rayphong.jungle;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * Ein konkret platzierter Dschungel-Baum/-Strauch in der Szene.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.forest.PlacedTree}:
 * Position, Skalierung, Rotation, individueller Wind-Phasenversatz und der
 * vorberechnete {@link JungleTreeMesh} in Ruhepose. {@link JungleAnimator}
 * liest diese Felder und erzeugt pro Frame einen wind-animierten {@link
 * com.dan.rayphong.Mesh} daraus.</p>
 *
 * @author com.dan
 */
public final class PlacedJungleTree {

    /** Weltposition des Stammfu&szlig;es (y = 0 = Gel&auml;ndeh&ouml;he an dieser Stelle). */
    public final Vec3 position;

    /** Gleichm&auml;&szlig;ige Skalierung. */
    public final float scale;

    /** Zuf&auml;llige Y-Rotation in Radiant. */
    public final float rotationY;

    /**
     * Individueller Phasenversatz f&uuml;r die Wind-Animation — sorgt daf&uuml;r, dass
     * benachbarte Pflanzen nicht synchron schwingen.
     */
    public final float phaseOffset;

    /** Vegetationstyp — bestimmt Farbe und grobe Form. */
    public final JungleTreeType type;

    /** Geometrie in Ruhepose + Windgewichte. */
    public final JungleTreeMesh treeMesh;

    /**
     * Vorberechnete Modell-Matrix: T(position) * Ry(rotationY) * S(scale).
     */
    public final Mat4 modelMatrix;

    // ----------------------------------------------------------------

    PlacedJungleTree(Vec3 position, float scale, float rotationY,
                      float phaseOffset, JungleTreeType type, JungleTreeMesh treeMesh) {
        this.position    = position;
        this.scale       = scale;
        this.rotationY   = rotationY;
        this.phaseOffset = phaseOffset;
        this.type        = type;
        this.treeMesh    = treeMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
