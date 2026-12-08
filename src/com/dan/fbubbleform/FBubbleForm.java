package com.dan.fbubbleform;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.swing.*;
import javax.swing.Timer;

/**
 * FBubbleForm — Physik-Blasen-Eingabeformular.
 * <p>
 * Jedes Eingabefeld schwebt als Glasblase mit N-Body-Abstoßung,
 * Wandkollision und Mausinteraktion. Klick expandiert eine Blase
 * zum Eingabefeld; ausgefüllte Blasen wechseln die Farbe.
 * Wenn alle Felder ausgefüllt sind, verschmelzen die Blasen
 * in einer Merge-Animation.
 */
public class FBubbleForm extends JPanel {

    // ---- Farben (F-Style) ----
    private Color primaryColor        = new Color(0x00, 0xB5, 0xAD);
    private Color accentColor         = new Color(0x8B, 0x00, 0x24);
    private Color completedColor      = new Color(0x00, 0xCC, 0x66);
    private Color completedAccent     = new Color(0x00, 0x55, 0x2B);
    private Color glassRim            = new Color(140, 200, 255, 150);
    private Color glassBody           = new Color(180, 220, 255, 40);
    private Color glassHighlight      = new Color(255, 255, 255, 130);
    private Color textColor           = new Color(0xEA, 0xFB, 0xFF);
    private Color textMuted           = new Color(0xEA, 0xFB, 0xFF, 140);
    private Color shadowColor         = new Color(0, 0, 0, 60);
    private Color mergeGlow           = new Color(0x00, 0xB5, 0xAD, 80);

    // ---- Physik-Parameter ----
    private double repulsionStrength  = 800.0;
    private double wallBounce         = 0.6;
    private double friction           = 0.92;
    private double mouseRepelRadius   = 140.0;
    private double mouseRepelForce    = 3.0;
    private double floatAmplitude     = 0.3;
    private double expandSpeed        = 0.12;
    private double colorTransSpeed    = 0.06;

    // ---- Geometrie ----
    private int bubbleRadius          = 50;
    private int expandedWidth         = 260;
    private int expandedHeight        = 100;

    // ---- Interne Zustände ----
    private FBubbleFormModel model;
    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private int expandedIndex         = -1;
    private double mouseX, mouseY;
    private boolean mouseInside;
    private final Random rng          = new Random();
    private final Timer physicsTimer;
    private double time;

    // ---- Merge-Animation ----
    private boolean merging;
    private double mergeProgress;
    private double mergeCenterX, mergeCenterY;
    private final List<MergeParticle> mergeParticles = new ArrayList<MergeParticle>();

    // ---- Eingebettetes Eingabefeld ----
    private JTextField activeTextField;
    private JComboBox<String> activeComboBox;

    // ---- Listener für Formular-Abschluss ----
    private final List<ActionListener> submitListeners = new ArrayList<ActionListener>();

    // ================================================================
    //  Innere Klassen
    // ================================================================

    private static class Bubble {
        double x, y;
        double vx, vy;
        double radius;
        double targetRadius;
        double expandProgress;      // 0..1
        double completedProgress;   // 0..1
        double floatPhase;
        double wobblePhase;
        boolean completed;
        int fieldIndex;
        // Glow-Partikel
        final List<GlowParticle> glowParticles = new ArrayList<GlowParticle>();
    }

    private static class GlowParticle {
        double angle, dist, speed, size;
        float alpha;
    }

    private static class MergeParticle {
        double x, y, vx, vy;
        double size;
        float alpha;
        Color color;
    }

    // ================================================================
    //  Konstruktoren
    // ================================================================

