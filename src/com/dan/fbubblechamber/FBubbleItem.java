package com.dan.fbubblechamber;

import java.awt.Color;

/**
 * Ein Datensatz im FBubbleChamber — entspricht einer Glasblase.
 *
 * <ul>
 *   <li>{@code id}       – eindeutiger Schlüssel (für Listener-Events)</li>
 *   <li>{@code label}    – Anzeigetext in der Blase / Detailkarte</li>
 *   <li>{@code value}    – Primärwert → steuert den Blasen-Radius</li>
 *   <li>{@code category} – optionale Gruppenbezeichnung (steuert Attraktor-Cluster)</li>
 *   <li>{@code color}    – Flüssigkeitsfarbe der Blase (null = Theme-Primary)</li>
 *   <li>{@code detail}   – optionaler Zusatztext für die aufgeklappte Detailkarte</li>
 * </ul>
 */
public class FBubbleItem {

    private final String id;
    private String label;
    private double value;
    private String category;
    private Color  color;
    private String detail;

    /** Minimaler Konstruktor. */
    public FBubbleItem(String id, String label, double value) {
        if (id == null || id.isEmpty()) throw new IllegalArgumentException("id required");
        this.id    = id;
        this.label = label != null ? label : id;
        this.value = value;
    }

    /** Vollständiger Konstruktor. */
    public FBubbleItem(String id, String label, double value,
                       String category, Color color, String detail) {
        this(id, label, value);
        this.category = category;
        this.color    = color;
        this.detail   = detail;
    }

    // ---- Getter / Setter ---------------------------------------------------

    public String getId()           { return id; }

    public String getLabel()        { return label; }
    public void   setLabel(String l){ this.label = l != null ? l : id; }

    public double getValue()        { return value; }
    public void   setValue(double v){ this.value = v; }

    public String getCategory()     { return category; }
    public void   setCategory(String c){ this.category = c; }

    /** Explizite Blasenfarbe oder {@code null} → Theme-gesteuert. */
    public Color  getColor()        { return color; }
    public void   setColor(Color c) { this.color = c; }

    public String getDetail()       { return detail; }
    public void   setDetail(String d){ this.detail = d; }

    @Override public String toString() {
        return "FBubbleItem[" + id + " label=" + label + " val=" + value + "]";
    }
}
