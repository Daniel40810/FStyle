package com.dan.fparticlegauge;

import com.dan.fstyle.FGlowBuffer;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;

/**
 * Headless-Smoke-Test für die FParticleGauge-Familie: prüft den additiven
 * Puffer auf Rasterebene und zwingt alle Mal-Pfade, Bogenformen, Presets und
 * Zonenwechsel durch, ohne ein Fenster zu öffnen.
 *
 * <p>Aufruf: {@code java -Djava.awt.headless=true com.dan.fparticlegauge.FParticleGaugeSmokeTest}</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FParticleGaugeSmokeTest {

    private FParticleGaugeSmokeTest() { }

    private static int checks;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        testGlowBuffer();
        testFormatter();
        testModel();
        testGauge();
        testBeanInfo();

        System.out.println("FParticleGauge Smoke-Test bestanden — " + checks + " Prüfungen.");
    }

    // =========================================================== FGlowBuffer

    private static void testGlowBuffer() {
        FGlowBuffer b = new FGlowBuffer(64, 48);
        require(b.getWidth() == 64 && b.getHeight() == 48, "Puffergröße");
        require(b.getImage().getType() == BufferedImage.TYPE_INT_ARGB_PRE,
                "Puffer ist premultipliziert");

        // Resize auf dieselbe Größe darf nicht neu allokieren
        BufferedImage before = b.getImage();
        b.resize(64, 48);
        require(b.getImage() == before, "resize() auf gleiche Größe allokiert nicht neu");

        b.clear();
        require(raw(b, 32, 24) == 0, "clear() setzt auf transparent");

        b.addDisc(32, 24, 8, 255, 128, 0, 0.9);
        require((raw(b, 32, 24) >>> 24) > 0, "addDisc setzt Alpha");

        // Vollständig außerhalb — darf nicht werfen und nichts ändern
        b.clear();
        b.addDisc(-500, -500, 10, 255, 255, 255, 1.0);
        b.addDisc(5000, 5000, 10, 255, 255, 255, 1.0);
        b.addDisc(32, 24, 0.05, 255, 255, 255, 1.0);   // zu klein
        b.addDisc(32, 24, 10, 255, 255, 255, 0.0);     // keine Intensität
        require(raw(b, 32, 24) == 0, "Entartete Splats bleiben wirkungslos");

        // Teilweise außerhalb + Riesenradius: Ränder müssen sauber geklemmt sein
        b.clear();
        b.addDisc(0, 0, 400, 200, 220, 255, 1.0);
        b.addDisc(63, 47, 30, 200, 220, 255, 1.0);

        // Premultipliziert: kein Farbkanal darf über dem Alpha liegen.
        // WICHTIG: über das Raster prüfen — getRGB() rechnet die Premultiplikation
        // heraus und würde die Invariante verschleiern.
        for (int y = 0; y < b.getHeight(); y++) {
            for (int x = 0; x < b.getWidth(); x++) {
                int p = raw(b, x, y);
                int a = (p >>> 24), r = (p >> 16) & 255, g = (p >> 8) & 255, bl = p & 255;
                if (r > a || g > a || bl > a) {
                    throw new AssertionError("Premultipliziert verletzt bei " + x + "," + y);
                }
            }
        }
        checks++;

        // Sättigung: sehr viele Splats übereinander dürfen nicht überlaufen
        b.clear();
        for (int i = 0; i < 400; i++) b.addDisc(32, 24, 6, 255, 255, 255, 1.0);
        require((raw(b, 32, 24) >>> 24) == 255, "Alpha sättigt bei 255 statt überzulaufen");
    }

    /** Roher Rasterwert — ohne die Umrechnung, die {@code getRGB()} vornimmt. */
    private static int raw(FGlowBuffer b, int x, int y) {
        int[] px = ((java.awt.image.DataBufferInt)
                b.getImage().getRaster().getDataBuffer()).getData();
        return px[y * b.getWidth() + x];
    }

    // ============================================================= Formatter

    private static void testFormatter() {
        FDecimalGaugeFormatter f = FDecimalGaugeFormatter.integer();
        require(f.format(null, 1500, false).endsWith("k"), "Kompaktform ab 1000");
        require(f.format(null, 2500000, false).endsWith("M"), "Kompaktform ab 1 Mio");
        require(f.format(null, 42, false).equals("42"), "Kleine Zahlen unverändert");

        FDecimalGaugeFormatter p = FDecimalGaugeFormatter.percent();
        require(p.format(null, 80, false).contains("%"), "Suffix an der Zentralanzeige");
        require(!p.format(null, 80, true).contains("%"), "Kein Suffix an Skalenmarken");

        FDecimalGaugeFormatter d = FDecimalGaugeFormatter.oneDecimal();
        require(d.format(null, 3.14, false).length() >= 3, "Nachkommastelle vorhanden");
    }

    // ================================================================= Model

    private static void testModel() {
        DefaultFParticleGaugeModel m = new DefaultFParticleGaugeModel(0, 100, 50);
        m.addZone(FGaugeZone.normal(0, 70));
        m.addZone(FGaugeZone.warning(70, 90));
        m.addZone(FGaugeZone.alarm(90, 100));

        require(m.getZoneFor(50).getLabel().equals("Normal"), "Zone bei 50");
        require(m.getZoneFor(95).isAlarm(), "Alarmzone bei 95");
        require(m.getZoneFor(100) != null, "Wert exakt auf dem Maximum findet eine Zone");

        m.setValue(500);
        require(m.getValue() == 100, "Wert wird auf das Maximum geklemmt");
        m.setValue(-500);
        require(m.getValue() == 0, "Wert wird auf das Minimum geklemmt");

        m.setFlowRate(9);
        require(m.getFlowRate() == 1.0, "Durchsatz wird auf 1 geklemmt");

        // entarteter Bereich darf nicht durch Null teilen
        DefaultFParticleGaugeModel flat = new DefaultFParticleGaugeModel(7, 7, 7);
        FParticleGauge g = new FParticleGauge(flat);
        g.setSize(200, 200);
        render(g, 10);
    }

    // ================================================================= Gauge

    private static void testGauge() {
        DefaultFParticleGaugeModel model = new DefaultFParticleGaugeModel(0, 250, 40);
        model.setUnit("bar");
        model.addZone(FGaugeZone.normal(0, 170));
        model.addZone(FGaugeZone.warning(170, 215));
        model.addZone(FGaugeZone.alarm(215, 250));

        FParticleGauge g = new FParticleGauge(model);
        g.setSize(320, 320);

        final int[] zoneChanges = { 0 };
        g.addParticleGaugeListener(new FParticleGaugeListener.Adapter() {
            @Override public void zoneChanged(FParticleGauge s, FGaugeZone f, FGaugeZone t) {
                zoneChanges[0]++;
            }
        });

        FParticleGaugeStyler[] stylers = {
                FParticleGaugeStyler.laboratory(),
                FParticleGaugeStyler.reactor(),
                FParticleGaugeStyler.cryo(),
                FParticleGaugeStyler.neon(),
                FParticleGaugeStyler.minimal(),
                FParticleGaugeStyler.fromTheme()
        };

        for (FParticleGaugeStyler s : stylers) {
            s.apply(g);
            for (FGaugeShape shape : FGaugeShape.values()) {
                g.setShape(shape);
                // Durch alle Zonen fahren — löst Zonenwechsel und Schockwelle aus
                g.setValue(20);   render(g, 25);
                g.setValue(190);  render(g, 25);
                g.setValue(240);  render(g, 30);
                g.setValue(5);    render(g, 30);
            }
        }
        require(zoneChanges[0] > 0, "Zonenwechsel wurden gemeldet");

        // Durchsatz-Extreme
        g.setFlowRate(0.0);  render(g, 20);
        g.setFlowRate(1.0);  render(g, 20);

        // Grenzfälle
        g.setParticleCount(0);
        render(g, 10);
        require(g.getParticleCount() == 0, "Partikelzahl 0 erlaubt");
        g.setParticleCount(1500);

        g.setGlowEnabled(false);   render(g, 10);
        g.setGlowEnabled(true);
        g.setTrackVisible(false);  render(g, 10);
        g.setTicksVisible(false);  render(g, 10);
        g.setReadoutVisible(false); render(g, 10);
        g.setZoneRingVisible(false); render(g, 10);
        g.setMeniscusVisible(false); render(g, 10);
        g.setTrackVisible(true);
        g.setTicksVisible(true);
        g.setReadoutVisible(true);
        g.setZoneRingVisible(true);
        g.setMeniscusVisible(true);

        g.setAnimated(false);      render(g, 10);
        g.setAnimated(true);

        // Winzig und riesig
        g.setSize(40, 30);   render(g, 10);
        g.setSize(1200, 900); render(g, 8);
        g.setSize(0, 0);      render(g, 3);
        g.setSize(320, 320);

        // Modell ohne Zonen
        g.setModel(new DefaultFParticleGaugeModel(0, 10, 5));
        render(g, 20);
        require(g.getCurrentZone() == null, "Ohne Zonen ist keine Zone aktiv");

        // Anzeigewert folgt dem Ziel
        g.setModel(model);
        g.setValue(125);
        render(g, 200);
        require(Math.abs(g.getDisplayValue() - 125) < 1.0,
                "Anzeigewert erreicht das Ziel (" + g.getDisplayValue() + ")");
    }

    // ============================================================== BeanInfo

    private static void testBeanInfo() {
        FParticleGaugeBeanInfo bi = new FParticleGaugeBeanInfo();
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
    }

    // ================================================================ Helfer

    private static void render(FParticleGauge g, int frames) {
        int w = Math.max(1, g.getWidth()), h = Math.max(1, g.getHeight());
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < frames; i++) {
            tick(g);
            Graphics2D gr = img.createGraphics();
            try {
                g.paint(gr);          // wirft, wenn ein Mal-Pfad kaputt ist
            } finally {
                gr.dispose();
            }
        }
        checks++;
    }

    private static void tick(FParticleGauge g) {
        try {
            Method m = FParticleGauge.class.getDeclaredMethod("tick");
            m.setAccessible(true);
            m.invoke(g);
        } catch (Exception ex) {
            throw new IllegalStateException("tick() nicht aufrufbar", ex);
        }
    }

    private static void require(boolean cond, String what) {
        if (!cond) throw new AssertionError("Fehlgeschlagen: " + what);
        checks++;
    }
}
