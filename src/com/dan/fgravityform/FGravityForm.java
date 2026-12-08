package com.dan.fgravityform;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.*;
import javax.swing.Timer;

/**
 * FGravityForm — Schwerkraft-Eingabeformular.
 * <p>
 * Felder fallen als Glaskacheln von oben herein (Gravity + Bounce-Physik),
 * landen auf einem Regal und stapeln sich. Drag &amp; Drop zum Umsortieren
 * mit Kollisionsphysik. Ausgefüllte Kacheln werden "leichter" und schweben
 * leicht nach oben. Shake-Geste wirbelt alle Felder durcheinander.
 */
public class FGravityForm extends JPanel {

    // ================================================================
    //  Farben
    // ================================================================
    private Color primaryColor       = new Color(0x00, 0xB5, 0xAD);
    private Color accentColor        = new Color(0x8B, 0x00, 0x24);
    private Color completedColor     = new Color(0x00, 0xCC, 0x66);
    private Color completedAccent    = new Color(0x00, 0x55, 0x2B);
    private Color tileSurface        = new Color(0x18, 0x1C, 0x2A);
    private Color glassRim           = new Color(140, 200, 255, 120);
    private Color glassBody          = new Color(180, 220, 255, 28);
    private Color textColor          = new Color(0xEA, 0xFB, 0xFF);
    private Color textMuted          = new Color(0xEA, 0xFB, 0xFF, 120);
    private Color backgroundColor    = new Color(0x0E, 0x10, 0x18);
    private Color shelfColor         = new Color(0x16, 0x1A, 0x26);
    private Color shelfRim           = new Color(0x00, 0xB5, 0xAD, 50);

    // ================================================================
    //  Physik-Parameter
    // ================================================================
    private double gravity           = 0.45;
    private double bounceFactor      = 0.45;
    private double friction          = 0.97;
    private double groundFriction    = 0.88;
    private double tileRepulsion     = 2.5;
    private double floatForce        = -0.12;   // nach oben bei completed
    private double rotationDamping   = 0.92;
    private double shakeForceMult    = 8.0;
    private double shakeThreshold    = 45.0;    // px/frame Maus-Geschwindigkeit

    // ================================================================
    //  Kachel-Geometrie
    // ================================================================
    private int tileWidth            = 155;
    private int tileHeight           = 88;
    private int tileArc              = 16;
    private int shelfY               = -1;      // wird in doLayout berechnet
    private int shelfHeight          = 8;

    // ================================================================
    //  Interne Zustände
    // ================================================================
    private FGravityFormModel model;
    private final List<Tile> tiles   = new ArrayList<Tile>();
    private final Timer physicsTimer;
    private final Random rng         = new Random();
    private double time;

    // ---- Drop-Animation bei Start ----
    private boolean initialDrop      = true;
    private int dropCounter;

    // ---- Drag & Drop ----
    private int dragIndex            = -1;
    private double dragOffsetX, dragOffsetY;
    private double prevMouseX, prevMouseY;
    private double mouseVelX, mouseVelY;

    // ---- Shake-Erkennung ----
    private double mouseSpeedAccum;

    // ---- Editor ----
    private int editIndex            = -1;
    private JTextField activeTextField;
    private JComboBox<String> activeComboBox;

    // ---- Submit ----
    private boolean submitPending;

    // ---- Impact-Partikel ----
    private final List<ImpactParticle> impacts = new ArrayList<ImpactParticle>();

    // ---- Listener ----
    private final List<ActionListener> submitListeners = new ArrayList<ActionListener>();

    // ================================================================
    //  Innere Klassen
    // ================================================================

    private static class Tile {
        double x, y;
        double vx, vy;
        double rotation;       // Drehwinkel in rad
        double vrot;           // Drehgeschwindigkeit
        double targetY;        // Regal-Y (Ruheposition)
        int fieldIndex;
        boolean spawned;       // schon auf dem Feld?
        double spawnDelay;     // Frames bis Erscheinen
        double completedProg;  // 0..1 Farb-Transition
        double hoverProg;      // 0..1 Hover-Animation
        double floatPhase;     // Sinus-Phase für leichtes Schweben
        double glowPulse;
    }

