package com.dan.ftree;

import javax.swing.JTree;
import javax.swing.Timer;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.tree.TreeModel;
import javax.swing.tree.TreePath;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * FTree — ein animiertes {@link JTree} im "ReagenzglasBar"-Glasstil
 * (Labor-Dark-Look, T&uuml;rkis&rarr;Weinrot).
 *
 * <p>Eigenst&auml;ndige Effekte, vollst&auml;ndig vom Baum selbst gesteuert
 * (Renderer sind nur "Stempel" und bekommen keine Maus-Events):</p>
 * <ul>
 *   <li><b>Hover</b>: unter der gerade &uuml;berfahrenen Zeile blendet weich
 *       eine Glasfl&auml;che ein (T&uuml;rkis&rarr;Weinrot-Gradient,
 *       Glanzstreifen links, hellblauer Glasrand) — exakt die Bildsprache
 *       von {@code FLabel}.</li>
 *   <li><b>Ripple</b>: beim Klick breitet sich eine Welle vom Klickpunkt aus
 *       und verblasst, auf die abgerundete Zeilenfl&auml;che geclippt.</li>
 *   <li><b>Auswahl</b>: selektierte Zeilen erhalten Glasfl&auml;che plus einen
 *       flie&szlig;enden Akzent-Balken links.</li>
 * </ul>
 *
 * <p>Der {@link FTreeCellRenderer} bettet ein {@code com.dan.FLabel} ein und
 * sorgt f&uuml;r die typografische Glas-Anmutung (Hover-/Auswahl-Textfarbe).</p>
 *
 * <p>Voll JavaBean-konform: &ouml;ffentlicher No-Arg-Konstruktor,
 * Getter/Setter, {@code repaint()} nach visuellen &Auml;nderungen. Ein einziger
 * 16&nbsp;ms-{@link Timer} mit exponentiellem Easing treibt s&auml;mtliche
 * Animationen und stoppt selbstst&auml;ndig im Ruhezustand.</p>
 *
 * @author com.dan
 */
public class FTree extends JTree {

    // ---- ReagenzglasBar-Farbidentit&auml;t (&ouml;ffentlich f&uuml;r Palette/JAR) ----
    public Color liquidColorTop     = new Color(0x00, 0xB5, 0xAD); // T&uuml;rkis (oben)
    public Color liquidColorBottom  = new Color(0x8B, 0x00, 0x24); // Weinrot (unten)
    public Color glassRim           = new Color(140, 200, 255, 160);
    public Color glassBody          = new Color(180, 220, 255, 35);
    public Color glassHighlight     = new Color(255, 255, 255, 110);
    public Color shadowColor        = new Color(0, 0, 0, 70);
    public Color rippleColor        = new Color(200, 240, 255, 200);
    public Color backgroundColor    = new Color(0x12, 0x15, 0x1F);   // Glas-Panel-Hintergrund
    public Color normalTextColor    = new Color(0xCF, 0xE9, 0xF2);
    public Color hoverTextColor     = new Color(0xEA, 0xFB, 0xFF);
    public Color selectionTextColor = new Color(0xFF, 0xFF, 0xFF);

    // ---- Verhalten ----
    public boolean hoverEnabled        = true;
    public boolean rippleEnabled       = true;   // Ripple beim Klick auf Zeile/FLabel
    public boolean expandRippleEnabled = true;   // Ripple beim Ein-/Ausklappen
    public boolean accentVisible       = true;   // Akzent-Balken bei Auswahl
    public boolean animated            = true;   // Shimmer im Akzent
    public boolean paintBackground     = true;   // dunkles Glas-Panel hinter den Zeilen
    public boolean fullRowHighlight    = true;   // Highlight &uuml;ber volle Baumbreite

    // ---- Geometrie ----
    public int   arc            = 14;          // Eckenradius der Zeilenfl&auml;che
    public int   rowInset       = 2;           // Innenabstand der Fl&auml;che zur Zeile
    public int   accentWidth    = 3;           // Breite des Auswahl-Akzents links
    public float rimStrokeWidth = 1.4f;

    // ---- Animations-Tuning ----
    public double hoverEaseIn   = 0.20;        // Geschwindigkeit Einblenden
    public double hoverEaseOut  = 0.16;        // Geschwindigkeit Ausblenden
    public double rippleSpeed   = 0.14;        // Easing der Wellen-Ausbreitung
    public double rippleFade    = 0.045;       // Alpha-Abbau pro Frame
    public float  hoverAlpha     = 70f;        // Max-Deckkraft Hover-Glasfl&auml;che (0..255)
    public float  selectionAlpha = 95f;        // Max-Deckkraft Auswahl-Glasfl&auml;che (0..255)

