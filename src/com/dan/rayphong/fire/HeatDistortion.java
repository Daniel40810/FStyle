package com.dan.rayphong.fire;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * <b>HeatDistortion</b> — Post-Process-Pass der Hitze-Verzerrung über einem Feuer.
 *
 * <h3>Algorithmus</h3>
 * <ol>
 *   <li>Feuerbasis und Flammenspitze werden in Bildschirmkoordinaten projiziert.</li>
 *   <li>Ein rechteckiger Wirkungsbereich (oberhalb + um das Feuer) wird bestimmt.</li>
 *   <li>Die Pixel dieses Bereichs werden in ein temporäres Array kopiert.</li>
 *   <li>Für jede Zeile im Bereich wird ein lateraler Versatz berechnet:<br>
 *       {@code dx = A · heatFraction² · sin(y·0.20 − t·6.0) + A·0.30·sin(y·0.35 − t·8.5 + 1.7)}</li>
 *   <li>Die Pixel werden mit dem berechneten Versatz aus dem Temporärpuffer gelesen
 *       und in den Framebuffer zurückgeschrieben. Hintergrundpixel (Z-Buffer = ∞)
 *       werden nicht verzerrt.</li>
 * </ol>
 *
 * <p>Der Effekt imitiert die Lichtbrechung durch aufsteigende heiße Luft (Thermik).</p>
 *
 * @author com.dan
 */
public final class HeatDistortion {

    private HeatDistortion() { }

    // ---------------------------------------------------------------- Haupt-API

    /**
     * Wendet den Hitze-Verzerrungspass auf den Framebuffer an.
     *
     * @param img          Framebuffer (wird direkt verändert)
     * @param zBuf         Z-Buffer (NDC-Z-Werte, selbe Größe wie img)
     * @param fireWorldPos Weltposition der Feuerbasis
     * @param flameHeight  Flammenhöhe in Welteinheiten
     * @param amplitude    Maximale Versatz-Amplitude in Pixeln
     * @param view         Kamera-View-Matrix
     * @param proj         Kamera-Projektions-Matrix
     * @param t            Simulations-Zeit (Sekunden)
     */
    public static void apply(BufferedImage img, float[] zBuf,
                             Vec3 fireWorldPos, float flameHeight,
                             float amplitude, Mat4 view, Mat4 proj,
                             float t) {
        if (amplitude < 0.5f) return;

        final int W = img.getWidth();
        final int H = img.getHeight();

        // ---- Feuerbasis + Spitze in Bildschirmkoordinaten projizieren ---------
        int[] baseScr = project(fireWorldPos, view, proj, W, H);
        Vec3  tipWorld = new Vec3(fireWorldPos.x,
                                  fireWorldPos.y + flameHeight,
                                  fireWorldPos.z);
        int[] tipScr  = project(tipWorld, view, proj, W, H);

        if (baseScr == null || tipScr == null) return;

        int sx = baseScr[0];    // X-Mitte des Feuers auf dem Bildschirm
        int sy = baseScr[1];    // Y-Basis (niedrige Y = höher am Bildschirm)
        int ty = tipScr[1];     // Y-Spitze (sollte < sy sein)

        int fireH = Math.abs(sy - ty);
        if (fireH < 2) return;

        // ---- Wirkungsbereich (oberhalb bis zur Basis) -------------------------
        int halfAmp     = (int)(amplitude + 2f);
        int effectTop   = Math.max(0,   Math.min(ty, sy) - fireH / 2);  // über Spitze
        int effectBot   = Math.min(H-1, Math.max(ty, sy));               // Basis
        int effectLeft  = Math.max(0,   sx - fireH - halfAmp - 4);
        int effectRight = Math.min(W-1, sx + fireH + halfAmp + 4);

        if (effectTop >= effectBot || effectLeft >= effectRight) return;

        int regW = effectRight - effectLeft + 1;
        int regH = effectBot   - effectTop  + 1;

        int[] pixels = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();

        // ---- Wirkungsbereich kopieren (Read-Snapshot) -------------------------
        int[] copy = new int[regW * regH];
        for (int ry = 0; ry < regH; ry++) {
            System.arraycopy(
                    pixels, (effectTop + ry) * W + effectLeft,
                    copy,   ry * regW,
                    regW);
        }

        // ---- Laterale Sinus-Verzerrung anwenden ------------------------------
        for (int ry = 0; ry < regH; ry++) {
            int   imgY        = effectTop + ry;
            // heatFraction: 1.0 oben (Flammenspitze), 0.0 unten (Basis)
            float heatFrac    = 1f - (float) ry / regH;
            float heatFrac2   = heatFrac * heatFrac; // quadratischer Abfall → sanfter

            // Haupt-Sinuswelle (steigt optisch nach oben → t negativ)
            float dxF = amplitude * heatFrac2 * (float) Math.sin(imgY * 0.20f - t * 6.0f);
            // Turbulenz-Harmonische
            float dxT = amplitude * 0.28f * heatFrac2 * (float) Math.sin(imgY * 0.37f - t * 9.2f + 1.9f);
            int   dx  = (int)(dxF + dxT);

            for (int rx = 0; rx < regW; rx++) {
                int srcX   = rx - dx;
                // Klemmen statt Wrapping
                if (srcX < 0)    srcX = 0;
                if (srcX >= regW) srcX = regW - 1;

                int pixIdx = imgY * W + effectLeft + rx;

                // Hintergrundpixel nicht verzerren (kein Z-Wert = Himmel)
                if (zBuf[pixIdx] >= Float.POSITIVE_INFINITY) {
                    pixels[pixIdx] = copy[ry * regW + rx]; // unverändert
                } else {
                    pixels[pixIdx] = copy[ry * regW + srcX]; // verzerrt
                }
            }
        }
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    /**
     * Projiziert einen Weltpunkt in Bildschirmkoordinaten.
     *
     * @return {@code int[]{sx, sy}} oder {@code null} wenn hinter der Kamera
     *         oder außerhalb des NDC-Würfels.
     */
    private static int[] project(Vec3 world, Mat4 view, Mat4 proj, int W, int H) {
        Vec4 viewHomog = view.transform(world, 1f);
        Vec3 viewPos   = viewHomog.toVec3PerspectiveDivide();
        if (-viewPos.z <= 0f) return null;  // hinter der Kamera

        Vec4  clip = proj.transform(viewPos, 1f);
        if (clip.w <= 0f) return null;

        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        // Sichtvolumen-Clamp (leicht erweitert, um Randeffekte zu vermeiden)
        if (ndcX < -1.2f || ndcX > 1.2f || ndcY < -1.2f || ndcY > 1.2f) return null;

        int sx = (int)((ndcX *  0.5f + 0.5f)        * W);
        int sy = (int)((1f - (ndcY * 0.5f + 0.5f))  * H);
        return new int[]{sx, sy};
    }
}
