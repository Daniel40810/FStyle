package com.dan.forbitmenu;

import com.dan.ficons.FIconType;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.PropertyDescriptor;

/**
 * Headless-Smoke-Test für {@link FOrbitMenu}: zwingt alle Mal-Pfade,
 * Animationsphasen, Layout-Modi und die BeanInfo-Icons durch, ohne ein Fenster
 * zu öffnen. Wirft eine Exception, wenn ein Pfad kaputt ist.
 *
 * <p>Aufruf: {@code java -Djava.awt.headless=true com.dan.forbitmenu.FOrbitMenuSmokeTest}</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FOrbitMenuSmokeTest {

    private FOrbitMenuSmokeTest() { }

    private static int checks;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        DefaultFOrbitMenuModel model = new DefaultFOrbitMenuModel();
        model.add("Suchen", FIconType.SEARCH).setBadgeCount(7);
        FOrbitItem geo = model.add("Geo", FIconType.GEO);
        geo.child("Standort", FIconType.LOCATION);
        geo.child("Hafen", FIconType.HARBOR);
        model.add("Speichern", FIconType.SAVE);
        FOrbitItem off = model.add("Gesperrt", FIconType.CLOSE);
        off.setEnabled(false);
        model.add("Löschen", FIconType.DELETE)
            .setTint(new java.awt.Color(0xD1, 0x2B, 0x3E));

        FOrbitMenu m = new FOrbitMenu(model);
        m.setSize(520, 520);
        m.setVeilVisible(true);

        // 1) alle Styler-Presets × alle Layouts, jeweils durch eine Öffnungs-
        //    und Schließsequenz gerendert
        FOrbitMenuStyler[] stylers = {
                FOrbitMenuStyler.laboratory(),
                FOrbitMenuStyler.playful(),
                FOrbitMenuStyler.minimal(),
                FOrbitMenuStyler.neon(),
                FOrbitMenuStyler.fromTheme()
        };
        for (FOrbitMenuStyler s : stylers) {
            s.apply(m);
            for (FOrbitLayout l : FOrbitLayout.values()) {
                m.setOrbitLayout(l);
                cycle(m, 90);
            }
        }

        // 2) Drill-Down in ein Item mit Kindern und zurück
        FOrbitMenuStyler.playful().apply(m);
        m.setOrbitLayout(FOrbitLayout.RING);
        m.open();
        render(m, 40);
        m.getModel();                       // Vertrag erreichbar
        drillInto(m, geo);
        render(m, 60);
        m.goBack();
        render(m, 60);
        m.goToRoot();
        render(m, 40);
        m.close();
        render(m, 60);

        // 3) Grenzfälle
        m.setModel(new DefaultFOrbitMenuModel());   // leeres Model
        cycle(m, 30);
        m.setSize(40, 40);                          // winzig
        m.setModel(model);
        cycle(m, 30);
        m.setSize(520, 520);
        m.setTrailLength(0);
        m.setParticleCount(0);
        m.setOrbitSpeed(-0.02);                     // negative Rotation
        cycle(m, 40);

        // 4) BeanInfo
        FOrbitMenuBeanInfo bi = new FOrbitMenuBeanInfo();
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        require(i16 != null && i16.getWidth(null) == 16, "BeanInfo-Icon 16×16");
        require(i32 != null && i32.getWidth(null) == 32, "BeanInfo-Icon 32×32");

        PropertyDescriptor[] pds = bi.getPropertyDescriptors();
        require(pds != null && pds.length > 30, "PropertyDescriptors vorhanden");
        for (PropertyDescriptor pd : pds) {
            require(pd.getReadMethod() != null || pd.getWriteMethod() != null,
                    "Property " + pd.getName() + " ist erreichbar");
        }

        // 5) Overlay instanziierbar
        FOrbitMenuOverlay ov = new FOrbitMenuOverlay(model);
        require(ov.getMenu() != null, "Overlay liefert Menü");
        FOrbitMenuStyler.neon().apply(ov.getMenu());

        System.out.println("FOrbitMenu Smoke-Test bestanden — " + checks + " Prüfungen.");
    }

    /** Öffnen, rendern, schließen, rendern. */
    private static void cycle(FOrbitMenu m, int frames) {
        m.open();
        render(m, frames);
        m.close();
        render(m, frames);
    }

    /**
     * Simuliert {@code frames} Animationsschritte, indem die Komponente
     * wiederholt in ein Bild gemalt wird. Der Timer läuft headless nicht
     * zuverlässig, daher wird zusätzlich {@code tick()} reflektiv aufgerufen.
     */
    private static void render(FOrbitMenu m, int frames) {
        int w = Math.max(1, m.getWidth());
        int h = Math.max(1, m.getHeight());
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < frames; i++) {
            tick(m);
            Graphics2D g = img.createGraphics();
            try {
                m.paint(g);          // wirft, wenn ein Mal-Pfad kaputt ist
            } finally {
                g.dispose();
            }
        }
        checks++;
    }

    private static void tick(FOrbitMenu m) {
        try {
            java.lang.reflect.Method t = FOrbitMenu.class.getDeclaredMethod("tick");
            t.setAccessible(true);
            t.invoke(m);
        } catch (Exception ex) {
            throw new IllegalStateException("tick() nicht aufrufbar", ex);
        }
    }

    private static void drillInto(FOrbitMenu m, FOrbitItem item) {
        try {
            java.lang.reflect.Method sd =
                    FOrbitMenu.class.getDeclaredMethod("startDrill", FOrbitItem.class, boolean.class);
            sd.setAccessible(true);
            sd.invoke(m, item, false);
        } catch (Exception ex) {
            throw new IllegalStateException("startDrill() nicht aufrufbar", ex);
        }
    }

    private static void require(boolean cond, String what) {
        if (!cond) throw new AssertionError("Fehlgeschlagen: " + what);
        checks++;
    }
}
