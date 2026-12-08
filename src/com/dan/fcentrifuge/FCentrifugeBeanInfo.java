package com.dan.fcentrifuge;

import com.dan.fstyle.FGlowBuffer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FCentrifuge}. Die 16×16- und 32×32-Icons werden
 * programmatisch gemalt &mdash; ein Rotor mit vier ausgeschwungenen Röhrchen,
 * deren Inhalt schon getrennt ist, das Leuchten über denselben
 * {@link FGlowBuffer} wie die Komponente.
 *
 * @author com.dan
 */
public class FCentrifugeBeanInfo extends SimpleBeanInfo {

    private static final Class<FCentrifuge> BEAN = FCentrifuge.class;

    private static final Color BOWL  = new Color(0x0B, 0x10, 0x18);
    private static final Color ROTOR = new Color(0x1B, 0x25, 0x30);
    private static final Color RIM   = new Color(140, 200, 255, 175);
    private static final Color LIGHT = new Color(0x00, 0xE0, 0xD4);
    private static final Color HEAVY = new Color(0x8B, 0x00, 0x24);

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

            float pad = Math.max(1f, s * 0.06f);
            float d = s - 2 * pad;
            float cx = s / 2f, cy = s / 2f;
            float r = d / 2f;

            Ellipse2D.Float bowl = new Ellipse2D.Float(pad, pad, d, d);
            g.setPaint(new GradientPaint(0, pad, BOWL.brighter(), 0, pad + d, BOWL.darker()));
            g.fill(bowl);

            float rd = r * 0.62f;
            g.setColor(ROTOR);
            g.fill(new Ellipse2D.Float(cx - rd, cy - rd, rd * 2, rd * 2));

