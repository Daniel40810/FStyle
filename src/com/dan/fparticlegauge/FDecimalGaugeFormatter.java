package com.dan.fparticlegauge;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Standard-{@link FGaugeLabelFormatter}: feste Nachkommastellen, optional
 * verkürzte Tick-Labels und automatische Tausender-Abkürzung (k / M).
 *
 * <p>JavaBean: public no-arg Konstruktor, Getter/Setter für alle Properties
 * &mdash; im GUI-Builder direkt konfigurierbar.</p>
 *
 * @author com.dan
 */
public class FDecimalGaugeFormatter implements FGaugeLabelFormatter {

    private int decimals = 0;
    private int tickDecimals = 0;
    private boolean compact = true;
    private String prefix = "";
    private String suffix = "";

    private DecimalFormat value;
    private DecimalFormat tick;
    private DecimalFormat compactFmt;

    public FDecimalGaugeFormatter() {
        rebuild();
    }

    public FDecimalGaugeFormatter(int decimals) {
        this.decimals = Math.max(0, decimals);
        rebuild();
    }

    // ============================================================== Presets

    /** Ganze Zahlen, kompakt (1200 → 1,2k). */
    public static FDecimalGaugeFormatter integer() {
        return new FDecimalGaugeFormatter(0);
    }

    /** Prozentwerte mit Suffix. */
    public static FDecimalGaugeFormatter percent() {
        FDecimalGaugeFormatter f = new FDecimalGaugeFormatter(0);
        f.setSuffix(" %");
        f.setCompact(false);
        return f;
    }

    /** Eine Nachkommastelle, keine Abkürzung. */
    public static FDecimalGaugeFormatter oneDecimal() {
        FDecimalGaugeFormatter f = new FDecimalGaugeFormatter(1);
        f.setCompact(false);
        return f;
    }

    // ============================================================== Vertrag

    @Override
    public String format(FParticleGauge gauge, double v, boolean isTick) {
        String s;
        if (compact && Math.abs(v) >= 1000.0) {
            // gekürzt immer mit höchstens einer Nachkommastelle: 1500 → "1,5k"
            if (Math.abs(v) >= 1000000.0) {
                s = compactFmt.format(v / 1000000.0) + "M";
            } else {
                s = compactFmt.format(v / 1000.0) + "k";
            }
        } else {
            s = (isTick ? tick : value).format(v);
        }
        return prefix + s + (isTick ? "" : suffix);
    }

    private void rebuild() {
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(Locale.GERMANY);
        value = new DecimalFormat(pattern(decimals), sym);
        tick = new DecimalFormat(pattern(tickDecimals), sym);
        compactFmt = new DecimalFormat("0.#", sym);
    }

    private static String pattern(int d) {
        if (d <= 0) return "0";
        StringBuilder sb = new StringBuilder("0.");
        for (int i = 0; i < d; i++) sb.append('0');
        return sb.toString();
    }

    // ============================================================== Properties

    public int getDecimals() { return decimals; }
    public void setDecimals(int d) { this.decimals = Math.max(0, d); rebuild(); }

    public int getTickDecimals() { return tickDecimals; }
    public void setTickDecimals(int d) { this.tickDecimals = Math.max(0, d); rebuild(); }

    /** Kürzt ab 1000 auf {@code k} bzw. {@code M}. */
    public boolean isCompact() { return compact; }
    public void setCompact(boolean b) { this.compact = b; }

    public String getPrefix() { return prefix; }
    public void setPrefix(String s) { this.prefix = s == null ? "" : s; }

    /** Nur an der Zentralanzeige, nicht an den Skalenmarken. */
    public String getSuffix() { return suffix; }
    public void setSuffix(String s) { this.suffix = s == null ? "" : s; }
}