    public FBubbleForm() {
        setOpaque(false);
        setLayout(null);
        setPreferredSize(new Dimension(800, 550));

        physicsTimer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
                mouseInside = true;
            }
            @Override
            public void mouseDragged(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }
            @Override
            public void mouseEntered(MouseEvent e) {
                mouseInside = true;
            }
            @Override
            public void mouseExited(MouseEvent e) {
                mouseInside = false;
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public FBubbleForm(FBubbleFormModel model) {
        this();
        setModel(model);
    }

    // ================================================================
    //  Model-Binding
    // ================================================================

    public void setModel(FBubbleFormModel model) {
        this.model = model;
        rebuildBubbles();
        model.addPropertyChangeListener(new PropertyChangeListener() {
            @Override
            public void propertyChange(PropertyChangeEvent evt) {
                if (evt.getPropertyName().startsWith("value.")) {
                    syncCompletionState();
                }
            }
        });
        ensureRunning();
    }

    public FBubbleFormModel getModel() {
        return model;
    }

    private void rebuildBubbles() {
        bubbles.clear();
        if (model == null) return;
        List<FBubbleFormField> fields = model.getFields();
        int w = Math.max(getWidth(), 600);
        int h = Math.max(getHeight(), 400);
        double cx = w / 2.0;
        double cy = h / 2.0;
        double angleStep = fields.isEmpty() ? 0 : (2.0 * Math.PI / fields.size());

        for (int i = 0; i < fields.size(); i++) {
            Bubble b = new Bubble();
            b.fieldIndex = i;
            double angle = angleStep * i - Math.PI / 2.0;
            double spreadRadius = Math.min(w, h) * 0.25;
            b.x = cx + Math.cos(angle) * spreadRadius + rng.nextGaussian() * 20;
            b.y = cy + Math.sin(angle) * spreadRadius + rng.nextGaussian() * 20;
            b.vx = rng.nextGaussian() * 1.5;
            b.vy = rng.nextGaussian() * 1.5;
            b.radius = bubbleRadius;
            b.targetRadius = bubbleRadius;
            b.floatPhase = rng.nextDouble() * Math.PI * 2;
            b.wobblePhase = rng.nextDouble() * Math.PI * 2;

            // Glow-Partikel initialisieren
            for (int g = 0; g < 6; g++) {
                GlowParticle gp = new GlowParticle();
                gp.angle = rng.nextDouble() * Math.PI * 2;
                gp.dist = b.radius * (0.8 + rng.nextDouble() * 0.5);
                gp.speed = 0.005 + rng.nextDouble() * 0.015;
                gp.size = 3 + rng.nextDouble() * 5;
                gp.alpha = 0.2f + rng.nextFloat() * 0.4f;
                b.glowParticles.add(gp);
            }

            String val = model.getValue(fields.get(i).getKey());
            b.completed = val != null && !val.trim().isEmpty();
            b.completedProgress = b.completed ? 1.0 : 0.0;

            bubbles.add(b);
        }
    }

    private void syncCompletionState() {
        if (model == null) return;
        List<FBubbleFormField> fields = model.getFields();
        for (int i = 0; i < bubbles.size() && i < fields.size(); i++) {
            String val = model.getValue(fields.get(i).getKey());
            bubbles.get(i).completed = val != null && !val.trim().isEmpty();
        }
    }

    // ================================================================
    //  Action-Listener (Submit bei Merge)
    // ================================================================

    public void addSubmitListener(ActionListener l) {
        submitListeners.add(l);
    }

    public void removeSubmitListener(ActionListener l) {
        submitListeners.remove(l);
    }

    private void fireSubmit() {
        ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "submit");
        for (ActionListener l : submitListeners) {
            l.actionPerformed(e);
        }
    }

    // ================================================================
    //  Physik-Engine
    // ================================================================

    private void ensureRunning() {
        if (!physicsTimer.isRunning()) {
            physicsTimer.start();
        }
    }

    private void tick() {
        if (getWidth() < 10 || getHeight() < 10) return;
        time += 0.016;

        if (merging) {
            tickMerge();
        } else {
            tickPhysics();
        }
        repaint();
    }

    private void tickPhysics() {
        int w = getWidth();
        int h = getHeight();
        int n = bubbles.size();

        // 1) Inter-Bubble-Abstoßung
        for (int i = 0; i < n; i++) {
            Bubble a = bubbles.get(i);
            for (int j = i + 1; j < n; j++) {
                Bubble b = bubbles.get(j);
                double dx = b.x - a.x;
                double dy = b.y - a.y;
                double dist = Math.sqrt(dx * dx + dy * dy);
                double minDist = a.radius + b.radius + 12;
                if (dist < minDist && dist > 0.01) {
                    double force = repulsionStrength / (dist * dist);
                    double nx = dx / dist;
                    double ny = dy / dist;
                    a.vx -= nx * force;
                    a.vy -= ny * force;
                    b.vx += nx * force;
                    b.vy += ny * force;

                    // Sanfter Overlap-Fix
                    if (dist < minDist * 0.9) {
                        double overlap = (minDist - dist) * 0.15;
                        a.x -= nx * overlap;
                        a.y -= ny * overlap;
                        b.x += nx * overlap;
                        b.y += ny * overlap;
                    }
                }
            }
        }

        // 2) Maus-Abstoßung (nur für nicht-expandierte Blasen)
        if (mouseInside) {
            for (int i = 0; i < n; i++) {
                if (i == expandedIndex) continue;
                Bubble b = bubbles.get(i);
                double dx = b.x - mouseX;
                double dy = b.y - mouseY;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist < mouseRepelRadius && dist > 0.01) {
                    double force = mouseRepelForce * (1.0 - dist / mouseRepelRadius);
                    b.vx += (dx / dist) * force;
                    b.vy += (dy / dist) * force;
                }
            }
        }

