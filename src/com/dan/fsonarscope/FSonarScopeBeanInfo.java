package com.dan.fsonarscope;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Palette-Anbindung fuer {@link FSonarScope}. Icons werden programmatisch gemalt
 * (dunkler Schirm, tuerkiser Sweep-Keil, Blip) — keine externen Bilddateien.
 */
public class FSonarScopeBeanInfo extends SimpleBeanInfo {

    private static final Color DARK = new Color(0x06, 0x0B, 0x11);
    private static final Color TEAL = new Color(0x00, 0xB5, 0xAD);
    private static final Color TEAL_LIGHT = new Color(0xAE, 0xF7, 0xEB);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FSonarScope.class);
        bd.setDisplayName("FSonarScope");
        bd.setShortDescription("Echolot-Scope mit rotierendem Sweep und 3D-Meeresboden");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            list.add(describe("palette", "Farbschema des Schirms"));
            list.add(describe("sweepPeriodMs", "Dauer einer vollen Umdrehung in ms"));
            list.add(describe("afterglowSeconds", "Nachleuchtdauer der erfassten Sektoren"));
            list.add(describe("beamWidthDeg", "Oeffnungswinkel des Sonarkegels"));
            list.add(describe("reliefStrength", "Ueberhoehung des Meeresbodens"));
            list.add(describe("meshResolution", "Rasterfeinheit des Bathymetrie-Mesh"));
            list.add(describe("showDepthContours", "Tiefenlinien-Overlay anzeigen"));
            list.add(describe("contourIntervalMeters", "Abstand der Tiefenlinien in Metern"));
            list.add(describe("showRangeRings", "Entfernungsringe anzeigen"));
            list.add(describe("ringCount", "Anzahl der Entfernungsringe"));
            list.add(describe("showBearingScale", "Peilskala anzeigen"));
            list.add(describe("showDetailCard", "Detailkarte bei Kontaktauswahl"));
            list.add(describe("showReadout", "Statuszeilen oben links"));
            list.add(describe("glowStrength", "Staerke des Blip-Glows"));
            list.add(describe("title", "Titeltext im Readout"));
            list.add(describe("animated", "Sweep-Animation aktiv"));
        } catch (IntrospectionException e) {
            return null;
        }
        return list.toArray(new PropertyDescriptor[list.size()]);
    }

    private PropertyDescriptor describe(String name, String description) throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FSonarScope.class);
        pd.setShortDescription(description);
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

    private Image paintIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            double inset = size * 0.06;
            double d = size - inset * 2;
            double cx = size / 2.0;
            double cy = size / 2.0;

            // Schirm
            g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) (d / 2),
                    new float[]{0f, 1f},
                    new Color[]{new Color(0x10, 0x20, 0x28), DARK},
                    MultipleGradientPaint.CycleMethod.NO_CYCLE));
            g.fill(new Ellipse2D.Double(inset, inset, d, d));

            // Sweep-Keil (Peilung ca. 55 Grad)
            g.setColor(new Color(TEAL.getRed(), TEAL.getGreen(), TEAL.getBlue(), 110));
            g.fill(new Arc2D.Double(inset, inset, d, d, 35, 60, Arc2D.PIE));
            g.setColor(new Color(TEAL_LIGHT.getRed(), TEAL_LIGHT.getGreen(), TEAL_LIGHT.getBlue(), 220));
            g.setStroke(new BasicStroke(Math.max(1f, size / 16f)));
            g.draw(new java.awt.geom.Line2D.Double(cx, cy,
                    cx + Math.cos(Math.toRadians(35)) * d / 2,
                    cy - Math.sin(Math.toRadians(35)) * d / 2));

            // Ringe
            g.setStroke(new BasicStroke(Math.max(0.8f, size / 24f)));
            g.setColor(new Color(TEAL.getRed(), TEAL.getGreen(), TEAL.getBlue(), 120));
            g.draw(new Ellipse2D.Double(cx - d / 4, cy - d / 4, d / 2, d / 2));

            // Blip
            double br = Math.max(1.2, size / 9.0);
            g.setColor(new Color(0xFF, 0xC1, 0x66));
            g.fill(new Ellipse2D.Double(cx + d * 0.20 - br, cy - d * 0.22 - br, br * 2, br * 2));

            // Glasrand
            g.setStroke(new BasicStroke(Math.max(1f, size / 16f)));
            g.setColor(new Color(TEAL.getRed(), TEAL.getGreen(), TEAL.getBlue(), 200));
            g.draw(new Ellipse2D.Double(inset, inset, d, d));
            g.setColor(new Color(WINE.getRed(), WINE.getGreen(), WINE.getBlue(), 150));
            g.draw(new Arc2D.Double(inset, inset, d, d, 200, 100, Arc2D.OPEN));
        } finally {
            g.dispose();
        }
        return img;
    }
}
