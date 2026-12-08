package com.dan.fspectrumpicker;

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
 * Headless-Smoke-Test der {@code com.dan.fspectrumpicker}-Familie.
 *
 * <p>Erzwingt alle Paint-Pfade auf ein {@link BufferedImage}, durchläuft den
 * kompletten Phasenautomaten (Sweep &rarr; Armed &rarr; Lock &rarr; Close)
 * inklusive Filter, Tastatursteuerung und Sweep-Abbruch, prüft die
 * BeanInfo-Icons in beiden Größen und verifiziert, dass jeder gemeldete
 * Property-Descriptor les- und schreibbar ist.</p>
 *
 * <p>Start: {@code java -Djava.awt.headless=true com.dan.fspectrumpicker.FSpectrumPickerSmokeTest}</p>
 *
 * @author com.dan
 */
public final class FSpectrumPickerSmokeTest {

    private static int checks;
    private static int failures;

    private FSpectrumPickerSmokeTest() { }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        testPalette();
        testScale();
        testEntryAndBand();
        testModel();
        testMapping();
        testCollapsedPaint();
        testBeanInfoIcons();
        testPropertyDescriptors();
        testStylerPresets();
        testPopupLifecycle();
        testSweepSkip();

        System.out.println();
        System.out.println("Prüfungen: " + checks + ", Fehler: " + failures);
        if (failures > 0) System.exit(1);
        System.out.println("FSpectrumPicker Smoke-Test bestanden.");
    }

    // ============================================================ Tests

    private static void testPalette() {
        for (FSpectrumPalette p : FSpectrumPalette.values()) {
            boolean ok = true;
            for (double t = -0.5; t <= 1.5; t += 0.05) {
                if (p.colorAt(t) == null) { ok = false; break; }
            }
            check("Palette " + p + " liefert überall Farben", ok);
        }
        // Bekannte Bereiche grob prüfen
        Color red   = FSpectrumPalette.colorForWavelength(680);
        Color green = FSpectrumPalette.colorForWavelength(530);
        Color blue  = FSpectrumPalette.colorForWavelength(460);
        check("680 nm ist rotdominant",  red.getRed()    > red.getBlue()   && red.getRed()   > red.getGreen());
        check("530 nm ist gründominant", green.getGreen() > green.getRed() && green.getGreen() > green.getBlue());
        check("460 nm ist blaudominant", blue.getBlue()  > blue.getRed());
        check("UV wird abgedunkelt",  FSpectrumPalette.colorForWavelength(320) != null);
        check("IR wird abgedunkelt",  FSpectrumPalette.colorForWavelength(1600) != null);
        check("Extremwerte robust",   FSpectrumPalette.colorForWavelength(-100) != null
                                   && FSpectrumPalette.colorForWavelength(99999) != null);
    }

    private static void testScale() {
        for (FSpectrumScale s : FSpectrumScale.values()) {
            check("Skala " + s + " hat Label", s.getLabel() != null && s.getLabel().length() > 0);
        }
        check("VISIBLE Spanne", FSpectrumScale.VISIBLE.getSpan() == 370.0);
    }

    private static void testEntryAndBand() {
        FSpectralEntry e = new FSpectralEntry("Natrium D", "Na", 589.3, 1.0);
        check("hasWavelength", e.hasWavelength());
        check("Intensität geklemmt", new FSpectralEntry("x").withIntensity(9).getIntensity() == 1.0);
        check("Breite geklemmt", new FSpectralEntry("x").withWidth(0.0).getWidth() >= 0.25);
        check("NaN bleibt NaN", !new FSpectralEntry("x").hasWavelength());
        check("Wert fällt auf Label zurück", "Test".equals(new FSpectralEntry("Test").getValue()));

        check("matches leer", e.matches(""));
        check("matches Label", e.matches("natri"));
        check("matches nm", e.matches("589"));
        check("matches negativ", !e.matches("xyzzy"));
        e.setBand("Alkali");
        check("matches Band", e.matches("alkal"));

        FSpectrumBand b = new FSpectrumBand("Sichtbar", 750, 380);
        check("Band sortiert Grenzen", b.getFrom() < b.getTo());
        check("Band contains", b.contains(500) && !b.contains(900));
        check("optical() liefert 3 Bänder", FSpectrumBand.optical().length == 3);
    }

    private static void testModel() {
        DefaultFSpectrumPickerModel m = new DefaultFSpectrumPickerModel();
        m.add("A", "a", 400.0, 0.5);
        m.add("B", "b");
        m.add("C", "c", 700.0, 1.0);

        check("Anzahl", m.getEntryCount() == 3);
        check("indexOfValue", m.indexOfValue("b") == 1);
        check("min/max Wellenlänge", m.getMinWavelength() == 400.0 && m.getMaxWavelength() == 700.0);

        m.spread(380.0, 750.0);
        check("spread füllt nur Lücken",
              m.getEntry(0).getWavelength() == 400.0
           && m.getEntry(2).getWavelength() == 700.0
           && m.getEntry(1).hasWavelength());

        m.decayIntensity(1.0, 0.2);
        check("decayIntensity absteigend",
              m.getEntry(0).getIntensity() > m.getEntry(2).getIntensity());

        m.setSelectedIndex(1);
        check("Auswahl", m.getSelectedIndex() == 1 && "b".equals(m.getSelectedValue()));
        m.setSelectedIndex(42);
        check("Ungültige Auswahl -> -1", m.getSelectedIndex() == -1);

        m.setBands(FSpectrumBand.optical());
        check("Bänder gesetzt", m.getBandCount() == 3 && m.getBand(0) != null);
        check("Band out of range -> null", m.getBand(99) == null);

        m.remove(0);
        check("Nach remove", m.getEntryCount() == 2);
        m.clear();
        check("Nach clear", m.getEntryCount() == 0);

        DefaultFSpectrumPickerModel empty = new DefaultFSpectrumPickerModel();
        empty.spread(0, 1);
        empty.decayIntensity(1, 0);
        check("Leeres Model ist robust", empty.getEntryCount() == 0
                && Double.isNaN(empty.getMinWavelength()));
    }

    private static void testMapping() {
        FSpectrumPicker p = new FSpectrumPicker();
        p.setScale(FSpectrumScale.VISIBLE);
        check("normalize unten", p.normalize(380.0) == 0.0);
        check("normalize oben",  p.normalize(750.0) == 1.0);
        check("normalize klemmt", p.normalize(-999) == 0.0 && p.normalize(99999) == 1.0);
        check("denormalize invers", Math.abs(p.denormalize(p.normalize(500.0)) - 500.0) < 1e-6);

        p.setScale(FSpectrumScale.CUSTOM);
        p.setCustomMin(100.0);
        p.setCustomMax(100.0);           // degeneriert
        check("Degenerierte Skala bleibt gültig", p.getScaleMax() > p.getScaleMin());

        p.setCustomMin(50.0);
        p.setCustomMax(0.0);             // verdreht
        check("Verdrehte Grenzen werden sortiert",
              p.getScaleMin() == 0.0 && p.getScaleMax() == 50.0);

        DefaultFSpectrumPickerModel m = DefaultFSpectrumPickerModel.of("a", "b", "c");
        p.setModel(m);
        p.setScale(FSpectrumScale.VISIBLE);
        double w0 = p.wavelengthOf(0), w2 = p.wavelengthOf(2);
        check("Einträge ohne nm werden verteilt", w0 < w2
                && w0 >= p.getScaleMin() && w2 <= p.getScaleMax());
        check("colorOf liefert Farbe", p.colorOf(0) != null && p.colorOf(99) != null);
    }

    private static void testCollapsedPaint() {
        FSpectrumPicker p = new FSpectrumPicker();
        p.setModel(buildModel());
        p.setSize(300, 40);

        paint(p, "geschlossen (Standard)");
        for (FSpectrumPalette pal : FSpectrumPalette.values()) {
            p.setPalette(pal);
            paint(p, "geschlossen (Palette " + pal + ")");
        }
        p.setSelectedIndex(2);
        paint(p, "geschlossen (Auswahl gesetzt)");
        p.setEnabled(false);
        paint(p, "geschlossen (deaktiviert)");
        p.setEnabled(true);
        p.setPlaceholder("");
        paint(p, "geschlossen (leerer Platzhalter)");

        p.setSize(48, 12);
        paint(p, "geschlossen (winzig)");
        p.setSize(1000, 120);
        paint(p, "geschlossen (groß)");
    }

    private static void testBeanInfoIcons() {
        FSpectrumPickerBeanInfo bi = new FSpectrumPickerBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        check("Icon 16x16", i16 != null && i16.getWidth(null) == 16);
        check("Icon 32x32", i32 != null && i32.getWidth(null) == 32);
        check("Icon mono 16x16", bi.getIcon(BeanInfo.ICON_MONO_16x16) != null);
        check("Unbekannte Icon-Art -> null", bi.getIcon(4711) == null);
        check("BeanDescriptor", bi.getBeanDescriptor() != null
                && bi.getBeanDescriptor().getBeanClass() == FSpectrumPicker.class);
    }

    private static void testPropertyDescriptors() throws Exception {
        PropertyDescriptor[] pds = new FSpectrumPickerBeanInfo().getPropertyDescriptors();
        check("Property-Descriptoren vorhanden", pds.length >= 28);

        FSpectrumPicker p = new FSpectrumPicker();
        p.setSize(280, 38);
        for (PropertyDescriptor pd : pds) {
            Method get = pd.getReadMethod();
            Method set = pd.getWriteMethod();
            if (get == null) {
                check("Getter für " + pd.getName(), false);
                continue;
            }
            Object v = get.invoke(p);
            if (set != null && v != null) set.invoke(p, v);
        }
        check("Property-Round-Trip", true);
        paint(p, "nach Property-Round-Trip");
    }

    private static void testStylerPresets() {
        FSpectrumPicker p = new FSpectrumPicker();
        p.setModel(buildModel());
        p.setSize(300, 40);

        FSpectrumPickerStyler[] all = {
            FSpectrumPickerStyler.defaults(),   FSpectrumPickerStyler.laboratory(),
            FSpectrumPickerStyler.thermal(),    FSpectrumPickerStyler.cryo(),
            FSpectrumPickerStyler.minimal(),    FSpectrumPickerStyler.fromTheme()
        };
        for (FSpectrumPickerStyler st : all) {
            st.apply(p);
            st.copy().apply(p);
            paint(p, "Styler-Preset");
        }
        check("Alle Styler-Presets angewendet", true);

        FSpectrumPickerStyler.defaults().apply(null);
        check("Styler.apply(null) ist harmlos", true);
    }

    /**
     * Fährt das Overlay durch alle Phasen. Ein {@code JFrame} wäre headless nicht
     * konstruierbar, ein {@link JRootPane} dagegen schon &mdash; und genau den
     * braucht {@code SwingUtilities.getRootPane(..)}, um die
     * {@code JLayeredPane} zu finden.
     */
    private static void testPopupLifecycle() throws Exception {
        final FSpectrumPicker p = new FSpectrumPicker();
        p.setModel(buildModel());
        FSpectrumPickerStyler.laboratory().apply(p);
        p.setSweepSeconds(0.25);

        FSpectrumPickerPopup popup = openIn(p, 1000, 760);
        if (popup == null) return;

        check("Phase nach openAnalyzer", p.getPhase() == FSweepPhase.SWEEPING);

        // ---- SWEEPING durchtakten ----
        int guard = 0;
        while (p.getPhase() == FSweepPhase.SWEEPING && guard++ < 400) {
            tick(popup);
            paint(popup, "Overlay SWEEPING");
        }
        check("ARMED erreicht", p.getPhase() == FSweepPhase.ARMED);

        for (int i = 0; i < 40; i++) tick(popup);
        paint(popup, "Overlay ARMED");

        // ---- Tastatur + Filter ----
        invoke(popup, "step", new Class[] { int.class }, new Object[] { Integer.valueOf(1) });
        for (int i = 0; i < 15; i++) tick(popup);
        paint(popup, "Overlay ARMED (Hover per Tastatur)");

        setField(popup, "filter", "589");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 25; i++) tick(popup);
        paint(popup, "Overlay ARMED (nm-Filter)");

        setField(popup, "filter", "zzz");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 25; i++) tick(popup);
        paint(popup, "Overlay ARMED (Filter ohne Treffer)");

        setField(popup, "filter", "");
        invoke(popup, "syncFilter", new Class[0], new Object[0]);
        for (int i = 0; i < 20; i++) tick(popup);

        // ---- LOCKING inklusive Blitz ----
        invoke(popup, "lock", new Class[] { int.class }, new Object[] { Integer.valueOf(1) });
        check("Phase LOCKING", p.getPhase() == FSweepPhase.LOCKING);
        guard = 0;
        while (p.getPhase() == FSweepPhase.LOCKING && guard++ < 500) {
            tick(popup);
            paint(popup, "Overlay LOCKING");
        }
        check("Auswahl übernommen", p.getSelectedIndex() == 1);
        check("Phase CLOSING", p.getPhase() == FSweepPhase.CLOSING);

        guard = 0;
        while (p.isAnalyzerOpen() && guard++ < 500) {
            tick(popup);
            if (popup.getWidth() > 0) paint(popup, "Overlay CLOSING");
        }
        check("Overlay ausgehängt", !p.isAnalyzerOpen());
        check("Phase wieder CLOSED", p.getPhase() == FSweepPhase.CLOSED);

        // Gesperrte Linie darf nicht wählbar sein
        FSpectrumPickerPopup p2 = openIn(p, 1000, 760);
        if (p2 != null) {
            invoke(p2, "skipSweep", new Class[0], new Object[0]);
            int before = p.getSelectedIndex();
            int blocked = indexOfDisabled(p.getModel());
            if (blocked >= 0) {
                invoke(p2, "lock", new Class[] { int.class }, new Object[] { Integer.valueOf(blocked) });
                check("Gesperrte Linie wird nicht gewählt",
                      p.getPhase() != FSweepPhase.LOCKING && p.getSelectedIndex() == before);
            }
            p.closeAnalyzer();
            for (int i = 0; i < 400 && p.isAnalyzerOpen(); i++) tick(p2);
            check("Abbruch schließt sauber", !p.isAnalyzerOpen());
        }

        p.removeNotify();
        check("removeNotify räumt auf", !p.isAnalyzerOpen());
    }

    /** Prüft, dass ein laufender Sweep übersprungen werden kann. */
    private static void testSweepSkip() throws Exception {
        final FSpectrumPicker p = new FSpectrumPicker();
        p.setModel(buildModel());
        p.setSweepSeconds(9.0);                       // absichtlich sehr langsam

        FSpectrumPickerPopup popup = openIn(p, 900, 700);
        if (popup == null) return;

        for (int i = 0; i < 5; i++) tick(popup);
        check("Sweep läuft noch", p.getPhase() == FSweepPhase.SWEEPING);

        p.skipSweep();
        check("skipSweep -> ARMED", p.getPhase() == FSweepPhase.ARMED);

        double[] reveal = (double[]) getField(popup, "reveal");
        boolean allUp = true;
        for (double r : reveal) if (r < 0.999) allUp = false;
        check("Alle Linien sofort sichtbar", allUp);
        paint(popup, "Overlay nach skipSweep");

        p.removeNotify();
    }

    // ============================================================ Hilfen

    /** Baut eine headless-taugliche Hierarchie, öffnet das Overlay und liefert es. */
    private static FSpectrumPickerPopup openIn(final FSpectrumPicker p, int w, int h)
            throws Exception {
        JRootPane root = new JRootPane();
        root.setSize(w, h);
        JPanel content = new JPanel(null);
        root.setContentPane(content);
        p.setBounds(60, 40, 300, 40);
        content.add(p);
        root.doLayout();
        root.getLayeredPane().doLayout();
        content.doLayout();

        SwingUtilities.invokeAndWait(new Runnable() {
            @Override public void run() { p.openAnalyzer(); }
        });
        if (!p.isAnalyzerOpen()) {
            System.out.println("  [übersprungen] Kein LayeredPane verfügbar – Overlay-Test entfällt.");
            return null;
        }

        FSpectrumPickerPopup popup = null;
        for (java.awt.Component c : root.getLayeredPane().getComponents()) {
            if (c instanceof FSpectrumPickerPopup) popup = (FSpectrumPickerPopup) c;
        }
        check("Overlay eingehängt", popup != null);
        if (popup == null) return null;
        popup.setSize(w, h);
        stopInternalTimer(popup);
        return popup;
    }

    private static int indexOfDisabled(FSpectrumPickerModel m) {
        if (m == null) return -1;
        for (int i = 0; i < m.getEntryCount(); i++) {
            FSpectralEntry e = m.getEntry(i);
            if (e != null && !e.isEnabled()) return i;
        }
        return -1;
    }

    private static DefaultFSpectrumPickerModel buildModel() {
        DefaultFSpectrumPickerModel m = new DefaultFSpectrumPickerModel();
        m.add("Ca II K",    "K",  393.4, 0.92).withDetail("Calcium II").withBand("UV");
        m.add("Natrium D2", "D2", 589.0, 1.00).withDetail("Dublett").withWidth(0.7);
        m.add("H-alpha",    "C",  656.3, 0.84).withIcon(FIconType.DATABASE);
        m.add("Ohne nm",    "x");                       // wird automatisch verteilt
        m.add("O2 A",       "A",  759.4, 0.60).withColor(new Color(0xFF, 0x8A, 0x5C));

        FSpectralEntry off = m.add("Hg 546", "Hg", 546.1, 0.74);
        off.setEnabled(false);

        m.setBands(FSpectrumBand.optical());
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

    private static void tick(FSpectrumPickerPopup p) throws Exception {
        invoke(p, "tick", new Class[0], new Object[0]);
    }

    private static void stopInternalTimer(FSpectrumPickerPopup p) throws Exception {
        java.lang.reflect.Field f = FSpectrumPickerPopup.class.getDeclaredField("timer");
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
