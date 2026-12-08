package com.dan.fspinner;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicSpinnerUI;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * FSpinner — animierter {@link JSpinner} im ReagenzglasBar-Stil
 * (Laboratory Dark Look).
 *
 * <p>Visuelle Sprache (an FLabel angelehnt):</p>
 * <ul>
 *   <li><b>Glasfläche</b> — Türkis→Weinrot-Gradient, blendet bei Hover/Focus
 *       weich ein; Glanzstreifen links, hellblauer Glasrand, mehrschichtiger
 *       Schatten.</li>
 *   <li><b>Akzent-Balken</b> unten — wächst flüssig mit dem Hover und wackelt
 *       dezent (Shimmer).</li>
 *   <li><b>Up/Down-Buttons</b> rechts (klassisch gestapelt) — eigenes
 *       Glow-Hover, Press-Sink und Ripple, Pfeil-Glyph programmatisch gemalt.</li>
 *   <li><b>Editor</b> transparent, zentriert, Textfarbe passend zum Look.</li>
 * </ul>
 *
 * <p>Tastatur: Pfeil hoch/runter (±1 Schritt), Page-Up/-Down (±10 Schritte).</p>
 *
 * <p>Alle Animationen laufen über <b>einen</b> 16ms-Timer mit
 * {@code ensureRunning()}-Idiom (self-stop im Leerlauf). JavaBean-konform,
 * Java 8 kompatibel, keine externen Abhängigkeiten.</p>
 *
 * @author com.dan
 */
public class FSpinner extends JSpinner {

    // ============================================================ Farben

    private Color liquidColorTop    = new Color(0x00, 0xB5, 0xAD); // Türkis
    private Color liquidColorBottom = new Color(0x8B, 0x00, 0x24); // Weinrot
    private Color glassRim          = new Color(140, 200, 255, 160);
    private Color glassBody         = new Color(180, 220, 255, 35);
    private Color glassHighlight    = new Color(255, 255, 255, 110);
    private Color shadowColor       = new Color(0, 0, 0, 70);
    private Color rippleColor       = new Color(153, 0, 0, 255);
    private Color textColor         = new Color(0x00, 0x33, 0x99);
    private Color buttonIconColor   = new Color(0xCF, 0xE9, 0xF2);

    // ============================================================ Geometrie

    private int   arc             = 16;
    private int   padX            = 12;
    private int   padY            = 8;
    private int   accentHeight    = 3;
    private float rimStrokeWidth  = 1.6f;
    private FSpinnerVariant variant = FSpinnerVariant.STANDARD;

    // ============================================================ Verhalten

    private boolean hoverEnabled  = true;
    private boolean rippleEnabled = true;
    private boolean accentVisible = true;
    private boolean animated      = true;
    private float   bgAlpha       = 70f;

    // ============================================================ Easing-Tuning

    private double hoverEaseIn  = 0.18;
    private double hoverEaseOut = 0.14;
    private double rippleSpeed  = 0.14;
    private double rippleFade   = 0.045;

    // ============================================================ Animations-Zustand

    private double  hoverProgress = 0.0;
    private boolean hovered       = false;
    private boolean focused       = false;
    private double  waveOffset    = 0.0;

    // Button-Zustand (Index 0 = Up, 1 = Down)
    private final double[]  btnHover = new double[2];
    private final double[]  btnPress = new double[2];
    private final boolean[] btnHovered = new boolean[2];
    private final boolean[] btnPressed = new boolean[2];

    @SuppressWarnings("unchecked")
    private final List<Ripple>[] btnRipples = new List[]{
            new ArrayList<Ripple>(), new ArrayList<Ripple>()
    };
    private final List<Ripple> bodyRipples = new ArrayList<Ripple>();

    private final Timer effectTimer;

    // ============================================================ interne Refs

    private FArrowButton upButton;
    private FArrowButton downButton;
    private JFormattedTextField editorField;

    private static final int UP = 0, DOWN = 1;

    // ============================================================ Konstruktoren

    public FSpinner() {
        this(new SpinnerNumberModel(0, Integer.MIN_VALUE, Integer.MAX_VALUE, 1));
    }

