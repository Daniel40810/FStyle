package com.dan.finkfield;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Partikel- und Spur-Engine fuer {@link FInkField}.
 *
 * <p>Zwei Aufgaben, ein Zustandsbehaelter:</p>
 * <ul>
 *   <li><b>Placeholder-Zerfall:</b> {@link #dissolveText} rastert den Platzhaltertext
 *       in ein Offscreen-Bild, sammelt die deckenden Pixel und wandelt sie in
 *       aufsteigende Tintenpartikel um &ndash; der Text loest sich auf, statt
 *       einfach zu verschwinden.</li>
 *   <li><b>Caret-Leuchtspur:</b> {@link #addTrailDot} legt kurze, weich
 *       verblassende Leuchtbalken an den Positionen ab, die der Caret verlassen hat.</li>
 * </ul>
 *
 * <p>Die Engine haelt <b>keinen</b> eigenen Timer. {@link #update()} wird vom
 * 16&nbsp;ms-Timer der Komponente getickt und meldet ueber den Rueckgabewert,
 * ob noch Bewegung vorhanden ist.</p>
 *
 * @author com.dan
 */
public class FInkParticleSystem {

    /** Obergrenze gleichzeitig lebender Partikel &ndash; schuetzt die Framerate. */
    public static final int MAX_PARTICLES = 1400;

    // =========================================================================
    //  Interne Datentypen
    // =========================================================================

    /** Ein einzelnes Tintenkorn des zerfallenden Platzhalters. */
    private static final class Particle {
        float x, y;
        float vx, vy;
        float size;
        float alpha;
        float fade;
        Color color;
    }

    /** Ein verblassender Leuchtbalken an einer verlassenen Caret-Position. */
    private static final class TrailDot {
        float x, y, height, width;
        float alpha;
        float fade;
        Color color;
    }

    // =========================================================================
    //  Zustand
    // =========================================================================

    private final List<Particle> particles = new ArrayList<Particle>();
    private final List<TrailDot> trail = new ArrayList<TrailDot>();
    private final Random rnd = new Random();

    /** Auftrieb pro Frame (negativ = Tinte steigt im Glas nach oben). */
    private float buoyancy = -0.030f;
    /** Zufaellige Seitwaertsbewegung pro Frame (Turbulenz im Glas). */
    private float turbulence = 0.070f;
    /** Luft-/Fluessigkeitswiderstand pro Frame. */
    private float drag = 0.982f;
    /** Rasterschritt beim Abtasten des Platzhaltertextes in Pixeln. */
    private int sampleStep = 2;
    /** Maximale Anzahl gleichzeitig sichtbarer Spurpunkte. */
    private int maxTrailDots = 30;

    // =========================================================================
    //  Placeholder-Zerfall
    // =========================================================================

    /**
     * Loest einen Text in Partikel auf.
     *
     * @param text       der zu zerfallende Text
     * @param font       Schrift, in der er gezeichnet war
     * @param originX    linke Kante des Textes in Komponentenkoordinaten
     * @param baselineY  Grundlinie des Textes in Komponentenkoordinaten
     * @param color      Grundfarbe der Partikel
     * @param energy     Streuenergie, 0.5 = traeges Zerfliessen, 2.0 = Explosion
     */
    public void dissolveText(String text, Font font, float originX, float baselineY,
                             Color color, float energy) {
        if (text == null || text.isEmpty() || font == null || color == null) {
            return;
        }

        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        pg.setFont(font);
        FontMetrics fm = pg.getFontMetrics();
        int textWidth = fm.stringWidth(text);
        int ascent = fm.getAscent();
        int descent = fm.getDescent();
        pg.dispose();

        if (textWidth <= 0) {
            return;
        }

        final int pad = 2;
        int iw = textWidth + pad * 2;
        int ih = ascent + descent + pad * 2;
        if (iw <= 0 || ih <= 0 || iw > 4000 || ih > 400) {
            return;
        }

        BufferedImage img = new BufferedImage(iw, ih, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(font);
        g.setColor(Color.WHITE);
        g.drawString(text, pad, ascent + pad);
        g.dispose();

        // Rasterschritt so waehlen, dass MAX_PARTICLES nicht gesprengt wird.
        int step = Math.max(1, sampleStep);
        while ((iw / step) * (ih / step) > MAX_PARTICLES && step < 8) {
            step++;
        }

        float cx = iw / 2f;
        float e = energy <= 0f ? 1f : energy;

        for (int y = 0; y < ih; y += step) {
            for (int x = 0; x < iw; x += step) {
                int a = (img.getRGB(x, y) >>> 24);
                if (a < 70) {
                    continue;
                }
                if (particles.size() >= MAX_PARTICLES) {
                    return;
                }

                Particle p = new Particle();
                p.x = originX - pad + x;
                p.y = baselineY - ascent - pad + y;

                // Auseinanderdriften: nach aussen, leicht nach oben, mit Rauschen.
                float outward = (x - cx) / Math.max(1f, cx);
                p.vx = (outward * 0.45f + (rnd.nextFloat() - 0.5f) * 0.55f) * e;
                p.vy = (-0.30f - rnd.nextFloat() * 0.45f) * e;

                p.size = 1.2f + rnd.nextFloat() * 1.5f;
                p.alpha = 0.75f + rnd.nextFloat() * 0.25f;
                p.fade = 0.011f + rnd.nextFloat() * 0.012f;
                p.color = jitter(color, 26);

                particles.add(p);
            }
        }
    }

    // =========================================================================
    //  Caret-Leuchtspur
    // =========================================================================

    /**
     * Legt einen Leuchtbalken an einer verlassenen Caret-Position ab.
     *
     * @param x      Mitte des Balkens
     * @param y      Oberkante
     * @param height Hoehe des Caret
     * @param color  Leuchtfarbe
     * @param fade   Alpha-Abbau pro Frame (typ. 0.05&ndash;0.12)
     */
    public void addTrailDot(float x, float y, float height, Color color, float fade) {
        if (color == null || height <= 0f) {
            return;
        }
        TrailDot d = new TrailDot();
        d.x = x;
        d.y = y;
        d.height = height;
        d.width = 2.4f;
        d.alpha = 1f;
        d.fade = fade <= 0f ? 0.08f : fade;
        d.color = color;
        trail.add(d);

        while (trail.size() > maxTrailDots) {
            trail.remove(0);
        }
    }

    // =========================================================================
    //  Animation
    // =========================================================================

    /**
     * Schreibt Partikel und Spur um einen Frame fort.
     *
     * @return {@code true}, solange noch etwas zu animieren ist
     */
    public boolean update() {
        for (Iterator<Particle> it = particles.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.vx += (rnd.nextFloat() - 0.5f) * turbulence;
            p.vy += buoyancy + (rnd.nextFloat() - 0.5f) * turbulence * 0.6f;
            p.vx *= drag;
            p.vy *= drag;
            p.x += p.vx;
            p.y += p.vy;
            p.size += 0.012f;
            p.alpha -= p.fade;
            if (p.alpha <= 0f) {
                it.remove();
            }
        }

        for (Iterator<TrailDot> it = trail.iterator(); it.hasNext(); ) {
            TrailDot d = it.next();
            d.alpha -= d.fade;
            d.width += 0.05f;
            if (d.alpha <= 0f) {
                it.remove();
            }
        }

        return isActive();
    }

    /** {@code true}, wenn Partikel oder Spurpunkte leben. */
    public boolean isActive() {
        return !particles.isEmpty() || !trail.isEmpty();
    }

    /** Anzahl lebender Partikel (fuer Tests und Diagnose). */
    public int getParticleCount() { return particles.size(); }

    /** Anzahl lebender Spurpunkte (fuer Tests und Diagnose). */
    public int getTrailCount() { return trail.size(); }

    /** Loescht alles &ndash; z.&nbsp;B. wenn Animationen abgeschaltet werden. */
    public void clear() {
        particles.clear();
        trail.clear();
    }

    // =========================================================================
    //  Painting
    // =========================================================================

    /** Malt die Caret-Leuchtspur (gehoert hinter den Text). */
    public void paintTrail(Graphics2D g2) {
        if (trail.isEmpty()) {
            return;
        }
        Object oldAA = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (int i = 0; i < trail.size(); i++) {
            TrailDot d = trail.get(i);
            float a = clamp01(d.alpha);

            // Weicher Halo in drei Lagen, dann der Kern.
            for (int layer = 3; layer >= 1; layer--) {
                float spread = layer * 2.0f;
                int alpha = (int) (34 * a / layer);
                if (alpha <= 0) {
                    continue;
                }
                g2.setColor(withAlpha(d.color, alpha));
                g2.fill(new RoundRectangle2D.Float(
                        d.x - d.width / 2f - spread, d.y - spread,
                        d.width + spread * 2f, d.height + spread * 2f,
                        d.width + spread, d.width + spread));
            }
            g2.setColor(withAlpha(d.color, (int) (150 * a)));
            g2.fill(new RoundRectangle2D.Float(
                    d.x - d.width / 2f, d.y, d.width, d.height, d.width, d.width));
        }

        if (oldAA != null) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
        }
    }

    /** Malt die zerfallenden Platzhalter-Partikel (gehoert ueber den Text). */
    public void paintParticles(Graphics2D g2) {
        if (particles.isEmpty()) {
            return;
        }
        Object oldAA = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Ellipse2D.Float dot = new Ellipse2D.Float();
        for (int i = 0; i < particles.size(); i++) {
            Particle p = particles.get(i);
            float a = clamp01(p.alpha);
            g2.setColor(withAlpha(p.color, (int) (210 * a)));
            dot.setFrame(p.x - p.size / 2f, p.y - p.size / 2f, p.size, p.size);
            g2.fill(dot);
        }

        if (oldAA != null) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
        }
    }

    // =========================================================================
    //  JavaBean-Properties
    // =========================================================================

    public float getBuoyancy() { return buoyancy; }
    public void setBuoyancy(float v) { this.buoyancy = v; }

    public float getTurbulence() { return turbulence; }
    public void setTurbulence(float v) { this.turbulence = Math.max(0f, v); }

    public float getDrag() { return drag; }
    public void setDrag(float v) { this.drag = Math.max(0.90f, Math.min(1f, v)); }

    public int getSampleStep() { return sampleStep; }
    public void setSampleStep(int s) { this.sampleStep = Math.max(1, Math.min(8, s)); }

    public int getMaxTrailDots() { return maxTrailDots; }
    public void setMaxTrailDots(int n) { this.maxTrailDots = Math.max(0, Math.min(200, n)); }

    // =========================================================================
    //  Utilities
    // =========================================================================

    private Color jitter(Color c, int amount) {
        if (amount <= 0) {
            return c;
        }
        int d = rnd.nextInt(amount * 2 + 1) - amount;
        return new Color(
                clampByte(c.getRed() + d),
                clampByte(c.getGreen() + d),
                clampByte(c.getBlue() + d));
    }

    private static Color withAlpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), clampByte(a));
    }

    private static int clampByte(int v) { return v < 0 ? 0 : (v > 255 ? 255 : v); }

    private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
