package com.dan.ffrostpanel;

import com.dan.fstyle.FGlowBuffer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.Random;

/**
 * BeanInfo für {@link FFrostPanel}. Die 16×16- und 32×32-Icons werden
 * programmatisch gemalt &mdash; eine vereiste Scheibe mit Kristallästen aus den
 * Ecken und einer Schneeflocke in der Mitte, das Leuchten über denselben
 * {@link FGlowBuffer} wie die Komponente.
 *
 * @author com.dan
 */
public class FFrostPanelBeanInfo extends SimpleBeanInfo {

    private static final Class<FFrostPanel> BEAN = FFrostPanel.class;

    private static final Color PANE = new Color(0x0E, 0x16, 0x20);
    private static final Color RIM  = new Color(140, 200, 255, 175);
    private static final Color ICE  = new Color(0xEA, 0xFB, 0xFF);
    private static final Color DEEP = new Color(0x7F, 0xC8, 0xE8);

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

            float pad = Math.max(1f, s * 0.07f);
            float w = s - 2 * pad;
            float arc = Math.max(2f, s * 0.18f);

            RoundRectangle2D.Float pane =
                    new RoundRectangle2D.Float(pad, pad, w, w, arc, arc);
            g.setPaint(new GradientPaint(0, pad, PANE.brighter(), 0, pad + w, PANE.darker()));
            g.fill(pane);

            // Kristalläste aus den Ecken, deterministisch gestreut
            FGlowBuffer buf = new FGlowBuffer(s, s);
            Random rnd = new Random(31L);
            float cx = pad + w / 2f, cy = pad + w / 2f;
            g.setStroke(new BasicStroke(Math.max(0.7f, s * 0.035f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int c = 0; c < 4; c++) {
                double a0 = Math.PI / 4 + c * Math.PI / 2;      // von den Ecken zur Mitte
                double sx = cx + Math.cos(a0) * w * 0.48;
                double sy = cy + Math.sin(a0) * w * 0.48;
                double dir = a0 + Math.PI;
                double x = sx, y = sy;
                for (int k = 0; k < 5; k++) {
                    double len = w * (0.10 + rnd.nextDouble() * 0.05);
                    double ang = dir + (rnd.nextDouble() - 0.5) * 0.9;
                    double nx = x + Math.cos(ang) * len;
                    double ny = y + Math.sin(ang) * len;
                    g.setColor(k < 2 ? DEEP : ICE);
                    g.draw(new Line2D.Double(x, y, nx, ny));
                    buf.addDisc(nx, ny, Math.max(1.0, s * 0.06),
                            ICE.getRed(), ICE.getGreen(), ICE.getBlue(), 0.20);
                    // eine kurze Seitenverzweigung
                    double ba = ang + (k % 2 == 0 ? 1.0 : -1.0);
                    g.draw(new Line2D.Double(x, y,
                            x + Math.cos(ba) * len * 0.55, y + Math.sin(ba) * len * 0.55));
                    x = nx; y = ny;
                }
            }
            buf.drawTo(g);

            // Schneeflocke in der Mitte
            float r = w * 0.20f;
            g.setStroke(new BasicStroke(Math.max(0.8f, s * 0.045f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(ICE);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3.0;
                double ex = cx + Math.cos(a) * r;
                double ey = cy + Math.sin(a) * r;
                g.draw(new Line2D.Double(cx, cy, ex, ey));
                double bx = cx + Math.cos(a) * r * 0.55;
                double by = cy + Math.sin(a) * r * 0.55;
                double bl = r * 0.34;
                g.draw(new Line2D.Double(bx, by,
                        bx + Math.cos(a + Math.PI / 3) * bl,
                        by + Math.sin(a + Math.PI / 3) * bl));
                g.draw(new Line2D.Double(bx, by,
                        bx + Math.cos(a - Math.PI / 3) * bl,
                        by + Math.sin(a - Math.PI / 3) * bl));
            }

            g.setStroke(new BasicStroke(Math.max(0.9f, s * 0.05f)));
            g.setColor(RIM);
            g.draw(pane);
        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("palette",        "Farbstimmung des Eises"),
                    pd("pattern",        "Wuchsform der Kristalle (Dendriten, Farne, Nadeln, Blüten, Raureif)"),
                    pd("seed",           "Wo die Vereisung ansetzt"),
                    pd("frostText",      "Große Zeile auf dem Eis, z. B. „Gesperrt“"),
                    pd("frostSubText",   "Kleine Zeile darunter"),

                    pd("gridScale",      "Pixel je Gitterzelle; größer heißt gröber und schneller"),
                    pd("crystalWidth",   "Strichbreite eines Kristallastes"),
                    pd("glowWidth",      "Breite des weichen Scheins um die Äste"),
                    pd("cornerArc",      "Eckenradius der vereisten Fläche"),
                    pd("rimThickness",   "Breite des dichteren Randbeschlags"),
                    pd("rimStrokeWidth", "Strichbreite der Glaskante"),

                    pd("walkersPerFrame","Teilchen, die pro Frame losgeschickt werden"),
                    pd("maxSteps",       "Maximale Schrittzahl eines Teilchens"),
                    pd("spawnRingMin",   "Innerer Radius, in dem Teilchen erscheinen"),
                    pd("spawnRingMax",   "Äußerer Radius, in dem Teilchen erscheinen"),
                    pd("targetCoverage", "Flächenanteil, ab dem die Scheibe als zugefroren gilt"),
                    pd("randomSeeds",    "Anzahl der Keime bei verstreuter Aussaat"),

                    pd("thawSpeed",      "Wachstum des Auftauloches in Pixeln pro Frame"),
                    pd("warmRadius",     "Radius der Handwärme unter dem Zeiger"),
                    pd("refreezeDelay",  "Frames bis zum Nachfrieren nach Wärmekontakt"),
                    pd("dripRate",       "Häufigkeit der Schmelztropfen"),

                    pd("veilOpacity",    "Deckkraft des Beschlags über dem Inhalt"),
                    pd("frostOpacity",   "Deckkraft der Kristalle"),
                    pd("sparkleCount",   "Anzahl funkelnder Facetten"),

                    pd("rimColor",       "Farbe der Glaskante"),
                    pd("textColor",      "Farbe der großen Zeile"),
                    pd("subTextColor",   "Farbe der kleinen Zeile"),
                    pd("shadowColor",    "Schattenfarbe hinter dem Text"),
                    pd("glassHighlight", "Farbe der Glanzstreifen"),

                    pd("animated",       "Funkeln und Nachwachsen laufen"),
                    pd("blockInput",     "Sperrt die enthaltenen Komponenten, solange Eis liegt"),
                    pd("thawOnClick",    "Ein Klick auf das Eis startet das Auftauen"),
                    pd("meltOnHover",    "Der Mauszeiger taut die Scheibe örtlich auf"),
                    pd("sparkleEnabled", "Funkelnde Facetten anzeigen"),
                    pd("veilEnabled",    "Beschlag über dem Inhalt anzeigen"),
                    pd("rimVisible",     "Randbeschlag und Glaskante anzeigen"),
                    pd("glassEffects",   "Glanzstreifen auf der Scheibe"),
                    pd("dripEnabled",    "Schmelztropfen beim Auftauen"),
                    pd("textVisible",    "Beschriftung auf dem Eis anzeigen"),
                    pd("snowflakeVisible", "Schneeflocke über der Beschriftung"),
                    pd("autoFreeze",     "Friert ein, sobald das Panel angezeigt wird"),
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
