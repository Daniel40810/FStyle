package com.dan.fchargebutton;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import java.awt.Color;
import java.lang.ref.WeakReference;

/**
 * Wiederverwendbares Preset für {@link FChargeButton}.
 *
 * <p>Bündelt die drei Achsen der Komponente: <b>Optik</b> (Variante, Geometrie,
 * Leuchten), <b>Energiehaushalt</b> (Ladedauer, Stufen, Leckstrom, Zündverhalten)
 * und <b>Entladungscharakter</b> (Bogenrate, Zackigkeit).</p>
 *
 * <pre>{@code
 * FChargeButtonStyler.deploy().apply(deployButton);   // 3 Stufen, langsam, scharf halten
 * FChargeButtonStyler.gauge().apply(akkuAnzeige);     // reine Anzeige, kein Laden
 * FChargeButtonStyler.bindTheme(button);              // live am FTheme
 * }</pre>
 *
 * @author com.dan
 */
public class FChargeButtonStyler {

    // ---- Optik ----
    public FChargeButtonVariant variant = FChargeButtonVariant.PRIMARY;
    public int    arc            = 16;
    public int    padX           = 22;
    public int    padY           = 10;
    public int    glowMargin     = 10;
    public float  rimStrokeWidth = 1.7f;
    public double glowIntensity  = 0.90;
    public Color  fillColorLow   = null;
    public Color  fillColorHigh  = null;
    public Color  arcColor       = null;

    // ---- Energiehaushalt ----
    public int     stages            = 1;
    public int     chargeDurationMs  = 1400;
    public int     dischargeDurationMs = 420;
    public double  leakRate          = 0.0;
    public int     detentFrames      = 9;
    public boolean chargeInteractive = true;
    public boolean autoIgniteOnFull  = true;

    // ---- Entladungscharakter ----
    public double  arcRate   = 0.35;
    public int     arcDetail = 5;
    public double  arcJitter = 9.0;

    // ---- Sichtbarkeiten ----
    public boolean arcsVisible       = true;
    public boolean bubblesVisible    = true;
    public boolean ticksVisible      = true;
    public boolean electrodesVisible = true;
    public boolean showLevelText     = false;

    public FChargeButtonStyler() { }

    // ============================================================== Anwenden

    /** Überträgt das komplette Preset auf {@code b}. */
    public void apply(FChargeButton b) {
        if (b == null) return;

        b.setVariant(variant);
        b.setArc(arc);
        b.setPadX(padX);
        b.setPadY(padY);
        b.setGlowMargin(glowMargin);
        b.setRimStrokeWidth(rimStrokeWidth);
        b.setGlowIntensity(glowIntensity);
        b.setFillColorLow(fillColorLow);
        b.setFillColorHigh(fillColorHigh);
        b.setArcColor(arcColor);

        b.setStages(stages);
        b.setChargeDurationMs(chargeDurationMs);
        b.setDischargeDurationMs(dischargeDurationMs);
        b.setLeakRate(leakRate);
        b.setDetentFrames(detentFrames);
        b.setChargeInteractive(chargeInteractive);
        b.setAutoIgniteOnFull(autoIgniteOnFull);

        b.setArcRate(arcRate);
        b.setArcDetail(arcDetail);
        b.setArcJitter(arcJitter);

        b.setArcsVisible(arcsVisible);
        b.setBubblesVisible(bubblesVisible);
        b.setTicksVisible(ticksVisible);
        b.setElectrodesVisible(electrodesVisible);
        b.setShowLevelText(showLevelText);
    }

    // ============================================================== Presets

    /** Standard: eine Stufe, mittlere Ladedauer, zündet bei 100&nbsp;%. */
    public static FChargeButtonStyler primary() {
        return new FChargeButtonStyler();
    }

    /**
     * Deployment: drei Raststufen, gemächliches Laden, und bei voll bleibt er
     * <b>scharf</b> stehen &mdash; erst ein bewusstes Antippen zündet.
     */
    public static FChargeButtonStyler deploy() {
        FChargeButtonStyler s = new FChargeButtonStyler();
        s.variant          = FChargeButtonVariant.ACCENT;
        s.stages           = 3;
        s.chargeDurationMs = 2400;
        s.autoIgniteOnFull = false;
        s.detentFrames     = 12;
        s.showLevelText    = true;
        return s;
    }

    /** Destruktiv: schnell geladen, sofort gezündet, kräftige Lichtbögen. */
    public static FChargeButtonStyler danger() {
        FChargeButtonStyler s = new FChargeButtonStyler();
        s.variant          = FChargeButtonVariant.DANGER;
        s.chargeDurationMs = 1100;
        s.arcRate          = 0.55;
        s.arcJitter        = 12.0;
        s.arcDetail        = 6;
        s.glowIntensity    = 1.10;
        return s;
    }

    /** Bestätigung: zwei Stufen, ruhige Bögen. */
    public static FChargeButtonStyler confirm() {
        FChargeButtonStyler s = new FChargeButtonStyler();
        s.variant          = FChargeButtonVariant.SUCCESS;
        s.stages           = 2;
        s.chargeDurationMs = 1000;
        s.arcRate          = 0.22;
        return s;
    }

    /**
     * Flüchtig: der Kondensator hält nicht &mdash; wer aufhört zu laden,
     * verliert den Pegel wieder. Fühlt sich nach echter Anstrengung an.
     */
    public static FChargeButtonStyler volatileCap() {
        FChargeButtonStyler s = new FChargeButtonStyler();
        s.variant          = FChargeButtonVariant.PLASMA;
        s.chargeDurationMs = 1600;
        s.leakRate         = 0.55;
        s.arcRate          = 0.40;
        return s;
    }

