package com.dan.fdatastream;

import com.dan.fbadge.FBadgeStatus;
import com.dan.ficons.FIcon;
import com.dan.fstyle.FColors;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.SwingConstants;

/**
 * Standard-Renderer für alle {@link FLaneType}s im F-Stil.
 *
 * <p>Zustandslos und damit gefahrlos zwischen mehreren {@link FDataStream}s
 * teilbar — sämtlicher Animationszustand kommt über {@link FCellContext}.</p>
 *
 * @author com.dan
 */
public class FDefaultCapsuleRenderer implements FCapsuleRenderer {

    /** Höhe der Liquid-Säule in px. */
    private int barHeight = 7;
    /** Breite des Zahlenfelds neben der Säule. */
    private int barValueWidth = 54;

    public FDefaultCapsuleRenderer() { }

    public int getBarHeight() { return barHeight; }
    public void setBarHeight(int barHeight) { this.barHeight = Math.max(3, barHeight); }

    public int getBarValueWidth() { return barValueWidth; }
    public void setBarValueWidth(int w) { this.barValueWidth = Math.max(0, w); }

    // ------------------------------------------------------------- paint

    @Override
    public void paintCell(Graphics2D g2, FDataStream owner, FLane lane, Object value,
                          int x, int y, int w, int h, FCellContext ctx) {
        if (w <= 2 || h <= 2) return;
        switch (lane.getType()) {
            case LIQUID_BAR: paintLiquidBar(g2, lane, value, x, y, w, h, ctx); break;
            case SPARKLINE:  paintSparkline(g2, lane, value, x, y, w, h, ctx); break;
            case BADGE:      paintBadge(g2, lane, value, x, y, w, h, ctx);     break;
            case ICON:       paintIcon(g2, value, x, y, w, h, ctx);            break;
            case NUMBER:
            case TEXT:
            default:         paintText(g2, lane, value, x, y, w, h, ctx);      break;
        }
    }

    // -------------------------------------------------------------- Text

    protected void paintText(Graphics2D g2, FLane lane, Object value,
                             int x, int y, int w, int h, FCellContext ctx) {
        String s = lane.format(value);
        if (s.isEmpty()) return;

        g2.setFont(ctx.font);
        FontMetrics fm = g2.getFontMetrics();
        String clipped = clip(s, fm, w);
        int tw = fm.stringWidth(clipped);
        int tx = alignX(lane.getAlignment(), x, w, tw);
        int ty = y + (h + fm.getAscent() - fm.getDescent()) / 2;

        Color base = ctx.selected ? ctx.text : FColors.blend(ctx.muted, ctx.text, 0.55f);
        Color c = FColors.blend(base, ctx.text, (float) ctx.hover);
        if (ctx.pulse > 0.01d) {
            c = FColors.blend(c, ctx.primary, (float) ctx.pulse);
        }
        g2.setColor(alpha(c, ctx.appear));
        g2.drawString(clipped, tx, ty);
    }

    // ------------------------------------------------------- Liquid-Säule

    protected void paintLiquidBar(Graphics2D g2, FLane lane, Object value,
                                  int x, int y, int w, int h, FCellContext ctx) {
        boolean showValue = lane.isShowBarValue() && w > barValueWidth + 40;
        int valW  = showValue ? barValueWidth : 0;
        int trackW = Math.max(8, w - valW - (showValue ? 8 : 0));
        int bh = Math.min(barHeight, h - 2);
        int by = y + (h - bh) / 2;

        // Track
        RoundRectangle2D track = new RoundRectangle2D.Float(x, by, trackW, bh, bh, bh);
        g2.setColor(alpha(FColors.withAlpha(ctx.muted, 55), ctx.appear));
        g2.fill(track);

        // Füllung
        double f = ctx.fill;
        int fillW = (int) Math.round(trackW * f);
        if (fillW > 2) {
            Color barTop = (lane.getBarColor() != null) ? lane.getBarColor() : ctx.primary;
            Color barBot = FColors.darken(barTop, 0.28f);
            java.awt.Shape oldClip = g2.getClip();
            g2.clip(track);
            g2.setPaint(new GradientPaint(x, by, alpha(barTop, ctx.appear),
                                          x, by + bh, alpha(barBot, ctx.appear)));
            g2.fillRoundRect(x, by, fillW, bh, bh, bh);

            // Wellenkamm an der Füllkante
            double amp = 1.2d + 0.9d * ctx.hover;
            GeneralPath crest = new GeneralPath(Path2D.WIND_NON_ZERO);
            crest.moveTo(x + fillW - 14, by - 1);
            for (int i = 0; i <= 14; i++) {
                double px = x + fillW - 14 + i;
                double py = by + 0.5d + Math.sin(ctx.wavePhase + i * 0.6d) * amp;
                crest.lineTo(px, py);
            }
            g2.setStroke(new BasicStroke(1.1f));
            g2.setColor(alpha(FColors.lighten(barTop, 0.45f), ctx.appear * 0.85d));
            g2.draw(crest);

            // Glanz oben
            g2.setColor(alpha(new Color(255, 255, 255, 60), ctx.appear));
            g2.fillRoundRect(x + 1, by + 1, Math.max(0, fillW - 2), Math.max(1, bh / 3), bh, bh);
            g2.setClip(oldClip);

            // Puls-Leuchten am Kopf der Säule
            if (ctx.pulse > 0.01d) {
                double r = 5d + 7d * ctx.pulse;
                g2.setColor(FColors.withAlpha(barTop, (float) (0.45d * ctx.pulse)));
                g2.fill(new Ellipse2D.Double(x + fillW - r, by + bh / 2d - r, r * 2, r * 2));
            }
        }

        // Zahlenwert
        if (showValue) {
            g2.setFont(ctx.font);
            FontMetrics fm = g2.getFontMetrics();
            String s = lane.format(value);
            int tw = fm.stringWidth(s);
            int tx = x + w - tw;
            int ty = y + (h + fm.getAscent() - fm.getDescent()) / 2;
            Color barTop = (lane.getBarColor() != null) ? lane.getBarColor() : ctx.primary;
            Color c = FColors.blend(FColors.blend(ctx.muted, ctx.text, 0.6f),
                                    FColors.lighten(barTop, 0.35f), (float) (0.35d + 0.5d * ctx.hover));
            g2.setColor(alpha(c, ctx.appear));
            g2.drawString(s, tx, ty);
        }
    }

