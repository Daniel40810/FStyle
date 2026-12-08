package com.dan.rayphong.particles;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import java.awt.image.BufferedImage;

/**
 * <b>ParticlesRenderer</b> — Software-Billboard-Renderer für {@link ParticleSystem}.
 *
 * <h3>Pipeline</h3>
 * <ol>
 *   <li>Weltposition des Partikels → View-Raum (Camera-View-Matrix)</li>
 *   <li>Clip-Raum (Projektionsmatrix) → NDC-Z für Tiefen-Test</li>
 *   <li>NDC X/Y → Pixel-Koordinaten im Framebuffer</li>
 *   <li>Billboard: Pixel-Quadrat mit Radius {@code pixRadius} um den Mittelpunkt</li>
 *   <li>Pro Billboard-Pixel: Tiefen-Test gegen den gemeinsamen Z-Buffer
 *       (selbes Format wie {@link com.dan.rayphong.Rasterizer}: NDC-Z = clip.z/clip.w,
 *       kleinere Werte = näher an der Kamera).</li>
 *   <li>Alpha-Blending: {@code dst = alpha*src + (1-alpha)*dst} im RGB-Kanal.
 *       Partikel schreiben <em>nicht</em> in den Z-Buffer — so bleibt die Tiefenordnung
 *       solider Geometrie erhalten, und überlappende Partikel blenden korrekt durch.</li>
 * </ol>
 *
 * <h3>Pixel-Radius-Formel</h3>
 * <pre>
 *   pixRadius = max(1, (int)( size * proj.m[5] / viewZ * height / 2 ))
 * </pre>
 * Dabei ist {@code proj.m[5] = 1/tan(fovY/2)} der vertikale Projektion-Skalierungsfaktor
 * und {@code viewZ = -viewPos.z} die positive Kamera-Distanz des Partikels.
 *
 * @author com.dan
 */
public final class ParticlesRenderer {

    /** Minimaler NDC-Z-Wert hinter dem Near-Clip (Partikel davor werden verworfen). */
    private static final float NEAR_NDC = -1.0f;
    /** Maximaler NDC-Z-Wert vor dem Far-Clip. */
    private static final float FAR_NDC  =  1.0f;

    private ParticlesRenderer() { }

    // ---------------------------------------------------------------- Haupt-API

    /**
     * Rendert alle aktiven Partikel des Systems in das Bild.
     *
     * @param system     Das zu rendernde Partikelsystem
     * @param eye        Kameraposition in Weltkoordinaten (für Back-face-Culling reserviert)
     * @param view       View-Matrix (Welt → View-Raum)
     * @param projection Projektionsmatrix (View → Clip-Raum)
     * @param img        Framebuffer (wird direkt beschrieben)
     * @param zBuffer    Gemeinsamer Tiefen-Buffer (NDC-Z, float[], selbe Größe wie img)
     */
    public static void render(
            ParticleSystem system,
            Vec3           eye,
            Mat4           view,
            Mat4           projection,
            BufferedImage  img,
            float[]        zBuffer) {

        final int   W   = img.getWidth();
        final int   H   = img.getHeight();
        // Vertikaler Projektions-Skalierungsfaktor (= 1/tan(fovY/2))
        final float projM5 = projection.m[5];

        for (Particle p : system.pool()) {
            if (!p.active) continue;

            // ----------------------------------------------------------
            // 1. Welt → View-Raum
            // ----------------------------------------------------------
            Vec3 worldPos = new Vec3(p.x, p.y, p.z);
            Vec4 viewClip = view.transform(worldPos, 1f);
            Vec3 viewPos  = viewClip.toVec3PerspectiveDivide();

            // Kamera schaut entlang -Z → viewZ > 0 bedeutet vor der Kamera
            float viewZ = -viewPos.z;
            if (viewZ < 0.1f) continue;  // Hinter oder zu nahe an der Kamera

            // ----------------------------------------------------------
            // 2. View → Clip → NDC
            // ----------------------------------------------------------
            Vec4 clip = projection.transform(viewPos, 1f);
            if (Math.abs(clip.w) < 1e-7f) continue;

            float ndcX = clip.x / clip.w;
            float ndcY = clip.y / clip.w;
            float ndcZ = clip.z / clip.w;

            if (ndcZ < NEAR_NDC || ndcZ > FAR_NDC) continue;  // Außerhalb Clip-Volumen

            // ----------------------------------------------------------
            // 3. NDC → Pixel-Koordinaten
            // ----------------------------------------------------------
            int cx = (int)((ndcX * 0.5f + 0.5f) * W);
            int cy = (int)((1f - (ndcY * 0.5f + 0.5f)) * H);  // Y-Achse gespiegelt

            // ----------------------------------------------------------
            // 4. Pixel-Radius
            // ----------------------------------------------------------
            int pixRadius = Math.max(1, (int)(p.size * projM5 / viewZ * H * 0.5f));

            // ----------------------------------------------------------
            // 5. Farbe + Alpha aus Lebens-Ratio
            // ----------------------------------------------------------
            int argb  = p.currentArgb();
            int alpha = (argb >> 24) & 0xFF;
            int srcR  = (argb >> 16) & 0xFF;
            int srcG  = (argb >>  8) & 0xFF;
            int srcB  =  argb        & 0xFF;

            if (alpha == 0) continue;  // Vollständig transparent → überspringen

            float alphaF   = alpha / 255f;
            float oneMinusA = 1f - alphaF;

            // ----------------------------------------------------------
            // 6. Billboard-Quadrat zeichnen
            // ----------------------------------------------------------
            int xMin = cx - pixRadius;
            int xMax = cx + pixRadius;
            int yMin = cy - pixRadius;
            int yMax = cy + pixRadius;

            // Bounds-Clip
            if (xMax < 0 || xMin >= W || yMax < 0 || yMin >= H) continue;
            xMin = Math.max(xMin, 0);
            xMax = Math.min(xMax, W - 1);
            yMin = Math.max(yMin, 0);
            yMax = Math.min(yMax, H - 1);

            for (int py = yMin; py <= yMax; py++) {
                for (int px = xMin; px <= xMax; px++) {
                    int zIdx = py * W + px;

                    // Tiefen-Test: ndcZ muss kleiner (= näher) als gespeicherter Wert sein
                    if (ndcZ >= zBuffer[zIdx]) continue;

                    // Alpha-Blending ohne Z-Buffer-Schreib (Partikel verdecken keine Geometrie)
                    if (alpha == 255) {
                        // Vollständig opak: direkt setzen
                        img.setRGB(px, py, 0xFF000000 | (srcR << 16) | (srcG << 8) | srcB);
                    } else {
                        // Semi-transparent: über-malen (src-over)
                        int dst    = img.getRGB(px, py);
                        int dstR   = (dst >> 16) & 0xFF;
                        int dstG   = (dst >>  8) & 0xFF;
                        int dstB   =  dst         & 0xFF;

                        int outR = (int)(srcR * alphaF + dstR * oneMinusA);
                        int outG = (int)(srcG * alphaF + dstG * oneMinusA);
                        int outB = (int)(srcB * alphaF + dstB * oneMinusA);

                        img.setRGB(px, py,
                                0xFF000000
                                | (clamp(outR) << 16)
                                | (clamp(outG) << 8)
                                |  clamp(outB));
                    }
                    // Partikel schreiben NICHT in den Z-Buffer —
                    // damit können dahinter liegende Partikel ebenfalls über solide
                    // Geometrie gemischt werden, ohne sie zu verdecken.
                }
            }
        }
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
