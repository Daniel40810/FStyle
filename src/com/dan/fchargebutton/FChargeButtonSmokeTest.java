package com.dan.fchargebutton;

import javax.swing.ButtonModel;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.PathIterator;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.PropertyDescriptor;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Headless Smoke-Test fuer FChargeButton: prueft das Model, den Blitzgenerator,
 * die Zustandsmaschine (Laden, Halten, Rasten, Leckstrom, Zuendung, Entladung),
 * die Event-Disziplin, den Anzeigemodus, alle Paint-Pfade und die BeanInfo.
 * Gehoert nicht ins Bibliotheks-JAR.
 */
public final class FChargeButtonSmokeTest {

    private static int checks = 0;
    private static int fails = 0;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        testModel();
        testArcGenerator();
        testChargeAndHold();
        testStagesAndDetents();
        testLeak();
        testArmedMode();
        testDischargeWithoutEvent();
        testDisplayMode();
        testPaintAllStates();
        testStylerAndBeanInfo();
        testPreferredSize();

        System.out.println();
        System.out.println("Checks: " + checks + "   Fehler: " + fails);
        if (fails > 0) System.exit(1);
    }

    // ---------------------------------------------------------------- Model

    private static void testModel() {
        DefaultFChargeModel m = new DefaultFChargeModel();
        check("Startpegel 0", m.getLevel() == 0.0);
        check("Standardstufen 1", m.getStages() == 1);

        m.setLevel(-5);
        check("Untergrenze geklemmt", m.getLevel() == 0.0);
        m.setLevel(7);
        check("Obergrenze geklemmt", m.getLevel() == 1.0);
        check("volle Stufe erreicht", m.getCurrentStage() == 1);

        m.setStages(3);
        m.setLevel(0.0);
        check("Stufe 0 bei leer", m.getCurrentStage() == 0);
        m.setLevel(1.0 / 3.0);
        check("Stufe 1 bei einem Drittel", m.getCurrentStage() == 1);
        m.setLevel(2.0 / 3.0);
        check("Stufe 2 bei zwei Dritteln", m.getCurrentStage() == 2);
        m.setLevel(1.0);
        check("Stufe 3 bei voll", m.getCurrentStage() == 3);
        check("levelOfStage konsistent",
                Math.abs(m.levelOfStage(2) - 2.0 / 3.0) < 1e-9);
        check("levelOfStage geklemmt",
                m.levelOfStage(-3) == 0.0 && m.levelOfStage(99) == 1.0);

        m.setStages(-4);
        check("Stufen-Untergrenze", m.getStages() == 1);
        m.setStages(500);
        check("Stufen-Obergrenze", m.getStages() == 12);

        // Property-Events
        final List<String> seen = new ArrayList<String>();
        DefaultFChargeModel m2 = new DefaultFChargeModel(2);
        m2.addPropertyChangeListener(e -> seen.add(e.getPropertyName()));
        m2.setLevel(0.60);
        check("level-Event", seen.contains("level"));
        check("stage-Event", seen.contains("stage"));

        seen.clear();
        m2.setLevel(0.60 + DefaultFChargeModel.EPS / 4);
        check("Rundungsrauschen wird nicht gemeldet", seen.isEmpty());

        m2.addLevel(0.5);
        check("addLevel klemmt", m2.getLevel() == 1.0);
        m2.snapToStage(1);
        check("snapToStage", Math.abs(m2.getLevel() - 0.5) < 1e-9);
        m2.clear();
        check("clear", m2.getLevel() == 0.0);
        check("toString informativ", m2.toString().contains("level"));

        // Listener abmelden
        DefaultFChargeModel m3 = new DefaultFChargeModel();
        final int[] n = { 0 };
        java.beans.PropertyChangeListener pl = e -> n[0]++;
        m3.addPropertyChangeListener(pl);
        m3.setLevel(0.5);
        int after = n[0];
        m3.removePropertyChangeListener(pl);
        m3.setLevel(0.9);
        check("Listener abmeldbar", n[0] == after);
        m3.addPropertyChangeListener(null);
        m3.removePropertyChangeListener(null);
        check("null-Listener harmlos", true);
    }

    // ---------------------------------------------------------------- Blitze

    private static void testArcGenerator() {
        Random rnd = new Random(1);

        for (int detail = 0; detail <= 7; detail++) {
            double[][] p = FArcGenerator.polyline(0, 0, 100, 0, detail, 20, rnd);
            check("Stuetzpunktzahl bei detail=" + detail, p.length == (1 << detail) + 1);
            check("Startpunkt exakt", p[0][0] == 0 && p[0][1] == 0);
            check("Endpunkt exakt",
                    p[p.length - 1][0] == 100 && p[p.length - 1][1] == 0);
            for (double[] q : p) {
                check("Punkt endlich", !Double.isNaN(q[0]) && !Double.isNaN(q[1])
                        && !Double.isInfinite(q[0]) && !Double.isInfinite(q[1]));
            }
        }

        // Detail wird gedeckelt
        double[][] big = FArcGenerator.polyline(0, 0, 10, 10, 99, 5, rnd);
        check("detail gedeckelt", big.length == (1 << FArcGenerator.MAX_DETAIL) + 1);

        // Entartete Strecke (Start == Ende) darf nicht knallen
        double[][] deg = FArcGenerator.polyline(5, 5, 5, 5, 4, 10, rnd);
        for (double[] q : deg) {
            check("entartete Strecke endlich", !Double.isNaN(q[0]) && !Double.isNaN(q[1]));
        }

        // jitter = 0 muss eine exakt gerade Linie liefern
        double[][] straight = FArcGenerator.polyline(0, 0, 80, 0, 5, 0, rnd);
        for (double[] q : straight) {
            check("ohne Jitter gerade", Math.abs(q[1]) < 1e-9);
        }

        // Zackigkeit muss mit jitter zunehmen
        double rough = roughness(FArcGenerator.polyline(0, 0, 100, 0, 5, 25, new Random(3)));
        double calm  = roughness(FArcGenerator.polyline(0, 0, 100, 0, 5,  2, new Random(3)));
        check("mehr Jitter = zackiger", rough > calm);

        // reproduzierbar bei gleichem Keim
        double[][] a = FArcGenerator.polyline(0, 0, 60, 30, 5, 12, new Random(42));
        double[][] b = FArcGenerator.polyline(0, 0, 60, 30, 5, 12, new Random(42));
        boolean same = true;
        for (int i = 0; i < a.length; i++) {
            if (a[i][0] != b[i][0] || a[i][1] != b[i][1]) { same = false; break; }
        }
        check("gleicher Keim = gleicher Blitz", same);

        // Pfade
        check("bolt liefert Pfad",
                !FArcGenerator.bolt(0, 0, 50, 20, 4, 8, rnd).getPathIterator(null).isDone());
        check("Verzweigungen entstehen",
                !FArcGenerator.branches(FArcGenerator.polyline(0, 0, 100, 0, 5, 10, rnd),
                        1.0, 0.3, 3, 8, rnd).isEmpty());
        check("keine Verzweigungen bei p=0",
                FArcGenerator.branches(FArcGenerator.polyline(0, 0, 100, 0, 5, 10, rnd),
                        0.0, 0.3, 3, 8, rnd).isEmpty());

        // Komplettbogen: alle Koordinaten endlich
        double[] co = new double[6];
        PathIterator it = FArcGenerator.boltWithBranches(0, 0, 90, 40, 5, 10, 0.5, rnd)
                .getPathIterator(null);
        while (!it.isDone()) {
            int t = it.currentSegment(co);
            int n = (t == PathIterator.SEG_CUBICTO) ? 6
                  : (t == PathIterator.SEG_QUADTO) ? 4
                  : (t == PathIterator.SEG_CLOSE) ? 0 : 2;
            for (int i = 0; i < n; i++) {
                check("Bogenkoordinate endlich",
                        !Double.isNaN(co[i]) && !Double.isInfinite(co[i]));
            }
            it.next();
        }
    }

    private static double roughness(double[][] p) {
        double sum = 0;
        for (double[] q : p) sum += Math.abs(q[1]);
        return sum / p.length;
    }

    // ---------------------------------------------------------------- Verhalten

    private static void testChargeAndHold() {
        final int[] fired = { 0 }, ignited = { 0 }, discharged = { 0 };
        FChargeButton b = new FChargeButton("Laden");
        b.setSize(260, 100);
        b.setChargeDurationMs(320);      // ~20 Ticks
        b.setDischargeDurationMs(160);
        b.addActionListener(e -> fired[0]++);
        b.addChargeListener(new FChargeListener() {
            @Override public void ignited(FChargeButton s) { ignited[0]++; }
            @Override public void discharged(FChargeButton s) { discharged[0]++; }
        });

        ButtonModel m = b.getModel();
        m.setArmed(true);
        m.setPressed(true);
        for (int i = 0; i < 8; i++) b.tick();
        double partial = b.getLevel();
        check("laedt beim Halten", partial > 0.05 && partial < 1.0);
        check("Zustand CHARGING", b.getState() == FChargeState.CHARGING);
        check("noch kein ActionEvent", fired[0] == 0);

        // Loslassen: Pegel muss BLEIBEN - das ist der Kern des Konzepts
        m.setPressed(false);
        m.setArmed(false);
        for (int i = 0; i < 40; i++) b.tick();
        check("Pegel bleibt nach dem Loslassen",
                Math.abs(b.getLevel() - partial) < 1e-9);
        check("Zustand HOLDING", b.getState() == FChargeState.HOLDING);
        check("Loslassen feuert kein ActionEvent", fired[0] == 0);

        // Weiterladen bis zur Zuendung
        m.setArmed(true);
        m.setPressed(true);
        for (int i = 0; i < 40; i++) b.tick();
        check("Zuendung feuert genau ein ActionEvent", fired[0] == 1);
        check("ignited genau einmal", ignited[0] == 1);

        // Entladung laeuft sichtbar ab
        for (int i = 0; i < 60; i++) b.tick();
        check("nach der Entladung leer", b.getLevel() == 0.0);
        check("Zustand EMPTY", b.getState() == FChargeState.EMPTY);
        check("discharged genau einmal", discharged[0] == 1);

        // Dauerdruck darf NICHT endlos nachzuenden
        for (int i = 0; i < 400; i++) b.tick();
        check("Dauerdruck zuendet nicht nach", fired[0] == 1);
        check("bleibt waehrend der Sperre leer", b.getLevel() == 0.0);

        // erst Loslassen entriegelt
        release(b);
        b.tick();
        press(b);
        for (int i = 0; i < 6; i++) b.tick();
        check("nach dem Loslassen laedt er wieder", b.getLevel() > 0.05);

        release(b);
        for (int i = 0; i < 10; i++) b.tick();
        check("kein Nachzuenden", fired[0] == 1);
    }

    private static void testStagesAndDetents() {
        final List<Integer> stagesSeen = new ArrayList<Integer>();
        FChargeButton b = new FChargeButton("Stufen", FChargeButtonVariant.ACCENT, 3);
        b.setSize(260, 100);
        b.setChargeDurationMs(320);
        b.setDetentFrames(6);
        b.addChargeListener(new FChargeListener() {
            @Override public void stageReached(FChargeButton s, int stage, int total) {
                stagesSeen.add(Integer.valueOf(stage));
                check("Gesamtzahl korrekt gemeldet", total == 3);
            }
        });

        ButtonModel m = b.getModel();
        m.setArmed(true);
        m.setPressed(true);
        for (int i = 0; i < 200; i++) b.tick();

        check("alle Stufen gemeldet", stagesSeen.size() == 3);
        check("Stufen in Reihenfolge",
                stagesSeen.size() == 3
                && stagesSeen.get(0).intValue() == 1
                && stagesSeen.get(1).intValue() == 2
                && stagesSeen.get(2).intValue() == 3);

        // Rasten muss den Ladevorgang messbar verzoegern
        FChargeButton fast = new FChargeButton("A", FChargeButtonVariant.PRIMARY, 4);
        FChargeButton slow = new FChargeButton("B", FChargeButtonVariant.PRIMARY, 4);
        fast.setSize(260, 100); slow.setSize(260, 100);
        fast.setChargeDurationMs(800); slow.setChargeDurationMs(800);
        fast.setDetentFrames(0);       slow.setDetentFrames(20);
        press(fast); press(slow);
        for (int i = 0; i < 40; i++) { fast.tick(); slow.tick(); }
        check("Rasten bremst den Ladevorgang", slow.getLevel() < fast.getLevel());
    }

    private static void testLeak() {
        FChargeButton b = new FChargeButton("Leck");
        b.setSize(260, 100);
        b.setLeakRate(2.0);           // 2 Pegel/s -> in 0,5 s leer
        b.setLevel(1.0);
        check("Pegel gesetzt", b.getLevel() == 1.0);

        for (int i = 0; i < 5; i++) b.tick();
        check("Leckstrom senkt den Pegel", b.getLevel() < 1.0);

        for (int i = 0; i < 200; i++) b.tick();
        check("laeuft vollstaendig leer", b.getLevel() == 0.0);
        check("Zustand EMPTY nach Leck", b.getState() == FChargeState.EMPTY);

        // ohne Leck bleibt der Pegel stehen
        FChargeButton keep = new FChargeButton("Halt");
        keep.setSize(260, 100);
        keep.setLevel(0.6);
        for (int i = 0; i < 300; i++) keep.tick();
        check("ohne Leck bleibt der Pegel", Math.abs(keep.getLevel() - 0.6) < 1e-9);
    }

    private static void testArmedMode() {
        final int[] fired = { 0 };
        final List<FChargeState> states = new ArrayList<FChargeState>();
        FChargeButton b = new FChargeButton("Scharf");
        b.setSize(260, 100);
        b.setChargeDurationMs(200);
        b.setAutoIgniteOnFull(false);
        b.addActionListener(e -> fired[0]++);
        b.addChargeListener(new FChargeListener() {
            @Override public void stateChanged(FChargeButton s, FChargeState st) {
                states.add(st);
            }
        });

        ButtonModel m = b.getModel();
        press(b);
        for (int i = 0; i < 60; i++) b.tick();
        check("wird scharf statt zu zuenden", b.getState() == FChargeState.ARMED);
        check("scharf feuert noch nicht", fired[0] == 0);
        check("ARMED gemeldet", states.contains(FChargeState.ARMED));

        // gedrueckt halten darf nicht zuenden
        for (int i = 0; i < 60; i++) b.tick();
        check("Dauerdruck zuendet nicht", fired[0] == 0);

        release(b);
        for (int i = 0; i < 5; i++) b.tick();
        check("bleibt scharf nach dem Loslassen", b.getState() == FChargeState.ARMED);
        check("Loslassen zuendet nicht", fired[0] == 0);

        // erneutes Antippen zuendet
        press(b);
        b.tick();
        check("Antippen zuendet", fired[0] == 1);
        release(b);
        for (int i = 0; i < 80; i++) b.tick();
        check("danach leer", b.getLevel() == 0.0);
        check("kein zweites Event", fired[0] == 1);
    }

    private static void testDischargeWithoutEvent() {
        final int[] fired = { 0 }, ignited = { 0 };
        FChargeButton b = new FChargeButton("Entladen");
        b.setSize(260, 100);
        b.setDischargeDurationMs(120);
        b.addActionListener(e -> fired[0]++);
        b.addChargeListener(new FChargeListener() {
            @Override public void ignited(FChargeButton s) { ignited[0]++; }
        });

        b.setLevel(0.9);
        b.discharge();
        for (int i = 0; i < 80; i++) b.tick();
        check("discharge entlaedt", b.getLevel() == 0.0);
        check("discharge feuert kein ActionEvent", fired[0] == 0);
        check("discharge zuendet nicht", ignited[0] == 0);

        b.setLevel(0.5);
        b.clearCharge();
        check("clearCharge leert sofort", b.getLevel() == 0.0);
        check("clearCharge ohne Event", fired[0] == 0);

        b.discharge();
        check("discharge auf leer ist harmlos", b.getState() == FChargeState.EMPTY);

        // ignite() bei disabled bleibt wirkungslos
        b.setEnabled(false);
        b.setLevel(1.0);
        b.ignite();
        check("ignite ist bei disabled wirkungslos", fired[0] == 0);
    }

    private static void testDisplayMode() {
        final int[] fired = { 0 };
        FChargeButton g = new FChargeButton("Anzeige");
        FChargeButtonStyler.gauge().apply(g);
        g.setSize(220, 96);
        g.addActionListener(e -> fired[0]++);

        check("Anzeigemodus gesetzt", !g.isChargeInteractive());

        // Druecken darf NICHT laden, aber ganz normal ausloesen
        ButtonModel m = g.getModel();
        m.setArmed(true);
        m.setPressed(true);
        for (int i = 0; i < 40; i++) g.tick();
        check("Anzeigemodus laedt nicht", g.getLevel() == 0.0);
        m.setPressed(false);
        check("Anzeigemodus feuert normal", fired[0] == 1);

        // Pegel kommt von aussen
        g.setLevel(0.4);
        g.tick();
        check("externer Pegel uebernommen", Math.abs(g.getLevel() - 0.4) < 1e-9);
        check("Zustand HOLDING bei externem Pegel", g.getState() == FChargeState.HOLDING);

        // eigenes Model einhaengen
        DefaultFChargeModel own = new DefaultFChargeModel(4);
        own.setLevel(0.75);
        g.setChargeModel(own);
        check("eigenes Model uebernommen", Math.abs(g.getLevel() - 0.75) < 1e-9);
        check("Stufen aus dem Model", g.getStages() == 4);
        own.setLevel(0.25);
        check("Model treibt die Komponente", Math.abs(g.getLevel() - 0.25) < 1e-9);
        g.setChargeModel(null);
        check("null-Model wird ignoriert", g.getChargeModel() == own);
    }

    private static void testPaintAllStates() {
        BufferedImage img = new BufferedImage(300, 120, BufferedImage.TYPE_INT_ARGB);

        for (FChargeButtonVariant v : FChargeButtonVariant.values()) {
            for (int stages : new int[] { 1, 3 }) {
                FChargeButton b = new FChargeButton("Test", v, stages);
                b.setSize(300, 120);
                b.setShowLevelText(true);
                b.setFIcon(new ImageIcon(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)));

                for (double lv : new double[] { 0.0, 0.01, 0.5, 0.999, 1.0 }) {
                    b.setLevel(lv);
                    for (int i = 0; i < 4; i++) b.tick();
                    paint(img, b, v + "/" + stages + " level=" + lv);
                }

                ButtonModel m = b.getModel();
                m.setRollover(true);
                press(b);
                for (int i = 0; i < 12; i++) b.tick();
                paint(img, b, v + " pressed");
                release(b);
                m.setRollover(false);

                b.setAutoIgniteOnFull(false);
                b.setLevel(1.0);
                for (int i = 0; i < 8; i++) b.tick();
                paint(img, b, v + " armed");

                b.setAutoIgniteOnFull(true);
                b.setLevel(1.0);
                b.ignite();
                for (int i = 0; i < 12; i++) { b.tick(); paint(img, b, v + " discharging"); }

                b.setLevel(0.4);
                b.setEnabled(false);
                for (int i = 0; i < 5; i++) b.tick();
                paint(img, b, v + " disabled");
            }
        }

        // Sonderfaelle
        FChargeButton nackt = new FChargeButton("Nackt");
        nackt.setArcsVisible(false);
        nackt.setBubblesVisible(false);
        nackt.setTicksVisible(false);
        nackt.setElectrodesVisible(false);
        nackt.setShineVisible(false);
        nackt.setAnimated(false);
        nackt.setLevel(0.5);
        nackt.setSize(240, 100);
        for (int i = 0; i < 5; i++) nackt.tick();
        paint(img, nackt, "alle Effekte aus");

        FChargeButton leer = new FChargeButton("");
        leer.setSize(80, 70);
        paint(img, leer, "leerer Text");

        FChargeButton winzig = new FChargeButton("X");
        winzig.setGlowMargin(0);
        winzig.setPadX(0);
        winzig.setPadY(0);
        winzig.setSize(8, 8);
        winzig.setLevel(0.6);
        for (int i = 0; i < 5; i++) winzig.tick();
        paint(img, winzig, "Minimalgroesse");

        FChargeButton nullSize = new FChargeButton("Y");
        nullSize.setSize(0, 0);
        nullSize.tick();
        paint(img, nullSize, "Nullgroesse");

        FChargeButton viele = new FChargeButton("12 Stufen", FChargeButtonVariant.PLASMA, 12);
        viele.setSize(300, 120);
        viele.setLevel(0.8);
        for (int i = 0; i < 6; i++) viele.tick();
        paint(img, viele, "12 Stufen");
    }

    private static void testStylerAndBeanInfo() throws Exception {
        FChargeButton b = new FChargeButton("Styler");
        b.setSize(260, 110);

        FChargeButtonStyler.primary().apply(b);
        FChargeButtonStyler.deploy().apply(b);
        check("deploy setzt 3 Stufen", b.getStages() == 3);
        check("deploy haelt scharf", !b.isAutoIgniteOnFull());
        FChargeButtonStyler.danger().apply(b);
        check("danger setzt Variante", b.getVariant() == FChargeButtonVariant.DANGER);
        FChargeButtonStyler.confirm().apply(b);
        check("confirm setzt 2 Stufen", b.getStages() == 2);
        FChargeButtonStyler.volatileCap().apply(b);
        check("volatileCap setzt Leckstrom", b.getLeakRate() > 0);
        FChargeButtonStyler.gauge().apply(b);
        check("gauge schaltet Interaktion ab", !b.isChargeInteractive());
        check("gauge blendet Boegen aus", !b.isArcsVisible());

        FChargeButtonStyler copy = FChargeButtonStyler.deploy().copy();
        check("Styler-Kopie traegt Werte",
                copy.stages == 3 && !copy.autoIgniteOnFull && copy.showLevelText);

        FChargeButtonStyler.styleFromTheme(b);
        check("Theme-Styling laeuft durch", b.getGlassRim() != null);
        b.setLevel(0.6);
        paint(new BufferedImage(260, 110, BufferedImage.TYPE_INT_ARGB), b, "nach Theme-Styling");

        FChargeButtonBeanInfo bi = new FChargeButtonBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        check("Icon 16x16", i16 != null && i16.getWidth(null) == 16);
        check("Icon 32x32", i32 != null && i32.getWidth(null) == 32);
        check("Mono-Icon", bi.getIcon(BeanInfo.ICON_MONO_16x16) != null);
        check("unbekannte Icon-Art -> null", bi.getIcon(4711) == null);

        PropertyDescriptor[] pds = bi.getPropertyDescriptors();
        check("PropertyDescriptors vorhanden", pds != null && pds.length > 30);
        for (PropertyDescriptor pd : pds) {
            check("Beschreibung fuer " + pd.getName(),
                    pd.getShortDescription() != null && pd.getShortDescription().length() > 0);
            check("Getter oder Setter fuer " + pd.getName(),
                    pd.getReadMethod() != null || pd.getWriteMethod() != null);
        }
    }

    private static void testPreferredSize() {
        FChargeButton b = new FChargeButton("Ein laengerer Text");
        java.awt.Dimension d1 = b.getPreferredSize();
        check("PreferredSize positiv", d1.width > 0 && d1.height > 0);

        b.setShowLevelText(true);
        check("Prozentzeile braucht Hoehe", b.getPreferredSize().height > d1.height);

        b.setGlowMargin(40);
        check("glowMargin vergroessert", b.getPreferredSize().width > d1.width);

        b.setPreferredSize(new java.awt.Dimension(311, 88));
        check("explizite PreferredSize gewinnt",
                b.getPreferredSize().width == 311 && b.getPreferredSize().height == 88);
    }

    // ---------------------------------------------------------------- Helfer

    private static void press(FChargeButton b) {
        b.getModel().setArmed(true);
        b.getModel().setPressed(true);
    }

    private static void release(FChargeButton b) {
        b.getModel().setPressed(false);
        b.getModel().setArmed(false);
    }

    private static void paint(BufferedImage img, FChargeButton b, String what) {
        Graphics2D g = img.createGraphics();
        try {
            b.paint(g);
            checks++;
        } catch (RuntimeException ex) {
            fails++;
            System.out.println("FEHLER beim Malen (" + what + "): " + ex);
            ex.printStackTrace();
        } finally {
            g.dispose();
        }
    }

    private static void check(String what, boolean ok) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("FEHLGESCHLAGEN: " + what);
        }
    }
}
