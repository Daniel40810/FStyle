package com.dan.fflowfunnel;

import java.awt.Color;

/**
 * Eine Kammer (Stufe) im {@link FFlowFunnel}-Pipeline.
 *
 * <p>Jede Kammer hat:
 * <ul>
 *   <li>{@code label}    – Bezeichnung (z.B. "Leads", "Qualifiziert")</li>
 *   <li>{@code total}    – Eingehende Einheiten (bestimmt relative Trichterbreite)</li>
 *   <li>{@code throughput} – Weitergehende Einheiten (≤ total; Rest = Abbrüche)</li>
 *   <li>{@code color}    – Partikelfarbe dieser Kammer (null = Theme-Palette)</li>
 *   <li>{@code unit}     – Einheitenbezeichnung (z.B. "Leads", "€", "Anfragen")</li>
 *   <li>{@code detail}   – Freitext für Hover-Popup</li>
 * </ul>
 *
 * <p>Abbruch-Rate = (total − throughput) / total.
 * Abbrüche rieseln als Tropfen seitlich aus dem Trichter heraus.
 */
public class FFunnelStage {

    private String  label;
    private double  total;
    private double  throughput;
    private Color   color;
    private String  unit;
    private String  detail;

    /** Einfacher Konstruktor (kein Abbruch). */
    public FFunnelStage(String label, double total) {
        this(label, total, total, null, null, null);
    }

    /** Konstruktor mit Durchsatz (Abbrüche = total − throughput). */
    public FFunnelStage(String label, double total, double throughput) {
        this(label, total, throughput, null, null, null);
    }

    /** Vollständiger Konstruktor. */
    public FFunnelStage(String label, double total, double throughput,
                        Color color, String unit, String detail) {
        if (label == null || label.isEmpty()) throw new IllegalArgumentException("label required");
        if (total <= 0) throw new IllegalArgumentException("total must be > 0");
        this.label      = label;
        this.total      = total;
        this.throughput = Math.max(0, Math.min(total, throughput));
        this.color      = color;
        this.unit       = unit != null ? unit : "";
        this.detail     = detail != null ? detail : "";
    }

    // ---- Getters / Setters -------------------------------------------------

    public String getLabel()               { return label; }
    public void   setLabel(String l)       { this.label = l != null && !l.isEmpty() ? l : label; }

    public double getTotal()               { return total; }
    public void   setTotal(double t)       { this.total = Math.max(0.01, t); clampThroughput(); }

    public double getThroughput()          { return throughput; }
    public void   setThroughput(double t)  { this.throughput = Math.max(0, Math.min(total, t)); }

    public Color  getColor()               { return color; }
    public void   setColor(Color c)        { this.color = c; }

    public String getUnit()                { return unit; }
    public void   setUnit(String u)        { this.unit = u != null ? u : ""; }

    public String getDetail()              { return detail; }
    public void   setDetail(String d)      { this.detail = d != null ? d : ""; }

    /** Abbruchrate 0..1. */
    public double getDropRate()            { return (total - throughput) / total; }

    /** Abbruch-Absolutwert. */
    public double getDropCount()           { return total - throughput; }

    /** Konversionsrate als Prozent-String. */
    public String getConversionPct()       { return String.format("%.0f%%", throughput / total * 100); }

    private void clampThroughput()         { throughput = Math.min(throughput, total); }

    @Override public String toString() {
        return "FFunnelStage[" + label + " " + throughput + "/" + total + "]";
    }
}
