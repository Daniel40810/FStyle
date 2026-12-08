package com.dan.fliquidtabs;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FLiquidTabBar} und
 * {@link FLiquidTabs}.
 *
 * <p>Der Styler mutiert kein Model und startet keine Timer &mdash; er setzt
 * ausschließlich Farb-, Geometrie- und Animations-Properties.</p>
 *
 * <pre>{@code
 * FLiquidTabsStyler.playful().apply(tabs);   // zäher Tropfen, später Abriss
 * FLiquidTabsStyler.mercury().apply(bar);    // schwerer, träger, langer Faden
 * FLiquidTabsStyler.fromTheme().apply(tabs);
 * }</pre>
 *
 * @author com.dan
 */
public class FLiquidTabsStyler {

    // ---- Farben ----
    public Color liquidColorTop    = new Color(0x00, 0xB5, 0xAD);
    public Color liquidColorBottom = new Color(0x8B, 0x00, 0x24);
    public Color barColor          = new Color(0x1B, 0x25, 0x30);
    public Color glassRim          = new Color(140, 200, 255, 160);
    public Color glassBody         = new Color(180, 220, 255, 35);
    public Color glassHighlight    = new Color(255, 255, 255, 110);
    public Color shadowColor       = new Color(0, 0, 0, 90);
    public Color glowColor         = new Color(0x00, 0xB5, 0xAD, 120);
    public Color rippleColor       = new Color(200, 240, 255, 200);
    public Color textColor         = new Color(0x8F, 0xA9, 0xB6);
    public Color selectedTextColor = new Color(0xEA, 0xFB, 0xFF);
    public Color badgeColor        = new Color(0xB3, 0x00, 0x1B);
    public Color badgeTextColor    = new Color(0xFF, 0xF2, 0xF5);
    public Color accentColor       = new Color(0x00, 0xB5, 0xAD);
    public Color contentBackground = new Color(0x12, 0x14, 0x1E);
    public Color popupBackground   = new Color(0x16, 0x1F, 0x2A);
    public Color popupRim          = new Color(140, 200, 255, 150);

    // ---- Geometrie ----
    public int   barHeight      = 48;
    public int   tabPadX        = 16;
    public int   tabGap         = 4;
    public int   tabMarginY     = 6;
    public int   indicatorInset = 2;
    public int   iconSize       = 16;
    public int   iconGap        = 7;
    public int   accentHeight   = 3;
    public float rimStrokeWidth = 1.6f;
    public int   popupArc       = 14;
    public int   popupRowHeight = 34;

    // ---- Physik des Tropfens ----
    public double headStiffness       = 0.190;
    public double headDamping         = 0.520;
    public double tailStiffness       = 0.055;
    public double tailDamping         = 0.560;
    public double widthEase           = 0.220;
    public double wobbleAmount        = 0.240;
    public double wobbleDecay         = 0.905;
    public double wobbleSpeed         = 0.330;
    public double stretchFactor       = 0.014;
    public double breakDistanceFactor = 2.5;
    public double curvature           = 0.50;
    public double handleSize          = 2.4;
    public double hoverEaseIn         = 0.20;
    public double hoverEaseOut        = 0.14;
    public double scrollEase          = 0.22;

    // ---- Inhalts-Überblendung ----
    public boolean contentFadeEnabled = true;
    public double  contentFadeSpeed   = 0.150;
    public int     contentSlide       = 26;

    // ---- Flags ----
    public boolean indicatorGlow = true;
    public boolean splashOnBreak = true;
    public boolean rippleEnabled = true;

    public FLiquidTabsStyler() { }

    // ============================================================== Presets

    /** Standard: ReagenzglasBar / Laboratory Dark. */
    public static FLiquidTabsStyler laboratory() {
        return new FLiquidTabsStyler();
    }

