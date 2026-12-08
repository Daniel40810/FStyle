package com.dan.rayphong.island;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;

/**
 * <b>PlacedIsland</b> — Platzierungsdaten f&uuml;r eine schwebende Insel in der Szene.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.crystal.PlacedCrystal}, mit
 * einem inhaltlichen Unterschied: {@link #position} ist hier keine
 * Gel&auml;ndeauflage, sondern die freie Schwebeh&ouml;he selbst — es gibt kein
 * Terrain, an das die Insel angepasst werden m&uuml;sste.</p>
 *
 * @author com.dan
 */
public final class PlacedIsland {

    /** Weltposition der Deckfl&auml;chen-Mitte (Plateau, begehbare Oberseite). */
    public final Vec3 position;

    /** Einheitliche Skalierung. */
    public final float scale;

    /** Rotation um die Y-Achse (Radiant). */
    public final float rotationY;

    /** Formationstyp. */
    public final IslandType type;

    /** Generierter Insel-Mesh. */
    public final IslandMesh islandMesh;

    /** Vorberechnete Model-Matrix (Translation × RotationY × Scale). */
    public final Mat4 modelMatrix;

    /**
     * @param position   Weltposition der Deckfl&auml;che
     * @param scale      Einheitliche Skalierung
     * @param rotationY  Rotation (Radiant)
     * @param type       Formationstyp
     * @param islandMesh Generierter Mesh
     */
    public PlacedIsland(Vec3 position, float scale, float rotationY,
                         IslandType type, IslandMesh islandMesh) {
        this.position    = position;
        this.scale       = scale;
        this.rotationY   = rotationY;
        this.type        = type;
        this.islandMesh  = islandMesh;

        this.modelMatrix = Mat4.translation(position.x, position.y, position.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.scale(scale, scale, scale));
    }
}