    // --------------------------------------------------------- Sparkline

    protected void paintSparkline(Graphics2D g2, FLane lane, Object value,
                                  int x, int y, int w, int h, FCellContext ctx) {
        double[] data = toSeries(value);
        if (data == null || data.length < 2) return;

        double min = data[0], max = data[0];
        for (int i = 1; i < data.length; i++) {
            if (data[i] < min) min = data[i];
            if (data[i] > max) max = data[i];
        }
        double span = (max - min);
        if (span <= 0d) span = 1d;

        int pad = 3;
        int gy = y + pad;
        int gh = Math.max(4, h - pad * 2);
        double reveal = 0.15d + 0.85d * ctx.appear;
        int n = Math.max(2, (int) Math.round(data.length * reveal));

        GeneralPath line = new GeneralPath(Path2D.WIND_NON_ZERO);
        GeneralPath area = new GeneralPath(Path2D.WIND_NON_ZERO);
        double lastX = x, lastY = gy;
        for (int i = 0; i < n; i++) {
            double px = x + (w - 1d) * (i / (double) (data.length - 1));
            double py = gy + gh - ((data[i] - min) / span) * gh;
            if (i == 0) {
                line.moveTo(px, py);
                area.moveTo(px, gy + gh);
                area.lineTo(px, py);
            } else {
                line.lineTo(px, py);
                area.lineTo(px, py);
            }
            lastX = px;
            lastY = py;
        }
        area.lineTo(lastX, gy + gh);
        area.closePath();

        Color c = (lane.getBarColor() != null) ? lane.getBarColor() : ctx.primary;
        g2.setColor(FColors.withAlpha(c, (float) (0.14d + 0.10d * ctx.hover)));
        g2.fill(area);
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(alpha(FColors.lighten(c, 0.25f), ctx.appear));
        g2.draw(line);

        // Kopfpunkt mit Halo
        double r = 2.2d + 1.6d * ctx.hover + 2.5d * ctx.pulse;
        g2.setColor(FColors.withAlpha(c, (float) (0.30d + 0.35d * ctx.hover)));
        g2.fill(new Ellipse2D.Double(lastX - r * 2, lastY - r * 2, r * 4, r * 4));
        g2.setColor(alpha(FColors.lighten(c, 0.5f), ctx.appear));
        g2.fill(new Ellipse2D.Double(lastX - r, lastY - r, r * 2, r * 2));
    }

    // ------------------------------------------------------------- Badge

    protected void paintBadge(Graphics2D g2, FLane lane, Object value,
                              int x, int y, int w, int h, FCellContext ctx) {
        if (value == null) return;
        Color c = badgeColor(value, ctx);
        String s = badgeText(value);

        g2.setFont(ctx.smallFont);
        FontMetrics fm = g2.getFontMetrics();
        int padX = 8;
        int bw = Math.min(w, fm.stringWidth(s) + padX * 2 + 12);
        int bh = Math.min(h - 2, fm.getHeight() + 4);
        int bx = alignX(lane.getAlignment(), x, w, bw);
        int by = y + (h - bh) / 2;

        g2.setColor(FColors.withAlpha(c, (float) (0.16d + 0.14d * ctx.hover) * (float) ctx.appear));
        g2.fillRoundRect(bx, by, bw, bh, bh, bh);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(FColors.withAlpha(c, (float) (0.55d * ctx.appear)));
        g2.drawRoundRect(bx, by, bw - 1, bh - 1, bh, bh);

        double dr = 3d;
        double dcx = bx + padX - 1;
        double dcy = by + bh / 2d;
        if (ctx.pulse > 0.01d) {
            g2.setColor(FColors.withAlpha(c, (float) (0.4d * ctx.pulse)));
            double gr = dr + 6d * ctx.pulse;
            g2.fill(new Ellipse2D.Double(dcx - gr, dcy - gr, gr * 2, gr * 2));
        }
        g2.setColor(alpha(c, ctx.appear));
        g2.fill(new Ellipse2D.Double(dcx - dr, dcy - dr, dr * 2, dr * 2));

        String clipped = clip(s, fm, bw - padX * 2 - 8);
        g2.setColor(alpha(FColors.lighten(c, 0.35f), ctx.appear));
        g2.drawString(clipped, (int) (dcx + dr + 5),
                by + (bh + fm.getAscent() - fm.getDescent()) / 2);
    }

