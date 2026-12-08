package com.dan.fmobiletree;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;
import com.dan.fstyle.FFontRole;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeListener;
import java.util.*;
import java.util.List;

/**
 * FMobileTree — Baumstruktur als hängendes Calder-Mobile.
 *
 * <h3>Physik-Features:</h3>
 * <ul>
 *   <li><b>Torsionspendel</b> — jeder Balken hängt an einer Torsionsfeder.
 *       Die Pendelgleichung: α += −k·θ − d·ω + Impulse;
 *       ω += α; θ += ω (Euler-Integration per 16ms-Timer).</li>
 *   <li><b>Hebelgesetz</b> — der Aufhängepunkt auf dem Balken wird so berechnet,
 *       dass links- und rechtsseitiges Drehmoment balanciert ist:
 *       x_piv = leftWeight / totalWeight * beamLength.
 *       Damit schwere Seiten kürzere Armlängen bekommen.</li>
 *   <li><b>Luftzug-Propagation</b> — Aufklappen eines Knotens schickt einen
 *       Winkelimpuls ins Pendel, der sich gedämpft nach oben propagiert.</li>
 *   <li><b>Kollaps-Animation</b> — Kinder fahren beim Schließen nach innen
 *       (Skalen-Faktor schrumpft auf 0) und tauchen beim Öffnen heraus.</li>
 * </ul>
 *
 * <h3>Glasoptik der Knotenknöpfe:</h3>
 * Schatten → Farbkern → Glas-Body → Glasrand → Glanzstreifen → Spiegelreflexion → Hover-Glow
 *
 * <h3>Balken-Rendering:</h3>
 * Metallischer 3D-Balken (oben heller, unten dunkler GradientPaint), Glasrand,
 * Glanzstreifen. Aufhängepunkt als kleiner Anker-Punkt markiert.
 */
public class FMobileTree extends JPanel {

    // =========================================================
    //  Innere Hilfsklassen
    // =========================================================

    /**
     * Physik- und Renderzustand für genau EINEN Balken + seine Kinder.
     * Jeder innere Knoten (nicht-Blatt) besitzt einen BeamState.
     * Blätter besitzen keinen BeamState.
     */
    private static final class BeamState {
        FMobileNode node;           // Zugehöriger Knoten

        // Torsionspendel
        double angle    = 0.0;     // aktueller Winkel (rad) um die Aufhängung
        double angleVel = 0.0;     // Winkelgeschwindigkeit
        double angleAcc = 0.0;     // Winkelbeschleunigung

        // Aufhängepunkt relativ zur Balkenmitte (−0.5..+0.5 * beamLength)
        double pivotOffset = 0.0;  // > 0 = rechts von Mitte

        // Render-Geometrie (berechnet vor paintComponent)
        double beamHalf   = 0.0;   // halbe Balkenlänge px
        double worldX     = 0.0;   // Welt-X des Balkenzentrums
        double worldY     = 0.0;   // Welt-Y des Balkenzentrums (Aufhängepunkt Y)

        // Kindskalierung (0 = eingezogen, 1 = voll sichtbar)
        double childScale = 1.0;   // animiert beim Expand/Collapse
        double targetScale = 1.0;

        // Hover-Glow
        double glowAlpha  = 0.0;
        boolean hovered   = false;

        BeamState(FMobileNode n) { this.node = n; }
    }

    /** Physik- und Renderzustand für einen Blattknoten. */
    private static final class LeafState {
        FMobileNode node;
        double glowAlpha = 0.0;
        boolean hovered  = false;
        // Welt-Position (gesetzt in layoutPass)
        double worldX = 0.0;
        double worldY = 0.0;
        // Kollaps-Skalierung (vom Eltern-BeamState gesteuert)
        double scale  = 1.0;

        LeafState(FMobileNode n) { this.node = n; }
    }

    // =========================================================
    //  Felder
    // =========================================================

    private FMobileTreeModel  model;
    private final PropertyChangeListener modelListener;
    private final FTheme.ThemeListener   themeListener;
    private final Timer animTimer;

    // Zustandsmaps
    private final Map<FMobileNode, BeamState> beams = new LinkedHashMap<>();
    private final Map<FMobileNode, LeafState> leaves = new LinkedHashMap<>();

    // Listeners
    private final List<FMobileTreeListener> listeners = new ArrayList<>();

    // Interaction
    private FMobileNode hoveredNode  = null;
    private FMobileNode selectedNode = null;