    /**
     * Verspielt: zäher Tropfen, der spät abreißt, weit überschwingt und kräftig
     * nachwobbelt.
     */
    public static FLiquidTabsStyler playful() {
        FLiquidTabsStyler s = new FLiquidTabsStyler();
        s.headStiffness       = 0.150;
        s.headDamping         = 0.360;   // deutliches Überschwingen
        s.tailStiffness       = 0.032;   // Rest bleibt lange hängen
        s.tailDamping         = 0.520;
        s.breakDistanceFactor = 3.4;     // Faden hält länger
        s.curvature           = 0.62;
        s.handleSize          = 2.9;
        s.wobbleAmount        = 0.340;
        s.wobbleDecay         = 0.930;
        s.stretchFactor       = 0.022;
        s.contentSlide        = 40;
        s.contentFadeSpeed    = 0.115;
        return s;
    }

    /**
     * Quecksilber: schwer und träge, sehr langer Faden, kaum Wobble &mdash;
     * wirkt dicht und metallisch.
     */
    public static FLiquidTabsStyler mercury() {
        FLiquidTabsStyler s = new FLiquidTabsStyler();
        s.headStiffness       = 0.105;
        s.headDamping         = 0.470;
        s.tailStiffness       = 0.022;
        s.tailDamping         = 0.640;
        s.breakDistanceFactor = 4.6;
        s.curvature           = 0.72;
        s.handleSize          = 3.2;
        s.wobbleAmount        = 0.150;
        s.wobbleDecay         = 0.880;
        s.stretchFactor       = 0.028;
        s.liquidColorTop      = new Color(0xD8, 0xE6, 0xF0);
        s.liquidColorBottom   = new Color(0x6E, 0x82, 0x94);
        s.glowColor           = new Color(0xB8, 0xD4, 0xE8, 110);
        s.selectedTextColor   = new Color(0x10, 0x18, 0x22);
        s.accentColor         = new Color(0x9F, 0xB6, 0xC8);
        return s;
    }

    /** Sachlich: schneller, gedämpfter Wechsel ohne Faden und Spritzer. */
    public static FLiquidTabsStyler minimal() {
        FLiquidTabsStyler s = new FLiquidTabsStyler();
        s.headStiffness       = 0.300;
        s.headDamping         = 0.780;
        s.tailStiffness       = 0.300;
        s.tailDamping         = 0.780;
        s.breakDistanceFactor = 1.2;
        s.wobbleAmount        = 0.060;
        s.stretchFactor       = 0.0;
        s.indicatorGlow       = false;
        s.splashOnBreak       = false;
        s.contentSlide        = 12;
        s.contentFadeSpeed    = 0.26;
        return s;
    }

    /** Neon-Cyberpunk: Magenta/Cyan, harte Glows. */
    public static FLiquidTabsStyler neon() {
        FLiquidTabsStyler s = playful();
        s.liquidColorTop    = new Color(0xFF, 0x2B, 0xD6);
        s.liquidColorBottom = new Color(0x16, 0xF2, 0xE6);
        s.barColor          = new Color(0x17, 0x0A, 0x22);
        s.contentBackground = new Color(0x0A, 0x07, 0x10);
        s.popupBackground   = new Color(0x1C, 0x0D, 0x28);
        s.glowColor         = new Color(0xFF, 0x2B, 0xD6, 140);
        s.rippleColor       = new Color(255, 180, 250, 210);
        s.textColor         = new Color(0xB8, 0x9A, 0xD6);
        s.selectedTextColor = new Color(0x10, 0x06, 0x18);
        s.accentColor       = new Color(0xFF, 0x2B, 0xD6);
        s.badgeColor        = new Color(0x16, 0xF2, 0xE6);
        s.badgeTextColor    = new Color(0x10, 0x06, 0x18);
        return s;
    }

