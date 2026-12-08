package com.dan.finkfield;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Insets;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;

/**
 * <b>FInkField</b> &ndash; Textfeld im ReagenzglasBar-Glasstil, bei dem der Fokus
 * als Tinte ins Glas laeuft.
 *
 * <p>Visuelle Merkmale:</p>
 * <ul>
 *   <li><b>Tintenfuellung ab Cursorposition:</b> Beim Fokussieren faerbt sich der
 *       Glasrand von der Caret-Position aus nach beiden Seiten ein, bis er ganz
 *       gefuellt ist. Beim Fokusverlust laeuft die Tinte dorthin zurueck.</li>
 *   <li><b>Leuchtspur des Caret:</b> Bewegt sich die Schreibmarke, bleiben kurze,
 *       weich verblassende Leuchtbalken an den verlassenen Positionen zurueck.</li>
 *   <li><b>Fehler-Aufwallen:</b> Schlaegt die Validierung fehl, wallt die Tinte
 *       schnell rot auf, die Fluessigkeitslinie geraet in Wellenbewegung und
 *       kuehlt danach langsam wieder in die Grundfarbe ab.</li>
 *   <li><b>Zerfallender Platzhalter:</b> Der Placeholder verschwindet nicht, er
 *       loest sich in aufsteigende Tintenpartikel auf.</li>
 * </ul>
 *
 * <p>Alle Animationen laufen ueber <b>einen</b> 16&nbsp;ms-{@link Timer} mit der
 * Easing-Sprache der Bibliothek
 * ({@code progress += (target - progress) * speed}) und stoppen, sobald nichts
 * mehr zu bewegen ist.</p>
 *
 * <p>NetBeans-tauglich: oeffentlicher No-Arg-Konstruktor, JavaBean-Properties,
 * keine externen Assets, keine Konstruktor-Seiteneffekte.</p>
 *
 * <pre>
 * FInkField f = new FInkField();
 * f.setPlaceholder("E-Mail-Adresse");
 * f.setVariant(FInkFieldVariant.LABORATORY);
 * f.setValidator(FInkFieldValidator.all(
 *         FInkFieldValidator.notEmpty("Pflichtfeld"),
 *         FInkFieldValidator.email()));
 * </pre>
 *
 * @author com.dan
 */
public class FInkField extends JTextField {

    private static final long serialVersionUID = 1L;

    // =========================================================================
    //  Farben
    // =========================================================================
    private FInkFieldVariant variant = FInkFieldVariant.LABORATORY;

    /** Glasfuellung des Koerpers (fast transparent). */
    private Color glassBody = new Color(180, 220, 255, 32);
    /** Ungefuellter Glasrand. */
    private Color glassRim = new Color(140, 200, 255, 120);
    /** Linker Glanzstreifen. */
    private Color glassHighlight = new Color(255, 255, 255, 110);
    /** Textfarbe. */
    private Color textColor = new Color(0xF0, 0xF6, 0xFF);
    /** Farbe des Platzhalters. */
    private Color placeholderColor = new Color(190, 208, 224, 150);
    /** Farbe, in die die Tinte bei Validierungsfehlern aufwallt. */
    private Color errorInkColor = new Color(0xE0, 0x2B, 0x3C);
    /** Farbe der Fehlermeldung im Feld. */
    private Color errorTextColor = new Color(0xFF, 0x8A, 0x96);
    /** Leuchtfarbe der Caret-Spur; {@code null} = aus der Variante ableiten. */
    private Color trailColor = null;

    // =========================================================================
    //  Geometrie
    // =========================================================================
    private int arc = 16;
    private float rimStrokeWidth = 1.8f;
    private int horizontalPadding = 14;
    private int padTop = 18;
    private int padBottom = 14;
    /** Grundstaerke der Fluessigkeitslinie am unteren Rand. */
    private float liquidLineHeight = 2.6f;

    // =========================================================================
    //  Verhalten
    // =========================================================================
    private String placeholder = "";
    private FInkFieldValidator validator;
    private String errorMessage;
    private boolean inputValid = true;

