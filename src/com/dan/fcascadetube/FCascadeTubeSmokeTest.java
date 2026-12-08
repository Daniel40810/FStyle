package com.dan.fcascadetube;

import com.dan.ficons.FIconType;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Headless-Smoke-Test der {@code com.dan.fcascadetube}-Familie.
 *
 * <p>Erzwingt alle Paint-Pfade auf ein {@link BufferedImage} und fährt den
 * zyklischen Phasenautomaten ab: Öffnen &rarr; Absteigen (mehrfach) &rarr;
 * Zurücklaufen &rarr; Filtern &rarr; Abschließen &rarr; Schließen. Zusätzlich
 * geprüft: Baumaufbau aus Pfaden, Volumen-Schichtung, gesperrte Knoten,
 * Blatt-gegen-Ordner-Verhalten, BeanInfo-Icons und Property-Round-Trip.</p>
 *
 * <p>Start:
 * {@code java -Djava.awt.headless=true com.dan.fcascadetube.FCascadeTubeSmokeTest}</p>
 *
 * @author com.dan
 */
public final class FCascadeTubeSmokeTest {

    private static int checks;
    private static int failures;

    private FCascadeTubeSmokeTest() { }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        testEnums();
        testNode();
        testModel();
        testSelectionApi();
        testCollapsedPaint();
        testBeanInfoIcons();
        testPropertyDescriptors();
        testStylerPresets();
        testCascadeLifecycle();
        testDeepAndBack();