    /** Zieht Farben, Geometrie und Easing aus dem globalen {@link FTheme}. */
    public static FLiquidTabsStyler fromTheme() {
        FTheme t = FTheme.getInstance();
        FLiquidTabsStyler s = new FLiquidTabsStyler();
        s.liquidColorTop    = t.getPrimary();
        s.liquidColorBottom = t.getAccent();
        s.barColor          = t.getSurface();
        s.contentBackground = t.getBackground();
        s.popupBackground   = FColors.lighten(t.getSurface(), 0.05f);
        s.popupRim          = t.getGlassRim();
        s.glassRim          = t.getGlassRim();
        s.glassBody         = t.getGlassBody();
        s.glassHighlight    = t.getGlassHighlight();
        s.shadowColor       = t.getShadow();
        s.glowColor         = t.getGlow();
        s.rippleColor       = t.getRipple();
        s.textColor         = t.getTextMuted();
        s.selectedTextColor = t.getSelectionForeground();
        s.badgeColor        = t.getAccent();
        s.badgeTextColor    = t.getText();
        s.accentColor       = t.getPrimary();

        FAnimationConfig a = t.getAnimationConfig();
        s.hoverEaseIn  = a.hoverEaseIn;
        s.hoverEaseOut = a.hoverEaseOut;

        FGeometryConfig g = t.getGeometryConfig();
        s.rimStrokeWidth = g.rimStrokeWidth;
        s.accentHeight   = g.accentHeight;
        s.tabPadX        = g.padX + 4;
        s.popupArc       = g.arc;
        return s;
    }

    // ============================================================== apply

    /** Überträgt dieses Preset auf eine eigenständige Leiste. */
    public void apply(FLiquidTabBar b) {
        if (b == null) return;

        b.setLiquidColorTop(liquidColorTop);
        b.setLiquidColorBottom(liquidColorBottom);
        b.setBarColor(barColor);
        b.setGlassRim(glassRim);
        b.setGlassBody(glassBody);
        b.setGlassHighlight(glassHighlight);
        b.setShadowColor(shadowColor);
        b.setGlowColor(glowColor);
        b.setRippleColor(rippleColor);
        b.setTextColor(textColor);
        b.setSelectedTextColor(selectedTextColor);
        b.setBadgeColor(badgeColor);
        b.setBadgeTextColor(badgeTextColor);
        b.setAccentColor(accentColor);

        b.setBarHeight(barHeight);
        b.setTabPadX(tabPadX);
        b.setTabGap(tabGap);
        b.setTabMarginY(tabMarginY);
        b.setIndicatorInset(indicatorInset);
        b.setIconSize(iconSize);
        b.setIconGap(iconGap);
        b.setAccentHeight(accentHeight);
        b.setRimStrokeWidth(rimStrokeWidth);

        b.setHeadStiffness(headStiffness);
        b.setHeadDamping(headDamping);
        b.setTailStiffness(tailStiffness);
        b.setTailDamping(tailDamping);
        b.setWidthEase(widthEase);
        b.setWobbleAmount(wobbleAmount);
        b.setWobbleDecay(wobbleDecay);
        b.setWobbleSpeed(wobbleSpeed);
        b.setStretchFactor(stretchFactor);
        b.setBreakDistanceFactor(breakDistanceFactor);
        b.setCurvature(curvature);
        b.setHandleSize(handleSize);
        b.setHoverEaseIn(hoverEaseIn);
        b.setHoverEaseOut(hoverEaseOut);
        b.setScrollEase(scrollEase);

        b.setIndicatorGlow(indicatorGlow);
        b.setSplashOnBreak(splashOnBreak);
        b.setRippleEnabled(rippleEnabled);

        b.setFont(FTheme.getInstance().getFont(FFontRole.BUTTON));
    }

    /** Überträgt dieses Preset auf den Container inklusive seiner Leiste. */
    public void apply(FLiquidTabs t) {
        if (t == null) return;
        apply(t.getBar());
        t.setContentBackground(contentBackground);
        t.setPopupBackground(popupBackground);
        t.setPopupRim(popupRim);
        t.setPopupArc(popupArc);
        t.setPopupRowHeight(popupRowHeight);
        t.setContentFadeEnabled(contentFadeEnabled);
        t.setContentFadeSpeed(contentFadeSpeed);
        t.setContentSlide(contentSlide);
        t.setFont(FTheme.getInstance().getFont(FFontRole.BUTTON));
    }
}