    // -------------------------------------------------------------- Icon

    protected void paintIcon(Graphics2D g2, Object value,
                             int x, int y, int w, int h, FCellContext ctx) {
        if (!(value instanceof FIcon)) return;
        int dim = Math.max(8, Math.min(Math.min(w, h) - 2, 20));
        double scale = 1d + 0.10d * ctx.hover;
        int ix = x + (w - dim) / 2;
        int iy = y + (h - dim) / 2;

        Graphics2D gi = (Graphics2D) g2.create();
        gi.translate(ix + dim / 2d, iy + dim / 2d);
        gi.scale(scale, scale);
        gi.translate(-dim / 2d, -dim / 2d);
        ((FIcon) value).paintGlyph(gi, dim);
        gi.dispose();
    }

    // ------------------------------------------------------------ Helfer

    /** Statusfarbe eines Badge-Werts. */
    public static Color badgeColor(Object value, FCellContext ctx) {
        if (value instanceof FBadgeStatus) return ((FBadgeStatus) value).getColor();
        if (value instanceof Color)        return (Color) value;
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue() ? new Color(0x00, 0xC8, 0x53)
                                                    : new Color(0x6B, 0x72, 0x80);
        }
        String s = String.valueOf(value).toLowerCase();
        if (s.contains("ok") || s.contains("grün") || s.contains("aktiv")
                || s.contains("online") || s.contains("fertig")) return new Color(0x00, 0xC8, 0x53);
        if (s.contains("warn") || s.contains("prüf") || s.contains("gelb")
                || s.contains("offen")) return new Color(0xFF, 0xB3, 0x00);
        if (s.contains("fehler") || s.contains("error") || s.contains("kritisch")
                || s.contains("rot")) return new Color(0xE5, 0x39, 0x35);
        if (ctx != null && ctx.primary != null) return ctx.primary;
        return new Color(0x00, 0xB5, 0xAD);
    }

    /** Anzeigetext eines Badge-Werts. */
    public static String badgeText(Object value) {
        if (value instanceof FBadgeStatus) return ((FBadgeStatus) value).getLabel();
        if (value instanceof Boolean)      return ((Boolean) value).booleanValue() ? "Ja" : "Nein";
        return String.valueOf(value);
    }

    /** Wandelt diverse Eingaben in eine Zahlenreihe für Sparklines. */
    public static double[] toSeries(Object value) {
        if (value == null) return null;
        if (value instanceof double[]) return (double[]) value;
        if (value instanceof float[]) {
            float[] f = (float[]) value;
            double[] d = new double[f.length];
            for (int i = 0; i < f.length; i++) d[i] = f[i];
            return d;
        }
        if (value instanceof int[]) {
            int[] f = (int[]) value;
            double[] d = new double[f.length];
            for (int i = 0; i < f.length; i++) d[i] = f[i];
            return d;
        }
        if (value instanceof List) {
            List<?> l = (List<?>) value;
            double[] d = new double[l.size()];
            for (int i = 0; i < d.length; i++) d[i] = FLane.toDouble(l.get(i));
            return d;
        }
        if (value instanceof String) {
            String[] parts = ((String) value).split("[;,\\s]+");
            if (parts.length < 2) return null;
            double[] d = new double[parts.length];
            for (int i = 0; i < parts.length; i++) d[i] = FLane.toDouble(parts[i]);
            return d;
        }
        return null;
    }

    /** Kürzt {@code s} mit Ellipse auf {@code maxW} Pixel. */
    public static String clip(String s, FontMetrics fm, int maxW) {
        if (s == null) return "";
        if (maxW <= 0) return "";
        if (fm.stringWidth(s) <= maxW) return s;
        String ell = "…";
        int ew = fm.stringWidth(ell);
        int end = s.length();
        while (end > 0 && fm.stringWidth(s.substring(0, end)) + ew > maxW) end--;
        return (end <= 0) ? ell : s.substring(0, end) + ell;
    }

    private static int alignX(int alignment, int x, int w, int contentW) {
        if (alignment == SwingConstants.RIGHT)  return x + Math.max(0, w - contentW);
        if (alignment == SwingConstants.CENTER) return x + Math.max(0, (w - contentW) / 2);
        return x;
    }

    private static Color alpha(Color c, double f) {
        if (c == null) return new Color(0, 0, 0, 0);
        if (f >= 0.999d) return c;
        int a = (int) Math.round(c.getAlpha() * Math.max(0d, Math.min(1d, f)));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }
}
