package com.dan.ffilechooser;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.Icon;

/**
 * Die kleinen Symbole des Dateidialogs, alle gemalt: je Dateiart eines für die Liste, Strichsymbole für die Orte
 * und für die Knöpfe der Leiste. Sie werden bei jedem Malen als Vektor gezeichnet und bleiben deshalb auch bei
 * 125 % oder 150 % Anzeigegröße scharf.
 */
final class FFileGlyphs {

    private FFileGlyphs() {
    }

    /** Die Orte der linken Leiste. */
    enum Place {
        HOME, DESKTOP, DOCUMENTS, DOWNLOADS, PICTURES, MUSIC, VIDEOS, COMPUTER, DRIVE, RECENT, FOLDER
    }

    /** Die Knöpfe der Leiste oben. */
    enum Tool {
        BACK, FORWARD, UP, REFRESH, NEW_FOLDER, HIDDEN, PREVIEW
    }

    private static final Color ORDNER_OBEN = new Color(0x35C9C0);
    private static final Color ORDNER_UNTEN = new Color(0x0E8F89);
    private static final Color BLATT = new Color(0xDCE7F0);
    private static final Map<FFileKind, Color> FARBE = new EnumMap<>(FFileKind.class);

    static {
        FARBE.put(FFileKind.IMAGE, new Color(0x45C486));
        FARBE.put(FFileKind.AUDIO, new Color(0xA884E8));
        FARBE.put(FFileKind.VIDEO, new Color(0xE9954A));
        FARBE.put(FFileKind.TEXT, new Color(0x9FB0C0));
        FARBE.put(FFileKind.CODE, new Color(0x2FC4BC));
        FARBE.put(FFileKind.DOCUMENT, new Color(0xE0607E));
        FARBE.put(FFileKind.ARCHIVE, new Color(0xDDB750));
        FARBE.put(FFileKind.DATA, new Color(0x5C9FE3));
        FARBE.put(FFileKind.OTHER, new Color(0x7E8C9A));
    }

    private static final Map<FFileKind, Icon> LISTE = new EnumMap<>(FFileKind.class);