    // Styling
    private Color  backgroundColor = new Color(0x12141E);
    private Color  anchorColor     = new Color(0x00B5AD);
    private Color  beamColor       = new Color(0x1E2B3C);
    private Color  beamRimColor    = new Color(0x00B5AD);
    private float  threadWidth     = 0.9f;
    private Color  threadColor     = new Color(0x334455);
    private int    leafRadius      = 14;
    private int    innerRadius     = 18;
    private int    beamThickness   = 7;
    private double beamLengthScale = 1.0;
    private int    levelSpacing    = 95;
    private int    maxBeamHalf     = 130;
    private int    minBeamHalf     = 28;
    private double torsionStiffness= 0.055;
    private double torsionDamping  = 0.88;
    private double expandImpulse   = 0.14;
    private int    glowLayers      = 5;
    private float  labelFontSize   = 11f;
    private boolean showValues     = true;
    private boolean curvedThreads  = true;

    // Theme-Cache
    private Color themePrimary, themeAccent, themeText, themeTextMuted;
    private Color themeGlassRim, themeGlassBody, themeGlassHighlight;

    // Anker-Offset oben (px vom oberen Rand)
    private static final int ANCHOR_Y = 28;

    private static final Color[] NODE_PALETTE = {
        new Color(0x00B5AD), new Color(0xFF6B6B), new Color(0xFFD166),
        new Color(0x06D6A0), new Color(0x9B59B6), new Color(0xE67E22),
        new Color(0x3498DB), new Color(0xE91E63),
    };

    // =========================================================
    //  Konstruktoren
    // =========================================================

    public FMobileTree() {
        this(DefaultFMobileTreeModel.ofLabel("Wurzel"));
    }

    public FMobileTree(FMobileTreeModel model) {
        setOpaque(false);
        setPreferredSize(new Dimension(600, 480));

        modelListener = evt -> {
            rebuildStates();
            repaint();
        };

        themeListener = t -> syncTheme(t);

        animTimer = new Timer(16, e -> tick());
        animTimer.setCoalesce(true);

        setupMouse();
        setModel(model);
    }

    // =========================================================
    //  Model
    // =========================================================

    public void setModel(FMobileTreeModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(modelListener);
        this.model = m;
        if (m != null) m.addPropertyChangeListener(modelListener);
        rebuildStates();
    }

    public FMobileTreeModel getModel() { return model; }

    // =========================================================
    //  Zustandsaufbau
    // =========================================================

    private void rebuildStates() {
        beams.clear();
        leaves.clear();
        if (model == null) return;
        buildStatesRecursive(model.getRoot());
        computeLayout();
        animTimer.start();
    }

    /** Rekursiv: innere Knoten → BeamState, Blätter → LeafState. */
    private void buildStatesRecursive(FMobileNode node) {
        if (node.isLeaf()) {
            if (!leaves.containsKey(node)) leaves.put(node, new LeafState(node));
        } else {
            if (!beams.containsKey(node)) beams.put(node, new BeamState(node));
            if (node.isExpanded()) {
                for (FMobileNode child : node.getChildren()) {
                    buildStatesRecursive(child);
                }
            }
        }
    }

    // =========================================================
    //  Layout-Berechnung (Hebelgesetz + Torsionswinkel)
    // =========================================================

    /**
     * Berechnet für jeden Balken: pivotOffset und beamHalf.
     *
     * Hebelgesetz:
     *   linkes Gesamtgewicht × linker Arm = rechtes Gesamtgewicht × rechter Arm
     *   leftW × leftArm = rightW × rightArm   mit leftArm + rightArm = beamLength
     *   → pivotOffset = rightW / (leftW + rightW) * beamLength − beamLength/2
     *
     * Der Aufhängepunkt liegt bei (beamMitte + pivotOffset).
     * Er wird in WorldX platziert, damit Eltern-Faden dort ansetzt.
     */
    private void computeLayout() {
        if (model == null) return;
        // Anker oben in der Mitte der Komponente
        double anchorX = getWidth() / 2.0;
        double anchorY = ANCHOR_Y;
        layoutNode(model.getRoot(), anchorX, anchorY, 0);
    }

