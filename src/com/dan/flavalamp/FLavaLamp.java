package com.dan.flavalamp;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.*;

/**
 * FLavaLamp — Interactive lava lamp component with metaball physics.
 * <p>
 * Simulates rising and sinking wax blobs inside a glass lamp body using
 * implicit-surface (metaball) rendering for organic blob merging.
 * Mouse hover creates a local heat source that attracts nearby blobs.
 * </p>
 * <p>
 * Part of the F-Style (ReagenzglasBar / Laboratory Dark) component library.
 * </p>
 *
 * @author com.dan
 */
public class FLavaLamp extends JPanel {

    // ── Geometry ──────────────────────────────────────────────────
    private static final int PREF_W = 200;
    private static final int PREF_H = 440;
    private static final float BASE_H_FRAC = 0.10f;
    private static final float CAP_H_FRAC  = 0.08f;

    // ── Metaball rendering ───────────────────────────────────────
    private static final int META_SCALE = 3; // render at 1/3 resolution

    // ── Colors ───────────────────────────────────────────────────
    private Color liquidColorTop    = new Color(0x00, 0xB5, 0xAD, 220);
    private Color liquidColorBottom = new Color(0x8B, 0x00, 0x24, 240);
    private Color liquidAmbient     = new Color(0x30, 0x10, 0x18, 100);
    private Color glassRim          = new Color(140, 200, 255, 150);
    private Color glassBody         = new Color(180, 220, 255, 35);
    private Color glassHighlight    = new Color(255, 255, 255, 110);
    private Color baseMetal         = new Color(0x28, 0x2A, 0x36);
    private Color baseMetalLight   = new Color(0x44, 0x48, 0x5A);
    private Color capMetal          = new Color(0x22, 0x24, 0x30);
    private Color capMetalLight    = new Color(0x3A, 0x3E, 0x50);
    private Color heatGlowColor    = new Color(0xFF, 0x66, 0x00, 80);
    private Color backgroundFill   = new Color(0x12, 0x14, 0x1E, 0);

    // ── Blob physics ─────────────────────────────────────────────
    private int blobCount = 7;
    private float gravity = 0.008f;
    private float heatStrength = 0.035f;
    private float coolStrength = 0.012f;
    private float viscosity = 0.96f;
    private float jitter = 0.15f;
    private float attractionStrength = 0.06f;
    private boolean heatGlowEnabled = true;
    private boolean animated = true;

    // ── Internal state ───────────────────────────────────────────
    private final List<Blob> blobs = new ArrayList<Blob>();
    private final Random rng = new Random();
    private Timer timer;
    private int mouseX = -1, mouseY = -1;
    private boolean mouseInside = false;
    private float heatGlowAlpha = 0f;
    private float heatGlowTarget = 0f;
    private long tickCount = 0;
    private BufferedImage metaBuffer;

    // ── Cached geometry ──────────────────────────────────────────
    private Shape lampBodyShape;
    private Shape lampInnerShape;
    private Rectangle innerBounds;
    private float glassTopY, glassBottomY;

    public FLavaLamp() {
        setOpaque(false);
        setPreferredSize(new Dimension(PREF_W, PREF_H));
        initBlobs();
        initTimer();
        initMouse();
    }

    // ════════════════════════════════════════════════════════════
    //  INIT
    // ════════════════════════════════════════════════════════════

    private void initBlobs() {
        blobs.clear();
        for (int i = 0; i < blobCount; i++) {
            Blob b = new Blob();
            b.x = 0.3f + rng.nextFloat() * 0.4f;   // normalized 0..1
            b.y = rng.nextFloat();
            b.vx = 0;
            b.vy = 0;
            b.radius = 0.06f + rng.nextFloat() * 0.06f;
            b.temperature = rng.nextFloat();
            b.wobblePhase = rng.nextFloat() * (float)(Math.PI * 2);
            b.wobbleSpeed = 0.02f + rng.nextFloat() * 0.03f;
            blobs.add(b);
        }
    }