    private boolean animated = true;
    private boolean inkFillEnabled = true;
    private boolean caretTrailEnabled = true;
    private boolean particlesEnabled = true;
    private boolean errorMessageVisible = true;
    private boolean placeholderHidesOnFocus = true;
    private boolean validateOnType = false;
    private boolean validateOnFocusLost = true;

    private double animationSpeed = 0.18;
    /** Easing der Tintenfuellung; kleiner = traeger fliessende Tinte. */
    private double inkFlowSpeed = 0.13;
    /** Easing des roten Aufwallens (schnell). */
    private double errorRiseSpeed = 0.34;
    /** Easing des Abkuehlens (langsam). */
    private double errorCoolSpeed = 0.035;
    /** Streuenergie des Placeholder-Zerfalls. */
    private float particleEnergy = 1.0f;
    /** Alpha-Abbau der Caret-Spur pro Frame. */
    private float trailFade = 0.075f;

    // =========================================================================
    //  Interner Animationszustand
    // =========================================================================
    private double hoverProgress = 0.0;
    private double focusProgress = 0.0;
    /** 0 = leeres Glas, 1 = Rand vollstaendig mit Tinte gefuellt. */
    private double inkProgress = 0.0;
    /** 0 = kalt, 1 = voll aufgewallt. */
    private double errorProgress = 0.0;
    private boolean errorRising = false;
    /** Phase der Wellenbewegung beim Aufwallen. */
    private double wavePhase = 0.0;
    /** 0 = Platzhalter unsichtbar, 1 = voll sichtbar. */
    private double placeholderAlpha = 1.0;

    private boolean hovered = false;
    private boolean focused = false;
    private boolean placeholderShowing = true;

    /** Ursprung der Tintenfuellung in Pixeln (Caret-Position beim Fokussieren). */
    private float inkOriginX = -1f;

    private float lastCaretX = -1f;
    private float lastCaretY = 0f;
    private float lastCaretH = 0f;

    private FInkParticleSystem particles;
    private Timer animTimer;
    /** Erst {@code true}, wenn der Konstruktor durch ist (updateUI-Schutz). */
    private boolean lookInstalled;

    // =========================================================================
    //  Konstruktoren
    // =========================================================================

    public FInkField() {
        super();
        init();
    }

    public FInkField(String placeholder) {
        super();
        init();
        setPlaceholder(placeholder);
    }

    public FInkField(String placeholder, int columns) {
        super(columns);
        init();
        setPlaceholder(placeholder);
    }

