package com.dan.rayphong.grass;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

/**
 * <b>GrassAnimator</b> — animiert einen {@link GrassField}-Mesh durch
 * windgetriebene Halmwiegebewegung.
 *
 * <h3>Animation</h3>
 * <p>Pro Frame werden nur die <em>Spitzen-Vertices</em> (windWeight &gt; 0)
 * horizontal versetzt; Wurzel-Vertices (windWeight = 0) bleiben fixiert.
 * Normals, UVs und Faces werden direkt aus dem Rest-Mesh übernommen —
 * es werden keine Arrays neu alloziert.</p>
 *
 * <h3>Wind-Formel</h3>
 * <pre>
 *   flexibility = 1 − stiffness
 *   wave  = sin(t · 2.2 + phaseOffset)
 *   wave2 = sin(t · 4.7 + phaseOffset · 1.3) · 0.25   ← Turbulenz-Harmonische
 *   disp  = windStrength · flexibility · (wave + wave2) · windWeight
 *           · height · heightScale · 0.30
 *   dx = cos(windDirRad) · disp
 *   dz = sin(windDirRad) · disp
 * </pre>
 *
 * @author com.dan
 */
public final class GrassAnimator {

    private GrassAnimator() { }

    // ---------------------------------------------------------------- Haupt-API

    /**
     * Erzeugt einen animierten Mesh für den aktuellen Simulations-Zeitpunkt.
     *
     * <p>Nur die {@link GrassField#windWeights windgewichteten} Vertices werden
     * verschoben. Normals, UVs und Faces kommen unverändert aus dem Rest-Mesh.</p>
     *
     * @param field        Grasfeld (Halme + Rest-Mesh + Wind-Gewichte)
     * @param windDirDeg   Windrichtung in Grad (meteorologisch → Blasrichtung)
     * @param windStrength Wind-Stärke (0 = still, 1 = stark)
     * @param t            Simulations-Zeit in Sekunden
     * @return Neuer Mesh mit aktualisierten Vertex-Positionen
     */
    public static Mesh animate(GrassField field, float windDirDeg,
                                float windStrength, float t) {
        final Mesh   rest = field.restMesh;
        final int    N    = rest.positions.length;

        Vec3[] positions = new Vec3[N];

        // Normalen, UVs und Faces bleiben unverändert — Referenzen teilen
        final Vec3[] normals = rest.normals;
        final Vec2[] uvs     = rest.uvs;
        final int[]  faces   = rest.faces;

        // Wind-Richtungs-Vektor (Einheitsvektor in der XZ-Ebene)
        final float windRad = (float) Math.toRadians(windDirDeg);
        final float wdx     = (float) Math.cos(windRad);
        final float wdz     = (float) Math.sin(windRad);

        for (int i = 0; i < N; i++) {
            final float ww = field.windWeights[i];

            // Wurzel-Vertex: unverändert übernehmen
            if (ww == 0f) {
                positions[i] = rest.positions[i];
                continue;
            }

            final int       bladeIdx    = field.vertexBlade[i];
            final GrassBlade blade      = field.blades.get(bladeIdx);
            final float      flexibility = 1.0f - blade.type.stiffness;

            // Haupt-Sinuswelle + Turbulenz-Harmonische
            final float wave  = (float) Math.sin(t * 2.2f + blade.phaseOffset);
            final float wave2 = (float) Math.sin(t * 4.7f + blade.phaseOffset * 1.3f) * 0.25f;

            // Versatz in Windrichtung (skaliert nach Halmhöhe für realistische Amplitude)
            final float disp = windStrength * flexibility * (wave + wave2) * ww
                             * blade.type.height * blade.heightScale * 0.30f;

            final Vec3 rp = rest.positions[i];
            positions[i] = new Vec3(rp.x + wdx * disp,
                                    rp.y,
                                    rp.z + wdz * disp);
        }

        return new Mesh(positions, normals, uvs, faces);
    }
}
