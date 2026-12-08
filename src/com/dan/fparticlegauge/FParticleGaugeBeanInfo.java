package com.dan.fparticlegauge;

import com.dan.fstyle.FGlowBuffer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.Random;

/**
 * BeanInfo für {@link FParticleGauge}. Die gemalten 16×16- und 32×32-Icons
 * zeigen den Bogen mit leuchtendem Partikelstrom und benutzen dafür denselben
 * {@link FGlowBuffer} wie die Komponente &mdash; kein Bild-Asset.
 *
 * @author com.dan
 */
public class FParticleGaugeBeanInfo extends SimpleBeanInfo {

    private static final Class<FParticleGauge> BEAN = FParticleGauge.class;

    private static final Color TRACK = new Color(0x0E, 0x16, 0x1F);
    private static final Color RIM   = new Color(140, 200, 255, 150);
    private static final Color COOL  = new Color(0x00, 0xB5, 0xAD);
    private static final Color HOT   = new Color(0xFF, 0xE9, 0xC2);

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:  return paint(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:  return paint(32);
            default: return null;
        }
    }

    private Image paint(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            float cx = s / 2f, cy = s * 0.54f;
            float rOut = s * 0.42f;
            float rIn = rOut - Math.max(2.4f, s * 0.13f);
            float rMid = (rOut + rIn) / 2f;

            // Kanal: 270°-Bogen, Öffnung unten (Arc2D rechnet gegen den Uhrzeigersinn)
            g.setColor(TRACK);
            g.setStroke(new BasicStroke(rOut - rIn, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Float(cx - rMid, cy - rMid, rMid * 2, rMid * 2,
                    225f, -270f, Arc2D.OPEN));

            // Partikelstrom bis ~68 % über den additiven Puffer
            FGlowBuffer buf = new FGlowBuffer(s, s);
            Random rnd = new Random(4711L);
            int n = Math.max(60, s * 9);
            for (int i = 0; i < n; i++) {
                double t = rnd.nextDouble() * 0.68;
                double a = Math.toRadians(135.0 + 270.0 * t);
                double u = (rnd.nextDouble() + rnd.nextDouble()) * 0.5;
                double r = rIn + (rOut - rIn) * u;
                double x = cx + Math.cos(a) * r;
                double y = cy + Math.sin(a) * r;

                double h = Math.min(1.0, t / 0.68);
                int cr = (int) (COOL.getRed()   + (HOT.getRed()   - COOL.getRed())   * h);
                int cg = (int) (COOL.getGreen() + (HOT.getGreen() - COOL.getGreen()) * h);
                int cb = (int) (COOL.getBlue()  + (HOT.getBlue()  - COOL.getBlue())  * h);

                double size = s / 22.0 * (0.7 + rnd.nextDouble() * 0.7);
                buf.addDisc(x, y, size * 3.0, cr, cg, cb, 0.16);
                buf.addDisc(x, y, size, cr, cg, cb, 0.75);
            }
            buf.drawTo(g);

            // Meniskus bei 68 %
            double am = Math.toRadians(135.0 + 270.0 * 0.68);
            g.setColor(new Color(0xEA, 0xFB, 0xFF));
            g.setStroke(new BasicStroke(Math.max(1f, s / 18f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine((int) (cx + Math.cos(am) * rIn), (int) (cy + Math.sin(am) * rIn),
                       (int) (cx + Math.cos(am) * rOut), (int) (cy + Math.sin(am) * rOut));

            // Kanalrand
            g.setColor(RIM);
            g.setStroke(new BasicStroke(Math.max(0.8f, s / 26f)));
            g.draw(new Arc2D.Float(cx - rOut, cy - rOut, rOut * 2, rOut * 2,
                    225f, -270f, Arc2D.OPEN));
            g.draw(new Arc2D.Float(cx - rIn, cy - rIn, rIn * 2, rIn * 2,
                    225f, -270f, Arc2D.OPEN));

            // Nabe
            float hr = Math.max(1f, s * 0.05f);
            g.setColor(new Color(0x00, 0xB5, 0xAD, 200));
            g.fill(new Ellipse2D.Float(cx - hr, cy - hr, hr * 2, hr * 2));

        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("model",             "Datenmodell (FParticleGaugeModel) mit Bereich, Wert, Durchsatz und Zonen"),
                    pd("shape",             "Bogenform (Vollkreis, 300°, 270°, 240°, Halbkreis)"),
                    pd("labelFormatter",    "Formatierung von Skala und Zentralanzeige"),
                    pd("value",             "Messwert — bestimmt Füllstand und Partikelzahl"),
                    pd("flowRate",          "Durchsatz 0..1 — bestimmt Umlaufgeschwindigkeit und Turbulenz"),

                    pd("padding",           "Außenabstand in Pixeln"),
                    pd("bandThickness",     "Breite des Partikelkanals"),
                    pd("tickLength",        "Länge einer Hauptmarke"),
                    pd("tickLabelGap",      "Abstand der Beschriftung zur Marke"),
                    pd("majorTicks",        "Anzahl der Hauptmarken"),
                    pd("minorTicksPerMajor","Nebenmarken je Hauptmarke"),
                    pd("zoneRingThickness", "Dicke des Zonenrings"),
                    pd("zoneRingGap",       "Abstand des Zonenrings zum Kanal"),
                    pd("rimStrokeWidth",    "Strichbreite des Glasrands"),

                    pd("valueStiffness",    "Federhärte des Zeigers"),
                    pd("valueDamping",      "Dämpfung des Zeigers (niedriger = mehr Überschwingen)"),
                    pd("flowEase",          "Trägheit der Durchsatzänderung"),
                    pd("particleCount",     "Anzahl der Partikel"),
                    pd("particleSpeed",     "Grundgeschwindigkeit im Kanal"),
                    pd("particleSize",      "Basisradius eines Partikels"),
                    pd("glowSpread",        "Radius des Leuchthofs als Vielfaches der Partikelgröße"),
                    pd("glowIntensity",     "Helligkeit der Partikel (0..1)"),
                    pd("turbulence",        "Radiale Unruhe im Kanal"),
                    pd("edgeSoftness",      "Weichheit der Meniskus-Kante"),
                    pd("edgeJitter",        "Zufälliger Versatz einzelner Partikel am Meniskus"),
                    pd("sloshFactor",       "Wie stark ein Wertsprung die Partikel beschleunigt"),
                    pd("wobbleFreq",        "Frequenz der radialen Schwingung"),

                    pd("trackColor",        "Grundfarbe des Kanals"),
                    pd("trackRimColor",     "Randfarbe des Kanals"),
                    pd("coolColor",         "Partikelfarbe bei niedriger Hitze"),
                    pd("hotColor",          "Partikelfarbe bei hoher Hitze"),
                    pd("glowColor",         "Farbe des Leuchthofs hinter der Anzeige"),
                    pd("meniscusColor",     "Farbe der Füllstandskante"),
                    pd("tickColor",         "Farbe der Skalenmarken"),
                    pd("tickLabelColor",    "Farbe der Skalenbeschriftung"),
                    pd("valueTextColor",    "Farbe der Zentralanzeige"),
                    pd("unitTextColor",     "Farbe der Einheit"),
                    pd("glassHighlight",    "Farbe des Glanzlichts auf der Kanalwand"),
                    pd("shadowColor",       "Schattenfarbe"),

                    pd("animated",          "Partikelstrom läuft"),
                    pd("glowEnabled",       "Leuchthof um jedes Partikel (kostet Rechenzeit)"),
                    pd("ticksVisible",      "Skalenmarken anzeigen"),
                    pd("tickLabelsVisible", "Skalenbeschriftung anzeigen"),
                    pd("readoutVisible",    "Zentralanzeige anzeigen"),
                    pd("zoneRingVisible",   "Zonenring anzeigen"),
                    pd("trackVisible",      "Kanal anzeigen"),
                    pd("meniscusVisible",   "Füllstandskante anzeigen"),
                    pd("interactive",       "Wert per Ziehen auf dem Bogen setzen"),
            };
        } catch (IntrospectionException ex) {
            return super.getPropertyDescriptors();
        }
    }

    private static PropertyDescriptor pd(String name, String desc)
            throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, BEAN);
        d.setShortDescription(desc);
        return d;
    }
}
