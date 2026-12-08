package com.dan.rayphong.rock;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedRock</b> — ein konkret platzierter Fels in der Szene.
 *
 * <p>Analog zu {@link com.dan.rayphong.forest.PlacedTree}: enth&auml;lt Position,
 * Skalierung, Rotation und den vorberechneten {@link RockMesh}. Die Modell-Matrix
 * ist vorberechnet (T × Ry × S) und wird unver&auml;ndert an den
 * {@link com.dan.rayphong.Rasterizer} &uuml;bergeben.</p>
 *
 * <p>Felsen sind statisch — keine Wind-Animation, kein Phasenversatz. Das macht
 * die Klasse schlanker als {@code PlacedTree}.</p>
 *
 * @author com.dan
 */
public final class PlacedRock {

    /** Weltposition des Fels-Mittelpunkts am Boden (y = Gel&auml;ndeh&ouml;he). */
    public final Vec3 position;

    /** Gleichm&auml;&szlig;ige Skalierung (0.5 … 2.0 typisch). */
    public final float scale;

    /** Zuf&auml;llige Y-Rotation in Radiant. */
    public final float rotationY;

    /** Felstyp — bestimmt Farbe und Material. */
    public final RockType type;

    /** Generierte Geometrie. */
    public final RockMesh rockMesh;

    /**
     * Vorberechnete Modell-Matrix: T(position) × Ry(rotationY) × S(scale).
     * Wird vom Rasterizer als World-Transform verwendet.
     */
    public final Mat4 modelMatrix;

    // ---------------------------------------------------------------- Konstruktor

    PlacedRock(Vec3 position, float scale, float rotationY,
               RockType type, RockMesh rockMesh) {
        this.position  = position;
        this.scale     = scale;
        this.rotationY = rotationY;
        this.type      = type;
        this.rockMesh  = rockMesh;

        // T * Ry * S  (erst skalieren, dann drehen, dann verschieben)
        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
