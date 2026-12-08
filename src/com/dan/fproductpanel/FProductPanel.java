package com.dan.fproductpanel;

import com.dan.fbutton.FButton;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.BasicStroke;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * <h2>FProductPanel — Produkt-/Preiskarte im ReagenzglasBar-Stil</h2>
 *
 * <p>Eine palettenfertige Swing-Komponente, die eine Produkt- oder Pricing-Karte
 * im "Laboratory Dark Look" zeichnet: dunkler Glaskörper, türkis→weinroter
 * Akzentstreifen, Pillen-Badge mit Glow, große Preisanzeige mit Shine, gemalte
 * Häkchen/Kreuze für Features und ein eingebetteter {@link FButton} als
 * Kauf-Aktion.</p>
 *
 * <p><b>Datenvertrag:</b> Inhalte werden über {@link #setModel(FProductModel)}
 * gesetzt — analog zu den übrigen Daten-Komponenten der Bibliothek. Eine
 * veränderbare Standard-Implementierung liefert {@link FProductModelImpl}.</p>
 *
 * <p><b>Animation:</b> Ein einzelner 16-ms-{@link Timer} treibt sowohl den
 * Hover-Glow (Easing) als auch die Reveal-Einblendung beim {@code setModel()}
 * (Overshoot + Settle). Der Timer läuft nur, solange eine Animation aktiv ist
 * ({@code ensureRunning()}-Idiom) und stoppt im Ruhezustand.</p>
 *
 * @author ReagenzglasBar / com.dan
 */
public class FProductPanel extends JPanel {

    // ----- Farb-Properties (JavaBean) -----------------------------------

    /** Akzentfarbe oben (Streifen/Badge/Häkchen) — Türkis. */
    private Color accentColorTop = new Color(0x00, 0xB5, 0xAD);
    /** Akzentfarbe unten (Streifen) — Weinrot. */
    private Color accentColorBottom = new Color(0x8B, 0x00, 0x24);
    /** Kartenfarbe oben (Glaskörper-Verlauf). */
    private Color cardColorTop = new Color(0x1E, 0x20, 0x32);
    /** Kartenfarbe unten (Glaskörper-Verlauf). */
    private Color cardColorBottom = new Color(0x14, 0x15, 0x1F);
    /** Glasrand (pale blue rim). */
    private Color glassRim = new Color(140, 200, 255, 55);
    /** Shine-Streifen (weicher weißer Glanz). */
    private Color shineColor = new Color(255, 255, 255, 38);
    /** Haupttextfarbe (Titel, Preis). */
    private Color textColor = new Color(0xF0, 0xF2, 0xF5);
    /** Sekundärtext (Preis-Suffix, nicht enthaltene Features). */
    private Color subTextColor = new Color(0x8A, 0x8E, 0x9C);
    /** Häkchen-Farbe (enthaltenes Feature). */
    private Color checkColor = new Color(0x00, 0xB5, 0xAD);
    /** Kreuz-Farbe (nicht enthaltenes Feature). */
    private Color crossColor = new Color(0xC0, 0x39, 0x2B);
    /** Trennlinie zwischen Preis und Features. */
    private Color dividerColor = new Color(255, 255, 255, 22);

    // ----- Geometrie-Properties -----------------------------------------

    /** Eckenradius der Karte. */
    private int arc = 22;
    /** Breite des vertikalen Akzentstreifens links. */
    private int accentBarWidth = 6;
    /** Außenrand der Komponente (Platz für Glow/Schatten). */
    private int margin = 12;

    // ----- Animations-Properties ----------------------------------------

    /** Globaler Animations-Schalter. */
    private boolean animated = true;
    /** Easing-Faktor des Hover-Glow (0..1). */
    private float animationSpeed = 0.16f;
    /** Overshoot-Anteil der Reveal-Einblendung (0.0..0.30). */
    private double overshootFactor = 0.08;

    // ----- Zustand -------------------------------------------------------

    private FProductModel model;
    private final FButton buyButton = new FButton();

    // Animationszustand
    private double hover = 0.0;       // angezeigter Hover-Glow 0..1
    private double hoverTarget = 0.0; // Ziel (0 oder 1)
    private double reveal = 1.0;      // Einblend-Fortschritt 0..1
    private boolean revealing = false;
    private boolean revealSettling = false;
    private final Timer timer;

    private static final double SETTLE = 0.004;

    // Layout-Cache (zur Vermeidung von Allokationen im Paint)
    private final DecimalFormat priceFormat;

    public FProductPanel() {
        setOpaque(false);
        setLayout(null); // Button wird in doLayout() platziert

        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.GERMANY);
        priceFormat = new DecimalFormat("#,##0", sym);

        // Kauf-Button konfigurieren und einbetten
        buyButton.setText("Auswählen");
        buyButton.setFont(baseFont(Font.BOLD, 14f));
        buyButton.setForeground(Color.WHITE);
        add(buyButton);
        restyleButton();

        // Hover-Erkennung
        MouseAdapter hoverAdapter = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hoverTarget = 1.0;
                ensureRunning();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                // Nur verlassen, wenn die Maus die ganze Komponente verlässt
                if (!contains(e.getPoint())) {
                    hoverTarget = 0.0;
                    ensureRunning();
                }
            }
        };
        addMouseListener(hoverAdapter);

        timer = new Timer(16, e -> tick());

        setPreferredSize(new Dimension(300, 430));

        // Demo-Inhalt, damit die Komponente in der NetBeans-Palette nicht leer wirkt
        FProductModelImpl placeholder = new FProductModelImpl("PRO", 99.99)
                .setCurrencySymbol("€")
                .setPriceSuffix("/ Monat")
                .setButtonLabel("Jetzt upgraden")
                .addFeature(true, "Unbegrenzte Projekte")
                .addFeature(true, "Priorisierter Support")
                .addFeature(true, "Erweiterte Analysen")
                .addFeature(false, "On-Premise Hosting");
        setModel(placeholder);
    }

    // ----- Public API ----------------------------------------------------

    /**
     * Setzt das anzuzeigende Modell und startet die Reveal-Einblendung.
     */
    public void setModel(FProductModel model) {
        this.model = model;
        if (model != null) {
            buyButton.setText(model.getButtonLabel() == null ? "Auswählen" : model.getButtonLabel());
        }
        startReveal();
        revalidate();
        repaint();
    }

    public FProductModel getModel() {
        return model;
    }

    /** Registriert einen Listener für den Kauf-Button. */
    public void addBuyListener(ActionListener listener) {
        buyButton.addActionListener(listener);
    }

    public void removeBuyListener(ActionListener listener) {
        buyButton.removeActionListener(listener);
    }

    /** Direkter Zugriff auf den eingebetteten Kauf-Button (z. B. zum Stylen). */
    public FButton getBuyButton() {
        return buyButton;
    }

    /**
     * Gleicht das Farbschema des eingebetteten Buttons an das der Karte an.
     * Wird intern bei Änderung von Akzent-/Text-Farben aufgerufen; kann aber
     * auch manuell nach direktem Stylen aufgerufen werden.
     */
    public void restyleButton() {
        FProductButtonStyler.apply(this, buyButton);
        // Schriftgröße/Stil bleibt erhalten — Styler setzt nur Farben.
        repaint();
    }

    /** Spielt die Reveal-Einblendung erneut ab. */
    public void replayReveal() {
        startReveal();
    }

    // ----- Animation -----------------------------------------------------

    private void startReveal() {
        if (animated) {
            reveal = 0.0;
            revealing = true;
            revealSettling = false;
            ensureRunning();
        } else {
            reveal = 1.0;
            revealing = false;
        }
    }

    private void ensureRunning() {
        if (animated && !timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean busy = false;

        // Hover-Glow: einfaches Easing Richtung Ziel
        if (Math.abs(hover - hoverTarget) > SETTLE) {
            hover += (hoverTarget - hover) * animationSpeed;
            busy = true;
        } else {
            hover = hoverTarget;
        }

        // Reveal: Overshoot (RISE) → zurück auf 1.0 (SETTLE)
        if (revealing) {
            double tgt = revealSettling ? 1.0 : (1.0 + overshootFactor);
            reveal += (tgt - reveal) * 0.14;
            if (!revealSettling && Math.abs(reveal - tgt) < SETTLE) {
                revealSettling = true;
            }
            if (revealSettling && Math.abs(reveal - 1.0) < SETTLE) {
                reveal = 1.0;
                revealing = false;
            }
            busy = true;
        }

        repaint();

        if (!busy) {
            timer.stop();
        }
    }

    // ----- Layout --------------------------------------------------------

    @Override
    public void doLayout() {
        int cardLeft = margin;
        int cardRight = getWidth() - margin;
        int cardBottom = getHeight() - margin;
        int padX = 24;
        int buttonH = 44;
        int buttonY = cardBottom - 20 - buttonH;
        int bx = cardLeft + padX;
        int bw = (cardRight - padX) - bx;
        buyButton.setBounds(bx, buttonY, Math.max(0, bw), buttonH);
    }

    @Override
    public Dimension getPreferredSize() {
        int features = (model == null) ? 0 : model.getFeatures().size();
        int contentTop = margin + 28;     // Badge
        int badgeToPrice = 22;
        int priceH = 50;
        int priceToDivider = 20;
        int dividerH = 1 + 22;
        int rowH = 34;
        int featuresH = features * rowH;
        int featuresToButton = 18;
        int buttonH = 44;
        int bottomPad = 20 + margin;

        int h = contentTop + badgeToPrice + priceH + priceToDivider + dividerH
                + featuresH + featuresToButton + buttonH + bottomPad;
        return new Dimension(300, Math.max(360, h));
    }

    // ----- Painting ------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            int cardX = margin;
            int cardY = margin;
            int cardW = getWidth() - 2 * margin;
            int cardH = getHeight() - 2 * margin;
            if (cardW <= 0 || cardH <= 0) {
                return;
            }

            // Reveal: globale Transparenz + leichtes Hochgleiten (Bounce über reveal>1)
            float alpha = (float) Math.max(0.0, Math.min(1.0, reveal));
            int slide = (int) Math.round((1.0 - reveal) * 18.0);
            Composite oldComposite = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.translate(0, slide);

            // 1 · Hover-Glow (außerhalb der Karte)
            drawHoverGlow(g2, cardX, cardY, cardW, cardH);

            // 2 · Kartenkörper (Glas-Verlauf)
            RoundRectangle2D card = new RoundRectangle2D.Double(cardX, cardY, cardW, cardH, arc, arc);
            g2.setPaint(new GradientPaint(0, cardY, cardColorTop, 0, cardY + cardH, cardColorBottom));
            g2.fill(card);

            // 3 · Shine-Streifen (oben links, in die Karte geclippt)
            drawShine(g2, card, cardX, cardY, cardW, cardH);

            // 4 · Akzentstreifen links (türkis→weinrot, in die Karte geclippt)
            drawAccentBar(g2, card, cardX, cardY, cardH);

            // 5 · Glasrand
            g2.setColor(glassRim);
            g2.setStroke(new BasicStroke(1.4f));
            g2.draw(new RoundRectangle2D.Double(cardX + 0.5, cardY + 0.5,
                    cardW - 1, cardH - 1, arc, arc));

            // 6 · Inhalt
            if (model != null) {
                drawContent(g2, cardX, cardY, cardW, cardH);
            }

            g2.translate(0, -slide);
            g2.setComposite(oldComposite);
        } finally {
            g2.dispose();
        }
    }

    private void drawHoverGlow(Graphics2D g2, int cardX, int cardY, int cardW, int cardH) {
        if (hover <= 0.01) {
            return;
        }
        int layers = 4;
        for (int i = layers; i >= 1; i--) {
            int grow = i * 3;
            int a = (int) (hover * (26 - i * 4));
            if (a <= 0) {
                continue;
            }
            g2.setColor(new Color(accentColorTop.getRed(), accentColorTop.getGreen(),
                    accentColorTop.getBlue(), Math.min(255, a)));
            g2.fill(new RoundRectangle2D.Double(
                    cardX - grow, cardY - grow,
                    cardW + 2 * grow, cardH + 2 * grow,
                    arc + grow, arc + grow));
        }
    }

    private void drawShine(Graphics2D g2, Shape card, int cardX, int cardY, int cardW, int cardH) {
        Shape oldClip = g2.getClip();
        g2.clip(card);
        Paint oldPaint = g2.getPaint();
        // weicher diagonaler Glanz oben
        g2.setPaint(new GradientPaint(
                cardX, cardY, shineColor,
                cardX, cardY + cardH * 0.55f, new Color(255, 255, 255, 0)));
        g2.fillRect(cardX, cardY, cardW, (int) (cardH * 0.55f));
        // schmaler vertikaler Glanzstreifen ganz links innen (Glaskante)
        g2.setPaint(new GradientPaint(
                cardX + accentBarWidth, 0, new Color(255, 255, 255, 30),
                cardX + accentBarWidth + 14, 0, new Color(255, 255, 255, 0)));
        g2.fillRect(cardX + accentBarWidth, cardY, 14, cardH);
        g2.setPaint(oldPaint);
        g2.setClip(oldClip);
    }

    private void drawAccentBar(Graphics2D g2, Shape card, int cardX, int cardY, int cardH) {
        Shape oldClip = g2.getClip();
        g2.clip(card);
        Paint oldPaint = g2.getPaint();
        g2.setPaint(new GradientPaint(0, cardY, accentColorTop, 0, cardY + cardH, accentColorBottom));
        g2.fillRect(cardX, cardY, accentBarWidth, cardH);
        g2.setPaint(oldPaint);
        g2.setClip(oldClip);
    }

    private void drawContent(Graphics2D g2, int cardX, int cardY, int cardW, int cardH) {
        int padX = 24;
        int left = cardX + padX;
        int right = cardX + cardW - padX;
        int y = cardY + 24;

        // --- Titel-Badge (Pille mit Glow) ---
        Font badgeFont = baseFont(Font.BOLD, 13f);
        g2.setFont(badgeFont);
        FontMetrics bfm = g2.getFontMetrics();
        String title = upper(model.getTitle());
        int badgePadX = 14;
        int badgeH = 28;
        int badgeW = bfm.stringWidth(title) + 2 * badgePadX;

        // Glow hinter dem Badge
        g2.setColor(new Color(accentColorTop.getRed(), accentColorTop.getGreen(),
                accentColorTop.getBlue(), 40));
        g2.fill(new RoundRectangle2D.Double(left - 3, y - 3, badgeW + 6, badgeH + 6,
                badgeH + 6, badgeH + 6));
        // Badge-Füllung
        g2.setColor(new Color(accentColorTop.getRed(), accentColorTop.getGreen(),
                accentColorTop.getBlue(), 28));
        g2.fill(new RoundRectangle2D.Double(left, y, badgeW, badgeH, badgeH, badgeH));
        // Badge-Rand
        g2.setColor(new Color(accentColorTop.getRed(), accentColorTop.getGreen(),
                accentColorTop.getBlue(), 170));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Double(left + 0.5, y + 0.5, badgeW - 1, badgeH - 1,
                badgeH, badgeH));
        // Badge-Text
        g2.setColor(brighten(accentColorTop, 0.35f));
        int btY = y + (badgeH - bfm.getHeight()) / 2 + bfm.getAscent();
        g2.drawString(title, left + badgePadX, btY);

        y += badgeH + 22;

        // --- Preis (groß, mit Shine) ---
        y = drawPrice(g2, left, y);

        // --- Trennlinie ---
        y += 14;
        g2.setColor(dividerColor);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(left, y, right, y);
        y += 22;

        // --- Features ---
        int rowH = 34;
        List<FProductFeature> feats = model.getFeatures();
        for (FProductFeature f : feats) {
            drawFeatureRow(g2, f, left, right, y, rowH);
            y += rowH;
        }
        // Der Button wird als echtes Child (doLayout) gezeichnet.
    }

    private int drawPrice(Graphics2D g2, int left, int y) {
        String cur = model.getCurrencySymbol() == null ? "" : model.getCurrencySymbol();
        double price = model.getPrice();
        long intPart = (long) price;
        int decPart = (int) Math.round((price - intPart) * 100.0);
        if (decPart == 100) {
            intPart += 1;
            decPart = 0;
        }
        String intStr = cur + priceFormat.format(intPart);
        String decStr = "," + (decPart < 10 ? "0" + decPart : String.valueOf(decPart));

        Font bigFont = baseFont(Font.BOLD, 42f);
        Font smallFont = baseFont(Font.BOLD, 18f);

        g2.setFont(bigFont);
        FontMetrics bigFm = g2.getFontMetrics();
        int baseline = y + bigFm.getAscent();

        // großer Teil mit vertikalem Shine-Verlauf
        int bigW = bigFm.stringWidth(intStr);
        g2.setPaint(new GradientPaint(0, y, brighten(textColor, 0.0f),
                0, baseline, new Color(0xC8, 0xCC, 0xD6)));
        g2.drawString(intStr, left, baseline);

        // Nachkommastellen (kleiner, gehoben)
        g2.setFont(smallFont);
        g2.setColor(textColor);
        g2.drawString(decStr, left + bigW + 2, baseline - 14);

        // Suffix (z. B. "/ Monat") in Grau
        String suffix = model.getPriceSuffix();
        if (suffix != null && !suffix.isEmpty()) {
            FontMetrics smallFm = g2.getFontMetrics();
            int decW = smallFm.stringWidth(decStr);
            g2.setFont(baseFont(Font.PLAIN, 13f));
            g2.setColor(subTextColor);
            g2.drawString(suffix, left + bigW + 2 + decW + 8, baseline - 2);
        }

        return baseline + bigFm.getDescent();
    }

    private void drawFeatureRow(Graphics2D g2, FProductFeature f, int left, int right,
                                int y, int rowH) {
        int chip = 18;
        int chipY = y + (rowH - chip) / 2;
        boolean inc = f.isIncluded();
        Color accent = inc ? checkColor : crossColor;

        // Glas-Chip hinter dem Symbol
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 30));
        g2.fill(new RoundRectangle2D.Double(left, chipY, chip, chip, 6, 6));
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 150));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(left + 0.5, chipY + 0.5, chip - 1, chip - 1, 6, 6));

        // Symbol
        g2.setColor(brighten(accent, 0.25f));
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int cx = left + chip / 2;
        int cy = chipY + chip / 2;
        if (inc) {
            Path2D.Float check = new Path2D.Float();
            check.moveTo(cx - 4, cy);
            check.lineTo(cx - 1, cy + 3);
            check.lineTo(cx + 4, cy - 4);
            g2.draw(check);
        } else {
            g2.drawLine(cx - 3, cy - 3, cx + 3, cy + 3);
            g2.drawLine(cx - 3, cy + 3, cx + 3, cy - 3);
        }

        // Text
        g2.setFont(baseFont(Font.PLAIN, 14f));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(inc ? textColor : subTextColor);
        int tx = left + chip + 12;
        int ty = y + (rowH - fm.getHeight()) / 2 + fm.getAscent();
        String text = f.getText();
        // ggf. abschneiden, falls zu breit
        int maxW = right - tx;
        if (fm.stringWidth(text) > maxW) {
            text = ellipsize(text, fm, maxW);
        }
        g2.drawString(text, tx, ty);
    }

    // ----- Helfer --------------------------------------------------------

    private static String ellipsize(String s, FontMetrics fm, int maxW) {
        if (maxW <= 0) {
            return "";
        }
        String dots = "…";
        int dotsW = fm.stringWidth(dots);
        StringBuilder sb = new StringBuilder();
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            int cw = fm.charWidth(s.charAt(i));
            if (w + cw + dotsW > maxW) {
                break;
            }
            sb.append(s.charAt(i));
            w += cw;
        }
        return sb.append(dots).toString();
    }

    private static String upper(String s) {
        return s == null ? "" : s.toUpperCase(Locale.ROOT);
    }

    private static Font baseFont(int style, float size) {
        Font f = new Font("Segoe UI", style, Math.round(size));
        if (!f.getFamily().toLowerCase(Locale.ROOT).contains("segoe")) {
            f = new Font(Font.SANS_SERIF, style, Math.round(size));
        }
        return f.deriveFont(size);
    }

    private static Color brighten(Color c, float amount) {
        amount = Math.max(0f, Math.min(1f, amount));
        int r = (int) (c.getRed() + (255 - c.getRed()) * amount);
        int g = (int) (c.getGreen() + (255 - c.getGreen()) * amount);
        int b = (int) (c.getBlue() + (255 - c.getBlue()) * amount);
        return new Color(r, g, b, c.getAlpha());
    }

    // ----- JavaBean Getter/Setter ---------------------------------------

    public Color getAccentColorTop() {
        return accentColorTop;
    }

    public void setAccentColorTop(Color accentColorTop) {
        this.accentColorTop = accentColorTop;
        restyleButton();
        repaint();
    }

    public Color getAccentColorBottom() {
        return accentColorBottom;
    }

    public void setAccentColorBottom(Color accentColorBottom) {
        this.accentColorBottom = accentColorBottom;
        restyleButton();
        repaint();
    }

    public Color getCardColorTop() {
        return cardColorTop;
    }

    public void setCardColorTop(Color cardColorTop) {
        this.cardColorTop = cardColorTop;
        repaint();
    }

    public Color getCardColorBottom() {
        return cardColorBottom;
    }

    public void setCardColorBottom(Color cardColorBottom) {
        this.cardColorBottom = cardColorBottom;
        repaint();
    }

    public Color getGlassRim() {
        return glassRim;
    }

    public void setGlassRim(Color glassRim) {
        this.glassRim = glassRim;
        repaint();
    }

    public Color getShineColor() {
        return shineColor;
    }

    public void setShineColor(Color shineColor) {
        this.shineColor = shineColor;
        repaint();
    }

    public Color getTextColor() {
        return textColor;
    }

    public void setTextColor(Color textColor) {
        this.textColor = textColor;
        restyleButton();
        repaint();
    }

    public Color getSubTextColor() {
        return subTextColor;
    }

    public void setSubTextColor(Color subTextColor) {
        this.subTextColor = subTextColor;
        repaint();
    }

    public Color getCheckColor() {
        return checkColor;
    }

    public void setCheckColor(Color checkColor) {
        this.checkColor = checkColor;
        repaint();
    }

    public Color getCrossColor() {
        return crossColor;
    }

    public void setCrossColor(Color crossColor) {
        this.crossColor = crossColor;
        repaint();
    }

    public Color getDividerColor() {
        return dividerColor;
    }

    public void setDividerColor(Color dividerColor) {
        this.dividerColor = dividerColor;
        repaint();
    }

    public int getArc() {
        return arc;
    }

    public void setArc(int arc) {
        this.arc = Math.max(0, arc);
        repaint();
    }

    public int getAccentBarWidth() {
        return accentBarWidth;
    }

    public void setAccentBarWidth(int accentBarWidth) {
        this.accentBarWidth = Math.max(0, accentBarWidth);
        repaint();
    }

    public int getMargin() {
        return margin;
    }

    public void setMargin(int margin) {
        this.margin = Math.max(0, margin);
        revalidate();
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            timer.stop();
            hover = hoverTarget;
            reveal = 1.0;
            revealing = false;
            repaint();
        }
    }

    public float getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(float animationSpeed) {
        this.animationSpeed = Math.max(0.01f, Math.min(1f, animationSpeed));
    }

    public double getOvershootFactor() {
        return overshootFactor;
    }

    public void setOvershootFactor(double overshootFactor) {
        this.overshootFactor = Math.max(0.0, Math.min(0.30, overshootFactor));
    }
}
