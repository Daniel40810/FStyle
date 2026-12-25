package com.dan.flistbox;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JList;
import javax.swing.ListModel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.RoundRectangle2D;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * FListBox &mdash; eine {@link JList} im ReagenzglasBar-Stil (Laboratory Dark).
 *
 * <p>Jede Zeile bekommt einen weichen Glas-Hover und eine animierte Selektion
 * (Türkis&rarr;Weinrot-Füllung, Akzent-Balken, Rim, optional Glow). Ein Klick löst
 * einen auf die Zeile geclippten Ripple aus. Ein einziger 16&nbsp;ms-Timer treibt
 * alle Effekte (Easing-Idiom des f-style-swing-Skills).</p>
 *
 * <p>Theme-aware: zieht Farben/Schrift/Animation aus {@link FTheme} und aktualisiert
 * sich live bei Theme-Wechsel, solange {@link #isFollowTheme()} gilt. Liegt die Box
 * in einer {@code FScrollPane}, sollte {@link #setPaintOwnFrame(boolean)} auf
 * {@code false} stehen, damit nur ein Glasrahmen sichtbar ist.</p>
 *
 * @param <E> Element-Typ
 * @author com.dan
 */
public class FListBox<E> extends JList<E> {

    // ---- Stil-Enums ----
    private FListVariant variant       = FListVariant.CARD;
    private FListDensity density       = FListDensity.REGULAR;
    private FSelectionStyle selectionStyle = FSelectionStyle.FILL;

    // ---- Farben (Default aus Theme; per Setter überschreibbar) ----
    private Color primaryColor;
    private Color accentColor;
    private Color textColor;
    private Color mutedColor;
    private Color surfaceColor;
    private Color rimColor;
    private Color rippleColor;
    private Color glowColor;
    private Color glassBodyColor;
    private Color glassHighlightColor;

    // ---- Geometrie ----
    private int   arc            = 14;
    private float accentBarWidth = 4f;
    private float rimStroke      = 1.4f;

    // ---- Deckkraft ----
    private float selectionFillAlpha = 130f;
    private float hoverFillAlpha      = 55f;

    // ---- Verhalten ----
    private boolean hoverEnabled  = true;
    private boolean rippleEnabled = true;
    private boolean animated      = true;
    private boolean paintOwnFrame = false;
    private boolean followTheme   = true;

    // ---- Animations-Tuning ----
    private double animationSpeed  = 0.20;
    private double rippleSpeed     = 0.14;
    private double rippleFade      = 0.045;
    private double settleThreshold = 0.004;

    // ---- interner Zustand ----
    private int hoverIndex = -1;
    private final Map<Integer, Double> hoverProgress = new HashMap<Integer, Double>();
    private final Map<Integer, Double> selProgress   = new HashMap<Integer, Double>();
    private final List<Ripple> ripples = new ArrayList<Ripple>();
    private Timer timer;
    private boolean inited = false;
    private FTheme.ThemeListener themeBinding;

    // ============================================================== Konstruktoren

    public FListBox() {
        super();
        init();
    }

    public FListBox(ListModel<E> model) {
        super();
        init();
        if (model != null) setModel(model);
    }

    public FListBox(E[] items) {
        super();
        init();
        if (items != null) setModel(new DefaultFListModel<E>(items));
    }

    private void init() {
        applyThemeColors();
        setCellRenderer(new FListCellRenderer<E>(this));
        setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        setOpaque(!paintOwnFrame);
        setBackground(surfaceColor);
        setForeground(textColor);
        setFont(FTheme.getInstance().getFont(FFontRole.BODY));
        applyDensity();

        timer = new Timer(16, e -> tick());

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getPoint()); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getPoint()); }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e) {
                if (hoverIndex != -1) { hoverIndex = -1; ensureRunning(); }
            }
            @Override public void mousePressed(MouseEvent e) {
                if (rippleEnabled && isEnabled()) { spawnRipple(e.getPoint()); ensureRunning(); }
            }
        });
        addListSelectionListener(e -> {
            int a = Math.max(0, e.getFirstIndex());
            int b = e.getLastIndex();
            for (int i = a; i <= b; i++) {
                if (isSelectedIndex(i)) {
                    if (!selProgress.containsKey(i)) selProgress.put(i, 0.0);
                }
            }
            ensureRunning();
        });

        bindTheme();
        inited = true;
    }

    // ============================================================== Theme-Anbindung

    private void applyThemeColors() {
        FTheme t = FTheme.getInstance();
        primaryColor        = t.getPrimary();
        accentColor         = t.getAccent();
        textColor           = t.getText();
        mutedColor          = t.getTextMuted();
        surfaceColor        = t.getSurface();
        rimColor            = t.getGlassRim();
        rippleColor         = t.getRipple();
        glowColor           = t.getGlow();
        glassBodyColor      = t.getGlassBody();
        glassHighlightColor = t.getGlassHighlight();

        FAnimationConfig a = t.getAnimationConfig();
        animationSpeed  = a.hoverEaseIn;
        rippleSpeed     = a.rippleSpeed;
        rippleFade      = a.rippleFade;
        settleThreshold = a.settleThreshold;
    }

    private void bindTheme() {
        final WeakReference<FListBox<E>> ref = new WeakReference<FListBox<E>>(this);
        final FTheme.ThemeListener[] holder = new FTheme.ThemeListener[1];
        FTheme.ThemeListener l = new FTheme.ThemeListener() {
            @Override public void themeChanged(FTheme theme) {
                FListBox<E> box = ref.get();
                if (box == null) { theme.removeThemeListener(holder[0]); return; }
                if (!box.followTheme) return;
                box.applyThemeColors();
                box.setBackground(box.surfaceColor);
                box.setForeground(box.textColor);
                box.setFont(theme.getFont(FFontRole.BODY));
                box.applyDensity();
                box.repaint();
            }
        };
        holder[0] = l;
        themeBinding = l;
        FTheme.getInstance().addThemeListener(l);
    }

    // ============================================================== Animations-Loop

    private void ensureRunning() {
        if (animated && timer != null && !timer.isRunning()) timer.start();
        else if (!animated) { snapToTargets(); repaint(); }
    }

    private void snapToTargets() {
        hoverProgress.clear();
        if (hoverIndex >= 0) hoverProgress.put(hoverIndex, 1.0);
        selProgress.clear();
        for (int i : getSelectedIndices()) selProgress.put(i, 1.0);
    }

    private void tick() {
        boolean busy = false;
        double speed = animationSpeed;

        // Hover
        if (hoverIndex >= 0 && !hoverProgress.containsKey(hoverIndex)) hoverProgress.put(hoverIndex, 0.0);
        for (Iterator<Map.Entry<Integer, Double>> it = hoverProgress.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, Double> en = it.next();
            int idx = en.getKey();
            double cur = en.getValue();
            double tgt = (hoverEnabled && idx == hoverIndex) ? 1.0 : 0.0;
            cur += (tgt - cur) * speed;
            if (Math.abs(tgt - cur) < settleThreshold) {
                if (tgt == 0.0) { it.remove(); }
                else { en.setValue(1.0); }
            } else { en.setValue(cur); busy = true; }
        }

        // Selektion
        for (Iterator<Map.Entry<Integer, Double>> it = selProgress.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, Double> en = it.next();
            int idx = en.getKey();
            double cur = en.getValue();
            double tgt = isSelectedIndex(idx) ? 1.0 : 0.0;
            cur += (tgt - cur) * speed;
            if (Math.abs(tgt - cur) < settleThreshold) {
                if (tgt == 0.0) { it.remove(); }
                else { en.setValue(1.0); }
            } else { en.setValue(cur); busy = true; }
        }

        // Ripples
        if (!ripples.isEmpty()) {
            for (Iterator<Ripple> it = ripples.iterator(); it.hasNext();) {
                Ripple r = it.next();
                r.radius += (r.maxRadius - r.radius) * rippleSpeed;
                r.alpha  -= (float) rippleFade;
                if (r.alpha <= 0f) it.remove();
            }
            busy = true;
        }

        repaint();
        if (!busy) timer.stop();
    }

    private void updateHover(Point p) {
        int idx = locationToIndex(p);
        if (idx >= 0) {
            Rectangle r = getCellBounds(idx, idx);
            if (r == null || !r.contains(p)) idx = -1;
        }
        if (idx != hoverIndex) {
            hoverIndex = idx;
            if (idx >= 0) { if (!hoverProgress.containsKey(idx)) hoverProgress.put(idx, 0.0); }
            ensureRunning();
        }
    }

    private void spawnRipple(Point p) {
        int idx = locationToIndex(p);
        Rectangle cell = (idx >= 0) ? getCellBounds(idx, idx) : null;
        if (cell == null) cell = new Rectangle(0, 0, getWidth(), getHeight());
        Ripple r = new Ripple();
        r.x = p.x; r.y = p.y;
        r.cell = cell;
        r.radius = 6f;
        double dx = Math.max(p.x - cell.x, cell.x + cell.width - p.x);
        double dy = Math.max(p.y - cell.y, cell.y + cell.height - p.y);
        r.maxRadius = (float) Math.hypot(dx, dy) + 8f;
        r.alpha = 1f;
        ripples.add(r);
    }

    // ============================================================== State-Zugriff (Renderer)

    double hoverProgressFor(int index) {
        Double d = hoverProgress.get(index);
        return d != null ? d.doubleValue() : 0.0;
    }

    double selectionProgressFor(int index) {
        Double d = selProgress.get(index);
        if (d != null) return d.doubleValue();
        // ohne Animation/Erstanzeige: sofort 1.0 für selektierte Zeilen
        return isSelectedIndex(index) ? (animated ? 0.0 : 1.0) : 0.0;
    }

    /** Text-Hook: Standard ist {@code String.valueOf(value)}. Überschreibbar. */
    public String textFor(E value) {
        return String.valueOf(value);
    }

    // ============================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        if (paintOwnFrame) {
            Graphics2D bg = (Graphics2D) g.create();
            bg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            bg.setColor(surfaceColor);
            bg.fill(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, arc + 4, arc + 4));
            bg.dispose();
        }

        super.paintComponent(g); // Zeilen über den Renderer

        // Ripple-Overlay, je Zeile geclippt
        if (!ripples.isEmpty()) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                java.awt.Shape oldClip = g2.getClip();
                for (Ripple r : ripples) {
                    Rectangle c = r.cell;
                    int a2 = (variant.pill ? c.height : arc);
                    RoundRectangle2D clip = new RoundRectangle2D.Float(
                            c.x + variant.hMargin, c.y + variant.vMargin,
                            c.width - 2f * variant.hMargin, c.height - 2f * variant.vMargin, a2, a2);
                    g2.setClip(oldClip);
                    g2.clip(clip);
                    float a = clampF(r.alpha * (rippleColor.getAlpha() / 255f));
                    Composite oc = g2.getComposite();
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
                    g2.setColor(rippleColor);
                    float d = r.radius * 2f;
                    g2.fillOval((int) (r.x - r.radius), (int) (r.y - r.radius), (int) d, (int) d);
                    g2.setComposite(oc);
                }
            } finally {
                g2.dispose();
            }
        }

        if (paintOwnFrame) {
            Graphics2D fr = (Graphics2D) g.create();
            fr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            fr.setColor(rimColor);
            fr.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, arc + 4, arc + 4));
            fr.dispose();
        }
    }

    // ============================================================== Density / UI

    private void applyDensity() {
        int fh = getFontMetrics(getFont()).getHeight();
        int h = Math.max(density.minHeight, fh + 2 * density.padY + 2 * variant.vMargin);
        setFixedCellHeight(h);
        revalidate();
        repaint();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (inited) {
            setCellRenderer(new FListCellRenderer<E>(this));
            setOpaque(!paintOwnFrame);
            applyDensity();
        }
    }

    // ============================================================== JavaBean-API

    public FListVariant getVariant() { return variant; }
    public void setVariant(FListVariant v) {
        if (v == null) return;
        this.variant = v; applyDensity(); repaint();
    }

    public FListDensity getDensity() { return density; }
    public void setDensity(FListDensity d) {
        if (d == null) return;
        this.density = d; applyDensity();
    }

    public FSelectionStyle getSelectionStyle() { return selectionStyle; }
    public void setSelectionStyle(FSelectionStyle s) {
        if (s == null) return;
        this.selectionStyle = s; repaint();
    }

    public Color getPrimaryColor() { return primaryColor; }
    public void setPrimaryColor(Color c) { this.primaryColor = c; followTheme = false; repaint(); }

    public Color getAccentColor() { return accentColor; }
    public void setAccentColor(Color c) { this.accentColor = c; followTheme = false; repaint(); }

    public Color getTextColor() { return textColor; }
    public void setTextColor(Color c) { this.textColor = c; setForeground(c); followTheme = false; repaint(); }

    public Color getMutedColor() { return mutedColor; }
    public void setMutedColor(Color c) { this.mutedColor = c; repaint(); }

    public Color getSurfaceColor() { return surfaceColor; }
    public void setSurfaceColor(Color c) { this.surfaceColor = c; setBackground(c); followTheme = false; repaint(); }

    public Color getRimColor() { return rimColor; }
    public void setRimColor(Color c) { this.rimColor = c; repaint(); }

    public Color getRippleColor() { return rippleColor; }
    public void setRippleColor(Color c) { this.rippleColor = c; }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { this.glowColor = c; repaint(); }

    public Color getGlassBodyColor() { return glassBodyColor; }
    public void setGlassBodyColor(Color c) { this.glassBodyColor = c; repaint(); }

    public Color getGlassHighlightColor() { return glassHighlightColor; }
    public void setGlassHighlightColor(Color c) { this.glassHighlightColor = c; repaint(); }

    public int getArc() { return arc; }
    public void setArc(int v) { this.arc = Math.max(0, v); repaint(); }

    public float getAccentBarWidth() { return accentBarWidth; }
    public void setAccentBarWidth(float v) { this.accentBarWidth = Math.max(0f, v); repaint(); }

    public float getRimStroke() { return rimStroke; }
    public void setRimStroke(float v) { this.rimStroke = Math.max(0.5f, v); repaint(); }

    public float getSelectionFillAlpha() { return selectionFillAlpha; }
    public void setSelectionFillAlpha(float v) { this.selectionFillAlpha = clampA(v); repaint(); }

    public float getHoverFillAlpha() { return hoverFillAlpha; }
    public void setHoverFillAlpha(float v) { this.hoverFillAlpha = clampA(v); repaint(); }

    public boolean isHoverEnabled() { return hoverEnabled; }
    public void setHoverEnabled(boolean b) { this.hoverEnabled = b; if (!b) hoverIndex = -1; ensureRunning(); }

    public boolean isRippleEnabled() { return rippleEnabled; }
    public void setRippleEnabled(boolean b) { this.rippleEnabled = b; }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (!b && timer != null) { timer.stop(); snapToTargets(); repaint(); }
    }

    public boolean isPaintOwnFrame() { return paintOwnFrame; }
    public void setPaintOwnFrame(boolean b) {
        this.paintOwnFrame = b; setOpaque(!b); revalidate(); repaint();
    }

    public boolean isFollowTheme() { return followTheme; }
    public void setFollowTheme(boolean b) {
        this.followTheme = b;
        if (b) { applyThemeColors(); setBackground(surfaceColor); setForeground(textColor); repaint(); }
    }

    public double getAnimationSpeed() { return animationSpeed; }
    public void setAnimationSpeed(double v) { this.animationSpeed = clamp(v, 0.02, 1.0); }

    public double getRippleSpeed() { return rippleSpeed; }
    public void setRippleSpeed(double v) { this.rippleSpeed = clamp(v, 0.02, 0.5); }

    public double getRippleFade() { return rippleFade; }
    public void setRippleFade(double v) { this.rippleFade = clamp(v, 0.005, 0.2); }

    /** Bequem: Elemente aus Varargs setzen (baut ein {@link DefaultFListModel}). */
    @SafeVarargs
    public final void setItems(E... items) {
        setModel(new DefaultFListModel<E>(items));
    }

    // ============================================================== Helpers

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
    private static float clampA(float v) { return v < 0f ? 0f : (v > 255f ? 255f : v); }
    private static float clampF(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

    /** Ripple-Wellchen. */
    private static final class Ripple {
        float x, y, radius, maxRadius, alpha;
        Rectangle cell;
    }
}
