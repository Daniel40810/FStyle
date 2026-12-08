package com.dan.fspectrumpicker;

import java.awt.Color;

/**
 * Ein benannter Wellenlängenabschnitt der {@link FSpectrumPicker}-Skala.
 *
 * <p>Bänder werden als schwach getönte Zonen hinter dem Spektralbalken gezeichnet
 * und über der Skala beschriftet &mdash; etwa "UV", "Sichtbar", "NIR" oder
 * fachliche Gruppen wie "Alkalimetalle". Sie sind rein dekorativ/orientierend und
 * beeinflussen die Auswahl nicht.</p>
 *
 * @author com.dan
 */
public class FSpectrumBand {

    private String name = "";
    private double from;
    private double to;
    private Color  tint;

    public FSpectrumBand() { }

    public FSpectrumBand(String name, double from, double to) {
        setName(name);
        setRange(from, to);
    }

    public FSpectrumBand(String name, double from, double to, Color tint) {
        this(name, from, to);
        this.tint = tint;
    }

    /** Die üblichen Abschnitte des optischen Spektrums. */
    public static FSpectrumBand[] optical() {
        return new FSpectrumBand[] {
            new FSpectrumBand("UV",        200.0,  380.0, new Color(0x7A, 0x4A, 0xC8)),
            new FSpectrumBand("Sichtbar",  380.0,  750.0, new Color(0x00, 0xB5, 0xAD)),
            new FSpectrumBand("NIR",       750.0, 1400.0, new Color(0xB3, 0x3A, 0x2A))
        };
    }

    /** Anzeigename. */
    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? "" : name; }

    /** Untere Grenze in nm. */
    public double getFrom() { return from; }
    public void setFrom(double from) { this.from = from; }

    /** Obere Grenze in nm. */
    public double getTo() { return to; }
    public void setTo(double to) { this.to = to; }

    /** Setzt beide Grenzen, sortiert sie bei Bedarf. */
    public void setRange(double from, double to) {
        this.from = Math.min(from, to);
        this.to   = Math.max(from, to);
    }

    /** Tönung der Zone; {@code null} nutzt die Styler-Bandfarbe. */
    public Color getTint() { return tint; }
    public void setTint(Color tint) { this.tint = tint; }

    /** {@code true}, wenn {@code nm} in diesem Band liegt. */
    public boolean contains(double nm) { return nm >= from && nm <= to; }

    @Override
    public String toString() { return name; }
}
