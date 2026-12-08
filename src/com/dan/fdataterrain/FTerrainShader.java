package com.dan.fdataterrain;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.ShadowSource;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * Fragment-Shader der Geländeoberfläche: Phong-Beleuchtung mit <b>datenabhängiger</b>
 * Grundfarbe.
 *
 * <p>Ein {@link com.dan.rayphong.PhongShader} kommt hier nicht in Frage, weil dessen
 * Basisfarbe pro Material feststeht — das Gelände braucht sie aber pro Pixel aus der
 * Farbrampe. Die Beleuchtungsrechnung selbst folgt bewusst exakt der von {@code PhongShader}
 * (Ambient + Diffus + Phong-Specular je Punktlicht, Schattenfaktor mit neigungsabhängigem
 * Bias), damit ein Gelände neben anderen rayphong-Objekten konsistent aussieht.</p>
 *
 * <p>Die Zellposition kommt über die interpolierten UV-Koordinaten des Meshes
 * ({@code u = col/(cols-1)}, {@code v = row/(rows-1)}) — sie ist perspektivisch korrekt
 * interpoliert und damit für Gitterlinien und Hover-Highlight genauer als eine Rückrechnung
 * aus der Weltposition.</p>
 */
public final class FTerrainShader implements Rasterizer.FragmentShader {

    private final FTerrainField field;
    private final FTerrainColorRamp ramp;
    private final FTerrainColorMode colorMode;
    private final int solidRgb;
    private final int skirtRgb;
    private final float skirtTop;
    private final float skirtBottom;

    /**
     * Der Sockel wird mit einem Vielfachen des Umgebungslichts beleuchtet. Grund: seine
     * Flächen zeigen waagerecht nach außen bzw. nach unten und bekommen von zwei Punktlichtern
     * über der Szene fast keinen Diffusanteil ab — ohne diesen Ausgleich fällt der Sockel als
     * schwarzer Rahmen um die Landschaft aus, statt sie zu erden.
     */
    private static final float SKIRT_AMBIENT_BOOST = 2.6f;

    private final Vec3 cameraPos;
    private final List<PointLight> lights;
    private final List<? extends ShadowSource> shadowMaps;
    private final Color ambientColor;
    private final float ambientIntensity;

    private final float diffuseK;
    private final float specularK;
    private final float shininess;
    private final int specularRgb;

    private final boolean showGrid;
    private final int gridRgb;
    private final float gridWidth; // Linienbreite in Zellanteilen

    private final int hoverRow;
    private final int hoverCol;
    private final float hoverGlow;
    private final int hoverRgb;

    private final float rimIntensity;
    private final int rimRgb;

