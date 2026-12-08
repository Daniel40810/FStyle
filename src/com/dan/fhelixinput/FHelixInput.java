package com.dan.fhelixinput;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;

/**
 * FHelixInput — DNA-Doppelhelix-Eingabeformular.
 * <p>
 * Eingabefelder auf einer rotierenden Doppelhelix angeordnet
 * (Label links, Eingabe rechts, verbunden durch Bindungs-Brücken).
 * Mausrad rotiert die Helix vertikal mit Trägheit. Das fokussierte
 * Feld-Paar in der Mitte ist groß und editierbar.
 * Ausgefüllte Bindungen leuchten türkis, offene pulsieren weinrot.
 */
public class FHelixInput extends JPanel {

    // ================================================================
    //  Farben
    // ================================================================
    private Color strandColorA       = new Color(0x00, 0xB5, 0xAD);   // Türkis (linker Strang)
    private Color strandColorB       = new Color(0x8B, 0x00, 0x24);   // Weinrot (rechter Strang)
    private Color bondOpen           = new Color(0x8B, 0x00, 0x24, 120);
    private Color bondCompleted      = new Color(0x00, 0xCC, 0x66);
    private Color glassRim           = new Color(140, 200, 255, 100);
    private Color glassBody          = new Color(180, 220, 255, 22);
    private Color textColor          = new Color(0xEA, 0xFB, 0xFF);
    private Color textMuted          = new Color(0xEA, 0xFB, 0xFF, 110);
    private Color backgroundColor    = new Color(0x0E, 0x10, 0x18);
    private Color focusGlow          = new Color(0x00, 0xB5, 0xAD, 50);

    // ================================================================
    //  Helix-Geometrie
    // ================================================================
    private double helixRadius       = 180;    // X-Radius des Helix-Kreises
    private double verticalSpacing   = 85;     // Y-Abstand zwischen Feldern
    private double twistPerField     = Math.PI * 0.38;  // Drehung pro Feld
    private double autoRotateSpeed   = 0.003;  // langsame Eigendrehung
    private int    nodeRadius        = 18;     // Radius der Strang-Knoten
    private int    focusNodeRadius   = 26;     // Radius im Fokus
    private int    labelBoxWidth     = 130;    // Breite der Label-Box
    private int    labelBoxHeight    = 36;
    private int    valueBoxWidth     = 160;
    private int    valueBoxHeight    = 36;
    private int    focusLabelWidth   = 160;
    private int    focusValueWidth   = 210;
    private int    focusBoxHeight    = 44;

    // ================================================================
    //  Physik (vertikales Scrollen)
    // ================================================================
    private double scrollOffset;               // vertikaler Offset (px)
    private double scrollVelocity;
    private double scrollFriction    = 0.92;
    private double scrollSnapStrength= 0.06;
    private double wheelForce        = 35;
    private double helixAngleOffset;           // globale Helix-Drehung (rad)

    // ================================================================
    //  Interne Zustände
    // ================================================================
    private FHelixInputModel model;
    private int focusIndex;                    // Feld-Index im Fokus (Mitte)
    private boolean editing;
    private double editTransition;             // 0..1
    private double time;
    private final Timer animTimer;

    // Drag-Scroll
    private boolean dragging;
    private int dragStartY;
    private double dragStartOffset;

    // Eingebettete Komponente
    private JTextField activeTextField;
    private JComboBox<String> activeComboBox;

    // Partikel auf den Strängen
    private final List<StrandParticle> particles = new ArrayList<StrandParticle>();

    // Listener
    private final List<ActionListener> submitListeners = new ArrayList<ActionListener>();

    // ================================================================
    //  Innere Klassen
    // ================================================================

    /** Projiziertes Feld-Paar auf der Helix. */
    private static class HelixNode {
        int fieldIndex;
        double screenY;            // vertikale Position auf dem Screen
        double helixAngle;         // Winkel im Helix-Querschnitt
        double leftX, rightX;      // X-Positionen der beiden Stränge
        double leftZ, rightZ;      // Tiefe (für Painter's Algo bei Brücken)
        double scale;              // Skalierung (1.0 in der Mitte, kleiner am Rand)
        double alpha;
        double distFromCenter;     // normierte Distanz zum Mittelpunkt (0..1)
        boolean isFocused;
    }

