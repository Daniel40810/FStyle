package com.dan.rayphong.grass;

/**
 * <b>TerrainHeightFunction</b> — liefert die Terrain-Höhe Y für eine (X,Z)-Position.
 *
 * <p>Implementierungen bilden eine 2-D-Fläche auf einen Höhenwert ab.
 * Wird von {@link GrassFactory} verwendet, um jeden Halm auf dem Terrain
 * zu verankern.</p>
 *
 * @author com.dan
 */
public interface TerrainHeightFunction {

    /**
     * Gibt die Terrain-Höhe an der angegebenen Weltposition zurück.
     *
     * @param x Weltkoordinate X
     * @param z Weltkoordinate Z
     * @return  Höhe Y in Welteinheiten
     */
    float heightAt(float x, float z);
}
