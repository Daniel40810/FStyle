package com.dan.rayphong.lod;

import com.dan.rayphong.Vec3;

/**
 * <b>LodSelector</b> — Distanzbasierte Auswahl der {@link LodLevel}-Stufe.
 *
 * <p>Berechnet den euklidischen Abstand zwischen Objektmittelpunkt und
 * Kameraposition, teilt ihn durch den {@code lodScale}-Faktor und sucht
 * dann die passende {@link LodLevel}-Stufe in aufsteigender Distanz-Reihenfolge.</p>
 *
 * <h3>lodScale-Semantik</h3>
 * <ul>
 *   <li>{@code lodScale = 1.0} → Standardverhalten (Stufen bei 8 / 20 / 45 m)</li>
 *   <li>{@code lodScale = 2.0} → Stufen bei 16 / 40 / 90 m (weniger aggressiver Wechsel)</li>
 *   <li>{@code lodScale = 0.5} → Stufen bei 4 / 10 / 22 m (aggressiverer Wechsel)</li>
 * </ul>
 *
 * <p>Keine Hysterese — der Wechsel erfolgt exakt an den Grenzwerten.
 * Für weiche Übergänge müsste ein Alpha-Blending zwischen zwei Stufen
 * implementiert werden (hier nicht vorgesehen).</p>
 *
 * @author com.dan
 */
public final class LodSelector {

    private LodSelector() { }

    // ---------------------------------------------------------------- API

    /**
     * Wählt die {@link LodLevel}-Stufe für ein Objekt basierend auf der Kameradistanz.
     *
     * @param worldCenter Weltposition des Objektmittelpunkts
     * @param eyePos      Weltposition der Kamera (Eye)
     * @param lodScale    Skalierungsfaktor für die Stufengrenzen (positiv)
     * @return gewählte {@link LodLevel}-Stufe
     */
    public static LodLevel select(Vec3 worldCenter, Vec3 eyePos, float lodScale) {
        float dx   = worldCenter.x - eyePos.x;
        float dy   = worldCenter.y - eyePos.y;
        float dz   = worldCenter.z - eyePos.z;
        float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        // Skaliert — kleinerer lodScale = aggressiverer Wechsel
        float scaledDist = (lodScale > 1e-4f) ? dist / lodScale : dist;

        for (LodLevel level : LodLevel.values()) {
            if (scaledDist <= level.maxDistance) return level;
        }
        return LodLevel.IMPOSTOR; // Sicherheitsfallback
    }
}
