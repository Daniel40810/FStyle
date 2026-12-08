package com.dan.fnixiecounter;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten für {@link FNixieCounter}. Icon vollständig
 * programmatisch gemalt: drei kleine Glaskolben mit glühenden Orange-Ziffern
 * auf einer dunklen Sockelplatte.
 */
public class FNixieCounterBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        return paintIcon(dim);
    }

    private BufferedImage paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float d = dim;
            Color glass = new Color(180, 220, 255, 45);
            Color rim = new Color(140, 200, 255, 170);
            Color glow = new Color(0xFF, 0x8C, 0x1A);
            Color base = new Color(0x2A, 0x2E, 0x36);

            int tubes = 3;
            float pad = d * 0.06f;
            float gap = d * 0.05f;
            float tubeW = (d - 2 * pad - (tubes - 1) * gap) / tubes;
            float tubeH = d * 0.62f;
            float baseH = d * 0.14f;
            float top = d * 0.06f;

            // Sockelplatte
            g2.setColor(base);
            g2.fillRoundRect(Math.round(pad * 0.6f), Math.round(top + tubeH + d * 0.06f),
                    Math.round(d - pad * 1.2f), Math.round(baseH), Math.round(baseH * 0.5f), Math.round(baseH * 0.5f));

            for (int i = 0; i < tubes; i++) {
                float x = pad + i * (tubeW + gap);
                RoundRectangle2D.Float tube = new RoundRectangle2D.Float(x, top, tubeW, tubeH, tubeW * 0.4f, tubeW * 0.4f);

                g2.setColor(glass);
                g2.fill(tube);
                g2.setColor(rim);
                g2.setStroke(new java.awt.BasicStroke(Math.max(0.6f, d * 0.02f)));
                g2.draw(tube);

                // Glühende Ziffer als kleiner Kreis-Kern mit weichem Halo
                float cx = x + tubeW / 2f;
                float cy = top + tubeH * 0.60f;
                float coreR = tubeW * 0.30f;

                Composite oldComp = g2.getComposite();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
                g2.setColor(glow);
                g2.fill(new Ellipse2D.Float(cx - coreR * 1.7f, cy - coreR * 1.7f, coreR * 3.4f, coreR * 3.4f));
                g2.setComposite(oldComp);

                g2.setColor(glow);
                g2.fill(new Ellipse2D.Float(cx - coreR, cy - coreR, coreR * 2, coreR * 2));
                g2.setColor(new Color(255, 235, 210, 230));
                g2.fill(new Ellipse2D.Float(cx - coreR * 0.4f, cy - coreR * 0.4f, coreR * 0.8f, coreR * 0.8f));

                // kleiner Glanzpunkt
                g2.setColor(new Color(255, 255, 255, 140));
                g2.fillOval(Math.round(x + tubeW * 0.16f), Math.round(top + tubeH * 0.12f),
                        Math.max(1, Math.round(tubeW * 0.16f)), Math.max(1, Math.round(tubeW * 0.24f)));
            }
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor value = new PropertyDescriptor("value", FNixieCounter.class);
            value.setDisplayName("Wert");
            value.setShortDescription("Aktueller Zählerstand (Betrag wird angezeigt)");

            PropertyDescriptor digitCount = new PropertyDescriptor("digitCount", FNixieCounter.class);
            digitCount.setDisplayName("Stellenzahl");
            digitCount.setShortDescription("Anzahl sichtbarer Röhren (1..20)");

            PropertyDescriptor leadingZeros = new PropertyDescriptor("leadingZeros", FNixieCounter.class);
            leadingZeros.setDisplayName("Führende Nullen");
            leadingZeros.setShortDescription("Führende Nullen als leuchtende 0 statt leerer Röhre");

            PropertyDescriptor tubeSize = new PropertyDescriptor("tubeSize", FNixieCounter.class);
            tubeSize.setDisplayName("Röhrengröße");

            PropertyDescriptor transitionMode = new PropertyDescriptor("transitionMode", FNixieCounter.class);
            transitionMode.setDisplayName("Übergangsart");
            transitionMode.setShortDescription("CROSSFADE, ODOMETER oder AUTO");

            PropertyDescriptor maxRollSteps = new PropertyDescriptor("maxRollSteps", FNixieCounter.class);
            maxRollSteps.setDisplayName("Max. Roll-Schritte (AUTO)");

            PropertyDescriptor glowColor = new PropertyDescriptor("glowColor", FNixieCounter.class);
            glowColor.setDisplayName("Glühfarbe");

            PropertyDescriptor flickerEnabled = new PropertyDescriptor("flickerEnabled", FNixieCounter.class);
            flickerEnabled.setDisplayName("Zufalls-Flicker");

            PropertyDescriptor flickerIntensity = new PropertyDescriptor("flickerIntensity", FNixieCounter.class);
            flickerIntensity.setDisplayName("Flicker-Intensität");

            PropertyDescriptor ghostStackVisible = new PropertyDescriptor("ghostStackVisible", FNixieCounter.class);
            ghostStackVisible.setDisplayName("Geister-Stapel sichtbar");
            ghostStackVisible.setShortDescription("Dezente unbeleuchtete Nachbarziffern hinter der Kathode");

            PropertyDescriptor warmUpOnShow = new PropertyDescriptor("warmUpOnShow", FNixieCounter.class);
            warmUpOnShow.setDisplayName("Warm-up beim Anzeigen");

            PropertyDescriptor caseVisible = new PropertyDescriptor("caseVisible", FNixieCounter.class);
            caseVisible.setDisplayName("Gehäuse sichtbar");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FNixieCounter.class);
            animated.setDisplayName("Animiert");

            PropertyDescriptor digitGap = new PropertyDescriptor("digitGap", FNixieCounter.class);
            digitGap.setDisplayName("Röhrenabstand");

            return new PropertyDescriptor[]{
                    value, digitCount, leadingZeros, tubeSize, transitionMode, maxRollSteps,
                    glowColor, flickerEnabled, flickerIntensity, ghostStackVisible,
                    warmUpOnShow, caseVisible, animated, digitGap
            };
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
