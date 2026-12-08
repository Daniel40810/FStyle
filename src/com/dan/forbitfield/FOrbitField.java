package com.dan.forbitfield;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;

import javax.swing.JTextField;
import javax.swing.border.Border;

/**
 * <b>FOrbitField</b> &ndash; ein raffiniertes {@link JTextField} im F-Stil, das
 * das ReagenzglasBar-Vokabular in den Weltraum verlegt.
 *
 * <p>Kernideen:</p>
 * <ul>
 *   <li>Ein rotierender <b>Orbit-Ring</b> umrundet das Feld bei Hover/Fokus &ndash;
 *       gestrichelt, gefaerbt vom Validierungs-{@link FOrbitFieldState}.</li>
 *   <li>Der Cursor ist ein glaenzender <b>Planet-Punkt</b> mit weichem Halo, der
 *       waehrend der Bewegung eine kurze Kometenspur hinterlaesst.</li>
 *   <li>Jedes getippte Zeichen loest einen kleinen konzentrischen
 *       <b>Landing-Puls</b> aus, gelöschte Zeichen zerstaeuben in Debris-Partikel.</li>
 *   <li>Ein Feld <b>flimmernder Sterne</b> im Hintergrund gibt Tiefe.</li>
 *   <li>Das Floating-Label wandert auf einer kleinen <b>gekruemmten Bahn</b> nach
 *       oben, statt einfach zu gleiten.</li>
 *   <li>Ein einmaliger, expandierender <b>Focus-Flash</b> markiert das
 *       Aktivwerden.</li>
 *   <li>{@link FOrbitFieldState#LOADING} verwandelt den Ring in eine Umlaufbahn
 *       mit kreisendem Planet-Spinner.</li>
 * </ul>
 *
 * <p>Alle Animationen laufen ueber genau einen 60-FPS-Timer und stoppen im
 * Ruhezustand. Die Text-API des {@code JTextField} bleibt unveraendert &ndash;
 * {@code getText()}, {@code setText()}, {@code addActionListener} usw.
 * funktionieren wie gewohnt.</p>
 *
 * <p><b>NetBeans-Palette:</b> oeffentlicher No-Arg-Konstruktor, JavaBean-
 * Properties, gemaltes Icon in {@link FOrbitFieldBeanInfo}.</p>
 *
 * @author com.dan
 */
public class FOrbitField extends JTextField {

    private static final long serialVersionUID = 1L;

    /** Die gemeinsame Animations-/Malmaschine. */
    protected final FOrbitAnimator fx = new FOrbitAnimator(this);

    public FOrbitField() {
        super();
        initLook();
    }

    public FOrbitField(String labelText) {
        super();
        initLook();
        setLabelText(labelText);
    }