    private void initTimer() {
        timer = new Timer(16, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                tick();
                repaint();
            }
        });
        timer.setCoalesce(true);
        if (animated) timer.start();
    }

    private void initMouse() {
        addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }
            public void mouseDragged(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }
        });
        addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                mouseInside = true;
                heatGlowTarget = 1f;
                ensureRunning();
            }
            public void mouseExited(MouseEvent e) {
                mouseInside = false;
                heatGlowTarget = 0f;
                mouseX = -1;
                mouseY = -1;
            }
        });
    }

    private void ensureRunning() {
        if (animated && timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    // ════════════════════════════════════════════════════════════
    //  PHYSICS
    // ════════════════════════════════════════════════════════════

    private void tick() {
        tickCount++;
        // heat glow easing
        heatGlowAlpha += (heatGlowTarget - heatGlowAlpha) * 0.12f;

        if (innerBounds == null || innerBounds.width < 10) return;

        for (Blob b : blobs) {
            // Temperature dynamics: hot near bottom, cool near top
            float bottomProximity = 1f - b.y; // 1 at bottom, 0 at top
            float heatForce = bottomProximity > 0.7f ? heatStrength * (bottomProximity - 0.5f) : 0;
            float coolForce = b.y < 0.3f ? -coolStrength * (0.5f - b.y) : 0;

            b.temperature += (bottomProximity > 0.7f ? 0.008f : 0f)
                           + (b.y < 0.3f ? -0.006f : 0f);
            b.temperature = Math.max(0, Math.min(1, b.temperature));

            // Buoyancy based on temperature
            float buoyancy = (b.temperature - 0.5f) * 0.018f;

            b.vy += -buoyancy + gravity * 0.3f + heatForce + coolForce;

            // Random jitter
            b.vx += (rng.nextFloat() - 0.5f) * jitter * 0.01f;
            b.vy += (rng.nextFloat() - 0.5f) * jitter * 0.005f;

            // Mouse attraction
            if (mouseInside && mouseX > 0 && innerBounds != null) {
                float mx = (float)(mouseX - innerBounds.x) / innerBounds.width;
                float my = (float)(mouseY - innerBounds.y) / innerBounds.height;
                mx = Math.max(0, Math.min(1, mx));
                my = Math.max(0, Math.min(1, my));
                float dx = mx - b.x;
                float dy = my - b.y;
                float dist = (float)Math.sqrt(dx * dx + dy * dy);
                if (dist > 0.01f && dist < 0.4f) {
                    float force = attractionStrength * 0.005f / (dist + 0.05f);
                    b.vx += dx * force;
                    b.vy += dy * force;
                    b.temperature = Math.min(1f, b.temperature + 0.003f);
                }
            }

            // Viscosity (damping)
            b.vx *= viscosity;
            b.vy *= viscosity;

            // Clamp velocity
            float maxV = 0.015f;
            b.vx = Math.max(-maxV, Math.min(maxV, b.vx));
            b.vy = Math.max(-maxV, Math.min(maxV, b.vy));

            // Move
            b.x += b.vx;
            b.y += b.vy;

            // Boundary: stay inside lamp contour
            float lampW = lampWidthFraction(b.y);
            float leftEdge = 0.5f - lampW / 2 + b.radius * 0.5f;
            float rightEdge = 0.5f + lampW / 2 - b.radius * 0.5f;
            if (leftEdge >= rightEdge) {
                b.x = 0.5f;
                b.vx = 0;
            } else {
                if (b.x < leftEdge) { b.x = leftEdge; b.vx = Math.abs(b.vx) * 0.3f; }
                if (b.x > rightEdge) { b.x = rightEdge; b.vx = -Math.abs(b.vx) * 0.3f; }
            }
            if (b.y < b.radius) { b.y = b.radius; b.vy = Math.abs(b.vy) * 0.2f; b.temperature *= 0.95f; }
            if (b.y > 1f - b.radius) { b.y = 1f - b.radius; b.vy = -Math.abs(b.vy) * 0.2f; b.temperature = Math.min(1f, b.temperature + 0.05f); }

            // Wobble
            b.wobblePhase += b.wobbleSpeed;
        }

        // Blob-blob soft repulsion
        for (int i = 0; i < blobs.size(); i++) {
            for (int j = i + 1; j < blobs.size(); j++) {
                Blob a = blobs.get(i);
                Blob b = blobs.get(j);
                float dx = a.x - b.x;
                float dy = a.y - b.y;
                float dist = (float)Math.sqrt(dx * dx + dy * dy);
                float minDist = (a.radius + b.radius) * 0.6f;
                if (dist < minDist && dist > 0.001f) {
                    float overlap = (minDist - dist) * 0.3f;
                    float nx = dx / dist;
                    float ny = dy / dist;
                    a.vx += nx * overlap * 0.005f;
                    a.vy += ny * overlap * 0.005f;
                    b.vx -= nx * overlap * 0.005f;
                    b.vy -= ny * overlap * 0.005f;
                }
            }
        }
    }

    /** Returns the fractional width of the lamp interior at normalized y (0=top, 1=bottom). */
    private float lampWidthFraction(float y) {
        // Classic lava lamp shape: narrower at top and bottom, widest at ~55%
        // Using a smooth curve: sin-based bulge
        float waist = 0.55f; // widest point
        float topNarrow = 0.45f;
        float botNarrow = 0.55f;
        float midWidth  = 1.0f;

        if (y < waist) {
            float t = y / waist;
            float smooth = (float)(Math.sin(t * Math.PI * 0.5));
            return topNarrow + (midWidth - topNarrow) * smooth;
        } else {
            float t = (y - waist) / (1f - waist);
            float smooth = (float)(Math.cos(t * Math.PI * 0.5));
            return botNarrow + (midWidth - botNarrow) * smooth;
        }
    }

    // ════════════════════════════════════════════════════════════
    //  PAINTING
    // ════════════════════════════════════════════════════════════

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth(), h = getHeight();
        if (w < 20 || h < 40) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // Compute geometry
        int baseH = (int)(h * BASE_H_FRAC);
        int capH  = (int)(h * CAP_H_FRAC);
        int glassH = h - baseH - capH;
        int centerX = w / 2;
        float lampW = w * 0.55f;

        glassTopY = capH;
        glassBottomY = capH + glassH;

        // Build lamp body path
        buildLampShapes(centerX, lampW, capH, glassH, baseH, w, h);

        // 1. Draw shadow
        drawShadow(g2, w, h);

        // 2. Draw base
        drawBase(g2, centerX, lampW, (int)glassBottomY, baseH, w, h);

        // 3. Draw heat glow from bottom
        if (heatGlowEnabled) {
            drawHeatGlow(g2, centerX, (int)glassBottomY, lampW, glassH);
        }

        // 4. Draw liquid ambient (dark background inside glass)
        Shape oldClip = g2.getClip();
        g2.setClip(lampInnerShape);
        g2.setColor(liquidAmbient);
        g2.fill(lampInnerShape);

        // 5. Render metaballs
        renderMetaballs(g2, centerX, lampW, glassH, capH);
        g2.setClip(oldClip);

        // 6. Draw glass overlay
        drawGlass(g2, centerX, lampW, capH, glassH);

        // 7. Draw cap
        drawCap(g2, centerX, lampW, capH, w);

        // 8. Mouse heat indicator
        if (mouseInside && heatGlowAlpha > 0.02f) {
            drawMouseHeat(g2);
        }

        g2.dispose();
    }

    private void buildLampShapes(int cx, float lampW, int capH, int glassH, int baseH, int w, int h) {
        float halfW = lampW / 2;
        float topHalfW = halfW * 0.45f;
        float midHalfW = halfW;
        float botHalfW = halfW * 0.55f;

        float topY = capH;
        float midY = capH + glassH * 0.55f;
        float botY = capH + glassH;

        // Outer shape
        Path2D.Float outer = new Path2D.Float();
        outer.moveTo(cx - topHalfW, topY);
        // Left side: top → mid → bottom (cubic curves)
        outer.curveTo(
            cx - topHalfW - 4, topY + glassH * 0.2f,
            cx - midHalfW - 2, midY - glassH * 0.25f,
            cx - midHalfW, midY
        );
        outer.curveTo(
            cx - midHalfW + 2, midY + glassH * 0.2f,
            cx - botHalfW - 2, botY - glassH * 0.15f,
            cx - botHalfW, botY
        );
        // Bottom arc
        outer.quadTo(cx, botY + 12, cx + botHalfW, botY);
        // Right side: bottom → mid → top
        outer.curveTo(
            cx + botHalfW + 2, botY - glassH * 0.15f,
            cx + midHalfW - 2, midY + glassH * 0.2f,
            cx + midHalfW, midY
        );
        outer.curveTo(
            cx + midHalfW + 2, midY - glassH * 0.25f,
            cx + topHalfW + 4, topY + glassH * 0.2f,
            cx + topHalfW, topY
        );
        outer.closePath();
        lampBodyShape = outer;

        // Inner shape (slightly smaller)
        float inset = 3f;
        float iTopHalfW = topHalfW - inset;
        float iMidHalfW = midHalfW - inset;
        float iBotHalfW = botHalfW - inset;
        float iTopY = topY + inset;
        float iBotY = botY - inset * 0.5f;

        Path2D.Float inner = new Path2D.Float();
        inner.moveTo(cx - iTopHalfW, iTopY);
        inner.curveTo(
            cx - iTopHalfW - 3, iTopY + glassH * 0.2f,
            cx - iMidHalfW - 1, midY - glassH * 0.25f,
            cx - iMidHalfW, midY
        );
        inner.curveTo(
            cx - iMidHalfW + 1, midY + glassH * 0.2f,
            cx - iBotHalfW - 1, iBotY - glassH * 0.15f,
            cx - iBotHalfW, iBotY
        );
        inner.quadTo(cx, iBotY + 10, cx + iBotHalfW, iBotY);
        inner.curveTo(
            cx + iBotHalfW + 1, iBotY - glassH * 0.15f,
            cx + iMidHalfW - 1, midY + glassH * 0.2f,
            cx + iMidHalfW, midY
        );
        inner.curveTo(
            cx + iMidHalfW + 1, midY - glassH * 0.25f,
            cx + iTopHalfW + 3, iTopY + glassH * 0.2f,
            cx + iTopHalfW, iTopY
        );
        inner.closePath();
        lampInnerShape = inner;

        Rectangle2D ib = inner.getBounds2D();
        innerBounds = new Rectangle((int)ib.getX(), (int)ib.getY(),
                                    (int)ib.getWidth(), (int)ib.getHeight());
    }

    private void drawShadow(Graphics2D g2, int w, int h) {
        int cx = w / 2;
        for (int i = 4; i >= 1; i--) {
            int alpha = 10 + i * 8;
            g2.setColor(new Color(0, 0, 0, alpha));
            int sx = (int)(w * 0.25f) - i * 2;
            int sy = (int)(h * 0.08f);
            g2.fillRoundRect(cx - sx, (int)(h * 0.08f) + i, sx * 2, (int)(h * 0.84f) + i * 2, 20, 20);
        }
    }

    private void drawBase(Graphics2D g2, int cx, float lampW, int glassBot, int baseH, int w, int h) {
        float bw = lampW * 0.72f;
        int bx = (int)(cx - bw / 2);
        int by = glassBot - 4;
        int bh = baseH + 4;

        // Base body
        RoundRectangle2D base = new RoundRectangle2D.Float(bx, by, bw, bh, 14, 14);
        GradientPaint baseGrad = new GradientPaint(bx, by, baseMetalLight, bx, by + bh, baseMetal);
        g2.setPaint(baseGrad);
        g2.fill(base);

        // Base rim
        g2.setColor(new Color(80, 90, 110, 120));
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(base);

        // Subtle highlight line on top
        g2.setColor(new Color(255, 255, 255, 40));
        g2.drawLine(bx + 6, by + 2, (int)(bx + bw - 6), by + 2);
    }

    private void drawCap(Graphics2D g2, int cx, float lampW, int capH, int w) {
        float cw = lampW * 0.45f;
        int capX = (int)(cx - cw / 2);
        int capY = 0;

        // Dome shape
        RoundRectangle2D dome = new RoundRectangle2D.Float(capX, capY, cw, capH + 6, 16, 16);
        GradientPaint capGrad = new GradientPaint(capX, capY, capMetalLight, capX, capY + capH, capMetal);
        g2.setPaint(capGrad);
        g2.fill(dome);

        // Cap rim
        g2.setColor(new Color(80, 90, 110, 100));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(dome);

        // Highlight
        g2.setColor(new Color(255, 255, 255, 35));
        g2.drawLine(capX + 5, capY + 3, (int)(capX + cw - 5), capY + 3);
    }

    private void drawHeatGlow(Graphics2D g2, int cx, int glassBot, float lampW, int glassH) {
        float pulse = 0.7f + 0.3f * (float)Math.sin(tickCount * 0.03);
        int baseAlpha = (int)(heatGlowColor.getAlpha() * pulse);
        float radius = lampW * 0.4f;

        RadialGradientPaint glow = new RadialGradientPaint(
            cx, glassBot - 10, radius,
            new float[]{0f, 0.5f, 1f},
            new Color[]{
                new Color(heatGlowColor.getRed(), heatGlowColor.getGreen(), heatGlowColor.getBlue(), baseAlpha),
                new Color(heatGlowColor.getRed(), heatGlowColor.getGreen(), heatGlowColor.getBlue(), baseAlpha / 3),
                new Color(heatGlowColor.getRed(), heatGlowColor.getGreen(), heatGlowColor.getBlue(), 0)
            }
        );
        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.SrcOver.derive(0.6f));
        g2.setPaint(glow);
        g2.fillOval((int)(cx - radius), (int)(glassBot - 10 - radius), (int)(radius * 2), (int)(radius * 2));
        g2.setComposite(old);
    }

    private void renderMetaballs(Graphics2D g2, int cx, float lampW, int glassH, int capH) {
        if (innerBounds == null || innerBounds.width < 6 || innerBounds.height < 6) return;

        int bw = innerBounds.width / META_SCALE;
        int bh = innerBounds.height / META_SCALE;
        if (bw < 4 || bh < 4) return;

        if (metaBuffer == null || metaBuffer.getWidth() != bw || metaBuffer.getHeight() != bh) {
            metaBuffer = new BufferedImage(bw, bh, BufferedImage.TYPE_INT_ARGB);
        }

        int[] pixels = new int[bw * bh];
        float ibx = innerBounds.x;
        float iby = innerBounds.y;
        float ibw = innerBounds.width;
        float ibh = innerBounds.height;

        for (int py = 0; py < bh; py++) {
            float normY = (float) py / bh;  // 0..1 in lamp space
            for (int px = 0; px < bw; px++) {
                float normX = (float) px / bw;

                // Sum metaball influence
                float sum = 0;
                float tempSum = 0;
                float tempWeight = 0;
                for (Blob b : blobs) {
                    float dx = normX - b.x;
                    float dy = normY - b.y;
                    // Wobble deformation
                    float wobbleX = (float)Math.sin(b.wobblePhase) * b.radius * 0.15f;
                    float wobbleY = (float)Math.cos(b.wobblePhase * 1.3f) * b.radius * 0.1f;
                    dx -= wobbleX;
                    dy -= wobbleY;

                    float distSq = dx * dx + dy * dy;
                    float rSq = b.radius * b.radius;
                    float influence = rSq / (distSq + 0.0001f);
                    sum += influence;
                    tempSum += b.temperature * influence;
                    tempWeight += influence;
                }

                if (sum > 1.0f) {
                    // Inside metaball — compute color from gradient
                    float temp = tempWeight > 0 ? tempSum / tempWeight : 0.5f;
                    temp = Math.max(0, Math.min(1, temp));

                    // Blend between top (cool) and bottom (hot) colors based on temperature
                    int r = lerp(liquidColorTop.getRed(),   liquidColorBottom.getRed(),   temp);
                    int gv = lerp(liquidColorTop.getGreen(), liquidColorBottom.getGreen(), temp);
                    int bv = lerp(liquidColorTop.getBlue(),  liquidColorBottom.getBlue(),  temp);

                    // Edge softness: alpha ramp at threshold
                    float edge = Math.min(1f, (sum - 1.0f) * 3f);
                    int a = (int)(edge * lerp(liquidColorTop.getAlpha(), liquidColorBottom.getAlpha(), temp));

                    // Inner glow: brighter near center of dense blobs
                    if (sum > 3f) {
                        float glowFactor = Math.min(1f, (sum - 3f) * 0.15f);
                        r = (int)Math.min(255, r + 60 * glowFactor);
                        gv = (int)Math.min(255, gv + 60 * glowFactor);
                        bv = (int)Math.min(255, bv + 40 * glowFactor);
                    }

                    pixels[py * bw + px] = (a << 24) | (r << 16) | (gv << 8) | bv;
                } else {
                    pixels[py * bw + px] = 0; // transparent
                }
            }
        }

        metaBuffer.setRGB(0, 0, bw, bh, pixels, 0, bw);

        // Draw scaled up into lamp interior
        g2.drawImage(metaBuffer,
            innerBounds.x, innerBounds.y,
            innerBounds.x + innerBounds.width, innerBounds.y + innerBounds.height,
            0, 0, bw, bh, null);
    }

    private static int lerp(int a, int b, float t) {
        return (int)(a + (b - a) * t);
    }

    private void drawGlass(Graphics2D g2, int cx, float lampW, int capH, int glassH) {
        // Glass fill
        g2.setColor(glassBody);
        g2.fill(lampBodyShape);

        // Glass rim
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(lampBodyShape);

        // Left shine highlight
        Shape oldClip = g2.getClip();
        g2.setClip(lampBodyShape);

        float halfW = lampW / 2;
        float shineX = cx - halfW * 0.75f;
        float shineW = halfW * 0.28f;
        GradientPaint shine = new GradientPaint(
            shineX, capH, new Color(255, 255, 255, 80),
            shineX + shineW, capH, new Color(255, 255, 255, 0)
        );
        g2.setPaint(shine);
        g2.fillRect((int)shineX, capH + 8, (int)shineW, glassH - 16);

        // Right shadow
        float shadowX = cx + halfW * 0.55f;
        float shadowW = halfW * 0.35f;
        GradientPaint shadow = new GradientPaint(
            shadowX, capH, new Color(0, 0, 0, 0),
            shadowX + shadowW, capH, new Color(0, 0, 0, 45)
        );
        g2.setPaint(shadow);
        g2.fillRect((int)shadowX, capH + 8, (int)shadowW, glassH - 16);

        g2.setClip(oldClip);
    }

    private void drawMouseHeat(Graphics2D g2) {
        if (mouseX < 0 || mouseY < 0) return;
        float alpha = heatGlowAlpha * 0.5f;
        if (alpha < 0.01f) return;

        RadialGradientPaint heat = new RadialGradientPaint(
            mouseX, mouseY, 40f,
            new float[]{0f, 0.4f, 1f},
            new Color[]{
                new Color(255, 180, 80, (int)(alpha * 120)),
                new Color(255, 100, 30, (int)(alpha * 60)),
                new Color(255, 60, 0, 0)
            }
        );
        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.SrcOver.derive(alpha));
        g2.setPaint(heat);
        g2.fillOval(mouseX - 40, mouseY - 40, 80, 80);
        g2.setComposite(old);
    }

    // ════════════════════════════════════════════════════════════
    //  BEAN PROPERTIES
    // ════════════════════════════════════════════════════════════

    public Color getLiquidColorTop() { return liquidColorTop; }
    public void setLiquidColorTop(Color c) { liquidColorTop = c; repaint(); }

    public Color getLiquidColorBottom() { return liquidColorBottom; }
    public void setLiquidColorBottom(Color c) { liquidColorBottom = c; repaint(); }

    public Color getLiquidAmbient() { return liquidAmbient; }
    public void setLiquidAmbient(Color c) { liquidAmbient = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { glassRim = c; repaint(); }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { glassBody = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { glassHighlight = c; repaint(); }

    public Color getBaseMetal() { return baseMetal; }
    public void setBaseMetal(Color c) { baseMetal = c; repaint(); }

    public Color getCapMetal() { return capMetal; }
    public void setCapMetal(Color c) { capMetal = c; repaint(); }

    public Color getHeatGlowColor() { return heatGlowColor; }
    public void setHeatGlowColor(Color c) { heatGlowColor = c; repaint(); }

    public int getBlobCount() { return blobCount; }
    public void setBlobCount(int n) {
        blobCount = Math.max(2, Math.min(15, n));
        initBlobs();
        repaint();
    }

    public float getGravity() { return gravity; }
    public void setGravity(float g) { gravity = Math.max(0, Math.min(0.05f, g)); }

    public float getHeatStrength() { return heatStrength; }
    public void setHeatStrength(float s) { heatStrength = Math.max(0, Math.min(0.1f, s)); }

    public float getViscosity() { return viscosity; }
    public void setViscosity(float v) { viscosity = Math.max(0.8f, Math.min(0.999f, v)); }

    public float getJitter() { return jitter; }
    public void setJitter(float j) { jitter = Math.max(0, Math.min(1f, j)); }

    public float getAttractionStrength() { return attractionStrength; }
    public void setAttractionStrength(float a) { attractionStrength = Math.max(0, Math.min(0.5f, a)); }

    public boolean isHeatGlowEnabled() { return heatGlowEnabled; }
    public void setHeatGlowEnabled(boolean b) { heatGlowEnabled = b; repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (b) { ensureRunning(); } else if (timer != null) { timer.stop(); }
    }

    // ════════════════════════════════════════════════════════════
    //  LIFECYCLE
    // ════════════════════════════════════════════════════════════

    @Override
    public void addNotify() {
        super.addNotify();
        if (animated) ensureRunning();
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        if (timer != null) timer.stop();
    }

    // ════════════════════════════════════════════════════════════
    //  BLOB (inner class)
    // ════════════════════════════════════════════════════════════

    private static class Blob {
        float x, y;           // normalized position 0..1 within lamp inner
        float vx, vy;         // velocity
        float radius;         // normalized radius
        float temperature;    // 0=cool (sink) 1=hot (rise)
        float wobblePhase;
        float wobbleSpeed;
    }
}
