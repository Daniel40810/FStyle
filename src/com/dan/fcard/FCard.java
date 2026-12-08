package com.dan.fcard;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import javax.swing.*;

/**
 * FCard — Bild-Karte im ReagenzglasBar-Stil.
 *
 * Layout (feste Höhe 220px, Breite 160px preferred):
 *
 *  ┌──────────────────────┐  ← Glasrand + Glow-Border
 *  │                      │
 *  │    Bild (Cover-Fit)  │  140px  — imageBox
 *  │                      │
 *  ├──────────────────────┤  ← Accent-Linie Türkis
 *  │ Title     (Bold 12)  │   28px  — titleBar
 *  │ Desc...   (Plain 10) │   52px  — descBox
 *  └──────────────────────┘
 *
 * Hover: Overlay gleitet von unten über die Bildbox (Easing).
 * Klick: Ripple auf der gesamten Karte.
 * Bild:  ImageIcon via setImage() oder Konstruktor.
 */
public class FCard extends JPanel {

    // ── Dimensionen ───────────────────────────────────────────────────────────
    private static final int CARD_W     = 160;
    private static final int IMG_H      = 140;
    private static final int TITLE_H    = 28;
    private static final int DESC_H     = 52;
    private static final int CARD_H     = IMG_H + TITLE_H + DESC_H;
    private static final int ARC        = 14;

    // ── Colors ────────────────────────────────────────────────────────────────
    public Color accentColor   = new Color(0x00, 0xB5, 0xAD);
    public Color overlayColor  = new Color(0x0D, 0x0B, 0x1A, 220);
    public Color glassRim      = new Color(140, 200, 255, 100);
    public Color titleColor    = Color.WHITE;
    public Color descColor     = new Color(180, 200, 210);
    public Color cardBg        = new Color(0x1A, 0x1C, 0x2A);

    // ── Content ───────────────────────────────────────────────────────────────
    private String title        = "Title";
    private String description  = "Description text goes here.";
    private ImageIcon imageIcon = null;

    // ── Animation: Overlay-Slide ──────────────────────────────────────────────
    public float animationSpeed  = 0.11f;
    private float overlayProgress = 0f;   // 0 = versteckt, 1 = voll sichtbar
    private boolean hovered      = false;

    // ── Ripple ───────────────────────────────────────────────────────────────
    private float rippleR = 0, rippleA = 0;
    private int   rippleX = 0, rippleY = 0;
    private boolean rippleOn = false;

    // ── Glow-Border ───────────────────────────────────────────────────────────
    private float glowAlpha = 0f;

    // ── Timer ─────────────────────────────────────────────────────────────────
    private final Timer animTimer;

    // ── Konstruktoren ─────────────────────────────────────────────────────────

