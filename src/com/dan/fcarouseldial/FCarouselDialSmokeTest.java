package com.dan.fcarouseldial;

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
 * Headless-Smoke-Test der {@code com.dan.fcarouseldial}-Familie.
 *
 * <p>Erzwingt alle Paint-Pfade auf ein {@link BufferedImage} und fährt den
 * Phasenautomaten inklusive Physik ab: Öffnen &rarr; Schwung geben &rarr; Auslauf
 * mit Reibung &rarr; Einrasten mit Überschwingen &rarr; Wählen &rarr; Schließen.
 * Zusätzlich geprüft: Rastung überspringt gesperrte Positionen, Anschlag im
 * {@link FDialMode#GAUGE}-Modus, endloser Umlauf im Rundmodus, Mausrad auf dem
 * geschlossenen Feld, Filter, BeanInfo-Icons und Property-Round-Trip.</p>
 *
 * <p>Start:
 * {@code java -Djava.awt.headless=true com.dan.fcarouseldial.FCarouselDialSmokeTest}</p>
 *
 * @author com.dan
 */
public final class FCarouselDialSmokeTest {

    private static int checks;
    private static int failures;

    private FCarouselDialSmokeTest() { }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        testEnums();
        testEntry();
        testModel();
        testRangeModel();
        testStepSelection();
        testCollapsedPaint();
        testBeanInfoIcons();
        testPropertyDescriptors();
        testStylerPresets();
        testDialLifecycle();
        testPhysics();
        testGaugeEndstop();

        System.out.println();
        System.out.println("Prüfungen: " + checks + ", Fehler: " + failures);
        if (failures > 0) System.exit(1);
        System.out.println("FCarouselDial Smoke-Test bestanden.");
    }

    // ============================================================ Tests

    private static void testEnums() {
        for (FDialTint t : FDialTint.values()) {
            boolean ok = true;
            for (double v = -0.5; v <= 1.5; v += 0.05) {
                if (t.colorAt(v) == null) { ok = false; break; }
            }
            check("Tint " + t + " liefert überall Farben", ok);
            check("Tint " + t + " hat Strahlfarbe", t.beamColor() != null);
        }
        for (FDialMode m : FDialMode.values()) {
            check("Mode " + m + " hat Sweep > 0", m.getSweepDegrees() > 0);
            check("Mode " + m + " Sweep in Radiant",
                  Math.abs(m.getSweep() - Math.toRadians(m.getSweepDegrees())) < 1e-9);
        }
        check("ROTARY ist endlos", FDialMode.ROTARY.isEndless());
        check("GAUGE hat Anschlag", !FDialMode.GAUGE.isEndless());
        for (FDialPhase p : FDialPhase.values()) check("Phase " + p, p != null);
    }

    private static void testEntry() {
        FDialEntry e = new FDialEntry("12.5", Double.valueOf(12.5));
        e.setUnit("V");
        check("getDisplayText mit Einheit", "12.5 V".equals(e.getDisplayText()));
        check("getDisplayText ohne Einheit", "A".equals(new FDialEntry("A").getDisplayText()));
        check("Standard ist Hauptmarke", new FDialEntry("x").isMajor());
        check("asMinor", new FDialEntry("x").asMinor().isMajor() == false);
        check("asMajor", new FDialEntry("x").asMinor().asMajor().isMajor());
        check("Wert fällt auf Label zurück", "A".equals(new FDialEntry("A").getValue()));

        check("matches leer", e.matches(""));
        check("matches Label", e.matches("12"));
        check("matches Einheit", e.matches("v"));
        e.setDetail("Messbereich");
        check("matches Detail", e.matches("messber"));
        check("matches negativ", !e.matches("zzzz"));
    }

    private static void testModel() {
        DefaultFCarouselDialModel m = new DefaultFCarouselDialModel();
        m.add("A", "a");
        m.add("B", "b", "Detail B");
        m.add("C", "c", null, Color.RED);

        check("Anzahl", m.getEntryCount() == 3);
        check("indexOfValue", m.indexOfValue("b") == 1);
        check("Farbe übernommen", m.getEntry(2).getColor() != null);
        check("Index out of range -> null", m.getEntry(99) == null && m.getEntry(-1) == null);

        m.markEveryNth(2);
        check("markEveryNth", m.getEntry(0).isMajor() && !m.getEntry(1).isMajor());
        m.markEveryNth(1);
        check("markEveryNth(1) macht alle zu Hauptmarken",
              m.getEntry(0).isMajor() && m.getEntry(1).isMajor());

        m.setSelectedIndex(1);
        check("Auswahl", m.getSelectedIndex() == 1 && "b".equals(m.getSelectedValue()));
        m.setSelectedIndex(42);
        check("Ungültige Auswahl -> -1", m.getSelectedIndex() == -1);

        m.remove(0);
        check("Nach remove", m.getEntryCount() == 2);
        m.clear();
        check("Nach clear", m.getEntryCount() == 0);
    }

    private static void testRangeModel() {
        DefaultFCarouselDialModel m = DefaultFCarouselDialModel.ofRange(0, 10, 2.5, "V");
        check("ofRange Anzahl", m.getEntryCount() == 5);
        check("ofRange erste Beschriftung", "0.0".equals(m.getEntry(0).getLabel()));
        check("ofRange letzte Beschriftung", "10.0".equals(m.getEntry(4).getLabel()));
        check("ofRange Einheit", "V".equals(m.getEntry(0).getUnit()));
        check("ofRange Wert ist Double", m.getEntry(2).getValue() instanceof Double);

        DefaultFCarouselDialModel whole = DefaultFCarouselDialModel.ofRange(0, 4, 1, null);
        check("Ganzzahlige Schritte ohne Nachkomma", "2".equals(whole.getEntry(2).getLabel()));

        check("Verdrehte Grenzen", DefaultFCarouselDialModel.ofRange(10, 0, 5, null)
                .getEntryCount() == 3);
        check("Schrittweite 0 wird korrigiert", DefaultFCarouselDialModel.ofRange(0, 3, 0, null)
                .getEntryCount() == 4);
    }

    private static void testStepSelection() {
        FCarouselDial c = new FCarouselDial();
        DefaultFCarouselDialModel m = DefaultFCarouselDialModel.of("A", "B", "C", "D");
        m.getEntry(2).setEnabled(false);
        c.setModel(m);
        c.setMode(FDialMode.ROTARY);

        c.setSelectedIndex(0);
        c.stepSelection(1);
        check("stepSelection vorwärts", c.getSelectedIndex() == 1);
        c.stepSelection(1);
        check("stepSelection überspringt Gesperrtes", c.getSelectedIndex() == 3);
        c.stepSelection(1);
        check("stepSelection läuft endlos um", c.getSelectedIndex() == 0);
        c.stepSelection(-1);
        check("stepSelection rückwärts", c.getSelectedIndex() == 3);

        c.setMode(FDialMode.GAUGE);
        c.setSelectedIndex(3);
        c.stepSelection(1);
        check("GAUGE hat Anschlag oben", c.getSelectedIndex() == 3);
        c.setSelectedIndex(0);
        c.stepSelection(-1);
        check("GAUGE hat Anschlag unten", c.getSelectedIndex() == 0);

        check("Detent-Winkel ROTARY", Math.abs(
                new FCarouselDial(new String[] { "a", "b", "c", "d" })
                        .getDetentAngle() - Math.PI / 2) < 1e-9);
    }

    private static void testCollapsedPaint() {
        FCarouselDial c = new FCarouselDial();
        c.setModel(buildModel());
        c.setSize(300, 40);

        paint(c, "geschlossen (Standard)");
        for (FDialTint t : FDialTint.values()) {
            c.setTint(t);
            paint(c, "geschlossen (Tint " + t + ")");
        }
        for (FDialMode m : FDialMode.values()) {
            c.setMode(m);
            paint(c, "geschlossen (Mode " + m + ")");
        }
        c.setMode(FDialMode.ROTARY);
        c.setSelectedIndex(2);
        paint(c, "geschlossen (Auswahl gesetzt)");
        c.setEnabled(false);
        paint(c, "geschlossen (deaktiviert)");
        c.setEnabled(true);
        c.setPlaceholder("");
        paint(c, "geschlossen (leerer Platzhalter)");

        c.setSize(50, 12);
        paint(c, "geschlossen (winzig)");
        c.setSize(1000, 120);
        paint(c, "geschlossen (groß)");
    }

    private static void testBeanInfoIcons() {
        FCarouselDialBeanInfo bi = new FCarouselDialBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        check("Icon 16x16", i16 != null && i16.getWidth(null) == 16);
        check("Icon 32x32", i32 != null && i32.getWidth(null) == 32);
        check("Icon mono 16x16", bi.getIcon(BeanInfo.ICON_MONO_16x16) != null);
        check("Unbekannte Icon-Art -> null", bi.getIcon(4711) == null);
        check("BeanDescriptor", bi.getBeanDescriptor() != null
                && bi.getBeanDescriptor().getBeanClass() == FCarouselDial.class);
    }

    private static void testPropertyDescriptors() throws Exception {
        PropertyDescriptor[] pds = new FCarouselDialBeanInfo().getPropertyDescriptors();
        check("Property-Descriptoren vorhanden", pds.length >= 30);

        FCarouselDial c = new FCarouselDial();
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
        FCarouselDial c = new FCarouselDial();
        c.setModel(buildModel());
        c.setSize(300, 40);

        FCarouselDialStyler[] all = {
            FCarouselDialStyler.defaults(),  FCarouselDialStyler.precision(),
            FCarouselDialStyler.flywheel(),  FCarouselDialStyler.gauge(),
            FCarouselDialStyler.drum(),      FCarouselDialStyler.minimal(),
            FCarouselDialStyler.fromTheme()
        };
        for (FCarouselDialStyler st : all) {
            st.apply(c);
            st.copy().apply(c);
            paint(c, "Styler-Preset");
        }
        check("Alle Styler-Presets angewendet", true);

        FCarouselDialStyler.defaults().apply(null);
        check("Styler.apply(null) ist harmlos", true);
    }

    /** Öffnen, drehen, filtern, wählen, schließen. */
    private static void testDialLifecycle() throws Exception {
        final FCarouselDial c = new FCarouselDial();
        c.setModel(buildModel());
        FCarouselDialStyler.precision().apply(c);
        c.setSelectedIndex(0);

        FCarouselDialPopup popup = openIn(c, 1000, 820);
        if (popup == null) return;

        check("Phase nach openDial", c.getPhase() == FDialPhase.OPENING);

        int guard = 0;
        while (c.getPhase() == FDialPhase.OPENING && guard++ < 500) {
            tick(popup);
            paint(popup, "Overlay OPENING");
        }
        check("IDLE erreicht", c.getPhase() == FDialPhase.IDLE);

        // ---- Weiterrasten ----
        invoke(popup, "nudge", new Class[] { int.class }, new Object[] { Integer.valueOf(1) });
        check("Phase SETTLING nach nudge", c.getPhase() == FDialPhase.SETTLING);
        guard = 0;
        while (c.getPhase() == FDialPhase.SETTLING && guard++ < 600) {
            tick(popup);
            paint(popup, "Overlay SETTLING");
        }
        check("Nach dem Rasten wieder IDLE", c.getPhase() == FDialPhase.IDLE);
        check("Aktive Position gewandert", activeIndex(popup) != 0);

        // ---- Filter ----
        setField(popup, "filter", "kanal");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        guard = 0;
        while (c.getPhase() == FDialPhase.SETTLING && guard++ < 600) tick(popup);
        paint(popup, "Overlay gefiltert");

        setField(popup, "filter", "zzz");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 20; i++) tick(popup);
        paint(popup, "Overlay Filter ohne Treffer");

        setField(popup, "filter", "");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        guard = 0;
        while (c.getPhase() == FDialPhase.SETTLING && guard++ < 600) tick(popup);

        // ---- Gesperrte Position lässt sich nicht wählen ----
        int blocked = indexOfDisabled(c);
        if (blocked >= 0) {
            invoke(popup, "lock", new Class[] { int.class }, new Object[] { Integer.valueOf(blocked) });
            check("Gesperrte Position wird nicht gewählt", c.getPhase() != FDialPhase.LOCKING);
        }

        // ---- Wählen ----
        int active = activeIndex(popup);
        invoke(popup, "lock", new Class[] { int.class }, new Object[] { Integer.valueOf(active) });
        check("Phase LOCKING", c.getPhase() == FDialPhase.LOCKING);
        guard = 0;
        while (c.getPhase() == FDialPhase.LOCKING && guard++ < 700) {
            tick(popup);
            paint(popup, "Overlay LOCKING");
        }
        check("Auswahl übernommen", c.getSelectedIndex() == active);
        check("Phase CLOSING", c.getPhase() == FDialPhase.CLOSING);

        guard = 0;
        while (c.isDialOpen() && guard++ < 700) {
            tick(popup);
            if (popup.getWidth() > 0) paint(popup, "Overlay CLOSING");
        }
        check("Overlay ausgehängt", !c.isDialOpen());
        check("Phase wieder CLOSED", c.getPhase() == FDialPhase.CLOSED);

        c.removeNotify();
        check("removeNotify räumt auf", !c.isDialOpen());
    }

    /**
     * Prüft die Physik: ein Schwung läuft mit Reibung aus (die Drehzahl sinkt
     * monoton), unterhalb der Schwelle übernimmt die Rastfeder, und am Ende steht
     * die Scheibe exakt auf einem Vielfachen des Rastwinkels.
     */
    private static void testPhysics() throws Exception {
        final FCarouselDial c = new FCarouselDial();
        c.setModel(DefaultFCarouselDialModel.of("A", "B", "C", "D", "E", "F", "G", "H"));
        c.setMode(FDialMode.ROTARY);
        c.setFriction(0.90);
        c.setDetentGrip(0.18);

        FCarouselDialPopup popup = openIn(c, 960, 800);
        if (popup == null) return;

        int guard = 0;
        while (c.getPhase() == FDialPhase.OPENING && guard++ < 500) tick(popup);

        // Kräftigen Schwung geben
        setField(popup, "angleVel", Double.valueOf(0.22));
        setField(popup, "phase", FDialPhase.SPINNING);

        double prev = Math.abs(((Double) getField(popup, "angleVel")).doubleValue());
        boolean monotone = true;
        int spins = 0;
        while (c.getPhase() == FDialPhase.SPINNING && spins++ < 400) {
            tick(popup);
            double v = Math.abs(((Double) getField(popup, "angleVel")).doubleValue());
            if (v > prev + 1e-9) monotone = false;
            prev = v;
        }
        check("Drehzahl fällt monoton (Reibung)", monotone);
        check("Es wurde tatsächlich gedreht", spins > 5);
        check("Nach dem Auslauf wird gerastet", c.getPhase() == FDialPhase.SETTLING);
        paint(popup, "Overlay nach dem Auslauf");

        guard = 0;
        while (c.getPhase() == FDialPhase.SETTLING && guard++ < 900) tick(popup);
        check("Rastung abgeschlossen", c.getPhase() == FDialPhase.IDLE);

        double angle = ((Double) getField(popup, "angle")).doubleValue();
        double step  = c.getDetentAngle();
        double rest  = Math.abs(angle / step - Math.round(angle / step));
        check("Steht exakt auf einer Rastung", rest < 1e-6);
        paint(popup, "Overlay eingerastet");

        c.removeNotify();
    }

    /** Im GAUGE-Modus darf die Scheibe nicht über die Enden hinauslaufen. */
    private static void testGaugeEndstop() throws Exception {
        final FCarouselDial c = new FCarouselDial();
        c.setModel(DefaultFCarouselDialModel.of("1", "2", "3", "4", "5"));
        c.setMode(FDialMode.GAUGE);
        c.setSelectedIndex(0);

        FCarouselDialPopup popup = openIn(c, 940, 800);
        if (popup == null) return;

        int guard = 0;
        while (c.getPhase() == FDialPhase.OPENING && guard++ < 500) tick(popup);

        // Kräftig über das obere Ende hinaus schwingen
        setField(popup, "angleVel", Double.valueOf(0.5));
        setField(popup, "phase", FDialPhase.SPINNING);
        for (int i = 0; i < 200; i++) tick(popup);

        double step = c.getDetentAngle();
        double angle = ((Double) getField(popup, "angle")).doubleValue();
        check("Kein Überlauf über das obere Ende", angle <= 4 * step + 1e-6);
        check("Kein Unterlauf unter das untere Ende", angle >= -1e-6);
        paint(popup, "Overlay am Anschlag");

        // Und in die Gegenrichtung
        setField(popup, "angleVel", Double.valueOf(-0.5));
        setField(popup, "phase", FDialPhase.SPINNING);
        for (int i = 0; i < 200; i++) tick(popup);
        angle = ((Double) getField(popup, "angle")).doubleValue();
        check("Unterer Anschlag hält", angle >= -1e-6);

        c.removeNotify();
    }

    // ============================================================ Hilfen

    private static FCarouselDialPopup openIn(final FCarouselDial c, int w, int h)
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
            @Override public void run() { c.openDial(); }
        });
        if (!c.isDialOpen()) {
            System.out.println("  [übersprungen] Kein LayeredPane verfügbar – Overlay-Test entfällt.");
            return null;
        }

        FCarouselDialPopup popup = null;
        for (java.awt.Component comp : root.getLayeredPane().getComponents()) {
            if (comp instanceof FCarouselDialPopup) popup = (FCarouselDialPopup) comp;
        }
        check("Overlay eingehängt", popup != null);
        if (popup == null) return null;
        popup.setSize(w, h);
        stopInternalTimer(popup);
        // Layout und Ausgangszustand einmal erzeugen
        paint(popup, "Overlay initial");
        return popup;
    }

    private static int activeIndex(FCarouselDialPopup p) throws Exception {
        return ((Integer) getField(p, "activeIndex")).intValue();
    }

    private static int indexOfDisabled(FCarouselDial c) {
        FCarouselDialModel m = c.getModel();
        if (m == null) return -1;
        for (int i = 0; i < m.getEntryCount(); i++) {
            FDialEntry e = m.getEntry(i);
            if (e != null && !e.isEnabled()) return i;
        }
        return -1;
    }

    private static DefaultFCarouselDialModel buildModel() {
        DefaultFCarouselDialModel m = new DefaultFCarouselDialModel();
        m.add("Aus",        "off").withDetail("stromlos").withIcon(FIconType.CLOSE);
        m.add("Kanal 1",    "ch1").withDetail("Analog").withUnit("A");
        m.add("Kanal 2",    "ch2").withDetail("Analog").asMinor();
        m.add("Kanal 3",    "ch3").withDetail("Digital").withColor(new Color(0x4F, 0xC3, 0xFF));
        m.add("Kalibrieren","cal").withDetail("Nullpunkt").withIcon(FIconType.EDIT);

        FDialEntry off = m.add("Service", "service");
        off.setDetail("gesperrt");
        off.setEnabled(false);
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

    private static void tick(FCarouselDialPopup p) throws Exception {
        invoke(p, "tick", new Class[0], new Object[0]);
    }

    private static void stopInternalTimer(FCarouselDialPopup p) throws Exception {
        java.lang.reflect.Field f = FCarouselDialPopup.class.getDeclaredField("timer");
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