    private void init() {
        particles = new FInkParticleSystem();

        animTimer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
        animTimer.setRepeats(true);

        applyLook();

        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                focused = true;
                captureInkOrigin();
                updatePlaceholderState();
                ensureRunning();
            }
            @Override public void focusLost(FocusEvent e) {
                focused = false;
                lastCaretX = -1f;
                if (validateOnFocusLost) {
                    validateInput();
                }
                updatePlaceholderState();
                ensureRunning();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true;  ensureRunning(); }
            @Override public void mouseExited(MouseEvent e)  { hovered = false; ensureRunning(); }
            @Override public void mousePressed(MouseEvent e) {
                if (!focused) {
                    inkOriginX = e.getX();
                }
            }
        });

        addCaretListener(new CaretListener() {
            @Override public void caretUpdate(CaretEvent e) { onCaretMoved(); }
        });

        getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { onDocumentChanged(); }
            @Override public void removeUpdate(DocumentEvent e)  { onDocumentChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { onDocumentChanged(); }
        });

        placeholderShowing = placeholderTargetVisible();
        placeholderAlpha = placeholderShowing ? 1.0 : 0.0;
        lookInstalled = true;
    }

    /** Setzt das F-Aussehen (auch nach einem Look-and-Feel-Wechsel). */
    private void applyLook() {
        setOpaque(false);
        setDoubleBuffered(true);
        setForeground(textColor);
        setFont(getFont().deriveFont(15f));
        setCaretColor(variant.getInkEnd());
        setSelectionColor(new Color(
                variant.getInkEnd().getRed(), variant.getInkEnd().getGreen(),
                variant.getInkEnd().getBlue(), 90));
        setSelectedTextColor(new Color(0xF0, 0xF6, 0xFF));
        setBorder(new InkInsetBorder());
    }

    /**
     * Swing setzt bei Look-and-Feel-Wechseln Border und Farben zurueck &ndash;
     * hier wird das F-Aussehen erneut installiert.
     */
    @Override
    public void updateUI() {
        super.updateUI();
        if (!lookInstalled) {
            return;   // Aufruf aus dem Super-Konstruktor, Felder existieren noch nicht
        }
        applyLook();
        repaint();
    }

    // =========================================================================
    //  Ereignisse
    // =========================================================================

    private void onDocumentChanged() {
        updatePlaceholderState();
        if (validateOnType) {
            validateInput();
        }
        ensureRunning();
    }

    private void onCaretMoved() {
        if (!lookInstalled) {
            return;
        }
        Rectangle r = caretRect();
        if (r == null) {
            return;
        }
        if (caretTrailEnabled && animated && focused && lastCaretX >= 0f) {
            float dx = r.x - lastCaretX;
            if (Math.abs(dx) > 0.5f) {
                int steps = Math.min(5, Math.max(1, (int) (Math.abs(dx) / 3f)));
                for (int i = 1; i <= steps; i++) {
                    float t = i / (float) steps;
                    particles.addTrailDot(
                            lastCaretX + dx * t, lastCaretY, lastCaretH,
                            effectiveTrailColor(), trailFade);
                }
                ensureRunning();
            }
        }
        lastCaretX = r.x;
        lastCaretY = r.y;
        lastCaretH = r.height > 0 ? r.height : getFontMetrics(getFont()).getHeight();
    }

    /** Merkt sich die Caret-Position, ab der die Tinte einlaeuft. */
    private void captureInkOrigin() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                Rectangle r = caretRect();
                if (r != null) {
                    inkOriginX = r.x;
                    lastCaretX = r.x;
                    lastCaretY = r.y;
                    lastCaretH = r.height > 0 ? r.height
                            : getFontMetrics(getFont()).getHeight();
                } else if (inkOriginX < 0f) {
                    inkOriginX = horizontalPadding;
                }
                repaint();
            }
        });
    }

    private Rectangle caretRect() {
        try {
            Rectangle r = modelToView(getCaretPosition());
            if (r != null && r.height <= 0) {
                r.height = getFontMetrics(getFont()).getHeight();
            }
            return r;
        } catch (BadLocationException ex) {
            return null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    // =========================================================================
    //  Validierung
    // =========================================================================

    /**
     * Prueft den Inhalt mit dem gesetzten {@link FInkFieldValidator}.
     * Bei einem Fehler wallt die Tinte rot auf.
     *
     * <p>Der Name lautet bewusst nicht {@code validate()} &ndash; das waere
     * {@link java.awt.Container#validate()} und wuerde das Layout kaputt machen.</p>
     *
     * @return {@code true}, wenn die Eingabe gueltig ist
     */
    public boolean validateInput() {
        String text = getText() == null ? "" : getText();
        String msg = (validator == null) ? null : validator.validate(text);
        boolean ok = (msg == null);

        boolean oldValid = inputValid;
        String oldMsg = errorMessage;

        inputValid = ok;
        errorMessage = msg;

        if (ok) {
            errorRising = false;
            if (!animated) {
                errorProgress = 0.0;
            }
            ensureRunning();
            repaint();
        } else {
            flashError(msg);
        }

        firePropertyChange("inputValid", oldValid, ok);
        firePropertyChange("errorMessage", oldMsg, errorMessage);
        return ok;
    }

    /**
     * Laesst die Tinte unabhaengig vom Validator rot aufwallen &ndash;
     * z.&nbsp;B. nach einer serverseitigen Pruefung.
     *
     * @param message anzuzeigende Meldung, darf {@code null} sein
     */
    public void flashError(String message) {
        this.errorMessage = message;
        this.inputValid = false;
        this.errorRising = true;
        if (!animated) {
            this.errorProgress = 1.0;
            repaint();
            return;
        }
        ensureRunning();
        repaint();
    }

    /** Setzt den Fehlerzustand zurueck; die Tinte kuehlt ab. */
    public void clearError() {
        boolean oldValid = inputValid;
        String oldMsg = errorMessage;
        this.errorMessage = null;
        this.inputValid = true;
        this.errorRising = false;
        if (!animated) {
            this.errorProgress = 0.0;
        }
        ensureRunning();
        repaint();
        firePropertyChange("inputValid", oldValid, true);
        firePropertyChange("errorMessage", oldMsg, null);
    }

    /** {@code true}, solange die letzte Pruefung erfolgreich war. */
    public boolean isInputValid() { return inputValid; }

    /** Aktuelle Fehlermeldung oder {@code null}. */
    public String getErrorMessage() { return errorMessage; }

    // =========================================================================
    //  Placeholder-Zustand
    // =========================================================================

    private boolean placeholderTargetVisible() {
        boolean empty = getDocument() == null || getDocument().getLength() == 0;
        if (!empty) {
            return false;
        }
        return !(placeholderHidesOnFocus && focused);
    }

    private void updatePlaceholderState() {
        if (!lookInstalled) {
            return;
        }
        boolean target = placeholderTargetVisible();
        if (target == placeholderShowing) {
            return;
        }
        if (!target && particlesEnabled && animated && getWidth() > 0 && getHeight() > 0) {
            spawnPlaceholderDissolve();
            placeholderAlpha = 0.0;   // die Partikel uebernehmen ab hier
        }
        placeholderShowing = target;
        ensureRunning();
    }

    private void spawnPlaceholderDissolve() {
        if (placeholder == null || placeholder.isEmpty()) {
            return;
        }
        Font f = getFont();
        FontMetrics fm = getFontMetrics(f);
        Insets in = getInsets();
        particles.dissolveText(placeholder, f, in.left,
                placeholderBaseline(fm, in), placeholderColor, particleEnergy);
    }

    private float placeholderBaseline(FontMetrics fm, Insets in) {
        float centerY = in.top + (getHeight() - in.top - in.bottom) / 2f;
        return centerY + (fm.getAscent() - fm.getDescent()) / 2f;
    }

    // =========================================================================
    //  Animations-Loop (ein Timer fuer alles)
    // =========================================================================

    private void ensureRunning() {
        if (!animated) {
            hoverProgress = hovered ? 1.0 : 0.0;
            focusProgress = focused ? 1.0 : 0.0;
            inkProgress = (focused && inkFillEnabled) ? 1.0 : 0.0;
            errorProgress = inputValid ? 0.0 : 1.0;
            placeholderAlpha = placeholderShowing ? 1.0 : 0.0;
            particles.clear();
            if (animTimer != null && animTimer.isRunning()) {
                animTimer.stop();
            }
            repaint();
            return;
        }
        if (animTimer != null && !animTimer.isRunning()) {
            animTimer.start();
        }
    }

    private void tick() {
        double s = clamp(animationSpeed, 0.05, 0.40);

        double hTarget = hovered ? 1.0 : 0.0;
        double fTarget = focused ? 1.0 : 0.0;
        double iTarget = (focused && inkFillEnabled) ? 1.0 : 0.0;
        double pTarget = placeholderShowing ? 1.0 : 0.0;

        hoverProgress += (hTarget - hoverProgress) * s;
        focusProgress += (fTarget - focusProgress) * s;
        inkProgress += (iTarget - inkProgress) * clamp(inkFlowSpeed, 0.03, 0.40);
        placeholderAlpha += (pTarget - placeholderAlpha) * s;

        // Fehler: schnell aufwallen, langsam abkuehlen.
        if (errorRising) {
            errorProgress += (1.0 - errorProgress) * clamp(errorRiseSpeed, 0.05, 0.60);
            if (errorProgress > 0.985) {
                errorProgress = 1.0;
                errorRising = false;
            }
        } else {
            errorProgress += (0.0 - errorProgress) * clamp(errorCoolSpeed, 0.01, 0.30);
            if (errorProgress < 0.004) {
                errorProgress = 0.0;
            }
        }

        if (errorProgress > 0.0) {
            wavePhase += 0.24;
            if (wavePhase > Math.PI * 2000) {
                wavePhase = 0.0;
            }
        }

        boolean particlesActive = particles.update();

        boolean settled =
                Math.abs(hTarget - hoverProgress) < 0.004 &&
                Math.abs(fTarget - focusProgress) < 0.004 &&
                Math.abs(iTarget - inkProgress) < 0.004 &&
                Math.abs(pTarget - placeholderAlpha) < 0.004 &&
                errorProgress == 0.0 && !errorRising &&
                !particlesActive;

        if (settled) {
            hoverProgress = hTarget;
            focusProgress = fTarget;
            inkProgress = iTarget;
            placeholderAlpha = pTarget;
            animTimer.stop();
        }
        repaint();
    }

    /** Hebt die Box optisch an: das Maximum aus Hover und Fokus. */
    private double lift() {
        return Math.max(clamp(hoverProgress, 0, 1), clamp(focusProgress, 0, 1));
    }

    // =========================================================================
    //  Painting
    // =========================================================================

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();

        Graphics2D bg = (Graphics2D) g.create();
        try {
            paintGlassBackground(bg, w, h);
            paintInk(bg, w, h);
            particles.paintTrail(bg);
        } finally {
            bg.dispose();
        }

        // Standard-Textdarstellung (Text, Caret, Auswahl) ueber dem Glas.
        super.paintComponent(g);

        Graphics2D top = (Graphics2D) g.create();
        try {
            paintPlaceholder(top, w, h);
            paintRim(top, w, h);
            particles.paintParticles(top);
            paintErrorMessage(top, w, h);
        } finally {
            top.dispose();
        }
    }

    @Override
    protected void paintBorder(Graphics g) {
        // Der Rand wird in paintComponent() gemalt (paintRim).
    }

    private RoundRectangle2D bodyShape(int w, int h) {
        return new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, arc, arc);
    }

    /** Aussenglow, Glaskoerper und Glanzstreifen. */
    private void paintGlassBackground(Graphics2D g2, int w, int h) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        double lift = Math.max(lift(), errorProgress);
        Shape body = bodyShape(w, h);

        // Glow als Halo-Ring ausserhalb des Koerpers &ndash; darf nie in den
        // Textbereich bluten (bekannter Fallstrick bei Textfeldern).
        if (lift > 0.01) {
            float maxSpread = 9f;
            Area halo = new Area(new RoundRectangle2D.Float(
                    -maxSpread, -maxSpread, w + maxSpread * 2f, h + maxSpread * 2f,
                    arc + maxSpread, arc + maxSpread));
            halo.subtract(new Area(body));
            Shape oldClip = g2.getClip();
            g2.clip(halo);

            Color glow = blend(effectiveTrailColor(), errorInkColor, (float) errorProgress);
            int layers = 5;
            for (int i = layers; i >= 1; i--) {
                float frac = i / (float) layers;
                int alpha = (int) (72 * lift * (1f - frac));
                if (alpha <= 0) {
                    continue;
                }
                g2.setColor(withAlpha(glow, alpha));
                float spread = 2f + frac * 7f;
                g2.fill(new RoundRectangle2D.Float(
                        -spread, -spread, w + spread * 2f, h + spread * 2f,
                        arc + spread, arc + spread));
            }
            g2.setClip(oldClip);
        }

        // Glasfuellung
        g2.setColor(brighten(glassBody, (int) (18 * lift)));
        g2.fill(body);

        Shape oldClip = g2.getClip();
        g2.clip(body);

        // Linker Glanzstreifen
        int stripeW = Math.max(6, (int) (w * 0.18));
        g2.setPaint(new GradientPaint(
                0, 0, glassHighlight,
                stripeW, 0, withAlpha(glassHighlight, 0)));
        g2.fillRect(2, 2, stripeW, h - 4);

        g2.setClip(oldClip);
    }

    /**
     * Die Tinte: eine innere Faerbung und die Fluessigkeitslinie am unteren Rand,
     * beide auf das von der Cursorposition auswandernde Band geclippt.
     */
    private void paintInk(Graphics2D g2, int w, int h) {
        if (inkProgress <= 0.004) {
            return;
        }
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        Shape oldClip = g2.getClip();
        g2.clip(bodyShape(w, h));
        g2.clip(inkBand(w, h));

        Color left = inkLeft();
        Color right = inkRight();

        // Innere Faerbung: von unten aufsteigender, sehr dezenter Tintenschleier.
        Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, (float) (0.16 * inkProgress)));
        g2.setPaint(new GradientPaint(0, h * 0.35f, withAlpha(left, 0), 0, h, right));
        g2.fillRect(0, 0, w, h);
        g2.setComposite(oldComp);

        // Fluessigkeitslinie am unteren Rand, bei Fehlern in Wellenbewegung.
        float lineH = (float) (liquidLineHeight + 2.4 * lift() + 1.4 * errorProgress);
        float lineY = h - lineH - 2.5f;
        g2.setPaint(new GradientPaint(0, lineY, left, w, lineY, right));

        if (errorProgress > 0.01) {
            float amp = (float) (3.4 * errorProgress);
            Path2D.Float wave = new Path2D.Float();
            float x0 = 6f;
            float x1 = w - 6f;
            wave.moveTo(x0, lineY + waveOffset(x0, amp));
            for (float x = x0; x <= x1; x += 3f) {
                wave.lineTo(x, lineY + waveOffset(x, amp));
            }
            wave.lineTo(x1, lineY + lineH + waveOffset(x1, amp));
            for (float x = x1; x >= x0; x -= 3f) {
                wave.lineTo(x, lineY + lineH + waveOffset(x, amp));
            }
            wave.closePath();
            g2.fill(wave);
        } else {
            g2.fill(new RoundRectangle2D.Float(6f, lineY, w - 12f, lineH, lineH, lineH));
        }

        g2.setClip(oldClip);
    }

    private float waveOffset(float x, float amp) {
        return (float) (Math.sin(x * 0.055 + wavePhase) * amp
                + Math.sin(x * 0.021 - wavePhase * 0.6) * amp * 0.45);
    }

    /**
     * Der Glasrand: erst der ungefuellte Grundrand, darueber der eingefaerbte
     * Teil, der auf das Tintenband geclippt ist.
     */
    private void paintRim(Graphics2D g2, int w, int h) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        Stroke oldStroke = g2.getStroke();
        Paint oldPaint = g2.getPaint();
        Shape oldClip = g2.getClip();

        RoundRectangle2D rimShape =
                new RoundRectangle2D.Float(1f, 1f, w - 2.5f, h - 2.5f, arc, arc);

        // 1) Grundrand (ungefuellt)
        g2.setColor(brighten(glassRim, (int) (30 * lift())));
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.draw(rimShape);

        // 2) Tintenrand ab Cursorposition
        if (inkProgress > 0.004) {
            g2.clip(inkBand(w, h));
            float sw = rimStrokeWidth + 0.9f + (float) (0.6 * errorProgress);

            // weicher Schein unter dem Tintenrand
            g2.setStroke(new BasicStroke(sw + 3.2f));
            g2.setPaint(new GradientPaint(0, 0, withAlpha(inkLeft(), 60),
                    w, 0, withAlpha(inkRight(), 60)));
            g2.draw(rimShape);

            g2.setStroke(new BasicStroke(sw));
            g2.setPaint(new GradientPaint(0, 0, inkLeft(), w, 0, inkRight()));
            g2.draw(rimShape);

            g2.setClip(oldClip);
        }

        g2.setStroke(oldStroke);
        g2.setPaint(oldPaint);
    }

    /** Das Band, das sich von {@link #inkOriginX} aus nach beiden Seiten oeffnet. */
    private Shape inkBand(int w, int h) {
        float origin = inkOriginX >= 0f ? inkOriginX : horizontalPadding;
        float maxReach = Math.max(origin, w - origin) + arc + 4f;
        float reach = (float) (inkProgress * maxReach);
        return new Rectangle2D.Float(origin - reach, -20f, reach * 2f, h + 40f);
    }

    private void paintPlaceholder(Graphics2D g2, int w, int h) {
        if (placeholder == null || placeholder.isEmpty() || placeholderAlpha <= 0.01) {
            return;
        }
        if (getDocument() != null && getDocument().getLength() > 0) {
            return;
        }
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Font f = getFont();
        FontMetrics fm = getFontMetrics(f);
        Insets in = getInsets();

        g2.setFont(f);
        g2.setColor(scaleAlpha(placeholderColor, (float) clamp(placeholderAlpha, 0, 1)));
        g2.drawString(placeholder, in.left, placeholderBaseline(fm, in));
    }

    private void paintErrorMessage(Graphics2D g2, int w, int h) {
        if (!errorMessageVisible || errorMessage == null || errorMessage.isEmpty()
                || errorProgress <= 0.02) {
            return;
        }
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Font small = getFont().deriveFont(Font.PLAIN, Math.max(9.5f, getFont().getSize2D() - 4.5f));
        g2.setFont(small);
        FontMetrics fm = g2.getFontMetrics(small);

        String msg = errorMessage;
        int maxW = w - horizontalPadding * 2;
        while (fm.stringWidth(msg) > maxW && msg.length() > 4) {
            msg = msg.substring(0, msg.length() - 2);
        }
        if (!msg.equals(errorMessage)) {
            msg = msg + "\u2026";
        }

        int x = w - horizontalPadding - fm.stringWidth(msg);
        int y = Math.max(fm.getAscent() + 1, padTop - 4);
        g2.setColor(scaleAlpha(errorTextColor, (float) clamp(errorProgress, 0, 1)));
        g2.drawString(msg, x, y);
    }

    private Color inkLeft() {
        return blend(variant.getInkStart(), errorInkColor, (float) errorProgress);
    }

    private Color inkRight() {
        return blend(variant.getInkEnd(), errorInkColor, (float) errorProgress);
    }

    private Color effectiveTrailColor() {
        return trailColor != null ? trailColor : variant.getTrailColor();
    }

    // =========================================================================
    //  Groesse und Border
    // =========================================================================

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(240, d.width), Math.max(56, d.height));
    }

    /** Liefert nur die Insets; gemalt wird der Rand in {@link #paintRim}. */
    private final class InkInsetBorder implements Border {
        @Override public Insets getBorderInsets(Component c) {
            return new Insets(padTop, horizontalPadding, padBottom, horizontalPadding);
        }
        @Override public boolean isBorderOpaque() { return false; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            // bewusst leer
        }
    }

    // =========================================================================
    //  JavaBean-Properties
    // =========================================================================

    public FInkFieldVariant getVariant() { return variant; }
    public void setVariant(FInkFieldVariant v) {
        FInkFieldVariant old = this.variant;
        this.variant = (v == null) ? FInkFieldVariant.LABORATORY : v;
        setCaretColor(this.variant.getInkEnd());
        setSelectionColor(new Color(
                this.variant.getInkEnd().getRed(), this.variant.getInkEnd().getGreen(),
                this.variant.getInkEnd().getBlue(), 90));
        firePropertyChange("variant", old, this.variant);
        repaint();
    }

    public String getPlaceholder() { return placeholder == null ? "" : placeholder; }
    public void setPlaceholder(String p) {
        String old = this.placeholder;
        this.placeholder = (p == null) ? "" : p;
        firePropertyChange("placeholder", old, this.placeholder);
        repaint();
    }

    public FInkFieldValidator getValidator() { return validator; }
    public void setValidator(FInkFieldValidator v) { this.validator = v; }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { if (c != null) { this.glassBody = c; repaint(); } }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { if (c != null) { this.glassRim = c; repaint(); } }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { if (c != null) { this.glassHighlight = c; repaint(); } }

    public Color getTextColor() { return textColor; }
    public void setTextColor(Color c) {
        if (c != null) { this.textColor = c; setForeground(c); repaint(); }
    }

    public Color getPlaceholderColor() { return placeholderColor; }
    public void setPlaceholderColor(Color c) { if (c != null) { this.placeholderColor = c; repaint(); } }

    public Color getErrorInkColor() { return errorInkColor; }
    public void setErrorInkColor(Color c) { if (c != null) { this.errorInkColor = c; repaint(); } }

    public Color getErrorTextColor() { return errorTextColor; }
    public void setErrorTextColor(Color c) { if (c != null) { this.errorTextColor = c; repaint(); } }

    public Color getTrailColor() { return trailColor; }
    public void setTrailColor(Color c) { this.trailColor = c; repaint(); }

    public int getArc() { return arc; }
    public void setArc(int a) { this.arc = Math.max(0, a); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float f) { this.rimStrokeWidth = Math.max(0.5f, f); repaint(); }

    public int getHorizontalPadding() { return horizontalPadding; }
    public void setHorizontalPadding(int p) {
        this.horizontalPadding = Math.max(0, p);
        setBorder(new InkInsetBorder());
        revalidate();
        repaint();
    }

    public int getPadTop() { return padTop; }
    public void setPadTop(int p) {
        this.padTop = Math.max(0, p);
        setBorder(new InkInsetBorder());
        revalidate();
        repaint();
    }

    public int getPadBottom() { return padBottom; }
    public void setPadBottom(int p) {
        this.padBottom = Math.max(0, p);
        setBorder(new InkInsetBorder());
        revalidate();
        repaint();
    }

    public float getLiquidLineHeight() { return liquidLineHeight; }
    public void setLiquidLineHeight(float f) { this.liquidLineHeight = Math.max(0f, f); repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { this.animated = b; ensureRunning(); }

    public boolean isInkFillEnabled() { return inkFillEnabled; }
    public void setInkFillEnabled(boolean b) { this.inkFillEnabled = b; ensureRunning(); }

    public boolean isCaretTrailEnabled() { return caretTrailEnabled; }
    public void setCaretTrailEnabled(boolean b) {
        this.caretTrailEnabled = b;
        if (!b) { particles.clear(); repaint(); }
    }

    public boolean isParticlesEnabled() { return particlesEnabled; }
    public void setParticlesEnabled(boolean b) { this.particlesEnabled = b; }

    public boolean isErrorMessageVisible() { return errorMessageVisible; }
    public void setErrorMessageVisible(boolean b) { this.errorMessageVisible = b; repaint(); }

    public boolean isPlaceholderHidesOnFocus() { return placeholderHidesOnFocus; }
    public void setPlaceholderHidesOnFocus(boolean b) {
        this.placeholderHidesOnFocus = b;
        updatePlaceholderState();
    }

    public boolean isValidateOnType() { return validateOnType; }
    public void setValidateOnType(boolean b) { this.validateOnType = b; }

    public boolean isValidateOnFocusLost() { return validateOnFocusLost; }
    public void setValidateOnFocusLost(boolean b) { this.validateOnFocusLost = b; }

    public double getAnimationSpeed() { return animationSpeed; }
    public void setAnimationSpeed(double s) { this.animationSpeed = clamp(s, 0.05, 0.40); }

    public double getInkFlowSpeed() { return inkFlowSpeed; }
    public void setInkFlowSpeed(double s) { this.inkFlowSpeed = clamp(s, 0.03, 0.40); }

    public double getErrorRiseSpeed() { return errorRiseSpeed; }
    public void setErrorRiseSpeed(double s) { this.errorRiseSpeed = clamp(s, 0.05, 0.60); }

    public double getErrorCoolSpeed() { return errorCoolSpeed; }
    public void setErrorCoolSpeed(double s) { this.errorCoolSpeed = clamp(s, 0.01, 0.30); }

    public float getParticleEnergy() { return particleEnergy; }
    public void setParticleEnergy(float e) { this.particleEnergy = Math.max(0.2f, Math.min(3f, e)); }

    public float getTrailFade() { return trailFade; }
    public void setTrailFade(float f) { this.trailFade = Math.max(0.01f, Math.min(0.5f, f)); }

    /** Zugriff auf die Partikel-Engine (Feinjustage von Auftrieb und Turbulenz). */
    public FInkParticleSystem getParticleSystem() { return particles; }

    // =========================================================================
    //  Utilities
    // =========================================================================

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static int clampByte(int v) { return v < 0 ? 0 : (v > 255 ? 255 : v); }

    private static Color withAlpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), clampByte(a));
    }

    private static Color scaleAlpha(Color c, float factor) {
        return withAlpha(c, (int) (c.getAlpha() * Math.max(0f, Math.min(1f, factor))));
    }

    private static Color brighten(Color c, int d) {
        return new Color(clampByte(c.getRed() + d), clampByte(c.getGreen() + d),
                clampByte(c.getBlue() + d), c.getAlpha());
    }

    private static Color blend(Color a, Color b, float t) {
        t = t < 0f ? 0f : (t > 1f ? 1f : t);
        return new Color(
                clampByte((int) (a.getRed()   + (b.getRed()   - a.getRed())   * t)),
                clampByte((int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t)),
                clampByte((int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t)),
                clampByte((int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t)));
    }
}
