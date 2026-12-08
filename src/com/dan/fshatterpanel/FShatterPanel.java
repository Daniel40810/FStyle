package com.dan.fshatterpanel;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * <b>FShatterPanel</b> &ndash; Panel im ReagenzglasBar-Glasstil, das beim
 * Umschalten in Glasscherben zerspringt.
 *
 * <p>Das Panel verwaltet mehrere Inhalte wie ein {@link CardLayout}
 * ({@link #addContent(String, Component)} / {@link #showContent(String)}).
 * Beim Wechsel passiert je nach {@link FShatterTransition}:</p>
 *
 * <ul>
 *   <li><b>Zerspringen:</b> Der alte Inhalt wird in Voronoi-Scherben zerlegt,
 *       die mit Rotation und Gravitation wegfliegen und den neuen Inhalt
 *       freigeben. Scherben nahe am Einschlagpunkt bekommen mehr Energie.</li>
 *   <li><b>Heilen:</b> Der neue Inhalt setzt sich aus Scherben zusammen, die von
 *       aussen hereinfliegen und per Sprungfeder mit leichtem Ueberschwingen
 *       einrasten.</li>
 * </ul>
 *
 * <p>Der Einschlagpunkt ist die aktuelle Mausposition; liegt sie ausserhalb des
 * Panels (oder wurde programmatisch umgeschaltet), bricht es aus der Mitte.
 * Mit {@link #setImpactPoint(Point)} laesst sich das ueberschreiben.</p>
 *
 * <p><b>Technik:</b> Vor dem Wechsel werden alter und neuer Inhalt in je ein
 * {@link BufferedImage} gerendert. Waehrend der Animation wird der echte
 * Inhalt unsichtbar geschaltet und ausschliesslich das Scherbenbild gemalt
 * &ndash; so kann kein opakes Kind das Overlay uebermalen. Am Ende wird der
 * Inhalt wieder live geschaltet.</p>
 *
 * <p>Alles laeuft ueber <b>einen</b> 16&nbsp;ms-{@link Timer}, der nur waehrend
 * eines Uebergangs laeuft.</p>
 *
 * <pre>
 * FShatterPanel p = new FShatterPanel();
 * p.addContent("uebersicht", uebersichtsPanel);
 * p.addContent("details", detailPanel);
 * p.setTransition(FShatterTransition.SHATTER_AND_HEAL);
 * p.showContent("details");
 * </pre>
 *
 * @author com.dan
 */
public class FShatterPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    // =========================================================================
    //  Inhalte
    // =========================================================================
    private final CardLayout cards = new CardLayout();
    private final JPanel contentHost = new JPanel(cards);
    private final Map<String, Component> contents = new LinkedHashMap<String, Component>();
    private String currentName;

    // =========================================================================
    //  Konfiguration
    // =========================================================================
    private FShatterTransition transition = FShatterTransition.SHATTER_AND_HEAL;
    private final FVoronoiShatter voronoi = new FVoronoiShatter();

    private boolean animated = true;

    /** Beschleunigung nach unten in Pixel/Frame^2. */
    private float gravity = 0.55f;
    /** Geschwindigkeitsdaempfung pro Frame. */
    private float drag = 0.988f;
    /** Alpha-Abbau der wegfliegenden Scherben pro Frame. */
    private float fadeSpeed = 0.020f;
    /** Grundgeschwindigkeit direkt am Einschlag in Pixel/Frame. */
    private float impactSpeed = 9.0f;
    /** Zusaetzlicher Aufwaerts-Impuls, damit die Scherben nicht nur fallen. */
    private float impactLift = 2.4f;
    /** Maximale Winkelgeschwindigkeit in Bogenmass pro Frame. */
    private float spin = 0.22f;

    /** Federhaerte beim Heilen. */
    private float springStiffness = 0.16f;
    /** Federdaempfung beim Heilen; kleiner = mehr Ueberschwingen. */
    private float springDamping = 0.78f;
    /** Startabstand beim Heilen als Anteil der Panel-Diagonale. */
    private float healSpread = 0.75f;
    /** Maximale Startdrehung beim Heilen in Bogenmass. */
    private float healSpin = 0.9f;
    /** Alpha-Zuwachs pro Frame beim Heilen. */
    private float healAppear = 0.10f;

    /** Kantenfarbe oben (Tuerkis) &ndash; ReagenzglasBar-Identitaet. */
    private Color edgeColorTop = new Color(0x00, 0xB5, 0xAD);
    /** Kantenfarbe unten (Weinrot). */
    private Color edgeColorBottom = new Color(0x8B, 0x00, 0x24);
    /** Strichstaerke der Bruchkante. */
    private float edgeWidth = 1.2f;
    /** Deckkraft des Glasglanzes auf jeder Scherbe (0&ndash;255). */
    private int sheenAlpha = 34;

    // =========================================================================
    //  Animationszustand
    // =========================================================================
    private FShatterPhase phase = FShatterPhase.IDLE;
    private List<FShatterFragment> fragments = new ArrayList<FShatterFragment>();
    private BufferedImage snapshotOld;
    private BufferedImage snapshotNew;
    /** Bild, aus dem die aktuell fliegenden Scherben geschnitten sind. */
    private BufferedImage activeImage;
    private boolean pendingHeal;
    private Point impactPoint;
    private Point explicitImpact;

    private final Random rnd = new Random();
    private final Timer animTimer;
    private final List<FShatterListener> listeners = new ArrayList<FShatterListener>();

    // =========================================================================
    //  Konstruktoren
    // =========================================================================

    public FShatterPanel() {
        super(new BorderLayout());
        setOpaque(false);
        contentHost.setOpaque(false);
        super.add(contentHost, BorderLayout.CENTER);

        animTimer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
        animTimer.setRepeats(true);
    }

    public FShatterPanel(FShatterTransition transition) {
        this();
        setTransition(transition);
    }

    // =========================================================================
    //  Inhalte verwalten
    // =========================================================================

    /**
     * Fuegt einen Inhalt unter einem Namen hinzu. Der erste hinzugefuegte
     * Inhalt ist sofort sichtbar.
     */
    public void addContent(String name, Component content) {
        if (name == null || content == null) {
            return;
        }
        contents.put(name, content);
        contentHost.add(content, name);
        if (currentName == null) {
            currentName = name;
            cards.show(contentHost, name);
        }
        revalidate();
        repaint();
    }

    /**
     * Umgeleitet: alles, was von aussen (oder vom NetBeans-GUI-Builder) in das
     * Panel gelegt wird, landet als Inhalt im CardLayout &ndash; nicht als
     * direktes Kind neben dem Scherben-Overlay.
     */
    @Override
    protected void addImpl(Component comp, Object constraints, int index) {
        if (contentHost == null || comp == contentHost) {
            super.addImpl(comp, constraints, index);
            return;
        }
        String name = (constraints instanceof String)
                ? (String) constraints
                : "content" + contents.size();
        addContent(name, comp);
    }

    /** Entfernt einen Inhalt. */
    public void removeContent(String name) {
        Component c = contents.remove(name);
        if (c != null) {
            contentHost.remove(c);
            if (name.equals(currentName)) {
                currentName = contents.isEmpty() ? null : contents.keySet().iterator().next();
                if (currentName != null) {
                    cards.show(contentHost, currentName);
                }
            }
            revalidate();
            repaint();
        }
    }

    /** Namen aller Inhalte in Einfuegereihenfolge. */
    public List<String> getContentNames() {
        return new ArrayList<String>(contents.keySet());
    }

    /** Name des aktuell sichtbaren Inhalts, ggf. {@code null}. */
    public String getVisibleContentName() { return currentName; }

    /** Der aktuell sichtbare Inhalt, ggf. {@code null}. */
    public Component getVisibleContent() {
        return currentName == null ? null : contents.get(currentName);
    }

    /**
     * Schaltet auf einen Inhalt um &ndash; mit Uebergang, sofern moeglich.
     * Ist bereits ein Uebergang aktiv, wird dieser sofort abgeschlossen.
     */
    public void showContent(String name) {
        if (name == null || !contents.containsKey(name) || name.equals(currentName)) {
            return;
        }
        if (phase != FShatterPhase.IDLE) {
            finishTransition();
        }
        if (!animated || !isShowing()
                || contentHost.getWidth() <= 4 || contentHost.getHeight() <= 4) {
            showContentImmediately(name);
            return;
        }
        startTransition(name);
    }

    /** Schaltet auf den Inhalt der Komponente um. */
    public void showContent(Component content) {
        for (Map.Entry<String, Component> e : contents.entrySet()) {
            if (e.getValue() == content) {
                showContent(e.getKey());
                return;
            }
        }
    }

    /** Schaltet ohne jede Animation um. */
    public void showContentImmediately(String name) {
        if (name == null || !contents.containsKey(name)) {
            return;
        }
        String from = currentName;
        currentName = name;
        cards.show(contentHost, name);
        contentHost.setVisible(true);
        repaint();
        fireStarted(from, name);
        fireFinished(name);
    }

    /** {@code true}, solange Scherben fliegen. */
    public boolean isTransitioning() { return phase != FShatterPhase.IDLE; }

    /** Aktuelle Animationsphase. */
    public FShatterPhase getPhase() { return phase; }

    // =========================================================================
    //  Uebergang
    // =========================================================================

    private void startTransition(String toName) {
        Component from = getVisibleContent();
        Component to = contents.get(toName);

        snapshotOld = snapshot(from);

        String fromName = currentName;
        currentName = toName;
        cards.show(contentHost, toName);
        contentHost.doLayout();
        snapshotNew = snapshot(to);

        if (snapshotOld == null && snapshotNew == null) {
            contentHost.setVisible(true);
            repaint();
            fireStarted(fromName, toName);
            fireFinished(toName);
            return;
        }

        impactPoint = resolveImpactPoint();
        contentHost.setVisible(false);
        fireStarted(fromName, toName);

        switch (transition) {
            case SHATTER_OUT:
                pendingHeal = false;
                beginShatter(snapshotOld != null ? snapshotOld : snapshotNew);
                break;
            case HEAL_IN:
                pendingHeal = false;
                beginHeal(snapshotNew != null ? snapshotNew : snapshotOld);
                break;
            case SHATTER_AND_HEAL:
            default:
                if (snapshotOld != null) {
                    pendingHeal = true;
                    beginShatter(snapshotOld);
                } else {
                    pendingHeal = false;
                    beginHeal(snapshotNew);
                }
                break;
        }

        if (fragments.isEmpty()) {
            finishTransition();
            return;
        }
        if (!animTimer.isRunning()) {
            animTimer.start();
        }
        repaint();
    }

    private void beginShatter(BufferedImage image) {
        activeImage = image;
        fragments = buildFragments();

        float ix = impactPoint.x;
        float iy = impactPoint.y;
        float diag = (float) Math.hypot(contentHost.getWidth(), contentHost.getHeight());
        float falloffScale = Math.max(1f, diag * 0.32f);

        for (int i = 0; i < fragments.size(); i++) {
            FShatterFragment f = fragments.get(i);
            float ddx = f.cx - ix;
            float ddy = f.cy - iy;
            float dist = (float) Math.max(1.0, Math.hypot(ddx, ddy));

            // Nahe am Einschlag = viel Energie, weiter weg = deutlich weniger.
            float falloff = 1f / (1f + dist / falloffScale);
            float speed = impactSpeed * (0.35f + 1.15f * falloff)
                    * (0.70f + rnd.nextFloat() * 0.60f);

            f.vx = ddx / dist * speed;
            f.vy = ddy / dist * speed - impactLift * (0.4f + falloff);
            f.angularVelocity = (rnd.nextFloat() - 0.5f) * 2f * spin * (0.35f + falloff);
            f.alpha = 1f;
            f.scale = 1f;
            f.dx = 0f;
            f.dy = 0f;
            f.angle = 0f;
        }
        phase = FShatterPhase.SHATTERING;
    }

    private void beginHeal(BufferedImage image) {
        activeImage = image;
        fragments = buildFragments();

        float ix = impactPoint.x;
        float iy = impactPoint.y;
        float diag = (float) Math.hypot(contentHost.getWidth(), contentHost.getHeight());

        for (int i = 0; i < fragments.size(); i++) {
            FShatterFragment f = fragments.get(i);
            float ddx = f.cx - ix;
            float ddy = f.cy - iy;
            float dist = (float) Math.max(1.0, Math.hypot(ddx, ddy));

            // Weiter aussen liegende Scherben starten weiter weg.
            float spread = diag * healSpread
                    * (0.35f + 0.65f * Math.min(1f, dist / Math.max(1f, diag * 0.5f)))
                    * (0.75f + rnd.nextFloat() * 0.50f);

            f.dx = ddx / dist * spread;
            f.dy = ddy / dist * spread;
            f.vx = 0f;
            f.vy = 0f;
            f.angle = (rnd.nextFloat() - 0.5f) * 2f * healSpin;
            f.angularVelocity = 0f;
            f.alpha = 0f;
            f.scale = 0.72f + rnd.nextFloat() * 0.22f;
        }
        phase = FShatterPhase.HEALING;
    }

    private List<FShatterFragment> buildFragments() {
        return voronoi.shatter(contentHost.getWidth(), contentHost.getHeight(),
                impactPoint.x, impactPoint.y);
    }

    private void tick() {
        boolean active = false;

        if (phase == FShatterPhase.SHATTERING) {
            for (int i = 0; i < fragments.size(); i++) {
                active |= fragments.get(i).updateShatter(gravity, drag, fadeSpeed);
            }
            if (!active) {
                shatterFinished();
            }
        } else if (phase == FShatterPhase.HEALING) {
            for (int i = 0; i < fragments.size(); i++) {
                active |= fragments.get(i).updateHeal(springStiffness, springDamping, healAppear);
            }
            if (!active) {
                finishTransition();
            }
        } else {
            finishTransition();
        }
        repaint();
    }

    private void shatterFinished() {
        if (pendingHeal && snapshotNew != null) {
            pendingHeal = false;
            beginHeal(snapshotNew);
            if (fragments.isEmpty()) {
                finishTransition();
            }
        } else {
            finishTransition();
        }
    }

    /** Bricht einen laufenden Uebergang ab und schaltet den Inhalt sofort live. */
    public void finishTransition() {
        phase = FShatterPhase.IDLE;
        pendingHeal = false;
        if (animTimer.isRunning()) {
            animTimer.stop();
        }
        fragments = new ArrayList<FShatterFragment>();
        activeImage = null;
        snapshotOld = null;
        snapshotNew = null;
        contentHost.setVisible(true);
        revalidate();
        repaint();
        fireFinished(currentName);
    }

    // =========================================================================
    //  Schnappschuss und Einschlagpunkt
    // =========================================================================

    private BufferedImage snapshot(Component c) {
        int w = contentHost.getWidth();
        int h = contentHost.getHeight();
        if (c == null || w <= 0 || h <= 0) {
            return null;
        }
        if (c.getWidth() != w || c.getHeight() != h) {
            c.setBounds(0, 0, w, h);
        }
        layoutDeep(c);

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            c.paint(g);
        } finally {
            g.dispose();
        }
        return img;
    }

    /** Layoutet einen Teilbaum, damit auch nie gezeigte Karten sauber aussehen. */
    private static void layoutDeep(Component c) {
        if (!(c instanceof Container)) {
            return;
        }
        Container ct = (Container) c;
        ct.doLayout();
        Component[] children = ct.getComponents();
        for (int i = 0; i < children.length; i++) {
            layoutDeep(children[i]);
        }
    }

    /** Mausposition, sonst Panelmitte &ndash; oder der explizit gesetzte Punkt. */
    private Point resolveImpactPoint() {
        int w = contentHost.getWidth();
        int h = contentHost.getHeight();
        if (explicitImpact != null) {
            return new Point(explicitImpact);
        }
        if (!GraphicsEnvironment.isHeadless() && isShowing()) {
            try {
                PointerInfo pi = MouseInfo.getPointerInfo();
                if (pi != null) {
                    Point p = pi.getLocation();
                    SwingUtilities.convertPointFromScreen(p, contentHost);
                    if (p.x >= 0 && p.y >= 0 && p.x <= w && p.y <= h) {
                        return p;
                    }
                }
            } catch (RuntimeException ignore) {
                // Headless- oder Sicherheits-Einschraenkungen: Mitte verwenden.
            }
        }
        return new Point(w / 2, h / 2);
    }

    // =========================================================================
    //  Painting
    // =========================================================================

    @Override
    protected void paintChildren(Graphics g) {
        super.paintChildren(g);   // waehrend des Uebergangs ist contentHost unsichtbar

        if (phase == FShatterPhase.IDLE || activeImage == null || fragments.isEmpty()) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.translate(contentHost.getX(), contentHost.getY());

            // Beim reinen Zerspringen liegt der neue Inhalt bereits darunter.
            if (phase == FShatterPhase.SHATTERING
                    && transition == FShatterTransition.SHATTER_OUT
                    && snapshotNew != null) {
                g2.drawImage(snapshotNew, 0, 0, null);
            }

            for (int i = 0; i < fragments.size(); i++) {
                paintFragment(g2, fragments.get(i));
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintFragment(Graphics2D g2, FShatterFragment f) {
        if (f.alpha <= 0.01f || f.scale <= 0.01f) {
            return;
        }
        Graphics2D fg = (Graphics2D) g2.create();
        try {
            fg.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, f.alpha))));

            fg.translate(f.cx + f.dx, f.cy + f.dy);
            fg.rotate(f.angle);
            fg.scale(f.scale, f.scale);
            fg.translate(-f.cx, -f.cy);

            fg.clip(f.shape);
            fg.drawImage(activeImage, 0, 0, null);

            // Glasglanz: diagonaler Schimmer ueber der Scherbe.
            if (sheenAlpha > 0) {
                float x1 = (float) f.bounds.getMinX();
                float y1 = (float) f.bounds.getMinY();
                float x2 = (float) f.bounds.getMaxX();
                float y2 = (float) f.bounds.getMaxY();
                if (x2 - x1 > 0.5f || y2 - y1 > 0.5f) {
                    fg.setPaint(new GradientPaint(
                            x1, y1, new Color(255, 255, 255, sheenAlpha),
                            x2, y2, new Color(255, 255, 255, 0)));
                    fg.fill(f.shape);
                }
            }

            // Bruchkante im Weinrot->Tuerkis-Verlauf.
            if (edgeWidth > 0f) {
                fg.setStroke(new BasicStroke(edgeWidth));
                fg.setPaint(new GradientPaint(
                        (float) f.bounds.getMinX(), (float) f.bounds.getMinY(), edgeColorTop,
                        (float) f.bounds.getMaxX(), (float) f.bounds.getMaxY(), edgeColorBottom));
                fg.draw(f.shape);
            }
        } finally {
            fg.dispose();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(160, d.width), Math.max(120, d.height));
    }

    // =========================================================================
    //  Listener
    // =========================================================================

    public void addShatterListener(FShatterListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeShatterListener(FShatterListener l) {
        listeners.remove(l);
    }

    private void fireStarted(String fromName, String toName) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).transitionStarted(this, fromName, toName);
        }
    }

    private void fireFinished(String name) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).transitionFinished(this, name);
        }
    }

    // =========================================================================
    //  JavaBean-Properties
    // =========================================================================

    public FShatterTransition getTransition() { return transition; }
    public void setTransition(FShatterTransition t) {
        FShatterTransition old = this.transition;
        this.transition = (t == null) ? FShatterTransition.SHATTER_AND_HEAL : t;
        firePropertyChange("transition", old, this.transition);
    }

    public FShatterPattern getPattern() { return voronoi.getPattern(); }
    public void setPattern(FShatterPattern p) {
        FShatterPattern old = voronoi.getPattern();
        voronoi.setPattern(p);
        firePropertyChange("pattern", old, voronoi.getPattern());
    }

    public int getShardCount() { return voronoi.getShardCount(); }
    public void setShardCount(int n) {
        int old = voronoi.getShardCount();
        voronoi.setShardCount(n);
        firePropertyChange("shardCount", old, voronoi.getShardCount());
    }

    public long getRandomSeed() { return voronoi.getRandomSeed(); }
    /** {@code 0} = bei jedem Bruch ein neues Muster, sonst reproduzierbar. */
    public void setRandomSeed(long seed) { voronoi.setRandomSeed(seed); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (!b && phase != FShatterPhase.IDLE) {
            finishTransition();
        }
    }

    public float getGravity() { return gravity; }
    public void setGravity(float v) { this.gravity = v; }

    public float getDrag() { return drag; }
    public void setDrag(float v) { this.drag = Math.max(0.90f, Math.min(1f, v)); }

    public float getFadeSpeed() { return fadeSpeed; }
    public void setFadeSpeed(float v) { this.fadeSpeed = Math.max(0.002f, Math.min(0.2f, v)); }

    public float getImpactSpeed() { return impactSpeed; }
    public void setImpactSpeed(float v) { this.impactSpeed = Math.max(0f, v); }

    public float getImpactLift() { return impactLift; }
    public void setImpactLift(float v) { this.impactLift = v; }

    public float getSpin() { return spin; }
    public void setSpin(float v) { this.spin = Math.max(0f, v); }

    public float getSpringStiffness() { return springStiffness; }
    public void setSpringStiffness(float v) {
        this.springStiffness = Math.max(0.02f, Math.min(0.50f, v));
    }

    public float getSpringDamping() { return springDamping; }
    public void setSpringDamping(float v) {
        this.springDamping = Math.max(0.50f, Math.min(0.98f, v));
    }

    public float getHealSpread() { return healSpread; }
    public void setHealSpread(float v) { this.healSpread = Math.max(0f, Math.min(3f, v)); }

    public float getHealSpin() { return healSpin; }
    public void setHealSpin(float v) { this.healSpin = Math.max(0f, v); }

    public float getHealAppear() { return healAppear; }
    public void setHealAppear(float v) { this.healAppear = Math.max(0.01f, Math.min(1f, v)); }

    public Color getEdgeColorTop() { return edgeColorTop; }
    public void setEdgeColorTop(Color c) { if (c != null) { this.edgeColorTop = c; repaint(); } }

    public Color getEdgeColorBottom() { return edgeColorBottom; }
    public void setEdgeColorBottom(Color c) {
        if (c != null) { this.edgeColorBottom = c; repaint(); }
    }

    public float getEdgeWidth() { return edgeWidth; }
    public void setEdgeWidth(float v) { this.edgeWidth = Math.max(0f, v); repaint(); }

    public int getSheenAlpha() { return sheenAlpha; }
    public void setSheenAlpha(int a) {
        this.sheenAlpha = Math.max(0, Math.min(255, a));
        repaint();
    }

    /** Fester Einschlagpunkt; {@code null} = Mausposition, sonst Mitte. */
    public Point getImpactPoint() { return explicitImpact; }
    public void setImpactPoint(Point p) {
        this.explicitImpact = (p == null) ? null : new Point(p);
    }

    /** Zugriff auf die Zerlegung, z.&nbsp;B. fuer eigene Muster-Experimente. */
    public FVoronoiShatter getVoronoiShatter() { return voronoi; }

    /** Das Panel, in dem die Inhalte liegen (CardLayout). */
    public JPanel getContentHost() { return contentHost; }
}
