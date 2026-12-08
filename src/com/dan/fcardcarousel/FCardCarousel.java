package com.dan.fcardcarousel;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;

/**
 * FCardCarousel — 3D-Karussell mit Tiefenstaffelung.
 * <p>
 * Eingabefelder auf Glaskarten, die als 3D-Karussell rotieren.
 * Die vordere Karte ist groß und editierbar, die hinteren werden
 * kleiner und transparenter (Pseudo-3D mit Skalierung + Alpha).
 * <p>
 * Mausrad oder Drag dreht das Karussell mit Trägheit + Einrasten.
 * Abgeschlossene Karten bekommen einen Glasrand-Glow.
 * Physik: Drehimpuls mit Reibung und Snap-to-Center-Feder.
 */
public class FCardCarousel extends JPanel {

    // ================================================================
    //  Farben (F-Style / Laboratory Dark)
    // ================================================================
    private Color primaryColor        = new Color(0x00, 0xB5, 0xAD);
    private Color accentColor         = new Color(0x8B, 0x00, 0x24);
    private Color completedColor      = new Color(0x00, 0xCC, 0x66);
    private Color completedAccent     = new Color(0x00, 0x77, 0x3C);
    private Color cardSurface         = new Color(0x18, 0x1C, 0x28);
    private Color cardSurfaceLight    = new Color(0x22, 0x28, 0x36);
    private Color glassRim            = new Color(140, 200, 255, 130);
    private Color glassBody           = new Color(180, 220, 255, 30);
    private Color textColor           = new Color(0xEA, 0xFB, 0xFF);
    private Color textMuted           = new Color(0xEA, 0xFB, 0xFF, 130);
    private Color backgroundColor     = new Color(0x0E, 0x10, 0x18);

    // ================================================================
    //  Karussell-Geometrie
    // ================================================================
    private int cardWidth             = 320;
    private int cardHeight            = 210;
    private int cardArc               = 22;
    private double depthRadius        = 280;   // Radius des 3D-Kreises
    private double minScale           = 0.45;  // Skalierung der hintersten Karte
    private double minAlpha           = 0.25;  // Transparenz der hintersten Karte
    private double tiltFactor         = 0.35;  // Y-Versatz (Pseudo-Perspektive)

    // ================================================================
    //  Physik-Parameter
    // ================================================================
    private double angularVelocity;            // aktuelle Drehgeschwindigkeit (rad/frame)
    private double currentAngle;               // aktuelle Drehposition (rad)
    private double angularFriction    = 0.92;  // Reibungsdämpfung
    private double snapStrength       = 0.06;  // Snap-to-Center-Federstärke
    private double snapThreshold      = 0.003; // unter diesem Wert einrasten
    private double dragSensitivity    = 0.006; // px → rad
    private double wheelStep          = 1.0;   // eine Karte pro Mausrad-Stufe
    private double flingDecay         = 0.94;  // Fling-Auslauf

    // ================================================================
    //  Interne Zustände
    // ================================================================
    private FCardCarouselModel model;
    private int frontCardIndex;                // aktuell vorn (snap target)
    private boolean dragging;
    private int dragStartX;
    private double dragStartAngle;
    private boolean editing;                   // vordere Karte wird gerade editiert
    private double editTransition;             // 0..1 (Übergang in den Edit-Modus)
    private double time;
    private final Timer animTimer;

    // ---- Eingebettete Swing-Komponenten ----
    private JTextField activeTextField;
    private JTextArea activeTextArea;
    private JComboBox<String> activeComboBox;
    private JPanel editorContainer;

    // ---- Reflexions-Partikel ----
    private final List<ReflectionDot> reflectionDots = new ArrayList<ReflectionDot>();

    // ---- Listener ----
    private final List<ActionListener> submitListeners = new ArrayList<ActionListener>();

    // ================================================================
    //  Innere Klassen
    // ================================================================

    /** Projizierte Karte, sortiert nach Tiefe für Painter's Algo. */
    private static class ProjectedCard {
        int cardIndex;
        double screenX, screenY;
        double scale;
        double depth;       // z-Wert (−1 = vorn, +1 = hinten)
        double alpha;
        double angle;       // Winkel im Kreis
    }

    private static class ReflectionDot {
        double baseAngle;
        double speed;
        double orbitRadius;
        float size;
    }

