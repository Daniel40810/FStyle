package com.dan.fdatamicroscope;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * BeanInfo fuer {@link FDataMicroscope}: gemaltes Palette-Icon (16/32) im
 * F-Stil und beschriftete Properties fuer das NetBeans-Property-Sheet.
 *
 * <p>Das Icon zeigt den runden Objektiv-Viewport mit Strichplatte und drei
 * verschieden grossen Zellen &mdash; eine davon glaenzend, eine matt, eine
 * unscharf. Kein PNG-Asset, alles gemalt.</p>
 *
 * @author com.dan
 */
public class FDataMicroscopeBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);
    private static final Color AMBER = new Color(0xF2, 0xA6, 0x23);
    private static final Color DARK = new Color(0x0E, 0x14, 0x1C);
    private static final Color AGAR = new Color(0x12, 0x22, 0x26);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            // Gehaeuse
            g2.setColor(DARK);
            g2.fill(new RoundRectangle2D.Float(0, 0, size, size, size * 0.16f, size * 0.16f));

            float d = size * 0.80f;
            float x = (size - d) / 2f;
            float y = (size - d) / 2f;
            float cx = x + d / 2f;
            float cy = y + d / 2f;
            Ellipse2D.Float lens = new Ellipse2D.Float(x, y, d, d);

            // Petrischale im Objektiv
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(cx - d * 0.16f, cy - d * 0.18f), d * 0.78f,
                    new float[] { 0f, 1f },
                    new Color[] { AGAR, new Color(0x06, 0x0C, 0x10) }));
            g2.fill(lens);

            Graphics2D gg = (Graphics2D) g2.create();
            gg.clip(new Area(lens));

            // Unscharfe Zelle hinten (mehrere transparente Ringe statt echtem Blur)
            float ux = cx + d * 0.22f;
            float uy = cy + d * 0.24f;
            float ur = d * 0.15f;
            for (int i = 4; i >= 1; i--) {
                float rr = ur * (1f + i * 0.24f);
                gg.setColor(new Color(WINE.getRed(), WINE.getGreen(), WINE.getBlue(), 26));
                gg.fill(new Ellipse2D.Float(ux - rr, uy - rr, rr * 2, rr * 2));
            }

            // Matte Zelle
            paintCell(gg, cx - d * 0.23f, cy + d * 0.16f, d * 0.13f, AMBER, false, size);

            // Grosse glaenzende Zelle
            paintCell(gg, cx - d * 0.02f, cy - d * 0.13f, d * 0.21f, TURQUOISE, true, size);

            // Strichplatte
            gg.setStroke(new BasicStroke(Math.max(0.6f, size * 0.026f)));
            gg.setColor(new Color(255, 255, 255, 70));
            float gap = d * 0.06f;
            float arm = d * 0.17f;
            gg.draw(new Line2D.Float(cx - gap - arm, cy, cx - gap, cy));
            gg.draw(new Line2D.Float(cx + gap, cy, cx + gap + arm, cy));
            gg.draw(new Line2D.Float(cx, cy - gap - arm, cx, cy - gap));
            gg.draw(new Line2D.Float(cx, cy + gap, cx, cy + gap + arm));

            // Vignette
            gg.setPaint(new RadialGradientPaint(
                    new Point2D.Float(cx, cy), d * 0.5f,
                    new float[] { 0.55f, 1f },
                    new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 150) }));
            gg.fill(lens);
            gg.dispose();

            // Objektivfase
            g2.setStroke(new BasicStroke(Math.max(1f, size * 0.062f)));
            g2.setColor(new Color(TURQUOISE.getRed(), TURQUOISE.getGreen(), TURQUOISE.getBlue(), 210));
            g2.draw(lens);
            g2.setStroke(new BasicStroke(Math.max(0.6f, size * 0.022f)));
            g2.setColor(new Color(255, 255, 255, 110));
            float ri = d * 0.5f - Math.max(1f, size * 0.062f) * 0.5f;
            g2.draw(new Ellipse2D.Float(cx - ri, cy - ri, ri * 2, ri * 2));
        } finally {
            g2.dispose();
        }
        return img;
    }

    /** Kugel mit Phong-artigem Verlauf; {@code glossy} setzt einen engen Glanzpunkt. */
    private static void paintCell(Graphics2D g, float cx, float cy, float r,
                                  Color base, boolean glossy, int size) {
        Color lit = base.brighter();
        Color dark = new Color(
                Math.max(0, (int) (base.getRed() * 0.22f)),
                Math.max(0, (int) (base.getGreen() * 0.22f)),
                Math.max(0, (int) (base.getBlue() * 0.22f)));
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(cx - r * 0.38f, cy - r * 0.40f), r * 1.55f,
                new float[] { 0f, 0.45f, 1f },
                new Color[] { lit, base, dark }));
        g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));

        if (glossy) {
            float hr = r * 0.26f;
            g.setColor(new Color(255, 255, 255, 225));
            g.fill(new Ellipse2D.Float(cx - r * 0.42f - hr, cy - r * 0.46f - hr, hr * 2, hr * 2));
        }
        g.setStroke(new BasicStroke(Math.max(0.5f, size * 0.018f)));
        g.setColor(new Color(255, 255, 255, glossy ? 90 : 45));
        g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> pds = new ArrayList<PropertyDescriptor>();
        try {
            add(pds, "magnification", "Vergroesserung",
                    "Zoomfaktor des Objektivs (0,5..8). Hoehere Werte verringern die Schaerfentiefe.");
            add(pds, "focusPlane", "Fokusebene",
                    "Lage der Schaerfeebene im Medium: -1 = Schalenboden, +1 = Oberflaeche.");
            add(pds, "depthOfField", "Schaerfentiefe",
                    "Dicke des scharfen Bereichs bei Vergroesserung 1 (0,05..2).");
            add(pds, "lensDistortion", "Linsenverzerrung",
                    "Tonnenfoermige Randverzerrung des Objektivs (0 = aus).");
            add(pds, "chromaticAberration", "Farbsaum",
                    "Chromatische Aberration am Bildrand (0 = aus).");
            add(pds, "vignette", "Vignette", "Randabdunklung des Viewports (0..1).");

            add(pds, "ambientIntensity", "Grundhelligkeit", "Helligkeit der unbeleuchteten Seite (0..1).");
            add(pds, "keyLightIntensity", "Key-Light (tuerkis)", "Staerke des tuerkisen Hauptlichts (0..4).");
            add(pds, "fillLightIntensity", "Fill-Light (weinrot)", "Staerke des weinroten Gegenlichts (0..4).");

            add(pds, "minCellRadius", "Zellradius Minimum", "Radius beim kleinsten Messwert, in Schalenradien.");
            add(pds, "maxCellRadius", "Zellradius Maximum", "Radius beim groessten Messwert, in Schalenradien.");
            add(pds, "cellDetail", "Zell-Tessellierung", "Unterteilungen der Zellkugeln (6..48).");
            add(pds, "showShadows", "Kontaktschatten", "Weiche Schatten der Zellen auf dem Schalenboden.");
            add(pds, "divisionAnimationMs", "Teilungsdauer", "Dauer der Zellteilungs-Animation in ms (0 = aus).");

            add(pds, "showGrid", "Gitternetz", "Konzentrische Messringe in der Schale.");
            add(pds, "showSpeckles", "Medienkorn", "Feine Kornstruktur des Naehrmediums.");
            add(pds, "showReticle", "Strichplatte", "Fadenkreuz und Teilung in der Bildmitte.");
            add(pds, "showScaleBar", "Massstab", "Massstabsbalken unten rechts.");
            add(pds, "showFocusIndicator", "Fokusanzeige", "Senkrechter Balken mit Fokusebene und Schaerfentiefe.");

            add(pds, "interactive", "Interaktiv", "Zoomen, Verschieben und Zellauswahl per Maus.");
            add(pds, "showTooltip", "Tooltip", "Glas-Popup beim Ueberfahren einer Zelle.");
            add(pds, "animated", "Animiert", "Hover- und Zellteilungs-Animationen.");
            add(pds, "renderScale", "Renderaufloesung", "Aufloesung relativ zum Viewport (0,25..1).");

            add(pds, "panX", "Verschiebung X", "Verschiebung der Schale entlang X, in Welteinheiten.");
            add(pds, "panY", "Verschiebung Y", "Verschiebung der Schale entlang Y, in Welteinheiten.");

            add(pds, "dishColor", "Schalenfarbe", "Farbe des Schalenbodens; null = aus dem Theme.");
            add(pds, "mediumColor", "Medienfarbe", "Farbe der Medientruebung; null = aus dem Theme.");
            add(pds, "rimColor", "Randfarbe", "Objektivfase und Schalenwand; null = aus dem Theme.");
            add(pds, "gridColor", "Gitterfarbe", "Gitter und Korn; null = aus dem Theme.");
            add(pds, "categoryPalette", "Kategoriepalette", "Farben der Kategorien in Registrierungsreihenfolge.");

            add(pds, "selectedIndex", "Auswahlindex", "Index der ausgewaehlten Zelle oder -1.");
        } catch (IntrospectionException ex) {
            return null; // Introspection uebernimmt
        }
        return pds.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> pds, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FDataMicroscope.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        pds.add(pd);
    }
}
