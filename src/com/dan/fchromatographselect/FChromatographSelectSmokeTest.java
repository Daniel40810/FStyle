package com.dan.fchromatographselect;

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

/**
 * Headless-Smoke-Test der {@code com.dan.fchromatographselect}-Familie.
 *
 * <p>Erzwingt alle Paint-Pfade auf ein {@link BufferedImage}, durchläuft den
 * kompletten Phasenautomaten (Entwicklung &rarr; fertig &rarr; Elution &rarr;
 * Schließen) inklusive Filter, Spur- und Bandenwechsel per Tastatur sowie
 * Abbruch der Entwicklung, prüft die Physik der Front (Washburn) und die
 * Bandenmigration, die BeanInfo-Icons in beiden Größen und den
 * Property-Round-Trip.</p>
 *
 * <p>Start:
 * {@code java -Djava.awt.headless=true com.dan.fchromatographselect.FChromatographSelectSmokeTest}</p>
 *
 * @author com.dan
 */
public final class FChromatographSelectSmokeTest {

    private static int checks;
    private static int failures;

    private FChromatographSelectSmokeTest() { }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        testEnums();
        testBandAndLane();
        testModel();
        testDerivations();
        testCollapsedPaint();
        testBeanInfoIcons();
        testPropertyDescriptors();
        testStylerPresets();
        testPopupLifecycle();
        testWashburnAndMigration();