    /**
     * Reine Anzeige: kein Laden durch den Nutzer, keine Elektroden, keine
     * Bögen &mdash; nur Pegel, Meniskus, Bläschen und Prozentwert. Der Pegel
     * kommt von außen über {@code setLevel(...)} oder ein eigenes Model.
     */
    public static FChargeButtonStyler gauge() {
        FChargeButtonStyler s = new FChargeButtonStyler();
        s.variant           = FChargeButtonVariant.PLASMA;
        s.chargeInteractive = false;
        s.arcsVisible       = false;
        s.electrodesVisible = false;
        s.showLevelText     = true;
        s.arc               = 10;
        s.glowIntensity     = 0.70;
        return s;
    }

    // ============================================================== FTheme

    /** Zieht Farben, Schrift, Geometrie und Easing einmalig aus dem {@link FTheme}. */
    public static void styleFromTheme(FChargeButton b) {
        if (b == null) return;
        FTheme t = FTheme.getInstance();

        b.setGlassRim(t.getGlassRim());
        b.setGlassBody(t.getGlassBody());
        b.setGlassHighlight(t.getGlassHighlight());
        b.setShadowColor(t.getShadow());
        b.setNormalTextColor(t.getText());
        b.setHoverTextColor(FColors.lighten(t.getText(), 0.20f));
        b.setTickColor(FColors.withAlpha(t.getTextMuted(), 0.55f));
        b.setFillColorLow(FColors.darken(t.getAccent(), 0.25f));
        b.setFillColorHigh(FColors.lighten(t.getPrimary(), 0.25f));
        b.setArcColor(FColors.lighten(t.getPrimary(), 0.55f));
        b.setFont(t.getFont(FFontRole.BUTTON));

        FGeometryConfig g = t.getGeometryConfig();
        b.setArc(g.arc);
        b.setPadX(g.padX + 8);
        b.setPadY(g.padY + 1);
        b.setRimStrokeWidth(g.rimStrokeWidth);

        FAnimationConfig a = t.getAnimationConfig();
        b.setHoverEaseIn(a.hoverEaseIn);
        b.setHoverEaseOut(a.hoverEaseOut);
    }

    /**
     * Wie {@link #styleFromTheme(FChargeButton)}, hängt den Button aber per
     * <i>schwacher</i> Referenz an den Theme-Singleton: bei jeder Änderung wird
     * neu gestylt, nach dem GC meldet sich der Listener selbst ab.
     */
    public static FTheme.ThemeListener bindTheme(final FChargeButton b) {
        styleFromTheme(b);
        final WeakReference<FChargeButton> ref = new WeakReference<FChargeButton>(b);
        final FTheme.ThemeListener[] holder = new FTheme.ThemeListener[1];
        FTheme.ThemeListener l = new FTheme.ThemeListener() {
            @Override public void themeChanged(FTheme theme) {
                FChargeButton btn = ref.get();
                if (btn == null) {
                    theme.removeThemeListener(holder[0]);
                    return;
                }
                styleFromTheme(btn);
            }
        };
        holder[0] = l;
        FTheme.getInstance().addThemeListener(l);
        return l;
    }

    // ============================================================== Bean-Zugriff

    public FChargeButtonVariant getVariant() { return variant; }
    public void setVariant(FChargeButtonVariant v) { if (v != null) variant = v; }

    public int getStages() { return stages; }
    public void setStages(int v) { stages = v; }

    public int getChargeDurationMs() { return chargeDurationMs; }
    public void setChargeDurationMs(int v) { chargeDurationMs = v; }

    public double getLeakRate() { return leakRate; }
    public void setLeakRate(double v) { leakRate = v; }

    public boolean isChargeInteractive() { return chargeInteractive; }
    public void setChargeInteractive(boolean b) { chargeInteractive = b; }

    public boolean isAutoIgniteOnFull() { return autoIgniteOnFull; }
    public void setAutoIgniteOnFull(boolean b) { autoIgniteOnFull = b; }

    /** Tiefe Kopie. */
    public FChargeButtonStyler copy() {
        FChargeButtonStyler s = new FChargeButtonStyler();
        s.variant             = variant;
        s.arc                 = arc;
        s.padX                = padX;
        s.padY                = padY;
        s.glowMargin          = glowMargin;
        s.rimStrokeWidth      = rimStrokeWidth;
        s.glowIntensity       = glowIntensity;
        s.fillColorLow        = fillColorLow;
        s.fillColorHigh       = fillColorHigh;
        s.arcColor            = arcColor;
        s.stages              = stages;
        s.chargeDurationMs    = chargeDurationMs;
        s.dischargeDurationMs = dischargeDurationMs;
        s.leakRate            = leakRate;
        s.detentFrames        = detentFrames;
        s.chargeInteractive   = chargeInteractive;
        s.autoIgniteOnFull    = autoIgniteOnFull;
        s.arcRate             = arcRate;
        s.arcDetail           = arcDetail;
        s.arcJitter           = arcJitter;
        s.arcsVisible         = arcsVisible;
        s.bubblesVisible      = bubblesVisible;
        s.ticksVisible        = ticksVisible;
        s.electrodesVisible   = electrodesVisible;
        s.showLevelText       = showLevelText;
        return s;
    }
}
