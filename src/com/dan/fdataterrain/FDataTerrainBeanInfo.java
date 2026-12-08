package com.dan.fdataterrain;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * NetBeans-Palette-Integration für {@link FDataTerrain}.
 *
 * <p>Das Icon wird programmatisch gemalt (keine Bild-Assets): eine gestaffelte
 * Höhenkarten-Silhouette im Türkis→Weinrot-Verlauf über dunklem Glaskörper.</p>
 *
 * <p>Explizite {@link PropertyDescriptor}s gibt es nur für Properties mit erklärungs-
 * bedürftigem Namen oder für solche, die im Property-Sheet auffindbar sein sollen; alles
 * Übrige überlässt diese Klasse bewusst der Introspection.</p>
 */
public class FDataTerrainBeanInfo extends SimpleBeanInfo {

    private static final Color GLASS_DARK = new Color(0x10, 0x15, 0x1D);
    private static final Color TEAL = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FDataTerrain.class);
        bd.setDisplayName("F Data Terrain");
        bd.setShortDescription("Matrixdaten als Phong-beleuchtete 3D-Höhenkarte mit Orbit, "
                + "Schatten und Hover-Werten.");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            list.add(describe("palette", "Palette",
                    "Eingebaute Farbrampe. Für ColorAdmin-Paletten stattdessen setColorRamp() nutzen."));
            list.add(describe("colorMode", "Farbmodus",
                    "Woraus die Oberflächenfarbe kommt: Höhe, Steigung oder feste Materialfarbe."));
            list.add(describe("quality", "Qualität",
                    "Rendering-Aufwand: DRAFT ohne Schatten, BALANCED mit 512er Shadow-Map, "
                    + "HIGH zusätzlich mit 2x2-Supersampling."));
            list.add(describe("heightScale", "Überhöhung",
                    "Welthöhe bei normiertem Wert 1.0 — je größer, desto plastischer die Landschaft."));
            list.add(describe("showBase", "Sockel zeigen",
                    "Seitenwände und Bodenplatte unter der Oberfläche."));
            list.add(describe("showGround", "Bodenebene zeigen",
                    "Schattenfangende Ebene unter dem Gelände."));
            list.add(describe("showGrid", "Zellgitter zeigen",
                    "Zeichnet die Zellgrenzen direkt auf die Oberfläche."));
            list.add(describe("showLegend", "Legende zeigen",
                    "Farbrampe mit Minimum und Maximum unten links."));
            list.add(describe("showTooltip", "Hover-Tooltip zeigen",
                    "Glas-Overlay mit Zeilen-/Spaltenlabel und Rohwert der Zelle unter der Maus."));
            list.add(describe("adaptiveQuality", "Adaptive Qualität",
                    "Während des Ziehens automatisch auf DRAFT herunterschalten."));
            list.add(describe("animated", "Aufbau-Animation",
                    "Gelände wächst beim Datenwechsel mit Overshoot aus der Ebene."));
            list.add(describe("autoRotate", "Auto-Rotation"));
            list.add(describe("autoRotateSpeed", "Auto-Rotation Tempo"));
            list.add(describe("ambientIntensity", "Umgebungslicht"));
            list.add(describe("specularStrength", "Glanzstärke"));
            list.add(describe("shininess", "Glanzhärte"));
            list.add(describe("rimIntensity", "Randglanz",
                    "Streifender Akzent-Glanz an den Silhouetten (F-Glas-Look)."));
            list.add(describe("solidColor", "Materialfarbe",
                    "Nur wirksam bei Farbmodus SOLID."));
            list.add(describe("gridColor", "Gitterfarbe"));
            list.add(describe("gridWidth", "Gitterbreite",
                    "Linienbreite als Anteil einer Zelle (0.01 .. 0.4)."));
            list.add(describe("valuePattern", "Zahlenformat",
                    "DecimalFormat-Muster für Tooltip und Legende, z. B. 0.00 oder #,##0."));
            list.add(describe("yaw", "Azimut"));
            list.add(describe("pitch", "Höhenwinkel"));
            list.add(describe("distance", "Kameraabstand"));

            PropertyDescriptor modelPd = describe("model", "Datenmodell",
                    "Die Matrix, die als Gelände gerendert wird.");
            modelPd.setPreferred(true);
            list.add(modelPd);
        } catch (IntrospectionException ex) {
            return null; // Introspection übernimmt komplett
        }
        return list.toArray(new PropertyDescriptor[list.size()]);
    }

    private static PropertyDescriptor describe(String name, String displayName)
            throws IntrospectionException {
        return describe(name, displayName, null);
    }

    private static PropertyDescriptor describe(String name, String displayName, String description)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FDataTerrain.class);
        pd.setDisplayName(displayName);
        if (description != null) {
            pd.setShortDescription(description);
        }
        return pd;
    }

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32)
                ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Glaskörper
            g2.setColor(GLASS_DARK);
            g2.fill(new RoundRectangle2D.Float(0, 0, size, size, size * 0.16f, size * 0.16f));

            // Hintere Bergkette (gedämpft) und vordere Kette (voller Verlauf) —
            // zwei Silhouetten lesen auch bei 16px noch als "Höhenkarte".
            g2.setColor(new Color(0x2B, 0x35, 0x40));
            g2.fill(ridge(size, 0.56f, 0.20f, 0.34f, 0.44f, 0.26f));

            g2.setPaint(new GradientPaint(0, size * 0.35f, TEAL, size, size, WINE));
            g2.fill(ridge(size, 0.80f, 0.42f, 0.62f, 0.30f, 0.52f));

            // Glanzkante oben auf dem vorderen Grat
            g2.setColor(new Color(255, 255, 255, 120));
            g2.fillRect(Math.round(size * 0.14f), Math.round(size * 0.58f),
                    Math.max(1, Math.round(size * 0.10f)), Math.max(1, Math.round(size * 0.04f)));

            // Rim
            g2.setColor(new Color(TEAL.getRed(), TEAL.getGreen(), TEAL.getBlue(), 110));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, size - 1f, size - 1f,
                    size * 0.16f, size * 0.16f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    /**
     * Zackenprofil über die volle Breite, unten geschlossen. Die {@code y}-Anteile sind
     * Bruchteile der Icongröße, von oben gemessen.
     */
    private static GeneralPath ridge(int size, float baseY, float y1, float y2, float y3, float y4) {
        GeneralPath p = new GeneralPath();
        p.moveTo(0, size * baseY);
        p.lineTo(size * 0.18f, size * y1);
        p.lineTo(size * 0.36f, size * y2);
        p.lineTo(size * 0.58f, size * y3);
        p.lineTo(size * 0.78f, size * y4);
        p.lineTo(size, size * (baseY - 0.06f));
        p.lineTo(size, size);
        p.lineTo(0, size);
        p.closePath();
        return p;
    }
}