    public FSpinner(SpinnerModel model) {
        super(model);
        setOpaque(false);
        setUI(new FSpinnerUI());
        styleEditor();
        installKeyboard();

        effectTimer = new Timer(16, new ActionListener() {
            public void actionPerformed(ActionEvent e) { tick(); }
        });

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (hoverEnabled) { hovered = true; ensureRunning(); }
            }
            @Override public void mouseExited(MouseEvent e) {
                hovered = false; ensureRunning();
            }
        });
    }

    // ============================================================ UI / Editor

    @Override
    public void updateUI() {
        setUI(new FSpinnerUI());
        applyTextColors();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        applyTextColors();
    }

    /**
     * Standard-Property {@code foreground} an das Editor-Textfeld delegieren.
     * UIResource-Farben (vom L&F) werden ignoriert — sie würden die gewünschte
     * Farbe überschreiben.
     */
    @Override
    public void setForeground(Color c) {
        super.setForeground(c);
        if (c != null && !(c instanceof javax.swing.plaf.UIResource)) {
            this.textColor = c;
            applyTextColors();
        }
    }

    @Override
    public void setEditor(JComponent editor) {
        super.setEditor(editor);
        styleEditor();
    }

    private void styleEditor() {
        JComponent ed = getEditor();
        if (!(ed instanceof JSpinner.DefaultEditor)) return;
        JFormattedTextField tf = ((JSpinner.DefaultEditor) ed).getTextField();
        if (tf == null) return;

        // Alten Wächter entfernen, falls das Feld ausgetauscht wurde
        if (editorField != null && editorField != tf && colorGuard != null) {
            editorField.removePropertyChangeListener("UI", colorGuard);
        }
        editorField = tf;

        editorField.setOpaque(false);
        editorField.setBorder(new EmptyBorder(padY, padX, padY, 6));
        editorField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        editorField.setHorizontalAlignment(JTextField.CENTER);

        editorField.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { focused = true;  ensureRunning(); }
            @Override public void focusLost  (FocusEvent e) { focused = false; ensureRunning(); }
        });

        // ---- Farb-Wächter -----------------------------------------------
        // Das Textfeld bekommt ein eigenes updateUI(), wenn das L&F wechselt
        // oder das Fenster realisiert wird. Dabei setzt BasicTextFieldUI die
        // Farbe auf den blassen UIManager-Default zurück. Wir hängen einen
        // PropertyChangeListener auf die "UI"-Property des Textfelds:
        // Sobald das Feld einen neuen Delegate bekommt, schreiben wir die
        // gewünschte Farbe sofort danach wieder rein.
        if (colorGuard == null) {
            colorGuard = new java.beans.PropertyChangeListener() {
                public void propertyChange(java.beans.PropertyChangeEvent evt) {
                    // Farbe erst im nächsten EDT-Zyklus setzen, damit der neue
                    // Delegate seine installDefaults() vollständig abgeschlossen hat.
                    SwingUtilities.invokeLater(new Runnable() {
                        public void run() { applyTextColors(); }
                    });
                }
            };
        }
        editorField.addPropertyChangeListener("UI", colorGuard);

        applyTextColors();
    }

    /** Wächter gegen L&F-Reset der Textfarbe — einmal erzeugt, wiederverwendet. */
    private java.beans.PropertyChangeListener colorGuard;

    /**
     * Setzt alle farb-relevanten Properties des Editor-Textfelds robust.
     * Löst das Feld jedes Mal frisch auf (Schutz gegen veraltete Referenz
     * nach Editor-Austausch). Vollständig null-sicher.
     */
    private void applyTextColors() {
        if (textColor == null) return;
        JComponent ed = getEditor();
        if (ed instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) ed).getTextField();
            if (tf != null) editorField = tf;
        }
        if (editorField == null) return;
        editorField.setForeground(textColor);
        editorField.setDisabledTextColor(textColor);
        editorField.setCaretColor(textColor);
        editorField.setSelectedTextColor(textColor);
        if (liquidColorTop != null) {
            editorField.setSelectionColor(withAlpha(liquidColorTop, 90));
        }
    }

    // ============================================================ Tastatur

    private void installKeyboard() {
        InputMap  im = getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP,        0), "fSpinUp");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN,      0), "fSpinDown");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP,   0), "fSpinPageUp");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN, 0), "fSpinPageDown");

        am.put("fSpinUp",       step(true,  1));
        am.put("fSpinDown",     step(false, 1));
        am.put("fSpinPageUp",   step(true,  10));
        am.put("fSpinPageDown", step(false, 10));
    }

    private AbstractAction step(final boolean up, final int times) {
        return new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                for (int i = 0; i < times; i++) {
                    Object v = up ? getModel().getNextValue() : getModel().getPreviousValue();
                    if (v == null) break;
                    getModel().setValue(v);
                }
            }
        };
    }

    private void bump(boolean up) {
        Object v = up ? getModel().getNextValue() : getModel().getPreviousValue();
        if (v != null) getModel().setValue(v);
    }

    // ============================================================ Animations-Loop

    private void ensureRunning() {
        if (effectTimer != null && !effectTimer.isRunning()) effectTimer.start();
    }

    private void tick() {
        boolean busy = false;

        // Haupt-Hover (Hover ODER Focus)
        double targetH = (hovered || focused) ? 1.0 : 0.0;
        double easeH   = (hovered || focused) ? hoverEaseIn : hoverEaseOut;
        busy |= ease(targetH, easeH, HOVER);

        // Buttons
        for (int b = 0; b < 2; b++) {
            double th = btnHovered[b] ? 1.0 : 0.0;
            double dh = th - btnHover[b];
            if (Math.abs(dh) > 0.004) { btnHover[b] += dh * 0.22; busy = true; }
            else btnHover[b] = th;

            double tp = btnPressed[b] ? 1.0 : 0.0;
            double dp = tp - btnPress[b];
            if (Math.abs(dp) > 0.004) { btnPress[b] += dp * 0.30; busy = true; }
            else btnPress[b] = tp;
        }

        // Shimmer im Akzent-Balken
        if (animated && hoverProgress > 0.01) { waveOffset += 0.06; busy = true; }

        // Ripples
        busy |= advance(bodyRipples);
        busy |= advance(btnRipples[UP]);
        busy |= advance(btnRipples[DOWN]);

        repaint();
        if (!busy) effectTimer.stop();
    }

    // kleines Hilfsfeld-Ziel für Haupt-Hover-Easing
    private static final int HOVER = -1;
    private boolean ease(double target, double speed, int which) {
        double diff = target - hoverProgress;
        if (Math.abs(diff) > 0.004) {
            hoverProgress += diff * speed;
            return true;
        }
        hoverProgress = target;
        return false;
    }

    private boolean advance(List<Ripple> list) {
        if (list.isEmpty()) return false;
        for (Iterator<Ripple> it = list.iterator(); it.hasNext(); ) {
            Ripple r = it.next();
            r.radius += (r.maxRadius - r.radius) * rippleSpeed;
            r.alpha  -= (float) rippleFade;
            if (r.alpha <= 0f) it.remove();
        }
        return true;
    }

    private void spawnRipple(List<Ripple> list, int x, int y, int w, int h) {
        Ripple r = new Ripple();
        r.x = x; r.y = y;
        r.radius    = Math.max(4f, Math.min(w, h) * 0.10f);
        r.maxRadius = (float) Math.hypot(Math.max(x, w - x), Math.max(y, h - y)) + 8f;
        r.alpha     = 1.0f;
        list.add(r);
        ensureRunning();
    }

    // ============================================================ Painting (Body)

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth(), h = getHeight();
            float hp    = clampF((float) hoverProgress);
            float inset = Math.max(1f, rimStrokeWidth);

            RoundRectangle2D shape = bodyShape(w, h, inset);

            if (hp > 0.01f) paintShadow(g2, w, h, inset, hp);
            if (hp > 0.01f) paintGlassFill(g2, shape, h, inset, hp);
            if (!bodyRipples.isEmpty()) paintRipples(g2, shape, bodyRipples);
            if (hp > 0.01f) paintHighlight(g2, shape, w, h, hp);
            if (hp > 0.01f) paintRim(g2, shape, hp);
            if (accentVisible && hp > 0.01f) paintAccent(g2, w, h, inset, hp);

        } finally {
            g2.dispose();
        }
        super.paintComponent(g);   // Editor + Buttons
    }

    private RoundRectangle2D bodyShape(int w, int h, float inset) {
        return new RoundRectangle2D.Float(inset, inset, w - 2*inset, h - 2*inset, arc, arc);
    }

    private void paintShadow(Graphics2D g2, int w, int h, float inset, float hp) {
        Composite oc = g2.getComposite();
        for (int i = 1; i <= 4; i++) {
            float a = clampF((0.04f + i * 0.015f) * hp);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(shadowColor);
            g2.fill(new RoundRectangle2D.Float(
                    inset + i, inset + i + 1, w - 2*inset, h - 2*inset, arc, arc));
        }
        g2.setComposite(oc);
    }

    private void paintGlassFill(Graphics2D g2, Shape shape, int h, float inset, float hp) {
        Shape oc = g2.getClip();
        g2.clip(shape);
        int a = (int) clamp(bgAlpha * hp, 0, 255);
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                0, inset,    withAlpha(liquidColorTop, a),
                0, h - inset, withAlpha(liquidColorBottom, a)));
        g2.fill(shape);
        g2.setColor(withAlpha(glassBody, (int)(glassBody.getAlpha() * hp)));
        g2.fill(shape);
        g2.setPaint(op);
        g2.setClip(oc);
    }

    private void paintRipples(Graphics2D g2, Shape clip, List<Ripple> list) {
        Shape oc = g2.getClip();
        g2.clip(clip);
        Composite ocomp = g2.getComposite();
        for (Ripple r : list) {
            float a = clampF(r.alpha * (rippleColor.getAlpha() / 255f));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(rippleColor);
            float d = r.radius * 2f;
            g2.fillOval((int)(r.x - r.radius), (int)(r.y - r.radius), (int) d, (int) d);
        }
        g2.setComposite(ocomp);
        g2.setClip(oc);
    }

    private void paintHighlight(Graphics2D g2, Shape shape, int w, int h, float hp) {
        Shape oc = g2.getClip();
        g2.clip(shape);
        int stripeW = Math.max(4, (int)(w * 0.18));
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                0, 0,       withAlpha(glassHighlight, (int)(glassHighlight.getAlpha() * hp)),
                stripeW, 0, withAlpha(glassHighlight, 0)));
        g2.fillRect(0, 0, stripeW, h);
        g2.setPaint(op);
        g2.setClip(oc);
    }

    private void paintRim(Graphics2D g2, Shape shape, float hp) {
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.setColor(withAlpha(glassRim, (int)(glassRim.getAlpha() * hp)));
        g2.draw(shape);
        g2.setStroke(os);
    }

    private void paintAccent(Graphics2D g2, int w, int h, float inset, float hp) {
        int   barH  = Math.max(1, accentHeight);
        float fullW = w - 2 * (inset + 4);
        float fillW = fullW * hp;
        float x0    = inset + 4;
        float y0    = h - inset - barH - 2;

        if (animated) {
            float wob = (float)(Math.sin(waveOffset) * 1.5 * hp);
            fillW = Math.max(0f, Math.min(fullW, fillW + wob));
        }

        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(x0, 0, liquidColorBottom, x0 + fullW, 0, liquidColorTop));
        g2.fill(new RoundRectangle2D.Float(x0, y0, fillW, barH, barH, barH));
        g2.setColor(new Color(255, 255, 255, (int)(90 * hp)));
        g2.fill(new RoundRectangle2D.Float(x0, y0, fillW, Math.max(1, barH / 2f), barH, barH));
        g2.setPaint(op);
    }

    // ============================================================ UI-Delegate

    private final class FSpinnerUI extends BasicSpinnerUI {

        @Override
        protected Component createNextButton() {
            upButton = new FArrowButton(UP);
            attachButtonListeners(upButton, UP);
            return upButton;
        }

        @Override
        protected Component createPreviousButton() {
            downButton = new FArrowButton(DOWN);
            attachButtonListeners(downButton, DOWN);
            return downButton;
        }

        @Override
        protected void installDefaults() {
            super.installDefaults();
            spinner.setOpaque(false);
            spinner.setBorder(new EmptyBorder(2, 2, 2, 2));
        }

        @Override
        protected LayoutManager createLayout() {
            return new FSpinnerLayout();
        }
    }

    // ============================================================ Layout

    private final class FSpinnerLayout implements LayoutManager {
        private Component next, prev, editor;

        public void addLayoutComponent(String name, Component c) {
            if ("Next".equals(name))          next = c;
            else if ("Previous".equals(name)) prev = c;
            else if ("Editor".equals(name))   editor = c;
        }
        public void removeLayoutComponent(Component c) {
            if (c == next) next = null;
            else if (c == prev) prev = null;
            else if (c == editor) editor = null;
        }
        public Dimension preferredLayoutSize(Container parent) {
            Insets in = parent.getInsets();
            Dimension ed = (editor != null) ? editor.getPreferredSize() : new Dimension(90, 36);
            int h = Math.max(ed.height, 42) + in.top + in.bottom;
            int w = ed.width + variant.buttonWidth + in.left + in.right;
            return new Dimension(w, h);
        }
        public Dimension minimumLayoutSize(Container parent) {
            return preferredLayoutSize(parent);
        }
        public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int w  = parent.getWidth()  - in.left - in.right;
            int h  = parent.getHeight() - in.top  - in.bottom;
            int x0 = in.left, y0 = in.top;
            int bw = variant.buttonWidth;
            int topH = h / 2;

            if (editor != null) editor.setBounds(x0, y0, w - bw, h);
            if (next != null)   next.setBounds(x0 + w - bw, y0, bw, topH);
            if (prev != null)   prev.setBounds(x0 + w - bw, y0 + topH, bw, h - topH);
        }
    }

    // ============================================================ Button-Listener

    private void attachButtonListeners(final FArrowButton btn, final int idx) {
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btnHovered[idx] = true; ensureRunning(); }
            @Override public void mouseExited(MouseEvent e)  {
                btnHovered[idx] = false; btnPressed[idx] = false; ensureRunning();
            }
            @Override public void mousePressed(MouseEvent e) {
                btnPressed[idx] = true;
                if (rippleEnabled) spawnRipple(btnRipples[idx], e.getX(), e.getY(),
                        btn.getWidth(), btn.getHeight());
                ensureRunning();
            }
            @Override public void mouseReleased(MouseEvent e) { btnPressed[idx] = false; ensureRunning(); }
            @Override public void mouseClicked(MouseEvent e)  { bump(idx == UP); }
        });
    }

    // ============================================================ Pfeil-Button

    /** Up/Down-Pfeilbutton — malt sich vollständig selbst im F-Stil. */
    private final class FArrowButton extends JButton {

        private final int idx;     // UP oder DOWN

        FArrowButton(int idx) {
            this.idx = idx;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth(), h = getHeight();
                float hv = clampF((float) btnHover[idx]);
                float pv = clampF((float) btnPress[idx]);

                // Auf die abgerundete Außenform des Spinners clippen, damit
                // Hover-Füllung nicht über die Ecken blutet.
                float inset = Math.max(1f, rimStrokeWidth);
                RoundRectangle2D outer = new RoundRectangle2D.Float(
                        inset - getX(), inset - getY(),
                        FSpinner.this.getWidth()  - 2*inset,
                        FSpinner.this.getHeight() - 2*inset, arc, arc);
                Shape oldClip = g2.getClip();
                g2.clip(outer);

                // Hover-Füllung
                if (hv > 0.01f) {
                    g2.setColor(withAlpha(liquidColorTop, (int)(55 * hv)));
                    g2.fillRect(0, 0, w, h);
                }
                // Press-Sink
                if (pv > 0.01f) {
                    g2.setColor(withAlpha(liquidColorBottom, (int)(45 * pv)));
                    g2.fillRect(0, 0, w, h);
                }
                // Ripple
                List<Ripple> rl = btnRipples[idx];
                if (!rl.isEmpty()) {
                    Composite oc = g2.getComposite();
                    for (Ripple r : rl) {
                        float a = clampF(r.alpha * (rippleColor.getAlpha() / 255f));
                        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
                        g2.setColor(rippleColor);
                        float d = r.radius * 2f;
                        g2.fillOval((int)(r.x - r.radius), (int)(r.y - r.radius), (int) d, (int) d);
                    }
                    g2.setComposite(oc);
                }

                g2.setClip(oldClip);

                // Trennlinie zwischen Up und Down (auf dem Down-Button oben)
                if (idx == DOWN) {
                    g2.setColor(withAlpha(glassRim, (int)(70 * clampF((float) hoverProgress))));
                    g2.setStroke(new BasicStroke(0.8f));
                    g2.drawLine(3, 0, w - 3, 0);
                }

                paintArrow(g2, w, h, hv, pv);

            } finally {
                g2.dispose();
            }
        }

        private void paintArrow(Graphics2D g2, int w, int h, float hv, float pv) {
            int sink = (int) Math.round(pv);             // 1px Versatz beim Drücken
            int cx = w / 2 + sink;
            int cy = h / 2 + sink;
            int aw = Math.max(5, w / 4);
            int ah = Math.max(3, h / 5);

            int alpha = Math.min(255, 180 + (int)(60 * hv));
            g2.setColor(withAlpha(buttonIconColor, alpha));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int[] xs, ys;
            if (idx == UP) {
                xs = new int[]{ cx - aw, cx,      cx + aw };
                ys = new int[]{ cy + ah, cy - ah, cy + ah };
            } else {
                xs = new int[]{ cx - aw, cx,      cx + aw };
                ys = new int[]{ cy - ah, cy + ah, cy - ah };
            }
            g2.drawPolyline(xs, ys, 3);
        }
    }

    // ============================================================ Helpers

    private static float  clampF(float v)  { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
    private static Color withAlpha(Color c, int a) {
        a = a < 0 ? 0 : (a > 255 ? 255 : a);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        d.width  = Math.max(d.width,  160);
        d.height = Math.max(d.height, 46);
        return d;
    }

    private static final class Ripple {
        float x, y, radius, maxRadius, alpha;
    }

    // ============================================================ JavaBean API

    public Color getLiquidColorTop()             { return liquidColorTop; }
    public void  setLiquidColorTop(Color c)      { liquidColorTop = c; repaint(); }

    public Color getLiquidColorBottom()          { return liquidColorBottom; }
    public void  setLiquidColorBottom(Color c)   { liquidColorBottom = c; repaint(); }

    public Color getGlassRim()                   { return glassRim; }
    public void  setGlassRim(Color c)            { glassRim = c; repaint(); }

    public Color getGlassBody()                  { return glassBody; }
    public void  setGlassBody(Color c)           { glassBody = c; repaint(); }

    public Color getGlassHighlight()             { return glassHighlight; }
    public void  setGlassHighlight(Color c)      { glassHighlight = c; repaint(); }

    public Color getShadowColor()                { return shadowColor; }
    public void  setShadowColor(Color c)         { shadowColor = c; repaint(); }

    public Color getRippleColor()                { return rippleColor; }
    public void  setRippleColor(Color c)         { rippleColor = c; repaint(); }

    public Color getTextColor()                  { return textColor; }
    public void  setTextColor(Color c) {
        textColor = c;
        applyTextColors();
        repaint();
    }

    public Color getButtonIconColor()            { return buttonIconColor; }
    public void  setButtonIconColor(Color c)     { buttonIconColor = c; repaint(); }

    public FSpinnerVariant getVariant()          { return variant; }
    public void setVariant(FSpinnerVariant v) {
        if (v == null) v = FSpinnerVariant.STANDARD;
        variant = v;
        bgAlpha = v.bgAlpha;
        revalidate(); repaint();
    }

    public int  getArc()                         { return arc; }
    public void setArc(int v)                    { arc = Math.max(0, v); repaint(); }

    public int  getPadX()                        { return padX; }
    public void setPadX(int v) {
        padX = Math.max(0, v);
        if (editorField != null) editorField.setBorder(new EmptyBorder(padY, padX, padY, 6));
        revalidate(); repaint();
    }

    public int  getPadY()                        { return padY; }
    public void setPadY(int v) {
        padY = Math.max(0, v);
        if (editorField != null) editorField.setBorder(new EmptyBorder(padY, padX, padY, 6));
        revalidate(); repaint();
    }

    public int  getAccentHeight()                { return accentHeight; }
    public void setAccentHeight(int v)           { accentHeight = Math.max(1, v); repaint(); }

    public float getRimStrokeWidth()             { return rimStrokeWidth; }
    public void  setRimStrokeWidth(float v)      { rimStrokeWidth = Math.max(0.5f, v); repaint(); }

    public boolean isHoverEnabled()              { return hoverEnabled; }
    public void    setHoverEnabled(boolean b)    { hoverEnabled = b; if (!b) hovered = false; repaint(); }

    public boolean isRippleEnabled()             { return rippleEnabled; }
    public void    setRippleEnabled(boolean b)   { rippleEnabled = b; }

    public boolean isAccentVisible()             { return accentVisible; }
    public void    setAccentVisible(boolean b)   { accentVisible = b; repaint(); }

    public boolean isAnimated()                  { return animated; }
    public void    setAnimated(boolean b)        { animated = b; }

    public float getBgAlpha()                    { return bgAlpha; }
    public void  setBgAlpha(float v)             { bgAlpha = (float) clamp(v, 0, 255); repaint(); }

    public double getHoverEaseIn()               { return hoverEaseIn; }
    public void   setHoverEaseIn(double v)       { hoverEaseIn = clamp(v, 0.02, 1.0); }

    public double getHoverEaseOut()              { return hoverEaseOut; }
    public void   setHoverEaseOut(double v)      { hoverEaseOut = clamp(v, 0.02, 1.0); }

    public double getRippleSpeed()               { return rippleSpeed; }
    public void   setRippleSpeed(double v)       { rippleSpeed = clamp(v, 0.02, 0.5); }

    public double getRippleFade()                { return rippleFade; }
    public void   setRippleFade(double v)        { rippleFade = clamp(v, 0.005, 0.2); }
}