        // 3) Floating / Wobble
        for (int i = 0; i < n; i++) {
            if (i == expandedIndex) continue;
            Bubble b = bubbles.get(i);
            b.floatPhase += 0.008 + (i * 0.003);
            b.wobblePhase += 0.012 + (i * 0.002);
            b.vy += Math.sin(b.floatPhase) * floatAmplitude;
            b.vx += Math.cos(b.wobblePhase) * floatAmplitude * 0.6;
        }

        // 4) Expandierte Blase: sanfte Feder zur Mitte
        if (expandedIndex >= 0 && expandedIndex < n) {
            Bubble eb = bubbles.get(expandedIndex);
            double cx = w / 2.0;
            double cy = h / 2.0;
            eb.vx += (cx - eb.x) * 0.02;
            eb.vy += (cy - eb.y) * 0.02;
            eb.vx *= 0.85;
            eb.vy *= 0.85;
        }

        // 5) Velocity-Update + Wandkollision
        for (Bubble b : bubbles) {
            b.vx *= friction;
            b.vy *= friction;
            b.x += b.vx;
            b.y += b.vy;

            double r = b.radius;
            double margin = 10;
            if (b.x - r < margin) {
                b.x = margin + r;
                b.vx = Math.abs(b.vx) * wallBounce;
            }
            if (b.x + r > w - margin) {
                b.x = w - margin - r;
                b.vx = -Math.abs(b.vx) * wallBounce;
            }
            if (b.y - r < margin) {
                b.y = margin + r;
                b.vy = Math.abs(b.vy) * wallBounce;
            }
            if (b.y + r > h - margin) {
                b.y = h - margin - r;
                b.vy = -Math.abs(b.vy) * wallBounce;
            }
        }

        // 6) Expansions-Animation
        for (int i = 0; i < n; i++) {
            Bubble b = bubbles.get(i);
            double targetExp = (i == expandedIndex) ? 1.0 : 0.0;
            b.expandProgress += (targetExp - b.expandProgress) * expandSpeed;
            if (Math.abs(targetExp - b.expandProgress) < 0.005) {
                b.expandProgress = targetExp;
            }
            // Radius interpolieren
            double expRadius = Math.max(expandedWidth, expandedHeight) / 2.0 + 15;
            b.radius = bubbleRadius + (expRadius - bubbleRadius) * b.expandProgress;
        }

        // 7) Completed-Farb-Transition
        for (Bubble b : bubbles) {
            double target = b.completed ? 1.0 : 0.0;
            b.completedProgress += (target - b.completedProgress) * colorTransSpeed;
            if (Math.abs(target - b.completedProgress) < 0.005) {
                b.completedProgress = target;
            }
        }

        // 8) Glow-Partikel animieren
        for (Bubble b : bubbles) {
            for (GlowParticle gp : b.glowParticles) {
                gp.angle += gp.speed;
            }
        }

        // 9) Positioniere eingebettete Swing-Komponente
        if (expandedIndex >= 0 && expandedIndex < n) {
            Bubble eb = bubbles.get(expandedIndex);
            int ix = (int) (eb.x - expandedWidth / 2.0);
            int iy = (int) (eb.y + 4);
            if (activeTextField != null && activeTextField.isVisible()) {
                activeTextField.setBounds(ix, iy, expandedWidth, 32);
            }
            if (activeComboBox != null && activeComboBox.isVisible()) {
                activeComboBox.setBounds(ix, iy, expandedWidth, 32);
            }
        }

