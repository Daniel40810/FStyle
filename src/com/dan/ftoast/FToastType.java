package com.dan.ftoast;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * Feste Benachrichtigungsarten für {@link FToast}, jeweils mit Akzentfarbe
 * und einer selbst gemalten Glyphe (kein PNG-Asset).
 */
public enum FToastType {

    INFO(new Color(0x1E, 0x7A, 0xFF)) {
        @Override
        void paintGlyph(Graphics2D g2, float d) {
            g2.setColor(Color.WHITE);
            float dotR = d * 0.09f;
            g2.fill(new Ellipse2D.Float(d / 2f - dotR, d * 0.20f, dotR * 2, dotR * 2));
            g2.setStroke(new BasicStroke(d * 0.14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(d / 2f, d * 0.44f, d / 2f, d * 0.80f));
        }
    },
    SUCCESS(new Color(0x00, 0xC8, 0x53)) {
        @Override
        void paintGlyph(Graphics2D g2, float d) {
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(d * 0.14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D.Float check = new Path2D.Float();
            check.moveTo(d * 0.22f, d * 0.52f);
            check.lineTo(d * 0.42f, d * 0.72f);
            check.lineTo(d * 0.80f, d * 0.28f);
            g2.draw(check);
        }
    },
    WARNING(new Color(0xFF, 0xB3, 0x00)) {
        @Override
        void paintGlyph(Graphics2D g2, float d) {
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(d * 0.14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(d / 2f, d * 0.20f, d / 2f, d * 0.60f));
            float dotR = d * 0.075f;
            g2.fill(new Ellipse2D.Float(d / 2f - dotR, d * 0.74f, dotR * 2, dotR * 2));
        }
    },
    ERROR(new Color(0x8B, 0x00, 0x24)) {
        @Override
        void paintGlyph(Graphics2D g2, float d) {
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(d * 0.14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(d * 0.26f, d * 0.26f, d * 0.74f, d * 0.74f));
            g2.draw(new Line2D.Float(d * 0.74f, d * 0.26f, d * 0.26f, d * 0.74f));
        }
    };

    /** Akzent-/Icon-Hintergrundfarbe dieses Typs. */
    public final Color accentColor;

    FToastType(Color accentColor) {
        this.accentColor = accentColor;
    }

    /** Malt die Glyphe in ein {@code d x d}-Quadrat bei (0,0). Wird von {@link FToast} aufgerufen. */
    abstract void paintGlyph(Graphics2D g2, float d);
}
