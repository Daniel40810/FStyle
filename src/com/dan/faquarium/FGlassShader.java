package com.dan.faquarium;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * Fragment-Shader fuer die Glaswaende des Beckens — Phong-Spiegelung plus Fresnel.
 *
 * <p>Kein {@code PhongShader}-Nachbau aus Bequemlichkeit, sondern aus drei fachlichen
 * Gruenden, die Glas von einer opaken Oberflaeche unterscheiden:</p>
 * <ul>
 *   <li><b>Zweiseitig.</b> Die Normale wird zur Kamera gedreht. Ohne das waeren die von
 *       innen gesehenen Rueckwaende falsch beleuchtet (Licht kaeme "von hinten durchs Glas").</li>
 *   <li><b>Fresnel steuert die Deckkraft.</b> Bei streifendem Blickwinkel wird Glas
 *       spiegelnd und undurchsichtig, frontal betrachtet fast unsichtbar. Genau dieser
 *       Effekt macht aus vier grauen Rechtecken einen wahrnehmbaren Glaskasten. Der
 *       Alpha-Wert im Rueckgabewert transportiert das zum {@link FAlphaRasterizer}.</li>
 *   <li><b>Kaum Diffusanteil.</b> Glas streut fast nicht; die Helligkeit kommt aus
 *       Spiegel-Highlights und einer leichten Eigenfarbe (Wasserton).</li>
 * </ul>
 */
public class FGlassShader implements Rasterizer.FragmentShader {

    private final Color tint;
    private final Color specularColor;
    private final Vec3 cameraPos;
    private final List<PointLight> lights;
    private final float shininess;
    private final float baseAlpha;
    private final float fresnelPower;
    private float edgeWidth = 0.035f;
    private float edgeStrength = 0.9f;

    /**
     * @param tint          Eigenfarbe des Glases (leicht tuerkiser Wasserton wirkt am besten)
     * @param specularColor Farbe der Lichtreflexe, typischerweise ein helles Weiss
     * @param baseAlpha     Deckkraft bei frontalem Blick (0.05 .. 0.25 ist ein guter Bereich)
     * @param fresnelPower  Haerte des Randglanzes; 2..4 wirkt wie echtes Fensterglas
     */
    public FGlassShader(Color tint, Color specularColor, Vec3 cameraPos, List<PointLight> lights,
                         float shininess, float baseAlpha, float fresnelPower) {
        this.tint = tint;
        this.specularColor = specularColor;
        this.cameraPos = cameraPos;
        this.lights = lights;
        this.shininess = shininess;
        this.baseAlpha = baseAlpha;
        this.fresnelPower = fresnelPower;
    }

    /**
     * Breite der hellen Scheibenkante in UV-Einheiten (0 = keine Kante).
     *
     * <p>Ohne diese Kante bleibt ein Aquarium optisch unlesbar: eine frontal betrachtete
     * Glasscheibe hat physikalisch korrekt fast keinen Fresnel-Anteil und verschwindet
     * damit vollstaendig. Sichtbar sind an einem echten Becken die Kanten — Glasdicke und
     * Silikonnaht. Genau die wird hier nachgebildet.</p>
     */
    public void setEdge(float edgeWidth, float edgeStrength) {
        this.edgeWidth = Math.max(0f, edgeWidth);
        this.edgeStrength = Math.max(0f, edgeStrength);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        return shade(worldPos, worldNormal, Vec2.ZERO);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
        Vec3 viewDir = cameraPos.sub(worldPos).normalize();

        // Zweiseitige Beleuchtung: Normale immer zur Kamera drehen.
        Vec3 n = worldNormal;
        if (n.dot(viewDir) < 0f) {
            n = n.negate();
        }

        float ndotv = Math.max(0f, n.dot(viewDir));
        // Schlick-artige Fresnel-Naeherung: frontal fast durchsichtig, streifend spiegelnd.
        float fresnel = (float) Math.pow(1f - ndotv, fresnelPower);

        float r = tint.getRed() * (0.35f + 0.65f * fresnel);
        float g = tint.getGreen() * (0.35f + 0.65f * fresnel);
        float b = tint.getBlue() * (0.35f + 0.65f * fresnel);

        float specTotal = 0f;
        if (lights != null) {
            for (int i = 0; i < lights.size(); i++) {
                PointLight light = lights.get(i);
                Vec3 lightDir = light.position.sub(worldPos).normalize();
                Vec3 halfVec = lightDir.add(viewDir).normalize();
                float spec = (float) Math.pow(Math.max(0f, n.dot(halfVec)), shininess);
                if (spec <= 0f) {
                    continue;
                }
                float atten = light.attenuationAt(worldPos) * light.intensity;
                // Der Glanz wird begrenzt: eine Glasscheibe darf einen Lichtreflex zeigen,
                // aber kein deckend weisses Feld werden — sonst kippt der Glaskasten
                // optisch in eine Milchglasplatte.
                float k = Math.min(0.75f, spec * atten);
                specTotal += k;
                r += specularColor.getRed() * k * (light.color.getRed() / 255f);
                g += specularColor.getGreen() * k * (light.color.getGreen() / 255f);
                b += specularColor.getBlue() * k * (light.color.getBlue() / 255f);
            }
        }

        // Kanten der Scheibe (siehe setEdge).
        float edge = 0f;
        if (edgeWidth > 0f) {
            float du = Math.min(uv.u, 1f - uv.u);
            float dv = Math.min(uv.v, 1f - uv.v);
            float d = Math.min(du, dv);
            if (d < edgeWidth) {
                float t = 1f - d / edgeWidth;
                edge = t * t * edgeStrength;
            }
            r += (255f - r) * edge * 0.55f;
            g += (255f - g) * edge * 0.55f;
            b += (255f - b) * edge * 0.55f;
        }

        // Deckkraft waechst mit dem Fresnel-Term, den Reflexen und den Kanten: ein
        // Glanzlicht auf der Scheibe muss auch dann sichtbar bleiben, wenn das Glas an
        // dieser Stelle sonst fast durchsichtig ist.
        float alpha = baseAlpha
                + (1f - baseAlpha) * Math.min(1f, fresnel * 0.8f + specTotal * 0.55f + edge * 0.85f);

        return (to8(alpha * 255f) << 24) | (to8(r) << 16) | (to8(g) << 8) | to8(b);
    }

    private static int to8(float v) {
        int i = (int) (v + 0.5f);
        if (i < 0) {
            return 0;
        }
        if (i > 255) {
            return 255;
        }
        return i;
    }
}