    private void initLook() {
        setFont(getFont().deriveFont(15f));
        setBorder(new OrbitInsetBorder());
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(240, d.width), Math.max(58, d.height));
    }

    @Override
    protected void paintComponent(Graphics g) {
        float dx = fx.shakeDx();
        Graphics2D bg = (Graphics2D) g.create();
        try {
            if (dx != 0f) bg.translate(dx, 0);
            fx.paintBackground(bg, getWidth(), getHeight());
        } finally {
            bg.dispose();
        }

        if (dx != 0f) {
            Graphics2D shifted = (Graphics2D) g.create();
            try {
                shifted.translate(dx, 0);
                super.paintComponent(shifted);
            } finally {
                shifted.dispose();
            }
        } else {
            super.paintComponent(g);
        }

        Graphics2D top = (Graphics2D) g.create();
        try {
            if (dx != 0f) top.translate(dx, 0);
            fx.paintOverlay(top, getWidth(), getHeight());
        } finally {
            top.dispose();
        }
    }

    @Override
    protected void paintBorder(Graphics g) {
        // Rand & Orbit werden in paintComponent (paintOverlay) gezeichnet.
    }

    // =========================================================================
    //  Public API &ndash; delegiert an FOrbitAnimator
    // =========================================================================

    public String getLabelText() { return fx.getLabelText(); }
    public void   setLabelText(String s) { fx.setLabelText(s); }

    public FOrbitFieldState getFieldState() { return fx.getState(); }
    public void             setFieldState(FOrbitFieldState s) { fx.setState(s); }

    /** Loest einen einmaligen kurzen Shake aus (auch ohne Status-Wechsel). */
    public void shake() { fx.shake(); }

    // ---- Farben --------------------------------------------------------------
    public Color getGlassBody() { return fx.getGlassBody(); }
    public void  setGlassBody(Color c) { fx.setGlassBody(c); }
    public Color getGlassRim() { return fx.getGlassRim(); }
    public void  setGlassRim(Color c) { fx.setGlassRim(c); }
    public Color getOrbitColor() { return fx.getOrbitColor(); }
    public void  setOrbitColor(Color c) { fx.setOrbitColor(c); }
    public Color getPlanetColor() { return fx.getPlanetColor(); }
    public void  setPlanetColor(Color c) { fx.setPlanetColor(c); }
    public Color getPlanetGlowColor() { return fx.getPlanetGlowColor(); }
    public void  setPlanetGlowColor(Color c) { fx.setPlanetGlowColor(c); }
    public Color getStarColor() { return fx.getStarColor(); }
    public void  setStarColor(Color c) { fx.setStarColor(c); }
    public Color getDebrisColor() { return fx.getDebrisColor(); }
    public void  setDebrisColor(Color c) { fx.setDebrisColor(c); }
    public Color getTextColor() { return fx.getTextColor(); }
    public void  setTextColor(Color c) { fx.setTextColor(c); }
    public Color getPlaceholderColor() { return fx.getPlaceholderColor(); }
    public void  setPlaceholderColor(Color c) { fx.setPlaceholderColor(c); }
    public Color getLabelColor() { return fx.getLabelColor(); }
    public void  setLabelColor(Color c) { fx.setLabelColor(c); }
    public Color getFieldSelectionColor() { return fx.getSelectionColor(); }
    public void  setFieldSelectionColor(Color c) { fx.setSelectionColor(c); }

    // ---- Geometrie -----------------------------------------------------------
    public int   getArc() { return fx.getArc(); }
    public void  setArc(int arc) { fx.setArc(arc); }
    public float getRimStrokeWidth() { return fx.getRimStrokeWidth(); }
    public void  setRimStrokeWidth(float w) { fx.setRimStrokeWidth(w); }
    public float getOrbitStrokeWidth() { return fx.getOrbitStrokeWidth(); }
    public void  setOrbitStrokeWidth(float w) { fx.setOrbitStrokeWidth(w); }
    public int   getHorizontalPadding() { return fx.getHorizontalPadding(); }
    public void  setHorizontalPadding(int p) { fx.setHorizontalPadding(p); }
    public int   getPadTop() { return fx.getPadTop(); }
    public void  setPadTop(int p) { fx.setPadTop(p); }
    public int   getPadBottom() { return fx.getPadBottom(); }
    public void  setPadBottom(int p) { fx.setPadBottom(p); }
    public float getLabelFontScale() { return fx.getLabelFontScale(); }
    public void  setLabelFontScale(float s) { fx.setLabelFontScale(s); }

    // ---- Effekt-Flags --------------------------------------------------------
    public boolean isAnimated() { return fx.isAnimated(); }
    public void    setAnimated(boolean b) { fx.setAnimated(b); }
    public boolean isStarsEnabled() { return fx.isStarsEnabled(); }
    public void    setStarsEnabled(boolean b) { fx.setStarsEnabled(b); }
    public boolean isTrailEnabled() { return fx.isTrailEnabled(); }
    public void    setTrailEnabled(boolean b) { fx.setTrailEnabled(b); }
    public boolean isParticlesEnabled() { return fx.isParticlesEnabled(); }
    public void    setParticlesEnabled(boolean b) { fx.setParticlesEnabled(b); }
    public int     getStarCount() { return fx.getStarCount(); }
    public void    setStarCount(int n) { fx.setStarCount(n); }
    public float   getOrbitRotationSpeed() { return fx.getOrbitRotationSpeed(); }
    public void    setOrbitRotationSpeed(float s) { fx.setOrbitRotationSpeed(s); }

    // =========================================================================
    //  Insets-Border &ndash; liefert nur Insets; gemalt wird in paintOverlay
    // =========================================================================
    private final class OrbitInsetBorder implements Border {
        @Override public Insets getBorderInsets(Component c) {
            return new Insets(fx.getTopInset(), fx.getSideInset(),
                    fx.getBottomInset(), fx.getSideInset());
        }
        @Override public boolean isBorderOpaque() { return false; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            // bewusst leer.
        }
    }
}
