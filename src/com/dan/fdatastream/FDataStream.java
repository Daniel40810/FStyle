package com.dan.fdatastream;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.TableModel;

/**
 * Kapsel-Tabelle im F-Stil — eine verspielte Alternative zu {@code JTable}.
 *
 * <p>Jeder Datensatz ist eine Glaskapsel statt einer Gitterzeile. Statt Zellen
 * mit Rahmen gibt es {@link FLane}s, die den Wert als Text, Zahl, Liquid-Säule,
 * Sparkline, Badge oder Icon zeigen.</p>
 *
 * <h3>Animationen</h3>
 * <ul>
 *   <li><b>Spring-Sort</b> — beim Sortieren fliegen die Kapseln mit Federphysik
 *       und Overshoot auf ihre neue Position.</li>
 *   <li><b>Morph-Expand</b> — ein Klick klappt einen Detailbereich auf; die
 *       Nachbarn weichen federnd aus.</li>
 *   <li><b>Ink-Dissolve</b> — herausgefilterte Kapseln zerfallen in aufsteigende
 *       Partikel.</li>
 *   <li><b>Liquid-Säulen</b> — Werte steigen animiert, mit Wellenkamm.</li>
 *   <li><b>Hover-Sweep</b> — ein Lichtstreif wandert einmal über die Kapsel.</li>
 *   <li><b>Orbit-Ring</b> — die selektierte Kapsel bekommt einen rotierenden
 *       Ring am Statuspunkt.</li>
 *   <li><b>Puls</b> — geänderte Werte leuchten kurz auf.</li>
 *   <li><b>Stagger-Auftritt</b> — neue Kapseln blenden versetzt von unten ein.</li>
 * </ul>
 *
 * <h3>Bestehende JTable übernehmen</h3>
 * <pre>
 * FDataStream stream = new FDataStream();
 * stream.setTableModel(meineTabelle.getModel());   // Lanes werden abgeleitet
 * FScrollPane sp = new FScrollPane(stream);
 * </pre>
 *
 * <p>Ein einziger 16&nbsp;ms-{@link Timer} treibt alle Animationen und stoppt,
 * sobald nichts mehr in Bewegung ist.</p>
 *
 * @author com.dan
 * @see FDataStreamModel
 * @see FTableModelAdapter
 * @see FDataStreamStyler
 */
public class FDataStream extends JComponent implements Scrollable {

    private static final long serialVersionUID = 1L;

    // ------------------------------------------------------------- Daten

    private FDataStreamModel model;
    private FTableModelAdapter ownedAdapter;
    private final List<FLane> lanes = new ArrayList<FLane>();
    private boolean autoCreateLanes = true;

    private FCapsuleRenderer renderer = new FDefaultCapsuleRenderer();
    private final FCapsuleAnimator animator = new FCapsuleAnimator();
    private FDetailProvider detailProvider;
    private FStatusProvider statusProvider;

    // ---------------------------------------------------------- Geometrie

    private FDataStreamVariant variant = FDataStreamVariant.GLASS;
    private int rowHeight   = 34;
    private int rowGap      = 8;
    private int arc         = 999;
    private int padX        = 14;
    private int laneGap     = 12;
    private int statusWidth = 22;
    private int chevronWidth = 20;
    private int detailHeight = 108;
    private int headerHeight = 26;
    private boolean headerVisible = true;

    // ------------------------------------------------------------ Farben

    private Color bodyColor;
    private Color rimColor;
    private Color shadowColor;
    private Color textColor;
    private Color mutedColor;
    private Color primaryColor;
    private Color accentColor;
    private Color shineColor;
    private Color backgroundColor;

    private Font  valueFont;
    private Font  headerFont;
    private Font  smallFont;

    // ---------------------------------------------------------- Zustand

    private int[] viewRows = new int[0];
    private int   sortLane = -1;
    private boolean sortAscending = true;
    private String filterText = "";

    private int selectedRow = -1;   // Model-Index
    private int expandedRow = -1;   // Model-Index
    private int hoverView   = -1;
    private int hoverHeaderLane = -1;

    private int contentHeight = 0;
    private double orbitAngle = 0d;
    private boolean animated = true;

    private Timer timer;
    private final FCellContext ctx = new FCellContext();
    private final List<ActionListener> actionListeners = new ArrayList<ActionListener>();

    private final FDataStreamModelListener modelListener = new FDataStreamModelListener() {
        @Override public void rowsChanged(FDataStreamModel m) {
            rebuild();
        }
        @Override public void valueChanged(FDataStreamModel m, int row, int column) {
            pulseRow(row);
        }
    };

    // ------------------------------------------------------- Konstruktor

    /** Palette-tauglicher no-arg Konstruktor. */
    public FDataStream() {
        setOpaque(false);
        setFocusable(true);
        applyThemeDefaults();
        applyVariantGeometry();
        installMouse();
        installKeys();
        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
        setModel(new DefaultFDataStreamModel());
    }

    /** Bequem: direkt mit Model. */
    public FDataStream(FDataStreamModel model) {
        this();
        setModel(model);
    }

    private void applyThemeDefaults() {
        FTheme t = FTheme.getInstance();
        backgroundColor = t.getBackground();
        bodyColor    = t.getSurface();
        rimColor     = t.getGlassRim();
        shadowColor  = t.getShadow();
        textColor    = t.getText();
        mutedColor   = t.getTextMuted();
        primaryColor = t.getPrimary();
        accentColor  = t.getAccent();
        shineColor   = t.getGlassHighlight();
        valueFont    = t.getFont(FFontRole.BODY);
        headerFont   = t.getFont(FFontRole.CAPTION);
        smallFont    = t.getFont(FFontRole.CAPTION);
    }

    private void applyVariantGeometry() {
        rowHeight = variant.rowHeight;
        rowGap    = variant.rowGap;
        arc       = variant.arc;
    }

