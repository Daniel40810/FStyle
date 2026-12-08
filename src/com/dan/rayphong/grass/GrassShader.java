package com.dan.rayphong.grass;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>GrassShader</b> — Fragment-Shader für Grashalme.
 *
 * <h3>Shading-Algorithmus</h3>
 * <ol>
 *   <li><b>Höhen-Interpolation</b> — nutzt {@code uv.v} (0 = Wurzel, 1 = Spitze),
 *       um zwischen {@link GrassType#colorBase} und {@link GrassType#colorTip}
 *       zu interpolieren.</li>
 *   <li><b>Lambertisches Diffus-Licht</b> — summiert {@code max(0, N·L)}
 *       über alle übergebenen Lichtquellen (farbgewichtet).</li>
 *   <li><b>Ambient-Licht</b> — addiert einen konstanten Grundlichtwert.</li>
 * </ol>
 *
 * <h3>Normalen-Neigung</h3>
 * <p>Die vom {@link GrassFactory} erzeugten Normalen sind bereits um Y=0.5
 * nach oben geneigt, damit die Halme Diffuslicht von oben empfangen.
 * Horizontal würde kein Licht ankommen, da Sonne und Halm-Normale senkrecht
 * aufeinander stehen würden.</p>
 *
 * @author com.dan
 */
public final class GrassShader implements Rasterizer.FragmentShader {

    // ---- Typ-Farben (vorgerechnet als 0–1 float) ---------------------------------
    private final float baseR, baseG, baseB;
    private final float tipR,  tipG,  tipB;

    // ---- Beleuchtung -------------------------------------------------------------
    private final Vec3              eye;
    private final List<PointLight>  lights;
    private final float             ambR, ambG, ambB;
    private final float             ambientIntensity;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Grastyp (für Basis- und Spitzenfarbe)
     * @param eye              Kamera-Weltposition
     * @param lights           Liste der Punktlichtquellen
     * @param ambientColor     Ambiente Lichtfarbe
     * @param ambientIntensity Ambiente Licht-Intensität (0–1)
     */
    public GrassShader(GrassType type, Vec3 eye,
                       List<PointLight> lights,
                       Color ambientColor, float ambientIntensity) {
        this.eye              = eye;
        this.lights           = lights;
        this.ambientIntensity = ambientIntensity;

        this.baseR = type.colorBase.getRed()   / 255f;
        this.baseG = type.colorBase.getGreen() / 255f;
        this.baseB = type.colorBase.getBlue()  / 255f;

        this.tipR  = type.colorTip.getRed()    / 255f;
        this.tipG  = type.colorTip.getGreen()  / 255f;
        this.tipB  = type.colorTip.getBlue()   / 255f;

        this.ambR  = ambientColor.getRed()     / 255f;
        this.ambG  = ambientColor.getGreen()   / 255f;
        this.ambB  = ambientColor.getBlue()    / 255f;
    }

    // ---------------------------------------------------------------- FragmentShader

    /**
     * Fallback ohne UV-Koordinaten. Für diesen Fall wird die Halmitte
     * verwendet; der Rasterizer nutzt normalerweise die UV-Variante darunter.
     */
    @Override
    public int shade(Vec3 worldPos, Vec3 normal) {
        return shade(worldPos, normal, new Vec2(0f, 0.5f));
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 normal, Vec2 uv) {
        // 1. Höhen-interpolierte Farbe (uv.v = 0 Wurzel, 1 Spitze)
        float t  = Math.max(0f, Math.min(1f, uv.v));
        float mR = baseR + t * (tipR - baseR);
        float mG = baseG + t * (tipG - baseG);
        float mB = baseB + t * (tipB - baseB);

        // 2. Normale normalisieren
        Vec3 n = normal.normalize();

        // 3. Diffus-Licht akkumulieren (farbgewichtet)
        float diffR = 0f, diffG = 0f, diffB = 0f;
        for (PointLight light : lights) {
            Vec3 toLight = light.position.sub(worldPos);
            Vec3 L       = toLight.normalize();
            float ndotl  = n.dot(L);
            if (ndotl <= 0f) continue;

            float contrib = ndotl * light.intensity;
            diffR += contrib * (light.color.getRed()   / 255f);
            diffG += contrib * (light.color.getGreen() / 255f);
            diffB += contrib * (light.color.getBlue()  / 255f);
        }

        // 4. Ambient + Diffus → endgültige Lichtmenge
        float litR = Math.min(1f, ambR * ambientIntensity + diffR);
        float litG = Math.min(1f, ambG * ambientIntensity + diffG);
        float litB = Math.min(1f, ambB * ambientIntensity + diffB);

        // 5. Material × Licht
        int oR = clamp((int)(mR * litR * 255f));
        int oG = clamp((int)(mG * litG * 255f));
        int oB = clamp((int)(mB * litB * 255f));

        return 0xFF000000 | (oR << 16) | (oG << 8) | oB;
    }

    /** UV-Variante ohne Tangente — Gras benötigt kein Normal Mapping. */
    @Override
    public int shade(Vec3 worldPos, Vec3 normal, Vec2 uv, Vec3 worldTangent) {
        return shade(worldPos, normal, uv);
    }

    /** UV-Ableitungen werden für das einfache Gras-Material nicht benötigt. */
    @Override
    public int shade(Vec3 worldPos, Vec3 normal, Vec2 uv, Vec3 worldTangent,
                     Vec2 uvDx, Vec2 uvDy) {
        return shade(worldPos, normal, uv);
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
