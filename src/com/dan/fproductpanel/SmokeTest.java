package com.dan.fproductpanel;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.beans.PropertyDescriptor;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Headless-Smoke-Test: instanziiert das Panel, durchläuft alle Paint-Pfade,
 * prüft BeanInfo-Icons und Property-Deskriptoren, treibt die Animation an und
 * rendert ein PNG zur visuellen Kontrolle. Kein Teil des Library-JARs.
 */
public final class SmokeTest {

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        // --- Modell + Panel ---
        FProductModelImpl model = new FProductModelImpl("PRO", 99.99)
                .setCurrencySymbol("€")
                .setPriceSuffix("/ Monat")
                .setButtonLabel("Jetzt upgraden")
                .addFeature(true, "Unbegrenzte Projekte")
                .addFeature(true, "Priorisierter Support")
                .addFeature(true, "Erweiterte Analysen sehr langer Text der abgeschnitten werden muss")
                .addFeature(false, "On-Premise Hosting");

        FProductPanel panel = new FProductPanel();
        panel.setModel(model);

        Dimension pref = panel.getPreferredSize();
        System.out.println("PreferredSize = " + pref.width + "x" + pref.height);
        panel.setSize(pref);
        // Layout erzwingen (Button-Bounds)
        panel.doLayout();
        System.out.println("Button bounds = " + panel.getBuyButton().getBounds());

        // --- Animation antreiben: Hover + Reveal über mehrere Ticks ---
        java.lang.reflect.Method tick = FProductPanel.class.getDeclaredMethod("tick");
        tick.setAccessible(true);
        java.lang.reflect.Field hoverTarget = FProductPanel.class.getDeclaredField("hoverTarget");
        hoverTarget.setAccessible(true);
        hoverTarget.setDouble(panel, 1.0);
        for (int i = 0; i < 120; i++) {
            tick.invoke(panel);
        }
        java.lang.reflect.Field reveal = FProductPanel.class.getDeclaredField("reveal");
        reveal.setAccessible(true);
        java.lang.reflect.Field hover = FProductPanel.class.getDeclaredField("hover");
        hover.setAccessible(true);
        System.out.println("after ticks: reveal=" + reveal.getDouble(panel)
                + " hover=" + hover.getDouble(panel));

        // --- Vollständiges PNG rendern (zwei Karten nebeneinander) ---
        FProductPanel lite = new FProductPanel();
        lite.setAccentColorTop(new Color(0x99, 0x33, 0xFF));
        lite.setAccentColorBottom(new Color(0x22, 0x00, 0x55));
        lite.setCheckColor(new Color(0x99, 0x33, 0xFF));
        lite.setModel(new FProductModelImpl("LITE", 29.99)
                .setCurrencySymbol("€").setPriceSuffix("/ Monat")
                .setButtonLabel("Auswählen")
                .addFeature(true, "5 Projekte")
                .addFeature(true, "E-Mail-Support")
                .addFeature(false, "Erweiterte Analysen")
                .addFeature(false, "On-Premise Hosting"));
        // Reveal abschließen, damit das Standbild voll sichtbar ist
        for (int i = 0; i < 200; i++) {
            tick.invoke(panel);
            tick.invoke(lite);
        }
        layoutOffscreen(panel, pref);
        layoutOffscreen(lite, lite.getPreferredSize());

        int gap = 28;
        int W = pref.width + lite.getPreferredSize().width + gap * 3;
        int H = Math.max(pref.height, lite.getPreferredSize().height) + gap * 2;
        BufferedImage canvas = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        g.setColor(new Color(0x10, 0x11, 0x18));
        g.fillRect(0, 0, W, H);
        // Panel 1
        g.translate(gap, gap);
        panel.paint(g);
        g.translate(-gap, -gap);
        // Panel 2
        g.translate(gap * 2 + pref.width, gap);
        lite.paint(g);
        g.dispose();

        File out = new File("/home/claude/work/test/fproductpanel_preview.png");
        ImageIO.write(canvas, "png", out);
        System.out.println("Wrote " + out.getAbsolutePath());

        // --- BeanInfo prüfen ---
        FProductPanelBeanInfo bi = new FProductPanelBeanInfo();
        Image i16 = bi.getIcon(java.beans.BeanInfo.ICON_COLOR_16x16);
        Image i32 = bi.getIcon(java.beans.BeanInfo.ICON_COLOR_32x32);
        System.out.println("Icon16 = " + i16.getWidth(null) + "x" + i16.getHeight(null));
        System.out.println("Icon32 = " + i32.getWidth(null) + "x" + i32.getHeight(null));
        ImageIO.write((BufferedImage) i16, "png", new File("/home/claude/work/test/icon16.png"));
        ImageIO.write((BufferedImage) i32, "png", new File("/home/claude/work/test/icon32.png"));

        PropertyDescriptor[] pds = bi.getPropertyDescriptors();
        System.out.println("PropertyDescriptors = " + pds.length);
        for (PropertyDescriptor pd : pds) {
            if (pd.getReadMethod() == null || pd.getWriteMethod() == null) {
                throw new IllegalStateException("Property ohne Getter/Setter: " + pd.getName());
            }
        }

        // --- setAnimated(false) Pfad ---
        panel.setAnimated(false);
        BufferedImage b2 = new BufferedImage(pref.width, pref.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = b2.createGraphics();
        panel.paint(g2);
        g2.dispose();

        System.out.println("SMOKE OK");
    }

    private static void layoutOffscreen(FProductPanel p, Dimension d) {
        p.setSize(d);
        p.doLayout();
    }

    private SmokeTest() {
    }
}
