package com.dan.rayphong.lod;

import java.awt.Color;

/**
 * <b>LodLevel</b> — Diskrete Detailstufen des Level-of-Detail-Systems.
 *
 * <p>Jede Stufe deckt einen Distanzbereich (in Welteinheiten) ab.
 * Der tatsächlich wirksame Abstand wird durch einen externen {@code lodScale}-Faktor
 * gestreckt oder gestaucht (siehe {@link LodSelector}).</p>
 *
 * <h3>Detailstufen</h3>
 * <ul>
 *   <li><b>FULL</b>    — Volle Geometrie; Objekte bis 8 m</li>
 *   <li><b>MEDIUM</b>  — Mittlere Geometrie; 8–20 m</li>
 *   <li><b>LOW</b>     — Grobe Geometrie; 20–45 m</li>
 *   <li><b>IMPOSTOR</b>— Oktaeder-Proxy; &gt; 45 m</li>
 * </ul>
 *
 * <p>Die {@link #debugColor} wird im LOD-Overlay des {@link LodViewport} verwendet,
 * um Objekte je nach aktiver Stufe einzufärben.</p>
 *
 * @author com.dan
 */
public enum LodLevel {

    /**  Volle Geometrie — nah (< 8 m). */
    FULL    (  0f,   8f, new Color(0x40, 0xFF, 0x40)),

    /** Mittlere Geometrie — mittel (8–20 m). */
    MEDIUM  (  8f,  20f, new Color(0xFF, 0xDD, 0x00)),

    /** Grobe Geometrie — weit (20–45 m). */
    LOW     ( 20f,  45f, new Color(0xFF, 0x88, 0x00)),

    /** Oktaeder-Proxy — sehr weit (> 45 m). */
    IMPOSTOR( 45f, Float.MAX_VALUE, new Color(0xFF, 0x44, 0x44));

    // ----------------------------------------------------------------

    /** Untergrenze des Wirkungsabstands (Welteinheiten, skaliert). */
    public final float minDistance;

    /** Obergrenze des Wirkungsabstands (Welteinheiten, skaliert). */
    public final float maxDistance;

    /** Debug-Farbe für das LOD-Overlay. */
    public final Color debugColor;

    // ----------------------------------------------------------------

    LodLevel(float minDistance, float maxDistance, Color debugColor) {
        this.minDistance = minDistance;
        this.maxDistance = maxDistance;
        this.debugColor  = debugColor;
    }
}
