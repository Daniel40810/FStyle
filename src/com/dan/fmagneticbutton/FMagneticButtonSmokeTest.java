package com.dan.fmagneticbutton;

import javax.swing.ButtonModel;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.PropertyDescriptor;

/**
 * Headless Smoke-Test fuer FMagneticButton: erzwingt alle Paint-Pfade, prueft
 * die Federphysik auf Stabilitaet (keine NaN, keine Explosion, garantierte
 * Rueckkehr in die Ruhelage), den Tropfen-Lebenszyklus, die Metaball-Bruecke
 * und die BeanInfo. Gehoert nicht ins Bibliotheks-JAR.
 */
public final class FMagneticButtonSmokeTest {

    private static int checks = 0;
    private static int fails = 0;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        testHullBasics();
        testHullStability();
        testHullReturnsToRest();
        testMetaball();
        testDropLifecycle();
        testPaintAllStates();
        testInteraction();
        testStylerAndBeanInfo();
        testPreferredSize();

        System.out.println();
        System.out.println("Checks: " + checks + "   Fehler: " + fails);
        if (fails > 0) System.exit(1);
    }

    // ---------------------------------------------------------------- Huelle

    private static void testHullBasics() {
        FMagneticHull h = new FMagneticHull();
        check("Standardanzahl", h.getCount() == 32);
        h.setCount(3);
        check("Untergrenze greift", h.getCount() == 8);
        h.setCount(500);
        check("Obergrenze greift", h.getCount() == 96);
        h.setCount(32);

        h.buildRest(20, 20, 200, 60, 30);
        check("Zentrum korrekt", Math.abs(h.getCenterX() - 120) < 0.001
                && Math.abs(h.getCenterY() - 50) < 0.001);

        // Normalen muessen normiert sein und nach aussen zeigen
        for (int i = 0; i < h.getCount(); i++) {
            double nx = h.normalX(i), ny = h.normalY(i);
            check("Normale normiert", Math.abs(Math.hypot(nx, ny) - 1.0) < 1e-6);
            double ox = h.pointX(i) - h.getCenterX();
            double oy = h.pointY(i) - h.getCenterY();
            check("Normale zeigt nach aussen", nx * ox + ny * oy >= -1e-6);
        }

        // Punkte muessen auf der Kontur liegen (innerhalb des Rechtecks)
        for (int i = 0; i < h.getCount(); i++) {
            check("Punkt im Rahmen",
                    h.pointX(i) >= 19.5 && h.pointX(i) <= 220.5
                 && h.pointY(i) >= 19.5 && h.pointY(i) <=  80.5);
        }

        // Entartete Geometrie darf nicht knallen
        FMagneticHull tiny = new FMagneticHull();
        tiny.buildRest(0, 0, 0, 0, 0);
        tiny.step();
        tiny.buildPath(1.0);
        check("Nullgeometrie ueberlebt", true);
    }

    private static void testHullStability() {
        FMagneticHull h = new FMagneticHull();
        h.setCount(48);
        h.buildRest(10, 10, 240, 70, 35);
        h.maxDeform = 25;

        // brutale Dauerbelastung: starkes Feld aus wechselnden Richtungen
        for (int f = 0; f < 600; f++) {
            double a = f * 0.11;
            h.applyMagnet(130 + 120 * Math.cos(a), 45 + 60 * Math.sin(a), 3.0, 60, 1.0);
            if (f % 37 == 0) h.impulse(130, 45, -8.0, 40);
            h.step();
        }
        for (int i = 0; i < h.getCount(); i++) {
            double x = h.pointX(i), y = h.pointY(i);
            check("kein NaN", !Double.isNaN(x) && !Double.isNaN(y));
            check("endlich", !Double.isInfinite(x) && !Double.isInfinite(y));
        }
        check("Auslenkung bleibt gedeckelt", h.maxDisplacement() <= 25.0001);

        Path2D.Double p = h.buildPath(1.0);
        check("Pfad unter Last baubar", p != null && !p.getPathIterator(null).isDone());
    }

    private static void testHullReturnsToRest() {
        FMagneticHull h = new FMagneticHull();
        h.buildRest(10, 10, 200, 60, 30);
        h.impulse(110, 40, -10.0, 50);
        h.step();
        check("Stoss lenkt aus", h.maxDisplacement() > 0.5);

        for (int i = 0; i < 800; i++) h.step();
        check("kehrt in die Ruhelage zurueck", h.maxDisplacement() < 0.05);

        // relax() muss sofort daempfen
        h.impulse(110, 40, -10.0, 50);
        h.step();
        double before = h.maxDisplacement();
        for (int i = 0; i < 40; i++) h.relax(0.30);
        check("relax daempft", h.maxDisplacement() < before * 0.5);

        h.impulse(110, 40, -10.0, 50);
        h.reset();
        check("reset raeumt auf", h.maxDisplacement() == 0.0 && h.getDropCount() == 0);
    }

    private static void testMetaball() {
        // ueberlappend -> Bruecke
        Path2D.Double p = FMagneticHull.metaball(0, 0, 30, 40, 0, 10, 0.5, 2.4, 200);
        check("Bruecke bei Naehe", p != null);

        // zu weit weg -> keine Bruecke
        check("keine Bruecke bei Distanz",
                FMagneticHull.metaball(0, 0, 30, 400, 0, 10, 0.5, 2.4, 100) == null);

        // einer im anderen -> keine Bruecke
        check("keine Bruecke bei Einschluss",
                FMagneticHull.metaball(0, 0, 30, 2, 0, 10, 0.5, 2.4, 200) == null);

        // Radius 0 -> keine Bruecke
        check("keine Bruecke ohne Radius",
                FMagneticHull.metaball(0, 0, 0, 40, 0, 10, 0.5, 2.4, 200) == null);

        // identische Zentren -> keine Bruecke, kein Absturz
        check("keine Bruecke bei Deckung",
                FMagneticHull.metaball(5, 5, 12, 5, 5, 12, 0.5, 2.4, 200) == null);

        // Koordinaten der erzeugten Bruecke muessen endlich sein
        double[] co = new double[6];
        java.awt.geom.PathIterator it = p.getPathIterator(null);
        while (!it.isDone()) {
            int t = it.currentSegment(co);
            int n = (t == java.awt.geom.PathIterator.SEG_CUBICTO) ? 6
                  : (t == java.awt.geom.PathIterator.SEG_QUADTO) ? 4
                  : (t == java.awt.geom.PathIterator.SEG_CLOSE) ? 0 : 2;
            for (int i = 0; i < n; i++) {
                check("Brueckenkoordinate endlich",
                        !Double.isNaN(co[i]) && !Double.isInfinite(co[i]));
            }
            it.next();
        }
    }

    private static void testDropLifecycle() {
        FMagneticHull h = new FMagneticHull();
        h.buildRest(20, 20, 200, 60, 30);
        h.setMaxDrops(2);

        FMagneticHull.Drop d = h.spawnDrop(0, 7, 3.5);
        check("Tropfen entsteht", d != null && h.getDropCount() == 1);
        h.spawnDrop(8, 7, 3.5);
        check("zweiter Tropfen", h.getDropCount() == 2);
        check("Limit greift", h.spawnDrop(16, 7, 3.5) == null && h.getDropCount() == 2);

        int guard = 0;
        boolean sawMerging = false;
        while (h.getDropCount() > 0 && guard++ < 3000) {
            h.step();
            for (FMagneticHull.Drop dd : h.getDrops()) {
                check("Tropfen endlich", !Double.isNaN(dd.x) && !Double.isNaN(dd.y));
                if (dd.merging) sawMerging = true;
            }
        }
        check("Tropfen verschmelzen sichtbar", sawMerging);
        check("Tropfen verschwinden wieder", h.getDropCount() == 0);
        check("Verschmelzen dauert nicht ewig", guard < 3000);

        h.spawnDrop(0, 7, 3.5);
        h.setMaxDrops(0);
        check("maxDrops=0 raeumt ab", h.getDropCount() == 0);

        // ungueltiger Index darf nicht knallen
        h.setMaxDrops(3);
        h.spawnDrop(-5, 7, 3.5);
        h.spawnDrop(9999, 7, 3.5);
        check("Index wird gefaltet", h.getDropCount() == 2);
    }

    // ---------------------------------------------------------------- Button

    private static void testPaintAllStates() {
        BufferedImage img = new BufferedImage(300, 130, BufferedImage.TYPE_INT_ARGB);

        for (FMagneticButtonVariant v : FMagneticButtonVariant.values()) {
            for (FMagneticMode mo : FMagneticMode.values()) {
                FMagneticButton b = new FMagneticButton("Test", v);
                b.setMode(mo);
                b.setSize(300, 130);
                b.setFIcon(new ImageIcon(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)));
                paint(img, b, v + "/" + mo + " idle");

                ButtonModel m = b.getModel();
                m.setRollover(true);
                move(b, 250, 40);
                for (int i = 0; i < 15; i++) b.tick();
                paint(img, b, v + "/" + mo + " hover");

                m.setArmed(true);
                m.setPressed(true);
                for (int i = 0; i < 10; i++) b.tick();
                paint(img, b, v + "/" + mo + " pressed");

                m.setPressed(false);
                m.setArmed(false);
                for (int i = 0; i < 25; i++) b.tick();   // Tropfen unterwegs
                paint(img, b, v + "/" + mo + " drop");

                m.setRollover(false);
                move(b, -1, -1);
                for (int i = 0; i < 40; i++) b.tick();

                b.setEnabled(false);
                for (int i = 0; i < 10; i++) b.tick();
                paint(img, b, v + "/" + mo + " disabled");
            }
        }

        // Sonderfaelle
        FMagneticButton eckig = new FMagneticButton("Eckig");
        eckig.setArc(0);
        eckig.setHaloVisible(false);
        eckig.setShineVisible(false);
        eckig.setDropEnabled(false);
        eckig.setSize(240, 110);
        paint(img, eckig, "arc=0 ohne Effekte");

        FMagneticButton leer = new FMagneticButton("");
        leer.setSize(70, 70);
        paint(img, leer, "leerer Text");

        FMagneticButton winzig = new FMagneticButton("X");
        winzig.setDeformMargin(0);
        winzig.setPadX(0);
        winzig.setPadY(0);
        winzig.setSize(10, 10);
        for (int i = 0; i < 5; i++) winzig.tick();
        paint(img, winzig, "Minimalgroesse");

        FMagneticButton nullSize = new FMagneticButton("Y");
        nullSize.setSize(0, 0);
        nullSize.tick();
        paint(img, nullSize, "Nullgroesse");

        FMagneticButton vielePunkte = new FMagneticButton("96 Punkte");
        vielePunkte.setHullPoints(96);
        vielePunkte.setSize(300, 130);
        for (int i = 0; i < 10; i++) vielePunkte.tick();
        paint(img, vielePunkte, "96 Kontrollpunkte");
    }

    private static void testInteraction() {
        final int[] fired = { 0 };
        FMagneticButton b = new FMagneticButton("Klick");
        b.setSize(260, 120);
        b.addActionListener(e -> fired[0]++);

        ButtonModel m = b.getModel();
        m.setRollover(true);
        move(b, 200, 40);
        for (int i = 0; i < 20; i++) b.tick();
        check("Hover verformt die Huelle", b.getHull().maxDisplacement() > 0.3);

        m.setArmed(true);
        m.setPressed(true);
        for (int i = 0; i < 6; i++) b.tick();
        m.setPressed(false);
        check("Klick feuert genau ein ActionEvent", fired[0] == 1);

        b.tick();
        check("Loslassen loest einen Tropfen", b.getDropCount() == 1);

        // ohne Tropfen-Funktion
        b.setDropEnabled(false);
        b.getHull().reset();
        m.setPressed(true);
        for (int i = 0; i < 4; i++) b.tick();
        m.setPressed(false);
        b.tick();
        check("dropEnabled=false loest keinen Tropfen", b.getDropCount() == 0);

        // Cursor weg -> zurueck in die Ruhelage
        m.setArmed(false);
        m.setRollover(false);
        move(b, -1, -1);
        for (int i = 0; i < 900; i++) b.tick();
        check("entspannt sich vollstaendig", b.getHull().maxDisplacement() < 0.05);

        // JELLY: kein Cursor-Feld
        FMagneticButton j = new FMagneticButton("Jelly");
        j.setMode(FMagneticMode.JELLY);
        j.setSize(260, 120);
        j.getModel().setRollover(true);
        move(j, 240, 30);
        for (int i = 0; i < 30; i++) j.tick();
        check("JELLY ignoriert den Cursor", j.getHull().maxDisplacement() < 0.05);
        j.wobbleAt(130, 60, -4.0);
        j.tick();
        check("JELLY reagiert auf wobbleAt", j.getHull().maxDisplacement() > 0.3);

        // REPEL muss in die Gegenrichtung wirken
        FMagneticButton att = new FMagneticButton("A");
        FMagneticButton rep = new FMagneticButton("A");
        att.setSize(260, 120); rep.setSize(260, 120);
        rep.setMode(FMagneticMode.REPEL);
        att.getModel().setRollover(true); rep.getModel().setRollover(true);
        move(att, 250, 60); move(rep, 250, 60);
        for (int i = 0; i < 25; i++) { att.tick(); rep.tick(); }
        int idx = att.getHull().nearestIndex(250, 60);
        double dAtt = att.getHull().pointX(idx);
        double dRep = rep.getHull().pointX(idx);
        check("REPEL weicht gegenueber ATTRACT zurueck", dRep < dAtt);

        // spillDrop / resetShape
        FMagneticButton s = new FMagneticButton("S");
        s.setSize(260, 120);
        s.spillDrop();
        check("spillDrop erzeugt Tropfen", s.getDropCount() == 1);
        s.resetShape();
        check("resetShape raeumt Tropfen ab", s.getDropCount() == 0);

        // Disabled friert ein
        FMagneticButton d = new FMagneticButton("D");
        d.setSize(260, 120);
        d.wobbleAt(130, 60, -6.0);
        d.tick();
        d.setEnabled(false);
        for (int i = 0; i < 60; i++) d.tick();
        check("disabled erstarrt", d.getHull().maxDisplacement() < 0.05);
    }

    private static void testStylerAndBeanInfo() throws Exception {
        FMagneticButton b = new FMagneticButton("Styler");
        b.setSize(260, 120);

        FMagneticButtonStyler.primary().apply(b);
        FMagneticButtonStyler.mercury().apply(b);
        check("mercury setzt Punkte", b.getHullPoints() == 44);
        FMagneticButtonStyler.jelly().apply(b);
        check("jelly setzt Modus", b.getMode() == FMagneticMode.JELLY);
        FMagneticButtonStyler.shy().apply(b);
        check("shy stellt auf REPEL", b.getMode() == FMagneticMode.REPEL);
        check("shy schaltet Tropfen ab", !b.isDropEnabled());
        FMagneticButtonStyler.danger().apply(b);
        check("danger setzt Variante", b.getVariant() == FMagneticButtonVariant.DANGER);
        FMagneticButtonStyler.hero().apply(b);
        check("hero setzt Variante", b.getVariant() == FMagneticButtonVariant.ACCENT);

        FMagneticButtonStyler copy = FMagneticButtonStyler.mercury().copy();
        check("Styler-Kopie traegt Werte", copy.hullPoints == 44 && copy.tension == 0.55);

        FMagneticButtonStyler.styleFromTheme(b);
        check("Theme-Styling laeuft durch", b.getGlassRim() != null);
        paint(new BufferedImage(260, 120, BufferedImage.TYPE_INT_ARGB), b, "nach Theme-Styling");

        FMagneticButtonBeanInfo bi = new FMagneticButtonBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        check("Icon 16x16", i16 != null && i16.getWidth(null) == 16);
        check("Icon 32x32", i32 != null && i32.getWidth(null) == 32);
        check("Mono-Icon", bi.getIcon(BeanInfo.ICON_MONO_32x32) != null);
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
        FMagneticButton b = new FMagneticButton("Ein laengerer Text");
        java.awt.Dimension d1 = b.getPreferredSize();
        check("PreferredSize positiv", d1.width > 0 && d1.height > 0);

        b.setDeformMargin(45);
        java.awt.Dimension d2 = b.getPreferredSize();
        check("deformMargin vergroessert", d2.width > d1.width && d2.height > d1.height);

        b.setPreferredSize(new java.awt.Dimension(321, 99));
        check("explizite PreferredSize gewinnt",
                b.getPreferredSize().width == 321 && b.getPreferredSize().height == 99);
    }

    // ---------------------------------------------------------------- Helfer

    private static void move(FMagneticButton b, int x, int y) {
        int id = x < 0 ? java.awt.event.MouseEvent.MOUSE_EXITED
                       : java.awt.event.MouseEvent.MOUSE_MOVED;
        b.dispatchEvent(new java.awt.event.MouseEvent(b, id,
                System.currentTimeMillis(), 0, x, y, 0, false));
    }

    private static void paint(BufferedImage img, FMagneticButton b, String what) {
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
