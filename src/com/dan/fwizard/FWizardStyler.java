package com.dan.fwizard;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FWizard}. Mutiert keine
 * Models, startet keine Timer — setzt nur Bean-Properties in einem Aufruf.
 */
public final class FWizardStyler {

    public FWizardIndicatorStyle indicatorStyle = FWizardIndicatorStyle.DOTS;
    public boolean showStepTitles = true;
    public boolean animated = true;

    public FWizardStyler() {
    }

    public void apply(FWizard wizard) {
        wizard.setIndicatorStyle(indicatorStyle);
        wizard.setShowStepTitles(showStepTitles);
        wizard.setAnimated(animated);
    }

    public FWizard build() {
        FWizard w = new FWizard();
        apply(w);
        return w;
    }

    /** Standard: Punkte + Schritt-Titel darunter. */
    public static FWizardStyler standard() {
        return new FWizardStyler();
    }

    /** Kompakt für schmale Dialoge: nur Punkte, keine Titel. */
    public static FWizardStyler compact() {
        FWizardStyler s = new FWizardStyler();
        s.showStepTitles = false;
        return s;
    }

    /** Nummerierte Kreise + Titel — z. B. für längere Import-/Setup-Abläufe. */
    public static FWizardStyler numbered() {
        FWizardStyler s = new FWizardStyler();
        s.indicatorStyle = FWizardIndicatorStyle.NUMBERED;
        return s;
    }
}
