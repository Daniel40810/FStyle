package com.dan.fplanetary;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.geom.Ellipse2D;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Palette-Metadaten für {@link FPlanetaryData}. Das Icon wird programmatisch gemalt
 * (Sonne mit Türkis→Wein-Gradient, elliptische Bahn, zwei Planeten mit Glanzpunkt) —
 * keine externen Bild-Assets.
 */
public class FPlanetaryDataBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FPlanetaryData.class);
        bd.setDisplayName("F Planetary Data");
        bd.setShortDescription("Planetensystem-Dashboard: KPIs als Phong-geschattete Kugeln auf Keplerbahnen.");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            list.add(describe("animated", "Animiert", "Kepler-Simulation über den 16ms-Timer laufen lassen."));
            list.add(describe("timeScale", "Zeitraffer", "Simulationszeit-Einheiten pro Sekunde Echtzeit."));
            list.add(describe("shadowsEnabled", "Schatten", "Echte Planetenschatten von der zentralen Sonne."));
            list.add(describe("shadowSoftness", "Schatten-Weichheit", "Relative Halbschattenbreite (0 = harte Kante)."));
            list.add(describe("texturesEnabled", "Texturen", "Prozedurale Planetenoberflächen (Rauheit sinkt mit dem KPI-Wert)."));
            list.add(describe("renderScale", "Render-Auflösung", "Software-Rendering relativ zur Komponentengröße (0.25–1.0)."));
            list.add(describe("showOrbits", "Bahnen zeigen", "Keplerbahnen als Overlay-Linien."));
            list.add(describe("showLabels", "Beschriftung", "KPI-Namen an den Planeten."));
            list.add(describe("showLegend", "Legende", "Material-Legende unten links."));
            list.add(describe("showStarfield", "Sternenfeld", "Hintergrundsterne."));
            list.add(describe("showTooltip", "Tooltip", "Glas-Overlay mit KPI-Details bei Hover/Selektion."));
            list.add(describe("cameraDistance", "Kameraabstand", "0 oder kleiner = automatisch aus der äußersten Bahn."));
            list.add(describe("cameraYaw", "Kamera-Gierung", "Horizontale Kameradrehung in Radiant."));
            list.add(describe("cameraPitch", "Kamera-Neigung", "Vertikale Kameradrehung in Radiant."));
            list.add(describe("cameraInteractive", "Kamera interaktiv", "Ziehen orbitiert, Mausrad zoomt."));
            list.add(describe("fieldOfView", "Blickwinkel", "Vertikaler Öffnungswinkel in Grad."));
            list.add(describe("sunIntensity", "Sonnenstärke", "Intensität des zentralen Punktlichts."));
            list.add(describe("fillLightIntensity", "Fülllicht", "Kamera-Fülllicht ohne Schattenwurf (0 = aus)."));
            list.add(describe("fillLightColor", "Fülllicht-Farbe", "Farbe des Kamera-Fülllichts."));
            list.add(describe("sunBloom", "Sonnen-Glow", "Additiver Glow um das Zentralgestirn (0 = aus)."));
            list.add(describe("ambientColor", "Ambient-Farbe", "Globales Umgebungslicht."));
            list.add(describe("ambientIntensity", "Ambient-Stärke", "Stärke des Umgebungslichts."));
            list.add(describe("backgroundTop", "Hintergrund oben", "Obere Farbe des Hintergrund-Gradienten."));
            list.add(describe("backgroundBottom", "Hintergrund unten", "Untere Farbe des Hintergrund-Gradienten."));
            list.add(describe("orbitColor", "Bahnfarbe", "Fallback-Farbe für Bahnlinien."));
            list.add(describe("orbitAlpha", "Bahn-Deckkraft", "Deckkraft der Bahnlinien (0–1)."));
            list.add(describe("labelColor", "Textfarbe", "Farbe für Labels und Overlay-Text."));
            list.add(describe("glassRim", "Glasrand", "Randfarbe der Glas-Overlays."));
            list.add(describe("cornerArc", "Eckenradius", "Abrundung der Komponentenkanten."));
            list.add(describe("animationSpeed", "Easing-Tempo", "Hover-/Selektions-Easing pro Frame (0.02–1.0)."));
            list.add(describe("selectedIndex", "Selektion", "Index des selektierten Planeten, -1 = keiner."));
        } catch (IntrospectionException e) {
            return null; // Introspection übernimmt
        }
        return list.toArray(new PropertyDescriptor[list.size()]);
    }

    private static PropertyDescriptor describe(String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FPlanetaryData.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        return pd;
    }

    @Override
    public Image getIcon(int iconKind) {
        switch (iconKind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paintIcon(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paintIcon(32);
            default:
                return null;
        }
    }

    private static Image paintIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float s = size;
            float cx = s * 0.5f;
            float cy = s * 0.5f;

            // Dunkler Glaskörper als Hintergrund
            g.setPaint(new GradientPaint(0, 0, new Color(0x16, 0x20, 0x2A),
                                         0, s, new Color(0x07, 0x0C, 0x12)));
            g.fillRoundRect(0, 0, size, size, Math.round(s * 0.22f), Math.round(s * 0.22f));

            // Elliptische Bahn
            g.setStroke(new BasicStroke(Math.max(0.8f, s * 0.045f)));
            g.setColor(new Color(TURQUOISE.getRed(), TURQUOISE.getGreen(), TURQUOISE.getBlue(), 150));
            g.draw(new Ellipse2D.Float(s * 0.09f, s * 0.30f, s * 0.82f, s * 0.40f));

            // Sonne: Türkis -> Weinrot Radialgradient
            float sr = s * 0.19f;
            g.setPaint(new RadialGradientPaint(cx - sr * 0.3f, cy - sr * 0.3f, sr * 1.6f,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(0xE6, 0xFF, 0xFD), TURQUOISE, WINE}));
            g.fill(new Ellipse2D.Float(cx - sr, cy - sr, sr * 2f, sr * 2f));

            // Glanzpunkt der Sonne
            g.setColor(new Color(255, 255, 255, 190));
            g.fill(new Ellipse2D.Float(cx - sr * 0.55f, cy - sr * 0.62f, sr * 0.5f, sr * 0.5f));

            // Glänzender Planet rechts
            float pr = s * 0.11f;
            float px = s * 0.86f;
            float py = s * 0.50f;
            g.setPaint(new RadialGradientPaint(px - pr * 0.4f, py - pr * 0.4f, pr * 1.8f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(0xBF, 0xF6, 0xF2), new Color(0x0F, 0x5B, 0x59)}));
            g.fill(new Ellipse2D.Float(px - pr, py - pr, pr * 2f, pr * 2f));
            g.setColor(new Color(255, 255, 255, 220));
            g.fill(new Ellipse2D.Float(px - pr * 0.55f, py - pr * 0.6f, pr * 0.42f, pr * 0.42f));

            // Matter Planet links
            float mr = s * 0.085f;
            float mx = s * 0.15f;
            float my = s * 0.50f;
            g.setPaint(new RadialGradientPaint(mx - mr * 0.3f, my - mr * 0.3f, mr * 2.0f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(0xB0, 0x4A, 0x5C), new Color(0x36, 0x06, 0x10)}));
            g.fill(new Ellipse2D.Float(mx - mr, my - mr, mr * 2f, mr * 2f));

            // Glasrand
            g.setStroke(new BasicStroke(1f));
            g.setColor(new Color(0x5A, 0xD6, 0xCE, 120));
            g.drawRoundRect(0, 0, size - 1, size - 1,
                    Math.round(s * 0.22f), Math.round(s * 0.22f));
        } finally {
            g.dispose();
        }
        return img;
    }
}
