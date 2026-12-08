package com.dan.fchargebutton;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.Random;

/**
 * BeanInfo für {@link FChargeButton}. Palette-Icons in 16&times;16 und
 * 32&times;32 werden programmatisch gemalt &mdash; kein Bild-Asset im JAR.
 *
 * <p>Das Icon zeigt das Motiv: ein Glasgehäuse, zu zwei Dritteln mit Energie
 * gefüllt, darüber ein Lichtbogen zwischen den Elektroden. Der Bogen entsteht
 * mit demselben {@link FArcGenerator}, den die Komponente zur Laufzeit
 * verwendet &mdash; nur mit fest gesetztem Zufallskeim, damit das Palette-Icon
 * reproduzierbar bleibt.</p>
 *
 * @author com.dan
 */
public class FChargeButtonBeanInfo extends SimpleBeanInfo {

    private static final Class<FChargeButton> BEAN = FChargeButton.class;

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paint(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paint(32);
            default:
                return null;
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

            final Color low  = new Color(0x8B, 0x00, 0x24);
            final Color high = new Color(0x00, 0xB5, 0xAD);
            final Color arcC = new Color(0x9C, 0xFF, 0xF6);

            float pad = s * 0.13f;
            float w = s - 2 * pad;
            float h = s * 0.60f;
            float y = s * 0.20f;
            float a = s * 0.20f;

            RoundRectangle2D.Float box = new RoundRectangle2D.Float(pad, y, w, h, a, a);

            // Gehäuse
            g.setColor(new Color(0x12, 0x1A, 0x22));
            g.fill(box);

            // Füllpegel bei ~62 % mit Meniskus
            float level = 0.62f;
            float top = y + h * (1 - level);
            java.awt.Shape oldClip = g.getClip();
            g.clip(box);

            Path2D.Float liquid = new Path2D.Float();
            liquid.moveTo(pad, y + h);
            liquid.lineTo(pad, top);
            int steps = Math.max(4, s / 3);
            for (int i = 1; i <= steps; i++) {
                float x = pad + w * i / steps;
                liquid.lineTo(x, top + (float) Math.sin(i * 1.1) * (s * 0.022f));
            }
            liquid.lineTo(pad + w, y + h);
            liquid.closePath();

            g.setPaint(new GradientPaint(0, y + h, low, 0, top, high));
            g.fill(liquid);

            // Meniskuslinie
            g.setStroke(new BasicStroke(Math.max(0.8f, s / 22f)));
            g.setColor(new Color(255, 255, 255, 190));
            g.drawLine((int) pad, (int) top, (int) (pad + w), (int) top);

            // Elektroden
            float ew = Math.max(1.2f, s * 0.075f);
            float ey = y + h * 0.14f;
            float eh = h * 0.72f;
            g.setColor(new Color(0xC8, 0xD6, 0xE0, 220));
            g.fill(new RoundRectangle2D.Float(pad + w * 0.14f, ey, ew, eh, ew, ew));
            g.fill(new RoundRectangle2D.Float(pad + w * 0.86f - ew, ey, ew, eh, ew, ew));

            // Lichtbogen, fester Keim -> reproduzierbares Icon
            Random rnd = new Random(7);
            Path2D.Double bolt = FArcGenerator.bolt(
                    pad + w * 0.14f + ew, y + h * 0.34f,
                    pad + w * 0.86f - ew, y + h * 0.46f,
                    3, s * 0.09, rnd);
            g.setStroke(new BasicStroke(Math.max(1.6f, s / 8f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(arcC.getRed(), arcC.getGreen(), arcC.getBlue(), 70));
            g.draw(bolt);
            g.setStroke(new BasicStroke(Math.max(0.8f, s / 20f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Color.WHITE);
            g.draw(bolt);

            g.setClip(oldClip);

            // Glanz
            int sw = Math.max(1, (int) (w * 0.20f));
            g.setPaint(new GradientPaint(pad, 0, new Color(255, 255, 255, 100),
                    pad + sw, 0, new Color(255, 255, 255, 0)));
            g.fillRect((int) pad, (int) y, sw, (int) h);

            // Rand
            g.setStroke(new BasicStroke(Math.max(0.9f, s / 20f)));
            g.setColor(new Color(140, 200, 255, 180));
            g.draw(box);

        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("variant",             "Elektrolyt-Variante (PRIMARY / ACCENT / DANGER / SUCCESS / PLASMA)"),
                    pd("level",               "Ladepegel 0..1"),
                    pd("stages",              "Anzahl Raststufen (1..12)"),
                    pd("chargeInteractive",   "Nutzer darf laden (false = reine Anzeige)"),
                    pd("autoIgniteOnFull",    "Bei 100 % sofort zünden (false = scharf halten)"),
                    pd("chargeDurationMs",    "Ladedauer von 0 auf 100 % in ms"),
                    pd("dischargeDurationMs", "Dauer der Entladung in ms"),
                    pd("leakRate",            "Selbstentladung in Pegel pro Sekunde (0 = aus)"),
                    pd("detentFrames",        "Frames Innehalten an einer Raststufe"),

                    pd("arcRate",             "Lichtbögen pro Frame bei vollem Pegel"),
                    pd("arcDetail",           "Zackigkeit der Bögen (Rekursionstiefe)"),
                    pd("arcJitter",           "Auslenkung der Bögen in Pixeln"),
                    pd("glowIntensity",       "Helligkeit des Leuchtens (0..2)"),

                    pd("animated",            "Animation aktiv"),
                    pd("hoverEnabled",        "Hover-Reaktion aktiv"),
                    pd("shineVisible",        "Glanzstreifen sichtbar"),
                    pd("arcsVisible",         "Lichtbögen sichtbar"),
                    pd("bubblesVisible",      "Aufsteigende Bläschen sichtbar"),
                    pd("ticksVisible",        "Stufenmarken sichtbar"),
                    pd("electrodesVisible",   "Elektroden sichtbar"),
                    pd("showLevelText",       "Prozentwert unter dem Text anzeigen"),

                    pd("arc",                 "Eckenradius des Gehäuses"),
                    pd("padX",                "Horizontaler Innenabstand"),
                    pd("padY",                "Vertikaler Innenabstand"),
                    pd("glowMargin",          "Freiraum außerhalb des Gehäuses"),
                    pd("rimStrokeWidth",      "Strichbreite des Gehäuserands"),
                    pd("iconGap",             "Abstand Icon zu Text"),
                    pd("fIcon",               "Optionales Icon links vom Text"),

                    pd("fillColorLow",        "Energiefarbe am Boden (null = Variante)"),
                    pd("fillColorHigh",       "Energiefarbe an der Oberfläche (null = Variante)"),
                    pd("arcColor",            "Farbe der Lichtbögen (null = Variante)"),
                    pd("electrodeColor",      "Farbe der Elektroden"),
                    pd("tickColor",           "Farbe der Stufenmarken"),
                    pd("glassRim",            "Farbe des Gehäuserands"),
                    pd("glassBody",           "Farbe der Glasfüllung"),
                    pd("glassHighlight",      "Farbe des Glanzstreifens"),
                    pd("shadowColor",         "Schattenfarbe"),
                    pd("normalTextColor",     "Textfarbe im Ruhezustand"),
                    pd("hoverTextColor",      "Textfarbe beim Hover"),
                    pd("pressTextColor",      "Textfarbe beim Drücken"),

                    pd("restAlpha",           "Gehäusefläche im Ruhezustand (0..255)"),
                    pd("hoverAlpha",          "Gehäusefläche beim Hover (0..255)"),
                    pd("hoverEaseIn",         "Easing beim Einblenden"),
                    pd("hoverEaseOut",        "Easing beim Ausblenden"),
                    pd("pressEase",           "Easing beim Drücken"),
                    pd("focusEase",           "Easing des Fokusrings"),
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
