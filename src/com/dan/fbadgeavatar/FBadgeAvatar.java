package com.dan.fbadgeavatar;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Kompakter Initialen-Avatar mit Status-Punkt (unten rechts) und
 * optionalem numerischem Zähler-Badge (oben rechts). "Laboratory Dark"
 * Glas-Look, Türkis-Weinrot-Gradient als Standardfüllung.
 */
public class FBadgeAvatar extends JComponent {

    private static final Color RING = new Color(140, 200, 255, 160);
    private static final Color BADGE_BG = new Color(0xB3, 0x00, 0x1B);
    private static final Color BADGE_TEXT = Color.WHITE;
    private static final Color STATUS_RING = new Color(0x12, 0x14, 0x1E);

    private String initials = "?";
    private FAvatarShape shape = FAvatarShape.CIRCLE;
    private FAvatarStatus status = FAvatarStatus.NONE;
    private Integer badgeCount = null;
    private int diameter = 40;
    private Color colorTop = new Color(0x00, 0xB5, 0xAD);
    private Color colorBottom = new Color(0x8B, 0x00, 0x24);

    private float hoverProgress = 0f;
    private boolean hovering = false;
    private float pulseAngle = 0f;
    private final Timer timer;

    public FBadgeAvatar() {
        setOpaque(false);
        setPreferredSize(new Dimension(diameter, diameter));

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                boolean moving = false;
                float target = hovering ? 1f : 0f;
                float diff = target - hoverProgress;
                if (Math.abs(diff) > 0.004f) {
                    hoverProgress += diff * 0.22f;
                    moving = true;
                } else {
                    hoverProgress = target;
                }
                if (status == FAvatarStatus.ONLINE) {
                    pulseAngle += 0.07f;
                    if (pulseAngle > Math.PI * 2) {
                        pulseAngle -= (float) (Math.PI * 2);
                    }
                    moving = true;
                }
                repaint();
                if (!moving) {
                    ((Timer) e.getSource()).stop();
                }
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                ensureRunning();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                ensureRunning();
            }
        });
    }

    private void ensureRunning() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    // ---- Bean-Properties ---------------------------------------------

    public String getInitials() {
        return initials;
    }

    public void setInitials(String initials) {
        this.initials = initials == null ? "" : initials.trim();
        repaint();
    }

    public FAvatarShape getShape() {
        return shape;
    }

    public void setShape(FAvatarShape shape) {
        this.shape = shape;
        repaint();
    }

    public FAvatarStatus getStatus() {
        return status;
    }

    public void setStatus(FAvatarStatus status) {
        this.status = status;
        ensureRunning();
        repaint();
    }

    public Integer getBadgeCount() {
        return badgeCount;
    }

    public void setBadgeCount(Integer badgeCount) {
        this.badgeCount = badgeCount;
        repaint();
    }

    public int getDiameter() {
        return diameter;
    }

    public void setDiameter(int diameter) {
        this.diameter = Math.max(16, diameter);
        setPreferredSize(new Dimension(this.diameter, this.diameter));
        revalidate();
        repaint();
    }

    public Color getColorTop() {
        return colorTop;
    }

    public void setColorTop(Color colorTop) {
        this.colorTop = colorTop;
        repaint();
    }

    public Color getColorBottom() {
        return colorBottom;
    }

    public void setColorBottom(Color colorBottom) {
        this.colorBottom = colorBottom;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(diameter, diameter);
    }

    // ---- Painting -------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int d = Math.min(getWidth(), getHeight());
        int x = (getWidth() - d) / 2;
        int y = (getHeight() - d) / 2;

        java.awt.Shape body = buildBodyShape(x, y, d);

        // Schatten
        g2.setColor(new Color(0, 0, 0, 70));
        g2.fill(translate(body, 0, 2));

        // Gradient-Füllung
        GradientPaint grad = new GradientPaint(x, y, colorTop, x, y + d, colorBottom);
        g2.setPaint(grad);
        g2.fill(body);

        // Hover-Glow-Ring
        if (hoverProgress > 0.01f) {
            g2.setColor(new Color(RING.getRed(), RING.getGreen(), RING.getBlue(),
                    (int) (RING.getAlpha() * hoverProgress)));
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(inset(body, x, y, d, -2));
        }

        // Rand
        g2.setColor(RING);
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(body);

        // Initialen
        g2.setColor(Color.WHITE);
        Font f = new Font("Segoe UI", Font.BOLD, Math.max(9, (int) (d * 0.38)));
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        String text = initials.length() > 2 ? initials.substring(0, 2) : initials;
        int tw = fm.stringWidth(text);
        g2.drawString(text, x + (d - tw) / 2f, y + (d + fm.getAscent() - fm.getDescent()) / 2f);

        // Status-Punkt
        if (status != FAvatarStatus.NONE && status.color != null) {
            paintStatusDot(g2, x, y, d);
        }

        // Zähler-Badge
        if (badgeCount != null && badgeCount > 0) {
            paintCountBadge(g2, x, y, d);
        }

        g2.dispose();
    }

    private java.awt.Shape buildBodyShape(int x, int y, int d) {
        if (shape == FAvatarShape.CIRCLE) {
            return new Ellipse2D.Float(x, y, d, d);
        }
        float arc = d * 0.28f;
        return new RoundRectangle2D.Float(x, y, d, d, arc, arc);
    }

    private static java.awt.Shape translate(java.awt.Shape s, int dx, int dy) {
        java.awt.geom.AffineTransform t = java.awt.geom.AffineTransform.getTranslateInstance(dx, dy);
        return t.createTransformedShape(s);
    }

    private java.awt.Shape inset(java.awt.Shape body, int x, int y, int d, int amount) {
        if (shape == FAvatarShape.CIRCLE) {
            return new Ellipse2D.Float(x + amount, y + amount, d - 2 * amount, d - 2 * amount);
        }
        float arc = d * 0.28f;
        return new RoundRectangle2D.Float(x + amount, y + amount, d - 2 * amount, d - 2 * amount, arc, arc);
    }

    private void paintStatusDot(Graphics2D g2, int x, int y, int d) {
        float r = Math.max(6f, d * 0.28f);
        float cx = x + d - r * 0.65f;
        float cy = y + d - r * 0.65f;

        if (status == FAvatarStatus.ONLINE) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(pulseAngle));
            float haloR = r + pulse * r * 0.6f;
            Area halo = new Area(new Ellipse2D.Float(cx - haloR / 2, cy - haloR / 2, haloR, haloR));
            g2.setColor(new Color(status.color.getRed(), status.color.getGreen(), status.color.getBlue(),
                    (int) (90 * (1 - pulse))));
            g2.fill(halo);
        }

        g2.setColor(STATUS_RING);
        g2.fill(new Ellipse2D.Float(cx - r / 2 - 1.5f, cy - r / 2 - 1.5f, r + 3f, r + 3f));
        g2.setColor(status.color);
        g2.fill(new Ellipse2D.Float(cx - r / 2, cy - r / 2, r, r));
    }

    private void paintCountBadge(Graphics2D g2, int x, int y, int d) {
        String text = badgeCount > 9 ? "9+" : String.valueOf(badgeCount);
        Font f = new Font("Segoe UI", Font.BOLD, Math.max(8, (int) (d * 0.26)));
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text);
        float padX = d * 0.10f;
        float bw = Math.max(d * 0.42f, tw + padX * 2);
        float bh = d * 0.42f;
        float bx = x + d - bw * 0.72f;
        float by = y - bh * 0.18f;

        g2.setColor(STATUS_RING);
        g2.fill(new RoundRectangle2D.Float(bx - 1.5f, by - 1.5f, bw + 3f, bh + 3f, bh + 3f, bh + 3f));
        g2.setColor(BADGE_BG);
        g2.fill(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
        g2.setColor(BADGE_TEXT);
        g2.drawString(text, bx + (bw - tw) / 2f, by + (bh + fm.getAscent() - fm.getDescent()) / 2f);
    }
}
