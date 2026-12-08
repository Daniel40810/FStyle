package com.dan.fchromatograph;

import com.dan.fstyle.FGlowBuffer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FChromatograph}. Die 16×16- und 32×32-Icons werden
 * programmatisch gemalt &mdash; Glasplatte mit Taschen und drei leuchtenden
 * Banden, das Leuchten über denselben {@link FGlowBuffer} wie die Komponente.
 *
 * @author com.dan
 */
public class FChromatographBeanInfo extends SimpleBeanInfo {

    private static final Class<FChromatograph> BEAN = FChromatograph.class;

    private static final Color PLATE = new Color(0x0E, 0x16, 0x1F);
    private static final Color RIM   = new Color(140, 200, 255, 170);
    private static final Color WELL  = new Color(0x04, 0x08, 0x0D);
    private static final Color TOP   = new Color(0x00, 0xB5, 0xAD);
    private static final Color BOT   = new Color(0x8B, 0x00, 0x24);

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

            float pad = Math.max(1f, s * 0.09f);
            float x = pad, y = pad, w = s - 2 * pad, h = s - 2 * pad;
            float arc = Math.max(2f, s * 0.16f);

            RoundRectangle2D plate = new RoundRectangle2D.Float(x, y, w, h, arc, arc);
            g.setPaint(new GradientPaint(0, y, PLATE.brighter(), 0, y + h, PLATE.darker()));
            g.fill(plate);

            int lanes = 3;
            float gap = Math.max(1f, s * 0.045f);
            float lw = (w - gap * (lanes + 1)) / lanes;
            float wellY = y + Math.max(1.2f, s * 0.075f);
            float wellH = Math.max(1.2f, s * 0.07f);
            float runTop = wellY + wellH + Math.max(0.8f, s * 0.03f);
            float runLen = (y + h - Math.max(1.5f, s * 0.09f)) - runTop;

            // Taschen
            g.setColor(WELL);
            for (int i = 0; i < lanes; i++) {
                float lx = x + gap + i * (lw + gap);
                g.fill(new RoundRectangle2D.Float(lx, wellY, lw, wellH, 1.5f, 1.5f));
            }

            // Banden: je Spur zwei bis drei, gestaffelt
            float[][] rf = {
                { 0.18f, 0.62f },
                { 0.34f, 0.55f, 0.88f },
                { 0.26f, 0.74f }
            };
            float bh = Math.max(1.4f, s * 0.085f);

            FGlowBuffer buf = new FGlowBuffer(s, s);
            for (int i = 0; i < lanes; i++) {
                float lx = x + gap + i * (lw + gap);
                for (int k = 0; k < rf[i].length; k++) {
                    float by = runTop + rf[i][k] * runLen;
                    Color c = blend(TOP, BOT, rf[i][k]);
                    int steps = Math.max(2, (int) (lw / 2f));
                    for (int q = 0; q < steps; q++) {
                        double cx = lx + lw * (q + 0.5) / steps;
                        buf.addDisc(cx, by, bh * 1.5, c.getRed(), c.getGreen(), c.getBlue(), 0.30);
                    }
                }
            }
            buf.drawTo(g);