            // vier Röhrchen, Inhalt bereits getrennt: leicht innen, schwer außen
            FGlowBuffer buf = new FGlowBuffer(s, s);
            float r0 = r * 0.30f;
            float len = r * 0.56f;
            float w = Math.max(2f, r * 0.24f);
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + Math.PI / 4;
                Graphics2D gt = (Graphics2D) g.create();
                try {
                    gt.translate(cx, cy);
                    gt.rotate(a);
                    gt.setPaint(new GradientPaint(r0, 0, LIGHT, r0 + len, 0, HEAVY));
                    gt.fill(new RoundRectangle2D.Float(r0, -w / 2, len, w,
                            Math.max(1.5f, w * 0.5f), Math.max(1.5f, w * 0.5f)));
                    gt.setStroke(new BasicStroke(Math.max(0.7f, s * 0.030f)));
                    gt.setColor(RIM);
                    gt.draw(new RoundRectangle2D.Float(r0, -w / 2, len, w,
                            Math.max(1.5f, w * 0.5f), Math.max(1.5f, w * 0.5f)));
                } finally {
                    gt.dispose();
                }
                double ex = cx + Math.cos(a) * (r0 + len * 0.8);
                double ey = cy + Math.sin(a) * (r0 + len * 0.8);
                buf.addDisc(ex, ey, Math.max(1.0, s * 0.09),
                        HEAVY.getRed(), HEAVY.getGreen(), HEAVY.getBlue(), 0.28);
            }
            buf.drawTo(g);

            // Nabe
            float hr = r * 0.20f;
            g.setColor(new Color(0x2C, 0x38, 0x46));
            g.fill(new Ellipse2D.Float(cx - hr, cy - hr, hr * 2, hr * 2));
            g.setStroke(new BasicStroke(Math.max(0.7f, s * 0.035f)));
            g.setColor(RIM);
            g.draw(new Ellipse2D.Float(cx - hr, cy - hr, hr * 2, hr * 2));

            g.setStroke(new BasicStroke(Math.max(0.9f, s * 0.05f)));
            g.setColor(RIM);
            g.draw(bowl);
        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("model",           "Datenmodell (FCentrifugeModel) mit den Becherplätzen"),
                    pd("rotorType",       "Bauart: Ausschwing-, Festwinkel- oder Vertikalrotor"),
                    pd("palette",         "Einfärbung der Phasen nach Dichte"),
                    pd("targetRpm",       "Zieldrehzahl in min⁻¹"),
                    pd("separation",      "Trennungsgrad 0..1 — auch von Hand setzbar"),
                    pd("runDuration",     "Dauer der Trennphase in Sekunden"),

                    pd("padding",         "Außenabstand in Pixeln"),
                    pd("inspectorWidth",  "Breite der Röhrchen-Lupe rechts"),
                    pd("hubRatio",        "Radius der Nabe, bezogen auf die Kammer"),
                    pd("tubeStartRatio",  "Wo das Röhrchen beginnt, bezogen auf die Kammer"),
                    pd("tubeLengthRatio", "Länge des Röhrchens, bezogen auf die Kammer"),
                    pd("tubeWidthRatio",  "Breite des Röhrchens, bezogen auf die Kammer"),
                    pd("tubeArc",         "Eckenradius der Röhrchen"),
                    pd("rimStrokeWidth",  "Strichbreite der Glasränder"),
                    pd("fillGap",         "Anteil des Röhrchens, der als Luftraum frei bleibt"),

                    pd("accelRate",       "Hochlauframpe in min⁻¹ je Frame"),
                    pd("brakeRate",       "Bremsrampe in min⁻¹ je Frame"),
                    pd("separationRate",  "Trenngeschwindigkeit je Frame bei voller Beschleunigung"),
                    pd("spinScale",       "Sichtbares Drehtempo je rad/s"),
                    pd("blurGhosts",      "Zahl der Nachbilder für die Bewegungsunschärfe"),
                    pd("blurSpread",      "Winkelabstand der Nachbilder"),
                    pd("wobbleAmount",    "Wie stark der Rotor bei Unwucht eiert (Pixel)"),
                    pd("lidSpeed",        "Tempo der Deckelbewegung"),
                    pd("imbalanceLimit",  "Ab welcher Unwucht gewarnt und gedrosselt wird"),
                    pd("loopPause",       "Frames Pause vor dem nächsten Durchlauf"),

                    pd("chamberColor",    "Grundfarbe der Zentrifugenkammer"),
                    pd("chamberRimColor", "Randfarbe der Kammer"),
                    pd("rotorColor",      "Farbe der Rotorscheibe"),
                    pd("rotorRimColor",   "Randfarbe von Rotor und Speichen"),
                    pd("hubColor",        "Farbe der Nabe"),
                    pd("tubeGlassColor",  "Glasfarbe der Röhrchen"),
                    pd("tubeRimColor",    "Randfarbe der Röhrchen"),
                    pd("lidColor",        "Glasfarbe des Deckels"),
                    pd("lidRimColor",     "Randfarbe des Deckels"),
                    pd("labelColor",      "Farbe der Becherbeschriftung"),
                    pd("readoutColor",    "Farbe der Drehzahlanzeige"),
                    pd("statusColor",     "Farbe der Statuszeile"),
                    pd("selectionColor",  "Farbe der Auswahlmarkierung"),
                    pd("warningColor",    "Farbe der Unwuchtwarnung"),
                    pd("glassHighlight",  "Farbe der Glanzlichter"),
                    pd("shadowColor",     "Schattenfarbe"),

                    pd("animated",        "Dauer-Animationen laufen"),
                    pd("autoRun",         "Startet den Lauf, sobald die Komponente sichtbar wird"),
                    pd("loop",            "Wiederholt den Lauf endlos"),
                    pd("safetyLock",      "Begrenzt die Drehzahl bei zu großer Unwucht"),
                    pd("motionBlur",      "Bewegungsunschärfe des drehenden Rotors"),
                    pd("lidVisible",      "Deckel anzeigen"),
                    pd("chamberVisible",  "Kammer anzeigen"),
                    pd("inspectorVisible","Röhrchen-Lupe rechts anzeigen"),
                    pd("readoutVisible",  "Drehzahl- und g-Anzeige"),
                    pd("statusVisible",   "Statuszeile anzeigen"),
                    pd("labelsVisible",   "Becherbeschriftung im Stand anzeigen"),
                    pd("glassEffects",    "Glanz und Reflexe zeichnen"),
                    pd("interactive",     "Hover-Popup und Auswahl per Klick"),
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