    FTerrainShader(Builder b) {
        this.field = b.field;
        this.ramp = b.ramp;
        this.colorMode = b.colorMode;
        this.solidRgb = rgb(b.solidColor);
        this.skirtRgb = rgb(b.skirtColor);
        this.skirtTop = b.skirtTop;
        this.skirtBottom = b.skirtBottom;
        this.cameraPos = b.cameraPos;
        this.lights = b.lights;
        this.shadowMaps = b.shadowMaps;
        this.ambientColor = b.ambientColor;
        this.ambientIntensity = b.ambientIntensity;
        this.diffuseK = b.diffuseK;
        this.specularK = b.specularK;
        this.shininess = b.shininess;
        this.specularRgb = rgb(b.specularColor);
        this.showGrid = b.showGrid;
        this.gridRgb = rgb(b.gridColor);
        this.gridWidth = b.gridWidth;
        this.hoverRow = b.hoverRow;
        this.hoverCol = b.hoverCol;
        this.hoverGlow = b.hoverGlow;
        this.hoverRgb = rgb(b.hoverColor);
        this.rimIntensity = b.rimIntensity;
        this.rimRgb = rgb(b.rimColor);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        return shade(worldPos, worldNormal, Vec2.ZERO);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
        boolean skirt = FTerrainField.isSkirt(uv);

        float baseR;
        float baseG;
        float baseB;
        float ambientK = 1f;
        if (skirt) {
            // Senkrechter Verlauf: oben an der Geländekante heller, zur Standfläche hin
            // dunkler. Ein einfarbiger Sockel wirkt wie ein ausgestanztes Loch.
            float h = skirtTop - skirtBottom;
            float gy = (h <= 1e-4f) ? 1f : (worldPos.y - skirtBottom) / h;
            if (gy < 0f) {
                gy = 0f;
            } else if (gy > 1f) {
                gy = 1f;
            }
            float k = 0.52f + 0.78f * gy;
            baseR = ((skirtRgb >> 16) & 0xFF) / 255f * k;
            baseG = ((skirtRgb >> 8) & 0xFF) / 255f * k;
            baseB = (skirtRgb & 0xFF) / 255f * k;
            ambientK = SKIRT_AMBIENT_BOOST;
        } else {
            float fc = uv.u * (field.getColumnCount() - 1);
            float fr = uv.v * (field.getRowCount() - 1);

            int rgb;
            if (colorMode == FTerrainColorMode.SOLID) {
                rgb = solidRgb;
            } else if (colorMode == FTerrainColorMode.SLOPE) {
                rgb = ramp.rgbAt(sampleSlope(fr, fc));
            } else {
                rgb = ramp.rgbAt(sampleHeight(fr, fc));
            }
            baseR = ((rgb >> 16) & 0xFF) / 255f;
            baseG = ((rgb >> 8) & 0xFF) / 255f;
            baseB = (rgb & 0xFF) / 255f;

            if (showGrid) {
                float edge = Math.max(edgeFactor(fc), edgeFactor(fr));
                if (edge > 0f) {
                    float gr = ((gridRgb >> 16) & 0xFF) / 255f;
                    float gg = ((gridRgb >> 8) & 0xFF) / 255f;
                    float gb = (gridRgb & 0xFF) / 255f;
                    baseR += (gr - baseR) * edge;
                    baseG += (gg - baseG) * edge;
                    baseB += (gb - baseB) * edge;
                }
            }

            if (hoverGlow > 0f && hoverRow >= 0 && hoverCol >= 0
                    && Math.round(fc) == hoverCol && Math.round(fr) == hoverRow) {
                float k = hoverGlow;
                float hr = ((hoverRgb >> 16) & 0xFF) / 255f;
                float hg = ((hoverRgb >> 8) & 0xFF) / 255f;
                float hb = (hoverRgb & 0xFF) / 255f;
                baseR += (hr - baseR) * k;
                baseG += (hg - baseG) * k;
                baseB += (hb - baseB) * k;
            }
        }

        Vec3 viewDir = cameraPos.sub(worldPos).normalize();

        float specR = ((specularRgb >> 16) & 0xFF) / 255f;
        float specG = ((specularRgb >> 8) & 0xFF) / 255f;
        float specB = (specularRgb & 0xFF) / 255f;

        float amb = ambientIntensity * ambientK;
        float r = baseR * (ambientColor.getRed() / 255f) * amb;
        float g = baseG * (ambientColor.getGreen() / 255f) * amb;
        float b = baseB * (ambientColor.getBlue() / 255f) * amb;

        for (int i = 0; i < lights.size(); i++) {
            PointLight light = lights.get(i);
            Vec3 toLight = light.position.sub(worldPos);
            float dist = toLight.length();
            if (dist < 1e-6f) {
                continue;
            }
            Vec3 lightDir = toLight.scale(1f / dist);

            float atten = light.attenuationAt(worldPos) * light.intensity;
            if (atten <= 0f) {
                continue;
            }

            float ndotl = worldNormal.dot(lightDir);
            if (ndotl <= 0f) {
                continue;
            }

            float shadowFactor = 1f;
            if (shadowMaps != null && i < shadowMaps.size() && shadowMaps.get(i) != null) {
                shadowFactor = shadowMaps.get(i).sampleShadowFactor(worldPos, ndotl, cameraPos);
            }
            if (shadowFactor <= 0f) {
                continue;
            }

            float lr = light.color.getRed() / 255f;
            float lg = light.color.getGreen() / 255f;
            float lb = light.color.getBlue() / 255f;

            float diff = diffuseK * ndotl * atten * shadowFactor;
            r += baseR * lr * diff;
            g += baseG * lg * diff;
            b += baseB * lb * diff;

            Vec3 reflectDir = lightDir.reflect(worldNormal);
            float rdotv = Math.max(0f, reflectDir.dot(viewDir));
            float spec = specularK * (float) Math.pow(rdotv, shininess) * atten * shadowFactor;
            r += specR * lr * spec;
            g += specG * lg * spec;
            b += specB * lb * spec;
        }

        // Fresnel-Rim: streifende Silhouetten bekommen einen Hauch Akzentfarbe — derselbe
        // Glas-Randglanz wie bei den übrigen F-Komponenten, hier rein additiv.
        if (rimIntensity > 0f) {
            float ndotv = Math.max(0f, worldNormal.dot(viewDir));
            float fres = (float) Math.pow(1f - ndotv, 3.0) * rimIntensity;
            r += ((rimRgb >> 16) & 0xFF) / 255f * fres;
            g += ((rimRgb >> 8) & 0xFF) / 255f * fres;
            b += (rimRgb & 0xFF) / 255f * fres;
        }

        return 0xFF000000 | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    /** Bilinear interpolierter Normwert an einer gebrochenen Zellposition. */
    private float sampleHeight(float fr, float fc) {
        int r0 = (int) fr;
        int c0 = (int) fc;
        float tr = fr - r0;
        float tc = fc - c0;
        float h00 = field.normalizedAt(r0, c0);
        float h01 = field.normalizedAt(r0, c0 + 1);
        float h10 = field.normalizedAt(r0 + 1, c0);
        float h11 = field.normalizedAt(r0 + 1, c0 + 1);
        float top = h00 + (h01 - h00) * tc;
        float bot = h10 + (h11 - h10) * tc;
        return top + (bot - top) * tr;
    }

    private float sampleSlope(float fr, float fc) {
        int r0 = (int) fr;
        int c0 = (int) fc;
        float tr = fr - r0;
        float tc = fc - c0;
        float s00 = field.slopeAt(r0, c0);
        float s01 = field.slopeAt(r0, c0 + 1);
        float s10 = field.slopeAt(r0 + 1, c0);
        float s11 = field.slopeAt(r0 + 1, c0 + 1);
        float top = s00 + (s01 - s00) * tc;
        float bot = s10 + (s11 - s10) * tc;
        return top + (bot - top) * tr;
    }

    /** 1.0 direkt auf einer Zellgrenze, 0.0 in Zellmitte — weich über {@code gridWidth}. */
    private float edgeFactor(float cellCoord) {
        float frac = cellCoord - (float) Math.floor(cellCoord);
        float d = Math.min(frac, 1f - frac);
        if (d >= gridWidth) {
            return 0f;
        }
        return 1f - d / gridWidth;
    }

    private static int rgb(Color c) {
        return (c == null) ? 0 : (c.getRGB() & 0xFFFFFF);
    }

    private static int clamp255(float v) {
        int i = (int) (v * 255f + 0.5f);
        if (i < 0) {
            return 0;
        }
        if (i > 255) {
            return 255;
        }
        return i;
    }

    // ---- Builder -------------------------------------------------------

    /**
     * Konfigurationsobjekt — der Shader wird pro Frame neu gebaut und hat entsprechend
     * viele Parameter; ein Builder hält die Aufrufstelle in {@link FDataTerrain} lesbar.
     */
    public static final class Builder {

        FTerrainField field;
        FTerrainColorRamp ramp = FTerrainColorRamp.of(FTerrainPalette.WINE_TEAL);
        FTerrainColorMode colorMode = FTerrainColorMode.HEIGHT;
        Color solidColor = new Color(0x6E, 0x8A, 0x93);
        Color skirtColor = new Color(0x18, 0x20, 0x28);
        float skirtTop = 0f;
        float skirtBottom = -0.35f;

        Vec3 cameraPos = Vec3.ZERO;
        List<PointLight> lights;
        List<? extends ShadowSource> shadowMaps;
        Color ambientColor = Color.WHITE;
        float ambientIntensity = 0.32f;

        float diffuseK = 0.9f;
        float specularK = 0.35f;
        float shininess = 42f;
        Color specularColor = Color.WHITE;

        boolean showGrid = false;
        Color gridColor = new Color(0x0B, 0x10, 0x16);
        float gridWidth = 0.06f;

        int hoverRow = -1;
        int hoverCol = -1;
        float hoverGlow = 0f;
        Color hoverColor = new Color(0xE8, 0xFF, 0xFC);

        float rimIntensity = 0.18f;
        Color rimColor = new Color(0x00, 0xB5, 0xAD);

        public Builder field(FTerrainField v) {
            this.field = v;
            return this;
        }

        public Builder ramp(FTerrainColorRamp v) {
            this.ramp = v;
            return this;
        }

        public Builder colorMode(FTerrainColorMode v) {
            this.colorMode = v;
            return this;
        }

        public Builder solidColor(Color v) {
            this.solidColor = v;
            return this;
        }

        /**
         * Sockelfarbe und senkrechte Ausdehnung des Sockels in Weltkoordinaten
         * ({@code top} = Geländeunterkante, {@code bottom} = Standfläche).
         */
        public Builder skirt(Color color, float top, float bottom) {
            this.skirtColor = color;
            this.skirtTop = top;
            this.skirtBottom = bottom;
            return this;
        }

        public Builder camera(Vec3 v) {
            this.cameraPos = v;
            return this;
        }

        public Builder lights(List<PointLight> v) {
            this.lights = v;
            return this;
        }

        public Builder shadowMaps(List<? extends ShadowSource> v) {
            this.shadowMaps = v;
            return this;
        }

        public Builder ambient(Color color, float intensity) {
            this.ambientColor = color;
            this.ambientIntensity = intensity;
            return this;
        }

        public Builder material(float diffuseK, float specularK, float shininess, Color specularColor) {
            this.diffuseK = diffuseK;
            this.specularK = specularK;
            this.shininess = shininess;
            this.specularColor = specularColor;
            return this;
        }

        public Builder grid(boolean show, Color color, float width) {
            this.showGrid = show;
            this.gridColor = color;
            this.gridWidth = Math.max(0.001f, width);
            return this;
        }

        public Builder hover(int row, int col, float glow, Color color) {
            this.hoverRow = row;
            this.hoverCol = col;
            this.hoverGlow = glow;
            this.hoverColor = color;
            return this;
        }

        public Builder rim(float intensity, Color color) {
            this.rimIntensity = intensity;
            this.rimColor = color;
            return this;
        }

        public FTerrainShader build() {
            if (lights == null) {
                lights = new java.util.ArrayList<PointLight>();
            }
            return new FTerrainShader(this);
        }
    }
}
