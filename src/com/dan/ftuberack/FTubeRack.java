package com.dan.ftuberack;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;
import com.dan.fstyle.FFontRole;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * FTubeRack — Reagenzglas-Ständer als Datenkomponente.
 *
 * <h3>Physik-Features:</h3>
 * <ul>
 *   <li>1D-Wellengleichung: die Flüssigkeits-Oberfläche besteht aus
 *       {@code waveSamples} gekoppelten Federpositionen; Wertewechsel
 *       werfen eine "Welle" hinein, die sich gedämpft ausbreitet.</li>
 *   <li>Hover-Tilt: das angehaverte Glas kippt um bis zu {@code tiltAngleDeg}°;
 *       die Oberfläche bleibt physikalisch waagerecht (Gegenrotation der
 *       Wellenberechnung).</li>
 *   <li>Schaumkrone und aufsteigende Bläschen auf der Oberfläche.</li>
 *   <li>Overshoot + Settle beim Wertewechsel (wie ReagenzglasBar).</li>
 * </ul>
 *
 * <h3>Architektur:</h3>
 * <ul>
 *   <li>Daten: {@link FTubeRackModel} / {@link FTubeModel}</li>
 *   <li>Aussehen: {@link FTubeRackStyler}</li>
 *   <li>Events: {@link FTubeRackListener}</li>
 * </ul>
 */
public class FTubeRack extends JPanel {

    // =========================================================
    //  Innere Hilfsklassen
    // =========================================================

    /** Physik-Zustand eines einzelnen Glases. */
    private static final class TubeState {

        // ---- Füllhöhen-Animation (Overshoot/Settle) ---
        double displayFill = 0.0;  // aktuell gezeigter Füllstand 0..1
        double targetFill  = 0.0;  // Overshoot-Ziel
        double finalFill   = 0.0;  // tatsächlicher Endwert
        Phase  phase       = Phase.IDLE;

        // ---- Tilt-Animation (Hover-Kippen) ---
        double tiltCurrent = 0.0;  // aktueller Kipp-Winkel in Grad
        double tiltTarget  = 0.0;  // Ziel-Winkel

        // ---- 1D-Wellen-Engine (gekoppelte Oszillatoren) ---
        double[] wavePos;  // Auslenkung der Oberflächenpunkte
        double[] waveVel;  // Geschwindigkeit der Punkte

        // ---- Globale Wellen-Phase (langsame Idle-Welle) ---
        double wavePhase = 0.0;

        // ---- Blasen ---
        final List<Bubble> bubbles = new ArrayList<>();

        // ---- Schaumkrone ---
        double foamAlpha = 0.0;

        TubeState(int waveSamples) {
            wavePos = new double[waveSamples];
            waveVel = new double[waveSamples];
        }

        /** Welle an einem Punkt aufschlagen — simuliert das Schwappen. */
        void splash(int atSample, double amplitude) {
            if (atSample >= 0 && atSample < wavePos.length) {
                waveVel[atSample] += amplitude;
            }
        }

        void resize(int newSamples) {
            wavePos = new double[newSamples];
            waveVel = new double[newSamples];
        }
    }

    private enum Phase { IDLE, RISE, SETTLE }

    /** Ein aufsteigendes Bläschen. */
    private static final class Bubble {
        float x, y, r, speed, wobble, life;

        Bubble(float x, float y, float r) {
            this.x      = x;
            this.y      = y;
            this.r      = r;
            this.speed  = 0.4f + RNG.nextFloat() * 0.6f;
            this.wobble = RNG.nextFloat() * (float)(Math.PI * 2);
            this.life   = 1.0f;
        }
    }

    private static final Random RNG = new Random();

    // =========================================================
    //  Felder
    // =========================================================

    private FTubeRackModel model;
    private final List<TubeState> states = new ArrayList<>();

    private final List<FTubeRackListener> listeners = new ArrayList<>();
    private final PropertyChangeListener modelListener;
    private final PropertyChangeListener tubeListener;

    // Styling
    private Color  backgroundColor  = new Color(0x12141E);
    private Color  rackColor        = new Color(0x1E2232);
    private Color  rackRimColor     = new Color(0x00B5AD);
    private int    tubeWidth        = 48;
    private int    tubeHeight       = 180;
    private int    tubeGap          = 20;
    private int    padX             = 24;
    private int    padY             = 20;
    private int    rackBaseHeight   = 18;
    private double tiltAngleDeg     = 7.0;
    private double overshootFactor  = 0.10;
    private int    waveSamples      = 60;
    private boolean bubblesEnabled  = true;
    private boolean foamEnabled     = true;
    private boolean tiltEnabled     = true;
    private boolean labelVisible    = true;

    // Interaction
    private int hoveredIndex = -1;
    /** Gewähltes Glas (-1: keins); per Klick oder {@link #setSelectedIndex(int)}. */
    private int selectedIndex = -1;

    // Größe an die Komponente anpassen
    private boolean fitToSize       = false;
    private int     maxFitTubeWidth = 56;
    private int     fitGap          = 0;

    // Timers
    private Timer animTimer;
    private Timer bubbleTimer;