        System.out.println();
        System.out.println("Prüfungen: " + checks + ", Fehler: " + failures);
        if (failures > 0) System.exit(1);
        System.out.println("FCascadeTube Smoke-Test bestanden.");
    }

    // ============================================================ Tests

    private static void testEnums() {
        for (FCascadeTint t : FCascadeTint.values()) {
            boolean ok = true;
            for (double v = -0.5; v <= 1.5; v += 0.05) {
                if (t.colorAt(v) == null) { ok = false; break; }
            }
            check("Tint " + t + " liefert überall Farben", ok);
            check("Tint " + t + " hat Tropfenfarbe", t.dropColor() != null);
            check("Tint " + t + " hat Label", t.getLabel().length() > 0);
        }
        check("LTR-Vorzeichen", FCascadeFlow.LEFT_TO_RIGHT.getSign() == 1);
        check("RTL-Vorzeichen", FCascadeFlow.RIGHT_TO_LEFT.getSign() == -1);
        for (FCascadePhase p : FCascadePhase.values()) check("Phase " + p, p != null);
    }

    private static void testNode() {
        FCascadeNode root = new FCascadeNode("Wurzel");
        FCascadeNode a = root.addChild("A");
        FCascadeNode b = a.addChild("B", "bval");

        check("addChild liefert das Kind", "A".equals(a.getLabel()));
        check("Kindanzahl", root.getChildCount() == 1 && a.getChildCount() == 1);
        check("isLeaf", b.isLeaf() && !a.isLeaf());
        check("getParent", b.getParent() == a && a.getParent() == root);
        check("getDepth", b.getDepth() == 2 && root.getDepth() == 0);
        check("getPath", b.getPath().size() == 3 && b.getPath().get(0) == root);
        check("indexOfChild", a.indexOfChild(b) == 0);
        check("Wert fällt auf Label zurück", "A".equals(a.getValue()));
        check("Wert explizit", "bval".equals(b.getValue()));

        check("Volumen geklemmt", new FCascadeNode("x").withVolume(99).getVolume() <= 5.0);
        check("Volumen Minimum", new FCascadeNode("x").withVolume(0.0).getVolume() >= 0.15);
        check("Selbst-Anhängen wird ignoriert", root.addChild(root) == root
                && root.getChildCount() == 1);
        check("null-Kind ist harmlos", root.addChild((FCascadeNode) null) == null);

        FCascadeNode multi = new FCascadeNode("M").addLeaves("x", "y", "z");
        check("addLeaves gibt den Elternknoten zurück", multi.getChildCount() == 3);

        check("matches leer", b.matches(""));
        check("matches Label", b.matches("b"));
        check("matches Wert", b.matches("bval"));
        b.setDetail("Detailtext");
        check("matches Detail", b.matches("detailt"));
        check("matches negativ", !b.matches("zzzzz"));

        root.removeChild(a);
        check("removeChild löst die Verbindung", root.getChildCount() == 0 && a.getParent() == null);
        multi.clearChildren();
        check("clearChildren", multi.getChildCount() == 0);

        try {
            new FCascadeNode("x").getChildren().add(new FCascadeNode("y"));
            check("getChildren ist unveränderlich", false);
        } catch (UnsupportedOperationException ex) {
            check("getChildren ist unveränderlich", true);
        }
    }

    private static void testModel() {
        DefaultFCascadeTubeModel m = DefaultFCascadeTubeModel.ofPaths("/",
                "A/B/C", "A/B/D", "A/E", "F");
        check("Wurzel hat 2 Kinder", m.getRoot().getChildCount() == 2);
        check("Pfade werden zusammengeführt",
              m.getRoot().getChild(0).getChildCount() == 2);
        check("Maximale Tiefe", m.getMaxDepth() == 3);
        check("Knotenanzahl", m.getTotalNodeCount() == 6);
        check("Blätter", m.getLeaves().size() == 4);

        check("findByValue", m.findByValue("C") != null);
        check("findByValue negativ", m.findByValue("gibtsnicht") == null);

        DefaultFCascadeTubeModel flat = DefaultFCascadeTubeModel.of("a", "b", "c");
        check("Flache Liste", flat.getRoot().getChildCount() == 3 && flat.getMaxDepth() == 1);

        DefaultFCascadeTubeModel empty = new DefaultFCascadeTubeModel();
        check("Leeres Model", empty.getRoot() != null
                && empty.getRoot().getChildCount() == 0
                && empty.getMaxDepth() == 0
                && empty.getTotalNodeCount() == 0);

        empty.setRoot(null);
        check("setRoot(null) ersetzt durch leere Wurzel", empty.getRoot() != null);

        DefaultFCascadeTubeModel odd = DefaultFCascadeTubeModel.ofPaths("/", "", null, "//X//");
        check("Leere Segmente werden übersprungen", odd.getRoot().getChildCount() == 1);
        check("ofPaths ohne Trenner nutzt /", DefaultFCascadeTubeModel
                .ofPaths(null, "P/Q").getRoot().getChildCount() == 1);
    }

    private static void testSelectionApi() {
        FCascadeTube c = new FCascadeTube();
        DefaultFCascadeTubeModel m = DefaultFCascadeTubeModel.ofPaths("/", "A/B/C");
        c.setModel(m);

        check("Anfangs keine Auswahl", c.getSelectedNode() == null
                && c.getSelectedDepth() == 0
                && c.getSelectedPathString().length() == 0);

        FCascadeNode leaf = m.findByValue("C");
        c.setSelectedNode(leaf);
        check("setSelectedNode setzt den Pfad", c.getSelectedDepth() == 3);
        check("Pfadtext", "A › B › C".equals(c.getSelectedPathString()));
        check("Ausgewählter Wert", "C".equals(c.getSelectedValue()));

        c.setPathSeparator(" / ");
        check("Eigener Trenner", "A / B / C".equals(c.getSelectedPathString()));

        try {
            c.getSelectedPath().add(new FCascadeNode("x"));
            check("getSelectedPath ist unveränderlich", false);
        } catch (UnsupportedOperationException ex) {
            check("getSelectedPath ist unveränderlich", true);
        }

        c.clearSelection();
        check("clearSelection", c.getSelectedNode() == null && c.getSelectedDepth() == 0);

        c.setSelectedNode(null);
        check("setSelectedNode(null) ist harmlos", c.getSelectedNode() == null);
        c.setSelectedPath(null);
        check("setSelectedPath(null) ist harmlos", c.getSelectedDepth() == 0);
    }

    private static void testCollapsedPaint() {
        FCascadeTube c = new FCascadeTube();
        c.setModel(buildModel());
        c.setSize(340, 40);

        paint(c, "geschlossen (Standard)");
        for (FCascadeTint t : FCascadeTint.values()) {
            c.setTint(t);
            paint(c, "geschlossen (Tint " + t + ")");
        }
        c.setSelectedNode(((DefaultFCascadeTubeModel) c.getModel()).findByValue("HCl"));
        paint(c, "geschlossen (Auswahl gesetzt)");
        c.setFlow(FCascadeFlow.RIGHT_TO_LEFT);
        paint(c, "geschlossen (RTL)");
        c.setFlow(FCascadeFlow.LEFT_TO_RIGHT);
        c.setEnabled(false);
        paint(c, "geschlossen (deaktiviert)");
        c.setEnabled(true);
        c.setPlaceholder("");
        paint(c, "geschlossen (leerer Platzhalter)");

        c.setSize(52, 12);
        paint(c, "geschlossen (winzig)");
        c.setSize(1000, 120);
        paint(c, "geschlossen (groß)");
    }

    private static void testBeanInfoIcons() {
        FCascadeTubeBeanInfo bi = new FCascadeTubeBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        check("Icon 16x16", i16 != null && i16.getWidth(null) == 16);
        check("Icon 32x32", i32 != null && i32.getWidth(null) == 32);
        check("Icon mono 16x16", bi.getIcon(BeanInfo.ICON_MONO_16x16) != null);
        check("Unbekannte Icon-Art -> null", bi.getIcon(4711) == null);
        check("BeanDescriptor", bi.getBeanDescriptor() != null
                && bi.getBeanDescriptor().getBeanClass() == FCascadeTube.class);
    }

    private static void testPropertyDescriptors() throws Exception {
        PropertyDescriptor[] pds = new FCascadeTubeBeanInfo().getPropertyDescriptors();
        check("Property-Descriptoren vorhanden", pds.length >= 28);

        FCascadeTube c = new FCascadeTube();
        c.setSize(300, 38);
        for (PropertyDescriptor pd : pds) {
            Method get = pd.getReadMethod();
            Method set = pd.getWriteMethod();
            if (get == null) {
                check("Getter für " + pd.getName(), false);
                continue;
            }
            Object v = get.invoke(c);
            if (set != null && v != null) set.invoke(c, v);
        }
        check("Property-Round-Trip", true);
        paint(c, "nach Property-Round-Trip");
    }

    private static void testStylerPresets() {
        FCascadeTube c = new FCascadeTube();
        c.setModel(buildModel());
        c.setSize(340, 40);

        FCascadeTubeStyler[] all = {
            FCascadeTubeStyler.defaults(),  FCascadeTubeStyler.laboratory(),
            FCascadeTubeStyler.indicator(), FCascadeTubeStyler.mineral(),
            FCascadeTubeStyler.minimal(),   FCascadeTubeStyler.fromTheme()
        };
        for (FCascadeTubeStyler st : all) {
            st.apply(c);
            st.copy().apply(c);
            paint(c, "Styler-Preset");
        }
        check("Alle Styler-Presets angewendet", true);

        FCascadeTubeStyler.defaults().apply(null);
        check("Styler.apply(null) ist harmlos", true);
    }

    /** Öffnen, absteigen, abschließen, schließen. */
    private static void testCascadeLifecycle() throws Exception {
        final FCascadeTube c = new FCascadeTube();
        c.setModel(buildModel());
        FCascadeTubeStyler.laboratory().apply(c);
        c.setFillSeconds(0.15);
        c.setDropSeconds(0.12);

        FCascadeTubePopup popup = openIn(c, 1080, 800);
        if (popup == null) return;

        check("Phase nach openCascade", c.getPhase() == FCascadePhase.OPENING);

        int guard = 0;
        while (c.getPhase() == FCascadePhase.OPENING && guard++ < 500) {
            tick(popup);
            paint(popup, "Overlay OPENING");
        }
        check("READY erreicht", c.getPhase() == FCascadePhase.READY);
        check("Eine Ebene sichtbar", levelCount(popup) == 1);

        // ---- Tastatur: Schicht wählen ----
        invoke(popup, "step", new Class[] { int.class }, new Object[] { Integer.valueOf(1) });
        for (int i = 0; i < 15; i++) tick(popup);
        paint(popup, "Overlay READY (Hover)");

        // ---- Filter ----
        setField(popup, "filter", "säu");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 20; i++) tick(popup);
        paint(popup, "Overlay READY (gefiltert)");

        setField(popup, "filter", "zzz");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 20; i++) tick(popup);
        paint(popup, "Overlay READY (Filter ohne Treffer)");

        setField(popup, "filter", "");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 15; i++) tick(popup);

        // ---- Absteigen in einen Ordner ----
        invoke(popup, "descend", new Class[] { int.class }, new Object[] { Integer.valueOf(0) });
        check("Phase POURING", c.getPhase() == FCascadePhase.POURING);
        check("Zweite Ebene angelegt", levelCount(popup) == 2);

        guard = 0;
        while (c.getPhase() == FCascadePhase.POURING && guard++ < 600) {
            tick(popup);
            paint(popup, "Overlay POURING");
        }
        check("Nach dem Eingießen wieder READY", c.getPhase() == FCascadePhase.READY);

        // ---- Noch eine Ebene tiefer ----
        invoke(popup, "descend", new Class[] { int.class }, new Object[] { Integer.valueOf(0) });
        guard = 0;
        while (c.getPhase() == FCascadePhase.POURING && guard++ < 600) tick(popup);
        check("Dritte Ebene", levelCount(popup) == 3);
        paint(popup, "Overlay READY (drei Ebenen)");

        // ---- Blatt wählen: schließt ab ----
        invoke(popup, "commit", new Class[] { int.class }, new Object[] { Integer.valueOf(0) });
        check("Phase COMMITTING", c.getPhase() == FCascadePhase.COMMITTING);
        check("Auswahl sofort gesetzt", c.getSelectedNode() != null);
        check("Pfadtiefe 3", c.getSelectedDepth() == 3);

        guard = 0;
        while (c.getPhase() == FCascadePhase.COMMITTING && guard++ < 600) {
            tick(popup);
            paint(popup, "Overlay COMMITTING");
        }
        check("Phase CLOSING", c.getPhase() == FCascadePhase.CLOSING);

        guard = 0;
        while (c.isCascadeOpen() && guard++ < 600) {
            tick(popup);
            if (popup.getWidth() > 0) paint(popup, "Overlay CLOSING");
        }
        check("Overlay ausgehängt", !c.isCascadeOpen());
        check("Phase wieder CLOSED", c.getPhase() == FCascadePhase.CLOSED);

        c.removeNotify();
        check("removeNotify räumt auf", !c.isCascadeOpen());
    }

    /** Tief absteigen, zurücklaufen, gesperrte Knoten, RTL-Layout. */
    private static void testDeepAndBack() throws Exception {
        final FCascadeTube c = new FCascadeTube();
        c.setModel(buildModel());
        c.setFillSeconds(0.10);
        c.setDropSeconds(0.08);
        c.setMaxTubes(2);                        // erzwingt das Ausblenden früherer Röhrchen

        FCascadeTubePopup popup = openIn(c, 1000, 780);
        if (popup == null) return;

        int guard = 0;
        while (c.getPhase() == FCascadePhase.OPENING && guard++ < 500) tick(popup);

        // Zwei Ebenen tiefer
        invoke(popup, "descend", new Class[] { int.class }, new Object[] { Integer.valueOf(0) });
        guard = 0;
        while (c.getPhase() == FCascadePhase.POURING && guard++ < 600) tick(popup);
        invoke(popup, "descend", new Class[] { int.class }, new Object[] { Integer.valueOf(0) });
        guard = 0;
        while (c.getPhase() == FCascadePhase.POURING && guard++ < 600) tick(popup);
        check("Drei Ebenen bei maxTubes=2", levelCount(popup) == 3);
        paint(popup, "Overlay mit ausgeblendeten Röhrchen");

        // RTL muss ebenso malen
        c.setFlow(FCascadeFlow.RIGHT_TO_LEFT);
        for (int i = 0; i < 10; i++) tick(popup);
        paint(popup, "Overlay RTL");
        c.setFlow(FCascadeFlow.LEFT_TO_RIGHT);

        // ---- Zurücklaufen ----
        invoke(popup, "goBackTo", new Class[] { int.class }, new Object[] { Integer.valueOf(1) });
        check("Phase DRAINING", c.getPhase() == FCascadePhase.DRAINING);
        guard = 0;
        while (c.getPhase() == FCascadePhase.DRAINING && guard++ < 900) {
            tick(popup);
            paint(popup, "Overlay DRAINING");
        }
        check("Zurück auf einer Ebene", levelCount(popup) == 1);
        check("Wieder READY", c.getPhase() == FCascadePhase.READY);

        // ---- Gesperrter Knoten lässt sich nicht wählen ----
        int blocked = indexOfDisabledTop(c);
        if (blocked >= 0) {
            Object before = c.getSelectedValue();
            invoke(popup, "descend", new Class[] { int.class },
                   new Object[] { Integer.valueOf(blocked) });
            check("Gesperrter Knoten wird ignoriert",
                  c.getPhase() == FCascadePhase.READY
               && levelCount(popup) == 1
               && (before == null ? c.getSelectedValue() == null
                                  : before.equals(c.getSelectedValue())));
        }

        // ---- Ein Blatt auf oberster Ebene schließt direkt ab ----
        int leafTop = indexOfTopLeaf(c);
        if (leafTop >= 0) {
            invoke(popup, "descend", new Class[] { int.class },
                   new Object[] { Integer.valueOf(leafTop) });
            check("Blatt auf Ebene 1 schließt ab", c.getPhase() == FCascadePhase.COMMITTING);
            guard = 0;
            while (c.isCascadeOpen() && guard++ < 900) tick(popup);
            check("Danach geschlossen", !c.isCascadeOpen());
            check("Pfadtiefe 1", c.getSelectedDepth() == 1);
        }

        c.removeNotify();
    }

    // ============================================================ Hilfen

    private static FCascadeTubePopup openIn(final FCascadeTube c, int w, int h)
            throws Exception {
        JRootPane root = new JRootPane();
        root.setSize(w, h);
        JPanel content = new JPanel(null);
        root.setContentPane(content);
        c.setBounds(60, 40, 340, 40);
        content.add(c);
        root.doLayout();
        root.getLayeredPane().doLayout();
        content.doLayout();

        SwingUtilities.invokeAndWait(new Runnable() {
            @Override public void run() { c.openCascade(); }
        });
        if (!c.isCascadeOpen()) {
            System.out.println("  [übersprungen] Kein LayeredPane verfügbar – Overlay-Test entfällt.");
            return null;
        }

        FCascadeTubePopup popup = null;
        for (java.awt.Component comp : root.getLayeredPane().getComponents()) {
            if (comp instanceof FCascadeTubePopup) popup = (FCascadeTubePopup) comp;
        }
        check("Overlay eingehängt", popup != null);
        if (popup == null) return null;
        popup.setSize(w, h);
        stopInternalTimer(popup);
        return popup;
    }

    @SuppressWarnings("unchecked")
    private static int levelCount(FCascadeTubePopup p) throws Exception {
        return ((List<Object>) getField(p, "levels")).size();
    }

    private static int indexOfDisabledTop(FCascadeTube c) {
        FCascadeNode root = c.getModel() == null ? null : c.getModel().getRoot();
        if (root == null) return -1;
        for (int i = 0; i < root.getChildCount(); i++) {
            FCascadeNode n = root.getChild(i);
            if (n != null && !n.isEnabled()) return i;
        }
        return -1;
    }

    private static int indexOfTopLeaf(FCascadeTube c) {
        FCascadeNode root = c.getModel() == null ? null : c.getModel().getRoot();
        if (root == null) return -1;
        for (int i = 0; i < root.getChildCount(); i++) {
            FCascadeNode n = root.getChild(i);
            if (n != null && n.isLeaf() && n.isEnabled()) return i;
        }
        return -1;
    }

    private static DefaultFCascadeTubeModel buildModel() {
        DefaultFCascadeTubeModel m = new DefaultFCascadeTubeModel();

        FCascadeNode säuren = m.addTop("Säuren");
        säuren.withIcon(FIconType.DATABASE).withVolume(1.4)
              .withColor(new Color(0xC8, 0x4A, 0x3A));
        FCascadeNode stark = säuren.addChild("Stark");
        stark.addChild("Salzsäure", "HCl").withDetail("37 %");
        stark.addChild("Schwefelsäure", "H2SO4").withVolume(1.6);
        säuren.addChild("Schwach").addChild("Essigsäure", "AcOH");

        FCascadeNode basen = m.addTop("Basen");
        basen.addChild("Natronlauge", "NaOH");
        basen.addChild("Kalilauge", "KOH");

        m.addTop("Direktwahl", "direct").withDetail("Blatt auf oberster Ebene");

        FCascadeNode locked = m.addTop("Gesperrt", "locked");
        locked.setEnabled(false);
        locked.addChild("unerreichbar");

        m.refresh();
        return m;
    }

    private static void paint(JComponent c, String what) {
        int w = Math.max(1, c.getWidth());
        int h = Math.max(1, c.getHeight());
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            c.paint(g);
        } catch (RuntimeException ex) {
            failures++;
            System.out.println("FEHLER beim Malen (" + what + "): " + ex);
            ex.printStackTrace(System.out);
        } finally {
            g.dispose();
        }
        checks++;
    }

    private static void tick(FCascadeTubePopup p) throws Exception {
        invoke(p, "tick", new Class[0], new Object[0]);
    }

    private static void stopInternalTimer(FCascadeTubePopup p) throws Exception {
        java.lang.reflect.Field f = FCascadeTubePopup.class.getDeclaredField("timer");
        f.setAccessible(true);
        javax.swing.Timer t = (javax.swing.Timer) f.get(p);
        if (t != null) t.stop();
    }

    private static void invoke(Object target, String name, Class<?>[] sig, Object[] args)
            throws Exception {
        Method m = target.getClass().getDeclaredMethod(name, sig);
        m.setAccessible(true);
        m.invoke(target, args);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static Object getField(Object target, String name) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    private static void check(String what, boolean ok) {
        checks++;
        if (!ok) {
            failures++;
            System.out.println("FEHLER: " + what);
        } else {
            System.out.println("  ok  " + what);
        }
    }
}