    // ================================================================
    //  Konstruktoren
    // ================================================================

    public FCardCarousel() {
        setOpaque(false);
        setLayout(null);
        setPreferredSize(new Dimension(900, 520));

        // Editor-Container (unsichtbares Panel für die Eingabe-Widgets)
        editorContainer = new JPanel(null);
        editorContainer.setOpaque(false);
        editorContainer.setVisible(false);
        add(editorContainer);

        animTimer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        // Reflexions-Partikel
        java.util.Random rng = new java.util.Random(42);
        for (int i = 0; i < 50; i++) {
            ReflectionDot rd = new ReflectionDot();
            rd.baseAngle = rng.nextDouble() * Math.PI * 2;
            rd.speed = 0.002 + rng.nextDouble() * 0.008;
            rd.orbitRadius = 0.3 + rng.nextDouble() * 0.7;
            rd.size = 1.0f + rng.nextFloat() * 2.0f;
            reflectionDots.add(rd);
        }

        // ---- Maus-Interaktion ----
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (editing) return;
                dragging = true;
                dragStartX = e.getX();
                dragStartAngle = currentAngle;
                angularVelocity = 0;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!dragging || editing) return;
                double dx = e.getX() - dragStartX;
                currentAngle = dragStartAngle + dx * dragSensitivity;
                angularVelocity = dx * dragSensitivity * 0.3;
                dragStartX = e.getX();
                dragStartAngle = currentAngle;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        };

        addMouseListener(ma);
        addMouseMotionListener(ma);

        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (editing) return;
                int clicks = e.getWheelRotation();
                double step = getAngleStep();
                angularVelocity += clicks * step * 0.4;
            }
        });

        // ESC zum Schließen des Editors
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeEditor");
        getActionMap().put("closeEditor", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (editing) closeEditor(true);
            }
        });
    }

    public FCardCarousel(FCardCarouselModel model) {
        this();
        setModel(model);
    }

    // ================================================================
    //  Model-Binding
    // ================================================================

    public void setModel(FCardCarouselModel model) {
        this.model = model;
        currentAngle = 0;
        angularVelocity = 0;
        frontCardIndex = 0;
        model.addPropertyChangeListener(new PropertyChangeListener() {
            @Override
            public void propertyChange(PropertyChangeEvent evt) {
                repaint();
            }
        });
        ensureRunning();
    }

    public FCardCarouselModel getModel() {
        return model;
    }

    // ================================================================
    //  Action-Listener (Submit)
    // ================================================================

    public void addSubmitListener(ActionListener l) {
        submitListeners.add(l);
    }

    public void removeSubmitListener(ActionListener l) {
        submitListeners.remove(l);
    }

    private void fireSubmit() {
        ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "submit");
        for (ActionListener l : submitListeners) l.actionPerformed(e);
    }

    // ================================================================
    //  Karussell-Mathematik
    // ================================================================

    private double getAngleStep() {
        if (model == null || model.getCardCount() == 0) return Math.PI * 2;
        return (Math.PI * 2.0) / model.getCardCount();
    }

    /** Berechnet die projizierten Karten, sortiert nach Tiefe (hinten→vorn). */
    private List<ProjectedCard> projectCards() {
        List<ProjectedCard> projected = new ArrayList<ProjectedCard>();
        if (model == null) return projected;
        int n = model.getCardCount();
        if (n == 0) return projected;

        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0 - 10;
        double step = getAngleStep();

        for (int i = 0; i < n; i++) {
            ProjectedCard pc = new ProjectedCard();
            pc.cardIndex = i;
            pc.angle = step * i + currentAngle;

            // Normieren auf [0, 2π)
            pc.angle = pc.angle % (Math.PI * 2);
            if (pc.angle < 0) pc.angle += Math.PI * 2;

            // 3D-Projektion: X = sin(angle), Z = cos(angle)
            double sinA = Math.sin(pc.angle);
            double cosA = Math.cos(pc.angle);

            pc.depth = cosA;  // -1 = hinten, +1 = vorn
            pc.screenX = cx + sinA * depthRadius;
            pc.screenY = cy + cosA * depthRadius * tiltFactor;

            // Skalierung und Alpha basierend auf Tiefe
            double t = (cosA + 1.0) / 2.0; // 0 = hinten, 1 = vorn
            pc.scale = minScale + (1.0 - minScale) * t;
            pc.alpha = minAlpha + (1.0 - minAlpha) * t * t; // quadratisch für schärferen Falloff

            projected.add(pc);
        }

        // Sortieren: hinterste zuerst (Painter's Algorithmus)
        Collections.sort(projected, new Comparator<ProjectedCard>() {
            @Override
            public int compare(ProjectedCard a, ProjectedCard b) {
                return Double.compare(a.depth, b.depth);
            }
        });

        return projected;
    }

    /** Findet den Index der Karte, die am nächsten an "vorn" (angle ≈ 0) steht. */
    private int findFrontCardIndex() {
        if (model == null || model.getCardCount() == 0) return 0;
        int n = model.getCardCount();
        double step = getAngleStep();
        int best = 0;
        double bestDist = Double.MAX_VALUE;

        for (int i = 0; i < n; i++) {
            double angle = step * i + currentAngle;
            // Normiere auf [-π, π)
            angle = angle % (Math.PI * 2);
            if (angle > Math.PI) angle -= Math.PI * 2;
            if (angle < -Math.PI) angle += Math.PI * 2;
            double dist = Math.abs(angle);
            if (dist < bestDist) {
                bestDist = dist;
                best = i;
            }
        }
        return best;
    }

    /** Berechnet den Snap-Winkel, der Karte `index` nach vorn bringt. */
    private double getSnapAngleFor(int index) {
        double step = getAngleStep();
        double targetAngle = -step * index;
        // Nächste Vielfache von 2π finden
        double diff = targetAngle - currentAngle;
        diff = diff % (Math.PI * 2);
        if (diff > Math.PI) diff -= Math.PI * 2;
        if (diff < -Math.PI) diff += Math.PI * 2;
        return currentAngle + diff;
    }

    // ================================================================
    //  Physik-Engine
    // ================================================================

    private void ensureRunning() {
        if (!animTimer.isRunning()) animTimer.start();
    }

    private void tick() {
        if (getWidth() < 10 || getHeight() < 10) return;
        time += 0.016;

        // 1) Wenn nicht gedraggt: Reibung + Snap
        if (!dragging && !editing) {
            angularVelocity *= angularFriction;

            // Snap-to-Center: Feder zum nächsten Karten-Slot
            if (Math.abs(angularVelocity) < 0.03) {
                frontCardIndex = findFrontCardIndex();
                double snapTarget = getSnapAngleFor(frontCardIndex);
                double snapDelta = snapTarget - currentAngle;
                angularVelocity += snapDelta * snapStrength;

                // Einrasten
                if (Math.abs(snapDelta) < snapThreshold && Math.abs(angularVelocity) < snapThreshold) {
                    currentAngle = snapTarget;
                    angularVelocity = 0;
                }
            }
        }

        // 2) Winkel-Update
        if (!editing) {
            currentAngle += angularVelocity;
        }
        frontCardIndex = findFrontCardIndex();

        // 3) Edit-Transition
        double editTarget = editing ? 1.0 : 0.0;
        editTransition += (editTarget - editTransition) * 0.12;
        if (Math.abs(editTarget - editTransition) < 0.005) {
            editTransition = editTarget;
        }

        // 4) Editor-Container positionieren
        if (editing && editorContainer.isVisible()) {
            int w = getWidth();
            int h = getHeight();
            int ew = (int) (cardWidth * 0.85);
            int eh = getEditorHeight();
            int ex = (w - ew) / 2;
            int ey = (int) (h / 2.0 - 10 + depthRadius * tiltFactor - cardHeight * 0.5 * 1.0)
                     + cardHeight - eh - 20;
            editorContainer.setBounds(ex, ey, ew, eh);
        }

        repaint();
    }

    private int getEditorHeight() {
        if (model == null || frontCardIndex >= model.getCardCount()) return 36;
        FCarouselCard card = model.getCards().get(frontCardIndex);
        return card.getType() == FCardFieldType.MULTILINE ? 80 : 36;
    }

    // ================================================================
    //  Click-Handling
    // ================================================================

    private void handleClick(int mx, int my) {
        if (model == null || model.getCardCount() == 0) return;

        if (editing) {
            // Klick außerhalb? → Editor schließen
            Rectangle edBounds = editorContainer.getBounds();
            // Karten-Bereich der vordersten Karte
            double cx = getWidth() / 2.0;
            double cy = getHeight() / 2.0 - 10 + depthRadius * tiltFactor;
            double cw = cardWidth;
            double ch = cardHeight;
            Rectangle2D cardRect = new Rectangle2D.Double(
                    cx - cw / 2 - 20, cy - ch / 2 - 20, cw + 40, ch + 40);
            if (!cardRect.contains(mx, my)) {
                closeEditor(true);
            }
            return;
        }

        // Prüfen, ob die vorderste Karte geklickt wurde
        List<ProjectedCard> projected = projectCards();
        if (projected.isEmpty()) return;

        // Vorderste Karte (letzte in der sortierten Liste)
        ProjectedCard front = projected.get(projected.size() - 1);
        double fw = cardWidth * front.scale;
        double fh = cardHeight * front.scale;
        Rectangle2D frontRect = new Rectangle2D.Double(
                front.screenX - fw / 2, front.screenY - fh / 2, fw, fh);

        if (frontRect.contains(mx, my)) {
            openEditor(front.cardIndex);
            return;
        }

        // Klick auf eine hintere Karte → dahin rotieren
        for (int i = projected.size() - 2; i >= 0; i--) {
            ProjectedCard pc = projected.get(i);
            double pw = cardWidth * pc.scale;
            double ph = cardHeight * pc.scale;
            Rectangle2D r = new Rectangle2D.Double(
                    pc.screenX - pw / 2, pc.screenY - ph / 2, pw, ph);
            if (r.contains(mx, my)) {
                rotateTo(pc.cardIndex);
                return;
            }
        }
    }

    /** Dreht das Karussell sanft zur angegebenen Karte. */
    public void rotateTo(int cardIndex) {
        if (editing) closeEditor(true);
        double target = getSnapAngleFor(cardIndex);
        double diff = target - currentAngle;
        angularVelocity = diff * 0.15;
    }

    /** Nächste Karte. */
    public void next() {
        if (model == null) return;
        rotateTo((frontCardIndex + 1) % model.getCardCount());
    }

    /** Vorherige Karte. */
    public void previous() {
        if (model == null) return;
        rotateTo((frontCardIndex - 1 + model.getCardCount()) % model.getCardCount());
    }

    // ================================================================
    //  Editor öffnen / schließen
    // ================================================================

    private void openEditor(int cardIndex) {
        if (editing) closeEditor(false);
        frontCardIndex = cardIndex;
        editing = true;

        FCarouselCard card = model.getCards().get(cardIndex);
        String currentVal = model.getValue(card.getKey());
        int ew = (int) (cardWidth * 0.85);

        editorContainer.removeAll();
        editorContainer.setVisible(true);

        switch (card.getType()) {
            case COMBO:
                activeComboBox = new JComboBox<String>(card.getOptions());
                styleComboBox(activeComboBox);
                if (currentVal != null && !currentVal.isEmpty()) {
                    activeComboBox.setSelectedItem(currentVal);
                }
                activeComboBox.addActionListener(new ActionListener() {
                    @Override
                    public void actionPerformed(ActionEvent e) {
                        Object sel = activeComboBox.getSelectedItem();
                        if (sel != null) model.setValue(card.getKey(), sel.toString());
                    }
                });
                activeComboBox.setBounds(0, 0, ew, 34);
                editorContainer.add(activeComboBox);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() { activeComboBox.requestFocusInWindow(); }
                });
                break;

            case MULTILINE:
                activeTextArea = new JTextArea(currentVal != null ? currentVal : "");
                styleTextArea(activeTextArea);
                activeTextArea.setBounds(0, 0, ew, 78);
                editorContainer.add(activeTextArea);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() { activeTextArea.requestFocusInWindow(); }
                });
                break;

            default: // TEXT, NUMBER, DATE
                activeTextField = new JTextField(currentVal != null ? currentVal : "");
                styleTextField(activeTextField, card);
                activeTextField.addActionListener(new ActionListener() {
                    @Override
                    public void actionPerformed(ActionEvent e) {
                        commitAndAdvance();
                    }
                });
                activeTextField.setBounds(0, 0, ew, 34);
                editorContainer.add(activeTextField);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() { activeTextField.requestFocusInWindow(); }
                });
                break;
        }

        editorContainer.revalidate();
        editorContainer.repaint();
    }

    private void closeEditor(boolean commit) {
        if (!editing) return;
        if (commit && model != null && frontCardIndex < model.getCardCount()) {
            FCarouselCard card = model.getCards().get(frontCardIndex);
            if (activeTextField != null) {
                String txt = activeTextField.getText().trim();
                if (card.getType() == FCardFieldType.NUMBER) {
                    txt = txt.replaceAll("[^0-9.,\\-]", "");
                }
                model.setValue(card.getKey(), txt);
            }
            if (activeTextArea != null) {
                model.setValue(card.getKey(), activeTextArea.getText().trim());
            }
            if (activeComboBox != null) {
                Object sel = activeComboBox.getSelectedItem();
                if (sel != null) model.setValue(card.getKey(), sel.toString());
            }
        }

        editorContainer.removeAll();
        editorContainer.setVisible(false);
        activeTextField = null;
        activeTextArea = null;
        activeComboBox = null;
        editing = false;

        // Submit prüfen
        if (model != null && model.isComplete()) {
            Timer t = new Timer(600, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    ((Timer) e.getSource()).stop();
                    fireSubmit();
                }
            });
            t.setRepeats(false);
            t.start();
        }
    }

    /** Commit und zur nächsten unausgefüllten Karte weiterdrehen. */
    private void commitAndAdvance() {
        if (model == null) return;
        closeEditor(true);
        // Nächste leere Karte finden
        int n = model.getCardCount();
        for (int i = 1; i <= n; i++) {
            int idx = (frontCardIndex + i) % n;
            String v = model.getValue(model.getCards().get(idx).getKey());
            if (v == null || v.trim().isEmpty()) {
                rotateTo(idx);
                // Editor nach Rotation öffnen
                Timer t = new Timer(500, new ActionListener() {
                    @Override
                    public void actionPerformed(ActionEvent e) {
                        ((Timer) e.getSource()).stop();
                        openEditor(idx);
                    }
                });
                t.setRepeats(false);
                t.start();
                return;
            }
        }
    }

    // ================================================================
    //  Component-Styling
    // ================================================================

    private void styleTextField(JTextField tf, FCarouselCard card) {
        tf.setOpaque(true);
        tf.setForeground(textColor);
        tf.setBackground(new Color(0x10, 0x14, 0x22));
        tf.setCaretColor(primaryColor);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(primaryColor.getRed(),
                        primaryColor.getGreen(), primaryColor.getBlue(), 100), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        if (card.getType() == FCardFieldType.DATE) {
            tf.setToolTipText("TT.MM.JJJJ");
        }
    }

    private void styleTextArea(JTextArea ta) {
        ta.setOpaque(true);
        ta.setForeground(textColor);
        ta.setBackground(new Color(0x10, 0x14, 0x22));
        ta.setCaretColor(primaryColor);
        ta.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(primaryColor.getRed(),
                        primaryColor.getGreen(), primaryColor.getBlue(), 100), 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
    }

    private void styleComboBox(JComboBox<String> cb) {
        cb.setForeground(textColor);
        cb.setBackground(new Color(0x10, 0x14, 0x22));
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 15));
    }

    // ================================================================
    //  Painting
    // ================================================================

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = getWidth();
        int h = getHeight();

        // Hintergrund
        g2.setColor(backgroundColor);
        g2.fillRect(0, 0, w, h);

        // Bodenreflexion / Ambient-Partikel
        drawAmbient(g2, w, h);

        // Karussell-Karten
        if (model != null && model.getCardCount() > 0) {
            drawCarousel(g2, w, h);
            drawIndicators(g2, w, h);
            drawProgress(g2, w, h);
        }

        g2.dispose();
    }

    private void drawAmbient(Graphics2D g2, int w, int h) {
        // Subtiler radialer Bodenglow
        double cx = w / 2.0;
        double cy = h * 0.85;
        RadialGradientPaint glow = new RadialGradientPaint(
                (float) cx, (float) cy, (float) (w * 0.4),
                new float[]{0f, 1f},
                new Color[]{new Color(primaryColor.getRed(), primaryColor.getGreen(),
                        primaryColor.getBlue(), 15), new Color(0, 0, 0, 0)});
        g2.setPaint(glow);
        g2.fillRect(0, 0, w, h);

        // Reflexionspunkte
        for (ReflectionDot rd : reflectionDots) {
            double angle = rd.baseAngle + time * rd.speed;
            double rx = cx + Math.cos(angle) * w * 0.45 * rd.orbitRadius;
            double ry = cy + Math.sin(angle) * h * 0.15 * rd.orbitRadius;
            float alpha = (float) (0.04 + 0.03 * Math.sin(time * 1.5 + rd.baseAngle));
            g2.setColor(new Color(primaryColor.getRed(), primaryColor.getGreen(),
                    primaryColor.getBlue(), Math.max(0, Math.min(255, (int) (alpha * 255)))));
            g2.fill(new Ellipse2D.Double(rx - rd.size, ry - rd.size,
                    rd.size * 2, rd.size * 2));
        }
    }

    private void drawCarousel(Graphics2D g2, int w, int h) {
        List<ProjectedCard> projected = projectCards();

        for (ProjectedCard pc : projected) {
            boolean isFront = (pc.cardIndex == frontCardIndex && pc.depth > 0.7);
            drawCard(g2, pc, isFront);
        }
    }

    private void drawCard(Graphics2D g2, ProjectedCard pc, boolean isFront) {
        if (model == null) return;
        FCarouselCard card = model.getCards().get(pc.cardIndex);
        String value = model.getValue(card.getKey());
        boolean completed = value != null && !value.trim().isEmpty();

        double s = pc.scale;
        double w = cardWidth * s;
        double h = cardHeight * s;
        double x = pc.screenX - w / 2;
        double y = pc.screenY - h / 2;
        double arc = cardArc * s;

        // Edit-Transition: vordere Karte wächst leicht
        if (isFront && editTransition > 0.01) {
            double grow = 1.0 + editTransition * 0.08;
            double newW = w * grow;
            double newH = h * grow;
            x -= (newW - w) / 2;
            y -= (newH - h) / 2;
            w = newW;
            h = newH;
        }

        RoundRectangle2D cardShape = new RoundRectangle2D.Double(x, y, w, h, arc, arc);

        Composite origComp = g2.getComposite();
        float alphaF = (float) pc.alpha;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaF));

        // ---- 1) Schatten ----
        for (int sh = 5; sh >= 1; sh--) {
            int sa = (int) (12 + sh * 6);
            g2.setColor(new Color(0, 0, 0, Math.min(255, sa)));
            g2.fill(new RoundRectangle2D.Double(
                    x + sh * 1.5, y + sh * 2, w, h, arc, arc));
        }

        // ---- 2) Kartenfläche ----
        GradientPaint cardGrad = new GradientPaint(
                (float) x, (float) y, cardSurface,
                (float) x, (float) (y + h), cardSurfaceLight);
        g2.setPaint(cardGrad);
        g2.fill(cardShape);

        // ---- 3) Glasfüllung ----
        g2.setColor(glassBody);
        g2.fill(cardShape);

        // ---- 4) Liquid-Akzent am oberen Rand ----
        {
            Shape oldClip = g2.getClip();
            g2.setClip(cardShape);
            int accentH = (int) (4 * s);
            Color top = completed ? completedColor : primaryColor;
            Color bot = completed ? completedAccent : accentColor;
            GradientPaint accentGrad = new GradientPaint(
                    (float) x, (float) y, top,
                    (float) (x + w), (float) (y + accentH), bot);
            g2.setPaint(accentGrad);
            g2.fill(new Rectangle2D.Double(x, y, w, accentH));
            g2.setClip(oldClip);
        }

        // ---- 5) Glasrand ----
        Color rimColor = completed
                ? new Color(completedColor.getRed(), completedColor.getGreen(),
                             completedColor.getBlue(), 140)
                : glassRim;
        // Pulsierender Glow für completed
        if (completed) {
            float glowA = (float) (0.15 + 0.1 * Math.sin(time * 2.5 + pc.cardIndex));
            g2.setColor(new Color(completedColor.getRed(), completedColor.getGreen(),
                    completedColor.getBlue(), (int) (glowA * 255)));
            g2.setStroke(new BasicStroke((float) (6 * s)));
            g2.draw(cardShape);
        }
        g2.setColor(rimColor);
        g2.setStroke(new BasicStroke((float) (1.8 * s)));
        g2.draw(cardShape);

        // ---- 6) Glanz-Streifen ----
        {
            Shape oldClip = g2.getClip();
            g2.setClip(cardShape);
            double shX = x + w * 0.06;
            double shY = y + h * 0.05;
            double shW = w * 0.18;
            double shH = h * 0.5;
            GradientPaint shinePaint = new GradientPaint(
                    (float) shX, (float) shY, new Color(255, 255, 255, 70),
                    (float) (shX + shW), (float) (shY + shH), new Color(255, 255, 255, 0));
            g2.setPaint(shinePaint);
            g2.fill(new Ellipse2D.Double(shX, shY, shW, shH));
            g2.setClip(oldClip);
        }

        // ---- 7) Text-Inhalt ----
        float fontSize = (float) (s * 15);
        if (fontSize < 6) { g2.setComposite(origComp); return; }

        // Kartennummer (oben rechts)
        Font numFont = new Font("Segoe UI", Font.BOLD, (int) (s * 11));
        g2.setFont(numFont);
        String numStr = (pc.cardIndex + 1) + "/" + model.getCardCount();
        FontMetrics nfm = g2.getFontMetrics();
        g2.setColor(new Color(textMuted.getRed(), textMuted.getGreen(),
                textMuted.getBlue(), (int) (textMuted.getAlpha() * 0.5)));
        g2.drawString(numStr, (float) (x + w - nfm.stringWidth(numStr) - 10 * s),
                (float) (y + 18 * s));

        // Label
        Font labelFont = new Font("Segoe UI", Font.BOLD, (int) Math.max(9, s * 17));
        g2.setFont(labelFont);
        FontMetrics lfm = g2.getFontMetrics();
        String label = card.getLabel();
        float lx = (float) (x + 16 * s);
        float ly = (float) (y + 32 * s);

        // Textschatten
        g2.setColor(new Color(0, 0, 0, 100));
        g2.drawString(label, lx + 1, ly + 1);
        g2.setColor(textColor);
        g2.drawString(label, lx, ly);

        // Beschreibung
        if (card.getDescription() != null && s > 0.55) {
            Font descFont = new Font("Segoe UI", Font.PLAIN, (int) Math.max(8, s * 12));
            g2.setFont(descFont);
            g2.setColor(textMuted);
            g2.drawString(card.getDescription(), lx, ly + lfm.getHeight() * 0.9f);
        }

        // Wert anzeigen (wenn vorhanden und nicht im Edit-Modus für diese Karte)
        if (completed && !(isFront && editing)) {
            Font valFont = new Font("Segoe UI", Font.PLAIN, (int) Math.max(8, s * 14));
            g2.setFont(valFont);
            FontMetrics vfm = g2.getFontMetrics();

            String displayVal = value;
            int maxW = (int) (w - 32 * s);
            if (vfm.stringWidth(displayVal) > maxW) {
                while (displayVal.length() > 3 && vfm.stringWidth(displayVal + "…") > maxW) {
                    displayVal = displayVal.substring(0, displayVal.length() - 1);
                }
                displayVal += "…";
            }

            float vx = (float) (x + 16 * s);
            float vy = (float) (y + h - 22 * s);

            // Wert-Hintergrund
            int vw = vfm.stringWidth(displayVal);
            g2.setColor(new Color(primaryColor.getRed(), primaryColor.getGreen(),
                    primaryColor.getBlue(), 18));
            g2.fill(new RoundRectangle2D.Double(
                    vx - 6, vy - vfm.getAscent() - 3, vw + 12, vfm.getHeight() + 6,
                    8, 8));

            g2.setColor(new Color(completedColor.getRed(), completedColor.getGreen(),
                    completedColor.getBlue(), 220));
            g2.drawString(displayVal, vx, vy);

            // Checkmark
            g2.setColor(completedColor);
            g2.setFont(new Font("Segoe UI", Font.BOLD, (int) (s * 16)));
            g2.drawString("✓", (float) (x + w - 24 * s), (float) (y + h - 18 * s));
        }

        // Feldtyp-Icon (unausgefüllt)
        if (!completed && s > 0.5) {
            Font typeFont = new Font("Segoe UI", Font.ITALIC, (int) Math.max(8, s * 11));
            g2.setFont(typeFont);
            float pulse = (float) (0.4 + 0.3 * Math.sin(time * 2 + pc.cardIndex));
            g2.setColor(new Color(textColor.getRed(), textColor.getGreen(),
                    textColor.getBlue(), (int) (pulse * 255)));
            String hint = isFront ? "▸ Klick zum Bearbeiten" : card.getType().getLabel();
            g2.drawString(hint, (float) (x + 16 * s), (float) (y + h - 20 * s));
        }

        g2.setComposite(origComp);
    }

    // ---- Indikatoren (Punkte unterhalb) ----

    private void drawIndicators(Graphics2D g2, int w, int h) {
        if (model == null) return;
        int n = model.getCardCount();
        int dotSize = 8;
        int gap = 14;
        int totalW = n * dotSize + (n - 1) * (gap - dotSize);
        int startX = (w - totalW) / 2;
        int y = h - 55;

        for (int i = 0; i < n; i++) {
            int dx = startX + i * gap;
            boolean active = (i == frontCardIndex);
            String val = model.getValue(model.getCards().get(i).getKey());
            boolean completed = val != null && !val.trim().isEmpty();

            if (active) {
                g2.setColor(primaryColor);
                g2.fill(new RoundRectangle2D.Double(dx - 4, y, dotSize + 8, dotSize, dotSize, dotSize));
            } else if (completed) {
                g2.setColor(new Color(completedColor.getRed(), completedColor.getGreen(),
                        completedColor.getBlue(), 200));
                g2.fill(new Ellipse2D.Double(dx, y, dotSize, dotSize));
            } else {
                g2.setColor(new Color(255, 255, 255, 50));
                g2.fill(new Ellipse2D.Double(dx, y, dotSize, dotSize));
            }
        }
    }

    // ---- Fortschrittstext ----

    private void drawProgress(Graphics2D g2, int w, int h) {
        if (model == null) return;
        int done = model.getCompletedCount();
        int total = model.getCardCount();
        String txt = done + " / " + total + " ausgefüllt";
        Font f = new Font("Segoe UI", Font.PLAIN, 12);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(textMuted);
        g2.drawString(txt, (w - fm.stringWidth(txt)) / 2, h - 18);
    }

    // ================================================================
    //  Bean-Properties
    // ================================================================

    public Color getPrimaryColor()                     { return primaryColor; }
    public void setPrimaryColor(Color c)               { primaryColor = c; repaint(); }

    public Color getAccentColor()                      { return accentColor; }
    public void setAccentColor(Color c)                { accentColor = c; repaint(); }

    public Color getCompletedColor()                   { return completedColor; }
    public void setCompletedColor(Color c)             { completedColor = c; repaint(); }

    public Color getBackgroundColor()                  { return backgroundColor; }
    public void setBackgroundColor(Color c)            { backgroundColor = c; repaint(); }

    public int getCardWidth()                          { return cardWidth; }
    public void setCardWidth(int v)                    { cardWidth = v; repaint(); }

    public int getCardHeight()                         { return cardHeight; }
    public void setCardHeight(int v)                   { cardHeight = v; repaint(); }

    public int getCardArc()                            { return cardArc; }
    public void setCardArc(int v)                      { cardArc = v; repaint(); }

    public double getDepthRadius()                     { return depthRadius; }
    public void setDepthRadius(double v)               { depthRadius = v; repaint(); }

    public double getMinScale()                        { return minScale; }
    public void setMinScale(double v)                  { minScale = v; repaint(); }

    public double getMinAlpha()                        { return minAlpha; }
    public void setMinAlpha(double v)                  { minAlpha = v; repaint(); }

    public double getTiltFactor()                      { return tiltFactor; }
    public void setTiltFactor(double v)                { tiltFactor = v; repaint(); }

    public double getSnapStrength()                    { return snapStrength; }
    public void setSnapStrength(double v)              { snapStrength = v; }

    public double getAngularFriction()                 { return angularFriction; }
    public void setAngularFriction(double v)           { angularFriction = v; }

    public int getFrontCardIndex()                     { return frontCardIndex; }

    // ================================================================
    //  Public API
    // ================================================================

    /** Formular zurücksetzen. */
    public void reset() {
        closeEditor(false);
        if (model != null) {
            for (FCarouselCard c : model.getCards()) {
                model.setValue(c.getKey(), "");
            }
        }
        currentAngle = 0;
        angularVelocity = 0;
        frontCardIndex = 0;
        ensureRunning();
        repaint();
    }

    // ================================================================
    //  Lifecycle
    // ================================================================

    @Override
    public void addNotify() {
        super.addNotify();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        animTimer.stop();
    }
}
