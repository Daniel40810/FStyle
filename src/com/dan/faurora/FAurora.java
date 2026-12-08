package com.dan.faurora;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.*;

/**
 * FAurora — animiertes Nordlicht-Panel im F-Style (Laboratory Dark Look).
 * <p>
 * Mehrere halbtransparente Lichtvorhänge wehen über einen sternenklaren
 * Nachthimmel. Die Vorhänge bestehen aus überlagerten Sinuswellen und werden
 * per Alpha-Compositing zu leuchtenden Schleiern geschichtet. Sterne funkeln,
 * gelegentlich zieht eine Sternschnuppe vorbei, und ein Horizontschimmer sowie
 * dessen Spiegelung runden die Szene ab.
 * <p>
 * <b>Interaktion:</b> Mausbewegung erzeugt „Sonnenwind" — die Vorhänge werden
 * in Bewegungsrichtung ausgelenkt und leuchten kurz heller. Klick lässt eine
 * Sternschnuppe starten.
 * <p>
 * Alle Grafiken sind programmatisch gemalt (keine Bild-Assets).
 * Ein einziger 16&nbsp;ms-{@link javax.swing.Timer} treibt die gesamte Animation.
 * Zielkompatibilität: Java&nbsp;8 ({@code --release 8}).
 *
 * @author com.dan
 */
public class FAurora extends JComponent {

    // ── Bean-Properties ─────────────────────────────────────────────────
    private FAuroraPreset preset      = FAuroraPreset.LABORATORY_DARK;
    private int     bandCount         = 4;
    private int     starCount         = 90;
    private float   intensity         = 1.0f;     // globale Leuchtkraft 0..2
    private float   windResponse      = 1.0f;     // Stärke der Maus-Reaktion 0..2
    private float   weaveSpeed        = 1.0f;     // Wehgeschwindigkeit 0..3
    private boolean starsEnabled      = true;
    private boolean shootingStars     = true;
    private boolean reflectionEnabled = true;     // Horizont-Spiegelung
    private boolean animated          = true;
    private float   horizonGlow       = 1.0f;     // Stärke des Horizontschimmers 0..2

    // ── Interne Animations-Zustände ─────────────────────────────────────
    private final Random rng = new Random();
    private final List<FAuroraBand> bands = new ArrayList<FAuroraBand>();
    private final List<Star> stars = new ArrayList<Star>();
    private final List<ShootingStar> shooters = new ArrayList<ShootingStar>();

    private Timer timer;
    private long  tick = 0;

    // Wind (aus Mausbewegung abgeleitet)
    private float wind = 0f;            // aktueller Wind
    private float windTarget = 0f;      // Ziel-Wind (aus Mausgeschwindigkeit)
    private int   lastMouseX = -1;
    private long  lastMouseTime = 0;

    // Horizont-Puls
    private float horizonPulse = 0.5f;
    private float horizonPulseTarget = 1f;

    // Gecachte Größe für Star-Regeneration
    private int cachedW = -1, cachedH = -1;

    // ── Konstruktor ─────────────────────────────────────────────────────

