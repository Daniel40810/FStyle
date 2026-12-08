package com.dan.ffrostpanel;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.PropertyDescriptor;

/**
 * Headless-Rauchtest für {@link FFrostPanel}: erzwingt alle Malpfade auf ein
 * {@link BufferedImage}, prüft Kristallwachstum, Auftauen, Eingabesperre,
 * Zustandsautomat, Maussteuerung, Styler-Presets und die gemalten
 * BeanInfo-Icons.
 *
 * <p>Start ohne Fenster:
 * {@code java -Djava.awt.headless=true com.dan.ffrostpanel.FFrostPanelSmokeTest}</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FFrostPanelSmokeTest {

    private static int checks;
    private static int failures;

    private FFrostPanelSmokeTest() { }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        long t0 = System.currentTimeMillis();

        testPaintSizes();
        testGrowth();
        testStates();
        testThaw();
        testPatternsAndPalettes();
        testInputBlock();
        testMouse();
        testMeltOnHover();
        testStylers();
        testListeners();
        testBeanInfo();

        System.out.println();
        System.out.println("Laufzeit: " + (System.currentTimeMillis() - t0) + " ms");
        System.out.println(failures == 0
                ? "OK — " + checks + " Prüfungen bestanden."
                : "FEHLER — " + failures + " von " + checks + " Prüfungen fehlgeschlagen.");
        if (failures > 0) System.exit(1);
    }

    // ------------------------------------------------------------- Tests

    private static void testPaintSizes() {
        section("Malpfade bei verschiedenen Größen");
        int[][] sizes = { {800, 500}, {420, 300}, {160, 120}, {40, 30}, {1, 1} };
        for (int i = 0; i < sizes.length; i++) {
            FFrostPanel p = fast(new FFrostPanel());
            p.setSize(sizes[i][0], sizes[i][1]);
            p.freezeInstantly();
            check("paint " + sizes[i][0] + "x" + sizes[i][1],
                    paints(p, sizes[i][0], sizes[i][1]));
        }
        FFrostPanel clear = new FFrostPanel();
        check("paint ohne Eis", paints(clear, 400, 300));
    }

    private static void testGrowth() {
        section("Kristallwachstum");
        FFrostPanel p = fast(new FFrostPanel());
        p.setSize(400, 300);
        paints(p, 400, 300);

        check("startet klar", p.getState() == FFrostState.CLEAR);
        check("Deckung 0", p.getCoverage() == 0);

        p.freeze();
        check("freeze -> FREEZING", p.getState() == FFrostState.FREEZING);
        double before = p.getCoverage();
        p.advance(30);
        check("Deckung wächst", p.getCoverage() > before);
        check("paint beim Anfrieren", paints(p, 400, 300));

        p.advance(600);
        check("erreicht FROZEN", p.getState() == FFrostState.FROZEN);
        check("Deckung erreicht das Ziel",
                p.getCoverage() >= p.getTargetCoverage() * 0.95);
        check("Deckung bleibt in [0,1]",
                p.getCoverage() >= 0 && p.getCoverage() <= 1);
        check("paint zugefroren", paints(p, 400, 300));

        FFrostPanel q = fast(new FFrostPanel());
        q.setSize(400, 300);
        q.freezeInstantly();
        check("freezeInstantly -> FROZEN", q.getState() == FFrostState.FROZEN);
        check("paint nach freezeInstantly", paints(q, 400, 300));

        // Größenwechsel darf nicht stolpern
        check("kleiner gemalt", paints(q, 200, 160));
        check("größer gemalt", paints(q, 900, 600));
        check("Zustand überlebt Größenwechsel", q.getState() == FFrostState.FROZEN);
    }

    private static void testStates() {
        section("Zustandsautomat");
        FFrostPanel p = fast(new FFrostPanel());
        p.setSize(400, 300);
        paints(p, 400, 300);

        check("CLEAR hat kein Eis", !FFrostState.CLEAR.hasIce());
        check("FREEZING ist Übergang", FFrostState.FREEZING.isTransition());
        check("FROZEN ist kein Übergang", !FFrostState.FROZEN.isTransition());
        check("THAWING hat Eis", FFrostState.THAWING.hasIce());

        p.freezeInstantly();
        check("isFrozen", p.isFrozen());
        p.setFrozen(false);
        check("setFrozen(false) -> THAWING", p.getState() == FFrostState.THAWING);
        p.advance(400);
        check("taut vollständig ab", p.getState() == FFrostState.CLEAR);
        check("nicht mehr eingefroren", !p.isFrozen());

        p.setFrozen(true);
        check("setFrozen(true) -> FREEZING", p.getState() == FFrostState.FREEZING);
        p.clearIce();
        check("clearIce -> CLEAR", p.getState() == FFrostState.CLEAR);
        check("Deckung zurückgesetzt", p.getCoverage() == 0);
        check("paint nach clearIce", paints(p, 400, 300));

        p.thaw();
        check("thaw ohne Eis tut nichts", p.getState() == FFrostState.CLEAR);
    }

    private static void testThaw() {
        section("Auftauen");
        FFrostPanel p = fast(new FFrostPanel());
        p.setSize(500, 360);
        p.freezeInstantly();
        paints(p, 500, 360);
        double frozenCov = p.getCoverage();

        p.thawFrom(60, 60);
        check("thawFrom -> THAWING", p.getState() == FFrostState.THAWING);
        p.advance(10);
        check("paint beim Auftauen", paints(p, 500, 360));
        check("Deckung nimmt ab", p.getCoverage() < frozenCov);

        p.advance(500);
        check("Auftauen endet in CLEAR", p.getState() == FFrostState.CLEAR);
        check("Deckung ist 0", p.getCoverage() == 0);

        // Auftauen aus einer Ecke außerhalb der Fläche
        p.freezeInstantly();
        p.thawFrom(-50, 400);
        p.advance(500);
        check("Auftauen von außerhalb", p.getState() == FFrostState.CLEAR);
    }

    private static void testPatternsAndPalettes() {
        section("Wuchsformen, Startpunkte, Paletten");
        FFrostPattern[] pats = FFrostPattern.values();
        FFrostSeed[] seeds = FFrostSeed.values();
        FFrostPalette[] pals = FFrostPalette.values();

        for (int i = 0; i < pats.length; i++) {
            for (int k = 0; k < seeds.length; k++) {
                FFrostPanel p = fast(new FFrostPanel());
                p.setPattern(pats[i]);
                p.setSeed(seeds[k]);
                p.setPalette(pals[(i + k) % pals.length]);
                p.setSize(360, 260);
                p.freezeInstantly();
                check(pats[i].name() + " / " + seeds[k].name(), paints(p, 360, 260));
            }
        }

        for (int i = 0; i < pals.length; i++) {
            boolean ok = true;
            for (double a = -0.5; a <= 1.5; a += 0.25) {
                if (pals[i].iceAt(a) == null) { ok = false; break; }
            }
            check(pals[i].name() + " liefert überall eine Farbe", ok);
        }

        for (int i = 0; i < pats.length; i++) {
            check(pats[i].name() + " hat sinnvolle Kennzahlen",
                    pats[i].getDrift() >= 0 && pats[i].getDrift() <= 1
                    && pats[i].getStickiness() > 0 && pats[i].getStickiness() <= 1
                    && pats[i].getStepLength() > 0);
        }
    }

    private static void testInputBlock() {
        section("Eingabesperre");
        FFrostPanel p = fast(new FFrostPanel());
        p.setLayout(new GridLayout(2, 2, 4, 4));
        JButton b = new JButton("Knopf");
        JLabel l = new JLabel("Text");
        JPanel nested = new JPanel();
        JButton deep = new JButton("tief");
        nested.add(deep);
        p.add(b);
        p.add(l);
        p.add(nested);
        p.setSize(400, 300);
        p.doLayout();

        check("Kind vorher bedienbar", b.isEnabled());
        p.freezeInstantly();
        check("Kind gesperrt", !b.isEnabled());
        check("verschachteltes Kind gesperrt", !deep.isEnabled());
        check("paint mit Kindern", paints(p, 400, 300));

        p.clearIce();
        check("Kind wieder frei", b.isEnabled());
        check("verschachteltes Kind wieder frei", deep.isEnabled());

        // schon vorher deaktivierte Kinder müssen deaktiviert bleiben
        deep.setEnabled(false);
        p.freezeInstantly();
        p.clearIce();
        check("vorher gesperrtes Kind bleibt gesperrt", !deep.isEnabled());

        p.setBlockInput(false);
        deep.setEnabled(true);
        p.freezeInstantly();
        check("ohne Sperre bleibt das Kind bedienbar", b.isEnabled());
        p.clearIce();
    }

    private static void testMouse() {
        section("Maus");
        FFrostPanel p = fast(new FFrostPanel());
        p.setSize(400, 300);
        p.freezeInstantly();
        paints(p, 400, 300);

        final int[] clicks = new int[1];
        p.addFrostPanelListener(new FFrostPanelListener.Adapter() {
            @Override public void iceClicked(FFrostPanel panel, int x, int y) { clicks[0]++; }
        });

        p.dispatchEvent(press(p, 120, 90));
        check("Klick auf Eis gemeldet", clicks[0] == 1);
        check("Klick startet das Auftauen", p.getState() == FFrostState.THAWING);
        p.advance(400);
        check("danach klar", p.getState() == FFrostState.CLEAR);

        p.dispatchEvent(press(p, 120, 90));
        check("Klick ohne Eis meldet nichts", clicks[0] == 1);

        p.setThawOnClick(false);
        p.freezeInstantly();
        p.dispatchEvent(press(p, 60, 60));
        check("thawOnClick aus lässt das Eis liegen", p.getState() == FFrostState.FROZEN);
        check("Klick wird trotzdem gemeldet", clicks[0] == 2);
    }

    private static void testMeltOnHover() {
        section("Handwärme");
        FFrostPanel p = fast(new FFrostPanel());
        p.setSize(400, 300);
        p.setMeltOnHover(true);
        p.setThawOnClick(false);
        p.freezeInstantly();
        paints(p, 400, 300);

        double before = p.getCoverage();
        p.dispatchEvent(move(p, 200, 150));
        p.advance(12);
        check("Zeiger taut örtlich auf", p.getCoverage() < before);
        check("paint mit Warmpunkt", paints(p, 400, 300));
        check("Zustand bleibt FROZEN", p.getState() == FFrostState.FROZEN);

        // Zeiger weg: erst dann darf die Fläche nachfrieren
        p.dispatchEvent(exit(p, 200, 150));
        p.advance(400);
        check("friert wieder nach", p.getCoverage() >= p.getTargetCoverage() * 0.85);

        p.setMeltOnHover(false);
        check("abschaltbar", !p.isMeltOnHover());
    }

    private static void testStylers() {
        section("Styler-Presets");
        FFrostPanelStyler[] presets = {
                FFrostPanelStyler.fStyle(),
                FFrostPanelStyler.windowPane(),
                FFrostPanelStyler.deepFreeze(),
                FFrostPanelStyler.lockOverlay(),
                FFrostPanelStyler.iceBloom(),
                FFrostPanelStyler.needleFrost()
        };
        for (int i = 0; i < presets.length; i++) {
            FFrostPanel p = new FFrostPanel();
            presets[i].walkersPerFrame = 200;
            presets[i].targetCoverage = 0.12;   // Test schnell halten
            presets[i].gridScale = 5;
            presets[i].apply(p);
            p.setSize(360, 260);
            p.freezeInstantly();
            check("Preset " + i + " angewandt und gemalt", paints(p, 360, 260));
        }
        new FFrostPanelStyler().apply(null);
        check("apply(null) wirft nicht", true);
    }

    private static void testListeners() {
        section("Ereignisse");
        final int[] counts = new int[4];   // state, frozen, cleared, clicked
        FFrostPanel p = fast(new FFrostPanel());
        p.setSize(360, 260);
        FFrostPanelListener l = new FFrostPanelListener() {
            @Override public void stateChanged(FFrostPanel x, FFrostState f, FFrostState t) { counts[0]++; }
            @Override public void frozen(FFrostPanel x) { counts[1]++; }
            @Override public void cleared(FFrostPanel x) { counts[2]++; }
            @Override public void iceClicked(FFrostPanel x, int a, int b) { counts[3]++; }
        };
        p.addFrostPanelListener(l);

        p.freezeInstantly();
        check("stateChanged gefeuert", counts[0] >= 2);
        check("frozen gefeuert", counts[1] == 1);

        p.thaw();
        p.advance(400);
        check("cleared gefeuert", counts[2] == 1);

        p.clearIce();
        check("clearIce ohne Eis feuert nicht erneut", counts[2] == 1);

        int before = counts[1];
        p.removeFrostPanelListener(l);
        p.freezeInstantly();
        check("nach remove keine Ereignisse mehr", counts[1] == before);

        FFrostPanelListener.Adapter ad = new FFrostPanelListener.Adapter();
        ad.stateChanged(p, FFrostState.CLEAR, FFrostState.FROZEN);
        ad.frozen(p);
        ad.cleared(p);
        ad.iceClicked(p, 0, 0);
        check("Adapter ist no-op", true);
    }

    private static void testBeanInfo() {
        section("BeanInfo");
        FFrostPanelBeanInfo bi = new FFrostPanelBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        check("Icon 16x16", i16 != null && i16.getWidth(null) == 16);
        check("Icon 32x32", i32 != null && i32.getWidth(null) == 32);
        check("Mono-Icon", bi.getIcon(BeanInfo.ICON_MONO_16x16) != null);
        check("unbekannte Icon-Art -> null", bi.getIcon(999) == null);

        PropertyDescriptor[] pds = bi.getPropertyDescriptors();
        check("PropertyDescriptors vorhanden", pds != null && pds.length > 30);
        boolean ok = true;
        String bad = "";
        if (pds != null) {
            for (int i = 0; i < pds.length; i++) {
                if (pds[i].getReadMethod() == null || pds[i].getShortDescription() == null) {
                    ok = false; bad = pds[i].getName(); break;
                }
            }
        }
        check("alle Descriptors lesbar und beschrieben" + (ok ? "" : " (" + bad + ")"), ok);
    }

    // ------------------------------------------------------------ Helfer

    /** Kleine, schnelle Konfiguration für den Test. */
    private static FFrostPanel fast(FFrostPanel p) {
        p.setGridScale(5);
        p.setWalkersPerFrame(200);
        p.setTargetCoverage(0.14);
        return p;
    }

    private static MouseEvent press(FFrostPanel c, int x, int y) {
        return new MouseEvent(c, MouseEvent.MOUSE_PRESSED,
                System.currentTimeMillis(), 0, x, y, 1, false);
    }

    private static MouseEvent exit(FFrostPanel c, int x, int y) {
        return new MouseEvent(c, MouseEvent.MOUSE_EXITED,
                System.currentTimeMillis(), 0, x, y, 0, false);
    }

    private static MouseEvent move(FFrostPanel c, int x, int y) {
        return new MouseEvent(c, MouseEvent.MOUSE_MOVED,
                System.currentTimeMillis(), 0, x, y, 0, false);
    }

    private static boolean paints(FFrostPanel p, int w, int h) {
        BufferedImage img = new BufferedImage(Math.max(1, w), Math.max(1, h),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            p.setSize(w, h);
            p.doLayout();
            p.paint(g);
            return true;
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            return false;
        } finally {
            g.dispose();
        }
    }

    private static void section(String title) {
        System.out.println();
        System.out.println("== " + title + " ==");
    }

    private static void check(String what, boolean ok) {
        checks++;
        if (!ok) failures++;
        System.out.println((ok ? "  ok   " : "  FAIL ") + what);
    }
}