            for (int i = 0; i < lanes; i++) {
                float lx = x + gap + i * (lw + gap);
                for (int k = 0; k < rf[i].length; k++) {
                    float by = runTop + rf[i][k] * runLen;
                    Color c = blend(TOP, BOT, rf[i][k]);
                    g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 235));
                    g.fill(new RoundRectangle2D.Float(lx, by - bh / 2, lw, bh, 1f, 1f));
                }
            }

            // Glasrand und Glanz
            g.setStroke(new BasicStroke(Math.max(0.9f, s * 0.055f) * 0.6f));
            g.setColor(RIM);
            g.draw(plate);
            g.setColor(new Color(255, 255, 255, 60));
            g.fill(new RoundRectangle2D.Float(x + 0.8f, y + 0.8f,
                    Math.max(1f, w * 0.16f), h - 1.6f, arc * 0.6f, arc * 0.6f));
        } finally {
            g.dispose();
        }
        return img;
    }

    private static Color blend(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("model",             "Datenmodell (FChromatographModel) mit Spuren, Banden und Skala"),
                    pd("stain",             "Färbung — bestimmt Bandenfarbe, Leuchtkraft und Gel-Tönung"),
                    pd("migrationMode",     "Trennprinzip: Abbildung vom Datenwert auf die Laufweite (Rf)"),
                    pd("runProgress",       "Lauffortschritt 0..1 — auch von Hand setzbar"),
                    pd("stainProgress",     "Entwicklungsgrad der Färbung 0..1"),
                    pd("voltage",           "Laufspannung in Volt — treibt Tempo, Flimmern und Blasen"),
                    pd("maxVoltage",        "Obere Grenze der Spannungsskala"),

                    pd("padding",           "Außenabstand in Pixeln"),
                    pd("ladderWidth",       "Breite der Markerleiter links"),
                    pd("laneLabelHeight",   "Höhe der Spurbeschriftung über dem Gel"),
                    pd("electrodeGap",      "Abstand der Elektrodendrähte zum Gel"),
                    pd("wellHeight",        "Höhe der Probentaschen"),
                    pd("laneGap",           "Abstand zwischen zwei Spuren"),
                    pd("gelArc",            "Eckenradius der Glasplatte"),
                    pd("bandThickness",     "Grunddicke einer Bande in Pixeln"),
                    pd("rimStrokeWidth",    "Strichbreite des Glasrands"),

                    pd("runSpeed",          "Fortschritt pro Frame bei 120 V"),
                    pd("loadSpeed",         "Tempo des Beladens"),
                    pd("stainSpeed",        "Tempo der Färbung"),
                    pd("diffusion",         "Wie stark Banden mit der Laufweite verschmieren"),
                    pd("smile",             "Smile-Effekt: Rückstand der Randspuren gegenüber der Mitte"),
                    pd("wobbleAmount",      "Zittern der Banden während des Laufs"),
                    pd("glowSpread",        "Radius des Leuchthofs als Vielfaches der Bandenbreite"),
                    pd("glowIntensity",     "Deckkraft des Leuchtens um die Banden (0..1)"),
                    pd("loopPause",         "Frames Pause vor dem nächsten Durchlauf"),

                    pd("gelColor",          "Grundfarbe der Gelplatte"),
                    pd("gelRimColor",       "Randfarbe der Glasplatte"),
                    pd("laneColor",         "Farbe der Laufspuren"),
                    pd("laneRimColor",      "Randfarbe der Laufspuren"),
                    pd("wellColor",         "Farbe der Probentaschen"),
                    pd("wellRimColor",      "Randfarbe der Probentaschen"),
                    pd("frontColor",        "Farbe der Laufmittelfront"),
                    pd("cathodeColor",      "Farbe der Kathode (oben, Minuspol)"),
                    pd("anodeColor",        "Farbe der Anode (unten, Pluspol)"),
                    pd("ladderColor",       "Farbe der Markerstriche"),
                    pd("ladderLabelColor",  "Farbe der Markerbeschriftung"),
                    pd("laneLabelColor",    "Farbe der Spurbeschriftung"),
                    pd("statusColor",       "Farbe der Statuszeile"),
                    pd("selectionColor",    "Farbe der Auswahlmarkierung"),
                    pd("bufferColor",       "Farbe des Puffer-Schimmers im Gel"),
                    pd("glassHighlight",    "Farbe des Glanzlichts auf der Platte"),
                    pd("shadowColor",       "Schattenfarbe unter der Platte"),

                    pd("animated",          "Dauer-Animationen (Schimmer, Flimmern) laufen"),
                    pd("glowEnabled",       "Leuchthof um die Banden (kostet Rechenzeit)"),
                    pd("uvLight",           "UV-Lampe: Fluoreszenzfarbstoffe leuchten auf"),
                    pd("autoRun",           "Startet den Lauf, sobald die Komponente sichtbar wird"),
                    pd("loop",              "Wiederholt den Lauf endlos"),
                    pd("ladderVisible",     "Markerleiter links anzeigen"),
                    pd("laneLabelsVisible", "Spurnamen über dem Gel anzeigen"),
                    pd("wellsVisible",      "Probentaschen anzeigen"),
                    pd("frontVisible",      "Laufmittelfront anzeigen"),
                    pd("bubblesVisible",    "Elektrolyse-Bläschen an der Anode anzeigen"),
                    pd("shimmerVisible",    "Puffer-Schimmer im Gel anzeigen"),
                    pd("statusVisible",     "Statuszeile unter dem Gel anzeigen"),
                    pd("bandLabelsVisible", "Bandennamen direkt auf die Bande schreiben"),
                    pd("interactive",       "Hover-Popup und Auswahl per Klick"),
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
