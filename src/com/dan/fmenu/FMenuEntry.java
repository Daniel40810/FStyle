package com.dan.fmenu;

import java.awt.*;
import java.awt.geom.*;

/**
 * Datenmodell für einen FMenu-Eintrag.
 * Icons werden programmatisch gezeichnet — keine externen Bilddateien nötig.
 */
public class FMenuEntry {

    public enum Type { MENU, SEPARATOR }
    public enum IconShape { CIRCLE, DIAMOND, TRIANGLE, STAR, SQUARE, HEXAGON, NONE }

    private final String label;
    private final Type   type;
    private final IconShape iconShape;

    /** Normaler Eintrag mit Icon-Form */
    public FMenuEntry(String label, IconShape shape) {
        this.label     = label;
        this.type      = Type.MENU;
        this.iconShape = shape;
    }

    /** Trennlinie */
    public FMenuEntry() {
        this.label     = "";
        this.type      = Type.SEPARATOR;
        this.iconShape = IconShape.NONE;
    }

    public String    getLabel()     { return label; }
    public Type      getType()      { return type; }
    public IconShape getIconShape() { return iconShape; }

    /** Malt ein 20×20 Icon passend zur IconShape. */
    public void paintIcon(Graphics2D g2, int x, int y, boolean selected, Color accent) {
        int s = 18;
        int cx = x + s / 2;
        int cy = y + s / 2;
        Color fill   = selected ? Color.WHITE : accent;
        Color border = selected ? new Color(255, 255, 255, 180) : new Color(255, 255, 255, 100);

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setStroke(new BasicStroke(1.5f));

        switch (iconShape) {
            case CIRCLE:
                g2.setColor(fill);
                g2.fillOval(cx - 7, cy - 7, 14, 14);
                g2.setColor(border);
                g2.drawOval(cx - 7, cy - 7, 14, 14);
                break;
            case DIAMOND:
                Path2D.Float d = new Path2D.Float();
                d.moveTo(cx, cy - 8); d.lineTo(cx + 7, cy);
                d.lineTo(cx, cy + 8); d.lineTo(cx - 7, cy); d.closePath();
                g2.setColor(fill); g2.fill(d);
                g2.setColor(border); g2.draw(d);
                break;
            case TRIANGLE:
                Path2D.Float t = new Path2D.Float();
                t.moveTo(cx, cy - 8); t.lineTo(cx + 8, cy + 6);
                t.lineTo(cx - 8, cy + 6); t.closePath();
                g2.setColor(fill); g2.fill(t);
                g2.setColor(border); g2.draw(t);
                break;
            case STAR:
                g2.setColor(fill);
                g2.fill(buildStar(cx, cy, 8, 4, 5));
                g2.setColor(border);
                g2.draw(buildStar(cx, cy, 8, 4, 5));
                break;
            case SQUARE:
                g2.setColor(fill);
                g2.fillRoundRect(cx - 7, cy - 7, 14, 14, 4, 4);
                g2.setColor(border);
                g2.drawRoundRect(cx - 7, cy - 7, 14, 14, 4, 4);
                break;
            case HEXAGON:
                g2.setColor(fill);
                g2.fill(buildHexagon(cx, cy, 8));
                g2.setColor(border);
                g2.draw(buildHexagon(cx, cy, 8));
                break;
            default:
                break;
        }
    }

    private Path2D buildStar(int cx, int cy, int outerR, int innerR, int points) {
        Path2D.Float p = new Path2D.Float();
        for (int i = 0; i < points * 2; i++) {
            double angle = Math.PI / points * i - Math.PI / 2;
            double r = (i % 2 == 0) ? outerR : innerR;
            double px = cx + Math.cos(angle) * r;
            double py = cy + Math.sin(angle) * r;
            if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        p.closePath();
        return p;
    }

    private Path2D buildHexagon(int cx, int cy, int r) {
        Path2D.Float p = new Path2D.Float();
        for (int i = 0; i < 6; i++) {
            double angle = Math.PI / 3 * i - Math.PI / 6;
            double px = cx + Math.cos(angle) * r;
            double py = cy + Math.sin(angle) * r;
            if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        p.closePath();
        return p;
    }
}
