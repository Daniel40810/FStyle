package com.dan.fdatastream;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import java.lang.ref.WeakReference;

/**
 * Überträgt das globale {@link FTheme} auf {@link FDataStream} — extern, ohne
 * die Komponente selbst an das Theme zu koppeln (Styler-Prinzip der
 * F-Bibliothek).
 *
 * <pre>
 * FDataStreamStyler.style(stream);          // einmalig
 * FDataStreamStyler.bind(stream);           // live, folgt Theme-Wechseln
 * FDataStreamStyler.compact().apply(stream) // Preset
 * </pre>
 *
 * @author com.dan
 */
public class FDataStreamStyler {

    /** Variante, die das Preset setzt. */
    public FDataStreamVariant variant = FDataStreamVariant.GLASS;
    /** Kopfzeile anzeigen. */
    public boolean headerVisible = true;
    /** Höhe des Detailbereichs. */
    public int detailHeight = 96;
    /** Federhärte des Spring-Sorts. */
    public double stiffness = 0.26d;
    /** Dämpfung des Spring-Sorts (kleiner = mehr Overshoot). */
    public double damping = 0.72d;
    /** Verzögerung pro Zeile beim gestaffelten Auftritt. */
    public int staggerTicks = 3;

    public FDataStreamStyler() { }

    // ----------------------------------------------------------- Presets

    /** Standard: volles Glas, weiche Feder. */
    public static FDataStreamStyler glass() {
        return new FDataStreamStyler();
    }

    /** Kompakt und schnell — für viele Zeilen. */
    public static FDataStreamStyler compact() {
        FDataStreamStyler s = new FDataStreamStyler();
        s.variant = FDataStreamVariant.DENSE;
        s.detailHeight = 72;
        s.stiffness = 0.34d;
        s.damping = 0.66d;
        s.staggerTicks = 1;
        return s;
    }

    /** Ruhig und flach — kein Schatten, kein Glanz, wenig Bewegung. */
    public static FDataStreamStyler minimal() {
        FDataStreamStyler s = new FDataStreamStyler();
        s.variant = FDataStreamVariant.MINIMAL;
        s.detailHeight = 80;
        s.stiffness = 0.30d;
        s.damping = 0.85d;
        s.staggerTicks = 0;
        return s;
    }

    // ------------------------------------------------------------ apply

    /** Wendet dieses Preset plus die aktuellen Theme-Farben an. */
    public void apply(FDataStream stream) {
        if (stream == null) return;
        stream.setVariant(variant);
        stream.setHeaderVisible(headerVisible);
        stream.setDetailHeight(detailHeight);
        stream.getAnimator().setStiffness(stiffness);
        stream.getAnimator().setDamping(damping);
        stream.getAnimator().setStaggerTicks(staggerTicks);
        style(stream);
    }

    /** Überträgt den aktuellen Theme-Zustand einmalig auf {@code stream}. */
    public static void style(FDataStream stream) {
        if (stream == null) return;
        FTheme t = FTheme.getInstance();

        stream.setBackgroundColor(t.getBackground());
        stream.setBodyColor(t.getSurface());
        stream.setRimColor(t.getGlassRim());
        stream.setShadowColor(t.getShadow());
        stream.setTextColor(t.getText());
        stream.setMutedColor(t.getTextMuted());
        stream.setPrimaryColor(t.getPrimary());
        stream.setAccentColor(t.getAccent());
        stream.setShineColor(t.getGlassHighlight());

        stream.setValueFont(t.getFont(FFontRole.BODY));
        stream.setHeaderFont(t.getFont(FFontRole.CAPTION));
        stream.setSmallFont(t.getFont(FFontRole.CAPTION));

        FGeometryConfig g = t.getGeometryConfig();
        stream.setPadX(g.padX + 2);
        stream.setLaneGap(g.padX);

        FAnimationConfig a = t.getAnimationConfig();
        stream.getAnimator().setHoverEase(a.hoverEaseIn);
        stream.getAnimator().setExpandEase(a.hoverEaseIn);
        stream.getAnimator().setFillEase(a.rippleSpeed);
        stream.getAnimator().setSweepSpeed(Math.max(0.02d, a.rippleSpeed * 0.55d));

        // Lane-Farben, die noch keine eigene haben, auf einen Verlauf legen
        int n = stream.getLanes().size();
        int barIndex = 0;
        for (int i = 0; i < n; i++) {
            FLane lane = stream.getLanes().get(i);
            if (lane.getType() == FLaneType.LIQUID_BAR && lane.getBarColor() == null) {
                float f = (n <= 1) ? 0f : Math.min(1f, barIndex * 0.35f);
                lane.setBarColor(FColors.blend(t.getPrimary(), t.getAccent(), f));
                barIndex++;
            }
        }
        stream.repaint();
    }

    /**
     * Registriert einen <b>schwachen</b> Theme-Listener: der Stream folgt jedem
     * Theme-Wechsel und der Listener meldet sich selbst ab, sobald die
     * Komponente vom GC eingesammelt wurde (kein Leak über den Singleton).
     */
    public static void bind(final FDataStream stream) {
        if (stream == null) return;
        style(stream);
        final WeakReference<FDataStream> ref = new WeakReference<FDataStream>(stream);
        final FTheme theme = FTheme.getInstance();
        theme.addThemeListener(new FTheme.ThemeListener() {
            @Override public void themeChanged(FTheme t) {
                FDataStream s = ref.get();
                if (s == null) {
                    theme.removeThemeListener(this);
                    return;
                }
                style(s);
            }
        });
    }
}
