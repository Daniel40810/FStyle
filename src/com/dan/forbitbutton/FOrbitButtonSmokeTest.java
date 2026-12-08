package com.dan.forbitbutton;

import com.dan.fstyle.FGlowBuffer;

import javax.swing.ButtonModel;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.PropertyDescriptor;
import java.awt.Image;

/**
 * Headless Smoke-Test: erzwingt alle Paint-Pfade, prueft die Charge-Zustands-
 * maschine, die Event-Unterdrueckung, die BeanInfo-Icons und die Bahnmathematik.
 * Gehoert nicht ins Bibliotheks-JAR.
 */
public final class FOrbitButtonSmokeTest {

    private static int checks = 0;
    private static int fails = 0;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        testTrajectories();
        testParticleSystem();
        testPaintAllStates();
        testChargeCompletes();
        testChargeAborts();
        testNormalClickFires();
        testProgrammaticIgnite();
        testBeanInfo();
        testPreferredSize();

        System.out.println();
        System.out.println("Checks: " + checks + "   Fehler: " + fails);
        if (fails > 0) System.exit(1);
    }

    // ---------------------------------------------------------------- Tests

    private static void testTrajectories() {
        double[] p = new double[2];
        for (FOrbitTrajectory t : FOrbitTrajectory.values()) {
            double maxR = 0;
            for (int i = 0; i <= 360; i++) {
                t.point(i / 360.0, 100, 50, 40, 20, p);
                check(t + ": x endlich", isFinite(p[0]));
                check(t + ": y endlich", isFinite(p[1]));
                maxR = Math.max(maxR, Math.hypot(p[0] - 100, p[1] - 50));
                double d = t.depth(i / 360.0, 20);
                check(t + ": depth in [-1,1]", d >= -1.0001 && d <= 1.0001);
            }
            check(t + ": Bahn hat Ausdehnung", maxR > 5);
            check(t + ": Bahn bleibt begrenzt", maxR < 60);
            check(t + ": Anzeigename gesetzt",
                    t.getDisplayName() != null && t.getDisplayName().length() > 0);
        }
    }

    private static void testParticleSystem() {
        FOrbitParticleSystem ps = new FOrbitParticleSystem();
        ps.setSeed(42);
        ps.setCount(5);
        check("Satellitenzahl", ps.getCount() == 5);
        ps.setCount(999);
        check("Satellitenzahl gedeckelt", ps.getCount() == 24);
        ps.setCount(4);

        FGlowBuffer buf = new FGlowBuffer(200, 100);
        int front = 0, back = 0;
        for (int frame = 0; frame < 120; frame++) {
            ps.advance(0.01, 1.0);
            ps.layout(FOrbitTrajectory.ELLIPSE, 100, 50, 60, 30, 1.0);
            for (int i = 0; i < ps.getCount(); i++) {
                if (ps.getDepth(i) >= 0) front++; else back++;
                check("Phase in [0,1)", ps.getPhase(i) >= 0 && ps.getPhase(i) < 1.0);
            }
        }
        check("beide Tiefenhaelften kommen vor", front > 0 && back > 0);

        buf.clear();
        ps.paintOrbiters(buf, true, java.awt.Color.CYAN, java.awt.Color.PINK, 3, 1.0, 6, 0.014);
        ps.paintOrbiters(buf, false, java.awt.Color.CYAN, java.awt.Color.PINK, 3, 1.0, 6, 0.014);
        check("Glow-Puffer beschrieben", buf.getSplatCount() > 0);

        ps.burstFromOrbiters(6, 3.0, java.awt.Color.CYAN, java.awt.Color.PINK);
        check("Burst erzeugt Funken", ps.getSparkCount() > 0);

        ps.setMaxSparks(10);
        ps.burstAt(50, 50, 500, 2.0, java.awt.Color.CYAN, java.awt.Color.PINK);
        check("Funken-Obergrenze greift", ps.getSparkCount() <= 10);

        int guard = 0;
        while (ps.getSparkCount() > 0 && guard++ < 500) ps.advance(0.01, 1.0);
        check("Funken sterben aus", ps.getSparkCount() == 0);

        ps.setCount(0);
        buf.clear();
        ps.layout(FOrbitTrajectory.SPIRAL, 100, 50, 60, 30, 1.0);
        ps.paintOrbiters(buf, true, java.awt.Color.CYAN, java.awt.Color.PINK, 3, 1.0, 6, 0.014);
        check("0 Satelliten ist zulaessig", buf.getSplatCount() == 0);
    }

    private static void testPaintAllStates() {
        BufferedImage img = new BufferedImage(260, 110, BufferedImage.TYPE_INT_ARGB);

        for (FOrbitButtonVariant v : FOrbitButtonVariant.values()) {
            for (FOrbitTrajectory t : FOrbitTrajectory.values()) {
                FOrbitButton b = new FOrbitButton("Test", v);
                b.setTrajectory(t);
                b.setSize(260, 110);
                b.setFIcon(new ImageIcon(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)));
                paint(img, b, v + "/" + t + " idle");

                // Hover + Press ueber das Model
                ButtonModel m = b.getModel();
                m.setRollover(true);
                for (int i = 0; i < 12; i++) b.tick();
                paint(img, b, v + "/" + t + " hover");

                m.setArmed(true);
                m.setPressed(true);
                for (int i = 0; i < 12; i++) b.tick();
                paint(img, b, v + "/" + t + " pressed");

                m.setPressed(false);
                m.setArmed(false);
                m.setRollover(false);
                for (int i = 0; i < 12; i++) b.tick();

                b.setEnabled(false);
                for (int i = 0; i < 6; i++) b.tick();
                paint(img, b, v + "/" + t + " disabled");
            }
        }

        // Sonderfaelle
        FOrbitButton kapsel = new FOrbitButton("Kapsel");
        kapsel.setArc(999);
        kapsel.setOrbiterCount(0);
        kapsel.setTrailLength(0);
        kapsel.setOrbitVisible(false);
        kapsel.setShineVisible(false);
        kapsel.setSize(200, 90);
        paint(img, kapsel, "Kapsel ohne Orbit");

        FOrbitButton leer = new FOrbitButton("");
        leer.setFIcon(null);
        leer.setSize(60, 60);
        paint(img, leer, "leerer Text");

        FOrbitButton winzig = new FOrbitButton("X");
        winzig.setOrbitMargin(0);
        winzig.setPadX(0);
        winzig.setPadY(0);
        winzig.setSize(8, 8);
        paint(img, winzig, "Minimalgroesse");

        FOrbitButton nullSize = new FOrbitButton("Y");
        nullSize.setSize(0, 0);
        paint(img, nullSize, "Nullgroesse");
    }

    private static void testChargeCompletes() {
        final int[] fired = { 0 };
        final int[] started = { 0 }, completed = { 0 }, aborted = { 0 };
        final double[] lastProgress = { -1 };

        FOrbitButton b = new FOrbitButton("Charge");
        b.setChargeRequired(true);
        b.setChargeDurationMs(160);      // ~10 Ticks
        b.setSize(240, 100);
        b.addActionListener(e -> fired[0]++);
        b.addChargeListener(new FOrbitChargeListener() {
            @Override public void chargeStarted(FOrbitButton s) { started[0]++; }
            @Override public void chargeProgress(FOrbitButton s, double p) { lastProgress[0] = p; }
            @Override public void chargeCompleted(FOrbitButton s) { completed[0]++; }
            @Override public void chargeAborted(FOrbitButton s, double p) { aborted[0]++; }
        });

        ButtonModel m = b.getModel();
        m.setArmed(true);
        m.setPressed(true);

        // erste Ticks: noch kein Event
        for (int i = 0; i < 5; i++) b.tick();
        check("waehrend des Ladens kein ActionEvent", fired[0] == 0);
        check("chargeStarted genau einmal", started[0] == 1);
        check("Fortschritt steigt", lastProgress[0] > 0 && lastProgress[0] < 1);
        check("isCharging waehrend des Ladens", b.isCharging());

        for (int i = 0; i < 20; i++) b.tick();
        check("Zuendung feuert genau ein ActionEvent", fired[0] == 1);
        check("chargeCompleted genau einmal", completed[0] == 1);
        check("kein Abbruch gemeldet", aborted[0] == 0);
        check("nicht mehr am Laden", !b.isCharging());

        // gedrueckt halten darf nicht nachzuenden
        for (int i = 0; i < 60; i++) b.tick();
        check("kein Nachzuenden bei Dauerdruck", fired[0] == 1);

        // Loslassen: Model feuert intern -> muss unterdrueckt bleiben
        m.setPressed(false);
        m.setArmed(false);
        for (int i = 0; i < 40; i++) b.tick();
        check("Loslassen feuert kein zweites Event", fired[0] == 1);
        check("Ladung zurueckgeflossen", b.getChargeProgress() == 0.0);
    }

    private static void testChargeAborts() {
        final int[] fired = { 0 }, aborted = { 0 };
        final double[] abortAt = { -1 };

        FOrbitButton b = new FOrbitButton("Abbruch");
        b.setChargeRequired(true);
        b.setChargeDurationMs(1600);     // ~100 Ticks
        b.setSize(240, 100);
        b.addActionListener(e -> fired[0]++);
        b.addChargeListener(new FOrbitChargeListener() {
            @Override public void chargeAborted(FOrbitButton s, double p) {
                aborted[0]++;
                abortAt[0] = p;
            }
        });

        ButtonModel m = b.getModel();
        m.setArmed(true);
        m.setPressed(true);
        for (int i = 0; i < 10; i++) b.tick();
        double mid = b.getChargeProgress();
        check("Teilladung aufgebaut", mid > 0.02 && mid < 0.5);

        m.setPressed(false);
        m.setArmed(false);
        b.tick();
        check("chargeAborted genau einmal", aborted[0] == 1);
        check("Abbruchstand gemeldet", abortAt[0] > 0.0 && abortAt[0] < 1.0);
        check("Abbruch feuert kein ActionEvent", fired[0] == 0);

        for (int i = 0; i < 80; i++) b.tick();
        check("Ladung vollstaendig zurueck", b.getChargeProgress() == 0.0);
        check("weiterhin kein ActionEvent", fired[0] == 0);
    }

    private static void testNormalClickFires() {
        final int[] fired = { 0 };
        FOrbitButton b = new FOrbitButton("Normal");
        b.setSize(200, 90);
        b.addActionListener(e -> fired[0]++);

        ButtonModel m = b.getModel();
        m.setArmed(true);
        m.setPressed(true);
        for (int i = 0; i < 4; i++) b.tick();
        check("Press erzeugt Funken", b.getParticleSystem().getSparkCount() > 0);
        m.setPressed(false);
        check("Normaler Klick feuert ein ActionEvent", fired[0] == 1);

        // Umschalten auf Charge-Modus und zurueck
        b.setChargeRequired(true);
        m.setPressed(true);
        m.setPressed(false);
        check("nach Umschalten unterdrueckt", fired[0] == 1);
        b.setChargeRequired(false);
        check("Ladestand beim Zurueckschalten geleert", b.getChargeProgress() == 0.0);
        m.setPressed(true);
        m.setPressed(false);
        check("zurueckgeschaltet feuert wieder", fired[0] == 2);
    }

    private static void testProgrammaticIgnite() {
        final int[] fired = { 0 }, completed = { 0 };
        FOrbitButton b = new FOrbitButton("Auto");
        b.setChargeRequired(true);
        b.setSize(200, 90);
        b.addActionListener(e -> fired[0]++);
        b.addChargeListener(new FOrbitChargeListener() {
            @Override public void chargeCompleted(FOrbitButton s) { completed[0]++; }
        });

        b.igniteNow();
        check("igniteNow feuert", fired[0] == 1 && completed[0] == 1);

        b.setEnabled(false);
        b.igniteNow();
        check("igniteNow ist bei disabled wirkungslos", fired[0] == 1);

        b.setEnabled(true);
        b.abortCharge();
        check("abortCharge ohne Ladung ist harmlos", fired[0] == 1);

        // Zuendung malen (Schockwelle + Nachglueh-Pfad)
        b.igniteNow();
        BufferedImage img = new BufferedImage(200, 90, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 30; i++) {
            b.tick();
            paint(img, b, "Zuendung Frame " + i);
        }
    }

    private static void testBeanInfo() throws Exception {
        FOrbitButtonBeanInfo bi = new FOrbitButtonBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        Image m16 = bi.getIcon(BeanInfo.ICON_MONO_16x16);
        check("Icon 16x16", i16 != null && i16.getWidth(null) == 16);
        check("Icon 32x32", i32 != null && i32.getWidth(null) == 32);
        check("Mono-Icon 16x16", m16 != null);
        check("unbekannte Icon-Art -> null", bi.getIcon(4711) == null);

        PropertyDescriptor[] pds = bi.getPropertyDescriptors();
        check("PropertyDescriptors vorhanden", pds != null && pds.length > 30);
        for (PropertyDescriptor pd : pds) {
            check("Beschreibung fuer " + pd.getName(),
                    pd.getShortDescription() != null && pd.getShortDescription().length() > 0);
            check("Getter oder Setter fuer " + pd.getName(),
                    pd.getReadMethod() != null || pd.getWriteMethod() != null);
        }

        // Styler-Presets muessen sich anwenden lassen
        FOrbitButton b = new FOrbitButton("Styler");
        FOrbitButtonStyler.primary().apply(b);
        FOrbitButtonStyler.ghost().apply(b);
        FOrbitButtonStyler.hero().apply(b);
        FOrbitButtonStyler.success().apply(b);
        FOrbitButtonStyler.danger().apply(b);
        check("danger erzwingt Charge", b.isChargeRequired());
        check("danger setzt Variante", b.getVariant() == FOrbitButtonVariant.DANGER);
        FOrbitButtonStyler copy = FOrbitButtonStyler.hero().copy();
        check("Styler-Kopie traegt Werte", copy.trajectory == FOrbitTrajectory.LEMNISCATE);

        FOrbitButtonStyler.styleFromTheme(b);
        check("Theme-Styling laeuft durch", b.getGlassRim() != null);
        b.setSize(240, 100);
        paint(new BufferedImage(240, 100, BufferedImage.TYPE_INT_ARGB), b, "nach Theme-Styling");
    }

    private static void testPreferredSize() {
        FOrbitButton b = new FOrbitButton("Ein laengerer Text");
        java.awt.Dimension d1 = b.getPreferredSize();
        check("PreferredSize positiv", d1.width > 0 && d1.height > 0);

        b.setOrbitMargin(40);
        java.awt.Dimension d2 = b.getPreferredSize();
        check("orbitMargin vergroessert die Komponente",
                d2.width > d1.width && d2.height > d1.height);

        b.setPreferredSize(new java.awt.Dimension(333, 77));
        check("explizite PreferredSize gewinnt",
                b.getPreferredSize().width == 333 && b.getPreferredSize().height == 77);
    }

    // ---------------------------------------------------------------- Helfer

    private static void paint(BufferedImage img, FOrbitButton b, String what) {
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

    private static boolean isFinite(double v) {
        return !Double.isNaN(v) && !Double.isInfinite(v);
    }

    private static void check(String what, boolean ok) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("FEHLGESCHLAGEN: " + what);
        }
    }
}
