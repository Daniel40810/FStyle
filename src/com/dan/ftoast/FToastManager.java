package com.dan.ftoast;

import javax.swing.JLayeredPane;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Verwaltet den Toast-Stapel eines einzelnen Eltern-Fensters: Positionierung
 * in dessen {@code JLayeredPane}, maximale Gleichzeitigkeit mit Warteschlange,
 * automatisches Nachrücken beim Schließen einzelner Toasts.
 *
 * <p>Jedes {@link Window} bekommt genau eine Manager-Instanz (schwach
 * referenziert, damit geschlossene Fenster nicht dauerhaft gehalten werden).
 * Die reine Stapel-Geometrie ({@link #layout}) ist als statische Methode
 * ausgelagert und ohne echtes Fenster testbar.</p>
 */
public final class FToastManager {

    private static final Map<Window, FToastManager> INSTANCES = new WeakHashMap<Window, FToastManager>();

    private final Window owner;
    private FToastPosition defaultPosition = FToastPosition.TOP_RIGHT;
    private int maxVisible = 4;
    private int margin = 16;
    private int spacing = 10;

    private final List<FToast> visible = new ArrayList<FToast>();
    private final Deque<FToast> queue = new ArrayDeque<FToast>();

    private FToastManager(Window owner) {
        this.owner = owner;
        attachOwnerListeners();
    }

    /** Liefert (und legt bei Bedarf an) den Manager für das angegebene Fenster. */
    public static synchronized FToastManager getInstance(Window owner) {
        if (owner == null) {
            throw new IllegalArgumentException("owner darf nicht null sein");
        }
        FToastManager mgr = INSTANCES.get(owner);
        if (mgr == null) {
            mgr = new FToastManager(owner);
            INSTANCES.put(owner, mgr);
        }
        return mgr;
    }

    /** Komfort-Variante: leitet aus einer beliebigen Komponente das Eltern-Fenster ab. */
    public static FToastManager getInstance(Component anyComponent) {
        if (anyComponent == null) {
            throw new IllegalArgumentException("anyComponent darf nicht null sein");
        }
        Window w = (anyComponent instanceof Window)
                ? (Window) anyComponent
                : SwingUtilities.getWindowAncestor(anyComponent);
        if (w == null) {
            throw new IllegalStateException(
                    "Component ist (noch) keinem Window zugeordnet — erst nach add() an ein sichtbares Fenster anzeigen.");
        }
        return getInstance(w);
    }

    // ======================================================================
    // Konfiguration
    // ======================================================================

    public FToastPosition getDefaultPosition() {
        return defaultPosition;
    }

    public void setDefaultPosition(FToastPosition defaultPosition) {
        this.defaultPosition = (defaultPosition != null) ? defaultPosition : FToastPosition.TOP_RIGHT;
    }

    public int getMaxVisible() {
        return maxVisible;
    }

    public void setMaxVisible(int maxVisible) {
        this.maxVisible = Math.max(1, maxVisible);
    }

    public int getMargin() {
        return margin;
    }

    public void setMargin(int margin) {
        this.margin = Math.max(0, margin);
        relayout();
    }

    public int getSpacing() {
        return spacing;
    }

    public void setSpacing(int spacing) {
        this.spacing = Math.max(0, spacing);
        relayout();
    }

    public int getVisibleCount() {
        return visible.size();
    }

    public int getQueuedCount() {
        return queue.size();
    }

    /** Schließt sofort alle sichtbaren und wartenden Toasts (z. B. beim Aufräumen). */
    public void dismissAll() {
        queue.clear();
        for (FToast t : new ArrayList<FToast>(visible)) {
            t.dismiss();
        }
    }

    // ======================================================================
    // Einreihen / Aktivieren
    // ======================================================================

    void enqueue(FToast toast, FToastPosition position) {
        toast.attachManager(this, (position != null) ? position : defaultPosition);
        if (visible.size() < maxVisible) {
            activate(toast);
        } else {
            queue.addLast(toast);
        }
    }

    private void activate(FToast toast) {
        JLayeredPane layer = resolveLayeredPane();
        if (layer == null) {
            throw new IllegalStateException(
                    "Eltern-Fenster besitzt keine JLayeredPane (RootPaneContainer erforderlich, z. B. JFrame/JDialog/FFrame).");
        }
        visible.add(0, toast); // neueste zuerst -> erscheint an der verankerten Kante
        layer.add(toast, JLayeredPane.POPUP_LAYER);
        toast.setSize(toast.getPreferredSize());
        relayout();
        toast.playEnter();
    }

    void onToastDismissed(FToast toast) {
        visible.remove(toast);
        JLayeredPane layer = resolveLayeredPane();
        if (layer != null) {
            layer.remove(toast);
            layer.repaint();
        }
        relayout();
        if (!queue.isEmpty()) {
            activate(queue.pollFirst());
        }
    }

    private JLayeredPane resolveLayeredPane() {
        if (owner instanceof RootPaneContainer) {
            return ((RootPaneContainer) owner).getLayeredPane();
        }
        return null;
    }

    // ======================================================================
    // Geometrie
    // ======================================================================

    void relayout() {
        JLayeredPane layer = resolveLayeredPane();
        if (layer == null || visible.isEmpty()) {
            return;
        }
        Dimension container = layer.getSize();
        List<Dimension> sizes = new ArrayList<Dimension>(visible.size());
        for (FToast t : visible) {
            sizes.add(t.getPreferredSize());
        }
        // Alle Toasts teilen sich dieselbe Anker-Ecke (die des ersten/neuesten Eintrags),
        // gemischte Ecken je Aufruf sind möglich, werden aber im selben Stack nicht getrennt sortiert.
        FToastPosition position = visible.get(0).getAnchorPosition();
        List<Point> points = layout(container, sizes, position, margin, spacing);
        for (int i = 0; i < visible.size(); i++) {
            FToast t = visible.get(i);
            Dimension d = sizes.get(i);
            Point p = points.get(i);
            t.setBounds(p.x, p.y, d.width, d.height);
        }
    }

    /**
     * Reine Stapel-Geometrie ohne Swing-Fenster-Abhängigkeit: berechnet für
     * jeden Toast (in Anzeige-Reihenfolge, Index 0 = neuester/kantennächster)
     * die linke obere Ecke innerhalb von {@code container}.
     */
    static List<Point> layout(Dimension container, List<Dimension> toastSizes,
                               FToastPosition position, int margin, int spacing) {
        List<Point> result = new ArrayList<Point>(toastSizes.size());
        int cursor = position.top ? margin : container.height - margin;
        for (Dimension d : toastSizes) {
            int x = position.left ? margin : container.width - margin - d.width;
            int y = position.top ? cursor : cursor - d.height;
            result.add(new Point(x, y));
            cursor = position.top ? (y + d.height + spacing) : (y - spacing);
        }
        return result;
    }

    // ======================================================================
    // Fenster-Tracking
    // ======================================================================

    private void attachOwnerListeners() {
        owner.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                relayout();
            }
        });
        owner.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                for (FToast t : new ArrayList<FToast>(visible)) {
                    t.dismissImmediate();
                }
                queue.clear();
            }
        });
    }
}