    /** Das Symbol einer Dateiart für die Liste, 16 Pixel. */
    static Icon icon(FFileKind kind) {
        return LISTE.computeIfAbsent(kind, k -> new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.translate(x, y);
                paintKind(g2, k, 16);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 16;
            }

            @Override
            public int getIconHeight() {
                return 16;
            }
        });
    }

    static Color color(FFileKind kind) {
        return FARBE.getOrDefault(kind, FARBE.get(FFileKind.OTHER));
    }

    private static void hints(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    /** Malt das Symbol einer Dateiart in das Feld [0,0 .. s,s]. */
    static void paintKind(Graphics2D g2, FFileKind kind, float s) {
        hints(g2);
        switch (kind) {
            case FOLDER -> {
                Path2D.Float hinten = new Path2D.Float();
                hinten.moveTo(s * 0.06f, s * 0.80f);
                hinten.lineTo(s * 0.06f, s * 0.22f);
                hinten.quadTo(s * 0.06f, s * 0.16f, s * 0.12f, s * 0.16f);
                hinten.lineTo(s * 0.38f, s * 0.16f);
                hinten.lineTo(s * 0.48f, s * 0.28f);
                hinten.lineTo(s * 0.88f, s * 0.28f);
                hinten.quadTo(s * 0.94f, s * 0.28f, s * 0.94f, s * 0.34f);
                hinten.lineTo(s * 0.94f, s * 0.80f);
                hinten.closePath();
                g2.setColor(ORDNER_UNTEN.darker());
                g2.fill(hinten);
                RoundRectangle2D.Float vorn = new RoundRectangle2D.Float(s * 0.06f, s * 0.36f, s * 0.88f, s * 0.48f,
                        s * 0.12f, s * 0.12f);
                g2.setPaint(new GradientPaint(0, s * 0.36f, ORDNER_OBEN, 0, s * 0.84f, ORDNER_UNTEN));
                g2.fill(vorn);
            }
            case DRIVE -> {
                RoundRectangle2D.Float k = new RoundRectangle2D.Float(s * 0.06f, s * 0.30f, s * 0.88f, s * 0.42f,
                        s * 0.14f, s * 0.14f);
                g2.setPaint(new GradientPaint(0, s * 0.30f, new Color(0x8FA3B5), 0, s * 0.72f, new Color(0x56687A)));
                g2.fill(k);
                g2.setColor(new Color(0x12, 0x18, 0x20, 200));
                g2.setStroke(new BasicStroke(Math.max(1f, s * 0.07f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Float(s * 0.18f, s * 0.56f, s * 0.52f, s * 0.56f));
                g2.setColor(ORDNER_OBEN);
                g2.fill(new Ellipse2D.Float(s * 0.72f, s * 0.49f, s * 0.14f, s * 0.14f));
            }
            default -> {
                float l = s * 0.16f;
                float o = s * 0.04f;
                float b = s * 0.68f;
                float h = s * 0.92f;
                float ohr = b * 0.36f;
                Path2D.Float blatt = new Path2D.Float();
                blatt.moveTo(l, o);
                blatt.lineTo(l + b - ohr, o);
                blatt.lineTo(l + b, o + ohr);
                blatt.lineTo(l + b, o + h);
                blatt.lineTo(l, o + h);
                blatt.closePath();
                g2.setColor(BLATT);
                g2.fill(blatt);
                Path2D.Float knick = new Path2D.Float();
                knick.moveTo(l + b - ohr, o);
                knick.lineTo(l + b - ohr, o + ohr);
                knick.lineTo(l + b, o + ohr);
                knick.closePath();
                g2.setColor(new Color(0x9A, 0xAA, 0xB8));
                g2.fill(knick);
                // das Band unten trägt die Farbe der Art
                g2.setColor(color(kind));
                g2.fill(new Rectangle2D.Float(l, o + h * 0.58f, b, h * 0.42f));
            }
        }
    }

    private static BasicStroke strich(float s) {
        return new BasicStroke(Math.max(1.2f, s * 0.085f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    /** Malt das Strichsymbol eines Orts in das Feld [x,y .. x+s,y+s]. */
    static void paintPlace(Graphics2D g, Place p, float x, float y, float s, Color farbe) {
        Graphics2D g2 = (Graphics2D) g.create();
        hints(g2);
        g2.translate(x, y);
        g2.setColor(farbe);
        g2.setStroke(strich(s));
        switch (p) {
            case HOME -> {
                Path2D.Float h = new Path2D.Float();
                h.moveTo(s * 0.10f, s * 0.50f);
                h.lineTo(s * 0.50f, s * 0.14f);
                h.lineTo(s * 0.90f, s * 0.50f);
                g2.draw(h);
                Path2D.Float w = new Path2D.Float();
                w.moveTo(s * 0.22f, s * 0.44f);
                w.lineTo(s * 0.22f, s * 0.86f);
                w.lineTo(s * 0.78f, s * 0.86f);
                w.lineTo(s * 0.78f, s * 0.44f);
                g2.draw(w);
            }
            case DESKTOP, COMPUTER -> {
                g2.draw(new RoundRectangle2D.Float(s * 0.10f, s * 0.16f, s * 0.80f, s * 0.52f, s * 0.10f, s * 0.10f));
                g2.draw(new Line2D.Float(s * 0.50f, s * 0.68f, s * 0.50f, s * 0.84f));
                g2.draw(new Line2D.Float(s * 0.30f, s * 0.86f, s * 0.70f, s * 0.86f));
                if (p == Place.COMPUTER) {
                    g2.fill(new Ellipse2D.Float(s * 0.44f, s * 0.36f, s * 0.12f, s * 0.12f));
                }
            }
            case DOCUMENTS -> {
                Path2D.Float b = new Path2D.Float();
                b.moveTo(s * 0.22f, s * 0.10f);
                b.lineTo(s * 0.58f, s * 0.10f);
                b.lineTo(s * 0.78f, s * 0.30f);
                b.lineTo(s * 0.78f, s * 0.90f);
                b.lineTo(s * 0.22f, s * 0.90f);
                b.closePath();
                g2.draw(b);
                g2.draw(new Line2D.Float(s * 0.36f, s * 0.52f, s * 0.64f, s * 0.52f));
                g2.draw(new Line2D.Float(s * 0.36f, s * 0.70f, s * 0.64f, s * 0.70f));
            }
            case DOWNLOADS -> {
                g2.draw(new Line2D.Float(s * 0.50f, s * 0.12f, s * 0.50f, s * 0.62f));
                Path2D.Float k = new Path2D.Float();
                k.moveTo(s * 0.28f, s * 0.42f);
                k.lineTo(s * 0.50f, s * 0.64f);
                k.lineTo(s * 0.72f, s * 0.42f);
                g2.draw(k);
                g2.draw(new Line2D.Float(s * 0.16f, s * 0.86f, s * 0.84f, s * 0.86f));
            }
            case PICTURES -> {
                g2.draw(new RoundRectangle2D.Float(s * 0.10f, s * 0.18f, s * 0.80f, s * 0.64f, s * 0.10f, s * 0.10f));
                Path2D.Float b = new Path2D.Float();
                b.moveTo(s * 0.18f, s * 0.72f);
                b.lineTo(s * 0.40f, s * 0.46f);
                b.lineTo(s * 0.56f, s * 0.62f);
                b.lineTo(s * 0.66f, s * 0.52f);
                b.lineTo(s * 0.82f, s * 0.72f);
                g2.draw(b);
                g2.fill(new Ellipse2D.Float(s * 0.62f, s * 0.28f, s * 0.12f, s * 0.12f));
            }
            case MUSIC -> {
                g2.draw(new Line2D.Float(s * 0.40f, s * 0.20f, s * 0.40f, s * 0.72f));
                g2.draw(new Line2D.Float(s * 0.40f, s * 0.20f, s * 0.78f, s * 0.12f));
                g2.draw(new Line2D.Float(s * 0.78f, s * 0.12f, s * 0.78f, s * 0.62f));
                g2.fill(new Ellipse2D.Float(s * 0.20f, s * 0.64f, s * 0.22f, s * 0.18f));
                g2.fill(new Ellipse2D.Float(s * 0.58f, s * 0.54f, s * 0.22f, s * 0.18f));
            }
            case VIDEOS -> {
                g2.draw(new RoundRectangle2D.Float(s * 0.10f, s * 0.20f, s * 0.80f, s * 0.60f, s * 0.10f, s * 0.10f));
                Path2D.Float d = new Path2D.Float();
                d.moveTo(s * 0.42f, s * 0.36f);
                d.lineTo(s * 0.64f, s * 0.50f);
                d.lineTo(s * 0.42f, s * 0.64f);
                d.closePath();
                g2.fill(d);
            }
            case DRIVE -> {
                g2.draw(new RoundRectangle2D.Float(s * 0.10f, s * 0.32f, s * 0.80f, s * 0.38f, s * 0.12f, s * 0.12f));
                g2.fill(new Ellipse2D.Float(s * 0.66f, s * 0.45f, s * 0.12f, s * 0.12f));
                g2.draw(new Line2D.Float(s * 0.24f, s * 0.51f, s * 0.46f, s * 0.51f));
            }
            case RECENT -> {
                g2.draw(new Ellipse2D.Float(s * 0.12f, s * 0.12f, s * 0.76f, s * 0.76f));
                Path2D.Float z = new Path2D.Float();
                z.moveTo(s * 0.50f, s * 0.28f);
                z.lineTo(s * 0.50f, s * 0.52f);
                z.lineTo(s * 0.66f, s * 0.62f);
                g2.draw(z);
            }
            default -> {
                Path2D.Float o = new Path2D.Float();
                o.moveTo(s * 0.10f, s * 0.82f);
                o.lineTo(s * 0.10f, s * 0.20f);
                o.lineTo(s * 0.40f, s * 0.20f);
                o.lineTo(s * 0.50f, s * 0.32f);
                o.lineTo(s * 0.90f, s * 0.32f);
                o.lineTo(s * 0.90f, s * 0.82f);
                o.closePath();
                g2.draw(o);
            }
        }
        g2.dispose();
    }

    /** Malt das Strichsymbol eines Knopfs in das Feld [x,y .. x+s,y+s]. */
    static void paintTool(Graphics2D g, Tool t, float x, float y, float s, Color farbe) {
        Graphics2D g2 = (Graphics2D) g.create();
        hints(g2);
        g2.translate(x, y);
        g2.setColor(farbe);
        g2.setStroke(new BasicStroke(Math.max(1.4f, s * 0.11f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (t) {
            case BACK, FORWARD -> {
                float a = t == Tool.BACK ? s * 0.22f : s * 0.78f;
                float b = t == Tool.BACK ? s * 0.78f : s * 0.22f;
                float k = t == Tool.BACK ? s * 0.50f : s * 0.50f;
                g2.draw(new Line2D.Float(a, s * 0.50f, b, s * 0.50f));
                Path2D.Float p = new Path2D.Float();
                p.moveTo(k, s * 0.22f);
                p.lineTo(a, s * 0.50f);
                p.lineTo(k, s * 0.78f);
                g2.draw(p);
            }
            case UP -> {
                g2.draw(new Line2D.Float(s * 0.50f, s * 0.22f, s * 0.50f, s * 0.80f));
                Path2D.Float p = new Path2D.Float();
                p.moveTo(s * 0.22f, s * 0.50f);
                p.lineTo(s * 0.50f, s * 0.22f);
                p.lineTo(s * 0.78f, s * 0.50f);
                g2.draw(p);
            }
            case REFRESH -> {
                g2.draw(new Arc2D.Float(s * 0.18f, s * 0.18f, s * 0.64f, s * 0.64f, 50, 280, Arc2D.OPEN));
                Path2D.Float p = new Path2D.Float();
                p.moveTo(s * 0.60f, s * 0.14f);
                p.lineTo(s * 0.74f, s * 0.26f);
                p.lineTo(s * 0.58f, s * 0.36f);
                g2.draw(p);
            }
            case NEW_FOLDER -> {
                Path2D.Float o = new Path2D.Float();
                o.moveTo(s * 0.10f, s * 0.80f);
                o.lineTo(s * 0.10f, s * 0.22f);
                o.lineTo(s * 0.38f, s * 0.22f);
                o.lineTo(s * 0.48f, s * 0.34f);
                o.lineTo(s * 0.90f, s * 0.34f);
                o.lineTo(s * 0.90f, s * 0.80f);
                o.closePath();
                g2.draw(o);
                g2.draw(new Line2D.Float(s * 0.50f, s * 0.46f, s * 0.50f, s * 0.68f));
                g2.draw(new Line2D.Float(s * 0.39f, s * 0.57f, s * 0.61f, s * 0.57f));
            }
            case HIDDEN -> {
                Path2D.Float a = new Path2D.Float();
                a.moveTo(s * 0.08f, s * 0.50f);
                a.quadTo(s * 0.50f, s * 0.08f, s * 0.92f, s * 0.50f);
                a.quadTo(s * 0.50f, s * 0.92f, s * 0.08f, s * 0.50f);
                g2.draw(a);
                g2.fill(new Ellipse2D.Float(s * 0.38f, s * 0.38f, s * 0.24f, s * 0.24f));
            }
            case PREVIEW -> {
                g2.draw(new RoundRectangle2D.Float(s * 0.10f, s * 0.18f, s * 0.80f, s * 0.64f, s * 0.12f, s * 0.12f));
                g2.draw(new Line2D.Float(s * 0.60f, s * 0.18f, s * 0.60f, s * 0.82f));
                g2.fill(new Rectangle2D.Float(s * 0.68f, s * 0.30f, s * 0.14f, s * 0.40f));
            }
            default -> {
            }
        }
        g2.dispose();
    }
}