    private static class StrandParticle {
        double phase;
        double speed;
        double orbitOffset;
        float size;
        float alpha;
        boolean strandA;  // true = linker Strang
    }

    // ================================================================
    //  Konstruktoren
    // ================================================================

    public FHelixInput() {
        setOpaque(false);
        setLayout(null);
        setPreferredSize(new Dimension(800, 560));

        // Partikel erzeugen
        java.util.Random rng = new java.util.Random(1337);
        for (int i = 0; i < 40; i++) {
            StrandParticle sp = new StrandParticle();
            sp.phase = rng.nextDouble() * Math.PI * 12;
            sp.speed = 0.015 + rng.nextDouble() * 0.025;
            sp.orbitOffset = (rng.nextDouble() - 0.5) * 8;
            sp.size = 1.5f + rng.nextFloat() * 2.5f;
            sp.alpha = 0.15f + rng.nextFloat() * 0.25f;
            sp.strandA = rng.nextBoolean();
            particles.add(sp);
        }

        animTimer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });

        // ---- Maus-Interaktion ----
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (editing) return;
                dragging = true;
                dragStartY = e.getY();
                dragStartOffset = scrollOffset;
                scrollVelocity = 0;
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (!dragging || editing) return;
                double dy = e.getY() - dragStartY;
                scrollOffset = dragStartOffset + dy;
                scrollVelocity = dy * 0.15;
                dragStartY = e.getY();
                dragStartOffset = scrollOffset;
            }
            @Override public void mouseReleased(MouseEvent e) {
                dragging = false;
            }
            @Override public void mouseClicked(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                if (editing) return;
                scrollVelocity -= e.getWheelRotation() * wheelForce;
            }
        });

        // ESC
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeEdit");
        getActionMap().put("closeEdit", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (editing) closeEditor(true);
            }
        });
    }

    public FHelixInput(FHelixInputModel model) {
        this();
        setModel(model);
    }

    // ================================================================
    //  Model-Binding
    // ================================================================

    public void setModel(FHelixInputModel model) {
        this.model = model;
        scrollOffset = 0;
        scrollVelocity = 0;
        focusIndex = 0;
        model.addPropertyChangeListener(new PropertyChangeListener() {
            @Override public void propertyChange(PropertyChangeEvent evt) { repaint(); }
        });
        ensureRunning();
    }

    public FHelixInputModel getModel() { return model; }

    private boolean isCompleted(int fieldIndex) {
        if (model == null || fieldIndex >= model.getFieldCount()) return false;
        String v = model.getValue(model.getFields().get(fieldIndex).getKey());
        return v != null && !v.trim().isEmpty();
    }

    // ================================================================
    //  Listener
    // ================================================================

    public void addSubmitListener(ActionListener l) { submitListeners.add(l); }
    public void removeSubmitListener(ActionListener l) { submitListeners.remove(l); }

    private void fireSubmit() {
        ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "submit");
        for (ActionListener l : submitListeners) l.actionPerformed(e);
    }

    // ================================================================
    //  Helix-Projektion
    // ================================================================

    private List<HelixNode> projectHelix() {
        List<HelixNode> nodes = new ArrayList<HelixNode>();
        if (model == null) return nodes;
        int n = model.getFieldCount();
        int h = getHeight();
        double centerY = h / 2.0;
        double centerX = getWidth() / 2.0;
        double viewRange = h * 0.55;  // sichtbarer Bereich oben/unten

        for (int i = 0; i < n; i++) {
            HelixNode hn = new HelixNode();
            hn.fieldIndex = i;

            // Vertikale Position
            hn.screenY = centerY + (i * verticalSpacing) + scrollOffset;
            double distFromCenter = Math.abs(hn.screenY - centerY);
            hn.distFromCenter = Math.min(1.0, distFromCenter / viewRange);

            // Unsichtbar wenn zu weit weg
            if (distFromCenter > viewRange * 1.3) continue;

            // Helix-Winkel
            hn.helixAngle = i * twistPerField + helixAngleOffset;

            // Strang-Positionen (Sinus-Kosinus-Projektion)
            double cosA = Math.cos(hn.helixAngle);
            double sinA = Math.sin(hn.helixAngle);

            hn.leftX  = centerX + cosA * helixRadius;
            hn.rightX = centerX - cosA * helixRadius;
            hn.leftZ  = sinA;   // -1..+1, positiv = vorn
            hn.rightZ = -sinA;

            // Skalierung basierend auf Distanz vom Zentrum
            double t = 1.0 - hn.distFromCenter;
            hn.scale = 0.4 + 0.6 * t * t;
            hn.alpha = Math.max(0.1, t * t);

            hn.isFocused = (i == focusIndex && hn.distFromCenter < 0.25);

            nodes.add(hn);
        }
        return nodes;
    }

    private int findCenterField() {
        if (model == null || model.getFieldCount() == 0) return 0;
        int n = model.getFieldCount();
        double centerY = getHeight() / 2.0;
        int best = 0;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            double sy = centerY + (i * verticalSpacing) + scrollOffset;
            double dist = Math.abs(sy - centerY);
            if (dist < bestDist) { bestDist = dist; best = i; }
        }
        return best;
    }

    // ================================================================
    //  Physik
    // ================================================================

    private void ensureRunning() {
        if (!animTimer.isRunning()) animTimer.start();
    }

    private void tick() {
        int w = getWidth();
        int h = getHeight();
        if (w < 10 || h < 10) return;
        time += 0.016;

        // Auto-Rotation der Helix
        helixAngleOffset += autoRotateSpeed;

        // Scroll-Physik
        if (!dragging && !editing) {
            scrollVelocity *= scrollFriction;
            scrollOffset += scrollVelocity;

            // Snap zum nächsten Feld
            if (Math.abs(scrollVelocity) < 2.0) {
                focusIndex = findCenterField();
                double targetOffset = -(focusIndex * verticalSpacing);
                double snapDelta = targetOffset - scrollOffset;
                scrollVelocity += snapDelta * scrollSnapStrength;

                if (Math.abs(snapDelta) < 0.5 && Math.abs(scrollVelocity) < 0.5) {
                    scrollOffset = targetOffset;
                    scrollVelocity = 0;
                }
            }
        }
        focusIndex = findCenterField();

        // Scroll-Grenzen (elastisch)
        if (model != null) {
            double minOffset = -((model.getFieldCount() - 1) * verticalSpacing);
            if (scrollOffset > verticalSpacing) {
                scrollOffset += (verticalSpacing - scrollOffset) * 0.1;
                scrollVelocity *= 0.8;
            }
            if (scrollOffset < minOffset - verticalSpacing) {
                scrollOffset += (minOffset - verticalSpacing - scrollOffset) * 0.1;
                scrollVelocity *= 0.8;
            }
        }

        // Edit-Transition
        double editTarget = editing ? 1.0 : 0.0;
        editTransition += (editTarget - editTransition) * 0.14;

        // Partikel
        for (StrandParticle sp : particles) {
            sp.phase += sp.speed;
        }

        // Editor positionieren
        if (editing && model != null && focusIndex < model.getFieldCount()) {
            double centerX = w / 2.0;
            double centerY = h / 2.0;
            double cosA = Math.cos(focusIndex * twistPerField + helixAngleOffset);
            double rightX = centerX - cosA * helixRadius;
            int ex = (int) (rightX - focusValueWidth / 2.0);
            int ey = (int) (centerY - focusBoxHeight / 2.0);
            if (activeTextField != null) activeTextField.setBounds(ex, ey, focusValueWidth, focusBoxHeight);
            if (activeComboBox != null) activeComboBox.setBounds(ex, ey, focusValueWidth, focusBoxHeight);
        }

        repaint();
    }

    // ================================================================
    //  Click / Editor
    // ================================================================

    private void handleClick(int mx, int my) {
        if (model == null) return;

        if (editing) {
            // Klick außerhalb der Focus-Zone → schließen
            double centerY = getHeight() / 2.0;
            if (Math.abs(my - centerY) > focusBoxHeight * 1.5) {
                closeEditor(true);
            }
            return;
        }

        // Klick auf Focus-Feld → Editor öffnen
        List<HelixNode> nodes = projectHelix();
        for (HelixNode hn : nodes) {
            if (hn.isFocused) {
                openEditor(hn.fieldIndex);
                return;
            }
        }

        // Klick auf anderes Feld → dorthin scrollen
        double centerY = getHeight() / 2.0;
        for (HelixNode hn : nodes) {
            if (hn.distFromCenter < 0.6) {
                double leftR = nodeRadius * hn.scale;
                double rightR = nodeRadius * hn.scale;
                if (dist(mx, my, hn.leftX, hn.screenY) < leftR + 15 ||
                    dist(mx, my, hn.rightX, hn.screenY) < rightR + 15) {
                    scrollTo(hn.fieldIndex);
                    return;
                }
            }
        }
    }

    private double dist(double x1, double y1, double x2, double y2) {
        return Math.sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2));
    }

    public void scrollTo(int fieldIndex) {
        if (editing) closeEditor(true);
        double target = -(fieldIndex * verticalSpacing);
        double diff = target - scrollOffset;
        scrollVelocity = diff * 0.2;
    }

    public void next() {
        if (model != null && focusIndex < model.getFieldCount() - 1) scrollTo(focusIndex + 1);
    }

    public void previous() {
        if (focusIndex > 0) scrollTo(focusIndex - 1);
    }

    private void openEditor(int fieldIndex) {
        if (editing) closeEditor(false);
        editing = true;
        focusIndex = fieldIndex;
        FHelixFormField field = model.getFields().get(fieldIndex);
        String val = model.getValue(field.getKey());

        switch (field.getType()) {
            case COMBO:
                activeComboBox = new JComboBox<String>(field.getOptions());
                styleCombo(activeComboBox);
                if (val != null && !val.isEmpty()) activeComboBox.setSelectedItem(val);
                activeComboBox.addActionListener(new ActionListener() {
                    @Override public void actionPerformed(ActionEvent e) {
                        Object sel = activeComboBox.getSelectedItem();
                        if (sel != null) model.setValue(field.getKey(), sel.toString());
                    }
                });
                add(activeComboBox);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override public void run() { activeComboBox.requestFocusInWindow(); }
                });
                break;

            default:
                activeTextField = new JTextField(val != null ? val : "");
                styleField(activeTextField);
                activeTextField.addActionListener(new ActionListener() {
                    @Override public void actionPerformed(ActionEvent e) { commitAndAdvance(); }
                });
                add(activeTextField);
                SwingUtilities.invokeLater(new Runnable() {
                    @Override public void run() { activeTextField.requestFocusInWindow(); }
                });
                break;
        }
        revalidate();
    }

    private void closeEditor(boolean commit) {
        if (!editing) return;
        if (commit && model != null && focusIndex < model.getFieldCount()) {
            FHelixFormField field = model.getFields().get(focusIndex);
            if (activeTextField != null) {
                String txt = activeTextField.getText().trim();
                if (field.getType() == FHelixFieldType.NUMBER)
                    txt = txt.replaceAll("[^0-9.,\\-]", "");
                model.setValue(field.getKey(), txt);
            }
            if (activeComboBox != null) {
                Object sel = activeComboBox.getSelectedItem();
                if (sel != null) model.setValue(field.getKey(), sel.toString());
            }
        }
        if (activeTextField != null) { remove(activeTextField); activeTextField = null; }
        if (activeComboBox != null) { remove(activeComboBox); activeComboBox = null; }
        editing = false;
        revalidate();

        if (model != null && model.isComplete()) {
            Timer st = new Timer(700, new ActionListener() {
                @Override public void actionPerformed(ActionEvent e) {
                    ((Timer) e.getSource()).stop();
                    fireSubmit();
                }
            });
            st.setRepeats(false);
            st.start();
        }
    }

    private void commitAndAdvance() {
        if (model == null) return;
        closeEditor(true);
        int n = model.getFieldCount();
        for (int i = 1; i <= n; i++) {
            int idx = (focusIndex + i) % n;
            String v = model.getValue(model.getFields().get(idx).getKey());
            if (v == null || v.trim().isEmpty()) {
                scrollTo(idx);
                Timer ot = new Timer(450, new ActionListener() {
                    @Override public void actionPerformed(ActionEvent e) {
                        ((Timer) e.getSource()).stop();
                        openEditor(idx);
                    }
                });
                ot.setRepeats(false);
                ot.start();
                return;
            }
        }
    }

    private void styleField(JTextField tf) {
        tf.setOpaque(true);
        tf.setBackground(new Color(0x10, 0x14, 0x22));
        tf.setForeground(textColor);
        tf.setCaretColor(strandColorA);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(strandColorA.getRed(),
                        strandColorA.getGreen(), strandColorA.getBlue(), 120), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
    }

    private void styleCombo(JComboBox<String> cb) {
        cb.setBackground(new Color(0x10, 0x14, 0x22));
        cb.setForeground(textColor);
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

        int w = getWidth();
        int h = getHeight();

        // Hintergrund
        g2.setColor(backgroundColor);
        g2.fillRect(0, 0, w, h);

        // Vertikales Zentrum-Highlight
        drawCenterHighlight(g2, w, h);

        if (model == null || model.getFieldCount() == 0) { g2.dispose(); return; }

        List<HelixNode> nodes = projectHelix();

        // ---- Strang-Kurven zeichnen ----
        drawStrandCurves(g2, nodes, w, h);

        // ---- Bindungs-Brücken (hintere zuerst) ----
        for (HelixNode hn : nodes) {
            drawBond(g2, hn);
        }

        // ---- Strang-Partikel ----
        drawStrandParticles(g2, w, h);

        // ---- Knoten + Labels + Werte ----
        for (HelixNode hn : nodes) {
            drawNode(g2, hn);
        }

        // ---- Fortschritt ----
        drawProgress(g2, w, h);

        // ---- Scroll-Hinweis ----
        drawScrollHint(g2, w, h);

        g2.dispose();
    }

    private void drawCenterHighlight(Graphics2D g2, int w, int h) {
        double cy = h / 2.0;
        float focusH = focusBoxHeight * 2.5f;
        GradientPaint gp = new GradientPaint(0, (float) (cy - focusH / 2), new Color(0, 0, 0, 0),
                0, (float) cy, focusGlow);
        g2.setPaint(gp);
        g2.fillRect(0, (int) (cy - focusH / 2), w, (int) (focusH / 2));
        GradientPaint gp2 = new GradientPaint(0, (float) cy, focusGlow,
                0, (float) (cy + focusH / 2), new Color(0, 0, 0, 0));
        g2.setPaint(gp2);
        g2.fillRect(0, (int) cy, w, (int) (focusH / 2));
    }

    private void drawStrandCurves(Graphics2D g2, List<HelixNode> nodes, int w, int h) {
        if (nodes.size() < 2) return;

        // Linker Strang
        g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < nodes.size() - 1; i++) {
            HelixNode a = nodes.get(i);
            HelixNode b = nodes.get(i + 1);
            float alph = (float) (Math.min(a.alpha, b.alpha) * 0.5);
            g2.setColor(withAlpha(strandColorA, alph));
            g2.draw(new Line2D.Double(a.leftX, a.screenY, b.leftX, b.screenY));
        }

        // Rechter Strang
        for (int i = 0; i < nodes.size() - 1; i++) {
            HelixNode a = nodes.get(i);
            HelixNode b = nodes.get(i + 1);
            float alph = (float) (Math.min(a.alpha, b.alpha) * 0.5);
            g2.setColor(withAlpha(strandColorB, alph));
            g2.draw(new Line2D.Double(a.rightX, a.screenY, b.rightX, b.screenY));
        }
    }

    private void drawBond(Graphics2D g2, HelixNode hn) {
        boolean completed = isCompleted(hn.fieldIndex);
        float a = (float) hn.alpha;

        // Brücken-Farbe
        Color bondColor;
        if (completed) {
            bondColor = bondCompleted;
        } else {
            float pulse = (float) (0.4 + 0.4 * Math.sin(time * 3 + hn.fieldIndex * 1.5));
            bondColor = withAlpha(bondOpen, pulse * a);
        }

        // Brücke zeichnen (gestrichelt für offene, durchgezogen für completed)
        if (completed) {
            g2.setStroke(new BasicStroke(2.5f * (float) hn.scale, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.setColor(withAlpha(bondColor, a * 0.8f));
        } else {
            float dash = 4 * (float) hn.scale;
            g2.setStroke(new BasicStroke(1.8f * (float) hn.scale, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND, 1, new float[]{dash, dash}, 0));
            g2.setColor(withAlpha(bondColor, a * 0.6f));
        }
        g2.draw(new Line2D.Double(hn.leftX, hn.screenY, hn.rightX, hn.screenY));

        // Glow für completed
        if (completed && hn.alpha > 0.3) {
            float glowA = (float) (0.1 + 0.08 * Math.sin(time * 2 + hn.fieldIndex));
            g2.setColor(withAlpha(bondCompleted, glowA * a));
            g2.setStroke(new BasicStroke(8f * (float) hn.scale, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(hn.leftX, hn.screenY, hn.rightX, hn.screenY));
        }
    }

    private void drawNode(Graphics2D g2, HelixNode hn) {
        if (hn.alpha < 0.05) return;
        boolean completed = isCompleted(hn.fieldIndex);
        FHelixFormField field = model.getFields().get(hn.fieldIndex);
        float a = (float) hn.alpha;
        float s = (float) hn.scale;
        boolean focused = hn.isFocused;

        // ---- Linker Strang (Label) ----
        {
            double nr = (focused ? focusNodeRadius : nodeRadius) * s;
            Ellipse2D nodeShape = new Ellipse2D.Double(hn.leftX - nr, hn.screenY - nr, nr * 2, nr * 2);

            // Tiefenbasierter Z-Fading: wenn linker Strang hinten ist → blasser
            float zFade = hn.leftZ > 0 ? 1.0f : 0.6f;

            // Schatten
            g2.setColor(new Color(0, 0, 0, (int) (40 * a * zFade)));
            g2.fill(new Ellipse2D.Double(hn.leftX - nr + 2, hn.screenY - nr + 3, nr * 2, nr * 2));

            // Knoten-Füllung
            Composite orig = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * zFade));
            g2.setColor(new Color(0x14, 0x18, 0x24));
            g2.fill(nodeShape);
            g2.setColor(glassBody);
            g2.fill(nodeShape);

            // Liquid-Gradient
            GradientPaint liq = new GradientPaint(0, (float) (hn.screenY - nr), strandColorA,
                    0, (float) (hn.screenY + nr), withAlpha(strandColorA, 0.3f));
            g2.setPaint(liq);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f * a * zFade));
            g2.fill(nodeShape);
            g2.setComposite(orig);

            // Rand
            g2.setColor(withAlpha(strandColorA, a * 0.6f * zFade));
            g2.setStroke(new BasicStroke(1.5f * s));
            g2.draw(nodeShape);

            // Label-Text neben dem Knoten
            if (s > 0.4) {
                int lbW = (int) ((focused ? focusLabelWidth : labelBoxWidth) * s);
                int lbH = (int) ((focused ? focusBoxHeight : labelBoxHeight) * s);
                boolean labelLeft = hn.leftX < getWidth() / 2.0;
                float lbX = labelLeft ? (float) (hn.leftX - nr - lbW - 6) : (float) (hn.leftX + nr + 6);
                float lbY = (float) (hn.screenY - lbH / 2.0);

                // Label-Box
                RoundRectangle2D labelBox = new RoundRectangle2D.Float(
                        lbX, lbY, lbW, lbH, 8 * s, 8 * s);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * 0.7f * zFade));
                g2.setColor(new Color(0x14, 0x18, 0x24));
                g2.fill(labelBox);
                g2.setColor(withAlpha(strandColorA, 0.12f));
                g2.fill(labelBox);
                g2.setComposite(orig);

                // Text
                Font f = new Font("Segoe UI", Font.BOLD, (int) Math.max(9, (focused ? 14 : 12) * s));
                g2.setFont(f);
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(withAlpha(textColor, a * zFade));
                String lbl = field.getLabel();
                if (fm.stringWidth(lbl) > lbW - 10) {
                    while (lbl.length() > 2 && fm.stringWidth(lbl + "…") > lbW - 10)
                        lbl = lbl.substring(0, lbl.length() - 1);
                    lbl += "…";
                }
                g2.drawString(lbl, lbX + 6, lbY + lbH / 2f + fm.getAscent() / 2f - 1);
            }
        }

        // ---- Rechter Strang (Wert) ----
        {
            double nr = (focused ? focusNodeRadius : nodeRadius) * s;
            Ellipse2D nodeShape = new Ellipse2D.Double(hn.rightX - nr, hn.screenY - nr, nr * 2, nr * 2);
            float zFade = hn.rightZ > 0 ? 1.0f : 0.6f;

            // Schatten
            g2.setColor(new Color(0, 0, 0, (int) (40 * a * zFade)));
            g2.fill(new Ellipse2D.Double(hn.rightX - nr + 2, hn.screenY - nr + 3, nr * 2, nr * 2));

            // Knoten
            Composite orig = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * zFade));
            Color nodeColor = completed ? completedAccent : strandColorB;
            g2.setColor(new Color(0x14, 0x18, 0x24));
            g2.fill(nodeShape);
            g2.setColor(glassBody);
            g2.fill(nodeShape);
            GradientPaint liq = new GradientPaint(0, (float) (hn.screenY - nr), nodeColor,
                    0, (float) (hn.screenY + nr), withAlpha(nodeColor, 0.3f));
            g2.setPaint(liq);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f * a * zFade));
            g2.fill(nodeShape);
            g2.setComposite(orig);

            // Completed-Glow
            if (completed) {
                float ga = (float) (0.2 + 0.12 * Math.sin(time * 2.5 + hn.fieldIndex));
                g2.setColor(withAlpha(bondCompleted, ga * a * zFade));
                g2.setStroke(new BasicStroke(5f * s));
                g2.draw(nodeShape);
            }

            Color rimC = completed ? withAlpha(bondCompleted, a * 0.6f * zFade) :
                    withAlpha(strandColorB, a * 0.5f * zFade);
            g2.setColor(rimC);
            g2.setStroke(new BasicStroke(1.5f * s));
            g2.draw(nodeShape);

            // Wert-Text neben dem Knoten (oder Hinweis)
            if (s > 0.4 && !(focused && editing)) {
                int vbW = (int) ((focused ? focusValueWidth : valueBoxWidth) * s);
                int vbH = (int) ((focused ? focusBoxHeight : valueBoxHeight) * s);
                boolean valRight = hn.rightX > getWidth() / 2.0;
                float vbX = valRight ? (float) (hn.rightX + nr + 6) : (float) (hn.rightX - nr - vbW - 6);
                float vbY = (float) (hn.screenY - vbH / 2.0);

                RoundRectangle2D valBox = new RoundRectangle2D.Float(
                        vbX, vbY, vbW, vbH, 8 * s, 8 * s);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * 0.7f * zFade));
                Color boxBg = completed ? new Color(0x0A, 0x1A, 0x12) : new Color(0x14, 0x18, 0x24);
                g2.setColor(boxBg);
                g2.fill(valBox);
                g2.setComposite(orig);

                String val = model.getValue(field.getKey());
                Font f;
                Color tc;
                if (val != null && !val.trim().isEmpty()) {
                    f = new Font("Segoe UI", Font.PLAIN, (int) Math.max(9, (focused ? 14 : 12) * s));
                    tc = withAlpha(bondCompleted, a * zFade);
                } else {
                    f = new Font("Segoe UI", Font.ITALIC, (int) Math.max(8, (focused ? 13 : 11) * s));
                    float pulse = (float) (0.3 + 0.2 * Math.sin(time * 2.5 + hn.fieldIndex));
                    tc = withAlpha(textMuted, pulse * a * zFade);
                    val = focused ? "▸ Klick" : field.getType().getLabel();
                }
                g2.setFont(f);
                FontMetrics fm = g2.getFontMetrics();
                String display = val;
                if (fm.stringWidth(display) > vbW - 10) {
                    while (display.length() > 2 && fm.stringWidth(display + "…") > vbW - 10)
                        display = display.substring(0, display.length() - 1);
                    display += "…";
                }
                g2.setColor(tc);
                g2.drawString(display, vbX + 6, vbY + vbH / 2f + fm.getAscent() / 2f - 1);
            }
        }
    }

    private void drawStrandParticles(Graphics2D g2, int w, int h) {
        if (model == null) return;
        double centerX = w / 2.0;
        double centerY = h / 2.0;
        int n = model.getFieldCount();

        for (StrandParticle sp : particles) {
            // Partikel bewegen sich entlang der Helix
            double t = (sp.phase % (n * twistPerField)) / twistPerField;
            double fieldFrac = t - Math.floor(t);
            int idx = ((int) t) % n;

            double angle = t * twistPerField + helixAngleOffset;
            double cosA = Math.cos(angle);
            double px, pz;
            if (sp.strandA) {
                px = centerX + cosA * (helixRadius + sp.orbitOffset);
                pz = Math.sin(angle);
            } else {
                px = centerX - cosA * (helixRadius + sp.orbitOffset);
                pz = -Math.sin(angle);
            }
            double py = centerY + (t * verticalSpacing) + scrollOffset;

            if (py < -20 || py > h + 20) continue;

            double distY = Math.abs(py - centerY);
            double fade = Math.max(0, 1.0 - distY / (h * 0.45));
            float pa = sp.alpha * (float) fade * (pz > 0 ? 1f : 0.4f);

            Color pc = sp.strandA ? strandColorA : strandColorB;
            g2.setColor(withAlpha(pc, pa));
            g2.fill(new Ellipse2D.Double(px - sp.size, py - sp.size, sp.size * 2, sp.size * 2));
        }
    }

    private void drawProgress(Graphics2D g2, int w, int h) {
        if (model == null) return;
        int done = model.getCompletedCount();
        int total = model.getFieldCount();

        // Vertikaler Fortschrittsbalken am rechten Rand
        int barW = 4;
        int barH = (int) (h * 0.6);
        int barX = w - 18;
        int barY = (h - barH) / 2;

        g2.setColor(new Color(255, 255, 255, 15));
        g2.fill(new RoundRectangle2D.Double(barX, barY, barW, barH, barW, barW));

        double frac = total > 0 ? (double) done / total : 0;
        Color bc = blend(strandColorA, bondCompleted, (float) frac);
        g2.setColor(bc);
        int fillH = (int) (barH * frac);
        g2.fill(new RoundRectangle2D.Double(barX, barY + barH - fillH, barW, fillH, barW, barW));

        // Text
        Font f = new Font("Segoe UI", Font.PLAIN, 11);
        g2.setFont(f);
        g2.setColor(textMuted);
        String txt = done + "/" + total;
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(txt, barX - fm.stringWidth(txt) / 2 + barW / 2, barY + barH + 16);
    }

    private void drawScrollHint(Graphics2D g2, int w, int h) {
        float alpha = (float) (0.15 + 0.1 * Math.sin(time * 1.5));
        g2.setColor(withAlpha(textMuted, alpha));
        Font f = new Font("Segoe UI", Font.ITALIC, 11);
        g2.setFont(f);
        g2.drawString("↕ Scrollen / Drag", 14, h - 14);
    }

    // ================================================================
    //  Hilfsmethoden
    // ================================================================

    private static Color withAlpha(Color c, float a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(),
                Math.max(0, Math.min(255, (int) (a * 255))));
    }

    private static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t),
                (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    private Color completedAccent = new Color(0x00, 0x55, 0x2B);

    // ================================================================
    //  Bean-Properties
    // ================================================================

    public Color getStrandColorA()                     { return strandColorA; }
    public void setStrandColorA(Color c)               { strandColorA = c; repaint(); }

    public Color getStrandColorB()                     { return strandColorB; }
    public void setStrandColorB(Color c)               { strandColorB = c; repaint(); }

    public Color getBondCompleted()                     { return bondCompleted; }
    public void setBondCompleted(Color c)               { bondCompleted = c; repaint(); }

    public Color getBackgroundColor()                  { return backgroundColor; }
    public void setBackgroundColor(Color c)            { backgroundColor = c; repaint(); }

    public double getHelixRadius()                     { return helixRadius; }
    public void setHelixRadius(double v)               { helixRadius = v; repaint(); }

    public double getVerticalSpacing()                 { return verticalSpacing; }
    public void setVerticalSpacing(double v)           { verticalSpacing = v; repaint(); }

    public double getTwistPerField()                   { return twistPerField; }
    public void setTwistPerField(double v)             { twistPerField = v; repaint(); }

    public double getAutoRotateSpeed()                 { return autoRotateSpeed; }
    public void setAutoRotateSpeed(double v)           { autoRotateSpeed = v; }

    public int getFocusIndex()                         { return focusIndex; }

    // ================================================================
    //  Public API
    // ================================================================

    public void reset() {
        closeEditor(false);
        if (model != null) {
            for (FHelixFormField f : model.getFields())
                model.setValue(f.getKey(), "");
        }
        scrollOffset = 0;
        scrollVelocity = 0;
        focusIndex = 0;
        ensureRunning();
        repaint();
    }

    @Override public void addNotify() {
        super.addNotify();
        ensureRunning();
    }
    @Override public void removeNotify() {
        super.removeNotify();
        animTimer.stop();
    }
}
