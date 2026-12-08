package com.dan.rayphong.weather;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * <b>LightningBolt</b> — ein einzelner Blitz mit zackigem Pfad und Alpha-Fade.
 *
 * <h3>Darstellung</h3>
 * <ol>
 *   <li><b>Flash</b> — semi-transparenter weißer Rechteck-Overlay über den gesamten
 *       Framebuffer (simuliert den kurzen Erhellung des Himmels).</li>
 *   <li><b>Bolzen-Pfad</b> — Zacken-Linie vom oberen Bildbereich zu einem zufälligen
 *       Mittelpunkt; in normalisierten Bildschirmkoordinaten gespeichert.</li>
 *   <li><b>Kerne + Glühen</b> — Bolzen zuerst dick weiß-blau (Glühen), dann dünn
 *       reinweiß (Kern) gezeichnet.</li>
 * </ol>
 *
 * <h3>Lebenszyklus</h3>
 * <pre>
 *   Erzeugung: alpha=1.0, ttl=Gesamtdauer
 *   update(dt): alpha = ttl / totalTtl (lineares Ausblenden)
 *   wenn ttl ≤ 0: active=false
 * </pre>
 *
 * @author com.dan
 */
public final class LightningBolt {

    // ---- Waypoints (normalisiert 0..1 relativ zur Bildschirmgröße) ----------
    /** X-Koordinaten der Zacken-Wegpunkte. */
    private final float[] xs;
    /** Y-Koordinaten der Zacken-Wegpunkte. */
    private final float[] ys;

    // ---- Zustand ------------------------------------------------------------
    /** Aktuelle Alpha-Deckkraft (1.0 = voll, 0.0 = unsichtbar). */
    public float alpha;

    /** Verbleibende Blitz-Zeit (Sekunden). */
    public float ttl;

    /** Gesamtdauer des Blitzes (Sekunden). */
    private final float totalTtl;

    /** {@code true} solange der Blitz angezeigt wird. */
    public boolean active;

    // ---------------------------------------------------------------- Konstruktor

    private LightningBolt(float[] xs, float[] ys, float ttl) {
        this.xs       = xs;
        this.ys       = ys;
        this.ttl      = ttl;
        this.totalTtl = ttl;
        this.alpha    = 1.0f;
        this.active   = true;
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt einen zufälligen Blitz mit zackigem Pfad.
     *
     * @param rng      Zufallsgenerator
     * @param segments Anzahl Wegpunkte (typ. 8–14 → mehr Zacken)
     */
    public static LightningBolt generate(Random rng, int segments) {
        float startX = 0.15f + rng.nextFloat() * 0.70f; // irgendwo im oberen Bereich
        float endY   = 0.35f + rng.nextFloat() * 0.40f; // Endpunkt Bildschirm-Mitte bis unten

        float[] xs = new float[segments + 1];
        float[] ys = new float[segments + 1];

        float x = startX;
        float y = 0.02f;
        float yStep = (endY - y) / segments;

        xs[0] = x;
        ys[0] = y;

        for (int i = 1; i <= segments; i++) {
            // Gabelung bei 40% Chance an einem Zwischenpunkt — hier nur Haupt-Ast
            x += (rng.nextFloat() - 0.5f) * 0.10f;
            x = Math.max(0.03f, Math.min(0.97f, x));
            y += yStep + (rng.nextFloat() - 0.3f) * yStep * 0.4f; // leicht ungleichmäßig
            xs[i] = x;
            ys[i] = y;
        }

        // Blitzdauer: kurz (0.25–0.55 s)
        float ttl = 0.25f + rng.nextFloat() * 0.30f;
        return new LightningBolt(xs, ys, ttl);
    }

    // ---------------------------------------------------------------- Update

    /**
     * Aktualisiert den Blitz um einen Zeit-Schritt.
     *
     * @param dt Delta-Zeit (Sekunden)
     * @return {@code true} solange der Blitz noch sichtbar ist
     */
    public boolean update(float dt) {
        if (!active) return false;
        ttl -= dt;
        if (ttl <= 0f) {
            active = false;
            alpha  = 0f;
            return false;
        }
        alpha = ttl / totalTtl;  // lineares Ausblenden
        return true;
    }

    // ---------------------------------------------------------------- Rendering

    /**
     * Zeichnet den Blitz auf den Framebuffer.
     *
     * <p>Muss auf dem Render-Thread aufgerufen werden; sicher für {@link BufferedImage}.</p>
     *
     * @param img    Framebuffer
     * @param width  Breite des Framebuffers (Pixel)
     * @param height Höhe des Framebuffers (Pixel)
     */
    public void render(BufferedImage img, int width, int height) {
        if (!active || alpha <= 0f) return;

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // ---- 1. Flash-Overlay (kurzer Lichtschein) -------------------------
        float flashAlpha = alpha * 0.35f;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, flashAlpha));
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);

        // ---- 2. Glühen (breiter, hellblau-weißer Kern) ---------------------
        float boltAlpha = Math.min(1f, alpha * 1.4f);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, boltAlpha));
        g.setColor(new Color(0.75f, 0.85f, 1.00f));  // hellblau-weiß
        g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawPath(g, width, height);

        // ---- 3. Heller Kern (dünne weiße Linie) ----------------------------
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawPath(g, width, height);

        g.dispose();
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private void drawPath(Graphics2D g, int w, int h) {
        for (int i = 0; i < xs.length - 1; i++) {
            int x0 = (int)(xs[i]     * w);
            int y0 = (int)(ys[i]     * h);
            int x1 = (int)(xs[i + 1] * w);
            int y1 = (int)(ys[i + 1] * h);
            g.drawLine(x0, y0, x1, y1);
        }
    }
}
