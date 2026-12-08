package com.dan.fmolecule;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * BeanInfo fuer die NetBeans-Palette: Icons werden vollstaendig gemalt
 * (kein PNG-Asset), die wichtigsten Properties bekommen deutsche Anzeigenamen.
 *
 * @author com.dan
 */
public class FMoleculeMenuBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        switch (iconKind) {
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

    /** Kern mit drei Atomen an Bindungen &mdash; in beiden Groessen gemalt. */
    private Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            FIconPaint.hints(g2);
            double c = dim / 2.0;
            double nr = dim * 0.17;
            double orbit = dim * 0.33;
            double ar = dim * 0.105;

            double[] angles = {-Math.PI / 2, Math.PI / 6, Math.PI * 5 / 6};

            g2.setStroke(new BasicStroke(Math.max(1f, dim * 0.055f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(FIconPaint.TURQUOISE.getRed(), FIconPaint.TURQUOISE.getGreen(),
                    FIconPaint.TURQUOISE.getBlue(), 190));
            for (int i = 0; i < angles.length; i++) {
                double ax = c + Math.cos(angles[i]) * orbit;
                double ay = c + Math.sin(angles[i]) * orbit;
                g2.draw(new Line2D.Double(
                        c + Math.cos(angles[i]) * nr, c + Math.sin(angles[i]) * nr,
                        ax - Math.cos(angles[i]) * ar, ay - Math.sin(angles[i]) * ar));
            }

            for (int i = 0; i < angles.length; i++) {
                double ax = c + Math.cos(angles[i]) * orbit;
                double ay = c + Math.sin(angles[i]) * orbit;
                Ellipse2D atom = new Ellipse2D.Double(ax - ar, ay - ar, ar * 2, ar * 2);
                g2.setPaint(FIconPaint.liquid((float) (ax - ar), (float) (ay - ar),
                        (float) (ar * 2), (float) (ar * 2)));
                g2.fill(atom);
                FIconPaint.rim(g2, atom, Math.max(0.8f, dim * 0.035f));
            }

            Ellipse2D nucleus = new Ellipse2D.Double(c - nr, c - nr, nr * 2, nr * 2);
            g2.setPaint(FIconPaint.liquid((float) (c - nr), (float) (c - nr),
                    (float) (nr * 2), (float) (nr * 2)));
            g2.fill(nucleus);
            if (dim >= 32) {
                java.awt.Shape oldClip = g2.getClip();
                g2.clip(nucleus);
                FIconPaint.shine(g2, (float) (c - nr), (float) (c - nr), (float) (nr * 2), (float) (nr * 2));
                g2.setClip(oldClip);
            }
            FIconPaint.rim(g2, nucleus, Math.max(1f, dim * 0.045f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        add(list, "shellLayout", "Anordnung", "Verteilung der Atome um den Kern");
        add(list, "open", "Aufgeklappt", "Atome ausgefahren oder im Kern geparkt");
        add(list, "radius", "Bahnradius", "Abstand der Atome vom Kern in Pixel");
        add(list, "atomSize", "Atomgröße", "Durchmesser eines Atoms in Pixel");
        add(list, "nucleusSize", "Kerngröße", "Durchmesser des Kerns in Pixel");
        add(list, "startAngleDeg", "Startwinkel", "Winkel des ersten Atoms in Grad");
        add(list, "rotationSpeed", "Eigenrotation", "Radiant pro Frame; 0 = keine Rotation");
        add(list, "springStiffness", "Federkonstante", "Härte der Atomfeder");
        add(list, "springDamping", "Dämpfung", "Kleiner = schneller zur Ruhe");
        add(list, "glowEnabled", "Hover-Glow", "Halo um das Atom unter der Maus");
        add(list, "sparksEnabled", "Elektronen-Funken", "Funken laufen über die Bindungen");
        add(list, "bubblesEnabled", "Bläschen", "Aufsteigende Bläschen beim Auslösen");
        add(list, "labelsVisible", "Beschriftung", "Kapsel mit dem Label beim Hover");
        add(list, "badgesVisible", "Badges", "Zähler-Badge am Atom");
        add(list, "animated", "Animiert", "Hauptschalter; aus = sofortige Zustände");
        add(list, "idleAnimated", "Eigenleben", "Rotation und Atmen im Ruhezustand");
        add(list, "dragEnabled", "Kern ziehbar", "Molekül folgt dem Kern mit Trägheit");
        return list.toArray(new PropertyDescriptor[list.size()]);
    }

    private void add(List<PropertyDescriptor> list, String name, String display, String description) {
        try {
            PropertyDescriptor pd = new PropertyDescriptor(name, FMoleculeMenu.class);
            pd.setDisplayName(display);
            pd.setShortDescription(description);
            list.add(pd);
        } catch (IntrospectionException ignore) {
            // Property nicht vorhanden: einfach auslassen, die Palette bleibt nutzbar.
        }
    }
}