        // 10) Merge prüfen
        if (model != null && model.isComplete() && expandedIndex < 0) {
            startMerge();
        }
    }

    // ================================================================
    //  Merge-Animation
    // ================================================================

    private void startMerge() {
        merging = true;
        mergeProgress = 0;
        int w = getWidth();
        int h = getHeight();
        mergeCenterX = w / 2.0;
        mergeCenterY = h / 2.0;

        // Partikel erzeugen
        mergeParticles.clear();
        for (int i = 0; i < 60; i++) {
            MergeParticle mp = new MergeParticle();
            double angle = rng.nextDouble() * Math.PI * 2;
            double speed = 2 + rng.nextDouble() * 6;
            mp.x = mergeCenterX;
            mp.y = mergeCenterY;
            mp.vx = Math.cos(angle) * speed;
            mp.vy = Math.sin(angle) * speed;
            mp.size = 3 + rng.nextDouble() * 8;
            mp.alpha = 0.8f + rng.nextFloat() * 0.2f;
            mp.color = rng.nextBoolean() ? primaryColor : completedColor;
            mergeParticles.add(mp);
        }
    }

    private void tickMerge() {
        mergeProgress += 0.012;

        // Blasen fliegen zur Mitte
        for (Bubble b : bubbles) {
            double dx = mergeCenterX - b.x;
            double dy = mergeCenterY - b.y;
            b.vx += dx * 0.04;
            b.vy += dy * 0.04;
            b.vx *= 0.88;
            b.vy *= 0.88;
            b.x += b.vx;
            b.y += b.vy;

            // Schrumpfen ab Phase 0.5
            if (mergeProgress > 0.5) {
                double shrink = Math.max(0, 1.0 - (mergeProgress - 0.5) * 3.0);
                b.radius = bubbleRadius * shrink;
            }
        }

        // Partikel
        if (mergeProgress > 0.6) {
            for (MergeParticle mp : mergeParticles) {
                mp.x += mp.vx;
                mp.y += mp.vy;
                mp.alpha = Math.max(0, mp.alpha - 0.015f);
                mp.vy += 0.05; // leichte Schwerkraft
            }
        }

        // Abschluss
        if (mergeProgress >= 1.5) {
            merging = false;
            physicsTimer.stop();
            fireSubmit();
        }
    }

    // ================================================================
    //  Click-Handling
    // ================================================================

    private void handleClick(int mx, int my) {
        if (merging || model == null) return;

        // Klick außerhalb einer expandierten Blase?
        if (expandedIndex >= 0) {
            Bubble eb = bubbles.get(expandedIndex);
            double dist = Math.sqrt((mx - eb.x) * (mx - eb.x) + (my - eb.y) * (my - eb.y));
            if (dist > eb.radius + 20) {
                closeExpanded();
                return;
            }
        }

        // Blase getroffen?
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            double dist = Math.sqrt((mx - b.x) * (mx - b.x) + (my - b.y) * (my - b.y));
            if (dist <= b.radius + 5) {
                if (i == expandedIndex) return; // schon offen
                closeExpanded();
                expandBubble(i);
                return;
            }
        }

        // Klick ins Leere
        if (expandedIndex >= 0) {
            closeExpanded();
        }
    }

    private void expandBubble(int index) {
        expandedIndex = index;
        if (model == null) return;
        FBubbleFormField field = model.getFields().get(index);
        String currentVal = model.getValue(field.getKey());

        switch (field.getType()) {
            case COMBO:
                activeComboBox = new JComboBox<String>(field.getOptions());
                styleComboBox(activeComboBox);
                if (currentVal != null && !currentVal.isEmpty()) {
                    activeComboBox.setSelectedItem(currentVal);
                }
                activeComboBox.addActionListener(new ActionListener() {
                    @Override
                    public void actionPerformed(ActionEvent e) {
                        Object sel = activeComboBox.getSelectedItem();
                        if (sel != null) {
                            model.setValue(field.getKey(), sel.toString());
                        }
                    }
                });
                add(activeComboBox);
                activeComboBox.requestFocusInWindow();
                break;

            default: // TEXT, NUMBER, DATE
                activeTextField = new JTextField(currentVal != null ? currentVal : "");
                styleTextField(activeTextField);
                if (field.getType() == FBubbleFieldType.DATE) {
                    activeTextField.setToolTipText("Format: TT.MM.JJJJ");
                }
                activeTextField.addActionListener(new ActionListener() {
                    @Override
                    public void actionPerformed(ActionEvent e) {
                        commitTextField(field);
                    }
                });
                activeTextField.addFocusListener(new FocusAdapter() {
                    @Override
                    public void focusLost(FocusEvent e) {
                        // Commit auch bei Focus-Loss
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                if (expandedIndex == index) {
                                    commitTextField(field);
                                    closeExpanded();
                                }
                            }
                        });
                    }
                });
                add(activeTextField);
                activeTextField.requestFocusInWindow();
                break;
        }
        revalidate();
    }

    private void commitTextField(FBubbleFormField field) {
        if (activeTextField == null || model == null) return;
        String text = activeTextField.getText().trim();
        if (field.getType() == FBubbleFieldType.NUMBER) {
            text = text.replaceAll("[^0-9.,\\-]", "");
        }
        model.setValue(field.getKey(), text);
    }

    private void closeExpanded() {
        if (activeTextField != null) {
            // Commit vor dem Schließen
            if (expandedIndex >= 0 && model != null) {
                FBubbleFormField field = model.getFields().get(expandedIndex);
                commitTextField(field);
            }
            remove(activeTextField);
            activeTextField = null;
        }
        if (activeComboBox != null) {
            // Commit Combo
            if (expandedIndex >= 0 && model != null) {
                FBubbleFormField field = model.getFields().get(expandedIndex);
                Object sel = activeComboBox.getSelectedItem();
                if (sel != null) {
                    model.setValue(field.getKey(), sel.toString());
                }
            }
            remove(activeComboBox);
            activeComboBox = null;
        }
        expandedIndex = -1;
        revalidate();
        repaint();
    }

    // ================================================================
    //  Component-Styling
    // ================================================================

    private void styleTextField(JTextField tf) {
        tf.setOpaque(false);
        tf.setForeground(textColor);
        tf.setCaretColor(primaryColor);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(primaryColor.getRed(),
                        primaryColor.getGreen(), primaryColor.getBlue(), 120), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
        tf.setBackground(new Color(0x12, 0x18, 0x28, 200));
    }

    private void styleComboBox(JComboBox<String> cb) {
        cb.setForeground(textColor);
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        cb.setBackground(new Color(0x12, 0x18, 0x28, 220));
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
        g2.setColor(new Color(0x0E, 0x10, 0x18));
        g2.fillRect(0, 0, w, h);

        // Subtiles Hintergrund-Partikelfeld
        drawBackgroundParticles(g2, w, h);

        if (merging) {
            drawMerge(g2, w, h);
        } else {
            // Verbindungslinien zwischen Blasen
            drawConnections(g2);

            // Blasen malen (nicht-expandierte zuerst, expandierte zuletzt)
            for (int i = 0; i < bubbles.size(); i++) {
                if (i != expandedIndex) {
                    drawBubble(g2, bubbles.get(i), i);
                }
            }
            if (expandedIndex >= 0 && expandedIndex < bubbles.size()) {
                drawBubble(g2, bubbles.get(expandedIndex), expandedIndex);
            }

            // Fortschrittsanzeige
            drawProgress(g2, w, h);
        }

        g2.dispose();
    }

    private void drawBackgroundParticles(Graphics2D g2, int w, int h) {
        for (int i = 0; i < 40; i++) {
            double px = ((Math.sin(time * 0.3 + i * 1.7) + 1) * 0.5) * w;
            double py = ((Math.cos(time * 0.2 + i * 2.3) + 1) * 0.5) * h;
            float alpha = (float) (0.03 + 0.04 * Math.sin(time * 0.5 + i));
            g2.setColor(new Color(primaryColor.getRed(), primaryColor.getGreen(),
                    primaryColor.getBlue(), Math.max(0, Math.min(255, (int) (alpha * 255)))));
            double size = 1.5 + Math.sin(time + i) * 0.8;
            g2.fill(new Ellipse2D.Double(px - size, py - size, size * 2, size * 2));
        }
    }

    private void drawConnections(Graphics2D g2) {
        float maxDist = 280;
        for (int i = 0; i < bubbles.size(); i++) {
            for (int j = i + 1; j < bubbles.size(); j++) {
                Bubble a = bubbles.get(i);
                Bubble b = bubbles.get(j);
                double dx = b.x - a.x;
                double dy = b.y - a.y;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist < maxDist) {
                    float alpha = (float) (0.06 * (1.0 - dist / maxDist));
                    g2.setColor(new Color(primaryColor.getRed(), primaryColor.getGreen(),
                            primaryColor.getBlue(), Math.max(0, Math.min(255, (int) (alpha * 255)))));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.draw(new Line2D.Double(a.x, a.y, b.x, b.y));
                }
            }
        }
    }

    private void drawBubble(Graphics2D g2, Bubble b, int index) {
        if (b.radius < 1) return;

        double r = b.radius;
        float ep = (float) b.expandProgress;
        float cp = (float) b.completedProgress;
        boolean isExpanded = (index == expandedIndex && ep > 0.3);

        // Farb-Interpolation: Türkis → Grün bei Completion
        Color topColor = blend(primaryColor, completedColor, cp);
        Color botColor = blend(accentColor, completedAccent, cp);

        // ---- 1) Schatten ----
        for (int s = 4; s >= 1; s--) {
            float sa = 0.04f + s * 0.02f;
            g2.setColor(new Color(0, 0, 0, (int) (sa * 255)));
            Ellipse2D shadow = new Ellipse2D.Double(
                    b.x - r + s * 1.5, b.y - r + s * 2, r * 2, r * 2);
            g2.fill(shadow);
        }

        // ---- 2) Glow-Partikel ----
        for (GlowParticle gp : b.glowParticles) {
            double gpx = b.x + Math.cos(gp.angle) * gp.dist;
            double gpy = b.y + Math.sin(gp.angle) * gp.dist;
            float ga = gp.alpha * (0.5f + 0.5f * (float) Math.sin(time * 2 + gp.angle));
            if (!b.completed) {
                ga *= (0.4f + 0.6f * (float) Math.sin(time * 3 + index));  // Puls für offene
            }
            Color gc = blend(topColor, Color.WHITE, 0.3f);
            g2.setColor(new Color(gc.getRed(), gc.getGreen(), gc.getBlue(),
                    Math.max(0, Math.min(255, (int) (ga * 255)))));
            g2.fill(new Ellipse2D.Double(gpx - gp.size / 2, gpy - gp.size / 2, gp.size, gp.size));
        }

        Shape bubbleShape;
        if (isExpanded) {
            // Abgerundetes Rechteck für expandierte Blase
            double ew = bubbleRadius * 2 + (expandedWidth + 30 - bubbleRadius * 2) * ep;
            double eh = bubbleRadius * 2 + (expandedHeight + 30 - bubbleRadius * 2) * ep;
            double arc = Math.min(ew, eh) * 0.4;
            bubbleShape = new RoundRectangle2D.Double(
                    b.x - ew / 2, b.y - eh / 2, ew, eh, arc, arc);
        } else {
            bubbleShape = new Ellipse2D.Double(b.x - r, b.y - r, r * 2, r * 2);
        }

        // ---- 3) Glasfüllung ----
        g2.setColor(new Color(glassBody.getRed(), glassBody.getGreen(),
                glassBody.getBlue(), glassBody.getAlpha()));
        g2.fill(bubbleShape);

        // ---- 4) Liquid-Gradient ----
        {
            Shape clip = g2.getClip();
            g2.setClip(bubbleShape);
            Rectangle2D bounds = bubbleShape.getBounds2D();
            GradientPaint liq = new GradientPaint(
                    0, (float) (bounds.getY() + bounds.getHeight()), botColor,
                    0, (float) bounds.getY(), topColor);
            g2.setPaint(liq);
            Composite oldComp = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    0.35f + cp * 0.15f));
            g2.fill(bubbleShape);
            g2.setComposite(oldComp);
            g2.setClip(clip);
        }

        // ---- 5) Glasrand ----
        g2.setColor(new Color(glassRim.getRed(), glassRim.getGreen(),
                glassRim.getBlue(), glassRim.getAlpha()));
        g2.setStroke(new BasicStroke(2.0f));
        g2.draw(bubbleShape);

        // ---- 6) Glanz-Streifen (obere Hälfte, geclippt) ----
        {
            Shape clip = g2.getClip();
            g2.setClip(bubbleShape);
            Rectangle2D bounds = bubbleShape.getBounds2D();
            double shX = bounds.getX() + bounds.getWidth() * 0.15;
            double shY = bounds.getY() + bounds.getHeight() * 0.08;
            double shW = bounds.getWidth() * 0.28;
            double shH = bounds.getHeight() * 0.55;
            GradientPaint shinePaint = new GradientPaint(
                    (float) shX, (float) shY, new Color(255, 255, 255, 110),
                    (float) (shX + shW), (float) (shY + shH), new Color(255, 255, 255, 0));
            g2.setPaint(shinePaint);
            g2.fill(new Ellipse2D.Double(shX, shY, shW, shH));
            g2.setClip(clip);
        }

        // ---- 7) Text ----
        if (model != null && index < model.getFields().size()) {
            FBubbleFormField field = model.getFields().get(index);
            Font labelFont = new Font("Segoe UI", Font.BOLD, isExpanded ? 15 : 13);
            g2.setFont(labelFont);
            FontMetrics fm = g2.getFontMetrics();

            if (isExpanded) {
                // Label über dem Eingabefeld
                String label = field.getLabel();
                int tw = fm.stringWidth(label);
                float lx = (float) (b.x - tw / 2.0);
                float ly = (float) (b.y - 22);
                // Textschatten
                g2.setColor(new Color(0, 0, 0, 120));
                g2.drawString(label, lx + 1, ly + 1);
                g2.setColor(textColor);
                g2.drawString(label, lx, ly);
            } else {
                // Label im Zentrum
                String label = field.getLabel();
                int tw = fm.stringWidth(label);
                float lx = (float) (b.x - tw / 2.0);
                float ly = (float) (b.y - 2);
                g2.setColor(new Color(0, 0, 0, 120));
                g2.drawString(label, lx + 1, ly + 1);
                g2.setColor(textColor);
                g2.drawString(label, lx, ly);

                // Wert darunter (wenn vorhanden)
                String val = model.getValue(field.getKey());
                if (val != null && !val.trim().isEmpty()) {
                    Font valFont = new Font("Segoe UI", Font.PLAIN, 11);
                    g2.setFont(valFont);
                    FontMetrics fm2 = g2.getFontMetrics();
                    int vw = fm2.stringWidth(val);
                    // Clipping für lange Werte
                    if (vw > r * 1.6) {
                        val = val.substring(0, Math.min(val.length(), (int) (r * 1.6 / 7))) + "…";
                        vw = fm2.stringWidth(val);
                    }
                    g2.setColor(textMuted);
                    g2.drawString(val, (float) (b.x - vw / 2.0), ly + 16);
                }

                // Typ-Hinweis
                if (!b.completed) {
                    Font hintFont = new Font("Segoe UI", Font.ITALIC, 10);
                    g2.setFont(hintFont);
                    FontMetrics fm3 = g2.getFontMetrics();
                    String hint = "▸ Klick";
                    int hw = fm3.stringWidth(hint);
                    float ha = (float) (0.3 + 0.3 * Math.sin(time * 2 + index));
                    g2.setColor(new Color(textColor.getRed(), textColor.getGreen(),
                            textColor.getBlue(), (int) (ha * 255)));
                    g2.drawString(hint, (float) (b.x - hw / 2.0),
                            (float) (b.y + r * 0.6));
                }
            }
        }
    }

    // ---- Merge-Rendering ----

    private void drawMerge(Graphics2D g2, int w, int h) {
        // Blasen noch zeichnen (schrumpfend)
        for (int i = 0; i < bubbles.size(); i++) {
            if (bubbles.get(i).radius > 1) {
                drawBubble(g2, bubbles.get(i), i);
            }
        }

        // Zentraler Glow
        if (mergeProgress > 0.5) {
            double glowR = 30 + (mergeProgress - 0.5) * 300;
            float glowA = (float) Math.min(0.6, (mergeProgress - 0.5) * 1.5);
            for (int ring = 5; ring >= 1; ring--) {
                double rr = glowR + ring * 20;
                int alpha = (int) (glowA * 255 / ring);
                g2.setColor(new Color(primaryColor.getRed(), primaryColor.getGreen(),
                        primaryColor.getBlue(), Math.max(0, Math.min(255, alpha))));
                g2.fill(new Ellipse2D.Double(
                        mergeCenterX - rr, mergeCenterY - rr, rr * 2, rr * 2));
            }
        }

        // Partikel
        if (mergeProgress > 0.6) {
            for (MergeParticle mp : mergeParticles) {
                if (mp.alpha <= 0) continue;
                g2.setColor(new Color(mp.color.getRed(), mp.color.getGreen(),
                        mp.color.getBlue(), Math.max(0, Math.min(255, (int) (mp.alpha * 255)))));
                g2.fill(new Ellipse2D.Double(
                        mp.x - mp.size / 2, mp.y - mp.size / 2, mp.size, mp.size));
            }
        }

        // "Fertig!" Text
        if (mergeProgress > 0.8) {
            float textAlpha = (float) Math.min(1.0, (mergeProgress - 0.8) * 3.0);
            Font doneFont = new Font("Segoe UI", Font.BOLD, 32);
            g2.setFont(doneFont);
            String doneText = "✓ Daten erfasst!";
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(doneText);
            g2.setColor(new Color(0, 0, 0, (int) (textAlpha * 150)));
            g2.drawString(doneText, (float) (mergeCenterX - tw / 2.0 + 2),
                    (float) (mergeCenterY + 12));
            g2.setColor(new Color(completedColor.getRed(), completedColor.getGreen(),
                    completedColor.getBlue(), (int) (textAlpha * 255)));
            g2.drawString(doneText, (float) (mergeCenterX - tw / 2.0),
                    (float) (mergeCenterY + 10));
        }
    }

    // ---- Fortschrittsanzeige ----

    private void drawProgress(Graphics2D g2, int w, int h) {
        if (model == null) return;
        List<FBubbleFormField> fields = model.getFields();
        if (fields.isEmpty()) return;
        int total = fields.size();
        int done = 0;
        for (FBubbleFormField f : fields) {
            String v = model.getValue(f.getKey());
            if (v != null && !v.trim().isEmpty()) done++;
        }

        String progress = done + " / " + total;
        Font pf = new Font("Segoe UI", Font.PLAIN, 13);
        g2.setFont(pf);
        FontMetrics fm = g2.getFontMetrics();
        int pw = fm.stringWidth(progress);

        // Fortschrittsbalken unten
        int barW = 200;
        int barH = 4;
        int barX = (w - barW) / 2;
        int barY = h - 30;

        // Track
        g2.setColor(new Color(255, 255, 255, 25));
        g2.fill(new RoundRectangle2D.Double(barX, barY, barW, barH, barH, barH));

        // Fill
        double frac = (double) done / total;
        Color barColor = blend(primaryColor, completedColor, (float) frac);
        g2.setColor(barColor);
        g2.fill(new RoundRectangle2D.Double(barX, barY, barW * frac, barH, barH, barH));

        // Text
        g2.setColor(textMuted);
        g2.drawString(progress, (w - pw) / 2, barY - 8);
    }

    // ================================================================
    //  Hilfsmethoden
    // ================================================================

    private static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t),
                (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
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

    public int getBubbleRadius()                       { return bubbleRadius; }
    public void setBubbleRadius(int r)                 { bubbleRadius = r; repaint(); }

    public double getRepulsionStrength()               { return repulsionStrength; }
    public void setRepulsionStrength(double s)         { repulsionStrength = s; }

    public double getMouseRepelRadius()                { return mouseRepelRadius; }
    public void setMouseRepelRadius(double r)          { mouseRepelRadius = r; }

    public double getMouseRepelForce()                 { return mouseRepelForce; }
    public void setMouseRepelForce(double f)           { mouseRepelForce = f; }

    public int getExpandedWidth()                      { return expandedWidth; }
    public void setExpandedWidth(int w)                { expandedWidth = w; }

    public int getExpandedHeight()                     { return expandedHeight; }
    public void setExpandedHeight(int h)               { expandedHeight = h; }

    // ================================================================
    //  Lifecycle
    // ================================================================

    @Override
    public void addNotify() {
        super.addNotify();
        if (bubbles.isEmpty() && model != null) {
            rebuildBubbles();
        }
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        physicsTimer.stop();
    }

    /**
     * Formular zurücksetzen — alle Werte löschen, Blasen neu aufbauen.
     */
    public void reset() {
        closeExpanded();
        merging = false;
        mergeProgress = 0;
        if (model != null) {
            for (FBubbleFormField f : model.getFields()) {
                model.setValue(f.getKey(), "");
            }
        }
        rebuildBubbles();
        ensureRunning();
        repaint();
    }
}
