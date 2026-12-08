package com.dan.fplanetary;

import com.dan.rayphong.ShadowSource;
import com.dan.rayphong.Vec3;

/**
 * Analytischer Schattenwerfer für Kugelszenen: statt einer Shadow Map wird pro Fragment ein
 * Strahl zum Licht gegen alle Planetenkugeln getestet (Ray-Sphere-Occlusion).
 *
 * <p>Grund: Die "Sonne" von {@link FPlanetaryData} sitzt als Punktlicht im Zentrum und
 * beleuchtet in <em>alle</em> Richtungen. Eine einzelne {@link com.dan.rayphong.ShadowMap}
 * deckt nur einen Frustum-Ausschnitt ab, ein Cube-Setup bräuchte sechs Depth-Passes pro Frame.
 * Für reine Kugelgeometrie ist der geschlossene Schnitttest exakter, allokationsfrei und
 * deutlich billiger — und liefert über die Abstand-zur-Achse-Kennlinie zusätzlich eine
 * weiche Halbschatten-Kante.</p>
 *
 * <p>Instanzen sind unveränderlich und werden pro Frame neu gebaut.</p>
 */
public final class FSphereShadowSource implements ShadowSource {

    private final Vec3 lightPos;
    private final float[] cx;
    private final float[] cy;
    private final float[] cz;
    private final float[] radius;
    private final float softness;

    /**
     * @param lightPos Position der Lichtquelle (Zentrum der Szene)
     * @param centers  Kugelmittelpunkte
     * @param radii    zugehörige Radien (gleiche Länge wie {@code centers})
     * @param softness relative Halbschattenbreite, 0 = harte Kante, typ. 0.06–0.20
     */
    public FSphereShadowSource(Vec3 lightPos, Vec3[] centers, float[] radii, float softness) {
        this.lightPos = lightPos;
        int n = centers.length;
        this.cx = new float[n];
        this.cy = new float[n];
        this.cz = new float[n];
        this.radius = new float[n];
        for (int i = 0; i < n; i++) {
            cx[i] = centers[i].x;
            cy[i] = centers[i].y;
            cz[i] = centers[i].z;
            radius[i] = radii[i];
        }
        this.softness = softness < 0f ? 0f : (softness > 0.9f ? 0.9f : softness);
    }

    @Override
    public float sampleShadowFactor(Vec3 worldPos, float ndotl, Vec3 cameraPos) {
        float dx = lightPos.x - worldPos.x;
        float dy = lightPos.y - worldPos.y;
        float dz = lightPos.z - worldPos.z;
        float distToLight = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distToLight < 1e-6f) {
            return 1f;
        }
        float inv = 1f / distToLight;
        dx *= inv;
        dy *= inv;
        dz *= inv;

        float factor = 1f;

        for (int i = 0; i < radius.length; i++) {
            float r = radius[i];
            if (r <= 0f) {
                continue;
            }

            float ox = worldPos.x - cx[i];
            float oy = worldPos.y - cy[i];
            float oz = worldPos.z - cz[i];

            float ooDot = ox * ox + oy * oy + oz * oz;

            // Eigene Oberfläche überspringen: der Punkt liegt (fast) exakt auf dieser Kugel.
            float distToCenter = (float) Math.sqrt(ooDot);
            if (Math.abs(distToCenter - r) < r * 2e-3f + 1e-4f) {
                continue;
            }

            // Projektion des Kugelmittelpunkts auf den Lichtstrahl
            float b = ox * dx + oy * dy + oz * dz;
            float tClosest = -b;
            if (tClosest <= 0f || tClosest >= distToLight) {
                continue; // Kugel liegt hinter dem Punkt oder hinter dem Licht
            }

            float axisDistSq = ooDot - b * b;
            if (axisDistSq < 0f) {
                axisDistSq = 0f;
            }
            float axisDist = (float) Math.sqrt(axisDistSq);

            float inner = r * (1f - softness);
            float outer = r * (1f + softness);
            if (axisDist >= outer) {
                continue; // kein Treffer, auch kein Halbschatten
            }

            float occl;
            if (axisDist <= inner || outer - inner < 1e-6f) {
                occl = 1f; // Kernschatten
            } else {
                float t = (axisDist - inner) / (outer - inner); // 0..1
                occl = 1f - (t * t * (3f - 2f * t)); // smoothstep-Abfall
            }

            float f = 1f - occl;
            if (f < factor) {
                factor = f;
            }
            if (factor <= 0f) {
                return 0f;
            }
        }
        return factor;
    }
}
