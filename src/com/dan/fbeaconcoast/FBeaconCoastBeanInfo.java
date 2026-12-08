package com.dan.fbeaconcoast;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * BeanInfo f&uuml;r {@link FBeaconCoast}: gemaltes Palette-Icon (16/32) im F-Stil und
 * beschriftete Properties f&uuml;r das NetBeans-Property-Sheet.
 *
 * <p>Das Icon zeigt, worum es geht: ein Turm auf dunkler K&uuml;ste, ein Strahl, der
 * quer hinauszieht, Sterne dar&uuml;ber. Wer es in der Palette sieht, wei&szlig;, was er
 * zieht &mdash; und das ist der einzige Zweck eines Palette-Icons.</p>
 *
 * @author com.dan
 */
public class FBeaconCoastBeanInfo extends SimpleBeanInfo {

    private static final Color NIGHT = new Color(0x08, 0x10, 0x1A);
    private static final Color SKY = new Color(0x1B, 0x2E, 0x42);
    private static final Color SEA = new Color(0x0B, 0x22, 0x38);
    private static final Color LAND = new Color(0x2A, 0x33, 0x3E);
    private static final Color TOWER = new Color(0xE4, 0xEA, 0xEF);
    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float s = size;
            float horizon = s * 0.52f;

            // Nachthimmel
            g2.setPaint(new LinearGradientPaint(
                    new Point2D.Float(0, 0), new Point2D.Float(0, horizon),
                    new float[] { 0f, 1f }, new Color[] { NIGHT, SKY }));
            g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.16f, s * 0.16f));

            // Sterne
            g2.setColor(new Color(255, 255, 255, 150));
            float[][] st = { {0.14f, 0.12f}, {0.32f, 0.24f}, {0.62f, 0.10f}, {0.82f, 0.22f}, {0.48f, 0.06f} };
            for (int i = 0; i < st.length; i++) {
                float r = Math.max(0.5f, s * 0.022f);
                g2.fill(new Ellipse2D.Float(st[i][0] * s - r, st[i][1] * s - r, r * 2, r * 2));
            }

            // See
            g2.setPaint(new GradientPaint(0, horizon, SEA, 0, s, NIGHT));
            g2.fill(new Rectangle2D.Float(0, horizon, s, s - horizon));

            // Kuestenbogen
            GeneralPath coast = new GeneralPath();
            coast.moveTo(-s * 0.05f, horizon + s * 0.20f);
            coast.quadTo(s * 0.5f, horizon - s * 0.08f, s * 1.05f, horizon + s * 0.20f);
            coast.lineTo(s * 1.05f, s);
            coast.lineTo(-s * 0.05f, s);
            coast.closePath();
            g2.setColor(LAND);
            g2.fill(coast);

            // Strahl: zwei Keile vom Feuer nach links und rechts
            float tx = s * 0.44f;
            float ty = horizon - s * 0.16f;
            g2.setColor(new Color(0, 181, 173, 90));
            GeneralPath beam = new GeneralPath();
            beam.moveTo(tx, ty);
            beam.lineTo(-s * 0.1f, ty - s * 0.10f);
            beam.lineTo(-s * 0.1f, ty + s * 0.14f);
            beam.closePath();
            g2.fill(beam);
            GeneralPath beam2 = new GeneralPath();
            beam2.moveTo(tx, ty);
            beam2.lineTo(s * 1.1f, ty + s * 0.02f);
            beam2.lineTo(s * 1.1f, ty + s * 0.20f);
            beam2.closePath();
            g2.setColor(new Color(0, 181, 173, 55));
            g2.fill(beam2);

            // Turm
            GeneralPath tower = new GeneralPath();
            tower.moveTo(tx - s * 0.085f, horizon + s * 0.26f);
            tower.lineTo(tx - s * 0.055f, ty + s * 0.02f);
            tower.lineTo(tx + s * 0.055f, ty + s * 0.02f);
            tower.lineTo(tx + s * 0.085f, horizon + s * 0.26f);
            tower.closePath();
            g2.setColor(TOWER);
            g2.fill(tower);

            // Signalband in Weinrot
            g2.setColor(WINE);
            g2.fill(new Rectangle2D.Float(tx - s * 0.075f, horizon + s * 0.09f, s * 0.15f, s * 0.055f));

            // Laterne mit Halo
            float lr = Math.max(0.9f, s * 0.062f);
            float halo = lr * 3.4f;
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(tx, ty), halo,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(0, 181, 173, 170), new Color(0, 181, 173, 0) }));
            g2.fill(new Ellipse2D.Float(tx - halo, ty - halo, halo * 2, halo * 2));
            g2.setColor(TURQUOISE);
            g2.fill(new Ellipse2D.Float(tx - lr, ty - lr, lr * 2, lr * 2));

            // Glas-Rim
            g2.setStroke(new BasicStroke(Math.max(0.8f, s * 0.045f)));
            g2.setColor(new Color(255, 255, 255, 60));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, s - 1, s - 1, s * 0.15f, s * 0.15f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> pds = new ArrayList<PropertyDescriptor>();
        try {
            add(pds, "yaw", "Kameraschwenk", "Drehung der Kamera um die Bucht in Grad.");
            add(pds, "pitch", "Blickwinkel", "Höhe der Kamera über dem Wasser in Grad (1.5..62).");
            add(pds, "distance", "Kameraabstand", "Abstand zum Buchtmittelpunkt (3..60).");
            add(pds, "autoOrbit", "Auto-Kreisen", "Lässt die Kamera langsam schwenken.");
            add(pds, "autoOrbitSpeed", "Kreisgeschwindigkeit", "Grad pro Sekunde.");

            add(pds, "bayRadius", "Buchtradius", "Abstand der Feuer vom Betrachter.");
            add(pds, "arcDegrees", "Öffnungswinkel", "Wie weit sich die Bucht um den Betrachter legt (30..340).");
            add(pds, "shoreWidth", "Landtiefe", "Tiefe des Landbandes hinter der Uferlinie.");
            add(pds, "crestHeight", "Höhe des Rückens", "Wie hoch das Land hinter der Küste ansteigt.");
            add(pds, "shoreRoughness", "Geländeunruhe", "Verformung der Küste (0..1).");
            add(pds, "shoreRings", "Landauflösung quer", "Unterteilungen quer zum Ufer (3..40).");
            add(pds, "shoreSlices", "Landauflösung längs", "Unterteilungen entlang des Ufers (12..220).");

            add(pds, "waterExtent", "Wasserausdehnung", "Wassernetz als Vielfaches des Buchtradius.");
            add(pds, "horizonReach", "Horizontweite", "Dehnung des Netzrandes bis in den Dunst (1..40).");
            add(pds, "waterResolution", "Wasserauflösung", "Unterteilungen des Wellennetzes pro Kante (8..220).");

            add(pds, "towerScale", "Turmgröße", "Gemeinsamer Größenfaktor aller Türme.");
            add(pds, "towerSlices", "Turmsegmente", "Segmente rundum (8..64).");
            add(pds, "headlandRadius", "Felsgröße", "Radius des Felsens unter jedem Turm.");
            add(pds, "showHeadlands", "Felsen", "Einzelne Felsen unter den Türmen zeigen.");

            add(pds, "slowPeriodSeconds", "Umlauf bei Leerlauf", "Umlaufdauer des Feuers bei Auslastung 0.");
            add(pds, "fastPeriodSeconds", "Umlauf bei Volllast", "Umlaufdauer des Feuers bei Auslastung 1.");
            add(pds, "beamLength", "Strahlreichweite", "Reichweite beim größten Durchsatz im Datensatz.");
            add(pds, "beamHalfAngleDeg", "Strahlbreite", "Halber Öffnungswinkel des Lichtkegels in Grad.");
            add(pds, "beamIntensity", "Strahlstärke", "Helligkeit der Lichtkegel (0..3).");
            add(pds, "beamTiltDeg", "Strahlneigung", "Neigung nach unten in Grad.");
            add(pds, "twinBeam", "Doppeloptik", "Zweiter Strahl gegenüber.");
            add(pds, "beamLayers", "Strahllagen", "Übereinandergelegte Keile; mehr = weicher (1..12).");
            add(pds, "showBeams", "Lichtkegel", "Strahlen überhaupt zeichnen.");
            add(pds, "lampGlow", "Leuchtkraft", "Stärke des Lichtscheins um die Laterne (0..3).");

            add(pds, "moonAzimuth", "Mondrichtung", "Himmelsrichtung des Mondes in Grad.");
            add(pds, "moonElevation", "Mondhöhe", "Grad über dem Horizont.");
            add(pds, "moonIntensity", "Mondstärke", "Helligkeit des Mondlichts (0..5).");
            add(pds, "skyIntensity", "Himmelslicht", "Stärke des Lichts von oben (0..4).");
            add(pds, "rimIntensity", "Gegenlicht", "Stärke des Gegenlichts (0..4).");
            add(pds, "ambientIntensity", "Grundhelligkeit", "Helligkeit unbeleuchteter Flächen (0..1).");

            add(pds, "showStars", "Sterne", "Sternenhimmel über dem Horizont.");
            add(pds, "showHorizon", "Horizont", "Himmelsverlauf, Dunstband und Mondscheibe.");
            add(pds, "showLabels", "Beschriftung", "Namen und Kennung über den Türmen.");
            add(pds, "showTooltip", "Tooltip", "Glas-Popup beim Überfahren eines Feuers.");
            add(pds, "showHud", "Kopfzeile", "Gesamtlage der Bucht am unteren Rand.");

            add(pds, "towerColor", "Turmfarbe", "null = helles Grauweiß.");
            add(pds, "bandColor", "Bandfarbe", "null = Statusfarbe des jeweiligen Feuers.");
            add(pds, "rockColor", "Felsfarbe", "null = dunkles Schiefergrau.");
            add(pds, "waterColor", "Wasserfarbe", "null = aus dem Theme ableiten.");
            add(pds, "horizonColor", "Horizontfarbe", "null = aus dem Theme ableiten.");
            add(pds, "deepColor", "Tiefenfarbe", "null = aus dem Theme ableiten.");
            add(pds, "moonColor", "Mondfarbe", "null = kühles Blauweiß.");

            add(pds, "animated", "Animiert", "Lässt See und Feuer laufen.");
            add(pds, "interactive", "Interaktiv", "Schwenken, Zoomen und Auswahl per Maus.");
            add(pds, "renderScale", "Renderauflösung", "Obergrenze relativ zur Komponentengröße (0.2..1).");
        } catch (IntrospectionException ex) {
            return null; // Introspection uebernimmt
        }
        return pds.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> pds, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FBeaconCoast.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        pds.add(pd);
    }
}
