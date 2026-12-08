package com.dan.fliquidtabs;

import com.dan.ficons.FIconType;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;

/**
 * Headless-Smoke-Test für die FLiquidTabs-Familie: zwingt alle Mal-Pfade,
 * Transitionsphasen, Überlaufmodi und die BeanInfo-Icons durch, ohne ein
 * Fenster zu öffnen. Wirft eine Exception, wenn etwas kaputt ist.
 *
 * <p>Aufruf: {@code java -Djava.awt.headless=true com.dan.fliquidtabs.FLiquidTabsSmokeTest}</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FLiquidTabsSmokeTest {

    private FLiquidTabsSmokeTest() { }

    private static int checks;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        testMetaball();
        testBar();
        testContainer();
        testBeanInfo();

        System.out.println("FLiquidTabs Smoke-Test bestanden — " + checks + " Prüfungen.");
    }

    // ============================================================ FMetaball

    private static void testMetaball() {
        // normal verbunden
        require(FMetaball.bridge(0, 0, 10, 25, 0, 10) != null,
                "Brücke bei mittlerem Abstand");
        // zu weit → abgerissen
        require(FMetaball.bridge(0, 0, 10, 500, 0, 10) == null,
                "Brücke reißt bei großem Abstand");
        // deckungsgleich
        require(FMetaball.bridge(0, 0, 10, 0, 0, 10) == null,
                "Keine Brücke bei deckungsgleichen Kreisen");
        // einer steckt im anderen
        require(FMetaball.bridge(0, 0, 30, 2, 0, 5) == null,
                "Keine Brücke, wenn ein Kreis im anderen steckt");
        // entartete Radien
        require(FMetaball.bridge(0, 0, 0, 20, 0, 10) == null, "Radius 0 liefert null");
        require(FMetaball.bridge(0, 0, 10, 20, 0, -3) == null, "Negativer Radius liefert null");

        // stark unterschiedliche Radien und Winkel dürfen nicht werfen
        for (int i = 0; i < 360; i += 7) {
            double a = Math.toRadians(i);
            for (double d = 1; d < 90; d += 3.5) {
                double x = Math.cos(a) * d, y = Math.sin(a) * d;
                Path2D.Double p = FMetaball.bridge(0, 0, 12, x, y, 4);
                if (p != null) p.getBounds2D();
            }
        }
        checks++;

        require(FMetaball.blob(0, 0, 10, 30, 0, 8).getBounds().width > 0,
                "blob() liefert eine Fläche");
        require(!FMetaball.isConnected(0, 0, 5, 400, 0, 5, 2.5),
                "isConnected erkennt den Abriss");
    }

    // =========================================================== FLiquidTabBar

    private static void testBar() {
        DefaultFLiquidTabsModel model = buildModel(false);
        FLiquidTabBar bar = new FLiquidTabBar(model);
        bar.setSize(520, 48);

        FLiquidTabsStyler[] stylers = {
                FLiquidTabsStyler.laboratory(),
                FLiquidTabsStyler.playful(),
                FLiquidTabsStyler.mercury(),
                FLiquidTabsStyler.minimal(),
                FLiquidTabsStyler.neon(),
                FLiquidTabsStyler.fromTheme()
        };

        for (FLiquidTabsStyler s : stylers) {
            s.apply(bar);
            for (FTabOverflow o : FTabOverflow.values()) {
                bar.setOverflow(o);
                for (FTabPlacement p : FTabPlacement.values()) {
                    bar.setPlacement(p);
                    // volle Runde durch alle Tabs, jeweils die Transition
                    // Frame für Frame durchgerechnet
                    for (int i = 0; i < model.getTabCount(); i++) {
                        bar.setSelectedIndex(i);
                        renderBar(bar, 45);
                    }
                    bar.setSelectedIndex(0);
                    renderBar(bar, 45);
                }
            }
        }

        // Grenzfälle
        bar.setModel(new DefaultFLiquidTabsModel());     // leer
        renderBar(bar, 20);
        bar.setModel(model);
        bar.setSize(90, 48);                             // schmal → Überlauf
        bar.setOverflow(FTabOverflow.CHEVRON);
        renderBar(bar, 30);
        require(bar.isOverflowActive(), "Überlauf wird bei schmaler Leiste erkannt");
        bar.setSize(2000, 48);                           // sehr breit
        renderBar(bar, 20);
        require(!bar.isOverflowActive(), "Kein Überlauf bei breiter Leiste");

        bar.setAnimated(false);
        bar.setSelectedIndex(2);
        renderBar(bar, 5);
        bar.setAnimated(true);

        bar.setShowIcons(false);
        bar.setShowLabels(false);
        renderBar(bar, 15);
        bar.setShowIcons(true);
        bar.setShowLabels(true);

        require(bar.tabAt(-500, 10) == -1, "Trefferprüfung außerhalb liefert -1");
    }

    // ============================================================ FLiquidTabs

    private static void testContainer() {
        DefaultFLiquidTabsModel model = buildModel(true);
        FLiquidTabs tabs = new FLiquidTabs(model);
        tabs.setSize(640, 420);
        tabs.doLayout();

        FLiquidTabsStyler.playful().apply(tabs);

        for (FTabPlacement p : FTabPlacement.values()) {
            tabs.setPlacement(p);
            tabs.doLayout();
            for (int i = 0; i < model.getTabCount(); i++) {
                tabs.setSelectedIndex(i);
                renderTabs(tabs, 40);
            }
        }

        // Chevron-Popup öffnen, scrollen, Zeile wählen, schließen
        tabs.setSize(220, 420);
        tabs.doLayout();
        renderTabs(tabs, 10);
        tabs.openPopup();
        renderTabs(tabs, 30);
        require(tabs.isPopupOpen(), "Popup ist offen");
        tabs.setSelectedIndex(model.getTabCount() - 1);
        tabs.closePopup();
        renderTabs(tabs, 40);
        require(!tabs.isPopupOpen(), "Popup ist geschlossen");

        // leeres Model
        tabs.setModel(new DefaultFLiquidTabsModel());
        tabs.doLayout();
        renderTabs(tabs, 15);

        // Nulldimension darf nicht werfen
        tabs.setSize(0, 0);
        tabs.doLayout();
        renderTabs(tabs, 3);
    }

    // ============================================================== BeanInfo

    private static void testBeanInfo() {
        checkBeanInfo(new FLiquidTabBarBeanInfo(), "FLiquidTabBarBeanInfo");
        checkBeanInfo(new FLiquidTabsBeanInfo(), "FLiquidTabsBeanInfo");
    }

    private static void checkBeanInfo(java.beans.SimpleBeanInfo bi, String name) {
        Image i16 = bi.getIcon(BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(BeanInfo.ICON_COLOR_32x32);
        require(i16 != null && i16.getWidth(null) == 16, name + " Icon 16×16");
        require(i32 != null && i32.getWidth(null) == 32, name + " Icon 32×32");

        PropertyDescriptor[] pds = bi.getPropertyDescriptors();
        require(pds != null && pds.length > 5, name + " liefert PropertyDescriptors");
        for (PropertyDescriptor pd : pds) {
            require(pd.getReadMethod() != null || pd.getWriteMethod() != null,
                    name + ": Property " + pd.getName() + " ist erreichbar");
        }
    }

    // ================================================================ Helfer

    private static DefaultFLiquidTabsModel buildModel(boolean withContent) {
        DefaultFLiquidTabsModel m = new DefaultFLiquidTabsModel();
        m.add("Übersicht", FIconType.GEO, withContent ? page("Übersicht") : null);
        m.add("Daten", FIconType.DATABASE, withContent ? page("Daten") : null)
         .setBadgeCount(128);
        m.add("Suche", FIconType.SEARCH, withContent ? page("Suche") : null);
        FLiquidTab k = m.add("Karte", FIconType.LOCATION, withContent ? page("Karte") : null);
        k.setTint(new Color(0x2E, 0x9E, 0xD9));
        k.setClosable(true);
        FLiquidTab off = m.add("Gesperrt", FIconType.CLOSE,
                withContent ? page("Gesperrt") : null);
        off.setEnabled(false);
        m.add("Einstellungen", FIconType.SETTINGS,
              withContent ? page("Einstellungen") : null);
        m.add("Export", FIconType.DOWNLOAD, withContent ? page("Export") : null);
        return m;
    }

    private static JPanel page(String title) {
        JPanel p = new JPanel();
        p.add(new JLabel(title));
        return p;
    }

    private static void renderBar(FLiquidTabBar bar, int frames) {
        render(bar, frames, "tick");
    }

    private static void renderTabs(FLiquidTabs tabs, int frames) {
        // beide Timer von Hand takten: Container und eingebettete Leiste
        int w = Math.max(1, tabs.getWidth()), h = Math.max(1, tabs.getHeight());
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < frames; i++) {
            invoke(tabs, FLiquidTabs.class, "tick");
            invoke(tabs.getBar(), FLiquidTabBar.class, "tick");
            Graphics2D g = img.createGraphics();
            try {
                tabs.paint(g);
            } finally {
                g.dispose();
            }
        }
        checks++;
    }

    private static void render(javax.swing.JComponent c, int frames, String tickMethod) {
        int w = Math.max(1, c.getWidth()), h = Math.max(1, c.getHeight());
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < frames; i++) {
            invoke(c, c.getClass(), tickMethod);
            Graphics2D g = img.createGraphics();
            try {
                c.paint(g);
            } finally {
                g.dispose();
            }
        }
        checks++;
    }

    private static void invoke(Object target, Class<?> owner, String name) {
        try {
            Method m = owner.getDeclaredMethod(name);
            m.setAccessible(true);
            m.invoke(target);
        } catch (Exception ex) {
            throw new IllegalStateException(name + "() nicht aufrufbar auf "
                    + owner.getSimpleName(), ex);
        }
    }

    private static void require(boolean cond, String what) {
        if (!cond) throw new AssertionError("Fehlgeschlagen: " + what);
        checks++;
    }
}
