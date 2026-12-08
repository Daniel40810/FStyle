package com.dan.fganttplus;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;

import com.dan.fganttchart.DefaultFGanttChartModel;
import com.dan.fganttchart.FGanttChartModel;
import com.dan.fganttchart.FGanttTask;
import com.dan.fganttchart.FGanttTimeScale;
import com.dan.fganttchart.FTaskStatus;
import com.dan.fstyle.FTheme;
import com.dan.fstyle.FColors;

/**
 * Erweiterte Gantt-Komponente ("FGanttPlus"): baut auf demselben Datenmodell wie
 * {@code com.dan.fganttchart.FGanttChart} auf (FGanttChartModel/FGanttTask werden
 * wiederverwendet), fügt aber echte Maus-Interaktion hinzu:
 *
 * <ul>
 *   <li><b>Verschieben:</b> Ziehen an der Balken-Mitte verschiebt Start+Ende gemeinsam.</li>
 *   <li><b>Größe ändern:</b> Ziehen an linker/rechter Kante ändert Start bzw. Ende.</li>
 *   <li><b>Abhängigkeit anlegen:</b> Ziehen vom kleinen Link-Punkt rechts neben einem
 *       Balken auf einen anderen Task erzeugt eine Finish-to-Start-Abhängigkeit
 *       (Zyklenprüfung inklusive).</li>
 *   <li><b>Abhängigkeit löschen:</b> Kante anklicken (Auswahl) und Doppelklick oder
 *       Entf/Rücktaste, oder direkt auf das eingeblendete "×"-Badge klicken.</li>
 *   <li><b>Terminlogik:</b> {@code respectDependencies} verhindert, dass ein Task vor dem
 *       Ende seiner Vorgänger beginnt; {@code cascadeDependents} schiebt abhängige
 *       Nachfolger automatisch mit, wenn ein Vorgänger später endet.</li>
 * </ul>
 */
public class FGanttPlus extends JComponent implements FTheme.ThemeListener {

    private enum DragMode { NONE, MOVE, RESIZE_LEFT, RESIZE_RIGHT, LINK }

    private static final int HANDLE_W = 7;
    private static final int LINK_HANDLE_R = 5;
    private static final int LINK_HANDLE_GAP = 9;
    private static final double LINE_HIT_DIST = 5.0;
    private static final int BADGE_R = 7;

    // ---- Theme-Farben (public = NetBeans Property Sheet) --------------------------------
    public Color backgroundDark;
    public Color gridColor;
    public Color weekendColor;
    public Color glassRim;
    public Color labelColor;
    public Color mutedColor;
    public Color todayColor;
    public Color depLineColor;
    public Color linkPreviewColor;
    public Color handleColor;
    public Color selectedLinkColor;
    public Font headerFont;
    public Font labelFont;

    // ---- Geometrie ------------------------------------------------------------------------
    private int labelColumnWidth = 170;
    private int headerHeight = 32;
    private int rowHeight = 36;
    private int barPad = 6;

    // ---- Daten ------------------------------------------------------------------------------
    private FGanttChartModel model;
    private final PropertyChangeListener modelListener = evt -> { startReveal(); revalidate(); repaint(); };

    private FGanttTimeScale timeScale = FGanttTimeScale.DAYS;
    private double dayWidth = 26;

    private boolean showWeekends = true;
    private boolean showToday = true;
    private boolean showProgress = true;
    private boolean showDependencies = true;
    private boolean showGrid = true;

    // ---- Editier-Verhalten ------------------------------------------------------------------
    private boolean editable = true;
    private boolean respectDependencies = true;
    private boolean cascadeDependents = true;
    private int minDurationDays = 1;

    private LocalDate todayDate = LocalDate.now();

    // ---- Animation ------------------------------------------------------------------------
    private boolean animated = true;
    private float animationSpeed = 0.22f;
    private final Timer timer = new Timer(16, e -> tick());
    private float revealProgress = 1f;
    private float hoverProgress = 0f;
    private FGanttTask hoverTask;
    private Point hoverPoint;

    // ---- Drag-Zustand -----------------------------------------------------------------------
    private DragMode dragMode = DragMode.NONE;
    private FGanttTask dragTask;
    private LocalDate dragOrigStart;
    private LocalDate dragOrigEnd;
    private Point dragStartPoint;
    private LocalDate dragPreviewStart;
    private LocalDate dragPreviewEnd;
    private Point linkPreviewPoint;

    // ---- Abhängigkeits-Auswahl --------------------------------------------------------------
    private long selDepFrom = -1;
    private long selDepTo = -1;

    private final List<FGanttPlusListener> listeners = new ArrayList<>();

