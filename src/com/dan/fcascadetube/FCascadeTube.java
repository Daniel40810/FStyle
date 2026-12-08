package com.dan.fcascadetube;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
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
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Auswahlkomponente im F-Stil für <b>hierarchische</b> Daten &mdash; der Ersatz
 * für verschachtelte {@code JMenu}s und mehrstufige {@code JComboBox}-Ketten.
 *
 * <p>Geschlossen ist die Komponente ein schlankes Glasfeld: links der gewählte
 * Pfad, rechts eine Reihe winziger Röhrchen, deren Füllstände den aktuellen Pfad
 * andeuten. Beim Öffnen legt sich ein Schleier über das Fenster (Overlay in der
 * {@code JLayeredPane}, kein {@code JWindow}) und eine Kammer mit Glasröhrchen
 * fährt auf.</p>
 *
 * <p>Jede Ebene ist ein eigenes Röhrchen; die Einträge stehen darin als
 * <b>geschichtete Flüssigkeit</b> übereinander, mit relativer Schichtdicke aus
 * {@link FCascadeNode#getVolume()}. Wählt man eine Schicht mit Kindern, löst sich
 * ein Tropfen, läuft durch die Rohrleitung zum nächsten Röhrchen und füllt es
 * &mdash; die Flüssigkeit steigt mit Wellenmeniskus und aufsteigenden Bläschen,
 * die neue Ebene entsteht also sichtbar aus der vorherigen. Der Weg zurück lässt
 * die tieferen Röhrchen leerlaufen. Unten zeigt eine Rohrleitung den Pfad.</p>
 *
 * <pre>{@code
 * FCascadeTube c = new FCascadeTube();
 * DefaultFCascadeTubeModel m = DefaultFCascadeTubeModel.ofPaths("/",
 *         "Säuren/Salzsäure", "Säuren/Essigsäure", "Basen/Natronlauge");
 * c.setModel(m);
 * FCascadeTubeStyler.laboratory().apply(c);
 * c.addCascadeTubeListener(new FCascadeTubeListener.Adapter() {
 *     public void selectionChanged(FCascadeTube s, FCascadeNode n, List<FCascadeNode> p) {
 *         System.out.println(s.getSelectedPathString());
 *     }
 * });
 * }</pre>
 *
 * <p>Tastatur: {@code SPACE}/{@code ENTER}/{@code DOWN} öffnet, Hoch/Runter
 * wechselt die Schicht, Rechts/{@code ENTER} steigt ab, Links/{@code BACKSPACE}
 * kehrt zurück, Buchstaben filtern die aktuelle Ebene, {@code ESC} bricht ab.</p>
 *
 * @author com.dan
 */
public class FCascadeTube extends JComponent {

    private static final long serialVersionUID = 1L;

    // ============================================================ Daten

    private FCascadeTubeModel model;
    private String placeholder = "Auswählen …";
    private String pathSeparator = " › ";

    /** Endgültig gewählter Knoten (Blatt oder bestätigter Ordner). */
    private FCascadeNode selectedNode;
    private final List<FCascadeNode> selectedPath = new ArrayList<FCascadeNode>();

    private final CopyOnWriteArrayList<FCascadeTubeListener> listeners =
            new CopyOnWriteArrayList<FCascadeTubeListener>();

    // ============================================================ Farben

    private Color liquidHighlight = new Color(0xEA, 0xFB, 0xFF);
    private Color glowColor       = new Color(0x00, 0xE5, 0xD0);
    private Color pipeColor       = new Color(0x7A, 0xE8, 0xE0);
    private Color commitColor     = new Color(0xFF, 0xD9, 0x6B);
    private Color glassColor      = new Color(0xB4, 0xDC, 0xFF);
    private Color veilColor       = new Color(0x05, 0x0A, 0x10);

    // ============================================================ Geometrie

    private int panelWidth = 880;
    private int tubeHeight = 330;
    private int tubeWidth  = 132;
    private int tubeGap    = 46;
    private int maxTubes   = 4;
    private int panelArc   = 20;
    private int arc        = 16;

    // ============================================================ Intensitäten

    private float veilAlpha   = 0.82f;
    private float liquidAlpha = 0.92f;
    private float bloomAlpha  = 0.80f;
    private float clearAlpha  = 0.12f;
    private float glassAlpha  = 0.16f;

    // ============================================================ Verhalten

    private FCascadeTint tint = FCascadeTint.REAGENT;
    private FCascadeFlow flow = FCascadeFlow.LEFT_TO_RIGHT;

    private double  fillSeconds        = 0.55;
    private double  dropSeconds        = 0.42;
    private boolean bloomEnabled       = true;
    private boolean bubblesVisible     = true;
    private boolean wavesVisible       = true;
    private boolean pipelineVisible    = true;
    private boolean layerLabelsVisible = true;
    private boolean hoverChipVisible   = true;
    private boolean typeAheadEnabled   = true;
    private boolean animated           = true;

    // ============================================================ Laufzeit

    private transient FCascadeTubePopup popup;

    private double hoverProgress;
    private double hoverTarget;
    private double focusProgress;
    private double focusTarget;
    /** Phase der pulsierenden Füllstände im Indikator. */
    private double indicatorPhase;

    private transient Timer idleTimer;
    private transient boolean detaching;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            // Struktur geändert – bestehende Auswahl kann ungültig sein
            if (popup != null) popup.beginClose();
            repaint();
        }
    };

    // ============================================================ Konstruktor

    public FCascadeTube() {
        setOpaque(false);
        setFocusable(true);
        setPreferredSize(new Dimension(260, 38));
        setModel(new DefaultFCascadeTubeModel());
        installHandlers();
        startIdleTimer();
    }

    public FCascadeTube(String... labels) {
        this();
        setModel(DefaultFCascadeTubeModel.of(labels));
    }

    private void installHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hoverTarget = 1.0; ensureIdleRunning(); }
            @Override public void mouseExited(MouseEvent e)  { hoverTarget = 0.0; ensureIdleRunning(); }
            @Override public void mousePressed(MouseEvent e) {
                if (!isEnabled()) return;
                requestFocusInWindow();
                if (SwingUtilities.isLeftMouseButton(e)) toggleCascade();
            }
        };
        addMouseListener(ma);

        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { focusTarget = 1.0; ensureIdleRunning(); }
            @Override public void focusLost(FocusEvent e)   { focusTarget = 0.0; ensureIdleRunning(); }
        });

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (!isEnabled()) return;
                int k = e.getKeyCode();
                if (k == KeyEvent.VK_SPACE || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_DOWN) {
                    openCascade();
                    e.consume();
                } else if (k == KeyEvent.VK_ESCAPE) {
                    closeCascade();
                }
            }
        });
    }

    // ============================================================ Öffnen/Schließen

    /** Öffnet die Kaskade als Overlay über dem Fenster. */
    public void openCascade() {
        if (isCascadeOpen()) return;
        FCascadeNode root = model == null ? null : model.getRoot();
        if (root == null || root.getChildCount() == 0) return;

        popup = new FCascadeTubePopup(this);
        if (!popup.attach()) {
            popup = null;
            return;
        }
        for (FCascadeTubeListener l : listeners) l.cascadeOpened(this);
        repaint();
    }

    /** Schließt die Kaskade (Abbruch, ohne Auswahländerung). */
    public void closeCascade() {
        if (popup != null) popup.beginClose();
    }

    /** Öffnet oder schließt die Kaskade. */
    public void toggleCascade() {
        if (isCascadeOpen()) closeCascade(); else openCascade();
    }

    /** {@code true}, solange das Overlay sichtbar ist. */
    public boolean isCascadeOpen() {
        return popup != null && popup.isLive();
    }

    /** Aktuelle Animationsphase &mdash; nützlich für Tests und Debugging. */
    public FCascadePhase getPhase() {
        return popup == null ? FCascadePhase.CLOSED : popup.getPhase();
    }

    // ---- Rückrufe des Overlays ----

    void popupDetached(FCascadeTubePopup p) {
        if (popup == p) popup = null;
        for (FCascadeTubeListener l : listeners) l.cascadeClosed(this);
        requestFocusInWindow();
        ensureIdleRunning();
        repaint();
    }

    void commitSelection(List<FCascadeNode> path) {
        setSelectedPath(path);
    }

    void fireHover(FCascadeNode n) {
        for (FCascadeTubeListener l : listeners) l.nodeHovered(this, n);
    }

    void fireLevelEntered(FCascadeNode n, int depth) {
        for (FCascadeTubeListener l : listeners) l.levelEntered(this, n, depth);
    }

    void fireLevelLeft(int depth) {
        for (FCascadeTubeListener l : listeners) l.levelLeft(this, depth);
    }

    private void fireSelectionChanged() {
        List<FCascadeNode> p = getSelectedPath();
        for (FCascadeTubeListener l : listeners) l.selectionChanged(this, selectedNode, p);
    }

    // ============================================================ Idle-Timer

    private void startIdleTimer() {
        int interval = FTheme.getInstance().getAnimationConfig().timerIntervalMs;
        idleTimer = new Timer(interval, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tickIdle(); }
        });
        idleTimer.setCoalesce(true);
    }

    private void ensureIdleRunning() {
        if (detaching) return;
        if (idleTimer != null && !idleTimer.isRunning() && isDisplayable()) idleTimer.start();
    }

    private void tickIdle() {
        double easeIn  = FTheme.getInstance().getAnimationConfig().hoverEaseIn;
        double easeOut = FTheme.getInstance().getAnimationConfig().hoverEaseOut;
        double thr     = FTheme.getInstance().getAnimationConfig().settleThreshold;

        hoverProgress += (hoverTarget - hoverProgress) * (hoverTarget > hoverProgress ? easeIn : easeOut);
        focusProgress += (focusTarget - focusProgress) * (focusTarget > focusProgress ? easeIn : easeOut);
        if (Math.abs(hoverTarget - hoverProgress) < thr) hoverProgress = hoverTarget;
        if (Math.abs(focusTarget - focusProgress) < thr) focusProgress = focusTarget;

        boolean running = animated
                && (hoverProgress > 0.01 || focusProgress > 0.01 || isCascadeOpen());
        if (running) indicatorPhase += 0.045;

        repaint();

        if (!running && hoverProgress == hoverTarget && focusProgress == focusTarget) {
            idleTimer.stop();
        }
    }

    @Override
    public void removeNotify() {
        detaching = true;
        try {
            if (popup != null) popup.detachNow();
        } finally {
            detaching = false;
        }
        if (idleTimer != null) idleTimer.stop();
        super.removeNotify();
    }

    // ============================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            FTheme t = FTheme.getInstance();
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            int shadow = t.getGeometryConfig().shadowOffset;
            float bodyH = h - shadow - 1f;
            if (bodyH < 6f) bodyH = Math.max(6f, h - 1f);

            Shape body = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, bodyH, arc, arc);

            g2.setColor(FColors.withAlpha(t.getShadow(), 0.34f));
            g2.fill(new RoundRectangle2D.Float(1.5f, 1.5f + shadow, w - 3f, bodyH, arc, arc));

            if (focusProgress > 0.01) {
                Area halo = new Area(new RoundRectangle2D.Float(
                        -3.5f, -3.5f, w + 7f, bodyH + 7f, arc + 5, arc + 5));
                halo.subtract(new Area(body));
                g2.setColor(FColors.withAlpha(glowColor, (float) (0.30 * focusProgress)));
                g2.fill(halo);
            }

            Color top = FColors.lighten(t.getGlassBody(), (float) (0.10 + 0.16 * hoverProgress));
            Color bot = FColors.darken(t.getGlassBody(), 0.12f);
            g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(top, t.getGlassFillAlpha() / 255f),
                                          0, bodyH, FColors.withAlpha(bot, 0.55f)));
            g2.fill(body);

            if (hoverProgress > 0.01) {
                g2.setColor(FColors.withAlpha(pipeColor, (float) (0.10 * hoverProgress)));
                g2.fill(body);
            }

            Color rim = FColors.blend(t.getGlassRim(), pipeColor,
                    (float) Math.min(1.0, hoverProgress * 0.7 + focusProgress * 0.6));
            g2.setColor(rim);
            g2.setStroke(new BasicStroke(t.getGeometryConfig().rimStrokeWidth));
            g2.draw(body);

            Shape oldClip = g2.getClip();
            g2.clip(body);
            g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(t.getGlassHighlight(), 0.42f),
                                          0, bodyH * 0.55f, FColors.withAlpha(t.getGlassHighlight(), 0f)));
            g2.fill(new RoundRectangle2D.Float(1f, 1f, w - 2f, bodyH * 0.55f, arc, arc));
            g2.setClip(oldClip);

            // ---- Mini-Röhrchenreihe als Indikator ----
            int padX = t.getGeometryConfig().padX;
            float rowW = Math.min(78f, Math.max(26f, w * 0.26f));
            float rowH = Math.max(8f, bodyH * 0.56f);
            float rowX = w - padX - rowW;
            float rowY = (bodyH - rowH) / 2f;
            paintMiniTubes(g2, rowX, rowY, rowW, rowH);

            // ---- Text ----
            String text = selectedNode != null ? getSelectedPathString() : placeholder;
            Font f = t.getFont(FFontRole.LABEL);
            g2.setFont(f);
            FontMetrics fm = g2.getFontMetrics();
            int textX = padX;
            int maxW = (int) (rowX - 10 - textX);
            String shown = clipTextLeft(text, fm, maxW);
            int baseline = (int) (bodyH / 2f + fm.getAscent() / 2f - 1);

            Color fg = selectedNode != null ? t.getText() : t.getTextMuted();
            if (!isEnabled()) fg = FColors.withAlpha(fg, 0.45f);
            g2.setColor(fg);
            g2.drawString(shown, textX, baseline);
        } finally {
            g2.dispose();
        }
    }

    /** Drei bis vier winzige Röhrchen, deren Füllstände den Pfad andeuten. */
    private void paintMiniTubes(Graphics2D g2, float x, float y, float w, float h) {
        if (w < 8f || h < 5f) return;
        Graphics2D s = (Graphics2D) g2.create();
        try {
            int n = Math.max(2, Math.min(4, maxTubes));
            float gap = Math.max(1.5f, w * 0.06f);
            float tw = (w - gap * (n - 1)) / n;
            if (tw < 2f) return;

            List<FCascadeNode> path = getSelectedPath();
            for (int i = 0; i < n; i++) {
                float tx = flow == FCascadeFlow.LEFT_TO_RIGHT
                         ? x + i * (tw + gap)
                         : x + w - tw - i * (tw + gap);
                Shape tube = new RoundRectangle2D.Float(tx, y, tw, h, tw * 0.55f, tw * 0.55f);

                s.setColor(FColors.withAlpha(glassColor, 0.16f + 0.10f * (float) hoverProgress));
                s.fill(tube);

                // Füllstand: bis zur Pfadtiefe voll, danach leer
                double fill;
                if (i < path.size()) {
                    fill = 0.80;
                } else if (i == path.size()) {
                    fill = animated ? 0.18 + 0.14 * (0.5 + 0.5 * Math.sin(indicatorPhase)) : 0.25;
                } else {
                    fill = 0.0;
                }
                if (fill > 0.01) {
                    Color c = i < path.size()
                            ? colorOfNode(path.get(i), i, Math.max(1, path.size()))
                            : tint.colorAt(0.5);
                    float fh = (float) (h * fill);
                    Shape oldClip = s.getClip();
                    s.clip(tube);
                    s.setColor(FColors.withAlpha(c, 0.60f + 0.30f * (float) hoverProgress));
                    s.fill(new Rectangle2D.Float(tx, y + h - fh, tw, fh));
                    s.setColor(FColors.withAlpha(liquidHighlight, 0.7f));
                    s.fill(new Rectangle2D.Float(tx, y + h - fh, tw, 1.1f));
                    s.setClip(oldClip);
                }

                s.setColor(FColors.withAlpha(FTheme.getInstance().getGlassRim(), 0.72f));
                s.setStroke(new BasicStroke(1f));
                s.draw(tube);
            }

            // Marker, wenn die Auswahl vollständig ist
            if (selectedNode != null) {
                s.setColor(FColors.withAlpha(commitColor, 0.9f));
                s.fill(new Ellipse2D.Float(x - 5f, y + h / 2f - 2f, 4f, 4f));
            }
        } finally {
            s.dispose();
        }
    }

    /** Kürzt von links (der Blattname bleibt sichtbar, der Anfang entfällt). */
    private static String clipTextLeft(String s, FontMetrics fm, int maxW) {
        if (s == null) return "";
        if (maxW <= 0) return "";
        if (fm.stringWidth(s) <= maxW) return s;
        String ell = "… ";
        int i = 0;
        while (i < s.length() && fm.stringWidth(ell + s.substring(i)) > maxW) i++;
        return ell + s.substring(Math.min(i, s.length()));
    }

    // ============================================================ Ableitungen

    /** Farbe eines Knotens (Eigenfarbe vor {@link FCascadeTint}). */
    public Color colorOfNode(FCascadeNode n, int index, int count) {
        if (n != null && n.getColor() != null) return n.getColor();
        double t = count <= 1 ? 0.5 : (double) index / (count - 1);
        return tint.colorAt(t);
    }

    // ============================================================ Model/Auswahl

    public FCascadeTubeModel getModel() { return model; }

    public void setModel(FCascadeTubeModel m) {
        if (model != null) model.removePropertyChangeListener(modelListener);
        this.model = m;
        if (model != null) model.addPropertyChangeListener(modelListener);
        if (popup != null) popup.beginClose();
        clearSelection();
        revalidate();
        repaint();
    }

    /** Der gewählte Knoten oder {@code null}. */
    public FCascadeNode getSelectedNode() { return selectedNode; }

    /** Nutzwert des gewählten Knotens oder {@code null}. */
    public Object getSelectedValue() {
        return selectedNode == null ? null : selectedNode.getValue();
    }

    /** Pfad ohne die Wurzel; nie {@code null}, ggf. leer. */
    public List<FCascadeNode> getSelectedPath() {
        return Collections.unmodifiableList(new ArrayList<FCascadeNode>(selectedPath));
    }

    /** Pfad als Text, verbunden mit {@link #getPathSeparator()}. */
    public String getSelectedPathString() {
        if (selectedPath.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < selectedPath.size(); i++) {
            if (i > 0) sb.append(pathSeparator);
            sb.append(selectedPath.get(i).getLabel());
        }
        return sb.toString();
    }

    /** Tiefe der aktuellen Auswahl (0 = keine). */
    public int getSelectedDepth() { return selectedPath.size(); }

    /** Setzt Auswahl und Pfad; {@code null} oder leer löscht die Auswahl. */
    public void setSelectedPath(List<FCascadeNode> path) {
        selectedPath.clear();
        if (path != null) {
            for (int i = 0; i < path.size(); i++) {
                FCascadeNode n = path.get(i);
                if (n != null) selectedPath.add(n);
            }
        }
        selectedNode = selectedPath.isEmpty() ? null : selectedPath.get(selectedPath.size() - 1);
        fireSelectionChanged();
        repaint();
    }

    /**
     * Setzt die Auswahl auf {@code node}; der Pfad wird über
     * {@link FCascadeNode#getParent()} rekonstruiert (die Wurzel entfällt).
     */
    public void setSelectedNode(FCascadeNode node) {
        if (node == null) { clearSelection(); return; }
        List<FCascadeNode> full = node.getPath();
        FCascadeNode root = model == null ? null : model.getRoot();
        if (!full.isEmpty() && root != null && full.get(0) == root) full.remove(0);
        setSelectedPath(full);
    }

    /** Löscht die Auswahl. */
    public void clearSelection() {
        if (selectedNode == null && selectedPath.isEmpty()) return;
        selectedPath.clear();
        selectedNode = null;
        fireSelectionChanged();
        repaint();
    }

    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String s) {
        this.placeholder = s == null ? "" : s;
        repaint();
    }

    /** Trenner zwischen den Pfadstufen im geschlossenen Feld. */
    public String getPathSeparator() { return pathSeparator; }
    public void setPathSeparator(String s) {
        this.pathSeparator = s == null ? " › " : s;
        repaint();
    }

    public void addCascadeTubeListener(FCascadeTubeListener l) {
        if (l != null) listeners.addIfAbsent(l);
    }

    public void removeCascadeTubeListener(FCascadeTubeListener l) {
        listeners.remove(l);
    }

    // ============================================================ Bean-Properties

    public Color getLiquidHighlight() { return liquidHighlight; }
    public void setLiquidHighlight(Color c) { if (c != null) { liquidHighlight = c; refresh(); } }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { if (c != null) { glowColor = c; refresh(); } }

    public Color getPipeColor() { return pipeColor; }
    public void setPipeColor(Color c) { if (c != null) { pipeColor = c; refresh(); } }

    public Color getCommitColor() { return commitColor; }
    public void setCommitColor(Color c) { if (c != null) { commitColor = c; refresh(); } }

    public Color getGlassColor() { return glassColor; }
    public void setGlassColor(Color c) { if (c != null) { glassColor = c; refresh(); } }

    public Color getVeilColor() { return veilColor; }
    public void setVeilColor(Color c) { if (c != null) { veilColor = c; refresh(); } }

    public int getPanelWidth() { return panelWidth; }
    public void setPanelWidth(int v) { panelWidth = clamp(v, 240, 2400); refresh(); }

    public int getTubeHeight() { return tubeHeight; }
    public void setTubeHeight(int v) { tubeHeight = clamp(v, 80, 1200); refresh(); }

    public int getTubeWidth() { return tubeWidth; }
    public void setTubeWidth(int v) { tubeWidth = clamp(v, 40, 500); refresh(); }

    public int getTubeGap() { return tubeGap; }
    public void setTubeGap(int v) { tubeGap = clamp(v, 8, 200); refresh(); }

    /** Höchstzahl gleichzeitig sichtbarer Röhrchen. */
    public int getMaxTubes() { return maxTubes; }
    public void setMaxTubes(int v) { maxTubes = clamp(v, 1, 12); refresh(); }

    public int getPanelArc() { return panelArc; }
    public void setPanelArc(int v) { panelArc = clamp(v, 0, 60); refresh(); }

    /** Eckenradius des geschlossenen Glasfelds. */
    public int getArc() { return arc; }
    public void setArc(int v) { arc = clamp(v, 0, 60); repaint(); }

    public float getVeilAlpha() { return veilAlpha; }
    public void setVeilAlpha(float a) { veilAlpha = clamp01(a); refresh(); }

    public float getLiquidAlpha() { return liquidAlpha; }
    public void setLiquidAlpha(float a) { liquidAlpha = clamp01(a); refresh(); }

    public float getBloomAlpha() { return bloomAlpha; }
    public void setBloomAlpha(float a) { bloomAlpha = clamp01(a); refresh(); }

    /** Restdeckkraft herausgefilterter Schichten. */
    public float getClearAlpha() { return clearAlpha; }
    public void setClearAlpha(float a) { clearAlpha = clamp01(a); refresh(); }

    public float getGlassAlpha() { return glassAlpha; }
    public void setGlassAlpha(float a) { glassAlpha = clamp01(a); refresh(); }

    public FCascadeTint getTint() { return tint; }
    public void setTint(FCascadeTint t) { if (t != null) { tint = t; refresh(); } }

    public FCascadeFlow getFlow() { return flow; }
    public void setFlow(FCascadeFlow f) { if (f != null) { flow = f; refresh(); } }

    /** Dauer einer Füllung in Sekunden. */
    public double getFillSeconds() { return fillSeconds; }
    public void setFillSeconds(double v) {
        fillSeconds = v < 0.05 ? 0.05 : (v > 8.0 ? 8.0 : v);
        refresh();
    }

    /** Dauer eines Tropfenlaufs in Sekunden. */
    public double getDropSeconds() { return dropSeconds; }
    public void setDropSeconds(double v) {
        dropSeconds = v < 0.05 ? 0.05 : (v > 8.0 ? 8.0 : v);
        refresh();
    }

    public boolean isBloomEnabled() { return bloomEnabled; }
    public void setBloomEnabled(boolean b) { bloomEnabled = b; refresh(); }

    public boolean isBubblesVisible() { return bubblesVisible; }
    public void setBubblesVisible(boolean b) { bubblesVisible = b; refresh(); }

    public boolean isWavesVisible() { return wavesVisible; }
    public void setWavesVisible(boolean b) { wavesVisible = b; refresh(); }

    public boolean isPipelineVisible() { return pipelineVisible; }
    public void setPipelineVisible(boolean b) { pipelineVisible = b; refresh(); }

    public boolean isLayerLabelsVisible() { return layerLabelsVisible; }
    public void setLayerLabelsVisible(boolean b) { layerLabelsVisible = b; refresh(); }

    public boolean isHoverChipVisible() { return hoverChipVisible; }
    public void setHoverChipVisible(boolean b) { hoverChipVisible = b; refresh(); }

    public boolean isTypeAheadEnabled() { return typeAheadEnabled; }
    public void setTypeAheadEnabled(boolean b) { typeAheadEnabled = b; refresh(); }

    /** Schaltet alle Dauer-Animationen ab (Barrierefreiheit / schwache Hardware). */
    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (b) ensureIdleRunning();
        refresh();
    }

    private void refresh() {
        if (popup != null) popup.repaintPanel();
        repaint();
    }

    private static int clamp(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

    private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