    /**
     * Legt einen Knoten an Position (attachX, attachY) an.
     * Für Blätter: direkt. Für innere Knoten: Balken mit Pivot, dann Kinder.
     *
     * @param attachX  X-Position des Fadens, der diesen Knoten hält (Angriffspunkt oben)
     * @param attachY  Y-Position des Aufhängepunkts
     * @param depth    Tiefe im Baum
     */
    private void layoutNode(FMobileNode node, double attachX, double attachY, int depth) {
        if (node.isLeaf()) {
            LeafState ls = leaves.get(node);
            if (ls == null) { ls = new LeafState(node); leaves.put(node, ls); }
            ls.worldX = attachX;
            ls.worldY = attachY + levelSpacing * 0.25; // Knoten etwas tiefer als Befestigung
            return;
        }

        BeamState bs = beams.get(node);
        if (bs == null) { bs = new BeamState(node); beams.put(node, bs); }

        // Balken-Halbbreite: basiert auf der Anzahl der Kinder (max minBeamHalf..maxBeamHalf)
        List<FMobileNode> kids = node.getChildren();
        int n = kids.size();
        double rawHalf = minBeamHalf + (maxBeamHalf - minBeamHalf) * Math.min(1.0, n / 5.0);
        bs.beamHalf = rawHalf;

        // Hebelgesetz: Pivot-Position auf dem Balken
        // Linke Kinder: kids[0..floor(n/2)-1], Rechte: kids[floor(n/2)..]
        // Vereinfachung: Pivot aus Gesamtgewicht links/rechts
        double leftW = 0, rightW = 0;
        int half = n / 2;
        for (int i = 0; i < n; i++) {
            double w = kids.get(i).getTotalWeight();
            if (i < half) leftW += w;
            else          rightW += w;
        }
        if (leftW + rightW < 0.001) leftW = rightW = 1.0;
        double beamLen = bs.beamHalf * 2;
        // Pivot so setzen, dass M_links = M_rechts
        double pivotFromLeft = (rightW / (leftW + rightW)) * beamLen;
        bs.pivotOffset = pivotFromLeft - bs.beamHalf; // relativ zur Balkenmitte

        // Welt-X der Balkenmitte: Pivot (attachX) − pivotOffset
        bs.worldX = attachX - bs.pivotOffset;
        // Welt-Y des Balkens: Aufhängepunkt
        bs.worldY = attachY + levelSpacing * 0.22;

        // Kinder verteilen (gleichmäßig auf dem Balken)
        if (!node.isExpanded()) return; // Kinder nicht sichtbar

        double step = (n > 1) ? (beamLen) / (n - 1) : 0;
        double startX = bs.worldX - bs.beamHalf;
        for (int i = 0; i < n; i++) {
            double childAttachX = (n == 1) ? bs.worldX : startX + i * step;
            // Kindes-Aufhängepunkt: Unterkante des Balkens
            double childAttachY = bs.worldY + beamThickness / 2.0;
            layoutNode(kids.get(i), childAttachX, childAttachY, depth + 1);
        }
    }

    // =========================================================
    //  Physik-Tick
    // =========================================================

    private void tick() {
        if (model == null) return;

        boolean anyMoving = false;

        for (BeamState bs : beams.values()) {
            // Torsionspendel: α = −k·θ − d·ω
            bs.angleAcc = -torsionStiffness * bs.angle - torsionDamping * bs.angleVel;
            bs.angleVel += bs.angleAcc;
            bs.angle    += bs.angleVel;

            if (Math.abs(bs.angle) > 0.001 || Math.abs(bs.angleVel) > 0.0001) anyMoving = true;

            // Kindskala animieren
            double dScale = bs.targetScale - bs.childScale;
            bs.childScale += dScale * 0.12;
            if (Math.abs(dScale) > 0.003) anyMoving = true;

            // Glow
            double gt = bs.hovered ? 1.0 : 0.0;
            bs.glowAlpha += (gt - bs.glowAlpha) * 0.18;
            if (Math.abs(bs.glowAlpha - gt) > 0.01) anyMoving = true;
        }

        for (LeafState ls : leaves.values()) {
            double gt = ls.hovered ? 1.0 : 0.0;
            ls.glowAlpha += (gt - ls.glowAlpha) * 0.18;
            if (Math.abs(ls.glowAlpha - gt) > 0.01) anyMoving = true;
        }

        // Layout neu berechnen (Winkel beeinflusst Positionen)
        computeLayout();

        if (!anyMoving) animTimer.stop();
        repaint();
    }

    private void ensureRunning() {
        if (!animTimer.isRunning()) animTimer.start();
    }

    // =========================================================
    //  Maus
    // =========================================================

