package com.dan.rayphong.forest;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * Ein konkret platzierter Baum in der Waldszene.
 *
 * <p>Enthält Position, Skalierung, Rotation und den vorberechneten {@link TreeMesh}
 * in Ruhepose. {@link ForestAnimator} liest diese Felder und erzeugt pro Frame
 * einen wind-animierten {@link com.dan.rayphong.Mesh} daraus.</p>
 *
 * <p>Die Modell-Matrix ({@link #modelMatrix}) ist vorberechnet: Translation ×
 * Rotation-Y × Skalierung. Der Animator übergibt sie unverändert an den
 * {@link com.dan.rayphong.Rasterizer}.</p>
 *
 * @author com.dan
 */
public final class PlacedTree {

    /** Weltposition des Stammfußes (y = 0 = Geländehöhe an dieser Stelle). */
    public final Vec3 position;

    /** Gleichmäßige Skalierung (0.75 … 1.30 typisch). */
    public final float scale;

    /** Zufällige Y-Rotation in Radiant. */
    public final float rotationY;

    /**
     * Individueller Phasenversatz für die Wind-Animation — sorgt dafür, dass
     * benachbarte Bäume nicht synchron schwingen.
     */
    public final float phaseOffset;

    /** Baumtyp — bestimmt Farbe und grobe Form. */
    public final TreeType type;

    /** Geometrie in Ruhepose + Windgewichte. */
    public final TreeMesh treeMesh;

    /**
     * Vorberechnete Modell-Matrix: T(position) * Ry(rotationY) * S(scale).
     * Wird vom Rasterizer als World-Transform verwendet.
     */
    public final Mat4 modelMatrix;

    // ----------------------------------------------------------------

    PlacedTree(Vec3 position, float scale, float rotationY,
               float phaseOffset, TreeType type, TreeMesh treeMesh) {
        this.position   = position;
        this.scale      = scale;
        this.rotationY  = rotationY;
        this.phaseOffset = phaseOffset;
        this.type       = type;
        this.treeMesh   = treeMesh;

        // T * Ry * S  (Transformations-Reihenfolge: erst skalieren, dann drehen, dann verschieben)
        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