    public FCard() {
        setOpaque(false);
        setPreferredSize(new Dimension(CARD_W, CARD_H));

        animTimer = new Timer(16, e -> tick());

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true;  ensureRunning(); }
            @Override public void mouseExited (MouseEvent e) { hovered = false; ensureRunning(); }
            @Override public void mousePressed(MouseEvent e) { startRipple(e.getX(), e.getY()); }
        });
    }

    public FCard(String title, String description, ImageIcon icon) {
        this();
        this.title       = title;
        this.description = description;
        this.imageIcon   = icon;
    }

    // ── JavaBean accessors ────────────────────────────────────────────────────

    public String    getTitle()             { return title; }
    public void      setTitle(String t)     { title = t; repaint(); }

    public String    getDescription()       { return description; }
    public void      setDescription(String d) { description = d; repaint(); }

    public ImageIcon getImage()             { return imageIcon; }
    public void      setImage(ImageIcon i)  { imageIcon = i; repaint(); }

    public Color     getAccentColor()       { return accentColor; }
    public void      setAccentColor(Color c){ accentColor = c; repaint(); }

    public Color     getOverlayColor()      { return overlayColor; }
    public void      setOverlayColor(Color c){ overlayColor = c; repaint(); }

    public float     getAnimationSpeed()    { return animationSpeed; }
    public void      setAnimationSpeed(float s){ animationSpeed = Math.max(0.01f, Math.min(0.5f, s)); }

    // ── Animation ─────────────────────────────────────────────────────────────

    private void tick() {
        boolean busy = false;

        // Overlay-Slide
        float target = hovered ? 1f : 0f;
        float diff   = target - overlayProgress;
        if (Math.abs(diff) > 0.008f) {
            overlayProgress += diff * animationSpeed;
            busy = true;
        } else {
            overlayProgress = target;
        }

        // Glow
        float gd = target - glowAlpha;
        if (Math.abs(gd) > 0.01f) { glowAlpha += gd * 0.09f; busy = true; }
        else glowAlpha = target;

        // Ripple
        if (rippleOn) {
            rippleR += 5f;
            rippleA -= 0.030f;
            if (rippleA <= 0) { rippleOn = false; rippleA = 0; }
            busy = true;
        }

        repaint();
        if (!busy) animTimer.stop();
    }

    private void ensureRunning() { if (!animTimer.isRunning()) animTimer.start(); }

    private void startRipple(int x, int y) {
        rippleX = x; rippleY = y; rippleR = 0; rippleA = 0.38f; rippleOn = true;
        ensureRunning();
    }

    // ── Painting ──────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,    RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        int w = getWidth(), h = getHeight();
        RoundRectangle2D card = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, ARC, ARC);

        // ── 1. Drop-Shadow ────────────────────────────────────────────────────
        for (int i = 5; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, 14 * i));
            g2.fill(new RoundRectangle2D.Float(i, i + 1, w - i, h - i + 1, ARC + 2, ARC + 2));
        }

        // ── 2. Clip auf Kartenform ────────────────────────────────────────────
        Shape savedClip = g2.getClip();
        g2.clip(card);

        // ── 3. Karten-Hintergrund ─────────────────────────────────────────────
        g2.setColor(cardBg);
        g2.fillRoundRect(0, 0, w, h, ARC, ARC);

        // ── 4. Bildbox (oben, IMG_H px) ───────────────────────────────────────
        paintImageBox(g2, w);

        // ── 5. Accent-Trennlinie ─────────────────────────────────────────────
        g2.setColor(accentColor);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(0, IMG_H, w, IMG_H);

        // ── 6. Titelzeile ─────────────────────────────────────────────────────
        paintTitle(g2, w);

        // ── 7. Beschreibungsbereich ───────────────────────────────────────────
        paintDescription(g2, w);

        // ── 8. Hover-Overlay (gleitet über Bildbox) ───────────────────────────
        if (overlayProgress > 0.005f) {
            paintOverlay(g2, w);
        }

        // ── 9. Ripple ─────────────────────────────────────────────────────────
        if (rippleOn) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, rippleA));
            g2.setColor(Color.WHITE);
            int r = (int) rippleR;
            g2.fillOval(rippleX - r, rippleY - r, r * 2, r * 2);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
        }

        // ── Clip zurück ───────────────────────────────────────────────────────
        g2.setClip(savedClip);

        // ── 10. Glow-Border ───────────────────────────────────────────────────
        if (glowAlpha > 0.01f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, glowAlpha * 0.75f));
            g2.setColor(accentColor);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(card);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
        }

        // ── 11. Glasrand ─────────────────────────────────────────────────────
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(card);

        g2.dispose();
    }

    // ── Teil-Maler ────────────────────────────────────────────────────────────

    private void paintImageBox(Graphics2D g2, int w) {
        // Clip auf Bildbereich
        Shape saved = g2.getClip();
        g2.clipRect(0, 0, w, IMG_H);

        if (imageIcon != null && imageIcon.getIconWidth() > 0) {
            // Cover-Fit: Bild zentriert skaliert, füllt die Box vollständig
            int iw = imageIcon.getIconWidth();
            int ih = imageIcon.getIconHeight();
            double sx = (double) w / iw;
            double sy = (double) IMG_H / ih;
            double sc = Math.max(sx, sy);
            int sw = (int) (iw * sc);
            int sh = (int) (ih * sc);
            int ox = (w - sw) / 2;
            int oy = (IMG_H - sh) / 2;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(imageIcon.getImage(), ox, oy, sw, sh, null);
        } else {
            // Fallback: ReagenzglasBar-Gradient
            GradientPaint gp = new GradientPaint(0, 0, new Color(0x00B5AD), w, IMG_H, new Color(0x8B0024));
            g2.setPaint(gp);
            g2.fillRect(0, 0, w, IMG_H);

            // Dezente Gitter-Textur als Platzhalter
            g2.setColor(new Color(255, 255, 255, 12));
            for (int x = 0; x < w; x += 20) g2.drawLine(x, 0, x, IMG_H);
            for (int y = 0; y < IMG_H; y += 20) g2.drawLine(0, y, w, y);
        }

        // Unterer Abdunklungs-Gradient über dem Bild
        GradientPaint fade = new GradientPaint(
            0, IMG_H - 30, new Color(0, 0, 0, 0),
            0, IMG_H,      new Color(0, 0, 0, 80));
        g2.setPaint(fade);
        g2.fillRect(0, IMG_H - 30, w, 30);

        g2.setClip(saved);
    }

    private void paintTitle(Graphics2D g2, int w) {
        // Hintergrund der Titelzeile
        g2.setColor(new Color(0x15, 0x17, 0x26));
        g2.fillRect(0, IMG_H, w, TITLE_H);

        // Linker Accent-Balken
        g2.setColor(accentColor);
        g2.fillRect(0, IMG_H + 4, 3, TITLE_H - 8);

        // Titeltext
        g2.setColor(titleColor);
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        String t = truncate(title, fm, w - 14);
        g2.drawString(t, 8, IMG_H + (TITLE_H + fm.getAscent() - fm.getDescent()) / 2);
    }

    private void paintDescription(Graphics2D g2, int w) {
        // Beschreibungs-Hintergrund
        g2.setColor(cardBg);
        g2.fillRect(0, IMG_H + TITLE_H, w, DESC_H);

        // Text mehrzeilig
        g2.setColor(descColor);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        FontMetrics fm = g2.getFontMetrics();
        int lineH  = fm.getHeight();
        int startY = IMG_H + TITLE_H + fm.getAscent() + 6;
        int maxW   = w - 16;
        int maxY   = IMG_H + TITLE_H + DESC_H - 6;

        for (String wrapped : wrapText(description, fm, maxW)) {
            if (startY > maxY) break;
            g2.drawString(wrapped, 8, startY);
            startY += lineH;
        }
    }

    private void paintOverlay(Graphics2D g2, int w) {
        // Overlay fährt maximal 2/3 der Bildhöhe hoch
        int maxOverlayH = IMG_H * 2 / 3;
        int ovH = (int) (maxOverlayH * overlayProgress);
        if (ovH <= 0) return;

        int ovY = IMG_H - ovH;

        // Clip auf Bildbereich
        Shape saved = g2.getClip();
        g2.clipRect(0, 0, w, IMG_H);

        // Overlay-Füllung
//        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
//            Math.min(1f, overlayProgress * 0.92f)));
//        g2.setColor(overlayColor);
//        g2.fillRect(0, ovY, w, ovH);

        // Geschwungene Oberkante
        Path2D.Float wave = new Path2D.Float();
        wave.moveTo(0, ovY + 16);
        wave.curveTo(w * 0.25f, ovY - 10, w * 0.75f, ovY + 22, w, ovY + 6);
        wave.lineTo(w, ovY + ovH);
        wave.lineTo(0, ovY + ovH);
        wave.closePath();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
            Math.min(1f, overlayProgress)));
        g2.setColor(overlayColor);
        g2.fill(wave);

        // Accent-Wellenlinie
        g2.setColor(accentColor);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new CubicCurve2D.Float(0, ovY + 16, w * 0.25f, ovY - 10,
                                        w * 0.75f, ovY + 22, w, ovY + 6));

        // Text im Overlay (erst ab 40% sichtbar)
        float textAlpha = Math.max(0f, (overlayProgress - 0.40f) / 0.60f);
        if (textAlpha > 0.01f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, textAlpha));

            // Titel im Overlay
            g2.setColor(accentColor);
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(truncate(title, fm, w - 16), 8, ovY + 30 + fm.getAscent());

            // Overlay-Beschreibung
            g2.setColor(new Color(210, 225, 230));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            fm = g2.getFontMetrics();
            int ly = ovY + 50 + fm.getAscent();
            int maxY2 = IMG_H - 8;
            for (String line : wrapText(description, fm, w - 16)) {
                if (ly > maxY2) break;
                g2.drawString(line, 8, ly);
                ly += fm.getHeight();
            }

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
        }

        g2.setClip(saved);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
    }

    // ── Hilfsmethoden ─────────────────────────────────────────────────────────

    private String truncate(String text, FontMetrics fm, int maxW) {
        if (fm.stringWidth(text) <= maxW) return text;
        while (text.length() > 0 && fm.stringWidth(text + "…") > maxW)
            text = text.substring(0, text.length() - 1);
        return text + "…";
    }

    private java.util.List<String> wrapText(String text, FontMetrics fm, int maxW) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        for (String word : words) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(test) > maxW) {
                if (line.length() > 0) lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }
}
