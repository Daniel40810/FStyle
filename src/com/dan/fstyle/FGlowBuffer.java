package com.dan.fstyle;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;

/**
 * Wiederverwendbarer Zeichenpuffer mit <b>additivem</b> Blending &mdash; das
 * Leuchtmedium der F-Bibliothek.
 *
 * <p>Tausende halbtransparente Kreise einzeln über {@code Graphics2D} zu malen
 * ist zu langsam: jeder Aufruf durchläuft die Rasterisierungs-Pipeline. Dieser
 * Puffer greift stattdessen direkt auf das {@code int[]}-Raster eines
 * {@link BufferedImage#TYPE_INT_ARGB_PRE} zu und addiert die Beiträge selbst.</p>
 *
 * <p>Das Format ist bewusst <b>premultipliziert</b>: dort sind die Farbkanäle
 * bereits mit dem Alpha verrechnet, wodurch schlichtes Aufaddieren genau der
 * physikalischen Überlagerung von Lichtquellen entspricht. In
 * nicht-premultipliziertem ARGB wäre dieselbe Addition falsch.</p>
 *
 * <p>Beachte beim Testen: {@link BufferedImage#getRGB(int, int)} rechnet die
 * Premultiplikation wieder heraus. Wer die interne Invariante prüfen will, muss
 * das Raster über {@link BufferedImage#getRaster()} lesen.</p>
 *
 * <p>Diese Klasse liegt bewusst in {@code com.dan.fstyle} statt in einer
 * Komponentenfamilie: sie ist reine Render-Infrastruktur ohne Abhängigkeiten und
 * wird von mehreren Familien genutzt (u.&nbsp;a. {@code fparticlegauge} und
 * {@code fconstellationtree}).</p>
 *
 * <p>Nicht threadsicher &mdash; für den EDT gedacht.</p>
 *
 * @author com.dan
 */
public final class FGlowBuffer {

    private BufferedImage image;
    private int[] data;
    private int width;
    private int height;

    /** Zählt die seit dem letzten {@link #clear()} gesetzten Splats. */
    private int splats;

    public FGlowBuffer() { }

    public FGlowBuffer(int w, int h) {
        resize(w, h);
    }

    /**
     * Stellt sicher, dass der Puffer genau {@code w × h} groß ist.
     * Bei gleicher Größe passiert nichts (keine Neuallokation pro Frame).
     */
    public void resize(int w, int h) {
        int nw = Math.max(1, w);
        int nh = Math.max(1, h);
        if (image != null && width == nw && height == nh) return;
        width = nw;
        height = nh;
        image = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB_PRE);
        data = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    }

    /** Setzt den Puffer vollständig auf transparent zurück. */
    public void clear() {
        if (data != null) Arrays.fill(data, 0);
        splats = 0;
    }

    public int getWidth()  { return width; }
    public int getHeight() { return height; }
    public int getSplatCount() { return splats; }

    /** Der zugrundeliegende Puffer &mdash; nicht verändern. */
    public BufferedImage getImage() { return image; }

    /**
     * Addiert eine leuchtende Scheibe mit quadratischem Helligkeitsabfall.
     *
     * @param cx        Mittelpunkt x
     * @param cy        Mittelpunkt y
     * @param radius    Radius in Pixeln; darunter wird nichts gezeichnet
     * @param r         Rotanteil 0..255
     * @param g         Grünanteil 0..255
     * @param b         Blauanteil 0..255
     * @param intensity Helligkeit 0..1 in der Mitte
     */
    public void addDisc(double cx, double cy, double radius,
                        int r, int g, int b, double intensity) {
        if (data == null || radius <= 0.2 || intensity <= 0.004) return;

        int x0 = (int) Math.floor(cx - radius);
        int x1 = (int) Math.ceil(cx + radius);
        int y0 = (int) Math.floor(cy - radius);
        int y1 = (int) Math.ceil(cy + radius);

        if (x1 < 0 || y1 < 0 || x0 >= width || y0 >= height) return;
        if (x0 < 0) x0 = 0;
        if (y0 < 0) y0 = 0;
        if (x1 > width - 1) x1 = width - 1;
        if (y1 > height - 1) y1 = height - 1;

        final double r2 = radius * radius;
        final double inv = 1.0 / r2;

        for (int py = y0; py <= y1; py++) {
            double dy = py + 0.5 - cy;
            double dy2 = dy * dy;
            if (dy2 > r2) continue;
            int row = py * width;
            for (int px = x0; px <= x1; px++) {
                double dx = px + 0.5 - cx;
                double d2 = dx * dx + dy2;
                if (d2 > r2) continue;

                double f = 1.0 - d2 * inv;
                double w = f * f * intensity;          // quadratischer Abfall
                if (w <= 0.004) continue;

                int idx = row + px;
                int p = data[idx];

                int na = (p >>> 24) + (int) (255.0 * w);
                int nr = ((p >> 16) & 0xFF) + (int) (r * w);
                int ng = ((p >> 8) & 0xFF) + (int) (g * w);
                int nb = (p & 0xFF) + (int) (b * w);

                if (na > 255) na = 255;
                if (nr > 255) nr = 255;
                if (ng > 255) ng = 255;
                if (nb > 255) nb = 255;

                // Premultipliziert: Farbkanal darf das Alpha nie übersteigen
                if (nr > na) nr = na;
                if (ng > na) ng = na;
                if (nb > na) nb = na;

                data[idx] = (na << 24) | (nr << 16) | (ng << 8) | nb;
            }
        }
        splats++;
    }

    /** Zeichnet den Puffer mit voller Deckkraft an die Position (0,0). */
    public void drawTo(Graphics2D g2) {
        if (image != null) g2.drawImage(image, 0, 0, null);
    }
}
