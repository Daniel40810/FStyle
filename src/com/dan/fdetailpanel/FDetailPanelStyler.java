package com.dan.fdetailpanel;

import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Preset-Styler für {@link FDetailPanel} (Model/Enum/Styler-Trennung).
 * Setzt nur Properties, mutiert kein Modell, startet keine Timer.
 */
public final class FDetailPanelStyler {

    public Color liquidTop = FTheme.getInstance().getPrimary();
    public Color liquidBottom = FTheme.getInstance().getAccent();
    public int rowHeight = 44;
    public int cardArc = 16;
    public boolean showFooter = true;
    public boolean introEnabled = true;
    public double easeIn = 0.20;
    public double easeOut = 0.14;
    public double pulseSpeed = 0.055;

    public FDetailPanelStyler() {
    }

    public void apply(FDetailPanel p) {
        p.setLiquidTop(liquidTop);
        p.setLiquidBottom(liquidBottom);
        p.setRowHeight(rowHeight);
        p.setCardArc(cardArc);
        p.setShowFooter(showFooter);
        p.setIntroEnabled(introEnabled);
        p.setEaseIn(easeIn);
        p.setEaseOut(easeOut);
        p.setPulseSpeed(pulseSpeed);
    }

    /** Erzeugt + stylt + befüllt in einem Zug. */
    public FDetailPanel build(FDetailModel model) {
        FDetailPanel p = new FDetailPanel();
        apply(p);
        p.setModel(model);
        return p;
    }

    /** Standard: Karten-Detailansicht (Tdf-Map Feature-Details). */
    public static FDetailPanelStyler feature() {
        return new FDetailPanelStyler();
    }

    /** Kompakt: engere Zeilen, kein Footer — reine Anzeige (Audit/Inspector). */
    public static FDetailPanelStyler inspector() {
        FDetailPanelStyler s = new FDetailPanelStyler();
        s.rowHeight = 34;
        s.cardArc = 12;
        s.showFooter = false;
        s.pulseSpeed = 0.03;
        return s;
    }

    /** Auffällig: größere Zeilen, schnellerer Puls — Dashboard-Highlight. */
    public static FDetailPanelStyler showcase() {
        FDetailPanelStyler s = new FDetailPanelStyler();
        s.rowHeight = 50;
        s.cardArc = 20;
        s.pulseSpeed = 0.09;
        s.easeIn = 0.26;
        return s;
    }
}
