package com.dan.flistbox;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FListBox} (Styler-Prinzip:
 * setzt nur Properties, mutiert kein Model, startet keine Timer).
 *
 * <pre>{@code
 * FProductListStyler.cards().apply(myList);
 * }</pre>
 *
 * @author com.dan
 */
public final class FProductListStyler {

    public FListVariant    variant       = FListVariant.CARD;
    public FListDensity    density       = FListDensity.REGULAR;
    public FSelectionStyle selectionStyle = FSelectionStyle.FILL;
    public int   arc            = 14;
    public float accentBarWidth = 4f;
    public float selectionAlpha = 130f;
    public float hoverAlpha     = 55f;

    public FProductListStyler() { }

    public void apply(FListBox<?> list) {
        list.setVariant(variant);
        list.setDensity(density);
        list.setSelectionStyle(selectionStyle);
        list.setArc(arc);
        list.setAccentBarWidth(accentBarWidth);
        list.setSelectionFillAlpha(selectionAlpha);
        list.setHoverFillAlpha(hoverAlpha);
    }

    // ---- statische Presets ----

    /** Glas-Karten mit voller Füllung (Standard-Produktlook). */
    public static FProductListStyler cards() {
        return new FProductListStyler();
    }

    /** Kompakte, randlose Zeilen mit Akzent-Balken (Tabellen-/Menü-Look). */
    public static FProductListStyler plain() {
        FProductListStyler s = new FProductListStyler();
        s.variant = FListVariant.PLAIN;
        s.density = FListDensity.COMPACT;
        s.selectionStyle = FSelectionStyle.BAR;
        s.arc = 8;
        return s;
    }

    /** Pillen mit Glow-Selektion (Sidebar-/Navigations-Look). */
    public static FProductListStyler navigation() {
        FProductListStyler s = new FProductListStyler();
        s.variant = FListVariant.PILL;
        s.density = FListDensity.COMFORTABLE;
        s.selectionStyle = FSelectionStyle.GLOW;
        s.accentBarWidth = 3f;
        return s;
    }
}
