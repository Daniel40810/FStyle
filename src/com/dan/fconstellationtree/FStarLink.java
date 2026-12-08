package com.dan.fconstellationtree;

import java.awt.Color;

/**
 * Eine Querverbindung zwischen zwei Sternen, die nicht der Hierarchie folgt
 * &mdash; erst sie machen aus dem Baum ein Sternbild.
 *
 * <p>Querverbindungen werden schwächer gezeichnet als Hierarchiekanten und
 * lassen sich über {@link FConstellationTree#setLinksVisible(boolean)} komplett
 * abschalten. Sie wirken <b>nicht</b> auf die Federsimulation, damit das
 * Radiallayout lesbar bleibt.</p>
 *
 * <p>JavaBean: public no-arg Konstruktor, Getter/Setter für alle Properties.</p>
 *
 * @author com.dan
 */
public class FStarLink {

    private FStarNode from;
    private FStarNode to;
    private Color color;
    private String label = "";
    private double strength = 0.5;
    private boolean pulsing = true;

    public FStarLink() { }

    public FStarLink(FStarNode from, FStarNode to) {
        this.from = from;
        this.to = to;
    }

    public FStarLink(FStarNode from, FStarNode to, Color color, double strength) {
        this(from, to);
        this.color = color;
        setStrength(strength);
    }

    /** {@code true}, wenn beide Enden gesetzt und verschieden sind. */
    public boolean isValid() {
        return from != null && to != null && from != to;
    }

    // ============================================================== Properties

    public FStarNode getFrom() { return from; }
    public void setFrom(FStarNode from) { this.from = from; }

    public FStarNode getTo() { return to; }
    public void setTo(FStarNode to) { this.to = to; }

    /** Farbe der Bahn; {@code null} = Farbe aus dem Styler. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Stärke 0..1 &mdash; steuert Strichbreite und Helligkeit. */
    public double getStrength() { return strength; }
    public void setStrength(double s) {
        this.strength = s < 0 ? 0 : (s > 1 ? 1 : s);
    }

    /** Ob Energieimpulse an dieser Bahn entlanglaufen. */
    public boolean isPulsing() { return pulsing; }
    public void setPulsing(boolean pulsing) { this.pulsing = pulsing; }

    @Override
    public String toString() {
        return (from == null ? "?" : from.getLabel()) + " ↔ "
             + (to == null ? "?" : to.getLabel());
    }
}