    /** Erstellt ein FAurora-Panel mit Standard-Einstellungen. */
    public FAurora() {
        setOpaque(true);
        setPreferredSize(new Dimension(600, 400));

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e)   { onMouseMove(e.getX()); }
            @Override public void mouseDragged(MouseEvent e) { onMouseMove(e.getX()); }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { spawnShootingStar(); }
        });

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { step(); }
        });
        timer.setCoalesce(true);

        rebuildBands();
        if (animated) {
            timer.start();
        }
    }

    // ── Aufbau der Szene ────────────────────────────────────────────────

    private void rebuildBands() {
        bands.clear();
        for (int i = 0; i < bandCount; i++) {
            bands.add(createBand(i));
        }
    }

    private FAuroraBand createBand(int index) {
        FAuroraBand b = new FAuroraBand();
        b.color = preset.getBandColor(index);
        // Bänder über die Breite verteilen, leicht versetzt
        b.centerX     = 0.2f + 0.6f * (index / Math.max(1f, bandCount - 1f))
                        + (rng.nextFloat() - 0.5f) * 0.15f;
        b.width       = 0.35f + rng.nextFloat() * 0.35f;
        b.height      = 0.45f + rng.nextFloat() * 0.30f;
        b.topOffset   = 0.05f + rng.nextFloat() * 0.15f;
        b.phase       = rng.nextFloat() * 6.28f;
        b.phaseSpeed  = (0.010f + rng.nextFloat() * 0.020f);
        b.phase2      = rng.nextFloat() * 6.28f;
        b.phase2Speed = (0.006f + rng.nextFloat() * 0.014f);
        b.frequency   = 1.5f + rng.nextFloat() * 2.0f;
        b.amplitude   = 0.06f + rng.nextFloat() * 0.10f;
        b.brightness  = 0.5f + rng.nextFloat() * 0.4f;
        b.brightnessTarget = 0.6f + rng.nextFloat() * 0.4f;
        return b;
    }

    private void rebuildStars(int w, int h) {
        stars.clear();
        for (int i = 0; i < starCount; i++) {
            Star s = new Star();
            s.x = rng.nextFloat() * w;
            // Sterne bevorzugt im oberen Himmelsbereich
            s.y = rng.nextFloat() * h * 0.7f;
            s.baseSize = 0.6f + rng.nextFloat() * 1.8f;
            s.twinklePhase = rng.nextFloat() * 6.28f;
            s.twinkleSpeed = 0.02f + rng.nextFloat() * 0.06f;
            stars.add(s);
        }
        cachedW = w;
        cachedH = h;
    }

    // ── Mausbewegung → Wind ─────────────────────────────────────────────

    private void onMouseMove(int mx) {
        long now = System.currentTimeMillis();
        if (lastMouseX >= 0 && now > lastMouseTime) {
            float dx = mx - lastMouseX;
            float dt = Math.max(1, now - lastMouseTime);
            float velocity = dx / dt;   // px/ms
            windTarget = Math.max(-1.2f, Math.min(1.2f, velocity * 0.9f)) * windResponse;
        }
        lastMouseX = mx;
        lastMouseTime = now;
    }

    // ── Animations-Schritt ──────────────────────────────────────────────

    private void step() {
        tick++;

        // Wind weich nachführen, dann zur Ruhe abklingen
        wind += (windTarget - wind) * 0.12f;
        windTarget *= 0.92f;

        // Horizontschimmer pulsieren
        horizonPulse += (horizonPulseTarget - horizonPulse) * 0.03f;
        if (Math.abs(horizonPulse - horizonPulseTarget) < 0.02f) {
            horizonPulseTarget = 0.55f + rng.nextFloat() * 0.45f;
        }

        // Bänder weben
        float ws = weaveSpeed;
        for (FAuroraBand b : bands) {
            b.phase  += b.phaseSpeed  * ws;
            b.phase2 += b.phase2Speed * ws;
            // sanftes Helligkeits-Pulsieren
            b.brightness += (b.brightnessTarget - b.brightness) * 0.02f;
            if (Math.abs(b.brightness - b.brightnessTarget) < 0.03f) {
                b.brightnessTarget = 0.45f + rng.nextFloat() * 0.55f;
            }
            // Wind-Böe hebt die Helligkeit kurz an
            float gust = Math.min(0.4f, Math.abs(wind) * 0.5f);
            b.brightness = Math.min(1f, b.brightness + gust * 0.05f);
        }

        // Sterne funkeln
        if (starsEnabled) {
            for (Star s : stars) {
                s.twinklePhase += s.twinkleSpeed;
            }
        }

        // Sternschnuppen bewegen + gelegentlich spawnen
        if (shootingStars && rng.nextFloat() < 0.004f && shooters.size() < 3) {
            spawnShootingStar();
        }
        Iterator<ShootingStar> it = shooters.iterator();
        while (it.hasNext()) {
            ShootingStar sh = it.next();
            sh.x += sh.vx;
            sh.y += sh.vy;
            sh.life -= 0.012f;
            if (sh.life <= 0) it.remove();
        }

        repaint();
    }

    private void spawnShootingStar() {
        if (!shootingStars) return;
        int w = getWidth() > 0 ? getWidth() : 600;
        int h = getHeight() > 0 ? getHeight() : 400;
        ShootingStar sh = new ShootingStar();
        sh.x = rng.nextFloat() * w * 0.8f;
        sh.y = rng.nextFloat() * h * 0.3f;
        float speed = 6f + rng.nextFloat() * 5f;
        float angle = (float) (Math.PI * (0.15f + rng.nextFloat() * 0.2f)); // nach unten-rechts
        sh.vx = (float) (Math.cos(angle) * speed);
        sh.vy = (float) (Math.sin(angle) * speed);
        sh.life = 1.0f;
        sh.length = 40 + rng.nextFloat() * 50;
        shooters.add(sh);
    }

    // ── Painting ────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,      RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int w = getWidth();
        int h = getHeight();

        if (w != cachedW || h != cachedH || stars.isEmpty()) {
            rebuildStars(w, h);
        }

        drawSky(g2, w, h);                    // 1. Himmelsverlauf
        if (starsEnabled) drawStars(g2, w, h); // 2. Sterne
        drawShootingStars(g2, w, h);           // 3. Sternschnuppen
        drawHorizonGlow(g2, w, h);             // 4. Horizontschimmer
        drawAuroraBands(g2, w, h, false);      // 5. Vorhänge
        if (reflectionEnabled) {
            drawReflection(g2, w, h);          // 6. Spiegelung am Boden
        }
        drawVignette(g2, w, h);                // 7. Vignette

        g2.dispose();
    }

    // 1. Himmelsverlauf (oben dunkel → Horizont etwas heller)
    private void drawSky(Graphics2D g2, int w, int h) {
        GradientPaint sky = new GradientPaint(
            0, 0,               preset.getSkyTop(),
            0, h * 0.85f,       preset.getSkyHorizon());
        g2.setPaint(sky);
        g2.fillRect(0, 0, w, h);
    }

    // 2. Funkelnde Sterne
    private void drawStars(Graphics2D g2, int w, int h) {
        Color star = preset.getStarColor();
        for (Star s : stars) {
            float tw = 0.5f + 0.5f * (float) Math.sin(s.twinklePhase);
            int alpha = (int) (tw * 200 * intensity);
            if (alpha < 8) continue;
            float size = s.baseSize * (0.7f + tw * 0.5f);

            // Kern
            g2.setColor(new Color(star.getRed(), star.getGreen(), star.getBlue(),
                    Math.min(255, alpha)));
            g2.fill(new Ellipse2D.Float(s.x - size / 2, s.y - size / 2, size, size));

            // Kleiner Halo bei helleren Sternen
            if (s.baseSize > 1.4f && tw > 0.6f) {
                int haloA = (int) (alpha * 0.25f);
                g2.setColor(new Color(star.getRed(), star.getGreen(), star.getBlue(), haloA));
                float hs = size * 3f;
                g2.fill(new Ellipse2D.Float(s.x - hs / 2, s.y - hs / 2, hs, hs));
            }
        }
    }

    // 3. Sternschnuppen mit leuchtendem Schweif
    private void drawShootingStars(Graphics2D g2, int w, int h) {
        Color star = preset.getStarColor();
        for (ShootingStar sh : shooters) {
            float len = sh.length;
            float nx = sh.vx, ny = sh.vy;
            float norm = (float) Math.sqrt(nx * nx + ny * ny);
            if (norm < 0.001f) continue;
            nx /= norm; ny /= norm;

            float tailX = sh.x - nx * len;
            float tailY = sh.y - ny * len;

            // Schweif als Gradient (Kopf hell → Schweif transparent)
            GradientPaint tail = new GradientPaint(
                sh.x, sh.y,   new Color(star.getRed(), star.getGreen(), star.getBlue(),
                                        (int) (220 * sh.life)),
                tailX, tailY, new Color(star.getRed(), star.getGreen(), star.getBlue(), 0));
            g2.setPaint(tail);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(tailX, tailY, sh.x, sh.y));

            // heller Kopf
            g2.setColor(new Color(255, 255, 255, (int) (240 * sh.life)));
            float head = 3f;
            g2.fill(new Ellipse2D.Float(sh.x - head / 2, sh.y - head / 2, head, head));
        }
    }

    // 4. Horizontschimmer (breiter, weicher Lichtsaum unten)
    private void drawHorizonGlow(Graphics2D g2, int w, int h) {
        if (horizonGlow <= 0f) return;
        float glowY = h * 0.72f;
        float glowH = h * 0.4f;
        Color base = brightestBandColor();
        int peak = (int) (70 * horizonGlow * horizonPulse * intensity);
        peak = Math.max(0, Math.min(255, peak));

        GradientPaint glow = new GradientPaint(
            0, glowY,         new Color(base.getRed(), base.getGreen(), base.getBlue(), 0),
            0, glowY + glowH, new Color(base.getRed(), base.getGreen(), base.getBlue(), peak));
        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER));
        g2.setPaint(glow);
        g2.fillRect(0, (int) glowY, w, (int) (glowH + 2));
        g2.setComposite(old);
    }

    // 5. Die Aurora-Vorhänge (Additiv-artiges Compositing)
    private void drawAuroraBands(Graphics2D g2, int w, int h, boolean mirrored) {
        Composite oldComp = g2.getComposite();

        for (FAuroraBand b : bands) {
            Shape curtain = buildCurtainShape(b, w, h);

            // Vertikaler Farbverlauf innerhalb des Vorhangs:
            // oben ausgeblendet → Mitte intensiv → unten weich auslaufend
            float topY = h * b.topOffset;
            float botY = topY + h * b.height;

            int baseAlpha = (int) (b.brightness * 150 * intensity);
            baseAlpha = Math.max(0, Math.min(230, baseAlpha));

            Color c = b.color;
            float[] fractions = { 0.0f, 0.25f, 0.6f, 1.0f };
            Color[] colors = {
                new Color(c.getRed(), c.getGreen(), c.getBlue(), 0),
                new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (baseAlpha * 0.9f)),
                new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (baseAlpha * 0.55f)),
                new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)
            };
            LinearGradientPaint lgp = new LinearGradientPaint(
                new Point2D.Float(0, topY), new Point2D.Float(0, botY),
                fractions, colors);

            // Grundschleier des Vorhangs (weiches Leuchten)
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
            g2.setPaint(lgp);
            g2.fill(curtain);

            // Vertikale „Strahlen" — das unverkennbare Aurora-Merkmal.
            // Innerhalb der Vorhang-Silhouette werden dünne, unterschiedlich
            // helle Lichtsäulen gezeichnet, die zum Rand hin ausfransen.
            drawBandRays(g2, b, w, h, baseAlpha);

            // heller „Kamm" an der Oberkante des Vorhangs
            drawBandCrest(g2, b, w, h);
        }

        g2.setComposite(oldComp);
    }

    /** Baut die wehende Vorhang-Form aus zwei welligen Seitenkanten. */
    private Shape buildCurtainShape(FAuroraBand b, int w, int h) {
        float cx = b.centerX * w;
        float halfW = (b.width * w) / 2f;
        float topY = h * b.topOffset;
        float bandH = h * b.height;

        int steps = 40;
        Path2D path = new Path2D.Float();

        // Linke Kante (oben → unten)
        for (int i = 0; i <= steps; i++) {
            float v = (float) i / steps;
            float y = topY + v * bandH;
            float swayX = b.sway(v, wind) * w;
            // Vorhang wird nach unten hin schmaler/breiter „atmend"
            float breath = 1f + 0.15f * (float) Math.sin(b.phase2 + v * 3);
            float x = cx + swayX - halfW * breath;
            if (i == 0) path.moveTo(x, y);
            else        path.lineTo(x, y);
        }
        // Rechte Kante (unten → oben)
        for (int i = steps; i >= 0; i--) {
            float v = (float) i / steps;
            float y = topY + v * bandH;
            float swayX = b.sway(v, wind) * w;
            float breath = 1f + 0.15f * (float) Math.sin(b.phase2 + v * 3);
            float x = cx + swayX + halfW * breath;
            path.lineTo(x, y);
        }
        path.closePath();
        return path;
    }

    /**
     * Vertikale Lichtstrahlen innerhalb des Vorhangs.
     * Erzeugt die charakteristische „Vorhangfalten"-Struktur echter Polarlichter:
     * schmale, unterschiedlich helle Säulen, oben schwach, zur Mitte hell,
     * unten ausfransend. Auf die Vorhang-Silhouette geclippt.
     */
    private void drawBandRays(Graphics2D g2, FAuroraBand b, int w, int h, int baseAlpha) {
        Shape curtain = buildCurtainShape(b, w, h);
        Shape oldClip = g2.getClip();
        g2.clip(curtain);

        float cx = b.centerX * w;
        float halfW = (b.width * w) / 2f;
        float topY = h * b.topOffset;
        float bandH = h * b.height;
        Color c = b.color;

        // Anzahl Strahlen skaliert mit Vorhangbreite
        int rayCount = Math.max(6, (int) (b.width * w / 12f));
        for (int i = 0; i < rayCount; i++) {
            float u = (i + 0.5f) / rayCount;          // 0..1 über die Breite
            // pseudo-zufällige, aber stabile Helligkeit je Strahl, zeitlich moduliert
            float noise = 0.5f + 0.5f * (float) Math.sin(u * 27.3 + b.phase * 1.7 + i);
            float rayBright = 0.35f + 0.65f * noise;
            int rayAlpha = (int) (baseAlpha * rayBright * 0.5f);
            if (rayAlpha < 4) continue;

            // Strahl folgt der Wehbewegung wie die Kontur
            Path2D ray = new Path2D.Float();
            int steps = 24;
            boolean started = false;
            for (int s = 0; s <= steps; s++) {
                float v = (float) s / steps;
                float y = topY + v * bandH;
                float swayX = b.sway(v, wind) * w;
                float x = cx + swayX - halfW + u * (2 * halfW);
                if (!started) { ray.moveTo(x, y); started = true; }
                else          ray.lineTo(x, y);
            }

            float rayW = (2f * halfW / rayCount) * (0.6f + noise * 0.8f);
            g2.setStroke(new BasicStroke(Math.max(0.8f, rayW),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // vertikaler Verlauf: oben transparent, Mitte hell, unten aus
            float ry0 = topY, ry1 = topY + bandH;
            g2.setPaint(new LinearGradientPaint(
                new Point2D.Float(0, ry0), new Point2D.Float(0, ry1),
                new float[]{ 0f, 0.3f, 0.65f, 1f },
                new Color[]{
                    new Color(c.getRed(), c.getGreen(), c.getBlue(), 0),
                    new Color(c.getRed(), c.getGreen(), c.getBlue(), rayAlpha),
                    new Color(c.getRed(), c.getGreen(), c.getBlue(), (int)(rayAlpha * 0.5f)),
                    new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)
                }));
            g2.draw(ray);
        }

        g2.setClip(oldClip);
    }

    /** Heller, schmaler Lichtkamm entlang der Oberkante des Vorhangs. */
    private void drawBandCrest(Graphics2D g2, FAuroraBand b, int w, int h) {
        float cx = b.centerX * w;
        float halfW = (b.width * w) / 2f;
        float topY = h * b.topOffset;
        float bandH = h * b.height;

        Path2D crest = new Path2D.Float();
        int steps = 40;
        boolean started = false;
        for (int i = 0; i <= steps; i++) {
            float u = (float) i / steps;          // 0..1 über die Breite
            float v = 0.02f + u * 0.03f;          // knapp unter der Oberkante
            float y = topY + v * bandH;
            float swayX = b.sway(v, wind) * w;
            float x = cx + swayX - halfW + u * (2 * halfW);
            if (!started) { crest.moveTo(x, y); started = true; }
            else          crest.lineTo(x, y);
        }
        Color c = b.color;
        int crestAlpha = (int) (b.brightness * 200 * intensity);
        crestAlpha = Math.max(0, Math.min(255, crestAlpha));
        // aufgehellte Kammfarbe
        Color crestColor = new Color(
            Math.min(255, c.getRed() + 80),
            Math.min(255, c.getGreen() + 80),
            Math.min(255, c.getBlue() + 80),
            crestAlpha);

        // weicher, breiter Unter-Glow
        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(),
                (int) (crestAlpha * 0.35f)));
        g2.setStroke(new BasicStroke(5.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(crest);

        // feine helle Linie darüber
        g2.setColor(crestColor);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(crest);
    }

    // 6. Spiegelung am unteren Rand (gestauchte, transparente Kopie)
    private void drawReflection(Graphics2D g2, int w, int h) {
        float reflY = h * 0.82f;   // Spiegel-Achse
        float reflH = h * 0.18f;

        AffineTransform old = g2.getTransform();
        Shape oldClip = g2.getClip();

        g2.setClip(new Rectangle2D.Float(0, reflY, w, reflH));
        // Um die Achse spiegeln und stauchen
        g2.translate(0, reflY * 2);
        g2.scale(1, -0.45f);

        Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.28f));

        for (FAuroraBand b : bands) {
            Shape curtain = buildCurtainShape(b, w, h);
            float topY = h * b.topOffset;
            float botY = topY + h * b.height;
            int baseAlpha = (int) (b.brightness * 120 * intensity);
            Color c = b.color;
            float[] fr = { 0.0f, 0.4f, 1.0f };
            Color[] cols = {
                new Color(c.getRed(), c.getGreen(), c.getBlue(), 0),
                new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(200, baseAlpha))),
                new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)
            };
            g2.setPaint(new LinearGradientPaint(
                new Point2D.Float(0, topY), new Point2D.Float(0, botY), fr, cols));
            g2.fill(curtain);
        }

        g2.setComposite(oldComp);
        g2.setTransform(old);
        g2.setClip(oldClip);

        // leichter Wasser-/Nebelschleier über der Spiegelung
        GradientPaint mist = new GradientPaint(
            0, reflY,        new Color(preset.getSkyHorizon().getRed(),
                                       preset.getSkyHorizon().getGreen(),
                                       preset.getSkyHorizon().getBlue(), 120),
            0, reflY + reflH, new Color(preset.getSkyTop().getRed(),
                                        preset.getSkyTop().getGreen(),
                                        preset.getSkyTop().getBlue(), 200));
        g2.setPaint(mist);
        g2.fillRect(0, (int) reflY, w, (int) reflH + 1);
    }

    // 7. Vignette (dunkle Ränder für Tiefe)
    private void drawVignette(Graphics2D g2, int w, int h) {
        float cx = w / 2f, cy = h / 2f;
        float radius = (float) Math.sqrt(cx * cx + cy * cy);
        RadialGradientPaint vig = new RadialGradientPaint(
            new Point2D.Float(cx, cy), radius,
            new float[] { 0.55f, 1.0f },
            new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 110) });
        g2.setPaint(vig);
        g2.fillRect(0, 0, w, h);
    }

    // ── Hilfen ──────────────────────────────────────────────────────────

    private Color brightestBandColor() {
        FAuroraBand best = null;
        for (FAuroraBand b : bands) {
            if (best == null || b.brightness > best.brightness) best = b;
        }
        return best != null ? best.color : preset.getBandColor(0);
    }

    // ── JavaBean-Getter/Setter ──────────────────────────────────────────

    public FAuroraPreset getPreset()            { return preset; }
    public void setPreset(FAuroraPreset p) {
        if (p == null) return;
        this.preset = p;
        // Bandfarben neu zuweisen, Geometrie behalten
        for (int i = 0; i < bands.size(); i++) {
            bands.get(i).color = p.getBandColor(i);
        }
        repaint();
    }

    public int getBandCount()                   { return bandCount; }
    public void setBandCount(int n) {
        bandCount = Math.max(1, Math.min(8, n));
        rebuildBands();
        repaint();
    }

    public int getStarCount()                   { return starCount; }
    public void setStarCount(int n) {
        starCount = Math.max(0, Math.min(400, n));
        cachedW = -1;   // Neuaufbau erzwingen
        repaint();
    }

    public float getIntensity()                 { return intensity; }
    public void setIntensity(float v)           { intensity = Math.max(0f, Math.min(2f, v)); repaint(); }

    public float getWindResponse()              { return windResponse; }
    public void setWindResponse(float v)        { windResponse = Math.max(0f, Math.min(2f, v)); }

    public float getWeaveSpeed()                { return weaveSpeed; }
    public void setWeaveSpeed(float v)          { weaveSpeed = Math.max(0f, Math.min(3f, v)); }

    public boolean isStarsEnabled()             { return starsEnabled; }
    public void setStarsEnabled(boolean b)      { starsEnabled = b; repaint(); }

    public boolean isShootingStars()            { return shootingStars; }
    public void setShootingStars(boolean b)     { shootingStars = b; }

    public boolean isReflectionEnabled()        { return reflectionEnabled; }
    public void setReflectionEnabled(boolean b) { reflectionEnabled = b; repaint(); }

    public float getHorizonGlow()               { return horizonGlow; }
    public void setHorizonGlow(float v)         { horizonGlow = Math.max(0f, Math.min(2f, v)); repaint(); }

    public boolean isAnimated()                 { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (b) { if (!timer.isRunning()) timer.start(); }
        else   { timer.stop(); }
    }

    // ── Innere Datenklassen ─────────────────────────────────────────────

    /** Ein funkelnder Hintergrundstern. */
    private static class Star {
        float x, y;
        float baseSize;
        float twinklePhase;
        float twinkleSpeed;
    }

    /** Eine Sternschnuppe mit Schweif. */
    private static class ShootingStar {
        float x, y;
        float vx, vy;
        float life;      // 1.0 → 0.0
        float length;    // Schweiflänge
    }
}
