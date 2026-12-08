package com.dan.ftidalgauge;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * Palette-Beschreibung fuer {@link FTidalGauge}.
 *
 * <p>Das Icon wird programmatisch gemalt (Tuerkis&rarr;Wein-Gradient, Glasrand,
 * Tidenkurve mit Hochwasserpunkt) &mdash; keine externen Bilddateien.</p>
 *
 * @author com.dan
 */
public class FTidalGaugeBeanInfo extends SimpleBeanInfo {

    private static final Color GLASS_TOP    = new Color(0x00, 0xB5, 0xAD);
    private static final Color GLASS_BOTTOM = new Color(0x8B, 0x00, 0x24);
    private static final Color RIM          = new Color(140, 200, 255, 190);
    private static final Color CURVE        = new Color(0xCF, 0xF4, 0xF8);

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FTidalGauge.class);
        bd.setDisplayName("FTidalGauge");
        bd.setShortDescription("Gezeitenpegel mit harmonischer Tidenkurve, "
                + "Pegelhaus, Messlatte und Sturmflut-Schwellen");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                describe("model",            "Datenmodell mit den harmonischen Konstanten"),
                describe("viewMode",         "Pegelhaus, Kurve oder beides"),
                describe("viewSpanHours",    "Breite des sichtbaren Zeitfensters in Stunden"),
                describe("sceneRatio",       "Breitenanteil der Pegelhaus-Szene (0.2 - 0.7)"),
                describe("animated",         "Wellen-, Glow- und Einblendanimation"),
                describe("live",             "Zeit laeuft selbstaendig weiter"),
                describe("timeLapseFactor",  "Zeitraffer (1.0 = Echtzeit)"),
                describe("animationSpeed",   "Einschwinggeschwindigkeit 0.02 - 0.9"),
                describe("showGrid",         "Raster im Diagramm"),
                describe("showEvents",       "Hoch-/Niedrigwasser-Marken"),
                describe("showThresholds",   "Sturmflut-Schwellen als leuchtende Linien"),
                describe("showGrowth",       "Muschel- und Algenbewuchs am Pfahl"),
                describe("showHistoricMark", "Historische Hoechstmarke"),
                describe("showTooltip",      "Glas-Overlay beim Ueberfahren"),
                describe("showLegend",       "Legende in der Kopfzeile"),
                describe("forecastFromNow",  "Vorhersagegrenze folgt dem aktuellen Zeitpunkt"),
                describe("curveColor",       "Farbe der gemessenen Tidenkurve"),
                describe("forecastColor",    "Farbe des Vorhersagebereichs"),
                describe("highWaterColor",   "Farbe der Hochwassermarken"),
                describe("lowWaterColor",    "Farbe der Niedrigwassermarken"),
                describe("historicColor",    "Farbe der historischen Hoechstmarke"),
                describe("waterColorTop",    "Wasserfarbe an der Oberflaeche"),
                describe("waterColorBottom", "Wasserfarbe in der Tiefe"),
                describe("foamColor",        "Farbe der Schaumkrone"),
                describe("houseWallColor",   "Wandfarbe des Pegelhauses"),
                describe("houseRoofColor",   "Dachfarbe des Pegelhauses"),
                describe("houseWindowColor", "Fensterlicht des Pegelhauses"),
                describe("pileColor",        "Farbe der Pfaehle"),
                describe("staffLightColor",  "Heller Dezimeterblock der Messlatte"),
                describe("staffDarkColor",   "Dunkler Dezimeterblock der Messlatte"),
                describe("algaeColor",       "Algenfarbe"),
                describe("barnacleColor",    "Muschelfarbe"),
                describe("arc",              "Eckenradius der Glasflaechen")
            };
        } catch (IntrospectionException ex) {
            return super.getPropertyDescriptors();
        }
    }

    private PropertyDescriptor describe(String name, String desc) throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FTidalGauge.class);
        pd.setShortDescription(desc);
        return pd;
    }

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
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
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float pad = size * 0.06f;
            float w = size - 2 * pad;
            float r = size * 0.22f;
            RoundRectangle2D.Float body = new RoundRectangle2D.Float(pad, pad, w, w, r, r);

            // Glaskoerper: Tuerkis -> Weinrot
            g.setPaint(new GradientPaint(0, pad, GLASS_TOP, 0, size - pad, GLASS_BOTTOM));
            g.fill(body);

            // Wasserflaeche in der unteren Haelfte
            float waterTop = pad + w * 0.56f;
            g.setClip(body);
            g.setPaint(new GradientPaint(0, waterTop, new Color(0x1E, 0x7C, 0x8C, 235),
                    0, size, new Color(0x07, 0x22, 0x2E, 255)));
            g.fillRect(0, (int) waterTop, size, size);
            g.setClip(null);

            // Messlatte am linken Drittel
            float sx = pad + w * 0.24f;
            float sw = Math.max(1.6f, size * 0.09f);
            g.setPaint(new Color(0xEC, 0xF3, 0xF7));
            g.fill(new RoundRectangle2D.Float(sx, pad + w * 0.20f, sw, w * 0.72f, 1.5f, 1.5f));
            g.setPaint(GLASS_BOTTOM);
            int blocks = size >= 32 ? 4 : 3;
            for (int i = 0; i < blocks; i++) {
                float by = pad + w * 0.24f + i * (w * 0.72f / (blocks * 2f - 0.5f)) * 2f;
                g.fill(new RoundRectangle2D.Float(sx, by, sw, w * 0.07f, 1f, 1f));
            }

            // Tidenkurve
            GeneralPath curve = new GeneralPath(Path2D.WIND_NON_ZERO);
            float y0 = pad + w * 0.52f;
            float amp = w * 0.20f;
            curve.moveTo(pad + w * 0.10f, y0 + amp * 0.7f);
            curve.curveTo(pad + w * 0.32f, y0 - amp,
                          pad + w * 0.52f, y0 - amp,
                          pad + w * 0.68f, y0 + amp * 0.55f);
            curve.curveTo(pad + w * 0.80f, y0 + amp * 1.2f,
                          pad + w * 0.88f, y0 - amp * 0.4f,
                          pad + w * 0.94f, y0 - amp * 0.6f);
            g.setStroke(new BasicStroke(Math.max(1.2f, size * 0.075f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setPaint(new Color(255, 255, 255, 70));
            g.draw(curve);
            g.setStroke(new BasicStroke(Math.max(1f, size * 0.045f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setPaint(CURVE);
            g.draw(curve);

            // Hochwasserpunkt
            float dr = Math.max(1.2f, size * 0.075f);
            g.setPaint(new Color(0x6D, 0xE8, 0xE0));
            g.fill(new Ellipse2D.Float(pad + w * 0.42f - dr, y0 - amp * 0.86f - dr, dr * 2, dr * 2));

            // Glasrand + Shine
            g.setStroke(new BasicStroke(Math.max(1f, size * 0.05f)));
            g.setPaint(RIM);
            g.draw(body);
            g.setClip(body);
            g.setPaint(new GradientPaint(0, pad, new Color(255, 255, 255, 105),
                    0, pad + w * 0.42f, new Color(255, 255, 255, 0)));
            g.fill(body);
            g.setClip(null);
        } finally {
            g.dispose();
        }
        return img;
    }
}
