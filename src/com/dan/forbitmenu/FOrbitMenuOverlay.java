package com.dan.forbitmenu;

import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Zeigt ein {@link FOrbitMenu} als schwebendes Overlay über einem beliebigen
 * Fenster &mdash; ohne {@code JWindow}, ohne Fokus-Flackern.
 *
 * <p>Das Menü wird in die {@link JLayeredPane} des Fensters gehängt, füllt sie
 * vollständig aus und öffnet sich an der Mausposition. Ein Klick ins Leere oder
 * {@code ESC} schließt es wieder; nach dem Ausblenden hängt sich das Overlay
 * selbst aus der Layered Pane aus.</p>
 *
 * <pre>{@code
 * FOrbitMenuOverlay overlay = new FOrbitMenuOverlay(model);
 * FOrbitMenuStyler.playful().apply(overlay.getMenu());
 * overlay.installContextMenu(myPanel);          // Rechtsklick öffnet das Menü
 * // oder programmatisch:
 * overlay.showAt(myPanel, new Point(120, 80));
 * }</pre>
 *
 * @author com.dan
 */
public class FOrbitMenuOverlay {

    private final FOrbitMenu menu;
    private JLayeredPane host;

    public FOrbitMenuOverlay() {
        this(null);
    }

    public FOrbitMenuOverlay(FOrbitMenuModel model) {
        menu = new FOrbitMenu();
        if (model != null) menu.setModel(model);
        menu.setVeilVisible(true);
        menu.setOpaque(false);

        menu.addOrbitMenuListener(new FOrbitMenuListener.Adapter() {
            @Override public void menuClosed(FOrbitMenu m) {
                scheduleDetach();
            }
        });

        // Klick ins Leere schließt
        menu.addMouseListener(new MouseAdapter() {
            @Override public void mouseReleased(MouseEvent e) {
                if (!menu.isOpen()) return;
                Point c = menu.getCenterPoint();
                if (c == null) return;
                double dx = e.getX() - c.x, dy = e.getY() - c.y;
                double outer = menu.getOrbitRadius() + menu.getSatelliteRadius() + 40;
                if (Math.sqrt(dx * dx + dy * dy) > outer) menu.close();
            }
        });
    }

    /** Das umschlossene Menü &mdash; hier Model, Styler und Listener setzen. */
    public FOrbitMenu getMenu() { return menu; }

    // ============================================================== Anzeigen

    /**
     * Hängt das Menü über das Fenster von {@code owner} und öffnet es an
     * {@code pointInOwner} (Koordinaten relativ zu {@code owner}).
     */
    public void showAt(Component owner, Point pointInOwner) {
        if (owner == null) return;
        JRootPane root = SwingUtilities.getRootPane(owner);
        if (root == null) return;

        host = root.getLayeredPane();
        if (menu.getParent() != host) {
            host.add(menu, JLayeredPane.POPUP_LAYER);
        }
        menu.setBounds(0, 0, host.getWidth(), host.getHeight());

        Point p = SwingUtilities.convertPoint(owner, pointInOwner, host);
        menu.setCenterPoint(clampToHost(p));
        menu.goToRoot();
        menu.open();
        menu.requestFocusInWindow();
        host.revalidate();
        host.repaint();
    }

    /** Schließt das Overlay mit Animation. */
    public void hide() {
        menu.close();
    }

    /** Registriert Rechtsklick auf {@code target} als Öffner. */
    public void installContextMenu(final Component target) {
        if (target == null) return;
        target.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { maybeShow(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShow(e); }

            private void maybeShow(MouseEvent e) {
                if (e.isPopupTrigger()) showAt(target, e.getPoint());
            }
        });
    }

    // =============================================================== intern

    private Point clampToHost(Point p) {
        if (host == null) return p;
        int m = menu.getOrbitRadius() + menu.getSatelliteRadius() + 12;
        int x = Math.max(m, Math.min(host.getWidth() - m, p.x));
        int y = Math.max(m, Math.min(host.getHeight() - m, p.y));
        if (host.getWidth() < m * 2)  x = host.getWidth() / 2;
        if (host.getHeight() < m * 2) y = host.getHeight() / 2;
        return new Point(x, y);
    }

    /**
     * Entfernt das Menü aus der Layered Pane, sobald die Schließ-Animation
     * durchgelaufen ist (Polling im EDT, kein eigener Thread).
     */
    private void scheduleDetach() {
        final javax.swing.Timer t = new javax.swing.Timer(60, null);
        t.addActionListener(new java.awt.event.ActionListener() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (menu.getState() == FOrbitState.COLLAPSED) {
                    t.stop();
                    if (host != null) {
                        host.remove(menu);
                        host.revalidate();
                        host.repaint();
                    }
                }
            }
        });
        t.start();
    }
}