    // ------------------------------------------------------------- Model

    /** Das aktuelle Datenmodell. */
    public FDataStreamModel getModel() { return model; }

    /** Setzt das Datenmodell und baut das Layout neu auf. */
    public final void setModel(FDataStreamModel model) {
        FDataStreamModel old = this.model;
        if (old != null) old.removeModelListener(modelListener);
        if (ownedAdapter != null && ownedAdapter != model) {
            ownedAdapter.dispose();
            ownedAdapter = null;
        }
        this.model = (model == null) ? new DefaultFDataStreamModel() : model;
        this.model.addModelListener(modelListener);
        animator.clear();
        selectedRow = -1;
        expandedRow = -1;
        if (autoCreateLanes && lanes.isEmpty()) createDefaultLanes();
        rebuild();
        firePropertyChange("model", old, this.model);
    }

    /**
     * Hängt ein bestehendes {@link TableModel} an — inklusive automatisch
     * abgeleiteter {@link FLane}s (Zahlen werden zu Liquid-Säulen usw.).
     */
    public void setTableModel(TableModel tableModel) {
        if (tableModel == null) {
            setModel(new DefaultFDataStreamModel());
            return;
        }
        FTableModelAdapter adapter = new FTableModelAdapter(tableModel);
        if (autoCreateLanes) {
            lanes.clear();
            FLane[] derived = adapter.createLanes();
            for (int i = 0; i < derived.length; i++) lanes.add(derived[i]);
        }
        setModel(adapter);
        ownedAdapter = adapter;
    }

    /** Legt für jede Modellspalte eine Text-Lane an. */
    protected void createDefaultLanes() {
        lanes.clear();
        if (model == null) return;
        for (int c = 0; c < model.getColumnCount(); c++) {
            lanes.add(new FLane(model.getColumnName(c), c, FLaneType.TEXT));
        }
    }

    /** Ob beim Modellwechsel automatisch Lanes erzeugt werden. */
    public boolean isAutoCreateLanes() { return autoCreateLanes; }
    public void setAutoCreateLanes(boolean b) { this.autoCreateLanes = b; }

    // -------------------------------------------------------------- Lanes

    /** Alle Lanes in Anzeigereihenfolge (live-Liste, nicht sortieren). */
    public List<FLane> getLanes() { return Collections.unmodifiableList(lanes); }

    /** Ersetzt alle Lanes. */
    public void setLanes(FLane... newLanes) {
        lanes.clear();
        if (newLanes != null) {
            for (int i = 0; i < newLanes.length; i++) {
                if (newLanes[i] != null) lanes.add(newLanes[i]);
            }
        }
        rebuild();
    }

    /** Hängt eine Lane an. */
    public void addLane(FLane lane) {
        if (lane == null) return;
        lanes.add(lane);
        rebuild();
    }

    /** Entfernt alle Lanes. */
    public void clearLanes() {
        lanes.clear();
        rebuild();
    }

    /** Anzahl sichtbarer Lanes. */
    public int getVisibleLaneCount() {
        int n = 0;
        for (int i = 0; i < lanes.size(); i++) if (lanes.get(i).isVisible()) n++;
        return n;
    }

    // ------------------------------------------------------- Sort/Filter

    /** Index der Sortier-Lane, -1 = unsortiert. */
    public int getSortLane() { return sortLane; }

    /** Sortiert nach der Lane mit diesem Index (Spring-Animation). */
    public void setSortLane(int laneIndex) {
        this.sortLane = laneIndex;
        rebuild();
    }

    public boolean isSortAscending() { return sortAscending; }

    public void setSortAscending(boolean asc) {
        this.sortAscending = asc;
        rebuild();
    }

    /** Sortiert nach Lane; erneuter Aufruf derselben Lane dreht die Richtung. */
    public void toggleSort(int laneIndex) {
        if (laneIndex == sortLane) {
            sortAscending = !sortAscending;
        } else {
            sortLane = laneIndex;
            sortAscending = true;
        }
        rebuild();
    }

    /** Aktueller Filtertext (leer = alles sichtbar). */
    public String getFilterText() { return filterText; }

    /** Setzt den Filter — nicht passende Kapseln zerfallen in Partikel. */
    public void setFilterText(String filterText) {
        String old = this.filterText;
        this.filterText = (filterText == null) ? "" : filterText;
        rebuild();
        firePropertyChange("filterText", old, this.filterText);
    }

    // ---------------------------------------------------------- Selektion

    /** Selektierte Zeile als Model-Index, -1 = keine. */
    public int getSelectedRow() { return selectedRow; }

    public void setSelectedRow(int modelRow) {
        int old = selectedRow;
        selectedRow = modelRow;
        if (old != modelRow) {
            firePropertyChange("selectedRow", old, modelRow);
            fireActionPerformed("selection");
        }
        ensureRunning();
        repaint();
    }

    /** Aufgeklappte Zeile als Model-Index, -1 = keine. */
    public int getExpandedRow() { return expandedRow; }

    /** Klappt eine Zeile auf (oder -1 zum Schließen) — mit Morph-Animation. */
    public void setExpandedRow(int modelRow) {
        int old = expandedRow;
        expandedRow = modelRow;
        syncExpandTargets();
        if (old != modelRow) firePropertyChange("expandedRow", old, modelRow);
        ensureRunning();
        repaint();
    }

    /** Registriert einen Listener für Selektion/Aufklappen. */
    public void addActionListener(ActionListener l) {
        if (l != null && !actionListeners.contains(l)) actionListeners.add(l);
    }

    public void removeActionListener(ActionListener l) { actionListeners.remove(l); }