    // ---- interner Zustand ----
    private static final double SETTLE = 0.004; // Settle-Schwelle (Bibliotheks-Standard)
    private int     hoverRow      = -1;
    private double  hoverProgress = 0.0;        // 0 = aus, 1 = voll
    private double  waveOffset    = 0.0;
    private boolean suppressExpandRipple = false; // unterdrückt Klapp-Ripple bei expandAll/collapseAll
    private final List<Ripple> ripples = new ArrayList<Ripple>();

    private final Timer effectTimer;

    // ============================================================== Konstruktoren

    /** Erstellt einen FTree mit Beispiel-{@link FTreeModel}. */
    public FTree() {
        this(new FTreeModel());
    }

    /** Erstellt einen FTree mit eigenem Modell. */
    public FTree(TreeModel model) {
        super(model);

        setOpaque(false);
        setRowHeight(28);
        setShowsRootHandles(true);
        setRootVisible(true);
        setCellRenderer(new FTreeCellRenderer());

        // Ein Timer treibt Hover-Easing, Ripple-Ausbreitung und Shimmer.
        // L&auml;uft nur, solange Arbeit anf&auml;llt (start/stop on demand).
        effectTimer = new Timer(16, e -> tick());

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                if (!hoverEnabled) {
                    return;
                }
                int row = getRowForLocation(e.getX(), e.getY());
                if (row != hoverRow) {
                    hoverRow = row;
                    ensureRunning();
                    repaint();
                }
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e) {
                if (hoverRow != -1) {
                    hoverRow = -1;
                    ensureRunning();
                    repaint();
                }
            }
            @Override public void mousePressed(MouseEvent e) {
                // Klick-Ripple auf der Zeile / dem FLabel
                if (!rippleEnabled || !isEnabled()) {
                    return;
                }
                int row = getRowForLocation(e.getX(), e.getY());
                if (row < 0) {
                    return; // Klick neben einem Knoten (z.B. auf den Klapp-Griff)
                }
                spawnRipple(e.getX(), e.getY(), row);
                ensureRunning();
            }
        });

        // Separater Ripple beim Ein- und Ausklappen eines Knotens
        addTreeExpansionListener(new TreeExpansionListener() {
            @Override public void treeExpanded(TreeExpansionEvent e)  { rippleForPath(e.getPath()); }
            @Override public void treeCollapsed(TreeExpansionEvent e) { rippleForPath(e.getPath()); }
        });

        expandRow(0);
    }

    // ============================================================== Auf-/Zuklappen

    /**
     * Klappt den gesamten Baum &uuml;ber <b>alle</b> Ebenen auf. Praktisch nach
     * dem Setzen eines Modells: {@code tree.setModel(m); tree.expandAll();}
     *
     * <p>Der Klapp-Ripple wird w&auml;hrend dieses programmatischen Aufklappens
     * unterdr&uuml;ckt, damit kein Ripple-Gewitter entsteht.</p>
     */
    public void expandAll() {
        suppressExpandRipple = true;
        try {
            int i = 0;
            while (i < getRowCount()) {   // getRowCount() w&auml;chst, w&auml;hrend tiefere Ebenen sichtbar werden
                expandRow(i);
                i++;
            }
        } finally {
            suppressExpandRipple = false;
        }
    }

    /** Klappt den gesamten Baum zu (ohne Klapp-Ripple). */
    public void collapseAll() {
        suppressExpandRipple = true;
        try {
            for (int i = getRowCount() - 1; i >= 0; i--) {
                collapseRow(i);
            }
        } finally {
            suppressExpandRipple = false;
        }
    }
    // ============================================================== Animations-Loop

    private void ensureRunning() {
        if (!effectTimer.isRunning()) {
            effectTimer.start();
        }
    }

    private void tick() {
        boolean busy = false;

        // Hover-Progress easen (exponentielles Easing)
        double target = (hoverRow >= 0) ? 1.0 : 0.0;
        double ease   = (hoverRow >= 0) ? hoverEaseIn : hoverEaseOut;
        double diff   = target - hoverProgress;
        if (Math.abs(diff) > SETTLE) {
            hoverProgress += diff * ease;
            busy = true;
        } else {
            hoverProgress = target;
        }

        // Shimmer nur, wenn etwas sichtbar & animiert
        if (animated && (hoverProgress > 0.01 || !getSelectionPaths_isEmpty())) {
            waveOffset += 0.06;
            busy = true;
        }

        // Ripples vorantreiben
        if (!ripples.isEmpty()) {
            for (Iterator<Ripple> it = ripples.iterator(); it.hasNext();) {
                Ripple r = it.next();
                r.radius += (r.maxRadius - r.radius) * rippleSpeed;
                r.alpha  -= (float) rippleFade;
                if (r.alpha <= 0f) {
                    it.remove();
                }
            }
            busy = true;
        }

        repaint();
        if (!busy) {
            effectTimer.stop();
        }
    }

    private boolean getSelectionPaths_isEmpty() {
        int[] rows = getSelectionRows();
        return rows == null || rows.length == 0;
    }

    /** L&ouml;st einen Ripple am Knoten aus, der ein-/ausgeklappt wurde. */
    private void rippleForPath(TreePath path) {
        if (!expandRippleEnabled || suppressExpandRipple || !isEnabled() || path == null) {
            return;
        }
        int row = getRowForPath(path);
        Rectangle rect = highlightRect(row);
        if (rect == null) {
            return;
        }
        // Ursprung nahe dem Klapp-Griff: links in der Zeile, vertikal mittig
        int x = rect.x + rect.height / 2;
        int y = rect.y + rect.height / 2;
        spawnRipple(x, y, row);
        ensureRunning();
    }

    private void spawnRipple(int x, int y, int row) {
        Rectangle clip = (row >= 0) ? highlightRect(row) : getVisibleRect();
        if (clip == null) {
            clip = getVisibleRect();
        }
        double dx = Math.max(x - clip.x, clip.x + clip.width - x);
        double dy = Math.max(y - clip.y, clip.y + clip.height - y);
        Ripple r = new Ripple();
        r.x = x;
        r.y = y;
        r.radius = Math.max(6f, Math.min(clip.width, clip.height) * 0.12f);
        r.maxRadius = (float) Math.hypot(dx, dy) + 8f;
        r.alpha = 1.0f;
        r.clip = clip;
        ripples.add(r);
    }

    // ============================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth(), h = getHeight();

            // 0 · dunkles Glas-Panel als Hintergrund
            if (paintBackground) {
                g2.setColor(backgroundColor);
                g2.fillRoundRect(0, 0, w, h, arc + 4, arc + 4);
            }

            // 1 · Auswahl-Zeilen (Glasfl&auml;che + Akzent links)
            int[] selRows = getSelectionRows();
            if (selRows != null) {
                for (int row : selRows) {
                    if (row == hoverRow) {
                        continue; // Hover &uuml;berlagert; doppeltes F&uuml;llen vermeiden
                    }
                    Rectangle rect = highlightRect(row);
                    if (rect != null) {
                        paintRowGlass(g2, rect, 1.0f, selectionAlpha);
                        if (accentVisible) {
                            drawAccent(g2, rect, 1.0f);
                        }
                    }
                }
            }

            // 2 · Hover-Zeile (eased)
            float hp = (float) clamp(hoverProgress, 0.0, 1.0);
            if (hp > 0.01f && hoverRow >= 0) {
                Rectangle rect = highlightRect(hoverRow);
                if (rect != null) {
                    drawShadow(g2, rect, hp);
                    paintRowGlass(g2, rect, hp, hoverAlpha);
                    if (isRowSelected(hoverRow) && accentVisible) {
                        drawAccent(g2, rect, hp);
                    }
                }
            }

            // 3 · Ripples (auf die jeweilige Zeilenfl&auml;che geclippt)
            if (!ripples.isEmpty()) {
                drawRipples(g2);
            }
        } finally {
            g2.dispose();
        }

        // 4 · Zellen (Renderer = FLabel) zuletzt, oben drauf
        super.paintComponent(g);
    }

    /** Liefert die Highlight-Fl&auml;che einer Zeile (ggf. volle Baumbreite). */
    private Rectangle highlightRect(int row) {
        if (row < 0) {
            return null;
        }
        Rectangle rb = getRowBounds(row);
        if (rb == null) {
            return null;
        }
        int x = fullRowHighlight ? rowInset : rb.x;
        int wRect = fullRowHighlight ? (getWidth() - 2 * rowInset) : rb.width;
        return new Rectangle(x, rb.y + 1, Math.max(1, wRect), Math.max(1, rb.height - 2));
    }

    private RoundRectangle2D shapeOf(Rectangle r) {
        return new RoundRectangle2D.Float(r.x, r.y, r.width, r.height, arc, arc);
    }

    private void drawShadow(Graphics2D g2, Rectangle r, float hp) {
        Composite oc = g2.getComposite();
        for (int i = 1; i <= 3; i++) {
            float a = (0.04f + i * 0.015f) * hp;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clampF(a)));
            g2.setColor(shadowColor);
            g2.fill(new RoundRectangle2D.Float(r.x + i, r.y + i + 1f,
                    r.width, r.height, arc, arc));
        }
        g2.setComposite(oc);
    }

    private void paintRowGlass(Graphics2D g2, Rectangle r, float hp, float maxAlpha) {
        RoundRectangle2D shape = shapeOf(r);
        Shape oldClip = g2.getClip();
        Paint op = g2.getPaint();

        // Fl&uuml;ssigkeits-Gradient mit progress-skaliertem Alpha
        g2.clip(shape);
        int a = (int) clamp(maxAlpha * hp, 0, 255);
        g2.setPaint(new GradientPaint(
                0, r.y, withAlpha(liquidColorTop, a),
                0, r.y + r.height, withAlpha(liquidColorBottom, a)));
        g2.fill(shape);

        // d&uuml;nne Glasf&uuml;llung dar&uuml;ber
        g2.setColor(withAlpha(glassBody, (int) (glassBody.getAlpha() * hp)));
        g2.fill(shape);

        // Glanzstreifen links
        int stripeW = Math.max(4, (int) (r.width * 0.18));
        g2.setPaint(new GradientPaint(
                r.x, 0, withAlpha(glassHighlight, (int) (glassHighlight.getAlpha() * hp)),
                r.x + stripeW, 0, withAlpha(glassHighlight, 0)));
        g2.fillRect(r.x, r.y, stripeW, r.height);
        g2.setClip(oldClip);

        // Glasrand
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.setColor(withAlpha(glassRim, (int) (glassRim.getAlpha() * hp)));
        g2.draw(shape);
        g2.setStroke(os);

        g2.setPaint(op);
    }

    /** Flie&szlig;ender Akzent-Balken links (mit dezentem Shimmer). */
    private void drawAccent(Graphics2D g2, Rectangle r, float hp) {
        int barW = Math.max(1, accentWidth);
        float fullH = r.height - 6;
        float fillH = fullH * hp;

        if (animated) {
            float wob = (float) Math.sin(waveOffset) * 1.5f * hp;
            fillH = Math.max(0f, Math.min(fullH, fillH + wob));
        }

        float x0 = r.x + 2;
        float y0 = r.y + (r.height - fillH) / 2f;

        Shape bar = new RoundRectangle2D.Float(x0, y0, barW, fillH, barW, barW);
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(0, y0, liquidColorTop, 0, y0 + fullH, liquidColorBottom));
        g2.fill(bar);

        // feiner Glanz oben am Balken
        g2.setColor(new Color(255, 255, 255, (int) (90 * hp)));
        g2.fill(new RoundRectangle2D.Float(x0, y0, barW, Math.max(1, fillH / 2f), barW, barW));
        g2.setPaint(op);
    }

    private void drawRipples(Graphics2D g2) {
        Shape oldClip = g2.getClip();
        Composite oc = g2.getComposite();
        for (Ripple r : ripples) {
            if (r.clip != null) {
                g2.setClip(shapeOf(r.clip));
            } else {
                g2.setClip(oldClip);
            }
            float a = clampF(r.alpha * (rippleColor.getAlpha() / 255f));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(rippleColor);
            float d = r.radius * 2f;
            g2.fillOval((int) (r.x - r.radius), (int) (r.y - r.radius), (int) d, (int) d);
        }
        g2.setComposite(oc);
        g2.setClip(oldClip);
    }

    // ============================================================== Helpers

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static float clampF(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static Color withAlpha(Color c, int a) {
        a = a < 0 ? 0 : (a > 255 ? 255 : a);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    /** Kleine Welle f&uuml;r den Ripple-Effekt. */
    private static final class Ripple {
        float x, y;
        float radius;
        float maxRadius;
        float alpha;
        Rectangle clip;
    }

    // ============================================================== JavaBean API

    /** Aktuell &uuml;berfahrene Zeile (oder -1). F&uuml;r Renderer/Erweiterungen. */
    public int getHoverRow() { return hoverRow; }

    public Color getLiquidColorTop() { return liquidColorTop; }
    public void setLiquidColorTop(Color c) { this.liquidColorTop = c; repaint(); }

    public Color getLiquidColorBottom() { return liquidColorBottom; }
    public void setLiquidColorBottom(Color c) { this.liquidColorBottom = c; repaint(); }

    /**
     * Setzt das komplette Glas-Farbschema (Verlauf oben&rarr;unten) f&uuml;r
     * diesen Baum in einem Aufruf. {@code top} = T&uuml;rkis-, {@code bottom} =
     * Weinrot-Rolle des ReagenzglasBar-Looks. Wirkt auf Hover-Glasf&uuml;llung
     * und Auswahl-Akzent.
     */
    public void setColorScheme(Color top, Color bottom) {
        if (top != null)    this.liquidColorTop = top;
        if (bottom != null) this.liquidColorBottom = bottom;
        repaint();
    }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { this.glassBody = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public Color getRippleColor() { return rippleColor; }
    public void setRippleColor(Color c) { this.rippleColor = c; repaint(); }

    public Color getBackgroundColor() { return backgroundColor; }
    public void setBackgroundColor(Color c) { this.backgroundColor = c; repaint(); }

    public Color getNormalTextColor() { return normalTextColor; }
    public void setNormalTextColor(Color c) { this.normalTextColor = c; repaint(); }

    public Color getHoverTextColor() { return hoverTextColor; }
    public void setHoverTextColor(Color c) { this.hoverTextColor = c; repaint(); }

    public Color getSelectionTextColor() { return selectionTextColor; }
    public void setSelectionTextColor(Color c) { this.selectionTextColor = c; repaint(); }

    public boolean isHoverEnabled() { return hoverEnabled; }
    public void setHoverEnabled(boolean b) {
        this.hoverEnabled = b;
        if (!b) { hoverRow = -1; ensureRunning(); }
        repaint();
    }

    public boolean isRippleEnabled() { return rippleEnabled; }
    public void setRippleEnabled(boolean b) { this.rippleEnabled = b; }

    public boolean isExpandRippleEnabled() { return expandRippleEnabled; }
    public void setExpandRippleEnabled(boolean b) { this.expandRippleEnabled = b; }

    public boolean isAccentVisible() { return accentVisible; }
    public void setAccentVisible(boolean b) { this.accentVisible = b; repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (b && (hoverProgress > 0.01 || !getSelectionPaths_isEmpty())) {
            ensureRunning();
        }
    }

    public boolean isPaintBackground() { return paintBackground; }
    public void setPaintBackground(boolean b) { this.paintBackground = b; repaint(); }

    public boolean isFullRowHighlight() { return fullRowHighlight; }
    public void setFullRowHighlight(boolean b) { this.fullRowHighlight = b; repaint(); }

    public int getArc() { return arc; }
    public void setArc(int v) { this.arc = Math.max(0, v); repaint(); }

    public int getRowInset() { return rowInset; }
    public void setRowInset(int v) { this.rowInset = Math.max(0, v); repaint(); }

    public int getAccentWidth() { return accentWidth; }
    public void setAccentWidth(int v) { this.accentWidth = Math.max(1, v); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = Math.max(0.5f, v); repaint(); }

    public double getHoverEaseIn() { return hoverEaseIn; }
    public void setHoverEaseIn(double v) { this.hoverEaseIn = clamp(v, 0.02, 1.0); }

    public double getHoverEaseOut() { return hoverEaseOut; }
    public void setHoverEaseOut(double v) { this.hoverEaseOut = clamp(v, 0.02, 1.0); }

    public double getRippleSpeed() { return rippleSpeed; }
    public void setRippleSpeed(double v) { this.rippleSpeed = clamp(v, 0.02, 0.5); }

    public double getRippleFade() { return rippleFade; }
    public void setRippleFade(double v) { this.rippleFade = clamp(v, 0.005, 0.2); }

    public float getHoverAlpha() { return hoverAlpha; }
    public void setHoverAlpha(float v) { this.hoverAlpha = (float) clamp(v, 0, 255); repaint(); }

    public float getSelectionAlpha() { return selectionAlpha; }
    public void setSelectionAlpha(float v) { this.selectionAlpha = (float) clamp(v, 0, 255); repaint(); }
}