        System.out.println();
        System.out.println("Prüfungen: " + checks + ", Fehler: " + failures);
        if (failures > 0) System.exit(1);
        System.out.println("FChromatographSelect Smoke-Test bestanden.");
    }

    // ============================================================ Tests

    private static void testEnums() {
        // Farbrampen dürfen an keiner Stelle werfen oder null liefern
        for (FSolventTint t : FSolventTint.values()) {
            boolean ok = true;
            for (double v = -0.5; v <= 1.5; v += 0.05) {
                if (t.colorAt(v) == null) { ok = false; break; }
            }
            check("Tint " + t + " liefert überall Farben", ok);
            check("Tint " + t + " hat Laufmittelfarbe", t.solventColor() != null);
            check("Tint " + t + " hat Label", t.getLabel().length() > 0);
        }
        check("ASCENDING ist aufsteigend", FCapillaryFlow.ASCENDING.isAscending());
        check("DESCENDING ist nicht aufsteigend", !FCapillaryFlow.DESCENDING.isAscending());
        for (FDevelopPhase p : FDevelopPhase.values()) check("Phase " + p, p != null);
    }

    private static void testBandAndLane() {
        FCapillaryBand b = new FCapillaryBand("Chlorophyll a", "chl", 0.44, 1.0);
        check("hasRf", b.hasRf());
        check("Rf geklemmt oben", new FCapillaryBand("x", "x", 9.0).getRf() == 1.0);
        check("Rf geklemmt unten", new FCapillaryBand("x", "x", -9.0).getRf() == 0.0);
        check("NaN bleibt NaN", !new FCapillaryBand("x").hasRf());
        check("Intensität geklemmt", new FCapillaryBand("x").withIntensity(9).getIntensity() == 1.0);
        check("Diffusion geklemmt", new FCapillaryBand("x").withDiffusion(0.0).getDiffusion() >= 0.25);
        check("Lane nie negativ", new FCapillaryBand("x").withLane(-5).getLane() == 0);
        check("Wert fällt auf Label zurück", "Test".equals(new FCapillaryBand("Test").getValue()));

        check("matches leer", b.matches(""));
        check("matches Label", b.matches("chloro"));
        check("matches Rf", b.matches("0.44"));
        check("matches negativ", !b.matches("xyzzy"));
        b.setDetail("blaugrün");
        check("matches Detail", b.matches("blaug"));
        check("formatRf ohne Rf", "–".equals(new FCapillaryBand("x").formatRf()));

        FCapillaryLane l = new FCapillaryLane("Extrakt", Color.RED, 9.0);
        check("Lane-Speed geklemmt", l.getSpeed() <= 2.0);
        check("Lane-Breite geklemmt", new FCapillaryLane("x").getWidthFactor() == 1.0);
        check("Lane-Kopie", l.copy().getName().equals("Extrakt"));
        check("numbered(3)", FCapillaryLane.numbered(3).length == 3);
        check("numbered(0) liefert 1", FCapillaryLane.numbered(0).length == 1);
    }

    private static void testModel() {
        DefaultFChromatographSelectModel m = new DefaultFChromatographSelectModel();
        m.add("A", "a", 0.8);
        m.add("B", "b");
        m.add("C", "c", 0.2);

        check("Anzahl", m.getBandCount() == 3);
        check("indexOfValue", m.indexOfValue("b") == 1);
        check("Auto-Spur vorhanden", m.getLaneCount() >= 1 && m.getLane(0) != null);

        m.spread(0.10, 0.90);
        check("spread füllt nur Lücken",
              m.getBand(0).getRf() == 0.8 && m.getBand(2).getRf() == 0.2
           && m.getBand(1).hasRf());

        m.decayIntensity(1.0, 0.2);
        check("decayIntensity absteigend",
              m.getBand(0).getIntensity() > m.getBand(2).getIntensity());

        m.distributeLanes(2);
        check("distributeLanes", m.getBand(0).getLane() == 0 && m.getBand(1).getLane() == 1);
        check("Auto-Spuren wachsen mit", m.getLaneCount() == 2);

        m.setLanes(new FCapillaryLane("X"), new FCapillaryLane("Y"), new FCapillaryLane("Z"));
        check("Explizite Spuren", m.getLaneCount() == 3);
        check("Lane-Index geklemmt", m.getLane(99) != null && m.getLane(-1) != null);

        m.setSelectedIndex(1);
        check("Auswahl", m.getSelectedIndex() == 1 && "b".equals(m.getSelectedValue()));
        m.setSelectedIndex(42);
        check("Ungültige Auswahl -> -1", m.getSelectedIndex() == -1);

        m.remove(0);
        check("Nach remove", m.getBandCount() == 2);
        m.clear();
        check("Nach clear", m.getBandCount() == 0 && m.getLaneCount() >= 1);

        DefaultFChromatographSelectModel empty = new DefaultFChromatographSelectModel();
        empty.spread();
        empty.decayIntensity(1, 0);
        empty.distributeLanes(3);
        check("Leeres Model ist robust", empty.getBandCount() == 0);
    }

    private static void testDerivations() {
        FChromatographSelect c = new FChromatographSelect();
        DefaultFChromatographSelectModel m = DefaultFChromatographSelectModel.of("a", "b", "c");
        c.setModel(m);

        // Ohne Rf werden die Banden innerhalb ihrer Spur verteilt
        check("rfOf verteilt aufsteigend", c.rfOf(0) < c.rfOf(2));
        check("rfOf im Bereich", c.rfOf(0) >= 0.0 && c.rfOf(2) <= 1.0);
        check("rfOf robust bei Unfug", c.rfOf(-1) >= 0.0 && c.rfOf(99) >= 0.0);
        check("laneOf geklemmt", c.laneOf(99) == 0);
        check("colorOf liefert Farbe", c.colorOf(0) != null && c.colorOf(99) != null);

        m.getBand(1).setLane(7);                     // über die Spuranzahl hinaus
        check("Zu großer Lane-Index wird geklemmt", c.laneOf(1) < Math.max(1, m.getLaneCount()));
    }

    private static void testCollapsedPaint() {
        FChromatographSelect c = new FChromatographSelect();
        c.setModel(buildModel());
        c.setSize(300, 40);

        paint(c, "geschlossen (Standard)");
        for (FSolventTint t : FSolventTint.values()) {
            c.setTint(t);
            paint(c, "geschlossen (Tint " + t + ")");
        }
        c.setSelectedIndex(2);
        paint(c, "geschlossen (Auswahl gesetzt)");
        c.setFlow(FCapillaryFlow.DESCENDING);
        paint(c, "geschlossen (absteigend)");
        c.setEnabled(false);
        paint(c, "geschlossen (deaktiviert)");
        c.setEnabled(true);
        c.setPlaceholder("");
        paint(c, "geschlossen (leerer Platzhalter)");

        c.setSize(48, 12);
        paint(c, "geschlossen (winzig)");
        c.setSize(1000, 120);
        paint(c, "geschlossen (groß)");
    }

    private static void testBeanInfoIcons() {
        FChromatographSelectBeanInfo bi = new FChromatographSelectBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        check("Icon 16x16", i16 != null && i16.getWidth(null) == 16);
        check("Icon 32x32", i32 != null && i32.getWidth(null) == 32);
        check("Icon mono 16x16", bi.getIcon(BeanInfo.ICON_MONO_16x16) != null);
        check("Unbekannte Icon-Art -> null", bi.getIcon(4711) == null);
        check("BeanDescriptor", bi.getBeanDescriptor() != null
                && bi.getBeanDescriptor().getBeanClass() == FChromatographSelect.class);
    }

    private static void testPropertyDescriptors() throws Exception {
        PropertyDescriptor[] pds = new FChromatographSelectBeanInfo().getPropertyDescriptors();
        check("Property-Descriptoren vorhanden", pds.length >= 30);

        FChromatographSelect c = new FChromatographSelect();
        c.setSize(280, 38);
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
        FChromatographSelect c = new FChromatographSelect();
        c.setModel(buildModel());
        c.setSize(300, 40);

        FChromatographSelectStyler[] all = {
            FChromatographSelectStyler.defaults(), FChromatographSelectStyler.tlc(),
            FChromatographSelectStyler.uvLamp(),   FChromatographSelectStyler.iodine(),
            FChromatographSelectStyler.minimal(),  FChromatographSelectStyler.fromTheme()
        };
        for (FChromatographSelectStyler st : all) {
            st.apply(c);
            st.copy().apply(c);
            paint(c, "Styler-Preset");
        }
        check("Alle Styler-Presets angewendet", true);

        FChromatographSelectStyler.defaults().apply(null);
        check("Styler.apply(null) ist harmlos", true);
    }

    /**
     * Fährt das Overlay durch alle Phasen. Ein {@code JFrame} wäre headless nicht
     * konstruierbar, ein {@link JRootPane} dagegen schon &mdash; und genau den
     * braucht {@code SwingUtilities.getRootPane(..)}, um die
     * {@code JLayeredPane} zu finden.
     */
    private static void testPopupLifecycle() throws Exception {
        final FChromatographSelect c = new FChromatographSelect();
        c.setModel(buildModel());
        FChromatographSelectStyler.tlc().apply(c);
        c.setDevelopSeconds(0.3);

        FChromatographSelectPopup popup = openIn(c, 1040, 800);
        if (popup == null) return;

        check("Phase nach openColumn", c.getPhase() == FDevelopPhase.DEVELOPING);

        int guard = 0;
        while (c.getPhase() == FDevelopPhase.DEVELOPING && guard++ < 500) {
            tick(popup);
            paint(popup, "Overlay DEVELOPING");
        }
        check("DEVELOPED erreicht", c.getPhase() == FDevelopPhase.DEVELOPED);

        for (int i = 0; i < 40; i++) tick(popup);
        paint(popup, "Overlay DEVELOPED");

        // ---- Tastatur: Bande und Spur ----
        invoke(popup, "step", new Class[] { int.class }, new Object[] { Integer.valueOf(1) });
        for (int i = 0; i < 15; i++) tick(popup);
        paint(popup, "Overlay DEVELOPED (Bande per Tastatur)");

        invoke(popup, "stepLane", new Class[] { int.class }, new Object[] { Integer.valueOf(1) });
        for (int i = 0; i < 15; i++) tick(popup);
        paint(popup, "Overlay DEVELOPED (Spur gewechselt)");

        invoke(popup, "stepLane", new Class[] { int.class }, new Object[] { Integer.valueOf(-1) });
        for (int i = 0; i < 10; i++) tick(popup);

        // ---- Filter, auch numerisch ----
        setField(popup, "filter", "0.4");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 25; i++) tick(popup);
        paint(popup, "Overlay DEVELOPED (Rf-Filter)");

        setField(popup, "filter", "zzz");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 25; i++) tick(popup);
        paint(popup, "Overlay DEVELOPED (Filter ohne Treffer)");

        setField(popup, "filter", "");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 20; i++) tick(popup);

        // ---- Absteigender Lauf muss ebenso malen ----
        c.setFlow(FCapillaryFlow.DESCENDING);
        for (int i = 0; i < 10; i++) tick(popup);
        paint(popup, "Overlay DEVELOPED (absteigend)");
        c.setFlow(FCapillaryFlow.ASCENDING);

        // ---- ELUTING inklusive Blitz ----
        invoke(popup, "elute", new Class[] { int.class }, new Object[] { Integer.valueOf(1) });
        check("Phase ELUTING", c.getPhase() == FDevelopPhase.ELUTING);
        guard = 0;
        while (c.getPhase() == FDevelopPhase.ELUTING && guard++ < 600) {
            tick(popup);
            paint(popup, "Overlay ELUTING");
        }
        check("Auswahl übernommen", c.getSelectedIndex() == 1);
        check("Phase CLOSING", c.getPhase() == FDevelopPhase.CLOSING);

        guard = 0;
        while (c.isColumnOpen() && guard++ < 600) {
            tick(popup);
            if (popup.getWidth() > 0) paint(popup, "Overlay CLOSING");
        }
        check("Overlay ausgehängt", !c.isColumnOpen());
        check("Phase wieder CLOSED", c.getPhase() == FDevelopPhase.CLOSED);

        // ---- Gesperrte Bande darf nicht wählbar sein ----
        FChromatographSelectPopup p2 = openIn(c, 1040, 800);
        if (p2 != null) {
            invoke(p2, "skipDevelopment", new Class[0], new Object[0]);
            int before = c.getSelectedIndex();
            int blocked = indexOfDisabled(c.getModel());
            if (blocked >= 0) {
                invoke(p2, "elute", new Class[] { int.class }, new Object[] { Integer.valueOf(blocked) });
                check("Gesperrte Bande wird nicht gewählt",
                      c.getPhase() != FDevelopPhase.ELUTING && c.getSelectedIndex() == before);
            }
            c.closeColumn();
            for (int i = 0; i < 600 && c.isColumnOpen(); i++) tick(p2);
            check("Abbruch schließt sauber", !c.isColumnOpen());
        }

        c.removeNotify();
        check("removeNotify räumt auf", !c.isColumnOpen());
    }

    /**
     * Prüft die Physik: die Front folgt {@code √t} (in der ersten Hälfte der Zeit
     * ist mehr als die Hälfte der Strecke geschafft), und die Banden stehen bei
     * {@code Rf · f} &mdash; schnelle Banden ziehen also davon.
     */
    private static void testWashburnAndMigration() throws Exception {
        final FChromatographSelect c = new FChromatographSelect();
        DefaultFChromatographSelectModel m = new DefaultFChromatographSelectModel();
        m.add("langsam", "s", 0.20, 1.0);
        m.add("schnell", "f", 0.90, 1.0);
        c.setModel(m);
        c.setDevelopSeconds(1.0);
        c.setFlow(FCapillaryFlow.ASCENDING);

        FChromatographSelectPopup popup = openIn(c, 900, 720);
        if (popup == null) return;

        // Auf die halbe Laufzeit takten (16 ms/Frame)
        for (int i = 0; i < 31; i++) tick(popup);
        paint(popup, "Overlay bei halber Laufzeit");

        double front = ((Double) getField(popup, "front")).doubleValue();
        check("Front nach halber Zeit > 0.5 (Washburn)", front > 0.55 && front < 1.0);

        double[] bandY = (double[]) getField(popup, "bandY");
        check("Bandenpositionen berechnet", bandY.length == 2);
        // Aufsteigend: kleineres y = weiter gelaufen
        check("Schnelle Bande liegt vor der langsamen", bandY[1] < bandY[0]);

        invoke(popup, "skipDevelopment", new Class[0], new Object[0]);
        for (int i = 0; i < 10; i++) tick(popup);
        double frontEnd = ((Double) getField(popup, "front")).doubleValue();
        check("skipDevelopment setzt Front auf 1", frontEnd == 1.0);
        check("skipDevelopment -> DEVELOPED", c.getPhase() == FDevelopPhase.DEVELOPED);

        // Erst neu malen – Layout und Bandenpositionen entstehen in paintComponent
        paint(popup, "Overlay nach skipDevelopment");

        bandY = (double[]) getField(popup, "bandY");
        double colTop = ((Integer) getField(popup, "colTop")).intValue();
        double colH   = ((Integer) getField(popup, "colH")).intValue();
        double rfFast = (colTop + colH - bandY[1]) / colH;
        check("Endposition entspricht Rf 0.90", Math.abs(rfFast - 0.90) < 0.02);

        c.removeNotify();
    }

    // ============================================================ Hilfen

    private static FChromatographSelectPopup openIn(final FChromatographSelect c, int w, int h)
            throws Exception {
        JRootPane root = new JRootPane();
        root.setSize(w, h);
        JPanel content = new JPanel(null);
        root.setContentPane(content);
        c.setBounds(60, 40, 300, 40);
        content.add(c);
        root.doLayout();
        root.getLayeredPane().doLayout();
        content.doLayout();

        SwingUtilities.invokeAndWait(new Runnable() {
            @Override public void run() { c.openColumn(); }
        });
        if (!c.isColumnOpen()) {
            System.out.println("  [übersprungen] Kein LayeredPane verfügbar – Overlay-Test entfällt.");
            return null;
        }

        FChromatographSelectPopup popup = null;
        for (java.awt.Component comp : root.getLayeredPane().getComponents()) {
            if (comp instanceof FChromatographSelectPopup) popup = (FChromatographSelectPopup) comp;
        }
        check("Overlay eingehängt", popup != null);
        if (popup == null) return null;
        popup.setSize(w, h);
        stopInternalTimer(popup);
        return popup;
    }

    private static int indexOfDisabled(FChromatographSelectModel m) {
        if (m == null) return -1;
        for (int i = 0; i < m.getBandCount(); i++) {
            FCapillaryBand b = m.getBand(i);
            if (b != null && !b.isEnabled()) return i;
        }
        return -1;
    }

    private static DefaultFChromatographSelectModel buildModel() {
        DefaultFChromatographSelectModel m = new DefaultFChromatographSelectModel();
        m.add("Carotin",       "car",   0.95, 0.85).withLane(0).withDetail("orange");
        m.add("Chlorophyll a", "chl_a", 0.44, 1.00).withLane(0).withDetail("blaugrün");
        m.add("Xanthophyll",   "xan",   0.60, 0.70).withLane(0).withDiffusion(1.4);
        m.add("Ohne Rf",       "x").withLane(1);                 // wird verteilt
        m.add("Referenz",      "ref",   0.52, 0.75).withLane(1)
                .withIcon(FIconType.DATABASE)
                .withColor(new Color(0x4F, 0xC3, 0xFF));

        FCapillaryBand off = m.add("Startfleck", "origin", 0.03, 0.5);
        off.setLane(1);
        off.setEnabled(false);

        m.setLanes(new FCapillaryLane("Extrakt", null, 1.0),
                   new FCapillaryLane("Referenz", null, 0.85));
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

    private static void tick(FChromatographSelectPopup p) throws Exception {
        invoke(p, "tick", new Class[0], new Object[0]);
    }

    private static void stopInternalTimer(FChromatographSelectPopup p) throws Exception {
        java.lang.reflect.Field f = FChromatographSelectPopup.class.getDeclaredField("timer");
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
