package com.dan.fdatachessboard;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Palette-Metadaten für {@link FDataChessboard}: gemaltes Icon (16 und 32 Pixel, ohne externe
 * Bilddatei) und Anzeigenamen für die Properties, die im NetBeans-Property-Sheet erklärungs-
 * bedürftig sind. Alles Übrige überlässt diese Klasse bewusst der Introspection.
 *
 * @author com.dan
 */
public class FDataChessboardBeanInfo extends SimpleBeanInfo {

    private static final Color INK = new Color(0x12, 0x14, 0x1E);
    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);
    private static final Color TILE_LIGHT = new Color(0x2A, 0x35, 0x42);
    private static final Color TILE_DARK = new Color(0x18, 0x20, 0x2A);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(INK);
        g2.fill(new RoundRectangle2D.Float(0, 0, size, size, size * 0.15f, size * 0.15f));

        // Brett in Schrägsicht: vier Kacheln als Parallelogramme, abwechselnd hell/dunkel.
        float cx = size * 0.5f;
        float cy = size * 0.66f;
        float hw = size * 0.34f; // halbe Breite
        float hh = size * 0.17f; // halbe Höhe (perspektivisch gestaucht)
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 2; c++) {
                float ox = (c - 0.5f) * hw;
                float oz = (r - 0.5f) * hw;
                GeneralPath p = new GeneralPath();
                p.moveTo(cx + ox, cy + oz * hh / hw);
                p.lineTo(cx + ox + hw * 0.5f, cy + (oz + hw * 0.5f) * hh / hw + hh * 0.5f);
                p.lineTo(cx + ox, cy + (oz + hw) * hh / hw + hh);
                p.lineTo(cx + ox - hw * 0.5f, cy + (oz + hw * 0.5f) * hh / hw + hh * 0.5f);
                p.closePath();
                g2.setColor((r + c) % 2 == 0 ? TILE_LIGHT : TILE_DARK);
                g2.fill(p);
            }
        }

        // Drei Figuren unterschiedlicher Höhe — die Kernaussage der Komponente.
        paintPiece(g2, size, cx - size * 0.20f, cy + size * 0.06f, size * 0.30f, TURQUOISE);
        paintPiece(g2, size, cx + size * 0.02f, cy - size * 0.02f, size * 0.46f, WINE);
        paintPiece(g2, size, cx + size * 0.22f, cy + size * 0.10f, size * 0.22f, TURQUOISE);

        g2.dispose();
        return img;
    }

    /** Eine Miniatur-Figur: Schattenellipse, Säule mit Verlauf, Kugelkopf, Glanzpunkt. */
    private void paintPiece(Graphics2D g2, int size, float x, float footY, float height, Color tint) {
        float w = size * 0.13f;

        g2.setColor(new Color(0, 0, 0, 90));
        g2.fill(new Ellipse2D.Float(x - w * 0.9f, footY - w * 0.35f, w * 1.8f, w * 0.7f));

        float topY = footY - height;
        g2.setPaint(new GradientPaint(x, topY, tint, x, footY, new Color(
                Math.max(0, tint.getRed() - 70),
                Math.max(0, tint.getGreen() - 70),
                Math.max(0, tint.getBlue() - 70))));
        g2.fill(new RoundRectangle2D.Float(x - w / 2f, topY, w, height, w * 0.6f, w * 0.6f));

        g2.setPaint(tint);
        g2.fill(new Ellipse2D.Float(x - w * 0.62f, topY - w * 0.5f, w * 1.24f, w * 1.24f));
        g2.setColor(new Color(255, 255, 255, 170));
        g2.fill(new Ellipse2D.Float(x - w * 0.30f, topY - w * 0.28f, w * 0.38f, w * 0.30f));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            list.add(describe("model", "Model", "Datenquelle der Matrix (Zeilen x Spalten)."));
            list.add(describe("defaultShape", "Standardform",
                    "Figurenform für Felder ohne eigene Formkodierung."));
            list.add(describe("colorScale", "Farbskala",
                    "Sequenziell, divergierend (Korrelationen) oder einfarbig."));
            list.add(describe("heightMode", "Höhenabbildung",
                    "Wert (linear) oder Betrag — bei Vorzeichendaten gehört hier Betrag hin."));
            list.add(describe("minPieceHeight", "Minimale Figurenhöhe",
                    "Höhe beim kleinsten Wert des Datensatzes."));
            list.add(describe("maxPieceHeight", "Maximale Figurenhöhe",
                    "Höhe beim größten Wert des Datensatzes."));
            list.add(describe("pieceRadiusScale", "Figurenradius",
                    "Weltradius für Profilradius 1.0; 0.5 füllt ein Feld vollständig."));
            list.add(describe("showShadows", "Schatten",
                    "Shadow Map der Figuren auf dem Brett — macht Höhenunterschiede lesbar."));
            list.add(describe("shadowMapSize", "Shadow-Map-Auflösung",
                    "Kantenlänge der Tiefenkarte (256..2048)."));
            list.add(describe("pieceQuality", "Figurenqualität",
                    "Umfangssegmente je Figur; wird während Interaktion automatisch halbiert."));
            list.add(describe("ambientIntensity", "Umgebungslicht", "Grundhelligkeit der Szene."));
            list.add(describe("showLabels", "Beschriftung", "Zeilen- und Spaltenbeschriftung anzeigen."));
            list.add(describe("showLegend", "Legende", "Farbrampe und Materiallegende anzeigen."));
            list.add(describe("showTooltip", "Tooltip", "Overlay-Popup bei Hover anzeigen."));
            list.add(describe("hoverEnabled", "Hover aktiv", "Figur unter dem Mauszeiger hervorheben."));
            list.add(describe("animated", "Animation", "Reveal-Animation und weiche Hover-Übergänge."));
            list.add(describe("autoRotate", "Auto-Rotation", "Kamera langsam um das Brett drehen."));
            list.add(describe("yaw", "Kamera-Azimut", "Horizontaler Kamerawinkel in Radiant."));
            list.add(describe("pitch", "Kamera-Elevation",
                    "Vertikaler Kamerawinkel in Radiant (0.06 flach .. 1.5 von oben)."));
            list.add(describe("distance", "Kameraabstand", "Abstand zum Brettmittelpunkt."));
            list.add(describe("followTheme", "Theme folgen",
                    "Farben aus dem FTheme beziehen, solange nicht explizit überschrieben."));
        } catch (IntrospectionException ex) {
            return super.getPropertyDescriptors();
        }
        return list.toArray(new PropertyDescriptor[list.size()]);
    }

    private PropertyDescriptor describe(String name, String displayName, String description)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FDataChessboard.class);
        pd.setDisplayName(displayName);
        pd.setShortDescription(description);
        return pd;
    }
}
