package com.dan.fcentrifuge;

import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.PropertyDescriptor;
import java.util.List;

/**
 * Headless-Rauchtest für {@link FCentrifuge}: erzwingt alle Malpfade auf ein
 * {@link BufferedImage}, prüft die physikalischen Formeln (RCF, Ausschwing­winkel),
 * Unwuchtrechnung und Auswuchten, den Phasenablauf, Modell-Randfälle,
 * Maussteuerung, Styler-Presets und die gemalten BeanInfo-Icons.
 *
 * <p>Start ohne Fenster:
 * {@code java -Djava.awt.headless=true com.dan.fcentrifuge.FCentrifugeSmokeTest}</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FCentrifugeSmokeTest {

    private static int checks;
    private static int failures;

    private FCentrifugeSmokeTest() { }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        long t0 = System.currentTimeMillis();

        testPhysics();
        testSwing();
        testImbalance();
        testBalance();
        testPaintSizes();
        testRunCycle();
        testSeparation();
        testRotorsAndPalettes();
        testEdgeModels();
        testMouse();
        testPopup();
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

    private static void testPhysics() {
        section("Physik: RCF und Drehzahl");
        DefaultFCentrifugeModel m = new DefaultFCentrifugeModel(8, 9.5, 5000);
        FCentrifuge c = new FCentrifuge(m);

        c.setTargetRpm(4000);
        c.finishRun();                       // Rotor steht: rpm = 0
        check("RCF bei Stillstand ist 0", c.getRcf() == 0);
        check("Omega bei Stillstand ist 0", c.getOmega() == 0);

        // rpm über den Lauf hochfahren und die Formel prüfen
        c.reset();
        c.setTargetRpm(4000);
        c.setAccelRate(4000);
        c.start();
        c.advance(200);
        double rpm = c.getRpm();
        double expected = 1.118e-5 * 9.5 * rpm * rpm;
        check("RCF folgt 1.118e-5·r·n² (" + Math.round(c.getRcf()) + " × g)",
                Math.abs(c.getRcf() - expected) < 1e-6);
        check("Omega = 2π·n/60",
                Math.abs(c.getOmega() - 2 * Math.PI * rpm / 60.0) < 1e-9);
        check("maxRCF > RCF bei Teillast", c.getMaxRcf() >= c.getRcf());

        // Referenzwert: 4000 min⁻¹ bei 9.5 cm ≈ 1700 × g
        double ref = 1.118e-5 * 9.5 * 4000 * 4000;
        check("4000 min⁻¹ / 9.5 cm ≈ 1700 × g (" + Math.round(ref) + ")",
                Math.abs(ref - 1699.4) < 5);
    }

    private static void testSwing() {
        section("Physik: Ausschwingwinkel");
        FRotorType sw = FRotorType.SWING_OUT;
        check("Ausschwingrotor schwingt", sw.isSwinging());
        check("im Stand hängt der Becher", Math.abs(sw.angleDegrees(0, 0.095)) < 1e-9);

        double a1 = sw.angleDegrees(50, 0.095);
        double a2 = sw.angleDegrees(400, 0.095);
        check("Winkel wächst mit der Drehzahl", a2 > a1);
        check("Winkel bleibt unter 90°", a2 < 90.0);
        check("bei hoher Drehzahl fast waagerecht", a2 > 85.0);

        check("Festwinkelrotor bleibt bei 45°",
                Math.abs(FRotorType.FIXED_ANGLE.angleDegrees(400, 0.095) - 45) < 1e-9);
        check("Vertikalrotor bleibt bei 0°",
                Math.abs(FRotorType.VERTICAL.angleDegrees(400, 0.095)) < 1e-9);
        check("Festwinkel trennt schneller als Ausschwing",
                FRotorType.FIXED_ANGLE.pathFactor() > FRotorType.SWING_OUT.pathFactor());
    }

    private static void testImbalance() {
        section("Unwucht");
        DefaultFCentrifugeModel m = new DefaultFCentrifugeModel(8, 9.5, 5000);
        FCentrifuge c = new FCentrifuge(m);
        check("leerer Rotor hat keine Unwucht", c.getImbalance() == 0);

        for (int i = 0; i < 8; i++) m.setSample(i, new FSample("P" + i, 10));
        check("gleichmäßig beladen ist rund", c.getImbalance() < 1e-6);

        m.removeSample(3);
        check("eine Lücke erzeugt Unwucht", c.getImbalance() > 0.01);

        m.removeSample(7);   // gegenüberliegender Becher: wieder rund
        check("gegenüberliegende Lücke gleicht aus", c.getImbalance() < 1e-6);

        m.clear();
        m.setSample(0, new FSample("schwer", 50));
        check("eine einzelne Probe ist maximal unwuchtig",
                Math.abs(c.getImbalance() - 1.0) < 1e-6);

        // Sicherheitsverriegelung drosselt
        c.setSafetyLock(true);
        c.setTargetRpm(5000);
        c.setAccelRate(5000);
        c.start();
        c.advance(400);
        check("verriegelt bleibt die Drehzahl begrenzt", c.getRpm() <= 5000 * 0.26);

        c.setSafetyLock(false);
        c.reset();
        c.start();
        c.advance(400);
        check("entriegelt läuft sie hoch", c.getRpm() > 5000 * 0.5);
    }

    private static void testBalance() {
        section("Auswuchten");
        DefaultFCentrifugeModel m = new DefaultFCentrifugeModel(8, 9.5, 4000);
        m.setSample(0, new FSample("A", 20));
        m.setSample(1, new FSample("B", 18));
        m.setSample(2, new FSample("C", 16));
        FCentrifuge c = new FCentrifuge(m);
        double before = c.getImbalance();
        check("vorher unwuchtig", before > 0.1);

        c.balanceRotor();
        check("balanceRotor verbessert die Unwucht ("
                + String.format("%.3f", Double.valueOf(before)) + " → "
                + String.format("%.3f", Double.valueOf(c.getImbalance())) + ")",
                c.getImbalance() < before);
        int found = 0;
        for (int i = 0; i < m.getBucketCount(); i++) if (m.getSample(i) != null) found++;
        check("keine Probe verloren", found == 3);

        m.swap(0, 4);
        check("swap lässt die Zahl gleich", countSamples(m) == 3);
    }

    private static int countSamples(FCentrifugeModel m) {
        int n = 0;
        for (int i = 0; i < m.getBucketCount(); i++) if (m.getSample(i) != null) n++;
        return n;
    }

    private static void testPaintSizes() {
        section("Malpfade bei verschiedenen Größen");
        int[][] sizes = { {1000, 700}, {660, 520}, {380, 300}, {160, 120}, {40, 30}, {1, 1} };
        for (int i = 0; i < sizes.length; i++) {
            FCentrifuge c = new FCentrifuge();
            c.finishRun();
            check("paint " + sizes[i][0] + "x" + sizes[i][1],
                    paints(c, sizes[i][0], sizes[i][1]));
        }
    }

    private static void testRunCycle() {
        section("Phasenablauf");
        FCentrifuge c = new FCentrifuge();
        c.setTargetRpm(2000);
        c.setAccelRate(400);
        c.setBrakeRate(400);
        c.setRunDuration(0.5);
        c.setSize(660, 520);

        check("startet im Leerlauf", c.getPhase() == FRotorPhase.IDLE);
        c.start();
        check("start -> CLOSING", c.getPhase() == FRotorPhase.CLOSING);
        check("paint beim Schließen", paints(c, 660, 520));

        c.advance(40);
        check("Deckel zu -> Hochlauf oder weiter",
                c.getPhase() == FRotorPhase.ACCELERATING
                        || c.getPhase() == FRotorPhase.SPINNING);
        check("paint im Hochlauf", paints(c, 660, 520));

        c.advance(400);
        check("Lauf endet im Zustand DONE", c.getPhase() == FRotorPhase.DONE);
        check("Rotor steht", c.getRpm() == 0);
        check("Trennung fortgeschritten", c.getSeparation() > 0);
        check("paint fertig", paints(c, 660, 520));

        c.reset();
        check("reset -> IDLE", c.getPhase() == FRotorPhase.IDLE);
        check("Trennung zurückgesetzt", c.getSeparation() == 0);

        c.start();
        c.advance(30);
        c.stop();
        check("stop -> Auslauf", c.getPhase() == FRotorPhase.DECELERATING);
        c.advance(400);
        check("nach dem Auslauf DONE", c.getPhase() == FRotorPhase.DONE);

        c.finishRun();
        check("finishRun trennt vollständig", c.getSeparation() == 1);

        check("Phasenflags", FRotorPhase.SPINNING.isSpinning()
                && FRotorPhase.SPINNING.isLidClosed()
                && !FRotorPhase.IDLE.isActive()
                && FRotorPhase.CLOSING.isActive());
    }

    private static void testSeparation() {
        section("Trennung");
        FCentrifuge c = new FCentrifuge(DefaultFCentrifugeModel.blood());
        c.setSize(660, 520);
        c.setSeparation(0);
        check("paint durchmischt", paints(c, 660, 520));
        c.setSeparation(0.5);
        check("paint halb getrennt", paints(c, 660, 520));
        c.setSeparation(1);
        check("paint getrennt", paints(c, 660, 520));

        c.setSeparation(5);
        check("Trennung geklemmt", c.getSeparation() <= 1);
        c.setSeparation(-5);
        check("Trennung geklemmt (unten)", c.getSeparation() >= 0);

        // Phasenreihenfolge: schwerste zuerst
        FSample s = c.getModel().getSample(0);
        List<FFraction> byD = s.getFractionsByDensity();
        boolean sorted = true;
        for (int i = 1; i < byD.size(); i++) {
            if (byD.get(i - 1).getDensity() < byD.get(i).getDensity()) { sorted = false; break; }
        }
        check("Phasen nach Dichte sortiert, schwerste zuerst", sorted);
        check("Anteile ergeben etwa 1", Math.abs(s.getTotalShare() - 1.0) < 0.05);
        check("mittlere Dichte plausibel",
                s.getMeanDensity() > 1.0 && s.getMeanDensity() < 1.15);
    }

    private static void testRotorsAndPalettes() {
        section("Rotorbauarten und Paletten");
        FRotorType[] types = FRotorType.values();
        FCentrifugePalette[] pals = FCentrifugePalette.values();
        for (int i = 0; i < types.length; i++) {
            for (int k = 0; k < pals.length; k++) {
                FCentrifuge c = new FCentrifuge(DefaultFCentrifugeModel.gradient());
                c.setRotorType(types[i]);
                c.setPalette(pals[k]);
                c.setSeparation(0.7);
                check(types[i].name() + " / " + pals[k].name(), paints(c, 600, 460));
            }
        }
        for (int k = 0; k < pals.length; k++) {
            boolean ok = true;
            for (double t = -0.5; t <= 1.5; t += 0.25) {
                if (pals[k].ramp(t) == null) { ok = false; break; }
            }
            ok = ok && pals[k].colorFor(1.05, 1.05, 1.05) != null;   // entartete Spanne
            check(pals[k].name() + " liefert überall eine Farbe", ok);
        }
    }

    private static void testEdgeModels() {
        section("Modell-Randfälle");

        FCentrifuge empty = new FCentrifuge(new DefaultFCentrifugeModel(6));
        empty.finishRun();
        check("leere Becher", paints(empty, 600, 460));

        DefaultFCentrifugeModel one = new DefaultFCentrifugeModel(2, 5, 3000);
        one.setSample(0, new FSample("nur eine", 5));
        FCentrifuge c1 = new FCentrifuge(one);
        c1.finishRun();
        check("zwei Plätze, einer belegt", paints(c1, 600, 460));

        DefaultFCentrifugeModel noFrac = new DefaultFCentrifugeModel(4);
        FSample bare = new FSample("ohne Phasen", 10);
        noFrac.setSample(0, bare);
        FCentrifuge c2 = new FCentrifuge(noFrac);
        c2.setSeparation(1);
        check("Probe ohne Phasen", paints(c2, 600, 460));
        check("mittlere Dichte fällt auf 1.0 zurück", bare.getMeanDensity() == 1.0);

        DefaultFCentrifugeModel zero = new DefaultFCentrifugeModel(4);
        FSample z = new FSample("Nullanteile", 10);
        z.addFraction("A", 0, 1.0);
        z.addFraction("B", 0, 2.0);
        zero.setSample(0, z);
        FCentrifuge c3 = new FCentrifuge(zero);
        c3.setSeparation(1);
        check("Phasen mit Anteil 0", paints(c3, 600, 460));

        DefaultFCentrifugeModel many = new DefaultFCentrifugeModel(24, 14, 30000);
        for (int i = 0; i < 24; i++) {
            FSample s = new FSample("S" + i, 4 + (i % 5));
            s.addFraction("leicht", 0.5, 1.00);
            s.addFraction("schwer", 0.5, 1.30);
            many.setSample(i, s);
        }
        FCentrifuge c4 = new FCentrifuge(many);
        c4.setSeparation(0.8);
        check("24 Becher", paints(c4, 900, 700));

        many.setBucketCount(10);
        check("Becherzahl verkleinert", c4.getModel().getBucketCount() == 10);
        check("paint nach Umbau", paints(c4, 900, 700));

        FCentrifuge c5 = new FCentrifuge();
        c5.setModel(null);
        check("null-Model malt", paints(c5, 600, 460));
        check("null-Model ohne Unwucht", c5.getImbalance() == 0);
        check("null-Model liefert RCF-Ersatzwerte", c5.getMaxRcf() > 0);
    }

    private static void testMouse() {
        section("Maus: Auswahl");
        FCentrifuge c = new FCentrifuge(DefaultFCentrifugeModel.blood());
        c.setSize(660, 520);
        c.finishRun();
        paints(c, 660, 520);

        boolean hit = false;
        for (int x = 0; x < 660 && !hit; x += 3) {
            for (int y = 0; y < 460 && !hit; y += 3) {
                c.dispatchEvent(move(c, x, y));
                c.dispatchEvent(press(c, x, y));
                if (c.getSelectedBucket() >= 0) hit = true;
            }
        }
        check("Becher per Maus getroffen", hit);
        check("paint mit Auswahl", paints(c, 660, 520));

        c.clearSelection();
        check("clearSelection", c.getSelectedBucket() < 0);

        c.select(2);
        check("select setzt den Becher", c.getSelectedBucket() == 2);
        check("Probe abrufbar", c.getSelectedSample() != null);
        c.select(999);
        check("ungültiger Index hebt auf", c.getSelectedBucket() == -1);

        c.setInteractive(false);
        c.dispatchEvent(move(c, 330, 260));
        c.dispatchEvent(press(c, 330, 260));
        check("nicht interaktiv wählt nicht", c.getSelectedBucket() == -1);
    }

    private static void testPopup() {
        section("Popup-Overlay");
        BufferedImage img = new BufferedImage(600, 400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            FTubePopup p = new FCentrifuge().getPopup();
            Font tf = FTheme.getInstance().getFont(FFontRole.LABEL);
            Font lf = FTheme.getInstance().getFont(FFontRole.CAPTION);
            String[] lines = { "12.6 g · Platz 1", "1700 × g", "Plasma 1.025", null };
            Color[] sw = { null, null, new Color(0xF2, 0xDF, 0x8A), null };

            p.paint(g, 300, 200, 600, 400, "EDTA-1", lines, sw,
                    new Color(0x00, 0xB5, 0xAD), 1f, tf, lf);
            p.paint(g, 592, 8, 600, 400, "Rand rechts", lines, null, Color.WHITE, 0.6f, tf, lf);
            p.paint(g, 6, 396, 600, 400, "Rand unten", lines, sw, Color.WHITE, 1f, tf, lf);
            p.paint(g, 300, 200, 600, 400, "unsichtbar", lines, sw, Color.WHITE, 0f, tf, lf);
            p.paint(g, 300, 200, 600, 400, "ohne Zeilen", null, null, Color.WHITE, 1f, tf, lf);
            check("Popup malt in allen Lagen", true);
        } catch (RuntimeException ex) {
            check("Popup malt in allen Lagen", false);
            ex.printStackTrace();
        } finally {
            g.dispose();
        }
    }

    private static void testStylers() {
        section("Styler-Presets");
        FCentrifugeStyler[] presets = {
                FCentrifugeStyler.fStyle(),
                FCentrifugeStyler.bloodBank(),
                FCentrifugeStyler.microfuge(),
                FCentrifugeStyler.ultracentrifuge(),
                FCentrifugeStyler.analytic(),
                FCentrifugeStyler.showpiece()
        };
        for (int i = 0; i < presets.length; i++) {
            FCentrifuge c = new FCentrifuge(DefaultFCentrifugeModel.pellet());
            presets[i].apply(c);
            c.setSeparation(0.6);
            c.start();
            c.advance(60);
            check("Preset " + i + " angewandt und gemalt", paints(c, 640, 500));
        }
        new FCentrifugeStyler().apply(null);
        check("apply(null) wirft nicht", true);
    }

    private static void testListeners() {
        section("Ereignisse");
        final int[] counts = new int[5];   // start, phase, finish, select, imbalance
        FCentrifuge c = new FCentrifuge(DefaultFCentrifugeModel.blood());
        c.setTargetRpm(1500);
        c.setAccelRate(500);
        c.setBrakeRate(500);
        c.setRunDuration(0.3);
        FCentrifugeListener l = new FCentrifugeListener() {
            @Override public void runStarted(FCentrifuge x) { counts[0]++; }
            @Override public void phaseChanged(FCentrifuge x, FRotorPhase f, FRotorPhase t) { counts[1]++; }
            @Override public void runFinished(FCentrifuge x) { counts[2]++; }
            @Override public void sampleSelected(FCentrifuge x, int b, FSample s) { counts[3]++; }
            @Override public void imbalanceDetected(FCentrifuge x, double v) { counts[4]++; }
        };
        c.addCentrifugeListener(l);

        c.start();
        check("runStarted gefeuert", counts[0] == 1);
        c.advance(400);
        check("phaseChanged mehrfach gefeuert", counts[1] >= 4);
        check("runFinished gefeuert", counts[2] == 1);

        c.select(1);
        check("sampleSelected gefeuert", counts[3] == 1);

        // Unwucht erzeugen und erneut starten
        ((DefaultFCentrifugeModel) c.getModel()).removeSample(0);
        c.start();
        c.advance(200);
        check("imbalanceDetected gefeuert", counts[4] >= 1);

        int before = counts[0];
        c.removeCentrifugeListener(l);
        c.start();
        check("nach remove keine Ereignisse mehr", counts[0] == before);

        FCentrifugeListener.Adapter ad = new FCentrifugeListener.Adapter();
        ad.runStarted(c);
        ad.phaseChanged(c, FRotorPhase.IDLE, FRotorPhase.DONE);
        ad.runFinished(c);
        ad.sampleSelected(c, 0, null);
        ad.imbalanceDetected(c, 0.5);
        check("Adapter ist no-op", true);
    }

    private static void testBeanInfo() {
        section("BeanInfo");
        FCentrifugeBeanInfo bi = new FCentrifugeBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        check("Icon 16x16", i16 != null && i16.getWidth(null) == 16);
        check("Icon 32x32", i32 != null && i32.getWidth(null) == 32);
        check("Mono-Icon", bi.getIcon(BeanInfo.ICON_MONO_32x32) != null);
        check("unbekannte Icon-Art -> null", bi.getIcon(999) == null);

        PropertyDescriptor[] pds = bi.getPropertyDescriptors();
        check("PropertyDescriptors vorhanden", pds != null && pds.length > 40);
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

    private static MouseEvent move(FCentrifuge c, int x, int y) {
        return new MouseEvent(c, MouseEvent.MOUSE_MOVED,
                System.currentTimeMillis(), 0, x, y, 0, false);
    }

    private static MouseEvent press(FCentrifuge c, int x, int y) {
        return new MouseEvent(c, MouseEvent.MOUSE_PRESSED,
                System.currentTimeMillis(), 0, x, y, 1, false);
    }

    private static boolean paints(FCentrifuge c, int w, int h) {
        BufferedImage img = new BufferedImage(Math.max(1, w), Math.max(1, h),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            c.setSize(w, h);
            c.paint(g);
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