    public FGanttPlus() {
        setOpaque(true);
        setFocusable(true);
        setPreferredSize(new Dimension(640, 260));
        applyTheme(FTheme.getInstance());

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { handlePress(e); }
            @Override public void mouseDragged(MouseEvent e) { handleDrag(e); }
            @Override public void mouseReleased(MouseEvent e) { handleRelease(e); }
            @Override public void mouseMoved(MouseEvent e) { handleMove(e); }
            @Override public void mouseExited(MouseEvent e) { hoverTask = null; hoverPoint = null; setCursor(Cursor.getDefaultCursor()); ensureRunning(); }
            @Override public void mouseClicked(MouseEvent e) { handleClick(e); }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if ((e.getKeyCode() == KeyEvent.VK_DELETE || e.getKeyCode() == KeyEvent.VK_BACK_SPACE) && selDepFrom >= 0) {
                    removeSelectedDependency();
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    selDepFrom = -1; selDepTo = -1; repaint();
                }
            }
        });
    }

    @Override public void addNotify() { super.addNotify(); FTheme.getInstance().addThemeListener(this); }
    @Override public void removeNotify() { FTheme.getInstance().removeThemeListener(this); super.removeNotify(); }
    @Override public void themeChanged(FTheme theme) { applyTheme(theme); repaint(); }

    private void applyTheme(FTheme t) {
        backgroundDark = t.getBackground();
        gridColor = FColors.withAlpha(t.getGlassRim(), 40);
        weekendColor = FColors.withAlpha(Color.BLACK, 55);
        glassRim = t.getGlassRim();
        labelColor = t.getText();
        mutedColor = t.getTextMuted();
        todayColor = t.getAccent();
        depLineColor = FColors.withAlpha(t.getTextMuted(), 190);
        linkPreviewColor = t.getPrimary();
        handleColor = t.getPrimary();
        selectedLinkColor = t.getAccent();
        headerFont = t.getFont(com.dan.fstyle.FFontRole.LABEL);
        labelFont = t.getFont(com.dan.fstyle.FFontRole.BODY);
    }

    // ======================================================================================
    // Listener-API
    // ======================================================================================

    public void addFGanttPlusListener(FGanttPlusListener l) { listeners.add(l); }
    public void removeFGanttPlusListener(FGanttPlusListener l) { listeners.remove(l); }

    private void fireTaskChanged(FGanttTask t, LocalDate oldStart, LocalDate oldEnd) {
        for (FGanttPlusListener l : listeners) l.taskChanged(t, oldStart, oldEnd);
    }
    private void fireDependencyAdded(long pred, long succ) {
        for (FGanttPlusListener l : listeners) l.dependencyAdded(pred, succ);
    }
    private void fireDependencyRemoved(long pred, long succ) {
        for (FGanttPlusListener l : listeners) l.dependencyRemoved(pred, succ);
    }

    // ======================================================================================
    // Bean-Properties
    // ======================================================================================

    public FGanttChartModel getModel() { return model; }
    public void setModel(FGanttChartModel model) {
        if (this.model != null) this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        if (this.model != null) this.model.addPropertyChangeListener(modelListener);
        selDepFrom = -1; selDepTo = -1;
        startReveal();
        revalidate();
        repaint();
    }

    public FGanttTimeScale getTimeScale() { return timeScale; }
    public void setTimeScale(FGanttTimeScale timeScale) { this.timeScale = timeScale; repaint(); }

    public double getDayWidth() { return dayWidth; }
    public void setDayWidth(double dayWidth) { this.dayWidth = Math.max(4, dayWidth); revalidate(); repaint(); }

    public int getLabelColumnWidth() { return labelColumnWidth; }
    public void setLabelColumnWidth(int w) { this.labelColumnWidth = Math.max(0, w); revalidate(); repaint(); }

    public int getRowHeight() { return rowHeight; }
    public void setRowHeight(int h) { this.rowHeight = Math.max(16, h); revalidate(); repaint(); }

    public boolean isShowWeekends() { return showWeekends; }
    public void setShowWeekends(boolean b) { showWeekends = b; repaint(); }

    public boolean isShowToday() { return showToday; }
    public void setShowToday(boolean b) { showToday = b; repaint(); }

    public boolean isShowProgress() { return showProgress; }
    public void setShowProgress(boolean b) { showProgress = b; repaint(); }

    public boolean isShowDependencies() { return showDependencies; }
    public void setShowDependencies(boolean b) { showDependencies = b; repaint(); }

    public boolean isShowGrid() { return showGrid; }
    public void setShowGrid(boolean b) { showGrid = b; repaint(); }

    public boolean isEditable() { return editable; }
    public void setEditable(boolean b) { editable = b; }

    public boolean isRespectDependencies() { return respectDependencies; }
    public void setRespectDependencies(boolean b) { respectDependencies = b; }

    public boolean isCascadeDependents() { return cascadeDependents; }
    public void setCascadeDependents(boolean b) { cascadeDependents = b; }

    public int getMinDurationDays() { return minDurationDays; }
    public void setMinDurationDays(int d) { minDurationDays = Math.max(1, d); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { animated = b; if (!b) { revealProgress = 1f; hoverProgress = hoverTask != null ? 1f : 0f; } }

    public float getAnimationSpeed() { return animationSpeed; }
    public void setAnimationSpeed(float s) { animationSpeed = Math.max(0.02f, Math.min(1f, s)); }

    public LocalDate getTodayDate() { return todayDate; }
    public void setTodayDate(LocalDate d) { todayDate = d; repaint(); }

    public Color getBackgroundDark() { return backgroundDark; }
    public void setBackgroundDark(Color c) { backgroundDark = c; repaint(); }

    public Color getDepLineColor() { return depLineColor; }
    public void setDepLineColor(Color c) { depLineColor = c; repaint(); }

    public Color getHandleColor() { return handleColor; }
    public void setHandleColor(Color c) { handleColor = c; repaint(); }

    @Override public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        int rows = model == null ? 4 : Math.max(1, model.getTaskCount());
        int h = headerHeight + rows * rowHeight + 8;
        int w = labelColumnWidth + 60 * (int) dayWidth;
        return new Dimension(Math.max(320, w > 1400 ? 1400 : w), h);
    }

    // ======================================================================================
    // Layout-Mathematik
    // ======================================================================================

    private double dateToX(LocalDate d) {
        LocalDate rs = model.getRangeStart();
        long days = ChronoUnit.DAYS.between(rs, d);
        return labelColumnWidth + days * dayWidth;
    }

    private LocalDate xToDate(double x) {
        LocalDate rs = model.getRangeStart();
        long days = Math.round((x - labelColumnWidth) / dayWidth);
        return rs.plusDays(days);
    }

    private int rowY(int index) { return headerHeight + index * rowHeight; }

    private Rectangle2D.Double barBounds(FGanttTask t, int rowIndex) {
        double x1 = dateToX(t.getStart());
        double x2 = t.isMilestone() ? x1 + rowHeight - 2 * barPad : dateToX(t.getEnd().plusDays(1));
        double y = rowY(rowIndex) + barPad;
        double h = rowHeight - 2 * barPad;
        return new Rectangle2D.Double(x1, y, Math.max(6, x2 - x1), h);
    }

    private Point2D linkHandleCenter(Rectangle2D b) {
        return new Point2D.Double(b.getMaxX() + LINK_HANDLE_GAP, b.getCenterY());
    }

    private int rowIndexAt(int y) {
        if (model == null) return -1;
        int idx = (y - headerHeight) / rowHeight;
        return (idx >= 0 && idx < model.getTaskCount()) ? idx : -1;
    }

    private FGanttTask taskAt(Point p) {
        int row = rowIndexAt(p.y);
        if (row < 0) return null;
        FGanttTask t = model.getTask(row);
        Rectangle2D b = barBounds(t, row);
        Rectangle2D grown = new Rectangle2D.Double(b.getX() - 2, b.getY() - 2, b.getWidth() + 4, b.getHeight() + 4);
        return grown.contains(p) ? t : null;
    }

    private int taskRow(FGanttTask t) {
        for (int i = 0; i < model.getTaskCount(); i++) if (model.getTask(i) == t) return i;
        return -1;
    }

    // ======================================================================================
    // Terminlogik: Vorgänger-Constraint + Kaskade
    // ======================================================================================

    private LocalDate earliestAllowedStart(FGanttTask task) {
        LocalDate min = LocalDate.MIN;
        for (Long depId : task.getDependencies()) {
            FGanttTask pred = model.findTask(depId);
            if (pred != null) {
                LocalDate candidate = pred.getEnd().plusDays(1);
                if (candidate.isAfter(min)) min = candidate;
            }
        }
        return min;
    }

    private void cascade(FGanttTask changed) {
        cascade(changed, new HashSet<>());
    }

    private void cascade(FGanttTask changed, Set<Long> visited) {
        if (!visited.add(changed.getId())) return; // Zyklusschutz
        for (int i = 0; i < model.getTaskCount(); i++) {
            FGanttTask succ = model.getTask(i);
            if (succ == changed || !succ.getDependencies().contains(changed.getId())) continue;
            LocalDate minStart = earliestAllowedStart(succ);
            if (succ.getStart().isBefore(minStart)) {
                long delta = ChronoUnit.DAYS.between(succ.getStart(), minStart);
                LocalDate oldStart = succ.getStart(), oldEnd = succ.getEnd();
                succ.setStart(succ.getStart().plusDays(delta));
                succ.setEnd(succ.getEnd().plusDays(delta));
                fireTaskChanged(succ, oldStart, oldEnd);
                cascade(succ, visited);
            }
        }
    }

    /** true, wenn eine Kante predecessor→successor (successor hängt von predecessor ab) einen Zyklus schließen würde. */
    private boolean createsCycle(FGanttTask predecessor, FGanttTask successor) {
        if (predecessor.getId() == successor.getId()) return true;
        return dependsOn(predecessor, successor.getId(), new HashSet<>());
    }

    private boolean dependsOn(FGanttTask task, long targetId, Set<Long> visited) {
        if (!visited.add(task.getId())) return false;
        for (Long depId : task.getDependencies()) {
            if (depId == targetId) return true;
            FGanttTask pred = model.findTask(depId);
            if (pred != null && dependsOn(pred, targetId, visited)) return true;
        }
        return false;
    }

    private void fireDataChanged() {
        if (model instanceof DefaultFGanttChartModel) ((DefaultFGanttChartModel) model).fireDataChanged();
    }

    // ======================================================================================
    // Maus-Interaktion
    // ======================================================================================

    private void handlePress(MouseEvent e) {
        requestFocusInWindow();
        if (model == null) return;
        Point p = e.getPoint();

        if (editable) {
            // 1) Badge einer ausgewählten Abhängigkeit?
            if (selDepFrom >= 0) {
                Point2D mid = dependencyMidpoint(selDepFrom, selDepTo);
                if (mid != null && p.distance(mid) <= BADGE_R + 2) {
                    removeSelectedDependency();
                    return;
                }
            }
            // 2) Link-Handle getroffen?
            for (int i = 0; i < model.getTaskCount(); i++) {
                FGanttTask t = model.getTask(i);
                Rectangle2D b = barBounds(t, i);
                Point2D h = linkHandleCenter(b);
                if (p.distance(h) <= LINK_HANDLE_R + 3) {
                    dragMode = DragMode.LINK;
                    dragTask = t;
                    linkPreviewPoint = p;
                    repaint();
                    return;
                }
            }
            // 3) Balken getroffen -> Move/Resize
            FGanttTask t = taskAt(p);
            if (t != null) {
                Rectangle2D b = barBounds(t, taskRow(t));
                dragOrigStart = t.getStart();
                dragOrigEnd = t.getEnd();
                dragPreviewStart = dragOrigStart;
                dragPreviewEnd = dragOrigEnd;
                dragStartPoint = p;
                dragTask = t;
                if (t.isMilestone()) {
                    dragMode = DragMode.MOVE;
                } else if (p.getX() <= b.getX() + HANDLE_W) {
                    dragMode = DragMode.RESIZE_LEFT;
                } else if (p.getX() >= b.getMaxX() - HANDLE_W) {
                    dragMode = DragMode.RESIZE_RIGHT;
                } else {
                    dragMode = DragMode.MOVE;
                }
                repaint();
                return;
            }
        }

        // 4) Abhängigkeitslinie getroffen -> auswählen
        long[] hit = showDependencies ? hitTestDependency(p) : null;
        if (hit != null) {
            selDepFrom = hit[0];
            selDepTo = hit[1];
        } else {
            selDepFrom = -1;
            selDepTo = -1;
        }
        repaint();
    }

    private void handleDrag(MouseEvent e) {
        if (model == null || dragMode == DragMode.NONE) return;
        Point p = e.getPoint();

        if (dragMode == DragMode.LINK) {
            linkPreviewPoint = p;
            repaint();
            return;
        }

        long deltaDays = Math.round((p.getX() - dragStartPoint.getX()) / dayWidth);
        LocalDate newStart = dragOrigStart;
        LocalDate newEnd = dragOrigEnd;

        switch (dragMode) {
            case MOVE:
                newStart = dragOrigStart.plusDays(deltaDays);
                newEnd = dragOrigEnd.plusDays(deltaDays);
                if (respectDependencies) {
                    LocalDate minStart = earliestAllowedStart(dragTask);
                    if (newStart.isBefore(minStart)) {
                        long dur = ChronoUnit.DAYS.between(dragOrigStart, dragOrigEnd);
                        newStart = minStart;
                        newEnd = minStart.plusDays(dur);
                    }
                }
                break;
            case RESIZE_LEFT:
                newStart = dragOrigStart.plusDays(deltaDays);
                LocalDate latestStart = dragOrigEnd.minusDays(minDurationDays - 1);
                if (newStart.isAfter(latestStart)) newStart = latestStart;
                if (respectDependencies) {
                    LocalDate minStart = earliestAllowedStart(dragTask);
                    if (newStart.isBefore(minStart)) newStart = minStart.isAfter(latestStart) ? latestStart : minStart;
                }
                newEnd = dragOrigEnd;
                break;
            case RESIZE_RIGHT:
                newEnd = dragOrigEnd.plusDays(deltaDays);
                LocalDate earliestEnd = dragOrigStart.plusDays(minDurationDays - 1);
                if (newEnd.isBefore(earliestEnd)) newEnd = earliestEnd;
                newStart = dragOrigStart;
                break;
            default:
                break;
        }
        dragPreviewStart = newStart;
        dragPreviewEnd = newEnd;
        repaint();
    }

    private void handleRelease(MouseEvent e) {
        if (dragMode == DragMode.LINK) {
            Point p = e.getPoint();
            FGanttTask target = taskAt(p);
            if (target != null && dragTask != null && target != dragTask
                    && !target.getDependencies().contains(dragTask.getId())
                    && !createsCycle(dragTask, target)) {
                target.addDependency(dragTask.getId());
                fireDataChanged();
                fireDependencyAdded(dragTask.getId(), target.getId());
            }
            dragMode = DragMode.NONE;
            dragTask = null;
            linkPreviewPoint = null;
            repaint();
            return;
        }
        if ((dragMode == DragMode.MOVE || dragMode == DragMode.RESIZE_LEFT || dragMode == DragMode.RESIZE_RIGHT) && dragTask != null) {
            if (!dragPreviewStart.equals(dragOrigStart) || !dragPreviewEnd.equals(dragOrigEnd)) {
                LocalDate oldStart = dragTask.getStart();
                LocalDate oldEnd = dragTask.getEnd();
                dragTask.setStart(dragPreviewStart);
                dragTask.setEnd(dragPreviewEnd);
                if (cascadeDependents) cascade(dragTask);
                fireDataChanged();
                fireTaskChanged(dragTask, oldStart, oldEnd);
            }
        }
        dragMode = DragMode.NONE;
        dragTask = null;
        dragPreviewStart = null;
        dragPreviewEnd = null;
        repaint();
    }

    private void handleMove(MouseEvent e) {
        if (model == null) { setCursor(Cursor.getDefaultCursor()); return; }
        Point p = e.getPoint();
        FGanttTask t = taskAt(p);
        hoverTask = t;
        hoverPoint = p;
        ensureRunning();

        if (!editable) { setCursor(Cursor.getDefaultCursor()); repaint(); return; }
        if (t != null) {
            Rectangle2D b = barBounds(t, taskRow(t));
            Point2D h = linkHandleCenter(b);
            if (p.distance(h) <= LINK_HANDLE_R + 3) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            } else if (!t.isMilestone() && p.getX() <= b.getX() + HANDLE_W) {
                setCursor(Cursor.getPredefinedCursor(Cursor.W_RESIZE_CURSOR));
            } else if (!t.isMilestone() && p.getX() >= b.getMaxX() - HANDLE_W) {
                setCursor(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR));
            } else {
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }
        } else {
            setCursor(Cursor.getDefaultCursor());
        }
        repaint();
    }

    private void handleClick(MouseEvent e) {
        if (e.getClickCount() == 2 && selDepFrom >= 0 && showDependencies) {
            Point p = e.getPoint();
            long[] hit = hitTestDependency(p);
            if (hit != null && hit[0] == selDepFrom && hit[1] == selDepTo) {
                removeSelectedDependency();
            }
        }
    }

    private void removeSelectedDependency() {
        if (selDepFrom < 0 || model == null) return;
        FGanttTask succ = model.findTask(selDepTo);
        if (succ != null && removeDependencyRaw(succ, selDepFrom)) {
            fireDataChanged();
            fireDependencyRemoved(selDepFrom, selDepTo);
        }
        selDepFrom = -1;
        selDepTo = -1;
        repaint();
    }

    /**
     * {@code FGanttTask.getDependencies()} liefert bewusst eine unveränderliche Sicht
     * (Collections.unmodifiableList) und die Klasse bietet nur {@code addDependency(long)},
     * kein {@code removeDependency(long)}. Da FGanttTask final und Teil der gemeinsam
     * genutzten com.dan.fganttchart-Bibliothek ist, wird hier gezielt und defensiv per
     * Reflection auf die dahinterliegende (tatsächlich mutable) Liste zugegriffen.
     * Sauberer Fix für die Zukunft: FGanttTask.removeDependency(long) upstream ergänzen.
     */
    @SuppressWarnings("unchecked")
    private static boolean removeDependencyRaw(FGanttTask task, long predecessorId) {
        try {
            java.lang.reflect.Field f = FGanttTask.class.getDeclaredField("dependencies");
            f.setAccessible(true);
            List<Long> raw = (List<Long>) f.get(task);
            return raw.remove(Long.valueOf(predecessorId));
        } catch (ReflectiveOperationException ex) {
            return false;
        }
    }

    // ======================================================================================
    // Abhängigkeits-Pfad + Hit-Test
    // ======================================================================================

    /** Orthogonaler Verbindungspfad (rechts vom Vorgänger -> links vom Nachfolger). */
    private Point2D[] dependencyPath(FGanttTask pred, FGanttTask succ) {
        Rectangle2D pb = barBounds(pred, taskRow(pred));
        Rectangle2D sb = barBounds(succ, taskRow(succ));
        double x1 = pb.getMaxX(), y1 = pb.getCenterY();
        double x2 = sb.getX(), y2 = sb.getCenterY();
        double midX = x1 + Math.max(14, (x2 - x1) / 2);
        if (x2 > x1) {
            return new Point2D[]{ new Point2D.Double(x1, y1), new Point2D.Double(midX, y1), new Point2D.Double(midX, y2), new Point2D.Double(x2, y2) };
        }
        // Nachfolger liegt links vom Vorgänger -> Kante muss außen herumgeführt werden
        double aroundX = x1 + 16;
        double aroundY = (y1 + y2) / 2 + rowHeight / 2.0 + 6;
        return new Point2D[]{ new Point2D.Double(x1, y1), new Point2D.Double(aroundX, y1), new Point2D.Double(aroundX, aroundY),
                new Point2D.Double(sb.getX() - 16, aroundY), new Point2D.Double(sb.getX() - 16, y2), new Point2D.Double(x2, y2) };
    }

    private Point2D dependencyMidpoint(long predId, long succId) {
        if (model == null) return null;
        FGanttTask pred = model.findTask(predId), succ = model.findTask(succId);
        if (pred == null || succ == null) return null;
        Point2D[] path = dependencyPath(pred, succ);
        Point2D a = path[path.length / 2 - 1], b = path[path.length / 2];
        return new Point2D.Double((a.getX() + b.getX()) / 2, (a.getY() + b.getY()) / 2);
    }

    private long[] hitTestDependency(Point p) {
        if (model == null) return null;
        for (int i = 0; i < model.getTaskCount(); i++) {
            FGanttTask succ = model.getTask(i);
            for (Long predId : succ.getDependencies()) {
                FGanttTask pred = model.findTask(predId);
                if (pred == null) continue;
                Point2D[] path = dependencyPath(pred, succ);
                for (int k = 0; k < path.length - 1; k++) {
                    if (Line2D.ptSegDist(path[k].getX(), path[k].getY(), path[k + 1].getX(), path[k + 1].getY(), p.x, p.y) <= LINE_HIT_DIST) {
                        return new long[]{ predId, succ.getId() };
                    }
                }
            }
        }
        return null;
    }

    // ======================================================================================
    // Animation
    // ======================================================================================

    private void startReveal() { if (animated) { revealProgress = 0f; ensureRunning(); } else revealProgress = 1f; }

    private void ensureRunning() { if (!timer.isRunning()) timer.start(); }

    private void tick() {
        boolean moving = false;
        if (revealProgress < 1f) { revealProgress += (1f - revealProgress) * animationSpeed + 0.02f; if (revealProgress > 0.999f) revealProgress = 1f; else moving = true; }
        float targetHover = hoverTask != null ? 1f : 0f;
        if (Math.abs(targetHover - hoverProgress) > 0.004f) { hoverProgress += (targetHover - hoverProgress) * 0.25f; moving = true; } else hoverProgress = targetHover;
        repaint();
        if (!moving) timer.stop();
    }

    // ======================================================================================
    // Painting
    // ======================================================================================

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        g2.setColor(backgroundDark);
        g2.fillRect(0, 0, w, h);

        if (model == null || model.getTaskCount() == 0) {
            paintEmpty(g2, w, h);
            g2.dispose();
            return;
        }

        LocalDate rs = model.getRangeStart(), re = model.getRangeEnd();
        paintWeekendsAndGrid(g2, w, h, rs, re);
        paintRowStripes(g2, h);
        paintBars(g2);
        if (showDependencies) paintDependencies(g2);
        if (showToday) paintTodayLine(g2, h, rs, re);
        paintHeader(g2, w, rs, re);
        paintLabelColumn(g2, h);
        if (dragMode == DragMode.LINK) paintLinkPreview(g2);
        if (hoverTask != null && hoverPoint != null && dragMode == DragMode.NONE) paintHoverPopup(g2, w, h);

        g2.dispose();
    }

    private void paintEmpty(Graphics2D g2, int w, int h) {
        g2.setColor(mutedColor);
        g2.setFont(labelFont);
        String msg = "Kein Model gesetzt";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
    }

    private void paintWeekendsAndGrid(Graphics2D g2, int w, int h, LocalDate rs, LocalDate re) {
        long totalDays = ChronoUnit.DAYS.between(rs, re) + 1;
        if (showWeekends) {
            for (long d = 0; d < totalDays; d++) {
                LocalDate date = rs.plusDays(d);
                if (date.getDayOfWeek().getValue() >= 6) {
                    double x = dateToX(date);
                    g2.setColor(weekendColor);
                    g2.fill(new Rectangle2D.Double(x, headerHeight, dayWidth, h - headerHeight));
                }
            }
        }
        if (showGrid) {
            g2.setColor(gridColor);
            long step = timeScale == FGanttTimeScale.MONTHS ? 30 : timeScale == FGanttTimeScale.WEEKS ? 7 : 1;
            for (long d = 0; d <= totalDays; d += step) {
                double x = dateToX(rs.plusDays(d));
                g2.draw(new Line2D.Double(x, headerHeight, x, h));
            }
        }
    }

    private void paintRowStripes(Graphics2D g2, int h) {
        for (int i = 0; i < model.getTaskCount(); i++) {
            if (i % 2 == 1) {
                g2.setColor(FColors.withAlpha(Color.WHITE, 8));
                g2.fillRect(0, rowY(i), getWidth(), rowHeight);
            }
        }
    }

    private void paintBars(Graphics2D g2) {
        for (int i = 0; i < model.getTaskCount(); i++) {
            FGanttTask t = model.getTask(i);
            boolean isDragTarget = (t == dragTask && dragMode != DragMode.LINK && dragMode != DragMode.NONE);
            Rectangle2D b = isDragTarget ? previewBounds(t, i) : barBounds(t, i);
            float reveal = revealProgress;
            Rectangle2D rb = new Rectangle2D.Double(b.getX(), b.getY(), b.getWidth() * reveal, b.getHeight());
            if (t.isMilestone()) paintMilestone(g2, t, rb);
            else paintBar(g2, t, rb, i);
            if (t == hoverTask) paintLinkHandle(g2, b);
            else if (isDragTarget && dragMode == DragMode.MOVE) { /* Handle während Move ausblenden */ }
        }
        if (dragMode == DragMode.MOVE || dragMode == DragMode.RESIZE_LEFT || dragMode == DragMode.RESIZE_RIGHT) {
            // Ghost der Original-Position leicht andeuten
            int row = taskRow(dragTask);
            if (row >= 0) {
                Rectangle2D orig = barBounds2(dragOrigStart, dragOrigEnd, row, dragTask.isMilestone());
                g2.setColor(FColors.withAlpha(Color.WHITE, 30));
                g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{4f, 3f}, 0f));
                g2.draw(new RoundRectangle2D.Double(orig.getX(), orig.getY(), orig.getWidth(), orig.getHeight(), 8, 8));
                g2.setStroke(new BasicStroke(1f));
            }
        }
    }

    private Rectangle2D previewBounds(FGanttTask t, int row) {
        LocalDate s = dragPreviewStart != null ? dragPreviewStart : t.getStart();
        LocalDate e = dragPreviewEnd != null ? dragPreviewEnd : t.getEnd();
        return barBounds2(s, e, row, t.isMilestone());
    }

    private Rectangle2D barBounds2(LocalDate start, LocalDate end, int row, boolean milestone) {
        double x1 = dateToX(start);
        double x2 = milestone ? x1 + rowHeight - 2 * barPad : dateToX(end.plusDays(1));
        double y = rowY(row) + barPad;
        double hh = rowHeight - 2 * barPad;
        return new Rectangle2D.Double(x1, y, Math.max(6, x2 - x1), hh);
    }

    private void paintBar(Graphics2D g2, FGanttTask t, Rectangle2D b, int row) {
        FTaskStatus st = t.getStatus();
        Color top = t.getColorOverride() != null ? FColors.lighten(t.getColorOverride(), 0.15f) : st.getTop();
        Color bottom = t.getColorOverride() != null ? t.getColorOverride() : st.getBottom();
        GradientPaint grad = new GradientPaint(0, (float) b.getY(), top, 0, (float) b.getMaxY(), bottom);
        RoundRectangle2D shape = new RoundRectangle2D.Double(b.getX(), b.getY(), b.getWidth(), b.getHeight(), 10, 10);

        g2.setColor(FColors.withAlpha(Color.BLACK, 60));
        g2.fill(new RoundRectangle2D.Double(b.getX() + 1.5, b.getY() + 2.5, b.getWidth(), b.getHeight(), 10, 10));

        g2.setPaint(grad);
        g2.fill(shape);

        if (showProgress && t.getProgress() > 0) {
            double pw = b.getWidth() * Math.min(1.0, t.getProgress());
            Shape oldClip = g2.getClip();
            g2.clip(shape);
            g2.setColor(FColors.withAlpha(Color.WHITE, 60));
            g2.fill(new Rectangle2D.Double(b.getX(), b.getY(), pw, b.getHeight()));
            g2.setClip(oldClip);
        }

        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(shape);
        g2.setStroke(new BasicStroke(1f));

        if (b.getWidth() > 26) {
            g2.setFont(labelFont.deriveFont(Font.PLAIN, 11f));
            g2.setColor(Color.WHITE);
            String name = clip(g2, t.getName(), (int) b.getWidth() - 10);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(name, (float) (b.getX() + 6), (float) (b.getY() + (b.getHeight() + fm.getAscent() * 0.6) / 2));
        }
    }

    private void paintMilestone(Graphics2D g2, FGanttTask t, Rectangle2D b) {
        double cx = b.getX() + b.getWidth() / 2, cy = b.getCenterY(), r = b.getHeight() / 2;
        Path2D diamond = new Path2D.Double();
        diamond.moveTo(cx, cy - r); diamond.lineTo(cx + r, cy); diamond.lineTo(cx, cy + r); diamond.lineTo(cx - r, cy); diamond.closePath();
        g2.setColor(t.getColorOverride() != null ? t.getColorOverride() : t.getStatus().getBottom());
        g2.fill(diamond);
        g2.setColor(glassRim);
        g2.draw(diamond);
    }

    private void paintLinkHandle(Graphics2D g2, Rectangle2D b) {
        if (!editable) return;
        Point2D c = linkHandleCenter(b);
        float alpha = 0.35f + 0.65f * hoverProgress;
        g2.setColor(FColors.withAlpha(handleColor, (int) (255 * alpha)));
        g2.fill(new Ellipse2D.Double(c.getX() - LINK_HANDLE_R, c.getY() - LINK_HANDLE_R, LINK_HANDLE_R * 2, LINK_HANDLE_R * 2));
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new Ellipse2D.Double(c.getX() - LINK_HANDLE_R, c.getY() - LINK_HANDLE_R, LINK_HANDLE_R * 2, LINK_HANDLE_R * 2));
    }

    private void paintDependencies(Graphics2D g2) {
        for (int i = 0; i < model.getTaskCount(); i++) {
            FGanttTask succ = model.getTask(i);
            for (Long predId : succ.getDependencies()) {
                FGanttTask pred = model.findTask(predId);
                if (pred == null) continue;
                boolean selected = selDepFrom == predId && selDepTo == succ.getId();
                Point2D[] path = dependencyPath(pred, succ);
                g2.setColor(selected ? selectedLinkColor : depLineColor);
                g2.setStroke(new BasicStroke(selected ? 2.2f : 1.6f));
                Path2D p2d = new Path2D.Double();
                p2d.moveTo(path[0].getX(), path[0].getY());
                for (int k = 1; k < path.length; k++) p2d.lineTo(path[k].getX(), path[k].getY());
                g2.draw(p2d);
                paintArrowhead(g2, path[path.length - 2], path[path.length - 1]);
                if (selected) {
                    Point2D mid = dependencyMidpoint(predId, succ.getId());
                    paintDeleteBadge(g2, mid);
                }
            }
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintArrowhead(Graphics2D g2, Point2D from, Point2D to) {
        double ang = Math.atan2(to.getY() - from.getY(), to.getX() - from.getX());
        double size = 6;
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(to.getX(), to.getY());
        arrow.lineTo(to.getX() - size * Math.cos(ang - Math.PI / 6), to.getY() - size * Math.sin(ang - Math.PI / 6));
        arrow.lineTo(to.getX() - size * Math.cos(ang + Math.PI / 6), to.getY() - size * Math.sin(ang + Math.PI / 6));
        arrow.closePath();
        g2.fill(arrow);
    }

    private void paintDeleteBadge(Graphics2D g2, Point2D mid) {
        if (mid == null) return;
        g2.setColor(FColors.withAlpha(Color.BLACK, 190));
        g2.fill(new Ellipse2D.Double(mid.getX() - BADGE_R, mid.getY() - BADGE_R, BADGE_R * 2, BADGE_R * 2));
        g2.setColor(selectedLinkColor);
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(new Ellipse2D.Double(mid.getX() - BADGE_R, mid.getY() - BADGE_R, BADGE_R * 2, BADGE_R * 2));
        g2.setColor(Color.WHITE);
        double s = 3.2;
        g2.draw(new Line2D.Double(mid.getX() - s, mid.getY() - s, mid.getX() + s, mid.getY() + s));
        g2.draw(new Line2D.Double(mid.getX() - s, mid.getY() + s, mid.getX() + s, mid.getY() - s));
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintLinkPreview(Graphics2D g2) {
        if (dragTask == null || linkPreviewPoint == null) return;
        Rectangle2D b = barBounds(dragTask, taskRow(dragTask));
        Point2D from = linkHandleCenter(b);
        g2.setColor(linkPreviewColor);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6f, 5f}, 0f));
        g2.draw(new Line2D.Double(from, linkPreviewPoint));
        g2.setStroke(new BasicStroke(1f));
        g2.fill(new Ellipse2D.Double(linkPreviewPoint.x - 3, linkPreviewPoint.y - 3, 6, 6));

        FGanttTask target = taskAt(new Point((int) linkPreviewPoint.getX(), (int) linkPreviewPoint.getY()));
        if (target != null && target != dragTask) {
            boolean ok = !target.getDependencies().contains(dragTask.getId()) && !createsCycle(dragTask, target);
            Rectangle2D tb = barBounds(target, taskRow(target));
            g2.setColor(ok ? new Color(0x2ECC71) : new Color(0xE74C3C));
            g2.setStroke(new BasicStroke(2.4f));
            g2.draw(new RoundRectangle2D.Double(tb.getX() - 2, tb.getY() - 2, tb.getWidth() + 4, tb.getHeight() + 4, 10, 10));
            g2.setStroke(new BasicStroke(1f));
        }
    }

    private void paintTodayLine(Graphics2D g2, int h, LocalDate rs, LocalDate re) {
        if (todayDate.isBefore(rs) || todayDate.isAfter(re)) return;
        double x = dateToX(todayDate);
        g2.setColor(todayColor);
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(new Line2D.Double(x, headerHeight, x, h));
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintHeader(Graphics2D g2, int w, LocalDate rs, LocalDate re) {
        g2.setColor(FColors.withAlpha(backgroundDark, 255));
        g2.fillRect(0, 0, w, headerHeight);
        g2.setColor(glassRim);
        g2.draw(new Line2D.Double(0, headerHeight, w, headerHeight));

        g2.setFont(headerFont);
        g2.setColor(labelColor);
        long totalDays = ChronoUnit.DAYS.between(rs, re) + 1;
        long step = timeScale == FGanttTimeScale.MONTHS ? 30 : timeScale == FGanttTimeScale.WEEKS ? 7 : 1;
        for (long d = 0; d < totalDays; d += step) {
            LocalDate date = rs.plusDays(d);
            double x = dateToX(date);
            String label = timeScale == FGanttTimeScale.DAYS ? String.valueOf(date.getDayOfMonth())
                    : timeScale == FGanttTimeScale.WEEKS ? "KW" + date.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear())
                    : date.getMonth().toString().substring(0, 3);
            g2.drawString(label, (float) x + 3, headerHeight - 10);
        }
    }

    private void paintLabelColumn(Graphics2D g2, int h) {
        g2.setColor(FColors.withAlpha(backgroundDark, 255));
        g2.fillRect(0, 0, labelColumnWidth, h);
        g2.setColor(glassRim);
        g2.draw(new Line2D.Double(labelColumnWidth, 0, labelColumnWidth, h));

        g2.setFont(labelFont);
        for (int i = 0; i < model.getTaskCount(); i++) {
            FGanttTask t = model.getTask(i);
            g2.setColor(t == hoverTask ? Color.WHITE : labelColor);
            String name = clip(g2, t.getName(), labelColumnWidth - 14);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(name, 8, rowY(i) + (rowHeight + fm.getAscent()) / 2 - 3);
        }
    }

    private void paintHoverPopup(Graphics2D g2, int w, int h) {
        FGanttTask t = hoverTask;
        String l1 = t.getName();
        String l2 = t.isMilestone() ? "Meilenstein · " + t.getStart() : t.getStart() + " → " + t.getEnd() + " (" + t.getDurationDays() + "T)";
        String l3 = "Status: " + t.getStatus().getLabel() + (showProgress ? "  ·  " + Math.round(t.getProgress() * 100) + "%" : "");
        g2.setFont(labelFont);
        FontMetrics fm = g2.getFontMetrics();
        int pw = Math.max(fm.stringWidth(l1), Math.max(fm.stringWidth(l2), fm.stringWidth(l3))) + 20;
        int ph = 3 * (fm.getHeight()) + 14;
        int px = Math.min(hoverPoint.x + 14, w - pw - 4);
        int py = Math.max(4, hoverPoint.y - ph - 10);

        float a = hoverProgress;
        g2.setColor(FColors.withAlpha(Color.BLACK, (int) (200 * a)));
        RoundRectangle2D box = new RoundRectangle2D.Double(px, py, pw, ph, 10, 10);
        g2.fill(box);
        g2.setColor(FColors.withAlpha(glassRim, (int) (255 * a)));
        g2.draw(box);

        g2.setColor(FColors.withAlpha(Color.WHITE, (int) (255 * a)));
        int ty = py + fm.getAscent() + 6;
        g2.drawString(l1, px + 10, ty);
        g2.setColor(FColors.withAlpha(mutedColor, (int) (255 * a)));
        g2.drawString(l2, px + 10, ty + fm.getHeight());
        g2.drawString(l3, px + 10, ty + 2 * fm.getHeight());
    }

    private String clip(Graphics2D g2, String s, int maxWidth) {
        FontMetrics fm = g2.getFontMetrics();
        if (fm.stringWidth(s) <= maxWidth) return s;
        String out = s;
        while (out.length() > 1 && fm.stringWidth(out + "…") > maxWidth) out = out.substring(0, out.length() - 1);
        return out + "…";
    }
}