    private void fireActionPerformed(String cmd) {
        if (actionListeners.isEmpty()) return;
        ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, cmd);
        for (ActionListener l : new ArrayList<ActionListener>(actionListeners)) {
            l.actionPerformed(e);
        }
    }

    // ------------------------------------------------- Layout / Rebuild

    /** Baut Sichtreihenfolge, Animationszustände und Layout neu auf. */
    public void rebuild() {
        if (model == null) {
            viewRows = new int[0];
            return;
        }
        int n = model.getRowCount();

        // 1) Filter
        List<Integer> vis = new ArrayList<Integer>();
        for (int r = 0; r < n; r++) {
            if (matchesFilter(r)) vis.add(Integer.valueOf(r));
        }

        // 2) Sortierung
        if (sortLane >= 0 && sortLane < lanes.size()) {
            final FLane lane = lanes.get(sortLane);
            final int dir = sortAscending ? 1 : -1;
            Collections.sort(vis, new Comparator<Integer>() {
                @Override public int compare(Integer a, Integer b) {
                    Object va = model.getValueAt(a.intValue(), lane.getColumnIndex());
                    Object vb = model.getValueAt(b.intValue(), lane.getColumnIndex());
                    return dir * compareValues(lane, va, vb);
                }
            });
        }

        viewRows = new int[vis.size()];
        for (int i = 0; i < vis.size(); i++) viewRows[i] = vis.get(i).intValue();

        // 3) Zustände abgleichen
        Set<Object> live = new HashSet<Object>();
        List<FCapsuleAnimator.RowState> fresh = new ArrayList<FCapsuleAnimator.RowState>();
        List<Integer> freshIndex = new ArrayList<Integer>();

        for (int i = 0; i < viewRows.length; i++) {
            int r = viewRows[i];
            Object id = model.getRowId(r);
            live.add(id);
            boolean isNew = (animator.peek(id) == null);
            FCapsuleAnimator.RowState s = animator.state(id);
            s.modelRow = r;
            s.viewIndex = i;
            s.dying = false;
            s.targetAlpha = 1d;
            s.targetAppear = 1d;
            s.targetFill = leadFraction(r);
            if (isNew) {
                fresh.add(s);
                freshIndex.add(Integer.valueOf(i));
            }
        }

        // 4) Layout (setzt targetY)
        layoutRows();

        // 5) Auftritt der neuen Kapseln
        for (int i = 0; i < fresh.size(); i++) {
            animator.spawn(fresh.get(i), fresh.get(i).targetY, freshIndex.get(i).intValue());
        }

        // 6) Verschwundene auflösen
        List<FCapsuleAnimator.RowState> all =
                new ArrayList<FCapsuleAnimator.RowState>(animator.states());
        for (int i = 0; i < all.size(); i++) {
            FCapsuleAnimator.RowState s = all.get(i);
            if (!live.contains(s.id) && !s.dying) {
                s.viewIndex = -1;
                s.targetY = s.y - 10d;
                animator.dissolve(s, padX, Math.max(20, getWidth() - padX * 2),
                                  rowHeight, FColors.blend(primaryColor, textColor, 0.4f));
            }
        }

        syncExpandTargets();
        revalidate();
        ensureRunning();
        repaint();
    }

    /**
     * Weist allen sichtbaren Kapseln ihre Ziel-Y-Position zu und aktualisiert
     * die Gesamthöhe. Wird pro Timer-Tick gerufen, damit die Nachbarn einer
     * aufklappenden Kapsel kontinuierlich mitfedern.
     */
    public void layoutRows() {
        int y = (headerVisible ? headerHeight : 0) + 4;
        for (int i = 0; i < viewRows.length; i++) {
            FCapsuleAnimator.RowState s = animator.peek(model.getRowId(viewRows[i]));
            if (s == null) continue;
            s.targetY = y;
            y += rowHeight + rowGap + (int) Math.round(s.expand * detailHeight);
        }
        contentHeight = y + 4;
    }

    private void syncExpandTargets() {
        for (int i = 0; i < viewRows.length; i++) {
            FCapsuleAnimator.RowState s = animator.peek(model.getRowId(viewRows[i]));
            if (s != null) s.targetExpand = (viewRows[i] == expandedRow) ? 1d : 0d;
        }
    }

    /** Puls + Wert-Animation für eine Model-Zeile. */
    public void pulseRow(int modelRow) {
        if (model == null || modelRow < 0 || modelRow >= model.getRowCount()) return;
        FCapsuleAnimator.RowState s = animator.peek(model.getRowId(modelRow));
        if (s != null) {
            animator.pulse(s);
            s.targetFill = leadFraction(modelRow);
        }
        ensureRunning();
        repaint();
    }

    private boolean matchesFilter(int row) {
        if (filterText == null || filterText.isEmpty()) return true;
        String needle = filterText.toLowerCase();
        for (int i = 0; i < lanes.size(); i++) {
            FLane lane = lanes.get(i);
            if (!lane.isVisible()) continue;
            Object v = model.getValueAt(row, lane.getColumnIndex());
            if (v == null) continue;
            if (lane.format(v).toLowerCase().contains(needle)) return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private int compareValues(FLane lane, Object a, Object b) {
        if (lane.getComparator() != null) return lane.getComparator().compare(a, b);
        if (a == null && b == null) return 0;
        if (a == null) return -1;
        if (b == null) return 1;
        if (a instanceof Number && b instanceof Number) {
            return Double.compare(((Number) a).doubleValue(), ((Number) b).doubleValue());
        }
        if (a instanceof Comparable && a.getClass().isInstance(b)) {
            return ((Comparable<Object>) a).compareTo(b);
        }
        return String.valueOf(a).compareToIgnoreCase(String.valueOf(b));
    }

    /** Füllstand der ersten Liquid-Lane (für Statusfarbe und Wert-Animation). */
    protected double leadFraction(int row) {
        for (int i = 0; i < lanes.size(); i++) {
            FLane lane = lanes.get(i);
            if (lane.getType() == FLaneType.LIQUID_BAR) {
                return lane.fraction(model.getValueAt(row, lane.getColumnIndex()));
            }
        }
        return 0d;
    }

    /** Statusfarbe einer Zeile. */
    public Color statusColorFor(int row) {
        if (statusProvider != null) {
            Color c = statusProvider.getStatusColor(model, row);
            if (c != null) return c;
        }
        for (int i = 0; i < lanes.size(); i++) {
            FLane lane = lanes.get(i);
            if (lane.getType() == FLaneType.BADGE) {
                Object v = model.getValueAt(row, lane.getColumnIndex());
                if (v != null) return FDefaultCapsuleRenderer.badgeColor(v, ctx);
            }
        }
        double f = leadFraction(row);
        return FColors.blend(accentColor, primaryColor, (float) f);
    }

    // ------------------------------------------------------------- Timer

    private void tick() {
        orbitAngle += 2.4d;
        if (orbitAngle >= 360d) orbitAngle -= 360d;
        layoutRows();
        boolean busy = animator.tick();
        revalidate();
        repaint();
        if (!busy && timer.isRunning()) timer.stop();
    }

    private void ensureRunning() {
        if (animated && timer != null && !timer.isRunning() && isDisplayable()) timer.start();
        if (!animated) {
            animator.tick();
            repaint();
        }
    }

    @Override public void addNotify() {
        super.addNotify();
        ensureRunning();
    }

    @Override public void removeNotify() {
        if (timer != null && timer.isRunning()) timer.stop();
        super.removeNotify();
    }

    // ------------------------------------------------------------- Paint

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        if (isOpaque()) {
            g2.setColor(backgroundColor);
            g2.fillRect(0, 0, w, getHeight());
        }

        if (headerVisible) paintHeader(g2, w);

        ctx.text      = textColor;
        ctx.muted     = mutedColor;
        ctx.primary   = primaryColor;
        ctx.accent    = accentColor;
        ctx.font      = valueFont;
        ctx.smallFont = smallFont;
        ctx.wavePhase = animator.getWavePhase();

        List<FCapsuleAnimator.RowState> all = animator.states();
        for (int i = 0; i < all.size(); i++) {
            FCapsuleAnimator.RowState s = all.get(i);
            if (s.alpha <= 0.02d) continue;
            paintCapsule(g2, s, w);
        }

        animator.paintParticles(g2);
        g2.dispose();
    }

    private void paintHeader(Graphics2D g2, int w) {
        g2.setFont(headerFont);
        FontMetrics fm = g2.getFontMetrics();
        int[] xs = laneBounds(w);
        int ty = (headerHeight + fm.getAscent() - fm.getDescent()) / 2;

        int li = 0;
        for (int i = 0; i < lanes.size(); i++) {
            FLane lane = lanes.get(i);
            if (!lane.isVisible()) continue;
            int lx = xs[li * 2];
            int lw = xs[li * 2 + 1];
            li++;

            boolean hot = (hoverHeaderLane == i);
            boolean sorted = (sortLane == i);
            Color c = sorted ? primaryColor
                            : FColors.blend(mutedColor, textColor, hot ? 0.6f : 0.15f);
            g2.setColor(c);
            String title = lane.getTitle().isEmpty()
                    ? (model == null ? "" : model.getColumnName(lane.getColumnIndex()))
                    : lane.getTitle();
            String clipped = FDefaultCapsuleRenderer.clip(title, fm, lw - (sorted ? 14 : 0));
            int tw = fm.stringWidth(clipped);
            int tx = lx;
            if (lane.getAlignment() == SwingConstants.RIGHT) {
                tx = lx + Math.max(0, lw - tw - (sorted ? 12 : 0));
            } else if (lane.getAlignment() == SwingConstants.CENTER) {
                tx = lx + Math.max(0, (lw - tw) / 2);
            }
            g2.drawString(clipped, tx, ty);

            if (sorted) {
                paintSortArrow(g2, tx + tw + 5, ty - fm.getAscent() / 2 + 1, sortAscending, c);
            }
        }

        g2.setColor(FColors.withAlpha(rimColor, 40));
        g2.fillRect(padX, headerHeight - 1, Math.max(0, w - padX * 2), 1);
    }

    private void paintSortArrow(Graphics2D g2, int cx, int cy, boolean up, Color c) {
        GeneralPath p = new GeneralPath(Path2D.WIND_NON_ZERO);
        int s = 4;
        if (up) {
            p.moveTo(cx - s, cy + s / 2d);
            p.lineTo(cx + s, cy + s / 2d);
            p.lineTo(cx, cy - s / 1.4d);
        } else {
            p.moveTo(cx - s, cy - s / 2d);
            p.lineTo(cx + s, cy - s / 2d);
            p.lineTo(cx, cy + s / 1.4d);
        }
        p.closePath();
        g2.setColor(c);
        g2.fill(p);
    }

    private void paintCapsule(Graphics2D g2, FCapsuleAnimator.RowState s, int w) {
        int x = padX;
        int cw = Math.max(40, w - padX * 2);
        double lift = s.hover * 2d + s.expand * 2d;
        int y = (int) Math.round(s.y - lift);
        int h = rowHeight;
        int rad = Math.min(arc, h);
        float a = (float) Math.max(0d, Math.min(1d, s.alpha * (0.25d + 0.75d * s.appear)));
        if (a <= 0.01f) return;

        // Schatten
        if (variant.shadow) {
            int so = 3 + (int) Math.round(lift);
            g2.setColor(FColors.withAlpha(shadowColor, a * (0.55f + 0.45f * (float) s.hover)));
            g2.fillRoundRect(x + 1, y + so, cw - 2, h, rad, rad);
        }

        RoundRectangle2D body = new RoundRectangle2D.Float(x, y, cw, h, rad, rad);

        // Glaskörper
        Color top = FColors.lighten(bodyColor, 0.10f + 0.10f * (float) s.hover);
        Color bot = FColors.darken(bodyColor, 0.10f);
        if (s.expand > 0.01d) top = FColors.blend(top, FColors.lighten(bodyColor, 0.22f), (float) s.expand);
        g2.setPaint(new GradientPaint(x, y, withA(top, a * variant.fillFactor),
                                      x, y + h, withA(bot, a * variant.fillFactor)));
        g2.fill(body);

        // Selektion: Akzentschimmer
        if (s.modelRow == selectedRow) {
            g2.setPaint(new GradientPaint(x, y, FColors.withAlpha(primaryColor, 0.16f * a),
                                          x + cw * 0.6f, y, FColors.withAlpha(primaryColor, 0f)));
            g2.fill(body);
        }

        // Shine
        if (variant.shine) {
            Shape old = g2.getClip();
            g2.clip(body);
            g2.setPaint(new GradientPaint(x, y, FColors.withAlpha(shineColor, 0.30f * a),
                                          x, y + h * 0.55f, FColors.withAlpha(shineColor, 0f)));
            g2.fillRect(x, y, cw, (int) (h * 0.55f));
            g2.setClip(old);
        }

        // Hover-Sweep
        if (s.sweep <= 1.3d) {
            Shape old = g2.getClip();
            g2.clip(body);
            float sx = (float) (x + (cw + 120) * s.sweep - 60);
            g2.setPaint(new GradientPaint(sx - 40, y, FColors.withAlpha(shineColor, 0f),
                                          sx, y, FColors.withAlpha(shineColor, 0.28f * a)));
            g2.fillRect((int) sx - 40, y, 40, h);
            g2.setPaint(new GradientPaint(sx, y, FColors.withAlpha(shineColor, 0.28f * a),
                                          sx + 40, y, FColors.withAlpha(shineColor, 0f)));
            g2.fillRect((int) sx, y, 40, h);
            g2.setClip(old);
        }

        // Rim
        float rimA = 0.35f + 0.45f * (float) s.hover + 0.25f * (float) s.expand;
        Color rim = (s.modelRow == selectedRow)
                ? FColors.blend(rimColor, primaryColor, 0.75f)
                : FColors.blend(rimColor, primaryColor, (float) (0.25d * s.hover));
        if (s.pulse > 0.01d) rim = FColors.blend(rim, primaryColor, (float) s.pulse);
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(FColors.withAlpha(rim, Math.min(1f, rimA) * a));
        g2.draw(body);

        boolean valid = !s.dying && model != null
                && s.modelRow >= 0 && s.modelRow < model.getRowCount();

        // Statuspunkt + Orbit-Ring
        Color status = valid ? statusColorFor(s.modelRow) : primaryColor;
        double dcx = x + statusWidth / 2d + 4d;
        double dcy = y + h / 2d;
        double dr  = 4d + 1d * s.hover;
        if (s.pulse > 0.01d) {
            g2.setColor(FColors.withAlpha(status, (float) (0.45d * s.pulse) * a));
            double gr = dr + 9d * s.pulse;
            g2.fill(new Ellipse2D.Double(dcx - gr, dcy - gr, gr * 2, gr * 2));
        }
        g2.setColor(withA(status, a));
        g2.fill(new Ellipse2D.Double(dcx - dr, dcy - dr, dr * 2, dr * 2));
        if (s.modelRow == selectedRow) {
            double orr = dr + 4.5d;
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(status, 0.85f * a));
            g2.draw(new Arc2D.Double(dcx - orr, dcy - orr, orr * 2, orr * 2,
                                     orbitAngle, 110d, Arc2D.OPEN));
            g2.setColor(FColors.withAlpha(status, 0.45f * a));
            g2.draw(new Arc2D.Double(dcx - orr, dcy - orr, orr * 2, orr * 2,
                                     orbitAngle + 180d, 70d, Arc2D.OPEN));
        }

        // Zellen
        if (valid) {
            ctx.rowView   = s.viewIndex;
            ctx.rowModel  = s.modelRow;
            ctx.selected  = (s.modelRow == selectedRow);
            ctx.hover     = s.hover;
            ctx.expand    = s.expand;
            ctx.appear    = Math.max(0d, Math.min(1d, s.appear * s.alpha));
            ctx.pulse     = s.pulse;
            ctx.fill      = s.fill;
            ctx.status    = status;

            int[] xs = laneBounds(w);
            int li = 0;
            for (int i = 0; i < lanes.size(); i++) {
                FLane lane = lanes.get(i);
                if (!lane.isVisible()) continue;
                int lx = xs[li * 2];
                int lw = xs[li * 2 + 1];
                li++;
                if (lw <= 2) continue;
                if (lane.getType() == FLaneType.LIQUID_BAR) {
                    ctx.fill = lane.fraction(model.getValueAt(s.modelRow, lane.getColumnIndex()));
                    if (lane == leadLane()) ctx.fill = s.fill;
                }
                Graphics2D gc = (Graphics2D) g2.create();
                gc.clipRect(lx, y, lw, h);
                renderer.paintCell(gc, this, lane,
                        model.getValueAt(s.modelRow, lane.getColumnIndex()),
                        lx, y, lw, h, ctx);
                gc.dispose();
            }

            // Chevron
            paintChevron(g2, x + cw - chevronWidth, y, chevronWidth, h, s, a);
        }

        // Detailbereich
        if (s.expand > 0.01d && valid) {
            paintDetail(g2, s, x, y + h, cw, a);
        }
    }

    private FLane leadLane() {
        for (int i = 0; i < lanes.size(); i++) {
            if (lanes.get(i).getType() == FLaneType.LIQUID_BAR) return lanes.get(i);
        }
        return null;
    }

    private void paintChevron(Graphics2D g2, int x, int y, int w, int h,
                              FCapsuleAnimator.RowState s, float a) {
        double cx = x + w / 2d;
        double cy = y + h / 2d;
        double ang = Math.PI * s.expand;   // 0° → 180°
        double r = 3.6d;
        double cos = Math.cos(ang), sin = Math.sin(ang);
        double[][] pts = { { -r, -r * 0.5d }, { 0d, r * 0.5d }, { r, -r * 0.5d } };
        GeneralPath p = new GeneralPath(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < pts.length; i++) {
            double px = pts[i][0], py = pts[i][1];
            double rx = px * cos - py * sin;
            double ry = px * sin + py * cos;
            if (i == 0) p.moveTo(cx + rx, cy + ry); else p.lineTo(cx + rx, cy + ry);
        }
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(
                FColors.blend(mutedColor, primaryColor, (float) s.hover), a));
        g2.draw(p);
    }

    private void paintDetail(Graphics2D g2, FCapsuleAnimator.RowState s,
                             int x, int yTop, int cw, float a) {
        int dh = (int) Math.round(detailHeight * s.expand) - rowGap;
        if (dh <= 6) return;
        int dx = x + 18;
        int dw = Math.max(40, cw - 36);
        int dy = yTop + 2;
        float da = a * (float) s.expand;

        RoundRectangle2D panel = new RoundRectangle2D.Float(dx, dy, dw, dh, 14, 14);
        g2.setColor(withA(FColors.darken(bodyColor, 0.35f), da * 0.9f));
        g2.fill(panel);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(FColors.withAlpha(rimColor, 0.30f * da));
        g2.draw(panel);
        g2.setColor(FColors.withAlpha(primaryColor, 0.55f * da));
        g2.fillRect(dx, dy + 6, 2, Math.max(0, dh - 12));

        Shape oldClip = g2.getClip();
        g2.clipRect(dx, dy, dw, dh);

        String[][] details = detailsFor(s.modelRow);
        FontMetrics fmS = g2.getFontMetrics(smallFont);
        FontMetrics fmV = g2.getFontMetrics(valueFont);

        int lineH  = fmS.getHeight() + fmV.getHeight() + 8;
        int cellX  = dx + 16;
        int cellY  = dy + 12;
        int seriesW = (seriesFor(s.modelRow) != null) ? Math.min(220, dw / 3) + 20 : 0;
        int textW  = Math.max(120, dw - 32 - seriesW);
        int colW   = 152;
        int maxRows = Math.max(1, (dh - 20) / lineH);
        int maxCols = Math.max(1, textW / colW);
        int cols   = Math.max(1, Math.min(maxCols,
                        (int) Math.ceil(details.length / (double) maxRows)));
        int perCol = (int) Math.ceil(details.length / (double) cols);

        for (int i = 0; i < details.length; i++) {
            int c = i / perCol;
            int r = i % perCol;
            if (c >= cols || r >= maxRows) continue;
            int px = cellX + c * colW;
            int py = cellY + r * lineH;

            g2.setFont(smallFont);
            g2.setColor(FColors.withAlpha(mutedColor, 0.85f * da));
            g2.drawString(FDefaultCapsuleRenderer.clip(details[i][0], fmS, colW - 12),
                          px, py + fmS.getAscent());
            g2.setFont(valueFont);
            g2.setColor(withA(textColor, da));
            g2.drawString(FDefaultCapsuleRenderer.clip(details[i][1], fmV, colW - 12),
                          px, py + fmS.getHeight() + fmV.getAscent());
        }

        double[] series = seriesFor(s.modelRow);
        if (series != null && series.length > 1) {
            int sw = Math.min(220, dw / 3);
            int sx = dx + dw - sw - 14;
            int sy = dy + 12;
            int sh = Math.max(20, dh - 24);
            paintDetailSeries(g2, series, sx, sy, sw, sh, da);
        }

        g2.setClip(oldClip);
    }

    private void paintDetailSeries(Graphics2D g2, double[] data,
                                   int x, int y, int w, int h, float a) {
        double min = data[0], max = data[0];
        for (int i = 1; i < data.length; i++) {
            if (data[i] < min) min = data[i];
            if (data[i] > max) max = data[i];
        }
        double span = (max - min);
        if (span <= 0d) span = 1d;

        GeneralPath line = new GeneralPath(Path2D.WIND_NON_ZERO);
        GeneralPath area = new GeneralPath(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < data.length; i++) {
            double px = x + (w - 1d) * (i / (double) (data.length - 1));
            double py = y + h - ((data[i] - min) / span) * h;
            if (i == 0) {
                line.moveTo(px, py);
                area.moveTo(px, y + h);
                area.lineTo(px, py);
            } else {
                line.lineTo(px, py);
                area.lineTo(px, py);
            }
        }
        area.lineTo(x + w - 1d, y + h);
        area.closePath();

        g2.setColor(FColors.withAlpha(primaryColor, 0.15f * a));
        g2.fill(area);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(FColors.lighten(primaryColor, 0.25f), a));
        g2.draw(line);
    }

    /** Detail-Paare einer Zeile (Provider oder automatisch aus den Lanes). */
    protected String[][] detailsFor(int modelRow) {
        if (detailProvider != null) {
            String[][] d = detailProvider.getDetails(model, modelRow);
            if (d != null) return d;
        }
        List<String[]> out = new ArrayList<String[]>();
        for (int i = 0; i < lanes.size(); i++) {
            FLane lane = lanes.get(i);
            if (lane.getType() == FLaneType.SPARKLINE) continue;
            Object v = model.getValueAt(modelRow, lane.getColumnIndex());
            String title = lane.getTitle().isEmpty()
                    ? model.getColumnName(lane.getColumnIndex()) : lane.getTitle();
            out.add(new String[] { title, lane.format(v) });
        }
        return out.toArray(new String[out.size()][]);
    }

    /** Verlaufsreihe für den Detailbereich. */
    protected double[] seriesFor(int modelRow) {
        if (detailProvider != null) {
            double[] d = detailProvider.getSeries(model, modelRow);
            if (d != null) return d;
        }
        for (int i = 0; i < lanes.size(); i++) {
            FLane lane = lanes.get(i);
            if (lane.getType() == FLaneType.SPARKLINE) {
                double[] d = FDefaultCapsuleRenderer.toSeries(
                        model.getValueAt(modelRow, lane.getColumnIndex()));
                if (d != null) return d;
            }
        }
        return null;
    }

    /**
     * Berechnet Lane-Positionen: Rückgabe ist {@code [x0, w0, x1, w1, ...]}
     * für alle <b>sichtbaren</b> Lanes.
     */
    protected int[] laneBounds(int componentWidth) {
        int visible = getVisibleLaneCount();
        int[] out = new int[visible * 2];
        if (visible == 0) return out;

        int left = padX + statusWidth + 6;
        int right = componentWidth - padX - chevronWidth - 4;
        int avail = Math.max(20, right - left) - laneGap * (visible - 1);

        float totalWeight = 0f;
        int fixedSum = 0;
        for (int i = 0; i < lanes.size(); i++) {
            FLane lane = lanes.get(i);
            if (!lane.isVisible()) continue;
            if (lane.getFixedWidth() > 0) fixedSum += lane.getFixedWidth();
            else totalWeight += lane.getWeight();
        }
        int flexible = Math.max(0, avail - fixedSum);

        int x = left;
        int li = 0;
        for (int i = 0; i < lanes.size(); i++) {
            FLane lane = lanes.get(i);
            if (!lane.isVisible()) continue;
            int lw;
            if (lane.getFixedWidth() > 0) {
                lw = lane.getFixedWidth();
            } else {
                lw = (totalWeight <= 0f) ? 0
                        : Math.round(flexible * (lane.getWeight() / totalWeight));
            }
            out[li * 2] = x;
            out[li * 2 + 1] = Math.max(0, lw);
            x += lw + laneGap;
            li++;
        }
        return out;
    }

    // ------------------------------------------------------------- Maus

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mouseExited(MouseEvent e) { clearHover(); }
            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (headerVisible && e.getY() < headerHeight) {
                    int li = laneAt(e.getX());
                    if (li >= 0 && lanes.get(li).isSortable()) toggleSort(li);
                    return;
                }
                int view = rowAt(e.getY());
                if (view < 0) return;
                int modelRow = viewRows[view];
                setSelectedRow(modelRow);
                setExpandedRow(expandedRow == modelRow ? -1 : modelRow);
                fireActionPerformed("expand");
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    private void updateHover(int mx, int my) {
        int newHeaderLane = (headerVisible && my < headerHeight) ? laneAt(mx) : -1;
        if (newHeaderLane != hoverHeaderLane) {
            hoverHeaderLane = newHeaderLane;
            repaint(0, 0, getWidth(), headerHeight);
        }

        int view = (newHeaderLane >= 0) ? -1 : rowAt(my);
        if (view == hoverView) return;
        hoverView = view;
        for (int i = 0; i < viewRows.length; i++) {
            FCapsuleAnimator.RowState s = animator.peek(model.getRowId(viewRows[i]));
            if (s == null) continue;
            double t = (i == view) ? 1d : 0d;
            if (t == 1d && s.targetHover != 1d) animator.sweep(s);
            s.targetHover = t;
        }
        ensureRunning();
    }

    private void clearHover() {
        hoverView = -1;
        hoverHeaderLane = -1;
        for (int i = 0; i < viewRows.length; i++) {
            FCapsuleAnimator.RowState s = animator.peek(model.getRowId(viewRows[i]));
            if (s != null) s.targetHover = 0d;
        }
        ensureRunning();
        repaint();
    }

    /** Sichtindex der Kapsel an Y-Position {@code my}, sonst -1. */
    public int rowAt(int my) {
        for (int i = 0; i < viewRows.length; i++) {
            FCapsuleAnimator.RowState s = animator.peek(model.getRowId(viewRows[i]));
            if (s == null) continue;
            if (my >= s.y && my <= s.y + rowHeight) return i;
        }
        return -1;
    }

    /** Lane-Index an X-Position {@code mx}, sonst -1. */
    public int laneAt(int mx) {
        int[] xs = laneBounds(getWidth());
        int li = 0;
        for (int i = 0; i < lanes.size(); i++) {
            if (!lanes.get(i).isVisible()) continue;
            int lx = xs[li * 2];
            int lw = xs[li * 2 + 1];
            li++;
            if (mx >= lx && mx <= lx + lw) return i;
        }
        return -1;
    }

    // --------------------------------------------------------- Tastatur

    private void installKeys() {
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "fds.next");
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "fds.prev");
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "fds.toggle");
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "fds.toggle");

        getActionMap().put("fds.next", new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent e) { moveSelection(1); }
        });
        getActionMap().put("fds.prev", new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent e) { moveSelection(-1); }
        });
        getActionMap().put("fds.toggle", new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent e) {
                if (selectedRow >= 0) {
                    setExpandedRow(expandedRow == selectedRow ? -1 : selectedRow);
                    fireActionPerformed("expand");
                }
            }
        });
    }

    private void moveSelection(int delta) {
        if (viewRows.length == 0) return;
        int cur = -1;
        for (int i = 0; i < viewRows.length; i++) if (viewRows[i] == selectedRow) cur = i;
        int next = Math.max(0, Math.min(viewRows.length - 1, cur + delta));
        setSelectedRow(viewRows[next]);
        scrollRowToVisible(next);
    }

    /** Scrollt eine Kapsel (Sichtindex) in den sichtbaren Bereich. */
    public void scrollRowToVisible(int viewIndex) {
        if (viewIndex < 0 || viewIndex >= viewRows.length) return;
        FCapsuleAnimator.RowState s = animator.peek(model.getRowId(viewRows[viewIndex]));
        if (s == null) return;
        scrollRectToVisible(new Rectangle(0, (int) s.targetY - rowGap,
                                          getWidth(), rowHeight + rowGap * 2));
    }

    // ----------------------------------------------------------- Größen

    @Override public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        int h = Math.max(rowHeight + (headerVisible ? headerHeight : 0) + 8, contentHeight);
        int w = Math.max(280, padX * 2 + statusWidth + chevronWidth
                + Math.max(1, getVisibleLaneCount()) * 90);
        return new Dimension(w, h);
    }

    @Override public Dimension getMinimumSize() { return new Dimension(200, rowHeight + 12); }

    // ------------------------------------------------------- Scrollable

    @Override public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(getPreferredSize().width,
                Math.min(getPreferredSize().height, 6 * (rowHeight + rowGap) + headerHeight));
    }

    @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
        return rowHeight + rowGap;
    }

    @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
        return Math.max(rowHeight + rowGap, r.height - rowHeight);
    }

    @Override public boolean getScrollableTracksViewportWidth() { return true; }

    @Override public boolean getScrollableTracksViewportHeight() { return false; }

    // ------------------------------------------------------- Properties

    public FDataStreamVariant getVariant() { return variant; }

    /** Setzt die Variante und übernimmt deren Geometrie. */
    public void setVariant(FDataStreamVariant variant) {
        FDataStreamVariant old = this.variant;
        this.variant = (variant == null) ? FDataStreamVariant.GLASS : variant;
        applyVariantGeometry();
        rebuild();
        firePropertyChange("variant", old, this.variant);
    }

    public FCapsuleRenderer getRenderer() { return renderer; }
    public void setRenderer(FCapsuleRenderer renderer) {
        this.renderer = (renderer == null) ? new FDefaultCapsuleRenderer() : renderer;
        repaint();
    }

    /** Der Animator — hier lassen sich Federhärte, Dämpfung usw. justieren. */
    public FCapsuleAnimator getAnimator() { return animator; }

    public FDetailProvider getDetailProvider() { return detailProvider; }
    public void setDetailProvider(FDetailProvider p) { this.detailProvider = p; repaint(); }

    public FStatusProvider getStatusProvider() { return statusProvider; }
    public void setStatusProvider(FStatusProvider p) { this.statusProvider = p; repaint(); }

    public boolean isAnimated() { return animated; }

    /** Schaltet sämtliche Animationen ab (Werte springen sofort auf ihr Ziel). */
    public void setAnimated(boolean animated) {
        this.animated = animated;
        animator.setAnimated(animated);
        if (!animated && timer.isRunning()) timer.stop();
        ensureRunning();
        repaint();
    }

    public int getRowHeight() { return rowHeight; }
    public void setRowHeight(int h) { this.rowHeight = Math.max(16, h); rebuild(); }

    public int getRowGap() { return rowGap; }
    public void setRowGap(int g) { this.rowGap = Math.max(0, g); rebuild(); }

    public int getArc() { return arc; }
    public void setArc(int arc) { this.arc = Math.max(0, arc); repaint(); }

    public int getPadX() { return padX; }
    public void setPadX(int padX) { this.padX = Math.max(0, padX); repaint(); }

    public int getLaneGap() { return laneGap; }
    public void setLaneGap(int laneGap) { this.laneGap = Math.max(0, laneGap); repaint(); }

    public int getStatusWidth() { return statusWidth; }
    public void setStatusWidth(int w) { this.statusWidth = Math.max(0, w); repaint(); }

    public int getDetailHeight() { return detailHeight; }
    public void setDetailHeight(int h) { this.detailHeight = Math.max(24, h); rebuild(); }

    public int getHeaderHeight() { return headerHeight; }
    public void setHeaderHeight(int h) { this.headerHeight = Math.max(0, h); rebuild(); }

    public boolean isHeaderVisible() { return headerVisible; }
    public void setHeaderVisible(boolean b) { this.headerVisible = b; rebuild(); }

    public Color getBodyColor() { return bodyColor; }
    public void setBodyColor(Color c) { if (c != null) { bodyColor = c; repaint(); } }

    public Color getRimColor() { return rimColor; }
    public void setRimColor(Color c) { if (c != null) { rimColor = c; repaint(); } }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { if (c != null) { shadowColor = c; repaint(); } }

    public Color getTextColor() { return textColor; }
    public void setTextColor(Color c) { if (c != null) { textColor = c; repaint(); } }

    public Color getMutedColor() { return mutedColor; }
    public void setMutedColor(Color c) { if (c != null) { mutedColor = c; repaint(); } }

    public Color getPrimaryColor() { return primaryColor; }
    public void setPrimaryColor(Color c) { if (c != null) { primaryColor = c; repaint(); } }

    public Color getAccentColor() { return accentColor; }
    public void setAccentColor(Color c) { if (c != null) { accentColor = c; repaint(); } }

    public Color getShineColor() { return shineColor; }
    public void setShineColor(Color c) { if (c != null) { shineColor = c; repaint(); } }

    public Color getBackgroundColor() { return backgroundColor; }
    public void setBackgroundColor(Color c) { if (c != null) { backgroundColor = c; repaint(); } }

    public Font getValueFont() { return valueFont; }
    public void setValueFont(Font f) { if (f != null) { valueFont = f; repaint(); } }

    public Font getHeaderFont() { return headerFont; }
    public void setHeaderFont(Font f) { if (f != null) { headerFont = f; repaint(); } }

    public Font getSmallFont() { return smallFont; }
    public void setSmallFont(Font f) { if (f != null) { smallFont = f; repaint(); } }

    // ------------------------------------------------------------ intern

    private static Color withA(Color c, float f) {
        if (c == null) return new Color(0, 0, 0, 0);
        if (f >= 0.999f) return c;
        int a = Math.round(c.getAlpha() * Math.max(0f, Math.min(1f, f)));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }
}
