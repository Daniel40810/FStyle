package com.dan.ftextarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JTextArea;
import javax.swing.JViewport;
import javax.swing.Timer;
import javax.swing.text.Document;

/**
 * FTextArea — eine moderne {@link JTextArea} im ReagenzglasBar-Stil
 * (Glaskörper, hellblauer Rand, linker Glanz-Streifen) mit weichem
 * Hover- und Focus-Glow im Türkis→Weinrot-Farbverlauf.
 *
 * <p>Die Komponente zeichnet ihren eigenen abgerundeten Glas-Hintergrund und
 * ruft danach {@code super.paintComponent(g)} auf, damit der Text wie gewohnt
 * gerendert wird. Sie ist standalone einsetzbar; wird sie in eine
 * {@link FScrollPane} eingebettet, schaltet diese den eigenen Rahmen ab
 * ({@link #setPaintOwnFrame(boolean)}), sodass nur das ScrollPane die Glas-
 * Umrandung und den Glow zeichnet.</p>
 *
 * <p>Alle visuellen Eigenschaften sind als JavaBean-Properties (Getter/Setter)
 * verfügbar und können in der NetBeans-Palette bearbeitet werden.</p>
 *
 * @author com.dan
 */
public class FTextArea extends JTextArea {

    // ---- Farben (ReagenzglasBar-Sprache) ---------------------------------
    /** Fast transparente Glasfüllung des Hintergrunds. */
    public Color glassBody = new Color(180, 220, 255, 28);
    /** Hellblauer Glasrand im Ruhezustand. */
    public Color glassRim = new Color(140, 200, 255, 150);
    /** Linker, weißer Glanz-Streifen. */
    public Color glassHighlight = new Color(255, 255, 255, 60);
    /** Schlagschatten unter dem Glaskörper. */
    public Color shadowColor = new Color(0, 0, 0, 70);
    /** Glow-Farbe oben (Türkis) für Hover/Focus. */
    public Color glowTop = new Color(0x00, 0xB5, 0xAD);
    /** Glow-Farbe unten (Weinrot) für Hover/Focus. */
    public Color glowBottom = new Color(0x8B, 0x00, 0x24);

    // ---- Geometrie -------------------------------------------------------
    /** Eckenradius des Glaskörpers in Pixeln. */
    public int arc = 16;
    /** Strichstärke des Glasrands. */
    public float rimStrokeWidth = 2.0f;
    /** Anzahl weicher Glow-Ringe. */
    public int glowLayers = 6;
    /** Maximale Glow-Stärke (Alpha-Spitze 0..255). */
    public int glowMaxAlpha = 150;

    // ---- Animation -------------------------------------------------------
    /** Schaltet die Hover/Focus-Animation ein/aus. */
    public boolean animated = true;
    /** Easing-Geschwindigkeit für Hover (0..1, höher = schneller). */
    public double hoverEasing = 0.18;
    /** Easing-Geschwindigkeit für Focus (0..1, höher = schneller). */
    public double focusEasing = 0.22;

    /** Wenn {@code false}, zeichnet die Komponente keinen eigenen Rahmen,
     *  Glow oder Schatten (für Einbettung in {@link FScrollPane}). */
    public boolean paintOwnFrame = true;

    /** {@code true}, sobald {@link #setPaintOwnFrame(boolean)} aufgerufen wurde —
     *  dann bleibt die Automatik in {@link #addNotify()} still. */
    private boolean paintOwnFrameExplicit;

    // ---- interner Zustand ------------------------------------------------
    private double hover;   // 0..1 angezeigter Hover-Zustand
    private double focusF;  // 0..1 angezeigter Focus-Zustand
    private boolean hoverTarget;
    private boolean focusTarget;
    private final Timer animTimer = new Timer(16, e -> tick());

    /** Leere Textflaeche in Standardgroesse (Konstruktor fuer die Palette). */
    public FTextArea() {
        super();
        init();
    }

    /**
     * Textflaeche mit vorgegebener Zeilen- und Spaltenzahl; wie bei
     * {@link JTextArea#JTextArea(int, int)} bestimmen beide Werte die
     * bevorzugte Groesse.
     *
     * @param rows    sichtbare Zeilen
     * @param columns sichtbare Spalten
     */
    public FTextArea(int rows, int columns) {
        super(rows, columns);
        init();
    }

    public FTextArea(String text) {
        super(text);
        init();
    }