    // Theme
    private final FTheme.ThemeListener themeListener;

    // =========================================================
    //  Konstruktoren
    // =========================================================

    public FTubeRack() {
        this(new DefaultFTubeRackModel());
    }

    public FTubeRack(FTubeRackModel model) {
        setOpaque(false);

        // PropertyChangeListener für Model-Struktur
        modelListener = evt -> {
            if ("tubes".equals(evt.getPropertyName())) {
                rebuildStates();
                ensureRunning();
                repaint();
            }
        };

        // PropertyChangeListener für einzelne Tubes
        tubeListener = evt -> {
            if ("value".equals(evt.getPropertyName())) {
                // finde den Index dieser Tube
                if (this.model != null) {
                    for (int i = 0; i < this.model.getTubeCount(); i++) {
                        if (this.model.getTube(i) == evt.getSource()) {
                            triggerFillAnimation(i);
                            break;
                        }
                    }
                }
            } else {
                repaint();
            }
        };

        themeListener = t -> {
            backgroundColor = t.getBackground();
            rackColor       = t.getSurface();
            rackRimColor    = t.getPrimary();
            repaint();
        };

        // Timers
        animTimer = new Timer(16, e -> tickAnimation());
        animTimer.setCoalesce(true);

        bubbleTimer = new Timer(80, e -> tickBubbles());
        bubbleTimer.setCoalesce(true);
        bubbleTimer.start();

        // Maus-Interaktion
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getX(), e.getY()); }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e) { setHovered(-1); }
            @Override public void mouseClicked(MouseEvent e) { handleClick(e.getX(), e.getY()); }
        });
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                if (fitToSize) {
                    fitTubes();
                    repaint();
                }
            }
        });

        setModel(model);
    }

    // =========================================================
    //  Model-Bindung
    // =========================================================

    public void setModel(FTubeRackModel m) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
            unbindTubes();
        }
        this.model = m;
        if (m != null) {
            m.addPropertyChangeListener(modelListener);
            bindTubes();
        }
        rebuildStates();
        repaint();
    }

    public FTubeRackModel getModel() { return model; }

    private void bindTubes() {
        if (model == null) return;
        for (int i = 0; i < model.getTubeCount(); i++) {
            model.getTube(i).addPropertyChangeListener(tubeListener);
        }
    }

    private void unbindTubes() {
        if (model == null) return;
        for (int i = 0; i < model.getTubeCount(); i++) {
            model.getTube(i).removePropertyChangeListener(tubeListener);
        }
    }

    private void rebuildStates() {
        // Unbind old tubes
        for (TubeState s : states) {
            // states don't hold references to models, models hold listeners
        }
        states.clear();
        if (model == null) return;
        for (int i = 0; i < model.getTubeCount(); i++) {
            TubeState st = new TubeState(waveSamples);
            FTubeModel tube = model.getTube(i);
            // initialer Füllstand ohne Animation
            st.displayFill = tube.getFillFraction();
            st.finalFill   = st.displayFill;
            st.targetFill  = st.displayFill;
            states.add(st);
        }
        if (selectedIndex >= states.size()) {
            selectedIndex = -1;
        }
        if (fitToSize) {
            fitTubes();
        }
    }

    /** Linker Rand des ersten Glases: {@code padX}, beim Anpassen an die Größe mittig. */
    private int originX() {
        if (!fitToSize || model == null) {
            return padX;
        }
        int n = Math.max(1, model.getTubeCount());
        int w = n * tubeWidth + (n - 1) * gap();
        return Math.max(padX, (getWidth() - w) / 2);
    }

    /**
     * Passt Glasgröße an die Komponente an: Die Gläser füllen die Höhe, die
     * Breite teilen sie sich, bleiben aber schlank genug für den runden Boden.
     */
    private void fitTubes() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        int n = (model == null) ? 1 : Math.max(1, model.getTubeCount());
        int th = Math.max(40, h - padY * 2 - rackBaseHeight - (labelVisible ? 32 : 0));
        int tw = (w - padX * 2 - (n - 1) * tubeGap) / n;
        tw = Math.min(tw, Math.min(maxFitTubeWidth, (int) (th / 2.6)));
        tubeHeight = th;
        tubeWidth = Math.max(16, tw);
        // übrige Breite verteilt sich auf die Lücken: Die Gläser rücken auseinander, die Namen bekommen Platz
        int spare = n > 1 ? (w - padX * 2 - n * tubeWidth) / (n - 1) : tubeGap;
        fitGap = Math.max(tubeGap, Math.min(spare, tubeWidth * 2 + 40));
    }

    /** Lücke zwischen zwei Gläsern: die eingestellte, beim Anpassen an die Größe womöglich breiter. */
    private int gap() {
        return fitToSize ? Math.max(tubeGap, fitGap) : tubeGap;
    }

    /** Löst Overshoot+Settle-Animation für Tube {@code idx} aus. */
    private void triggerFillAnimation(int idx) {
        if (idx < 0 || idx >= states.size()) return;
        TubeState st = states.get(idx);
        FTubeModel tube = model.getTube(idx);
        double fill = tube.getFillFraction();
        st.finalFill  = fill;
        st.targetFill = Math.min(1.0, fill + overshootFactor);
        st.phase      = Phase.RISE;
        // Oberfläche aufschlagen — Welle von der Seite werfen
        int splashAt = RNG.nextBoolean() ? 0 : waveSamples - 1;
        st.splash(splashAt, (fill > st.displayFill ? -4.0 : 4.0));
        ensureRunning();
    }

    // =========================================================
    //  Animation
    // =========================================================

    private void ensureRunning() {
        if (!animTimer.isRunning()) animTimer.start();
    }

    private boolean allIdle() {
        for (TubeState st : states) {
            if (st.phase != Phase.IDLE) return false;
            if (Math.abs(st.tiltCurrent - st.tiltTarget) > 0.01) return false;
            // wave energy
            for (double v : st.waveVel) if (Math.abs(v) > 0.05) return false;
            for (double p : st.wavePos) if (Math.abs(p) > 0.05) return false;
        }
        return true;
    }

    private void tickAnimation() {
        for (int i = 0; i < states.size(); i++) {
            TubeState st = states.get(i);

            // 1) Füllhöhen-Overshoot
            switch (st.phase) {
                case RISE: {
                    double diff = st.targetFill - st.displayFill;
                    if (Math.abs(diff) < 0.003) {
                        st.displayFill = st.targetFill;
                        st.phase = Phase.SETTLE;
                    } else {
                        st.displayFill += diff * 0.055;
                    }
                    break;
                }
                case SETTLE: {
                    double diff = st.finalFill - st.displayFill;
                    if (Math.abs(diff) < 0.002) {
                        st.displayFill = st.finalFill;
                        st.phase = Phase.IDLE;
                    } else {
                        st.displayFill += diff * 0.080;
                    }
                    break;
                }
                default: break;
            }

            // 2) Tilt (Hover-Kippen)
            double tiltDiff = st.tiltTarget - st.tiltCurrent;
            st.tiltCurrent += tiltDiff * 0.18;

            // 3) Wellen-Physik (1D gekoppelte Federn)
            tickWave(st, i);

            // 4) Langsame Idle-Wellenphasen-Rotation
            st.wavePhase += 0.045;

            // 5) Schaum-Puls
            st.foamAlpha += 0.08;
        }

        repaint();

        if (allIdle()) animTimer.stop();
    }

    /**
     * 1D-Wellengleichung: jeder Punkt zieht seine Nachbarn.
     * Dämpfung sorgt dafür, dass die Welle ausläuft.
     */
    private void tickWave(TubeState st, int tubeIdx) {
        int n = st.wavePos.length;
        if (n < 3) return;
        double k   = 0.18;   // Federsteifigkeit
        double damp = 0.94;  // Dämpfungsfaktor (< 1 = Energie-Abbau)

        // Randbehandlung: freie Enden (reflektierend)
        for (int j = 0; j < n; j++) {
            double left  = (j > 0)     ? st.wavePos[j-1] : st.wavePos[j];
            double right = (j < n-1)   ? st.wavePos[j+1] : st.wavePos[j];
            // Federkraft von Nachbarn + Rückstellkraft zum 0-Gleichgewicht
            double force = k * (left + right - 2.0 * st.wavePos[j])
                         - k * 0.05 * st.wavePos[j];  // weak global restoring
            st.waveVel[j] += force;
            st.waveVel[j] *= damp;
        }
        for (int j = 0; j < n; j++) {
            st.wavePos[j] += st.waveVel[j];
        }
    }

    private void tickBubbles() {
        if (!bubblesEnabled || model == null) return;
        int surfaceY; // calculated per tube in paint — use displayFill to estimate

        for (int i = 0; i < states.size(); i++) {
            TubeState st = states.get(i);
            if (st.displayFill < 0.02) { st.bubbles.clear(); continue; }

            // Spawn-Rate hängt von Animations-Phase ab
            double spawnChance = st.phase != Phase.IDLE ? 0.5 : 0.15;
            if (RNG.nextDouble() < spawnChance) {
                // tube x bounds (approximated here; exact in paint)
                float tubeInnerW = tubeWidth - 8f;
                float bx = originX() + i * (tubeWidth + gap()) + 4 + RNG.nextFloat() * tubeInnerW;
                float by = computeSurfaceY(i, st); // rough estimate
                float br = 2f + RNG.nextFloat() * 3.5f;
                if (st.bubbles.size() < 20) {
                    st.bubbles.add(new Bubble(bx, by, br));
                }
            }

            // Update existing
            java.util.Iterator<Bubble> it = st.bubbles.iterator();
            float surfY = computeSurfaceY(i, st);
            while (it.hasNext()) {
                Bubble b = it.next();
                b.life    -= 0.030f;
                b.y       -= b.speed * 2.0f;
                b.wobble  += 0.22f;
                b.x       += (float)(Math.sin(b.wobble) * 0.7f);
                if (b.life <= 0 || b.y < surfY - b.r - 12) {
                    it.remove();
                }
            }
        }
        repaint();
    }

    /** Näherungsweise Surface-Y für ein Glas (für Bubble-Physik). */
    private float computeSurfaceY(int tubeIdx, TubeState st) {
        int ty      = padY;
        int innerH  = tubeHeight - 8;
        int bottomY = ty + tubeHeight - 4;
        return (float)(bottomY - st.displayFill * innerH);
    }

    // =========================================================
    //  Hover / Click
    // =========================================================

    private void updateHover(int mx, int my) {
        int hit = hitTestTube(mx, my);
        setHovered(hit);
    }

    private void setHovered(int idx) {
        if (idx == hoveredIndex) return;

        // Tilt des vorherigen zurücksetzen
        if (hoveredIndex >= 0 && hoveredIndex < states.size()) {
            states.get(hoveredIndex).tiltTarget = 0.0;
        }
        hoveredIndex = idx;
        if (idx >= 0 && idx < states.size() && tiltEnabled) {
            // Kippen: links kippen wenn in der rechten Hälfte des Racks, sonst rechts
            int rackCenterX = originX() + model.getTubeCount() * (tubeWidth + gap()) / 2;
            int tubeCenterX = originX() + idx * (tubeWidth + gap()) + tubeWidth / 2;
            double dir = (tubeCenterX > rackCenterX) ? 1.0 : -1.0;
            states.get(idx).tiltTarget = tiltAngleDeg * dir;
            // Splash auf Welle
            states.get(idx).splash(waveSamples / 2, 2.5);
        }

        setCursor(idx >= 0 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                           : Cursor.getDefaultCursor());
        ensureRunning();

        // Listener benachrichtigen
        FTubeModel tube = (idx >= 0 && model != null && idx < model.getTubeCount())
                          ? model.getTube(idx) : null;
        for (FTubeRackListener l : listeners) l.tubeHovered(idx, tube);
    }

    private void handleClick(int mx, int my) {
        int hit = hitTestTube(mx, my);
        if (hit < 0 || model == null) {
            // Klick ins Leere hebt die Auswahl auf
            if (selectedIndex >= 0) {
                selectedIndex = -1;
                repaint();
                for (FTubeRackListener l : listeners) l.selectionCleared();
            }
            return;
        }
        selectedIndex = hit;
        repaint();
        // Splash bei Klick
        states.get(hit).splash(RNG.nextInt(waveSamples), -5.0);
        ensureRunning();
        for (FTubeRackListener l : listeners) l.tubeClicked(hit, model.getTube(hit));
    }

    /** Gibt den Index des Glases zurück, das den Punkt (mx, my) enthält, oder -1. */
    private int hitTestTube(int mx, int my) {
        if (model == null) return -1;
        for (int i = 0; i < model.getTubeCount(); i++) {
            int tx = originX() + i * (tubeWidth + gap());
            int ty = padY;
            if (mx >= tx && mx <= tx + tubeWidth && my >= ty && my <= ty + tubeHeight) {
                return i;
            }
        }
        return -1;
    }

    // =========================================================
    //  Painting
    // =========================================================

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            applyHints(g2);

            // Hintergrund
            g2.setColor(backgroundColor);
            g2.fillRect(0, 0, getWidth(), getHeight());

            if (model == null || model.getTubeCount() == 0) {
                g2.dispose();
                return;
            }

            // Ständer-Sockel
            paintRack(g2);

            // Alle Gläser
            for (int i = 0; i < model.getTubeCount() && i < states.size(); i++) {
                paintTube(g2, i, model.getTube(i), states.get(i));
            }

        } finally {
            g2.dispose();
        }
    }

    private void applyHints(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,    RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,       RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,  RenderingHints.VALUE_STROKE_PURE);
    }

    private void paintRack(Graphics2D g2) {
        int n = model.getTubeCount();
        int rackW = padX * 2 + n * tubeWidth + (n - 1) * gap();
        int ox = originX();
        int rackY = padY + tubeHeight;
        int rackH = rackBaseHeight;

        // Sockel-Körper
        RoundRectangle2D base = new RoundRectangle2D.Float(
                ox - 8, rackY, rackW - padX * 2 + 16, rackH, 6, 6);
        GradientPaint baseGrad = new GradientPaint(
                0, rackY, rackColor.brighter(),
                0, rackY + rackH, rackColor.darker());
        g2.setPaint(baseGrad);
        g2.fill(base);

        // Glasrand
        g2.setColor(FColors.withAlpha(rackRimColor, 180));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(base);

        // Reflektion / Glanz
        g2.setColor(new Color(255, 255, 255, 30));
        g2.fillRoundRect(ox - 6, rackY + 1, rackW - padX * 2 + 12, rackH / 2, 4, 4);

        // Tube-Halter (senkrechte Stützen)
        for (int i = 0; i < n; i++) {
            int cx = ox + i * (tubeWidth + gap()) + tubeWidth / 2;
            int holderY = rackY;
            int holderH = rackH - 4;
            g2.setColor(FColors.withAlpha(rackRimColor, 120));
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(cx - tubeWidth / 2 + 6, holderY,
                        cx - tubeWidth / 2 + 6, holderY + holderH);
            g2.drawLine(cx + tubeWidth / 2 - 6, holderY,
                        cx + tubeWidth / 2 - 6, holderY + holderH);
        }
    }

    private void paintTube(Graphics2D g2, int idx, FTubeModel tube, TubeState st) {
        int tx = originX() + idx * (tubeWidth + gap());
        int ty = padY;

        // Tilt-Transformation: um Tube-Mitte-Unten rotieren
        double tiltRad = Math.toRadians(st.tiltCurrent);
        int pivotX = tx + tubeWidth / 2;
        int pivotY = ty + tubeHeight;

        g2.translate(pivotX, pivotY);
        g2.rotate(tiltRad);
        g2.translate(-pivotX, -pivotY);

        // Koordinaten im lokalen (rotierten) Raum
        int lx = tx;
        int ly = ty;
        int lw = tubeWidth;
        int lh = tubeHeight;

        // Inner-Clip-Bereich
        int ix = lx + 4;
        int iy = ly + 4;
        int iw = lw - 8;
        int ih = lh - 8;

        Area tubeArea  = buildTubeArea(lx, ly, lw, lh);
        Area innerArea = buildTubeArea(ix, iy, iw, ih);

        // 1) Schatten
        paintShadow(g2, tubeArea);

        // 2) Flüssigkeit (geclippt auf Innen-Bereich)
        if (st.displayFill > 0.0) {
            paintLiquid(g2, tube, st, ix, iy, iw, ih, innerArea);
        }

        // 3) Glasrohr
        paintGlass(g2, tubeArea, innerArea, lx, ly, lw, lh);
        if (idx == selectedIndex) {
            paintSelection(g2, tubeArea);
        }

        // 4) Schaumkrone
        if (foamEnabled && st.displayFill > 0.01) {
            paintFoam(g2, tube, st, ix, iy, iw, ih);
        }

        // 5) Blasen
        if (bubblesEnabled) {
            paintBubbles(g2, st, ix, iy, iw, ih, innerArea);
        }

        // 6) Rückgängig machen der Rotation
        g2.translate(pivotX, pivotY);
        g2.rotate(-tiltRad);
        g2.translate(-pivotX, -pivotY);

        // 7) Label (außerhalb Rotation — bleibt aufrecht)
        if (labelVisible) {
            paintLabel(g2, tube, tx, ty + lh + rackBaseHeight + 6, lw, idx == selectedIndex);
        }
    }

    /** Leuchtender Rand um das gewählte Glas, in der Randfarbe des Ständers. */
    private void paintSelection(Graphics2D g2, Area tubeArea) {
        Stroke saved = g2.getStroke();
        float[] widths = {7f, 4.5f, 2.2f};
        int[] alphas = {40, 80, 230};
        for (int k = 0; k < widths.length; k++) {
            g2.setStroke(new BasicStroke(widths[k], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(rackRimColor, alphas[k]));
            g2.draw(tubeArea);
        }
        g2.setStroke(saved);
    }

    private Area buildTubeArea(int tx, int ty, int tw, int th) {
        RoundRectangle2D rect = new RoundRectangle2D.Double(
                tx, ty, tw, th - tw / 2.0, tw * 0.30, tw * 0.30);
        Ellipse2D bottom = new Ellipse2D.Double(tx, ty + th - tw, tw, tw);
        Area area = new Area(rect);
        area.add(new Area(bottom));
        return area;
    }

    private void paintShadow(Graphics2D g2, Area tubeArea) {
        int[] alphas  = {14, 24, 38, 55};
        int[] offsets = {1, 2, 3, 4};
        for (int k = 0; k < 4; k++) {
            AffineTransform saved = g2.getTransform();
            g2.translate(offsets[k], offsets[k]);
            g2.setColor(new Color(0, 0, 0, alphas[k]));
            g2.fill(tubeArea);
            g2.setTransform(saved);
        }
    }

    private void paintLiquid(Graphics2D g2, FTubeModel tube, TubeState st,
                             int ix, int iy, int iw, int ih, Area innerArea) {
        // Surface-Y berechnen (Y wächst nach unten!)
        int bottomY  = iy + ih;
        int surfY    = (int)(bottomY - st.displayFill * ih);

        // Clip auf Innenraum
        Shape saved = g2.getClip();
        g2.setClip(innerArea);

        // Gradient (Bodensatz→Oberfläche = unten→oben)
        GradientPaint liqGrad = new GradientPaint(
                0, bottomY, tube.getLiquidColorBottom(),
                0, iy,      tube.getLiquidColorTop());
        g2.setPaint(liqGrad);

        // Liquid-Path mit 1D-Wellenoberfläche
        Path2D path = buildLiquidPath(st, ix, iw, surfY, bottomY + 20);
        g2.fill(path);

        // Innen-Glanz-Streifen (links, 25% Breite)
        int glowW = iw / 4;
        GradientPaint glowPaint = new GradientPaint(
                ix, 0, new Color(255,255,255,70),
                ix + glowW, 0, new Color(255,255,255,0));
        g2.setPaint(glowPaint);
        g2.fillRect(ix, surfY, glowW, bottomY - surfY);

        g2.setClip(saved);

        // Meniskus-Kurve (gebogener Rand oben)
        paintMeniskus(g2, tube, st, ix, iw, surfY);
    }

    /** Baut den Liquid-Path mit der 1D-Wellenoberfläche. */
    private Path2D buildLiquidPath(TubeState st, int ix, int iw, int surfY, int bottomY) {
        int n = st.wavePos.length;
        Path2D path = new Path2D.Double();

        // Idle-Hintergrundwelle (lebt immer, gibt der Flüssigkeit Leben)
        // Wird additiv zur physikalischen Welle addiert
        double idleAmp = 1.5;

        path.moveTo(ix, surfY + waveAt(st, 0, n, idleAmp));
        for (int x = 1; x <= iw; x++) {
            double frac = (double)x / iw;
            int    j    = (int)(frac * (n - 1));
            double wy   = waveAt(st, j, n, idleAmp);
            path.lineTo(ix + x, surfY + wy);
        }
        path.lineTo(ix + iw, bottomY);
        path.lineTo(ix, bottomY);
        path.closePath();
        return path;
    }

    private double waveAt(TubeState st, int j, int n, double idleAmp) {
        double physWave = (j < st.wavePos.length) ? st.wavePos[j] : 0;
        double frac     = (double)j / Math.max(1, n - 1);
        double idle = Math.sin(frac * Math.PI * 2.5 + st.wavePhase) * idleAmp
                    + Math.sin(frac * Math.PI * 1.3 + st.wavePhase * 0.7) * idleAmp * 0.4;
        return physWave + idle;
    }

    private void paintMeniskus(Graphics2D g2, FTubeModel tube, TubeState st,
                               int ix, int iw, int surfY) {
        // Gebogener konkaver Meniskus (Capillary-Effekt)
        Color menCol = FColors.withAlpha(tube.getLiquidColorTop(), 160);
        g2.setColor(menCol);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // Kurze QuadCurve (Mitte tiefer als Ränder = konkav)
        int n = st.wavePos.length;
        double leftY  = surfY + waveAt(st, 0, n, 1.5);
        double rightY = surfY + waveAt(st, n-1, n, 1.5);
        double midY   = surfY + waveAt(st, n/2, n, 1.5) + 2; // Mitte leicht tiefer

        QuadCurve2D men = new QuadCurve2D.Double(ix, leftY, ix + iw / 2, midY, ix + iw, rightY);
        g2.draw(men);
    }

    private void paintGlass(Graphics2D g2, Area tubeArea, Area innerArea,
                            int lx, int ly, int lw, int lh) {
        // Glasfüllung (halbtransparent blau)
        g2.setColor(new Color(180, 220, 255, 35));
        g2.fill(tubeArea);

        // Glasrand
        g2.setColor(new Color(140, 200, 255, 160));
        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(tubeArea);

        // Linker Glanz-Streifen (25% Rohrbreite, geclippt)
        Shape saved = g2.getClip();
        g2.setClip(tubeArea);
        int glowW = lw / 4;
        GradientPaint shineL = new GradientPaint(
                lx + 2, 0, new Color(255,255,255,110),
                lx + 2 + glowW, 0, new Color(255,255,255,0));
        g2.setPaint(shineL);
        g2.fillRect(lx + 2, ly, glowW, lh);

        // Rechter Schatten
        GradientPaint shadeR = new GradientPaint(
                lx + lw - lw/4, 0, new Color(0,0,0,0),
                lx + lw,        0, new Color(0,0,0,55));
        g2.setPaint(shadeR);
        g2.fillRect(lx + lw - lw/4, ly, lw/4, lh);

        g2.setClip(saved);

        // Mündungsring oben (2 konzentrische Ovale)
        g2.setColor(new Color(140, 200, 255, 180));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawOval(lx + 1, ly, lw - 2, lw / 3);
        g2.setColor(new Color(255, 255, 255, 80));
        g2.drawOval(lx + 4, ly + 2, lw - 8, lw / 3 - 4);
    }

    private void paintFoam(Graphics2D g2, FTubeModel tube, TubeState st,
                           int ix, int iy, int iw, int ih) {
        int n       = st.wavePos.length;
        int bottomY = iy + ih;
        int surfY   = (int)(bottomY - st.displayFill * ih);

        // Reihe 1: 7 Blasen
        int cells1 = 7;
        int cw1    = iw / cells1;
        for (int k = 0; k < cells1; k++) {
            double wy    = waveAt(st, k * n / cells1, n, 1.5);
            double cx    = ix + k * cw1 + cw1 / 2.0;
            double cy    = surfY + wy - cw1 * 0.35;
            double pulse = (Math.sin(st.foamAlpha + k) * 0.4 + 0.6);
            g2.setColor(new Color(255, 255, 255, (int)(180 * pulse)));
            double rr = cw1 * 0.45;
            g2.fillOval((int)(cx - rr), (int)(cy - rr * 0.6), (int)(rr*2), (int)(rr*1.2));
        }

        // Reihe 2: 6 kleinere Blasen versetzt
        int cells2 = 6;
        int cw2    = iw / cells2;
        for (int k = 0; k < cells2; k++) {
            double wy    = waveAt(st, (k + 1) * n / (cells2 + 2), n, 1.5);
            double cx    = ix + k * cw2 + cw2;
            double cy    = surfY + wy - cw2 * 0.55;
            double pulse = (Math.sin(st.foamAlpha * 1.3 + k + 2) * 0.35 + 0.5);
            g2.setColor(new Color(230, 245, 255, (int)(130 * pulse)));
            double rr = cw2 * 0.30;
            g2.fillOval((int)(cx - rr), (int)(cy - rr * 0.7), (int)(rr*2), (int)(rr*1.4));
        }
    }

    private void paintBubbles(Graphics2D g2, TubeState st,
                              int ix, int iy, int iw, int ih, Area innerArea) {
        Shape saved = g2.getClip();
        g2.setClip(innerArea);

        for (Bubble b : st.bubbles) {
            int alpha = (int)(b.life * 180);
            if (alpha <= 0) continue;

            // Äußerer Kreis
            g2.setColor(new Color(255, 255, 255, alpha));
            g2.fillOval((int)(b.x - b.r), (int)(b.y - b.r), (int)(b.r*2), (int)(b.r*2));

            // Rand (hellblau)
            g2.setColor(new Color(200, 240, 255, alpha / 2));
            g2.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval((int)(b.x - b.r), (int)(b.y - b.r), (int)(b.r*2), (int)(b.r*2));

            // Kleiner Glanz-Punkt (wenn groß genug)
            if (b.r > 3) {
                g2.setColor(new Color(255, 255, 255, (int)(alpha * 0.6)));
                int gr = Math.max(1, (int)(b.r * 0.3));
                g2.fillOval((int)(b.x - b.r * 0.5) - gr, (int)(b.y - b.r * 0.5) - gr,
                            gr * 2, gr * 2);
            }
        }

        g2.setClip(saved);
    }

    private void paintLabel(Graphics2D g2, FTubeModel tube, int tx, int labelY, int tw, boolean selected) {
        FTheme theme = FTheme.getInstance();
        Font labelFont = theme.getFont(FFontRole.CAPTION);
        g2.setFont(selected ? labelFont.deriveFont(Font.BOLD) : labelFont);
        FontMetrics fm = g2.getFontMetrics();
        // Platz eines Namens: das Glas und die halbe Lücke zu beiden Seiten
        int room = tw + Math.max(0, gap() - 4);

        // Wert + Einheit
        String valStr = formatValue(tube.getValue());
        if (tube.getUnit() != null && !tube.getUnit().isEmpty()) {
            valStr += " " + tube.getUnit();
        }

        // Name, zu lang: gekürzt mit Auslassungszeichen
        String nameStr = fit(tube.getLabel(), fm, room);

        // Name (gedämpft; gewählt in der Randfarbe)
        g2.setColor(selected ? rackRimColor : theme.getTextMuted());
        if (nameStr != null && !nameStr.isEmpty()) {
            int nx = tx + (tw - fm.stringWidth(nameStr)) / 2;
            g2.drawString(nameStr, nx, labelY);
        }

        // Wert (hell)
        g2.setColor(theme.getText());
        int vx = tx + (tw - fm.stringWidth(valStr)) / 2;
        g2.drawString(valStr, vx, labelY + fm.getHeight());
    }

    private static String fit(String s, FontMetrics fm, int width) {
        if (s == null || fm.stringWidth(s) <= width) {
            return s;
        }
        String dots = "\u2026";
        int n = s.length();
        while (n > 1 && fm.stringWidth(s.substring(0, n) + dots) > width) {
            n--;
        }
        return s.substring(0, n) + dots;
    }

    private String formatValue(double v) {
        if (v == Math.floor(v) && !Double.isInfinite(v)) {
            return String.valueOf((long)v);
        }
        return String.format("%.1f", v);
    }

    // =========================================================
    //  Layout
    // =========================================================

    @Override
    public Dimension getPreferredSize() {
        int n = (model == null) ? 1 : Math.max(1, model.getTubeCount());
        int w = padX * 2 + n * tubeWidth + (n - 1) * tubeGap;
        int h = padY * 2 + tubeHeight + rackBaseHeight
                + (labelVisible ? 32 : 0);
        return new Dimension(w, h);
    }

    // =========================================================
    //  Theme-Bindung
    // =========================================================

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        // Initialen Theme-Zustand übernehmen
        FTheme t = FTheme.getInstance();
        backgroundColor = t.getBackground();
        rackColor       = t.getSurface();
        rackRimColor    = t.getPrimary();
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        FTheme.getInstance().removeThemeListener(themeListener);
        animTimer.stop();
        bubbleTimer.stop();
    }

    // =========================================================
    //  Listener
    // =========================================================

    public void addTubeRackListener(FTubeRackListener l) {
        if (l != null) listeners.add(l);
    }

    public void removeTubeRackListener(FTubeRackListener l) {
        listeners.remove(l);
    }

    // =========================================================
    //  JavaBean-Properties (Getter / Setter)
    // =========================================================

    public Color getBackgroundColor()                 { return backgroundColor; }
    public void  setBackgroundColor(Color c)          { backgroundColor = c; repaint(); }

    public Color getRackColor()                       { return rackColor; }
    public void  setRackColor(Color c)                { rackColor = c; repaint(); }

    public Color getRackRimColor()                    { return rackRimColor; }
    public void  setRackRimColor(Color c)             { rackRimColor = c; repaint(); }

    public int  getTubeWidth()                        { return tubeWidth; }
    public void setTubeWidth(int w)                   { tubeWidth = Math.max(16, w); revalidate(); repaint(); }

    public int  getTubeHeight()                       { return tubeHeight; }
    public void setTubeHeight(int h)                  { tubeHeight = Math.max(40, h); revalidate(); repaint(); }

    public int  getTubeGap()                          { return tubeGap; }
    public void setTubeGap(int g)                     { tubeGap = Math.max(0, g); revalidate(); repaint(); }

    public int  getPadX()                             { return padX; }
    public void setPadX(int p)                        { padX = Math.max(0, p); revalidate(); repaint(); }

    public int  getPadY()                             { return padY; }
    public void setPadY(int p)                        { padY = Math.max(0, p); revalidate(); repaint(); }

    public int  getRackBaseHeight()                   { return rackBaseHeight; }
    public void setRackBaseHeight(int h)              { rackBaseHeight = Math.max(0, h); revalidate(); repaint(); }

    public double getTiltAngleDeg()                   { return tiltAngleDeg; }
    public void   setTiltAngleDeg(double d)           { tiltAngleDeg = d; repaint(); }

    public double getOvershootFactor()                { return overshootFactor; }
    public void   setOvershootFactor(double f)        { overshootFactor = Math.max(0, Math.min(0.30, f)); }

    public int  getWaveSamples()                      { return waveSamples; }
    public void setWaveSamples(int n)                 {
        n = Math.max(10, Math.min(200, n));
        waveSamples = n;
        for (TubeState st : states) st.resize(n);
    }

    public boolean isBubblesEnabled()                 { return bubblesEnabled; }
    public void    setBubblesEnabled(boolean b)       { bubblesEnabled = b; repaint(); }

    public boolean isFoamEnabled()                    { return foamEnabled; }
    public void    setFoamEnabled(boolean b)          { foamEnabled = b; repaint(); }

    public boolean isTiltEnabled()                    { return tiltEnabled; }
    public void    setTiltEnabled(boolean b)          { tiltEnabled = b; if (!b) { for(TubeState s:states) s.tiltTarget=0.0; } ensureRunning(); }

    public boolean isLabelVisible()                   { return labelVisible; }
    public void    setLabelVisible(boolean v)         { labelVisible = v; if (fitToSize) fitTubes(); revalidate(); repaint(); }

    /**
     * Ob die Gläser die Komponente ausfüllen: Höhe aus der Komponente, Breite
     * geteilt durch die Zahl der Gläser (höchstens {@link #getMaxFitTubeWidth()}),
     * der Ständer steht mittig. Dann gelten {@code tubeWidth} und {@code tubeHeight}
     * nur bis zur nächsten Größenänderung.
     */
    public boolean isFitToSize()                      { return fitToSize; }
    public void    setFitToSize(boolean b)            { fitToSize = b; if (b) fitTubes(); revalidate(); repaint(); }

    public int  getMaxFitTubeWidth()                  { return maxFitTubeWidth; }
    public void setMaxFitTubeWidth(int w)             { maxFitTubeWidth = Math.max(16, w); if (fitToSize) fitTubes(); repaint(); }

    // =========================================================
    //  Auswahl
    // =========================================================

    /** Das gewählte Glas oder -1. */
    public int getSelectedIndex() { return selectedIndex; }

    /** Wählt ein Glas (-1: keins), ohne es den Zuhörern zu melden. */
    public void setSelectedIndex(int index) {
        int n = model == null ? 0 : model.getTubeCount();
        selectedIndex = (index >= 0 && index < n) ? index : -1;
        repaint();
    }

    /** Wo ein Glas steht (ohne Kippen), in Komponenten-Koordinaten; {@code null} bei ungültigem Index. */
    public Rectangle getTubeBounds(int index) {
        if (model == null || index < 0 || index >= model.getTubeCount()) {
            return null;
        }
        return new Rectangle(originX() + index * (tubeWidth + gap()), padY, tubeWidth, tubeHeight);
    }

    /** Für Tests: ein Klick an dieser Stelle, wie mit der Maus. */
    public void simulateClickForTest(int x, int y) {
        handleClick(x, y);
    }

    /** Beendet Füll- und Kipp-Animationen: Die Gläser stehen sofort auf ihrem Endstand. */
    public void finishAnimation() {
        for (TubeState st : states) {
            st.displayFill = st.finalFill;
            st.targetFill = st.finalFill;
            st.phase = Phase.IDLE;
            st.tiltCurrent = st.tiltTarget;
            java.util.Arrays.fill(st.wavePos, 0.0);
            java.util.Arrays.fill(st.waveVel, 0.0);
        }
        repaint();
    }
}