    private static class ImpactParticle {
        double x, y, vx, vy;
        float alpha;
        double size;
        Color color;
    }

    // ================================================================
    //  Konstruktoren
    // ================================================================

    public FGravityForm() {
        setOpaque(false);
        setLayout(null);
        setPreferredSize(new Dimension(880, 520));

        physicsTimer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handlePress(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                handleDrag(e.getX(), e.getY());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                handleRelease(e.getX(), e.getY());
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1 && dragIndex < 0) {
                    handleClick(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                double dx = e.getX() - prevMouseX;
                double dy = e.getY() - prevMouseY;
                double speed = Math.sqrt(dx * dx + dy * dy);
                mouseSpeedAccum = mouseSpeedAccum * 0.7 + speed * 0.3;
                prevMouseX = e.getX();
                prevMouseY = e.getY();

                // Hover
                updateHover(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                for (Tile t : tiles) t.hoverProg = 0;
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public FGravityForm(FGravityFormModel model) {
        this();
        setModel(model);
    }

    // ================================================================
    //  Model-Binding
    // ================================================================

    public void setModel(FGravityFormModel model) {
        this.model = model;
        rebuildTiles();
        model.addPropertyChangeListener(new PropertyChangeListener() {
            @Override
            public void propertyChange(PropertyChangeEvent evt) {
                syncCompletion();
                repaint();
            }
        });
        ensureRunning();
    }

    public FGravityFormModel getModel() { return model; }

    private void rebuildTiles() {
        tiles.clear();
        if (model == null) return;
        int n = model.getFieldCount();
        int w = Math.max(getWidth(), 800);

        initialDrop = true;
        dropCounter = 0;

        for (int i = 0; i < n; i++) {
            Tile t = new Tile();
            t.fieldIndex = i;
            t.spawned = false;
            t.spawnDelay = i * 12;  // gestaffelt fallen
            t.x = 80 + rng.nextDouble() * (w - 200);
            t.y = -tileHeight - rng.nextDouble() * 150;
            t.vx = rng.nextGaussian() * 0.5;
            t.vy = 0;
            t.rotation = (rng.nextDouble() - 0.5) * 0.3;
            t.vrot = (rng.nextDouble() - 0.5) * 0.02;
            t.floatPhase = rng.nextDouble() * Math.PI * 2;
            tiles.add(t);
        }
    }

    private void syncCompletion() {
        if (model == null) return;
        List<FGravityFormField> fields = model.getFields();
        for (int i = 0; i < tiles.size() && i < fields.size(); i++) {
            String v = model.getValue(fields.get(i).getKey());
            // completedProg wird in tick() animiert
        }
    }

    private boolean isFieldCompleted(int index) {
        if (model == null || index >= model.getFieldCount()) return false;
        String v = model.getValue(model.getFields().get(index).getKey());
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
    //  Physik-Engine
    // ================================================================

    private void ensureRunning() {
        if (!physicsTimer.isRunning()) physicsTimer.start();
    }

    private int getShelfY() {
        if (shelfY > 0) return shelfY;
        return (int) (getHeight() * 0.78);
    }

    private void tick() {
        int w = getWidth();
        int h = getHeight();
        if (w < 10 || h < 10) return;
        time += 0.016;
        int sy = getShelfY();
        int n = tiles.size();

        // ---- 0) Drop-Animation: Kacheln gestaffelt spawnen ----
        if (initialDrop) {
            dropCounter++;
            boolean allSpawned = true;
            for (Tile t : tiles) {
                if (!t.spawned) {
                    if (dropCounter >= t.spawnDelay) {
                        t.spawned = true;
                        t.x = 60 + rng.nextDouble() * (w - 160);
                        t.y = -tileHeight - 20;
                        t.vy = 1 + rng.nextDouble() * 2;
                    }
                    allSpawned = false;
                }
            }
            if (allSpawned) initialDrop = false;
        }

        // ---- 1) Shake-Erkennung ----
        if (mouseSpeedAccum > shakeThreshold && dragIndex < 0) {
            for (Tile t : tiles) {
                t.vx += (rng.nextDouble() - 0.5) * shakeForceMult;
                t.vy += -Math.abs(rng.nextGaussian()) * shakeForceMult * 0.7;
                t.vrot += (rng.nextDouble() - 0.5) * 0.15;
            }
            mouseSpeedAccum = 0;
            // Impact-Partikel
            for (int i = 0; i < 15; i++) {
                spawnImpact(prevMouseX, prevMouseY, primaryColor);
            }
        }

        // ---- 2) Physik pro Kachel ----
        for (int i = 0; i < n; i++) {
            Tile t = tiles.get(i);
            if (!t.spawned) continue;
            if (i == dragIndex) continue;  // gedraggte Kachel überspringen

            boolean completed = isFieldCompleted(t.fieldIndex);

            // Schwerkraft (completed = leichter)
            double grav = completed ? gravity * 0.25 : gravity;
            t.vy += grav;

            // Float-Kraft für completed
            if (completed) {
                t.floatPhase += 0.03;
                t.vy += floatForce + Math.sin(t.floatPhase) * 0.08;
            }

            // Reibung
            t.vx *= friction;
            t.vy *= friction;
            t.vrot *= rotationDamping;

            // Position
            t.x += t.vx;
            t.y += t.vy;
            t.rotation += t.vrot;

            // Boden-Kollision (Regal)
            double bottom = t.y + tileHeight / 2.0;
            if (bottom > sy) {
                t.y = sy - tileHeight / 2.0;
                if (Math.abs(t.vy) > 2.0) {
                    spawnImpactLine(t.x, sy, completed ? completedColor : primaryColor);
                }
                t.vy = -t.vy * bounceFactor;
                t.vx *= groundFriction;
                t.vrot *= 0.7;
                // Rotation zum Stillstand bringen (Aufrichtung)
                t.vrot += -t.rotation * 0.05;

                // Unter Schwelle: einrasten
                if (Math.abs(t.vy) < 0.8) {
                    t.vy = 0;
                }
            }

            // Decke
            if (t.y - tileHeight / 2.0 < 0) {
                t.y = tileHeight / 2.0;
                t.vy = Math.abs(t.vy) * 0.3;
            }

            // Wände
            if (t.x - tileWidth / 2.0 < 8) {
                t.x = 8 + tileWidth / 2.0;
                t.vx = Math.abs(t.vx) * bounceFactor;
                t.vrot += 0.02;
            }
            if (t.x + tileWidth / 2.0 > w - 8) {
                t.x = w - 8 - tileWidth / 2.0;
                t.vx = -Math.abs(t.vx) * bounceFactor;
                t.vrot -= 0.02;
            }
        }

        // ---- 3) Inter-Tile-Kollision ----
        for (int i = 0; i < n; i++) {
            Tile a = tiles.get(i);
            if (!a.spawned || i == dragIndex) continue;
            for (int j = i + 1; j < n; j++) {
                Tile b = tiles.get(j);
                if (!b.spawned || j == dragIndex) continue;

                double dx = b.x - a.x;
                double dy = b.y - a.y;
                double dist = Math.sqrt(dx * dx + dy * dy);
                double minDist = tileWidth * 0.85;

                if (dist < minDist && dist > 0.01) {
                    double nx = dx / dist;
                    double ny = dy / dist;
                    double push = tileRepulsion * (1.0 - dist / minDist);

                    if (i != dragIndex) {
                        a.vx -= nx * push;
                        a.vy -= ny * push;
                    }
                    if (j != dragIndex) {
                        b.vx += nx * push;
                        b.vy += ny * push;
                    }

                    // Overlap-Fix
                    if (dist < minDist * 0.7) {
                        double fix = (minDist * 0.7 - dist) * 0.2;
                        if (i != dragIndex) { a.x -= nx * fix; a.y -= ny * fix; }
                        if (j != dragIndex) { b.x += nx * fix; b.y += ny * fix; }
                    }
                }
            }
        }

        // ---- 4) Completed-Progress animieren ----
        for (Tile t : tiles) {
            double target = isFieldCompleted(t.fieldIndex) ? 1.0 : 0.0;
            t.completedProg += (target - t.completedProg) * 0.07;
            if (Math.abs(target - t.completedProg) < 0.005) t.completedProg = target;
        }

        // ---- 5) Hover animieren ----
        for (Tile t : tiles) {
            double hTarget = 0;
            // hoverProg wird in updateHover gesetzt, hier nur decay
            t.hoverProg *= 0.85;
        }

        // ---- 6) Impact-Partikel ----
        for (int i = impacts.size() - 1; i >= 0; i--) {
            ImpactParticle p = impacts.get(i);
            p.x += p.vx;
            p.y += p.vy;
            p.vy += 0.15;
            p.alpha -= 0.025f;
            if (p.alpha <= 0) impacts.remove(i);
        }

        // ---- 7) Editor positionieren ----
        if (editIndex >= 0 && editIndex < n) {
            Tile et = tiles.get(editIndex);
            int ex = (int) (et.x - tileWidth * 0.42);
            int ey = (int) (et.y - tileHeight / 2.0 - 42);
            int ew = (int) (tileWidth * 0.84);
            if (activeTextField != null) activeTextField.setBounds(ex, ey, ew, 34);
            if (activeComboBox != null) activeComboBox.setBounds(ex, ey, ew, 34);
        }

        // ---- 8) Submit prüfen ----
        if (model != null && model.isComplete() && editIndex < 0 && !submitPending) {
            submitPending = true;
            Timer st = new Timer(800, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    ((Timer) e.getSource()).stop();
                    fireSubmit();
                }
            });
            st.setRepeats(false);
            st.start();
        }

        repaint();
    }

    // ================================================================
    //  Maus-Interaktion
    // ================================================================

    private void updateHover(int mx, int my) {
        for (Tile t : tiles) {
            if (!t.spawned) continue;
            if (isInsideTile(t, mx, my)) {
                t.hoverProg = 1.0;
            }
        }
    }

    private boolean isInsideTile(Tile t, double mx, double my) {
        double left = t.x - tileWidth / 2.0;
        double top = t.y - tileHeight / 2.0;
        return mx >= left && mx <= left + tileWidth && my >= top && my <= top + tileHeight;
    }

    private int findTileAt(double mx, double my) {
        // Von oben (letzter gezeichnet = vorn)
        for (int i = tiles.size() - 1; i >= 0; i--) {
            Tile t = tiles.get(i);
            if (t.spawned && isInsideTile(t, mx, my)) return i;
        }
        return -1;
    }

    private void handlePress(int mx, int my) {
        if (editIndex >= 0) return;
        int hit = findTileAt(mx, my);
        if (hit >= 0) {
            dragIndex = hit;
            Tile t = tiles.get(hit);
            dragOffsetX = mx - t.x;
            dragOffsetY = my - t.y;
            prevMouseX = mx;
            prevMouseY = my;
            // Kachel nach vorn holen
            Tile moved = tiles.remove(hit);
            tiles.add(moved);
            dragIndex = tiles.size() - 1;
        }
    }

    private void handleDrag(int mx, int my) {
        if (dragIndex < 0 || dragIndex >= tiles.size()) return;
        Tile t = tiles.get(dragIndex);

        // Geschwindigkeit tracken
        mouseVelX = (mx - prevMouseX) * 0.5;
        mouseVelY = (my - prevMouseY) * 0.5;
        prevMouseX = mx;
        prevMouseY = my;

        // Kachel folgt der Maus mit leichtem Lag
        t.x += (mx - dragOffsetX - t.x) * 0.4;
        t.y += (my - dragOffsetY - t.y) * 0.4;
        t.rotation += (0 - t.rotation) * 0.1;  // aufrichten
        t.rotation += mouseVelX * 0.002;        // leichte Neigung bei Bewegung
    }

    private void handleRelease(int mx, int my) {
        if (dragIndex >= 0 && dragIndex < tiles.size()) {
            Tile t = tiles.get(dragIndex);
            t.vx = mouseVelX;
            t.vy = mouseVelY;
            t.vrot = mouseVelX * 0.004;
        }
        dragIndex = -1;
    }

    private void handleClick(int mx, int my) {
        if (model == null) return;
        if (editIndex >= 0) {
            // Klick außerhalb → Editor schließen
            if (editIndex < tiles.size()) {
                Tile et = tiles.get(editIndex);
                if (!isInsideTile(et, mx, my)) {
                    closeEditor(true);
                    return;
                }
            }
            return;
        }
        int hit = findTileAt(mx, my);
        if (hit >= 0) {
            openEditor(hit);
        }
    }

    // ================================================================
    //  Editor
    // ================================================================

    private void openEditor(int tileIdx) {
        if (editIndex >= 0) closeEditor(true);
        Tile t = tiles.get(tileIdx);
        editIndex = tileIdx;
        int fi = t.fieldIndex;
        FGravityFormField field = model.getFields().get(fi);
        String val = model.getValue(field.getKey());

        switch (field.getType()) {
            case COMBO:
                activeComboBox = new JComboBox<String>(field.getOptions());
                styleCombo(activeComboBox);
                if (val != null && !val.isEmpty()) activeComboBox.setSelectedItem(val);
                activeComboBox.addActionListener(new ActionListener() {
                    @Override
                    public void actionPerformed(ActionEvent e) {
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
                    @Override
                    public void actionPerformed(ActionEvent e) {
                        closeEditor(true);
                    }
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
        if (editIndex < 0) return;
        Tile t = tiles.get(editIndex);
        int fi = t.fieldIndex;

        if (commit && model != null && fi < model.getFieldCount()) {
            FGravityFormField field = model.getFields().get(fi);
            if (activeTextField != null) {
                String txt = activeTextField.getText().trim();
                if (field.getType() == FGravityFieldType.NUMBER)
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
        editIndex = -1;
        revalidate();
        repaint();

        // Leichter Bounce nach Commit (visuelle Bestätigung)
        if (commit && isFieldCompleted(fi)) {
            t.vy = -4;
            t.vrot = (rng.nextDouble() - 0.5) * 0.04;
            for (int i = 0; i < 8; i++) {
                spawnImpact(t.x, t.y - tileHeight / 2.0, completedColor);
            }
        }
    }

    private void styleField(JTextField tf) {
        tf.setOpaque(true);
        tf.setBackground(new Color(0x10, 0x14, 0x22));
        tf.setForeground(textColor);
        tf.setCaretColor(primaryColor);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(primaryColor.getRed(),
                        primaryColor.getGreen(), primaryColor.getBlue(), 100), 1, true),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
    }

    private void styleCombo(JComboBox<String> cb) {
        cb.setBackground(new Color(0x10, 0x14, 0x22));
        cb.setForeground(textColor);
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 14));
    }

    // ================================================================
    //  Impact-Partikel
    // ================================================================

    private void spawnImpact(double x, double y, Color color) {
        ImpactParticle p = new ImpactParticle();
        p.x = x + rng.nextGaussian() * 10;
        p.y = y;
        p.vx = (rng.nextDouble() - 0.5) * 5;
        p.vy = -1 - rng.nextDouble() * 4;
        p.alpha = 0.6f + rng.nextFloat() * 0.4f;
        p.size = 2 + rng.nextDouble() * 4;
        p.color = color;
        impacts.add(p);
    }

    private void spawnImpactLine(double x, double y, Color color) {
        for (int i = 0; i < 6; i++) {
            ImpactParticle p = new ImpactParticle();
            p.x = x - tileWidth / 2.0 + rng.nextDouble() * tileWidth;
            p.y = y;
            p.vx = (rng.nextDouble() - 0.5) * 3;
            p.vy = -1 - rng.nextDouble() * 3;
            p.alpha = 0.4f + rng.nextFloat() * 0.3f;
            p.size = 2 + rng.nextDouble() * 3;
            p.color = color;
            impacts.add(p);
        }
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
        int sy = getShelfY();

        // Hintergrund
        g2.setColor(backgroundColor);
        g2.fillRect(0, 0, w, h);

        // Raster-Linien (dezent)
        drawGrid(g2, w, h, sy);

        // Regal
        drawShelf(g2, w, sy);

        // Kacheln
        for (int i = 0; i < tiles.size(); i++) {
            Tile t = tiles.get(i);
            if (!t.spawned) continue;
            drawTile(g2, t, i == dragIndex, i == editIndex);
        }

        // Impact-Partikel
        for (ImpactParticle p : impacts) {
            if (p.alpha <= 0) continue;
            g2.setColor(new Color(p.color.getRed(), p.color.getGreen(),
                    p.color.getBlue(), clampAlpha(p.alpha)));
            g2.fill(new Ellipse2D.Double(p.x - p.size / 2, p.y - p.size / 2,
                    p.size, p.size));
        }

        // Fortschritt
        drawProgress(g2, w, h);

        // Shake-Hinweis
        if (model != null && model.getFieldCount() > 0) {
            drawShakeHint(g2, w, h);
        }

        g2.dispose();
    }

    private void drawGrid(Graphics2D g2, int w, int h, int sy) {
        g2.setColor(new Color(255, 255, 255, 8));
        g2.setStroke(new BasicStroke(0.5f));
        for (int x = 0; x < w; x += 40) {
            g2.drawLine(x, 0, x, sy);
        }
        for (int y = 0; y < sy; y += 40) {
            g2.drawLine(0, y, w, y);
        }
    }

    private void drawShelf(Graphics2D g2, int w, int sy) {
        // Regal-Fläche
        GradientPaint shelfGrad = new GradientPaint(
                0, sy, shelfColor, 0, sy + shelfHeight * 4, backgroundColor);
        g2.setPaint(shelfGrad);
        g2.fillRect(0, sy, w, getHeight() - sy);

        // Oberkante mit Glow
        for (int i = 3; i >= 0; i--) {
            int alpha = 8 + i * 5;
            g2.setColor(new Color(primaryColor.getRed(), primaryColor.getGreen(),
                    primaryColor.getBlue(), alpha));
            g2.fillRect(0, sy - i, w, 1);
        }

        // Regal-Linie
        g2.setColor(shelfRim);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(0, sy, w, sy);
    }

    private void drawTile(Graphics2D g2, Tile t, boolean dragging, boolean editing) {
        AffineTransform orig = g2.getTransform();
        float cp = (float) t.completedProg;
        boolean completed = cp > 0.5;

        // Transform: Position + Rotation
        g2.translate(t.x, t.y);
        g2.rotate(t.rotation);

        // Hover-Lift
        double lift = t.hoverProg * 3;
        if (dragging) lift = 8;
        g2.translate(0, -lift);

        double hw = tileWidth / 2.0;
        double hh = tileHeight / 2.0;
        RoundRectangle2D shape = new RoundRectangle2D.Double(
                -hw, -hh, tileWidth, tileHeight, tileArc, tileArc);

        // ---- 1) Schatten ----
        int shadowLayers = dragging ? 6 : 4;
        for (int s = shadowLayers; s >= 1; s--) {
            g2.setColor(new Color(0, 0, 0, 10 + s * 6));
            g2.fill(new RoundRectangle2D.Double(
                    -hw + s * 1.5, -hh + s * 2.5, tileWidth, tileHeight, tileArc, tileArc));
        }

        // ---- 2) Kachelfläche ----
        Color topC = blend(tileSurface, new Color(0x14, 0x22, 0x18), cp);
        GradientPaint surfGrad = new GradientPaint(0, (float) -hh, topC,
                0, (float) hh, blend(topC, Color.BLACK, 0.15f));
        g2.setPaint(surfGrad);
        g2.fill(shape);

        // Glasfüllung
        g2.setColor(glassBody);
        g2.fill(shape);

        // ---- 3) Liquid-Akzent am linken Rand ----
        {
            Shape clip = g2.getClip();
            g2.clip(shape);
            Color lTop = blend(primaryColor, completedColor, cp);
            Color lBot = blend(accentColor, completedAccent, cp);
            int accentW = 4;
            GradientPaint acGrad = new GradientPaint(
                    (float) -hw, (float) -hh, lTop,
                    (float) -hw, (float) hh, lBot);
            g2.setPaint(acGrad);
            g2.fill(new Rectangle2D.Double(-hw, -hh, accentW, tileHeight));
            g2.setClip(clip);
        }

        // ---- 4) Glasrand ----
        Color rimC = completed
                ? new Color(completedColor.getRed(), completedColor.getGreen(),
                             completedColor.getBlue(), 120)
                : glassRim;
        if (editing) {
            rimC = new Color(primaryColor.getRed(), primaryColor.getGreen(),
                    primaryColor.getBlue(), 180);
        }
        // Pulsierender Glow
        if (completed) {
            t.glowPulse += 0.03;
            float ga = (float) (0.08 + 0.06 * Math.sin(t.glowPulse));
            g2.setColor(new Color(completedColor.getRed(), completedColor.getGreen(),
                    completedColor.getBlue(), clampAlpha(ga)));
            g2.setStroke(new BasicStroke(5f));
            g2.draw(shape);
        }
        g2.setColor(rimC);
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(shape);

        // ---- 5) Glanz ----
        {
            Shape clip = g2.getClip();
            g2.clip(shape);
            GradientPaint shine = new GradientPaint(
                    (float) (-hw + tileWidth * 0.08), (float) (-hh + 3),
                    new Color(255, 255, 255, 55),
                    (float) (-hw + tileWidth * 0.3), (float) (-hh + tileHeight * 0.5),
                    new Color(255, 255, 255, 0));
            g2.setPaint(shine);
            g2.fill(new Ellipse2D.Double(-hw + tileWidth * 0.05, -hh + 2,
                    tileWidth * 0.25, tileHeight * 0.45));
            g2.setClip(clip);
        }

        // ---- 6) Text ----
        if (model != null && t.fieldIndex < model.getFieldCount()) {
            FGravityFormField field = model.getFields().get(t.fieldIndex);

            // Typ-Glyph (oben links)
            Font glyphFont = new Font("Segoe UI", Font.BOLD, 18);
            g2.setFont(glyphFont);
            g2.setColor(new Color(primaryColor.getRed(), primaryColor.getGreen(),
                    primaryColor.getBlue(), completed ? 80 : 140));
            g2.drawString(field.getType().getGlyph(), (float) (-hw + 12), (float) (-hh + 24));

            // Label
            Font labelFont = new Font("Segoe UI", Font.BOLD, 13);
            g2.setFont(labelFont);
            g2.setColor(new Color(0, 0, 0, 80));
            g2.drawString(field.getLabel(), (float) (-hw + 36), (float) (-hh + 24));
            g2.setColor(textColor);
            g2.drawString(field.getLabel(), (float) (-hw + 35), (float) (-hh + 23));

            // Wert oder Hinweis
            String val = model.getValue(field.getKey());
            if (val != null && !val.trim().isEmpty()) {
                Font valFont = new Font("Segoe UI", Font.PLAIN, 13);
                g2.setFont(valFont);
                FontMetrics vfm = g2.getFontMetrics();
                String display = val;
                int maxW = tileWidth - 50;
                if (vfm.stringWidth(display) > maxW) {
                    while (display.length() > 2 && vfm.stringWidth(display + "…") > maxW) {
                        display = display.substring(0, display.length() - 1);
                    }
                    display += "…";
                }
                g2.setColor(new Color(completedColor.getRed(), completedColor.getGreen(),
                        completedColor.getBlue(), 220));
                g2.drawString(display, (float) (-hw + 14), (float) (hh - 14));

                // Checkmark
                g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
                g2.setColor(completedColor);
                g2.drawString("✓", (float) (hw - 22), (float) (hh - 12));
            } else if (!editing) {
                Font hintFont = new Font("Segoe UI", Font.ITALIC, 11);
                g2.setFont(hintFont);
                float pulse = (float) (0.3 + 0.25 * Math.sin(time * 2.5 + t.fieldIndex));
                g2.setColor(new Color(textColor.getRed(), textColor.getGreen(),
                        textColor.getBlue(), clampAlpha(pulse)));
                g2.drawString("Klick zum Ausfüllen", (float) (-hw + 14), (float) (hh - 14));
            }

            // Dragging-Indicator
            if (dragging) {
                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                g2.setColor(new Color(primaryColor.getRed(), primaryColor.getGreen(),
                        primaryColor.getBlue(), 160));
                g2.drawString("⋮⋮ DRAG", (float) (hw - 52), (float) (-hh + 18));
            }
        }

        g2.setTransform(orig);
    }

    private void drawProgress(Graphics2D g2, int w, int h) {
        if (model == null) return;
        int done = model.getCompletedCount();
        int total = model.getFieldCount();
        if (total == 0) return;

        String txt = done + " / " + total;
        Font f = new Font("Segoe UI", Font.BOLD, 14);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();

        int barW = 180;
        int barH = 5;
        int barX = w - barW - 20;
        int barY = getShelfY() + 20;

        // Track
        g2.setColor(new Color(255, 255, 255, 20));
        g2.fill(new RoundRectangle2D.Double(barX, barY, barW, barH, barH, barH));

        // Fill
        double frac = (double) done / total;
        Color bc = blend(primaryColor, completedColor, (float) frac);
        g2.setColor(bc);
        g2.fill(new RoundRectangle2D.Double(barX, barY, barW * frac, barH, barH, barH));

        // Text
        g2.setColor(textMuted);
        g2.drawString(txt, barX + barW + 10, barY + barH);
    }

    private void drawShakeHint(Graphics2D g2, int w, int h) {
        Font f = new Font("Segoe UI", Font.ITALIC, 11);
        g2.setFont(f);
        float alpha = (float) (0.2 + 0.15 * Math.sin(time * 1.5));
        g2.setColor(new Color(textColor.getRed(), textColor.getGreen(),
                textColor.getBlue(), clampAlpha(alpha)));
        g2.drawString("↔ Schnelle Mausbewegung = Shake!", 20, getShelfY() + 26);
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

    private static int clampAlpha(float a) {
        return Math.max(0, Math.min(255, (int) (a * 255)));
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

    public int getTileWidth()                          { return tileWidth; }
    public void setTileWidth(int v)                    { tileWidth = v; repaint(); }

    public int getTileHeight()                         { return tileHeight; }
    public void setTileHeight(int v)                   { tileHeight = v; repaint(); }

    public int getTileArc()                            { return tileArc; }
    public void setTileArc(int v)                      { tileArc = v; repaint(); }

    public double getGravity()                         { return gravity; }
    public void setGravity(double v)                   { gravity = v; }

    public double getBounceFactor()                    { return bounceFactor; }
    public void setBounceFactor(double v)              { bounceFactor = v; }

    public double getShakeThreshold()                  { return shakeThreshold; }
    public void setShakeThreshold(double v)            { shakeThreshold = v; }

    // ================================================================
    //  Public API
    // ================================================================

    /** Alle Kacheln erneut fallen lassen. */
    public void reset() {
        closeEditor(false);
        submitPending = false;
        if (model != null) {
            for (FGravityFormField f : model.getFields()) {
                model.setValue(f.getKey(), "");
            }
        }
        rebuildTiles();
        impacts.clear();
        ensureRunning();
        repaint();
    }

    /** Alle Kacheln in die Luft schleudern. */
    public void shake() {
        for (Tile t : tiles) {
            t.vx += (rng.nextDouble() - 0.5) * shakeForceMult * 1.5;
            t.vy += -3 - rng.nextDouble() * shakeForceMult;
            t.vrot += (rng.nextDouble() - 0.5) * 0.15;
        }
    }

    // ================================================================
    //  Lifecycle
    // ================================================================

    @Override
    public void addNotify() {
        super.addNotify();
        if (tiles.isEmpty() && model != null) rebuildTiles();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        physicsTimer.stop();
    }
}