    private void setupMouse() {
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e) { setHoveredNode(null); }
            @Override public void mouseClicked(MouseEvent e) { handleClick(e.getX(), e.getY(), e.getClickCount()); }
        });
    }

    private void updateHover(int mx, int my) {
        FMobileNode hit = hitTest(mx, my);
        setHoveredNode(hit);
    }

    private void setHoveredNode(FMobileNode node) {
        if (node == hoveredNode) return;

        // Alten Hover abschalten
        if (hoveredNode != null) {
            BeamState bs = beams.get(hoveredNode);
            if (bs != null) bs.hovered = false;
            LeafState ls = leaves.get(hoveredNode);
            if (ls != null) ls.hovered = false;
        }
        hoveredNode = node;
        if (node != null) {
            BeamState bs = beams.get(node);
            if (bs != null) bs.hovered = true;
            LeafState ls = leaves.get(node);
            if (ls != null) ls.hovered = true;
        }

        setCursor(node != null ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                               : Cursor.getDefaultCursor());
        ensureRunning();
        for (FMobileTreeListener l : listeners) l.nodeHovered(node);
    }

    private void handleClick(int mx, int my, int clickCount) {
        FMobileNode hit = hitTest(mx, my);
        if (hit == null) return;

        if (!hit.isLeaf()) {
            // Toggle expand/collapse
            boolean newExpanded = !hit.isExpanded();
            hit.setExpanded(newExpanded);

            BeamState bs = beams.get(hit);
            if (bs != null) {
                // Luftzug-Impuls
                bs.angleVel += (Math.random() - 0.5) * expandImpulse;
                bs.targetScale = newExpanded ? 1.0 : 0.0;
                // Propagiere Impuls nach oben
                propagateImpulse(hit.getParent(), expandImpulse * 0.5);
            }

            if (newExpanded) {
                // Kinder-States anlegen falls noch nicht vorhanden
                for (FMobileNode child : hit.getChildren()) {
                    buildStatesRecursive(child);
                }
            }

            rebuildStates(); // Layout-Neuberechnung
            ensureRunning();
            for (FMobileTreeListener l : listeners) l.nodeToggled(hit, newExpanded);
        }

        // Selektion
        selectedNode = hit;
        for (FMobileTreeListener l : listeners) l.nodeSelected(hit);
        repaint();
    }

    /** Propagiert einen Impuls nach oben im Baum. */
    private void propagateImpulse(FMobileNode node, double impulse) {
        if (node == null || impulse < 0.002) return;
        BeamState bs = beams.get(node);
        if (bs != null) {
            bs.angleVel += (Math.random() - 0.5) * impulse;
            ensureRunning();
        }
        propagateImpulse(node.getParent(), impulse * 0.55);
    }

    /** Trifft hitTest alle sichtbaren Knoten. */
    private FMobileNode hitTest(int mx, int my) {
        // Balken-Knoten (Kugel im Mittelpunkt des Balkens)
        for (BeamState bs : beams.values()) {
            double dx = mx - bs.worldX;
            double dy = my - bs.worldY;
            if (dx*dx + dy*dy <= innerRadius * innerRadius) return bs.node;
        }
        // Blätter
        for (LeafState ls : leaves.values()) {
            if (ls.scale < 0.1) continue;
            double dx = mx - ls.worldX;
            double dy = my - ls.worldY;
            if (dx*dx + dy*dy <= leafRadius * leafRadius) return ls.node;
        }
        return null;
    }

    // =========================================================
    //  Painting
    // =========================================================

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING,      RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            // Hintergrund
            g2.setColor(backgroundColor);
            g2.fillRect(0, 0, getWidth(), getHeight());

            if (model == null) return;

            // Oberer Anker
            paintAnchor(g2);

            // Rekursiv von der Wurzel
            paintNodeRecursive(g2, model.getRoot(),
                getWidth() / 2.0, ANCHOR_Y, null, 0);

        } finally {
            g2.dispose();
        }
    }

    private void paintAnchor(Graphics2D g2) {
        int cx = getWidth() / 2;
        // Anker-Stift
        g2.setColor(anchorColor);
        g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(cx - 10, ANCHOR_Y - 8, cx + 10, ANCHOR_Y - 8);
        // Corona-Glow
        g2.setColor(FColors.withAlpha(anchorColor, 40));
        g2.fillOval(cx - 5, ANCHOR_Y - 12, 10, 10);
        g2.setColor(anchorColor);
        g2.setStroke(new BasicStroke(1.6f));
        g2.drawOval(cx - 5, ANCHOR_Y - 12, 10, 10);
        // Lotfaden
        g2.setColor(FColors.withAlpha(threadColor, 180));
        g2.setStroke(new BasicStroke(threadWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (model != null && !model.getRoot().isLeaf()) {
            BeamState bs = beams.get(model.getRoot());
            if (bs != null) {
                g2.drawLine(cx, ANCHOR_Y, (int)(bs.worldX + bs.pivotOffset), (int)bs.worldY);
            }
        } else {
            LeafState ls = leaves.get(model != null ? model.getRoot() : null);
            if (ls != null) {
                g2.drawLine(cx, ANCHOR_Y, (int)ls.worldX, (int)ls.worldY);
            }
        }
    }

    /**
     * Malt einen Knoten und seine Kinder rekursiv.
     * parentX/Y = Punkt, von dem der Faden nach oben geht.
     */
    private void paintNodeRecursive(Graphics2D g2, FMobileNode node,
                                     double attachX, double attachY,
                                     FMobileNode parent, int depth) {
        if (node.isLeaf()) {
            LeafState ls = leaves.get(node);
            if (ls == null) return;
            // Faden von Aufhängepunkt zu Knoten
            paintThread(g2, attachX, attachY, ls.worldX, ls.worldY, ls.scale);
            // Knoten-Kugel
            if (ls.scale > 0.01) {
                paintGlassNode(g2, ls.worldX, ls.worldY, leafRadius * ls.scale,
                    node, ls.glowAlpha, false);
            }
        } else {
            BeamState bs = beams.get(node);
            if (bs == null) return;

            // Faden von Aufhängepunkt oben zu Pivot auf Balken
            double pivotX = bs.worldX + bs.pivotOffset;
            double pivotY = bs.worldY;
            paintThread(g2, attachX, attachY, pivotX, pivotY, 1.0);

            // Balken
            paintBeam(g2, bs);

            // Innen-Kugel auf Pivot-Punkt
            paintGlassNode(g2, bs.worldX, bs.worldY, innerRadius,
                node, bs.glowAlpha, true);

            // Kinder (nur wenn expanded, mit Skalierungs-Faktor)
            if (node.isExpanded() && bs.childScale > 0.01) {
                List<FMobileNode> kids = node.getChildren();
                int n = kids.size();
                double beamLen = bs.beamHalf * 2;
                double step = (n > 1) ? beamLen / (n - 1) : 0;
                double startX = bs.worldX - bs.beamHalf;

                for (int i = 0; i < n; i++) {
                    double childAttachX = (n == 1) ? bs.worldX : startX + i * step;
                    double childAttachY = bs.worldY + beamThickness / 2.0;
                    paintNodeRecursive(g2, kids.get(i),
                        childAttachX, childAttachY, node, depth + 1);
                }
            }
        }
    }

    // ---- Faden -------------------------------------------------------------

    private void paintThread(Graphics2D g2, double x1, double y1, double x2, double y2, double alpha) {
        if (alpha < 0.02) return;
        int a = (int)(alpha * 180);
        g2.setColor(FColors.withAlpha(threadColor, a));
        g2.setStroke(new BasicStroke(threadWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        if (curvedThreads && Math.abs(x2 - x1) > 5) {
            // Leicht gebogene Linie (QuadCurve mit Kontrollpunkt etwas versetzt)
            double ctrlX = (x1 + x2) / 2.0;
            double ctrlY = (y1 + y2) / 2.0 - 6;
            QuadCurve2D curve = new QuadCurve2D.Double(x1, y1, ctrlX, ctrlY, x2, y2);
            g2.draw(curve);
        } else {
            g2.drawLine((int)x1, (int)y1, (int)x2, (int)y2);
        }
    }

    // ---- Balken ------------------------------------------------------------

    private void paintBeam(Graphics2D g2, BeamState bs) {
        double cx  = bs.worldX;
        double cy  = bs.worldY;
        double hl  = bs.beamHalf;
        int    th  = beamThickness;

        // Torsionswinkel anwenden (Balken kippt leicht)
        AffineTransform saved = g2.getTransform();
        g2.translate(cx, cy);
        g2.rotate(bs.angle);

        // Schatten
        g2.setColor(new Color(0,0,0,50));
        g2.fillRoundRect((int)(-hl+2), -(th/2)+2, (int)(hl*2), th, 4, 4);

        // Balken-Körper (metallic gradient)
        GradientPaint metalGrad = new GradientPaint(
            0, -th/2, FColors.lighten(beamColor, 0.22f),
            0,  th/2, FColors.darken(beamColor, 0.18f));
        g2.setPaint(metalGrad);
        g2.fillRoundRect((int)(-hl), -(th/2), (int)(hl*2), th, 4, 4);

        // Glasrand / Metallic-Rand
        g2.setColor(FColors.withAlpha(beamRimColor, 130));
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawRoundRect((int)(-hl), -(th/2), (int)(hl*2), th, 4, 4);

        // Glanz oben
        Shape clip = g2.getClip();
        g2.setClip(new RoundRectangle2D.Double(-hl, -th/2.0, hl*2, th, 4, 4));
        GradientPaint glanzP = new GradientPaint(0, (float)(-th/2), new Color(255,255,255,60),
                                                  0, 0,              new Color(255,255,255,0));
        g2.setPaint(glanzP);
        g2.fillRect((int)(-hl), (int)(-th/2), (int)(hl*2), th/2+1);
        g2.setClip(clip);

        // Pivot-Punkt (kleiner Kreis auf dem Balken)
        double po = bs.pivotOffset;
        g2.setColor(anchorColor);
        g2.fillOval((int)(po-3), -3, 6, 6);
        g2.setColor(FColors.withAlpha(anchorColor, 200));
        g2.setStroke(new BasicStroke(0.8f));
        g2.drawOval((int)(po-3), -3, 6, 6);

        g2.setTransform(saved);
    }

    // ---- Glas-Knotenkugel -------------------------------------------------

    /**
     * Malt eine Glasknoten-Kugel im F-Style (7 Schichten).
     * @param cx/cy     Mittelpunkt
     * @param r         Radius (kann animiert sein)
     * @param node      Datenbezug (Farbe, Label)
     * @param glowAlpha Hover-Glow 0..1
     * @param isInner   true = innerer Knoten (dunkler Kern, Expand-Symbol)
     */
    private void paintGlassNode(Graphics2D g2, double cx, double cy, double r,
                                  FMobileNode node, double glowAlpha, boolean isInner) {
        if (r < 1) return;
        int ir  = (int)r;
        int ix  = (int)(cx - r);
        int iy  = (int)(cy - r);
        int id  = ir * 2;

        // Farbe
        Color nodeCol = node.getColor() != null ? node.getColor()
                                                  : paletteColor(node);
        Color colTop = FColors.lighten(nodeCol, 0.26f);
        Color colBot = FColors.darken(nodeCol, 0.40f);
        if (isInner) {
            colTop = FColors.darken(colTop, 0.10f);
            colBot = FColors.darken(colBot, 0.10f);
        }

        // Selektion: heller Rand
        boolean selected = node == selectedNode;

        // 1) Schatten
        for (int k = 1; k <= 3; k++) {
            g2.setColor(new Color(0,0,0, 15 + k*12));
            g2.fillOval(ix+k, iy+k, id, id);
        }

        // 2) Füllung
        GradientPaint fill = new GradientPaint(ix, iy, colTop, ix+id, iy+id, colBot);
        g2.setPaint(fill);
        g2.fillOval(ix, iy, id, id);

        // 3) Glas-Body
        g2.setColor(FColors.withAlpha(themeGlassBody, 30));
        g2.fillOval(ix, iy, id, id);

        // 4) Glasrand
        Color rimCol = selected ? FColors.withAlpha(themePrimary, 230)
                                : FColors.withAlpha(themeGlassRim, 150);
        float rimW   = selected ? 2.2f : 1.6f;
        g2.setColor(rimCol);
        g2.setStroke(new BasicStroke(rimW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawOval(ix, iy, id, id);

        // 5) Glanzstreifen (oben links, geclippt)
        Shape savedClip = g2.getClip();
        g2.setClip(new Ellipse2D.Double(ix, iy, id, id));
        int gw = (int)(r * 0.52), gh = (int)(r * 0.46);
        GradientPaint shine = new GradientPaint(
            (float)(cx - r*0.38), (float)(cy - r*0.44),
            FColors.withAlpha(themeGlassHighlight, 105),
            (float)(cx - r*0.38 + gw), (float)(cy - r*0.44 + gh),
            new Color(255,255,255,0));
        g2.setPaint(shine);
        g2.fillOval((int)(cx-r*0.4), (int)(cy-r*0.48), gw, gh);
        // Reflexion
        g2.setColor(new Color(255,255,255,45));
        int sr = Math.max(2, ir/5);
        g2.fillOval((int)(cx-r*0.46)-sr/2, (int)(cy-r*0.5), sr, sr/2);
        g2.setClip(savedClip);

        // 6) Hover-Glow
        if (glowAlpha > 0.01) {
            for (int k = 1; k <= glowLayers; k++) {
                int ga = (int)(glowAlpha * 75 * (1.0 - (double)k/(glowLayers+1)));
                if (ga <= 0) continue;
                float extra = k * 2.2f;
                g2.setColor(FColors.withAlpha(themeGlassRim, ga));
                g2.setStroke(new BasicStroke(extra, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int gr = ir + (int)(extra*0.6);
                g2.drawOval((int)(cx-gr), (int)(cy-gr), gr*2, gr*2);
            }
        }

        // 7) Label
        if (r > 9) paintNodeLabel(g2, node, cx, cy, r, isInner);

        // 8) Expand/Collapse-Symbol auf inneren Knoten
        if (isInner) {
            paintExpandSymbol(g2, cx, cy, r, node.isExpanded());
        }
    }

    private void paintNodeLabel(Graphics2D g2, FMobileNode node,
                                 double cx, double cy, double r, boolean isInner) {
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION)
                       .deriveFont(Font.BOLD, Math.max(7f, Math.min(labelFontSize, (float)(r * 0.60))));
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        String name = node.getLabel();
        int nw = fm.stringWidth(name);

        // Textposition: Mitte (isInner) oder leicht nach oben (Blatt mit Wert darunter)
        float labelY = (float)(isInner || !showValues ?
            cy + fm.getAscent() / 2.0f - 1 :
            cy + fm.getAscent() / 2.0f - fm.getHeight() * 0.25f);

        g2.setColor(new Color(0,0,0,120));
        g2.drawString(name, (float)(cx - nw/2.0)+1, labelY+1);
        g2.setColor(new Color(255,255,255,210));
        g2.drawString(name, (float)(cx - nw/2.0), labelY);

        // Wert unter dem Label (nur bei Blättern wenn showValues)
        if (showValues && !isInner && r > 14) {
            String valStr = fmtVal(node.getValue());
            g2.setFont(f.deriveFont(Math.max(6f, (float)(r * 0.38))));
            FontMetrics vfm = g2.getFontMetrics();
            int vw = vfm.stringWidth(valStr);
            g2.setColor(new Color(255,255,255,145));
            g2.drawString(valStr, (float)(cx - vw/2.0), labelY + fm.getHeight() * 0.75f);
        }
    }

    private void paintExpandSymbol(Graphics2D g2, double cx, double cy, double r, boolean expanded) {
        // Kleines +/− Symbol unten rechts im Knoten
        int sx = (int)(cx + r * 0.55) - 5;
        int sy = (int)(cy + r * 0.52) - 5;
        int sw = 10;
        // Kreis
        g2.setColor(new Color(0x0A0C14));
        g2.fillOval(sx, sy, sw, sw);
        g2.setColor(FColors.withAlpha(themePrimary, 200));
        g2.setStroke(new BasicStroke(0.9f));
        g2.drawOval(sx, sy, sw, sw);
        // + oder −
        int mx = sx + sw/2, my = sy + sw/2;
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(mx-3, my, mx+3, my);
        if (!expanded) g2.drawLine(mx, my-3, mx, my+3);
    }

    // =========================================================
    //  Farb-Hilfen
    // =========================================================

    private Color paletteColor(FMobileNode node) {
        // Hash aus Label für konsistente Farbe
        int hash = Math.abs(node.getLabel().hashCode());
        return NODE_PALETTE[hash % NODE_PALETTE.length];
    }

    private String fmtVal(double v) {
        if (v == Math.floor(v) && !Double.isInfinite(v)) return String.valueOf((long)v);
        return String.format("%.1f", v);
    }

    // =========================================================
    //  Theme
    // =========================================================

    private void syncTheme(FTheme t) {
        backgroundColor     = t.getBackground();
        themePrimary        = t.getPrimary();
        themeAccent         = t.getAccent();
        themeText           = t.getText();
        themeTextMuted      = t.getTextMuted();
        themeGlassRim       = t.getGlassRim();
        themeGlassBody      = t.getGlassBody();
        themeGlassHighlight = t.getGlassHighlight();
        repaint();
    }

    @Override public void addNotify() {
        super.addNotify();
        FTheme theme = FTheme.getInstance();
        theme.addThemeListener(themeListener);
        syncTheme(theme);
        computeLayout();
        animTimer.start();
    }

    @Override public void removeNotify() {
        super.removeNotify();
        FTheme.getInstance().removeThemeListener(themeListener);
        animTimer.stop();
    }

    /** Für Headless-Tests. */
    public void syncThemeForTest() { syncTheme(FTheme.getInstance()); }

    /** Lässt den Timer N Ticks laufen. */
    public void advanceForTest(int n) { for (int i = 0; i < n; i++) tick(); }

    /** Simuliert einen Toggle-Klick auf den gegebenen Knoten. */
    public void toggleForTest(FMobileNode node) {
        if (node == null || node.isLeaf()) return;
        handleClick((int)getWidth()/2, (int)getHeight()/2, 1);
    }

    // =========================================================
    //  Listener
    // =========================================================

    public void addMobileTreeListener(FMobileTreeListener l)    { if (l!=null) listeners.add(l); }
    public void removeMobileTreeListener(FMobileTreeListener l) { listeners.remove(l); }

    public FMobileNode getSelectedNode() { return selectedNode; }

    // =========================================================
    //  JavaBean-Properties
    // =========================================================

    public Color  getBackgroundColor()                { return backgroundColor; }
    public void   setBackgroundColor(Color c)         { backgroundColor=c; repaint(); }

    public Color  getAnchorColor()                    { return anchorColor; }
    public void   setAnchorColor(Color c)             { anchorColor=c; repaint(); }

    public Color  getBeamColor()                      { return beamColor; }
    public void   setBeamColor(Color c)               { beamColor=c; repaint(); }

    public Color  getBeamRimColor()                   { return beamRimColor; }
    public void   setBeamRimColor(Color c)            { beamRimColor=c; repaint(); }

    public float  getThreadWidth()                    { return threadWidth; }
    public void   setThreadWidth(float w)             { threadWidth=w; repaint(); }

    public Color  getThreadColor()                    { return threadColor; }
    public void   setThreadColor(Color c)             { threadColor=c; repaint(); }

    public int    getLeafRadius()                     { return leafRadius; }
    public void   setLeafRadius(int r)                { leafRadius=Math.max(6,r); rebuildStates(); }

    public int    getInnerRadius()                    { return innerRadius; }
    public void   setInnerRadius(int r)               { innerRadius=Math.max(8,r); rebuildStates(); }

    public int    getBeamThickness()                  { return beamThickness; }
    public void   setBeamThickness(int t)             { beamThickness=Math.max(3,t); repaint(); }

    public double getBeamLengthScale()                { return beamLengthScale; }
    public void   setBeamLengthScale(double s)        { beamLengthScale=s; rebuildStates(); }

    public int    getLevelSpacing()                   { return levelSpacing; }
    public void   setLevelSpacing(int s)              { levelSpacing=Math.max(40,s); rebuildStates(); }

    public int    getMaxBeamHalf()                    { return maxBeamHalf; }
    public void   setMaxBeamHalf(int m)               { maxBeamHalf=Math.max(minBeamHalf+1,m); rebuildStates(); }

    public int    getMinBeamHalf()                    { return minBeamHalf; }
    public void   setMinBeamHalf(int m)               { minBeamHalf=Math.max(10,m); rebuildStates(); }

    public double getTorsionStiffness()               { return torsionStiffness; }
    public void   setTorsionStiffness(double k)       { torsionStiffness=Math.max(0.001,k); }

    public double getTorsionDamping()                 { return torsionDamping; }
    public void   setTorsionDamping(double d)         { torsionDamping=Math.max(0.5,Math.min(0.99,d)); }

    public double getExpandImpulse()                  { return expandImpulse; }
    public void   setExpandImpulse(double i)          { expandImpulse=i; }

    public int    getGlowLayers()                     { return glowLayers; }
    public void   setGlowLayers(int n)                { glowLayers=Math.max(1,n); repaint(); }

    public float  getLabelFontSize()                  { return labelFontSize; }
    public void   setLabelFontSize(float s)           { labelFontSize=s; repaint(); }

    public boolean isShowValues()                     { return showValues; }
    public void    setShowValues(boolean b)           { showValues=b; repaint(); }

    public boolean isCurvedThreads()                  { return curvedThreads; }
    public void    setCurvedThreads(boolean b)        { curvedThreads=b; repaint(); }
}
