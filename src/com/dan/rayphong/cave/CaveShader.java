package com.dan.rayphong.cave;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>CaveShader</b> — tiefenbasierter {@link Rasterizer.FragmentShader}
 * f&uuml;r H&ouml;hlen-Innenr&auml;ume.
 *
 * <p>Im Gegensatz zum {@link com.dan.rayphong.mountain.MountainShader}, der
 * H&ouml;henzonen nutzt, arbeitet dieser Shader mit <em>Tiefe</em> (Abstand
 * zum Eingang entlang der Tunnelachse) und <em>Fl&auml;chentyp</em>
 * (Wand / Boden / Decke), bestimmt &uuml;ber die Normalen-Richtung.</p>
 *
 * <h3>Besonderheiten</h3>
 * <ul>
 *   <li><b>Tiefenverdunklung</b> — je tiefer im Tunnel, desto dunkler.
 *       Simuliert nachlassendes Tageslicht.</li>
 *   <li><b>Feuchtigkeits-Glanz</b> — {@link CaveType#dampness} verst&auml;rkt
 *       den Specular-Anteil f&uuml;r nasse W&auml;nde.</li>
 *   <li><b>Mineral-Adern</b> — {@link CaveType#mineralTint} wird &uuml;ber
 *       ein Sine-Muster eingeblendet.</li>
 *   <li><b>Zonen-Farbe</b> — Boden, Wand und Decke erhalten jeweils eine
 *       eigene Grundfarbe aus dem {@link CaveType}.</li>
 * </ul>
 *
 * @author com.dan
 */
public final class CaveShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Normalen-Y-Schwelle: &uuml;ber diesem Wert gilt ein Pixel als Boden. */
    private static final float FLOOR_THRESHOLD   = 0.70f;

    /** Normalen-Y-Schwelle: unter diesem negativen Wert gilt als Decke. */
    private static final float CEILING_THRESHOLD = -0.50f;

    /** Breite der Smoothstep-&Uuml;berg&auml;nge zwischen Zonen. */
    private static final float ZONE_BLEND        = 0.15f;

    /** Mineral-Adern-Intensit&auml;t. */
    private static final float MINERAL_STRENGTH  = 0.22f;

    /** Tiefe, ab der maximale Verdunklung einsetzt (normiert 0–1). */
    private static final float DARK_DEPTH_FULL   = 0.85f;

    /** Restlicht in tiefster Stelle (0 = pechschwarz, 1 = kein Effekt). */
    private static final float MIN_DEPTH_LIGHT   = 0.18f;

    // ---------------------------------------------------------------- Felder

    private final CaveType type;
    private final float    entranceZ;    // Z des Eingangs (+length/2)
    private final float    endZ;         // Z des Endes (−length/2)
    private final float    length;
    private final Vec3     cameraPos;
    private final List<PointLight> lights;
    private final Color    ambientColor;
    private final float    ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] wallRGB;
    private final float[] floorRGB;
    private final float[] ceilingRGB;
    private final float[] mineralRGB;

    // Phong-Koeffizienten (Basis aus CaveType, Specular wird mit dampness skaliert)
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             H&ouml;hlentyp
     * @param caveLength       Tunnell&auml;nge in Welt-Einheiten
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public CaveShader(CaveType type, float caveLength,
                      Vec3 cameraPos, List<PointLight> lights,
                      Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.length           = caveLength;
        this.entranceZ        = caveLength / 2f;
        this.endZ             = -caveLength / 2f;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.wallRGB    = rgb(type.wallColor);
        this.floorRGB   = rgb(type.floorColor);
        this.ceilingRGB = rgb(type.ceilingColor);
        this.mineralRGB = rgb(type.mineralTint);

        this.ambientK  = type.ambientK;
        this.diffuseK  = type.diffuseK;
        // Specular wird mit Feuchtigkeit verst&auml;rkt: Basis + dampness * 0.25
        this.specularK = type.specularK + type.dampness * 0.25f;
        this.shininess = type.shininess + type.dampness * 40f;
    }

    // ---------------------------------------------------------------- FragmentShader

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        Vec3 N = worldNormal.normalize();

        // ---- Normierte Tiefe: 0 = Eingang, 1 = hinteres Ende ----
        float depth = clamp01((entranceZ - worldPos.z) / (length + 1e-6f));

        // ---- Fl&auml;chentyp bestimmen (Boden / Decke / Wand) ----
        float[] baseCol = surfaceColor(N, worldPos, depth);

        // ---- Mineral-Adern einblenden ----
        float mineralMask = mineralPattern(worldPos);
        baseCol[0] = lerp(baseCol[0], mineralRGB[0], mineralMask * MINERAL_STRENGTH);
        baseCol[1] = lerp(baseCol[1], mineralRGB[1], mineralMask * MINERAL_STRENGTH);
        baseCol[2] = lerp(baseCol[2], mineralRGB[2], mineralMask * MINERAL_STRENGTH);

        // ---- Tiefenverdunklung ----
        float depthLight = lerp(1f, MIN_DEPTH_LIGHT,
                smoothstep(0f, DARK_DEPTH_FULL, depth));
        baseCol[0] *= depthLight;
        baseCol[1] *= depthLight;
        baseCol[2] *= depthLight;

        // ---- Phong-Beleuchtung ----
        Vec3 V = cameraPos.sub(worldPos).normalize();

        // Ambient
        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = baseCol[0] * ambientK * aR;
        float gOut = baseCol[1] * ambientK * aG;
        float bOut = baseCol[2] * ambientK * aB;

        // Pro Licht: Diffus + Specular
        for (int li = 0, ln = lights.size(); li < ln; li++) {
            PointLight light = lights.get(li);
            Vec3 L = light.position.sub(worldPos).normalize();
            float att = light.attenuationAt(worldPos);

            float lR = light.color.getRed()   / 255f * light.intensity * att;
            float lG = light.color.getGreen() / 255f * light.intensity * att;
            float lB = light.color.getBlue()  / 255f * light.intensity * att;

            // Lambert
            float NdotL = Math.max(0f, N.dot(L));
            rOut += baseCol[0] * diffuseK * NdotL * lR;
            gOut += baseCol[1] * diffuseK * NdotL * lG;
            bOut += baseCol[2] * diffuseK * NdotL * lB;

            // Blinn-Phong Specular
            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * (float) Math.pow(NdotH, shininess);
                rOut += spec * lR;
                gOut += spec * lG;
                bOut += spec * lB;
            }
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Fl&auml;chentyp

    /**
     * Bestimmt die Basisfarbe anhand der Normalen-Richtung.
     * <ul>
     *   <li>N.y &gt; {@code FLOOR_THRESHOLD} → Boden</li>
     *   <li>N.y &lt; {@code CEILING_THRESHOLD} → Decke</li>
     *   <li>sonst → Wand</li>
     * </ul>
     * Sanfte &Uuml;berg&auml;nge via Smoothstep.
     */
    private float[] surfaceColor(Vec3 N, Vec3 pos, float depth) {
        // Boden-Anteil
        float floorBlend = smoothstep(FLOOR_THRESHOLD - ZONE_BLEND,
                                      FLOOR_THRESHOLD + ZONE_BLEND, N.y);
        // Decken-Anteil (N.y negativ → invertieren)
        float ceilBlend = smoothstep(CEILING_THRESHOLD + ZONE_BLEND,
                                     CEILING_THRESHOLD - ZONE_BLEND, N.y);

        // Start: Wandfarbe
        float r = wallRGB[0];
        float g = wallRGB[1];
        float b = wallRGB[2];

        // Boden einblenden
        r = lerp(r, floorRGB[0], floorBlend);
        g = lerp(g, floorRGB[1], floorBlend);
        b = lerp(b, floorRGB[2], floorBlend);

        // Decke einblenden
        r = lerp(r, ceilingRGB[0], ceilBlend);
        g = lerp(g, ceilingRGB[1], ceilBlend);
        b = lerp(b, ceilingRGB[2], ceilBlend);

        return new float[]{ r, g, b };
    }

    // ---------------------------------------------------------------- Mineral-Muster

    /**
     * Sine-basiertes Ader-Muster f&uuml;r Mineral-Verkrustung.
     * Gibt einen Wert 0–1 zur&uuml;ck (0 = kein Mineral, 1 = voll).
     */
    private float mineralPattern(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 2.3f + p.y * 1.7f + p.z * 0.9f);
        float v2 = (float) Math.sin(p.x * 0.8f - p.y * 3.1f + p.z * 2.2f);
        float v3 = (float) Math.cos(p.x * 1.5f + p.z * 2.8f);
        // Kombination → schmale Adern durch Schwellenwert
        float combined = v1 * 0.5f + v2 * 0.3f + v3 * 0.2f;
        // Scharf auf schmale B&auml;nder begrenzen
        return smoothstep(0.55f, 0.75f, combined);
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static float[] rgb(Color c) {
        return new float[]{
                c.getRed()   / 255f,
                c.getGreen() / 255f,
                c.getBlue()  / 255f
        };
    }

    private static float smoothstep(float edge0, float edge1, float x) {
        float t = clamp01((x - edge0) / (edge1 - edge0 + 1e-6f));
        return t * t * (3f - 2f * t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static int clamp255(float v) {
        int i = (int)(v * 255f);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }
}