    private void init() {
        setOpaque(false);
        setForeground(new Color(0xEA, 0xF6, 0xFF));
        setCaretColor(new Color(0x00, 0xE5, 0xD0));
        setSelectionColor(new Color(0x00, 0xB5, 0xAD, 90));
        setSelectedTextColor(Color.WHITE);
        setFont(getFont().deriveFont(13f));
        setLineWrap(true);
        setWrapStyleWord(true);
        // Innenabstand, damit Text nicht am abgerundeten Rand klebt:
        setMargin(new Insets(10, 12, 10, 12));

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hoverTarget = true; kick(); }
            @Override public void mouseExited(MouseEvent e)  { hoverTarget = false; kick(); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { focusTarget = true; kick(); }
            @Override public void focusLost(FocusEvent e)   { focusTarget = false; kick(); }
        });
    }

    // ---- Einbettung ------------------------------------------------------

    /**
     * Erkennt beim Einhängen in die Komponentenhierarchie, ob die Textflaeche
     * in einem {@link JViewport} — also in irgendeiner ScrollPane — liegt, und
     * schaltet den Eigenrahmen dann ab. Ohne das zeichnet die Textarea ihren
     * Glaskoerper ein zweites Mal ueber den Rahmen der ScrollPane und wird
     * durch das Rahmen-Padding zusaetzlich groesser als der Viewport.
     *
     * <p>Ein expliziter Aufruf von {@link #setPaintOwnFrame(boolean)} hat
     * Vorrang und schaltet diese Automatik ab.</p>
     */
    @Override
    public void addNotify() {
        super.addNotify();
        if (!paintOwnFrameExplicit) {
            boolean embedded = getParent() instanceof JViewport;
            if (paintOwnFrame == embedded) {
                paintOwnFrame = !embedded;
                revalidate();
                repaint();
            }
        }
    }

    // ---- Animationssteuerung --------------------------------------------

    private void kick() {
        if (animated && !animTimer.isRunning()) {
            animTimer.start();
        } else if (!animated) {
            hover = hoverTarget ? 1.0 : 0.0;
            focusF = focusTarget ? 1.0 : 0.0;
            repaint();
        }
    }

    private void tick() {
        double ht = hoverTarget ? 1.0 : 0.0;
        double ft = focusTarget ? 1.0 : 0.0;
        hover += (ht - hover) * hoverEasing;
        focusF += (ft - focusF) * focusEasing;
        if (Math.abs(ht - hover) < 0.002) hover = ht;
        if (Math.abs(ft - focusF) < 0.002) focusF = ft;
        repaint();
        if (hover == ht && focusF == ft) {
            animTimer.stop();
        }
    }

    // ---- Painting --------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            if (paintOwnFrame) {
                int pad = 4;
                double rx = pad;
                double ry = pad;
                double rw = w - 2 * pad;
                double rh = h - 2 * pad;
                if (rw < 1 || rh < 1) { super.paintComponent(g); return; }

                RoundRectangle2D body = new RoundRectangle2D.Double(rx, ry, rw, rh, arc, arc);

                // 1 · Schatten (mehrlagig, leicht versetzt)
                paintShadow(g2, rx, ry, rw, rh);

                // 2 · Glow-Halo (Hover/Focus) hinter dem Körper
                double glow = Math.max(hover, focusF);
                if (glow > 0.01) paintGlow(g2, rx, ry, rw, rh, glow);

                // 3 · Glasfüllung
                g2.setColor(glassBody);
                g2.fill(body);

                // 4 · linker Glanz-Streifen (auf Glaskörper geclippt)
                paintHighlight(g2, body, rx, ry, rw, rh);

                // 5 · Text (Standard-JTextArea-Rendering, transparent)
                Shape oldClip = g2.getClip();
                g2.clip(body);
                super.paintComponent(g2);
                g2.setClip(oldClip);

                // 6 · Rand — blendet von glassRim zum Glow-Gradient
                paintRim(g2, body, rx, ry, rw, rh, glow);
            } else {
                // Eingebettet: nur der Text. Glasfüllung, Rahmen und Glow malt
                // die ScrollPane — eine zweite Tönung hier würde den Viewport
                // rechteckig über deren runden Körper legen.
                super.paintComponent(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintShadow(Graphics2D g2, double x, double y, double w, double h) {
        for (int i = 1; i <= 4; i++) {
            int a = 14 + i * 10;
            g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(),
                    shadowColor.getBlue(), Math.min(255, a)));
            g2.fill(new RoundRectangle2D.Double(x - i * 0.5, y + i, w + i, h, arc, arc));
        }
    }

    private void paintGlow(Graphics2D g2, double x, double y, double w, double h, double glow) {
        Stroke oldStroke = g2.getStroke();
        Paint grad = new GradientPaint(0, (float) y, glowTop, 0, (float) (y + h), glowBottom);
        for (int i = glowLayers; i >= 1; i--) {
            float spread = i * 2.2f;
            int alpha = (int) (glowMaxAlpha * glow * (1.0 - (double) i / (glowLayers + 1)));
            if (alpha <= 0) continue;
            Composite oldC = g2.getComposite();
            g2.setComposite(java.awt.AlphaComposite.getInstance(
                    java.awt.AlphaComposite.SRC_OVER, Math.min(1f, alpha / 255f)));
            g2.setPaint(grad);
            g2.setStroke(new BasicStroke(spread, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
            g2.setComposite(oldC);
        }
        g2.setStroke(oldStroke);
    }

    private void paintHighlight(Graphics2D g2, Shape body,
                                double x, double y, double w, double h) {
        Shape oldClip = g2.getClip();
        g2.clip(body);
        double stripeW = w * 0.22;
        Paint hp = new GradientPaint(
                (float) x, 0, glassHighlight,
                (float) (x + stripeW), 0, new Color(255, 255, 255, 0));
        g2.setPaint(hp);
        g2.fill(new RoundRectangle2D.Double(x, y, stripeW + arc, h, arc, arc));
        g2.setClip(oldClip);
    }

    private void paintRim(Graphics2D g2, Shape body,
                          double x, double y, double w, double h, double glow) {
        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (glow > 0.01) {
            // Rand-Farbe von glassRim Richtung Türkis blenden, plus Verlauf
            Paint grad = new GradientPaint(0, (float) y, blend(glassRim, glowTop, (float) glow),
                    0, (float) (y + h), blend(glassRim, glowBottom, (float) (glow * 0.6)));
            g2.setPaint(grad);
        } else {
            g2.setColor(glassRim);
        }
        g2.draw(body);
    }

    static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t),
                (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    /**
     * Standalone: Inhaltsgroesse plus Rahmen-Padding, mindestens 160&times;80.
     * Eingebettet: exakt die Inhaltsgroesse — sonst zwingt die Mindestgroesse
     * die View im Viewport auseinander und erzeugt Scrollbalken, obwohl der
     * Text laengst hineinpasst.
     */
    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        if (!paintOwnFrame) return d;
        d.width += 8;
        d.height += 8;
        if (d.width < 160) d.width = 160;
        if (d.height < 80) d.height = 80;
        return d;
    }

    /**
     * Fuellt den Viewport, solange der Text kuerzer ist als die sichtbare
     * Hoehe, und scrollt erst danach. Ohne das bleibt die Textflaeche auf
     * Inhaltshoehe stehen und Selektion bzw. Caret enden mitten im Glaskoerper.
     */
    @Override
    public boolean getScrollableTracksViewportHeight() {
        java.awt.Container p = getParent();
        if (p instanceof JViewport) {
            return p.getHeight() > super.getPreferredSize().height;
        }
        return super.getScrollableTracksViewportHeight();
    }

    // ---- JavaBean Properties --------------------------------------------

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { this.glassBody = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public Color getGlowTop() { return glowTop; }
    public void setGlowTop(Color c) { this.glowTop = c; repaint(); }

    public Color getGlowBottom() { return glowBottom; }
    public void setGlowBottom(Color c) { this.glowBottom = c; repaint(); }

    public int getArc() { return arc; }
    public void setArc(int a) { this.arc = Math.max(0, a); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float f) { this.rimStrokeWidth = Math.max(0.5f, f); repaint(); }

    public int getGlowLayers() { return glowLayers; }
    public void setGlowLayers(int n) { this.glowLayers = Math.max(1, Math.min(12, n)); repaint(); }

    public int getGlowMaxAlpha() { return glowMaxAlpha; }
    public void setGlowMaxAlpha(int a) { this.glowMaxAlpha = Math.max(0, Math.min(255, a)); repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (!b && animTimer.isRunning()) animTimer.stop();
    }

    public double getHoverEasing() { return hoverEasing; }
    public void setHoverEasing(double d) { this.hoverEasing = clamp01strict(d); }

    public double getFocusEasing() { return focusEasing; }
    public void setFocusEasing(double d) { this.focusEasing = clamp01strict(d); }

    public boolean isPaintOwnFrame() { return paintOwnFrame; }
    public void setPaintOwnFrame(boolean b) {
        this.paintOwnFrame = b;
        this.paintOwnFrameExplicit = true;
        revalidate();
        repaint();
    }

    private static double clamp01strict(double d) {
        if (d < 0.02) return 0.02;
        if (d > 1.0) return 1.0;
        return d;
    }

    // Sicherstellen, dass beim Dokumentwechsel nichts hängen bleibt.
    @Override
    public void setDocument(Document doc) {
        super.setDocument(doc);
        repaint();
    }
}
