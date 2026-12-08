package com.dan.fmolecule;

import com.dan.ficons.FIcon;
import com.dan.ficons.FIconType;
import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;
import com.dan.ftextarea.FTextArea;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Radialmenue im Molekuelbild: ein Glaskern in der Mitte, die Menuepunkte sind
 * Atome, die an elastischen Bindungen haengen.
 *
 * <p><b>Physik.</b> Jedes Atom ist ein Feder-Daempfer-System
 * ({@code v += (ziel - pos) * k; v *= d; pos += v}), kein linearer Tween. Der
 * Start ist pro Atom gestaffelt ({@link #setStaggerFrames(int)}), das leichte
 * Ueberschwingen kommt aus {@link FAnimationConfig#overshoot}. Die Bindungen
 * sind quadratische Bezierkurven, deren Kontrollpunkt dem Atom mit weicherer
 * Feder nachlaeuft &mdash; daraus entsteht das Durchhaengen beim Ausklappen und
 * das Peitschen beim Bremsen. Bindungsdicke und -farbe folgen der Spannung:
 * gestauchte Bindungen sind dick und primaerfarben, ueberdehnte duenn und
 * akzentfarben.</p>
 *
 * <p><b>Interaktion.</b> Klick auf den Kern klappt auf/zu. Klick auf ein Blatt
 * feuert {@link FMoleculeMenuListener#atomActivated}. Klick auf ein Atom mit
 * Kindern macht dieses zum neuen Kern: die Geschwister kollabieren nach innen,
 * die Kinder springen heraus. Rechtsklick, Escape oder Klick auf den Kern
 * gehen eine Ebene zurueck. Der Kern selbst laesst sich ziehen &mdash; das
 * ganze Molekuel folgt mit Traegheit wie ein Mobile und federt zurueck.</p>
 *
 * <p><b>Idle-Stop.</b> Der 16-ms-Timer haelt an, sobald nichts mehr zu
 * animieren ist. Im aufgeklappten Zustand laufen Eigenrotation, Atmen und
 * Funken weiter; wer das nicht will, setzt {@link #setIdleAnimated(boolean)}
 * auf {@code false} &mdash; dann steht die Komponente nach dem Einrasten
 * wirklich still.</p>
 *
 * <p>Farben, Schrift und Easing kommen live aus {@link FTheme}; ein
 * ThemeListener wird in {@code addNotify()} registriert und in
 * {@code removeNotify()} wieder abgemeldet.</p>
 *
 * @author com.dan
 */
public class FMoleculeMenu extends JComponent {

    private static final long serialVersionUID = 1L;

    // ------------------------------------------------------------------ Modell

    private FMoleculeModel model;
    private final List<FMoleculeMenuListener> listeners = new ArrayList<FMoleculeMenuListener>();

    /** Pfad der aufgeklappten Kerne; leer = Wurzelschale. */
    private final List<FMoleculeAtom> shellPath = new ArrayList<FMoleculeAtom>();

    // -------------------------------------------------------------- Geometrie

    private FShellLayout shellLayout = FShellLayout.RING;
    private int radius = 120;
    private int atomSize = 30;
    private int nucleusSize = 58;
    private double startAngleDeg = -90.0;

    // ------------------------------------------------------------- Animation

    private boolean open = true;
    private boolean animated = true;
    private boolean idleAnimated = true;
    private boolean glowEnabled = true;
    private boolean sparksEnabled = true;
    private boolean bubblesEnabled = true;
    private boolean labelsVisible = true;
    private boolean badgesVisible = true;
    private boolean dragEnabled = true;

    private double rotationSpeed = 0.0016;     // Radiant pro Frame
    private double wobbleAmplitude = 3.2;      // Pixel
    private double springStiffness = 0.17;
    private double springDamping = 0.80;
    private int staggerFrames = 3;
    private double neighborRepel = 0.11;       // Radiant

    // ----------------------------------------------------------- Laufzustand

    private final List<AtomState> states = new ArrayList<AtomState>();
    private final List<AtomState> dying = new ArrayList<AtomState>();
    private final List<Ripple> ripples = new ArrayList<Ripple>();
    private final List<Bubble> bubbles = new ArrayList<Bubble>();

    private double nucX, nucY, nucVx, nucVy;
    private double homeX, homeY;
    private boolean geometryReady;

    private double rotation;
    private long frame;
    private String hoveredId;
    private int focusIndex = -1;
    private boolean nucleusHover;
    private boolean draggingNucleus;
    private double dragDx, dragDy;
    private double nucleusPress;

    private final Random random = new Random(4711L);
    private Timer timer;

    // ------------------------------------------------------------ Theme-Cache

    private Color cPrimary, cAccent, cGlassRim, cGlassBody, cHighlight;
    private Color cText, cTextMuted, cRipple, cGlow, cShadow, cSurface, cBackground;
    private float glassFillAlpha = 70f;
    private float rimStroke = 1.6f;
    private int labelArc = 16;
    private double easeIn = 0.18;
    private double easeOut = 0.14;
    private double rippleSpeed = 0.14;
    private double rippleFade = 0.045;
    private double overshoot = 0.10;
    private double settleThreshold = 0.004;
    private int timerInterval = 16;
    private Font labelFont;

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            syncTheme();
            ensureTimer();
            repaint();
        }
    };

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            if (FMoleculeModel.PROP_ATOMS.equals(evt.getPropertyName())) {
                rebuildShell(currentAtoms(), false);
            }
            ensureTimer();
            repaint();
        }
    };

    // ============================================================ Konstruktion

    public FMoleculeMenu() {
        this(new DefaultFMoleculeModel(
                FMoleculeAtom.of("neu", "Hinzufügen", FIconType.ADD),
                FMoleculeAtom.of("suchen", "Suchen", FIconType.SEARCH),
                FMoleculeAtom.of("db", "Datenbank", FIconType.DATABASE),
                FMoleculeAtom.of("geo", "Karte", FIconType.GEO),
                FMoleculeAtom.of("einst", "Einstellungen", FIconType.SETTINGS),
                FMoleculeAtom.of("speichern", "Speichern", FIconType.SAVE)));
    }

    public FMoleculeMenu(FMoleculeModel model) {
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        syncTheme();
        installInput();
        setModel(model);
        timer = new Timer(timerInterval, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
    }

    private void installInput() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                handlePress(e.getX(), e.getY(), e.getButton());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                handleRelease(e.getX(), e.getY(), e.getButton());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setHovered(null);
                nucleusHover = false;
                ensureTimer();
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                handleMove(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                handleDrag(e.getX(), e.getY());
            }
        });
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKey(e.getKeyCode());
            }
        });
    }

    // ================================================================== Theme

    private void syncTheme() {
        FTheme t = FTheme.getInstance();
        cPrimary = t.getPrimary();
        cAccent = t.getAccent();
        cGlassRim = t.getGlassRim();
        cGlassBody = t.getGlassBody();
        cHighlight = t.getGlassHighlight();
        cText = t.getText();
        cTextMuted = t.getTextMuted();
        cRipple = t.getRipple();
        cGlow = t.getGlow();
        cShadow = t.getShadow();
        cSurface = t.getSurface();
        cBackground = t.getBackground();
        glassFillAlpha = t.getGlassFillAlpha();
        labelFont = t.getFont(FFontRole.LABEL);

        FGeometryConfig geo = t.getGeometryConfig();
        if (geo != null) {
            rimStroke = geo.rimStrokeWidth;
            labelArc = geo.arc;
        }
        FAnimationConfig anim = t.getAnimationConfig();
        if (anim != null) {
            easeIn = clamp(anim.hoverEaseIn, 0.02, 1.0);
            easeOut = clamp(anim.hoverEaseOut, 0.02, 1.0);
            rippleSpeed = anim.rippleSpeed;
            rippleFade = anim.rippleFade;
            overshoot = clamp(anim.overshoot, 0.0, 0.30);
            settleThreshold = Math.max(0.0001, anim.settleThreshold);
            int iv = Math.max(8, anim.timerIntervalMs);
            if (iv != timerInterval) {
                timerInterval = iv;
                if (timer != null) {
                    timer.setDelay(iv);
                }
            }
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        syncTheme();
        ensureTimer();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        if (timer != null) {
            timer.stop();
        }
        super.removeNotify();
    }

    // ================================================================= Modell

    public FMoleculeModel getModel() {
        return model;
    }

    public void setModel(FMoleculeModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model == null ? new DefaultFMoleculeModel() : model;
        this.model.addPropertyChangeListener(modelListener);
        shellPath.clear();
        rebuildShell(currentAtoms(), false);
        ensureTimer();
        repaint();
    }

    private List<FMoleculeAtom> currentAtoms() {
        if (shellPath.isEmpty()) {
            return model.getRootAtoms();
        }
        return shellPath.get(shellPath.size() - 1).getChildren();
    }

    /** Das Atom, das aktuell den Kern bildet, oder {@code null} in der Wurzelschale. */
    public FMoleculeAtom getCurrentNucleus() {
        return shellPath.isEmpty() ? null : shellPath.get(shellPath.size() - 1);
    }

    /** Tiefe der aktuellen Schale; 0 = Wurzel. */
    public int getShellDepth() {
        return shellPath.size();
    }

    /**
     * Macht ein Atom mit Kindern zum neuen Kern. Ohne Kinder passiert nichts.
     *
     * @return {@code true}, wenn die Schale gewechselt hat
     */
    public boolean enterShell(FMoleculeAtom atom) {
        if (atom == null || !atom.hasChildren()) {
            return false;
        }
        shellPath.add(atom);
        rebuildShell(atom.getChildren(), true);
        open = true;
        fireShellChanged(atom);
        ensureTimer();
        repaint();
        return true;
    }

    /**
     * Geht eine Ebene zurueck. In der Wurzelschale klappt das Menue stattdessen zu.
     *
     * @return {@code true}, wenn die Schale gewechselt hat
     */
    public boolean goBack() {
        if (shellPath.isEmpty()) {
            if (open) {
                setOpen(false);
            }
            return false;
        }
        shellPath.remove(shellPath.size() - 1);
        rebuildShell(currentAtoms(), true);
        fireShellChanged(getCurrentNucleus());
        ensureTimer();
        repaint();
        return true;
    }

    /** Springt direkt in die Wurzelschale zurueck. */
    public void resetToRoot() {
        if (shellPath.isEmpty()) {
            return;
        }
        shellPath.clear();
        rebuildShell(currentAtoms(), true);
        fireShellChanged(null);
        ensureTimer();
        repaint();
    }

    private void rebuildShell(List<FMoleculeAtom> atoms, boolean animateOut) {
        if (animateOut) {
            for (int i = 0; i < states.size(); i++) {
                AtomState s = states.get(i);
                s.dying = true;
                s.scaleTarget = 0f;
                dying.add(s);
            }
        }
        states.clear();
        hoveredId = null;
        focusIndex = -1;
        for (int i = 0; i < atoms.size(); i++) {
            AtomState s = new AtomState(atoms.get(i), i);
            s.x = nucX;
            s.y = nucY;
            s.cx = nucX;
            s.cy = nucY;
            s.delay = open ? i * Math.max(0, staggerFrames) : 0;
            s.wobblePhase = i * 1.7;
            states.add(s);
        }
    }

    // ============================================================== Zustaende

    public boolean isOpen() {
        return open;
    }

    /** Klappt die Schale auf oder zu (die Atome fahren dabei in den Kern). */
    public void setOpen(boolean open) {
        if (this.open == open) {
            return;
        }
        this.open = open;
        if (open) {
            for (int i = 0; i < states.size(); i++) {
                states.get(i).delay = i * Math.max(0, staggerFrames);
            }
        } else {
            setHovered(null);
        }
        firePropertyChange("open", !open, open);
        ensureTimer();
        repaint();
    }

    public void toggleOpen() {
        setOpen(!open);
    }

    /** Startet den gestaffelten Auffahr-Effekt neu (fuer Demos/Intros). */
    public void playIntro() {
        for (int i = 0; i < states.size(); i++) {
            AtomState s = states.get(i);
            s.x = nucX;
            s.y = nucY;
            s.vx = 0;
            s.vy = 0;
            s.cx = nucX;
            s.cy = nucY;
            s.scale = 0f;
            s.scaleTarget = 0f;
            s.delay = i * Math.max(1, staggerFrames);
        }
        open = true;
        ensureTimer();
        repaint();
    }

    // ================================================================ Eingabe

    private void handleMove(int mx, int my) {
        syncGeometry();
        nucleusHover = dist(mx, my, nucX, nucY) <= nucleusSize * 0.5 + 2;
        AtomState hit = hitAtom(mx, my);
        setHovered(hit == null ? null : hit.atom.getId());
        setCursor(Cursor.getPredefinedCursor(
                (hit != null || nucleusHover) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        ensureTimer();
    }

    private void handlePress(int mx, int my, int button) {
        syncGeometry();
        if (button == MouseEvent.BUTTON1 && dragEnabled
                && dist(mx, my, nucX, nucY) <= nucleusSize * 0.5 + 2) {
            draggingNucleus = true;
            dragDx = nucX - mx;
            dragDy = nucY - my;
            nucleusPress = 1.0;
        }
        AtomState hit = hitAtom(mx, my);
        if (hit != null) {
            hit.press = 1.0;
        }
        ensureTimer();
    }

    private void handleDrag(int mx, int my) {
        if (draggingNucleus) {
            nucX = mx + dragDx;
            nucY = my + dragDy;
            nucVx = 0;
            nucVy = 0;
            ensureTimer();
            repaint();
        } else {
            handleMove(mx, my);
        }
    }

    private void handleRelease(int mx, int my, int button) {
        boolean wasDragging = draggingNucleus;
        double travelled = wasDragging ? dist(nucX, nucY, homeX, homeY) : 0;
        draggingNucleus = false;
        nucleusPress = 0.0;
        if (wasDragging && travelled > 6) {
            // Das war eine Ziehbewegung, kein Klick.
            ensureTimer();
            return;
        }
        handleClick(mx, my, button);
    }

    /**
     * Gemeinsamer Klick-Pfad fuer echte Maus und Test-Hook.
     *
     * @param button {@link MouseEvent#BUTTON1} oder {@link MouseEvent#BUTTON3}
     */
    private void handleClick(int mx, int my, int button) {
        syncGeometry();
        if (button == MouseEvent.BUTTON3) {
            goBack();
            return;
        }
        if (dist(mx, my, nucX, nucY) <= nucleusSize * 0.5 + 2) {
            addRipple(nucX, nucY);
            if (!shellPath.isEmpty()) {
                goBack();
            } else {
                toggleOpen();
            }
            return;
        }
        AtomState hit = hitAtom(mx, my);
        if (hit == null) {
            return;
        }
        activate(hit);
    }

    private void activate(AtomState s) {
        if (!s.atom.isEnabled()) {
            s.reject = 14;                       // abklingendes Zittern
            addRipple(s.x, s.y);
            ensureTimer();
            repaint();
            return;
        }
        addRipple(s.x, s.y);
        if (bubblesEnabled) {
            spawnBubbles(s.x, s.y);
        }
        if (s.atom.hasChildren()) {
            enterShell(s.atom);
        } else {
            fireAtomActivated(s.atom);
            ensureTimer();
            repaint();
        }
    }

    private void handleKey(int code) {
        if (states.isEmpty()) {
            return;
        }
        switch (code) {
            case KeyEvent.VK_ESCAPE:
                goBack();
                break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_DOWN:
                focusIndex = (focusIndex + 1 + states.size()) % states.size();
                setHovered(states.get(focusIndex).atom.getId());
                break;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_UP:
                focusIndex = (focusIndex <= 0 ? states.size() : focusIndex) - 1;
                setHovered(states.get(focusIndex).atom.getId());
                break;
            case KeyEvent.VK_ENTER:
            case KeyEvent.VK_SPACE:
                if (focusIndex >= 0 && focusIndex < states.size()) {
                    activate(states.get(focusIndex));
                } else {
                    toggleOpen();
                }
                break;
            default:
                return;
        }
        ensureTimer();
        repaint();
    }

    private AtomState hitAtom(int mx, int my) {
        if (!open) {
            return null;
        }
        AtomState best = null;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < states.size(); i++) {
            AtomState s = states.get(i);
            if (s.scale < 0.25f) {
                continue;
            }
            double r = atomSize * 0.5 * s.scale + 3;
            double d = dist(mx, my, s.x, s.y);
            if (d <= r && d < bestD) {
                bestD = d;
                best = s;
            }
        }
        return best;
    }

    private void setHovered(String id) {
        if (id == null ? hoveredId == null : id.equals(hoveredId)) {
            return;
        }
        hoveredId = id;
        FMoleculeAtom atom = id == null ? null : findState(id) == null ? null : findState(id).atom;
        fireAtomHovered(atom);
        repaint();
    }

    private AtomState findState(String id) {
        for (int i = 0; i < states.size(); i++) {
            if (states.get(i).atom.getId().equals(id)) {
                return states.get(i);
            }
        }
        return null;
    }

    // ============================================================== Animation

    private void ensureTimer() {
        if (timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    private void syncGeometry() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        homeX = w * 0.5;
        homeY = h * 0.5;
        if (!geometryReady) {
            geometryReady = true;
            nucX = homeX;
            nucY = homeY;
            for (int i = 0; i < states.size(); i++) {
                AtomState s = states.get(i);
                s.x = nucX;
                s.y = nucY;
                s.cx = nucX;
                s.cy = nucY;
            }
        }
    }

    private void tick() {
        syncGeometry();
        frame++;

        if (animated && open && idleAnimated) {
            rotation += rotationSpeed;
        }

        // Kern federt nach Hause zurueck (Mobile-Effekt beim Ziehen).
        if (!draggingNucleus && geometryReady) {
            nucVx = (nucVx + (homeX - nucX) * 0.14) * 0.78;
            nucVy = (nucVy + (homeY - nucY) * 0.14) * 0.78;
            nucX += nucVx;
            nucY += nucVy;
            if (Math.abs(nucVx) < 0.01 && Math.abs(nucX - homeX) < 0.05) {
                nucX = homeX;
                nucVx = 0;
            }
            if (Math.abs(nucVy) < 0.01 && Math.abs(nucY - homeY) < 0.05) {
                nucY = homeY;
                nucVy = 0;
            }
        }

        AtomState hovered = hoveredId == null ? null : findState(hoveredId);
        int count = states.size();
        double stiff = springStiffness * (1.0 + overshoot);
        double damp = clamp(springDamping - overshoot * 0.15, 0.55, 0.96);

        for (int i = 0; i < count; i++) {
            AtomState s = states.get(i);
            if (s.delay > 0) {
                s.delay--;
                s.tx = nucX;
                s.ty = nucY;
                s.scaleTarget = 0f;
            } else {
                s.scaleTarget = open ? 1f : 0f;
                if (open) {
                    double angle = Math.toRadians(startAngleDeg) + rotation
                            + shellLayout.angle(i, count)
                            + repelOffset(s, hovered, i, count);
                    double rr = radius * shellLayout.radiusFactor(i, count);
                    if (animated && idleAnimated) {
                        rr += Math.sin(frame * 0.045 + s.wobblePhase) * wobbleAmplitude;
                        angle += Math.sin(frame * 0.031 + s.wobblePhase) * 0.018;
                    }
                    rr += s.hover * 8.0;                      // Hover schiebt leicht nach aussen
                    s.tx = nucX + Math.cos(angle) * rr;
                    s.ty = nucY + Math.sin(angle) * rr;
                    s.expected = rr;
                } else {
                    s.tx = nucX;
                    s.ty = nucY;
                }
            }
            integrate(s, stiff, damp);
            boolean isHover = hovered == s;
            if (animated) {
                s.hover += ((isHover ? 1.0 : 0.0) - s.hover) * (isHover ? easeIn : easeOut);
                s.press *= 0.86;
            } else {
                s.hover = isHover ? 1.0 : 0.0;
                s.press = 0.0;
            }
            if (s.reject > 0) {
                s.reject--;
            }
            updateSpark(s);
        }

        for (Iterator<AtomState> it = dying.iterator(); it.hasNext(); ) {
            AtomState s = it.next();
            s.tx = nucX;
            s.ty = nucY;
            s.scaleTarget = 0f;
            integrate(s, stiff, damp);
            s.hover += (0.0 - s.hover) * easeOut;
            if (s.scale < 0.04f) {
                it.remove();
            }
        }

        for (Iterator<Ripple> it = ripples.iterator(); it.hasNext(); ) {
            Ripple r = it.next();
            r.radius += Math.max(2.0, radius * rippleSpeed * 0.35);
            r.alpha -= rippleFade;
            if (r.alpha <= 0) {
                it.remove();
            }
        }
        for (Iterator<Bubble> it = bubbles.iterator(); it.hasNext(); ) {
            Bubble b = it.next();
            b.y -= b.vy;
            b.x += b.drift;
            b.drift *= 0.99;
            b.radius += 0.05f;
            b.alpha -= 0.018f;
            if (b.alpha <= 0) {
                it.remove();
            }
        }

        repaint();
        if (!needsAnimation()) {
            timer.stop();
        }
    }

    private void integrate(AtomState s, double stiff, double damp) {
        if (!animated) {
            // Hauptschalter aus: keine Feder, keine Zwischenbilder.
            s.x = s.tx;
            s.y = s.ty;
            s.vx = 0;
            s.vy = 0;
            s.cx = (nucX + s.x) * 0.5;
            s.cy = (nucY + s.y) * 0.5;
            s.cvx = 0;
            s.cvy = 0;
            s.scale = s.scaleTarget;
            s.delay = 0;
            s.spark = -1;
            s.reject = 0;
            return;
        }
        s.vx = (s.vx + (s.tx - s.x) * stiff) * damp;
        s.vy = (s.vy + (s.ty - s.y) * stiff) * damp;
        s.x += s.vx;
        s.y += s.vy;
        if (Math.abs(s.vx) < settleThreshold && Math.abs(s.tx - s.x) < settleThreshold) {
            s.x = s.tx;
            s.vx = 0;
        }
        if (Math.abs(s.vy) < settleThreshold && Math.abs(s.ty - s.y) < settleThreshold) {
            s.y = s.ty;
            s.vy = 0;
        }
        // Kontrollpunkt der Bindung: weichere Feder, laeuft dem Atom nach.
        double mx = (nucX + s.x) * 0.5;
        double my = (nucY + s.y) * 0.5;
        s.cvx = (s.cvx + (mx - s.cx) * (stiff * 0.55)) * (damp * 0.96);
        s.cvy = (s.cvy + (my - s.cy) * (stiff * 0.55)) * (damp * 0.96);
        s.cx += s.cvx;
        s.cy += s.cvy;
        s.scale += (s.scaleTarget - s.scale) * 0.22f;
        if (Math.abs(s.scaleTarget - s.scale) < 0.004f) {
            s.scale = s.scaleTarget;
        }
    }

    private double repelOffset(AtomState s, AtomState hovered, int index, int count) {
        if (hovered == null || hovered == s || count < 3) {
            return 0.0;
        }
        double a1 = shellLayout.angle(index, count);
        double a2 = shellLayout.angle(hovered.index, count);
        double diff = a1 - a2;
        while (diff > Math.PI) {
            diff -= Math.PI * 2;
        }
        while (diff < -Math.PI) {
            diff += Math.PI * 2;
        }
        double reach = 1.2;
        if (Math.abs(diff) >= reach || diff == 0) {
            return 0.0;
        }
        double strength = (1.0 - Math.abs(diff) / reach) * hovered.hover * neighborRepel;
        return diff > 0 ? strength : -strength;
    }

    private void updateSpark(AtomState s) {
        if (s.spark >= 0) {
            s.spark += 0.035;
            if (s.spark > 1.0) {
                s.spark = -1;
            }
        } else if (animated && sparksEnabled && open && s.scale > 0.9f && random.nextDouble() < 0.006) {
            s.spark = 0;
        }
    }

    private boolean needsAnimation() {
        if (!animated) {
            return false;
        }
        if (!dying.isEmpty() || !ripples.isEmpty() || !bubbles.isEmpty()) {
            return true;
        }
        if (draggingNucleus) {
            return true;
        }
        if (Math.abs(nucX - homeX) > 0.05 || Math.abs(nucY - homeY) > 0.05) {
            return true;
        }
        if (open && idleAnimated) {
            return true;                      // Rotation, Atmen, Wobble
        }
        for (int i = 0; i < states.size(); i++) {
            AtomState s = states.get(i);
            if (s.delay > 0 || s.reject > 0 || s.spark >= 0) {
                return true;
            }
            if (Math.abs(s.vx) > settleThreshold || Math.abs(s.vy) > settleThreshold) {
                return true;
            }
            if (Math.abs(s.scale - s.scaleTarget) > 0.004f) {
                return true;
            }
            double targetHover = (hoveredId != null && hoveredId.equals(s.atom.getId())) ? 1.0 : 0.0;
            if (Math.abs(s.hover - targetHover) > 0.01 || s.press > 0.01) {
                return true;
            }
        }
        return open && sparksEnabled;
    }

    private void addRipple(double x, double y) {
        if (animated) {
            ripples.add(new Ripple(x, y));
        }
    }

    private void spawnBubbles(double x, double y) {
        if (!animated) {
            return;
        }
        for (int i = 0; i < 9; i++) {
            Bubble b = new Bubble();
            b.x = x + (random.nextDouble() - 0.5) * atomSize * 0.8;
            b.y = y + (random.nextDouble() - 0.5) * atomSize * 0.4;
            b.vy = 0.7 + random.nextDouble() * 1.5;
            b.drift = (random.nextDouble() - 0.5) * 0.7;
            b.radius = 1.3f + random.nextFloat() * 2.4f;
            b.alpha = 0.55f + random.nextFloat() * 0.35f;
            bubbles.add(b);
        }
    }

    // ================================================================ Zeichnen

    // Bewusst ohne super.paintComponent(g): die Komponente malt sich vollstaendig
    // selbst und fuellt den Hintergrund nur, wenn sie als opak konfiguriert ist.
    @Override
    protected void paintComponent(Graphics g) {
        syncGeometry();
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (isOpaque()) {
                g2.setColor(cBackground);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }

            paintBackdrop(g2);

            for (int i = 0; i < dying.size(); i++) {
                paintBond(g2, dying.get(i));
            }
            for (int i = 0; i < states.size(); i++) {
                paintBond(g2, states.get(i));
            }
            for (int i = 0; i < dying.size(); i++) {
                paintAtom(g2, dying.get(i));
            }
            for (int i = 0; i < states.size(); i++) {
                paintAtom(g2, states.get(i));
            }

            paintNucleus(g2);
            paintDepthDots(g2);
            paintRipples(g2);
            paintBubbles(g2);
            if (labelsVisible) {
                paintHoverLabel(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    /** Weicher Hof hinter dem Kern, damit das Molekuel auf jedem Grund sitzt. */
    private void paintBackdrop(Graphics2D g2) {
        if (!glowEnabled) {
            return;
        }
        double r = nucleusSize * 1.9;
        for (int i = 5; i >= 1; i--) {
            double rr = r * i / 5.0;
            int a = (int) (14.0 * (1.0 - (i - 1) / 5.0));
            g2.setColor(FColors.withAlpha(cSurface, Math.max(0, Math.min(255, a))));
            g2.fill(new Ellipse2D.Double(nucX - rr, nucY - rr, rr * 2, rr * 2));
        }
    }

    private void paintBond(Graphics2D g2, AtomState s) {
        if (s.scale < 0.03f) {
            return;
        }
        double dx = s.x - nucX;
        double dy = s.y - nucY;
        double d = Math.sqrt(dx * dx + dy * dy);
        if (d < 1.0) {
            return;
        }
        double ux = dx / d;
        double uy = dy / d;
        double nr = nucleusSize * 0.5 - 1;
        double ar = atomSize * 0.5 * s.scale;
        if (d <= nr + ar + 1) {
            return;
        }
        double x0 = nucX + ux * nr;
        double y0 = nucY + uy * nr;
        double x1 = s.x - ux * ar;
        double y1 = s.y - uy * ar;

        double expected = s.expected > 1 ? s.expected : radius;
        double ratio = d / expected;                       // <1 gestaucht, >1 ueberdehnt
        float width = (float) clamp(rimStroke * (2.0 - ratio * 0.9), 0.8, rimStroke * 2.6);
        Color col = FColors.blend(cPrimary, cAccent, (float) clamp((ratio - 0.98) * 2.2, 0.0, 1.0));
        int alpha = (int) (170 * Math.min(1f, s.scale));

        QuadCurve2D curve = new QuadCurve2D.Double(x0, y0, s.cx, s.cy, x1, y1);
        g2.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(col, alpha));
        g2.draw(curve);

        if (sparksEnabled && s.spark >= 0) {
            paintSpark(g2, curve, s.spark);
        }
    }

    private void paintSpark(Graphics2D g2, QuadCurve2D curve, double t) {
        double t2 = Math.min(1.0, t + 0.09);
        Point2D a = pointOnQuad(curve, t);
        Point2D b = pointOnQuad(curve, t2);
        g2.setStroke(new BasicStroke((float) (rimStroke * 1.7), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(cText, 210));
        g2.draw(new Line2D.Double(a, b));
        g2.setColor(FColors.withAlpha(cGlow, 90));
        double gr = 3.2;
        g2.fill(new Ellipse2D.Double(b.getX() - gr, b.getY() - gr, gr * 2, gr * 2));
    }

    private static Point2D pointOnQuad(QuadCurve2D c, double t) {
        double mt = 1 - t;
        double x = mt * mt * c.getX1() + 2 * mt * t * c.getCtrlX() + t * t * c.getX2();
        double y = mt * mt * c.getY1() + 2 * mt * t * c.getCtrlY() + t * t * c.getY2();
        return new Point2D.Double(x, y);
    }

    private void paintAtom(Graphics2D g2, AtomState s) {
        float sc = s.scale;
        if (sc < 0.03f) {
            return;
        }
        double lift = 1.0 + s.hover * 0.16 - s.press * 0.10;
        double r = atomSize * 0.5 * sc * lift;
        double jitter = s.reject > 0 ? Math.sin(s.reject * 1.9) * (s.reject * 0.28) : 0;
        double cx = s.x + jitter;
        double cy = s.y;

        boolean disabled = !s.atom.isEnabled();
        Composite oldComposite = g2.getComposite();
        if (disabled) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.40f));
        }

        if (glowEnabled && s.hover > 0.02) {
            paintGlow(g2, cx, cy, r, s.hover);
        }

        Shape body = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);

        // Schatten
        g2.setColor(FColors.withAlpha(cShadow, (int) (70 * sc)));
        g2.fill(new Ellipse2D.Double(cx - r + 2, cy - r + 3, r * 2, r * 2));

        // Fluessigkeitsfuellung Primaer -> Akzent
        g2.setPaint(new GradientPaint(
                (float) cx, (float) (cy - r), FColors.withAlpha(cPrimary, (int) (235 * sc)),
                (float) cx, (float) (cy + r), FColors.withAlpha(cAccent, (int) (235 * sc))));
        g2.fill(body);

        // Glaskoerper
        g2.setColor(FColors.withAlpha(cGlassBody, (int) (glassFillAlpha * sc)));
        g2.fill(body);

        // Glanzstreifen, auf den Koerper geclippt
        Shape oldClip = g2.getClip();
        g2.clip(body);
        g2.setColor(FColors.withAlpha(cHighlight, (int) (130 * sc)));
        g2.fill(new Ellipse2D.Double(cx - r * 0.72, cy - r * 1.05, r * 1.44, r * 0.86));
        g2.setClip(oldClip);

        // Glasrand
        g2.setStroke(new BasicStroke(rimStroke));
        g2.setColor(FColors.withAlpha(cGlassRim, (int) (220 * sc)));
        g2.draw(body);

        // Glyph
        FIcon icon = s.atom.getIcon();
        if (icon != null) {
            int dim = (int) Math.round(r * 1.20);
            if (dim >= 6) {
                Graphics2D ig = (Graphics2D) g2.create();
                try {
                    ig.translate(cx - dim / 2.0, cy - dim / 2.0);
                    icon.paintGlyph(ig, dim);
                } catch (RuntimeException ignore) {
                    // Ein fehlerhaftes Fremd-Glyph darf das Menue nicht abschiessen.
                } finally {
                    ig.dispose();
                }
            }
        }

        // Tastaturfokus
        if (focusIndex >= 0 && focusIndex < states.size() && states.get(focusIndex) == s) {
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[]{3f, 3f}, 0f));
            g2.setColor(FColors.withAlpha(cText, 190));
            double fr = r + 5;
            g2.draw(new Ellipse2D.Double(cx - fr, cy - fr, fr * 2, fr * 2));
        }

        if (badgesVisible && s.atom.getBadgeCount() > 0 && sc > 0.6f) {
            paintBadge(g2, cx + r * 0.72, cy - r * 0.72, s.atom.getBadgeCount(), sc);
        }

        g2.setComposite(oldComposite);
    }

    private void paintGlow(Graphics2D g2, double cx, double cy, double r, double strength) {
        int layers = 6;
        double maxExtra = 11.0;
        Area ring = new Area(new Ellipse2D.Double(
                cx - r - maxExtra, cy - r - maxExtra, (r + maxExtra) * 2, (r + maxExtra) * 2));
        ring.subtract(new Area(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2)));
        Shape oldClip = g2.getClip();
        g2.clip(ring);
        for (int i = layers; i >= 1; i--) {
            double extra = maxExtra * i / (double) layers;
            int a = (int) (118 * strength * (1.0 - (i - 1) / (double) layers) / layers * 2.2);
            g2.setColor(FColors.withAlpha(cGlow, Math.max(0, Math.min(255, a))));
            g2.fill(new Ellipse2D.Double(cx - r - extra, cy - r - extra,
                    (r + extra) * 2, (r + extra) * 2));
        }
        g2.setClip(oldClip);
    }

    private void paintBadge(Graphics2D g2, double cx, double cy, int count, float sc) {
        String txt = count > 99 ? "99+" : Integer.toString(count);
        Font f = labelFont == null ? getFont() : labelFont.deriveFont(Font.BOLD,
                Math.max(9f, labelFont.getSize2D() - 3f));
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(txt);
        double d = Math.max(14, tw + 9) * sc;
        double h = Math.max(14, fm.getHeight() - 2) * sc;
        Shape pill = new RoundRectangle2D.Double(cx - d / 2, cy - h / 2, d, h, h, h);
        g2.setColor(FColors.withAlpha(cAccent, 240));
        g2.fill(pill);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(FColors.withAlpha(cGlassRim, 200));
        g2.draw(pill);
        g2.setColor(FColors.withAlpha(cText, 245));
        g2.drawString(txt, (float) (cx - tw / 2.0), (float) (cy + fm.getAscent() * 0.5f - 1.5));
    }

    private void paintNucleus(Graphics2D g2) {
        double breathe = (animated && idleAnimated) ? 1.0 + Math.sin(frame * 0.05) * 0.028 : 1.0;
        double hoverLift = 1.0 + (nucleusHover ? 0.05 : 0.0) - nucleusPress * 0.06;
        double r = nucleusSize * 0.5 * breathe * hoverLift;
        Shape body = new Ellipse2D.Double(nucX - r, nucY - r, r * 2, r * 2);

        if (glowEnabled && nucleusHover) {
            paintGlow(g2, nucX, nucY, r, 0.85);
        }

        g2.setColor(FColors.withAlpha(cShadow, 90));
        g2.fill(new Ellipse2D.Double(nucX - r + 2, nucY - r + 4, r * 2, r * 2));

        g2.setPaint(new GradientPaint(
                (float) nucX, (float) (nucY - r), cPrimary,
                (float) nucX, (float) (nucY + r), cAccent));
        g2.fill(body);
        g2.setColor(FColors.withAlpha(cGlassBody, (int) glassFillAlpha));
        g2.fill(body);

        Shape oldClip = g2.getClip();
        g2.clip(body);
        g2.setColor(FColors.withAlpha(cHighlight, 150));
        g2.fill(new Ellipse2D.Double(nucX - r * 0.74, nucY - r * 1.06, r * 1.48, r * 0.9));
        g2.setClip(oldClip);

        g2.setStroke(new BasicStroke(rimStroke * 1.15f));
        g2.setColor(FColors.withAlpha(cGlassRim, 235));
        g2.draw(body);

        if (!shellPath.isEmpty()) {
            paintBackChevron(g2, r);
        } else {
            FIconType glyph = open ? FIconType.CLOSE : FIconType.MENU;
            int dim = (int) Math.round(r * 1.05);
            Graphics2D ig = (Graphics2D) g2.create();
            try {
                ig.translate(nucX - dim / 2.0, nucY - dim / 2.0);
                glyph.paintGlyph(ig, dim);
            } finally {
                ig.dispose();
            }
        }
    }

    private void paintBackChevron(Graphics2D g2, double r) {
        double s = r * 0.42;
        g2.setStroke(new BasicStroke((float) Math.max(2.0, r * 0.13),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(cText, 235));
        g2.draw(new Line2D.Double(nucX + s * 0.45, nucY - s, nucX - s * 0.55, nucY));
        g2.draw(new Line2D.Double(nucX - s * 0.55, nucY, nucX + s * 0.45, nucY + s));
    }

    /** Kleine Punkte unter dem Kern zeigen die Schalentiefe. */
    private void paintDepthDots(Graphics2D g2) {
        int depth = shellPath.size();
        if (depth <= 0) {
            return;
        }
        double gap = 7;
        double total = (depth + 1) * gap;
        double x = nucX - total / 2 + gap / 2;
        double y = nucY + nucleusSize * 0.5 + 11;
        for (int i = 0; i <= depth; i++) {
            double rr = i == depth ? 2.8 : 1.9;
            g2.setColor(i == depth ? FColors.withAlpha(cPrimary, 235)
                    : FColors.withAlpha(cTextMuted, 170));
            g2.fill(new Ellipse2D.Double(x - rr, y - rr, rr * 2, rr * 2));
            x += gap;
        }
    }

    private void paintRipples(Graphics2D g2) {
        for (int i = 0; i < ripples.size(); i++) {
            Ripple rp = ripples.get(i);
            int a = (int) (150 * Math.max(0, rp.alpha));
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(FColors.withAlpha(cRipple, a));
            g2.draw(new Ellipse2D.Double(rp.x - rp.radius, rp.y - rp.radius,
                    rp.radius * 2, rp.radius * 2));
        }
    }

    private void paintBubbles(Graphics2D g2) {
        for (int i = 0; i < bubbles.size(); i++) {
            Bubble b = bubbles.get(i);
            int a = (int) (200 * Math.max(0f, b.alpha));
            g2.setColor(FColors.withAlpha(cHighlight, a));
            g2.fill(new Ellipse2D.Double(b.x - b.radius, b.y - b.radius, b.radius * 2, b.radius * 2));
            g2.setStroke(new BasicStroke(0.9f));
            g2.setColor(FColors.withAlpha(cGlassRim, a));
            g2.draw(new Ellipse2D.Double(b.x - b.radius, b.y - b.radius, b.radius * 2, b.radius * 2));
        }
    }

    private void paintHoverLabel(Graphics2D g2) {
        AtomState s = hoveredId == null ? null : findState(hoveredId);
        if (s == null || s.hover < 0.12 || s.scale < 0.4f) {
            return;
        }
        String text = s.atom.getLabel();
        if (text == null || text.isEmpty()) {
            return;
        }
        g2.setFont(labelFont == null ? getFont() : labelFont);
        FontMetrics fm = g2.getFontMetrics();
        double tw = fm.stringWidth(text);
        double pad = 9;
        double w = tw + pad * 2;
        double h = fm.getHeight() + 5;

        double dx = s.x - nucX;
        double dy = s.y - nucY;
        double d = Math.max(1, Math.sqrt(dx * dx + dy * dy));
        double off = atomSize * 0.5 * s.scale + 12 + w * 0.5;
        double lx = s.x + dx / d * off;
        double ly = s.y + dy / d * (atomSize * 0.5 * s.scale + 12 + h * 0.5);

        lx = clamp(lx, w / 2 + 2, Math.max(w / 2 + 2, getWidth() - w / 2 - 2));
        ly = clamp(ly, h / 2 + 2, Math.max(h / 2 + 2, getHeight() - h / 2 - 2));

        int a = (int) (235 * Math.min(1.0, s.hover * 1.4));
        Shape capsule = new RoundRectangle2D.Double(lx - w / 2, ly - h / 2, w, h, labelArc, labelArc);
        g2.setColor(FColors.withAlpha(cShadow, (int) (a * 0.5)));
        g2.fill(new RoundRectangle2D.Double(lx - w / 2 + 1, ly - h / 2 + 2, w, h, labelArc, labelArc));
        g2.setColor(FColors.withAlpha(cSurface, a));
        g2.fill(capsule);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(FColors.withAlpha(cGlassRim, (int) (a * 0.8)));
        g2.draw(capsule);
        g2.setColor(FColors.withAlpha(cText, a));
        g2.drawString(text, (float) (lx - tw / 2), (float) (ly + fm.getAscent() * 0.5 - 2));
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int side = (int) ((radius + atomSize * 0.5 + 26) * 2);
        return new Dimension(side, side);
    }

    // =============================================================== Listener

    public void addFMoleculeMenuListener(FMoleculeMenuListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeFMoleculeMenuListener(FMoleculeMenuListener l) {
        listeners.remove(l);
    }

    private void fireAtomActivated(FMoleculeAtom atom) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).atomActivated(this, atom);
        }
    }

    private void fireShellChanged(FMoleculeAtom nucleus) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).shellChanged(this, nucleus);
        }
    }

    private void fireAtomHovered(FMoleculeAtom atom) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).atomHovered(this, atom);
        }
    }

    // ============================================================ Properties

    public FShellLayout getShellLayout() {
        return shellLayout;
    }

    public void setShellLayout(FShellLayout shellLayout) {
        if (shellLayout == null || shellLayout == this.shellLayout) {
            return;
        }
        FShellLayout old = this.shellLayout;
        this.shellLayout = shellLayout;
        firePropertyChange("shellLayout", old, shellLayout);
        ensureTimer();
        repaint();
    }

    public int getRadius() {
        return radius;
    }

    public void setRadius(int radius) {
        int v = Math.max(40, radius);
        if (v == this.radius) {
            return;
        }
        int old = this.radius;
        this.radius = v;
        firePropertyChange("radius", old, v);
        revalidate();
        ensureTimer();
        repaint();
    }

    public int getAtomSize() {
        return atomSize;
    }

    public void setAtomSize(int atomSize) {
        int v = Math.max(12, atomSize);
        if (v == this.atomSize) {
            return;
        }
        int old = this.atomSize;
        this.atomSize = v;
        firePropertyChange("atomSize", old, v);
        revalidate();
        repaint();
    }

    public int getNucleusSize() {
        return nucleusSize;
    }

    public void setNucleusSize(int nucleusSize) {
        int v = Math.max(20, nucleusSize);
        if (v == this.nucleusSize) {
            return;
        }
        int old = this.nucleusSize;
        this.nucleusSize = v;
        firePropertyChange("nucleusSize", old, v);
        repaint();
    }

    public double getStartAngleDeg() {
        return startAngleDeg;
    }

    public void setStartAngleDeg(double startAngleDeg) {
        double old = this.startAngleDeg;
        this.startAngleDeg = startAngleDeg;
        firePropertyChange("startAngleDeg", old, startAngleDeg);
        ensureTimer();
        repaint();
    }

    public double getRotationSpeed() {
        return rotationSpeed;
    }

    /** Eigenrotation in Radiant pro Frame; 0 schaltet sie ab. */
    public void setRotationSpeed(double rotationSpeed) {
        double old = this.rotationSpeed;
        this.rotationSpeed = clamp(rotationSpeed, -0.05, 0.05);
        firePropertyChange("rotationSpeed", old, this.rotationSpeed);
        ensureTimer();
    }

    public double getWobbleAmplitude() {
        return wobbleAmplitude;
    }

    /** Atem-Amplitude der Atome auf ihrer Bahn in Pixel. */
    public void setWobbleAmplitude(double wobbleAmplitude) {
        double old = this.wobbleAmplitude;
        this.wobbleAmplitude = clamp(wobbleAmplitude, 0.0, 20.0);
        firePropertyChange("wobbleAmplitude", old, this.wobbleAmplitude);
        ensureTimer();
    }

    public double getSpringStiffness() {
        return springStiffness;
    }

    /** Federkonstante der Atome (0,02 .. 0,60). */
    public void setSpringStiffness(double springStiffness) {
        double old = this.springStiffness;
        this.springStiffness = clamp(springStiffness, 0.02, 0.60);
        firePropertyChange("springStiffness", old, this.springStiffness);
        ensureTimer();
    }

    public double getSpringDamping() {
        return springDamping;
    }

    /** Daempfung (0,55 .. 0,96); kleiner = schneller zur Ruhe. */
    public void setSpringDamping(double springDamping) {
        double old = this.springDamping;
        this.springDamping = clamp(springDamping, 0.55, 0.96);
        firePropertyChange("springDamping", old, this.springDamping);
        ensureTimer();
    }

    public int getStaggerFrames() {
        return staggerFrames;
    }

    /** Frames Versatz zwischen zwei startenden Atomen. */
    public void setStaggerFrames(int staggerFrames) {
        int old = this.staggerFrames;
        this.staggerFrames = Math.max(0, Math.min(30, staggerFrames));
        firePropertyChange("staggerFrames", old, this.staggerFrames);
    }

    public double getNeighborRepel() {
        return neighborRepel;
    }

    /** Wie weit Nachbarn dem gehoverten Atom ausweichen (Radiant). */
    public void setNeighborRepel(double neighborRepel) {
        double old = this.neighborRepel;
        this.neighborRepel = clamp(neighborRepel, 0.0, 0.5);
        firePropertyChange("neighborRepel", old, this.neighborRepel);
        ensureTimer();
    }

    public boolean isGlowEnabled() {
        return glowEnabled;
    }

    public void setGlowEnabled(boolean glowEnabled) {
        boolean old = this.glowEnabled;
        this.glowEnabled = glowEnabled;
        firePropertyChange("glowEnabled", old, glowEnabled);
        repaint();
    }

    public boolean isSparksEnabled() {
        return sparksEnabled;
    }

    /** Elektronen-Funken, die gelegentlich ueber die Bindungen laufen. */
    public void setSparksEnabled(boolean sparksEnabled) {
        boolean old = this.sparksEnabled;
        this.sparksEnabled = sparksEnabled;
        firePropertyChange("sparksEnabled", old, sparksEnabled);
        ensureTimer();
        repaint();
    }

    public boolean isBubblesEnabled() {
        return bubblesEnabled;
    }

    public void setBubblesEnabled(boolean bubblesEnabled) {
        boolean old = this.bubblesEnabled;
        this.bubblesEnabled = bubblesEnabled;
        firePropertyChange("bubblesEnabled", old, bubblesEnabled);
    }

    public boolean isLabelsVisible() {
        return labelsVisible;
    }

    public void setLabelsVisible(boolean labelsVisible) {
        boolean old = this.labelsVisible;
        this.labelsVisible = labelsVisible;
        firePropertyChange("labelsVisible", old, labelsVisible);
        repaint();
    }

    public boolean isBadgesVisible() {
        return badgesVisible;
    }

    public void setBadgesVisible(boolean badgesVisible) {
        boolean old = this.badgesVisible;
        this.badgesVisible = badgesVisible;
        firePropertyChange("badgesVisible", old, badgesVisible);
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    /**
     * Hauptschalter fuer jede Animation. {@code false} setzt Atome, Bindungen und
     * Skalierung sofort auf ihren Zielzustand, unterdrueckt Funken, Blaeschen und
     * Ripples und laesst den Timer anhalten &mdash; gedacht fuer
     * Barrierefreiheit / {@link FAnimationConfig#reducedMotion()} und fuer
     * Screenshots.
     */
    public void setAnimated(boolean animated) {
        boolean old = this.animated;
        this.animated = animated;
        if (!animated) {
            ripples.clear();
            bubbles.clear();
        }
        firePropertyChange("animated", old, animated);
        ensureTimer();
        repaint();
    }

    public boolean isIdleAnimated() {
        return idleAnimated;
    }

    /**
     * {@code true} (Default): Rotation, Atmen und Wobble laufen im aufgeklappten
     * Zustand dauerhaft. {@code false}: die Komponente steht nach dem Einrasten
     * still und der Timer haelt an.
     */
    public void setIdleAnimated(boolean idleAnimated) {
        boolean old = this.idleAnimated;
        this.idleAnimated = idleAnimated;
        firePropertyChange("idleAnimated", old, idleAnimated);
        ensureTimer();
    }

    public boolean isDragEnabled() {
        return dragEnabled;
    }

    /** Ziehen des Kerns (Mobile-Effekt). */
    public void setDragEnabled(boolean dragEnabled) {
        boolean old = this.dragEnabled;
        this.dragEnabled = dragEnabled;
        firePropertyChange("dragEnabled", old, dragEnabled);
    }

    // =============================================================== Testhooks

    /** Faehrt die Animation ohne Swing-Timer weiter (Headless-Tests). */
    public void advanceAnimationForTest(int frames) {
        for (int i = 0; i < Math.max(0, frames); i++) {
            tick();
        }
    }

    /** Simuliert eine Mausbewegung ueber den echten Bewegungspfad. */
    public void simulateHoverForTest(int x, int y) {
        handleMove(x, y);
    }

    /** Simuliert einen Linksklick ueber den echten Klickpfad. */
    public void simulateClickForTest(int x, int y) {
        handleClick(x, y, MouseEvent.BUTTON1);
    }

    /** Simuliert einen Rechtsklick (eine Ebene zurueck). */
    public void simulateRightClickForTest(int x, int y) {
        handleClick(x, y, MouseEvent.BUTTON3);
    }

    /** Simuliert das Ziehen des Kerns. */
    public void simulateNucleusDragForTest(int fromX, int fromY, int toX, int toY) {
        handlePress(fromX, fromY, MouseEvent.BUTTON1);
        handleDrag(toX, toY);
        handleRelease(toX, toY, MouseEvent.BUTTON1);
    }

    /** Aktuelle Bildschirmposition eines Atoms der sichtbaren Schale, oder null. */
    public Point2D getAtomCenterForTest(String atomId) {
        AtomState s = findState(atomId);
        return s == null ? null : new Point2D.Double(s.x, s.y);
    }

    /** Aktuelle Kernposition. */
    public Point2D getNucleusCenterForTest() {
        return new Point2D.Double(nucX, nucY);
    }

    /** Anzahl Atome der sichtbaren Schale. */
    public int getVisibleAtomCountForTest() {
        return states.size();
    }

    /** Anzahl noch nach innen kollabierender Atome der Vorgaengerschale. */
    public int getCollapsingAtomCountForTest() {
        return dying.size();
    }

    /** Id des Atoms unter der Maus, oder null. */
    public String getHoveredAtomIdForTest() {
        return hoveredId;
    }

    /** {@code true}, wenn der Animations-Timer laeuft. */
    public boolean isTimerRunningForTest() {
        return timer != null && timer.isRunning();
    }

    /**
     * Liest die Theme-Werte neu ein. Im Betrieb passiert das automatisch
     * (ThemeListener aus {@code addNotify()}); headless, wo es keinen Peer und
     * damit kein {@code addNotify()} gibt, ruft der Test diese Methode selbst.
     */
    public void syncThemeForTest() {
        syncTheme();
        repaint();
    }

    /** Loest einen Funken auf einer Bindung aus (deterministisch fuer Tests). */
    public boolean triggerSparkForTest(String atomId) {
        AtomState s = findState(atomId);
        if (s == null) {
            return false;
        }
        s.spark = 0.45;
        ensureTimer();
        return true;
    }

    // ================================================================ Helfer

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static double dist(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        return Math.sqrt(dx * dx + dy * dy);
    }

    // ============================================================ Innenklassen

    /** Physikzustand eines Atoms. Rein intern. */
    private static final class AtomState {
        final FMoleculeAtom atom;
        final int index;
        double x, y, vx, vy, tx, ty;
        double cx, cy, cvx, cvy;      // Kontrollpunkt der Bindung
        double expected;              // Soll-Radius fuer die Spannungsberechnung
        float scale, scaleTarget;
        double hover, press;
        int delay, reject;
        double wobblePhase;
        double spark = -1;
        boolean dying;

        AtomState(FMoleculeAtom atom, int index) {
            this.atom = atom;
            this.index = index;
        }
    }

    private static final class Ripple {
        final double x, y;
        double radius = 4;
        double alpha = 1.0;

        Ripple(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    private static final class Bubble {
        double x, y, vy, drift;
        float radius, alpha;
    }
}
