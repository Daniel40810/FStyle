package com.dan.rayphong.weather;

import java.awt.image.BufferedImage;

/**
 * <b>FogRenderer</b> — Post-Process-Nebel-Pass für den RayPhong-Framebuffer.
 *
 * <h3>Algorithmus</h3>
 * <ol>
 *   <li>Für jeden Pixel wird der gespeicherte NDC-Z-Wert aus dem Z-Buffer gelesen.</li>
 *   <li>NDC-Z wird in eine <em>lineare</em> View-Tiefe (Meter) umgerechnet:<br>
 *       {@code depth = 2·near·far / (far + near − ndcZ·(far − near))}</li>
 *   <li>Exponentieller Nebel-Anteil:<br>
 *       {@code fogAmount = 1 − e^(−density · max(0, depth − startDepth))}</li>
 *   <li>Pixel-Farbe wird mit der Nebelfarbe gemischt:<br>
 *       {@code result = (1−fog)·pixel + fog·fogColor}</li>
 * </ol>
 *
 * <p>Hintergrund-Pixel (Z-Buffer = {@link Float#POSITIVE_INFINITY}) werden
 * übersprungen — der Himmel-Gradient wird nicht eingenebelt.</p>
 *
 * <p>Diese Operation ist der Performance-kritischste Schritt (O(W×H)).
 * Bei 900×600 sind das ~540 000 Iterationen pro Frame — mit Integer-Arithmetik
 * und direktem RGB-Buffer-Zugriff bleibt es akzeptabel schnell.</p>
 *
 * @author com.dan
 */
public final class FogRenderer {

    private FogRenderer() { }

    // ---------------------------------------------------------------- Haupt-API

    /**
     * Wendet den Nebel-Pass auf den Framebuffer an.
     *
     * @param img    Framebuffer (wird direkt verändert)
     * @param zBuf   Z-Buffer (NDC-Z-Werte, selbe Größe wie img)
     * @param fog    Nebel-Parameter
     * @param near   Kamera-Near-Clip-Abstand (m)
     * @param far    Kamera-Far-Clip-Abstand (m)
     */
    public static void apply(BufferedImage img,
                             float[]       zBuf,
                             FogParams     fog,
                             float         near,
                             float         far) {
        if (fog == null || !fog.isEnabled()) return;

        final int   W          = img.getWidth();
        final int   H          = img.getHeight();
        final float density    = fog.density;
        final float startDepth = fog.startDepth;
        final float nearFar2   = 2f * near * far;
        final float farPlusNear = far + near;
        final float farMinusNear = far - near;

        // Nebel-Farbe zerlegen (einmalig, außerhalb der Schleife)
        final int fR = fog.color.getRed();
        final int fG = fog.color.getGreen();
        final int fB = fog.color.getBlue();

        // Direkt auf int[]-Array des Rasters zugreifen für beste Performance
        int[] pixels = ((java.awt.image.DataBufferInt) img.getRaster().getDataBuffer()).getData();

        for (int i = 0, n = W * H; i < n; i++) {
            float ndcZ = zBuf[i];

            // Hintergrundpixel überspringen
            if (ndcZ >= Float.POSITIVE_INFINITY || ndcZ > 1.0f) continue;

            // NDC-Z → lineare Sichtweite (m)
            // Formel: depth = 2*near*far / (far+near - ndcZ*(far-near))
            float denom = farPlusNear - ndcZ * farMinusNear;
            if (denom < 1e-6f) continue;
            float depth = nearFar2 / denom;

            // Nebel-Einsatz erst ab startDepth
            float fogInput = depth - startDepth;
            if (fogInput <= 0f) continue;

            // Exponentieller Nebel: fogAmount ∈ [0, 1]
            float fogAmount = 1f - (float) Math.exp(-density * fogInput);
            if (fogAmount < 0.005f) continue;  // zu gering für sichtbaren Effekt

            // Pixel-Farbe lesen und mischen
            int  pix    = pixels[i];
            int  pR     = (pix >> 16) & 0xFF;
            int  pG     = (pix >>  8) & 0xFF;
            int  pB     =  pix        & 0xFF;
            float inv   = 1f - fogAmount;

            int oR = (int)(pR * inv + fR * fogAmount);
            int oG = (int)(pG * inv + fG * fogAmount);
            int oB = (int)(pB * inv + fB * fogAmount);

            pixels[i] = 0xFF000000
                    | (clamp(oR) << 16)
                    | (clamp(oG) <<  8)
                    |  clamp(oB);
        }
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
