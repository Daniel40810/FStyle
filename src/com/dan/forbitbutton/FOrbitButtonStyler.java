package com.dan.forbitbutton;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import java.awt.Color;
import java.lang.ref.WeakReference;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FOrbitButton}.
 *
 * <p>Hält den Button schlank: alle Farb-, Geometrie- und Animationswerte eines
 * Erscheinungsbilds liegen hier und werden in <b>einem</b> Aufruf übertragen
 * ({@link #apply(FOrbitButton)}). Der Styler mutiert keine Models und startet
 * keine Timer &mdash; er setzt ausschließlich Properties.</p>
 *
 * <pre>{@code
 * FOrbitButtonStyler.danger().apply(deleteButton);   // fertiges Preset
 *
 * FOrbitButtonStyler s = new FOrbitButtonStyler();   // eigenes Preset
 * s.variant      = FOrbitButtonVariant.ACCENT;
 * s.trajectory   = FOrbitTrajectory.LEMNISCATE;
 * s.orbiterCount = 5;
 * s.apply(myButton);
 *
 * FOrbitButtonStyler.bindTheme(myButton);            // live am FTheme hängen
 * }</pre>
 *
 * <p>JavaBean-tauglich: public no-arg Konstruktor, public Felder plus
 * Getter/Setter für die Palette.</p>
 *
 * @author com.dan
 */
public class FOrbitButtonStyler {

    // ---- Identität ----
    public FOrbitButtonVariant variant    = FOrbitButtonVariant.PRIMARY;
    public FOrbitTrajectory    trajectory = FOrbitTrajectory.ELLIPSE;

    // ---- Orbit ----
    public int    orbiterCount  = 3;
    public double orbitSpeed    = 0.0055;
    public double particleSize  = 3.2;
    public double glowIntensity = 0.90;
    public int    trailLength   = 8;
    public double parallax      = 0.35;

    // ---- Geometrie ----
    public int   arc            = 18;
    public int   padX           = 20;
    public int   padY           = 9;
    public int   orbitMargin    = 16;
    public int   ringGap        = 8;
    public float rimStrokeWidth = 1.6f;

    // ---- Charge ----
    public boolean chargeRequired   = false;
    public int     chargeDurationMs = 900;
    public float   chargeArcWidth   = 3.2f;
    public Color   chargeColor      = null;

    // ---- Farb-Overrides (null = aus der Variante) ----
    public Color particleColorA = null;
    public Color particleColorB = null;

    public FOrbitButtonStyler() { }

    // ============================================================== Anwenden

    /** Überträgt das komplette Preset auf {@code b}. */
    public void apply(FOrbitButton b) {
        if (b == null) return;

        b.setVariant(variant);
        b.setTrajectory(trajectory);

        b.setOrbiterCount(orbiterCount);
        b.setOrbitSpeed(orbitSpeed);
        b.setParticleSize(particleSize);
        b.setGlowIntensity(glowIntensity);
        b.setTrailLength(trailLength);
        b.setParallax(parallax);

        b.setArc(arc);
        b.setPadX(padX);
        b.setPadY(padY);
        b.setOrbitMargin(orbitMargin);
        b.setRingGap(ringGap);
        b.setRimStrokeWidth(rimStrokeWidth);

        b.setChargeRequired(chargeRequired);
        b.setChargeDurationMs(chargeDurationMs);
        b.setChargeArcWidth(chargeArcWidth);
        b.setChargeColor(chargeColor);

        b.setParticleColorA(particleColorA);
        b.setParticleColorB(particleColorB);
    }

    // ============================================================== Presets

    /** Standardaktion: ruhiger Dreier-Orbit auf einer Ellipse. */
    public static FOrbitButtonStyler primary() {
        return new FOrbitButtonStyler();
    }

    /** Sekundäraktion: fast transparent, feiner Zweier-Orbit. */
    public static FOrbitButtonStyler ghost() {
        FOrbitButtonStyler s = new FOrbitButtonStyler();
        s.variant       = FOrbitButtonVariant.GHOST;
        s.orbiterCount  = 2;
        s.orbitSpeed    = 0.0040;
        s.particleSize  = 2.4;
        s.glowIntensity = 0.70;
        s.trailLength   = 5;
        return s;
    }

    /** Destruktive Aktion: Ladebogen erzwingen, damit nichts versehentlich zündet. */
    public static FOrbitButtonStyler danger() {
        FOrbitButtonStyler s = new FOrbitButtonStyler();
        s.variant          = FOrbitButtonVariant.DANGER;
        s.trajectory       = FOrbitTrajectory.SQUIRCLE;
        s.orbiterCount     = 4;
        s.orbitSpeed       = 0.0070;
        s.chargeRequired   = true;
        s.chargeDurationMs = 1100;
        s.chargeArcWidth   = 3.6f;
        return s;
    }

    /** Bestätigung: grüner Orbit, kurzer Ladebogen. */
    public static FOrbitButtonStyler success() {
        FOrbitButtonStyler s = new FOrbitButtonStyler();
        s.variant          = FOrbitButtonVariant.SUCCESS;
        s.orbiterCount     = 4;
        s.chargeRequired   = true;
        s.chargeDurationMs = 700;
        return s;
    }

    /** Blickfang: Acht-Bahn, fünf Satelliten, kräftiges Leuchten. */
    public static FOrbitButtonStyler hero() {
        FOrbitButtonStyler s = new FOrbitButtonStyler();
        s.variant       = FOrbitButtonVariant.ACCENT;
        s.trajectory    = FOrbitTrajectory.LEMNISCATE;
        s.orbiterCount  = 5;
        s.orbitSpeed    = 0.0065;
        s.particleSize  = 3.8;
        s.glowIntensity = 1.10;
        s.trailLength   = 11;
        s.arc           = 999;      // Kapsel
        s.orbitMargin   = 20;
        s.padX          = 26;
        s.padY          = 11;
        return s;
    }

    // ============================================================== FTheme-Kopplung

    /** Zieht Farben, Geometrie und Easing einmalig aus dem {@link FTheme}. */
    public static void styleFromTheme(FOrbitButton b) {
        if (b == null) return;
        FTheme t = FTheme.getInstance();

        b.setGlassRim(t.getGlassRim());
        b.setGlassBody(t.getGlassBody());
        b.setGlassHighlight(t.getGlassHighlight());
        b.setShadowColor(t.getShadow());
        b.setNormalTextColor(t.getText());
        b.setHoverTextColor(FColors.lighten(t.getText(), 0.20f));
        b.setParticleColorA(FColors.lighten(t.getPrimary(), 0.45f));
        b.setParticleColorB(FColors.lighten(t.getAccent(), 0.35f));
        b.setChargeColor(FColors.lighten(t.getPrimary(), 0.30f));

        b.setFont(t.getFont(FFontRole.BUTTON));

        FGeometryConfig g = t.getGeometryConfig();
        b.setArc(g.arc);
        b.setPadX(g.padX + 6);
        b.setPadY(g.padY);
        b.setRimStrokeWidth(g.rimStrokeWidth);

        FAnimationConfig a = t.getAnimationConfig();
        b.setHoverEaseIn(a.hoverEaseIn);
        b.setHoverEaseOut(a.hoverEaseOut);
        b.setPressEase(a.rippleSpeed * 2.0);
    }

    /**
     * Wie {@link #styleFromTheme(FOrbitButton)}, hängt den Button aber
     * zusätzlich per <i>schwacher</i> Referenz an den Theme-Singleton: bei jeder
     * Theme-Änderung wird neu gestylt, und sobald der Button vom GC eingesammelt
     * wurde, meldet sich der Listener selbst ab (kein Leak).
     *
     * @return der registrierte Listener (zum manuellen Abmelden)
     */
    public static FTheme.ThemeListener bindTheme(final FOrbitButton b) {
        styleFromTheme(b);
        final WeakReference<FOrbitButton> ref = new WeakReference<FOrbitButton>(b);
        final FTheme.ThemeListener[] holder = new FTheme.ThemeListener[1];
        FTheme.ThemeListener l = new FTheme.ThemeListener() {
            @Override public void themeChanged(FTheme theme) {
                FOrbitButton btn = ref.get();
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

    public FOrbitButtonVariant getVariant() { return variant; }
    public void setVariant(FOrbitButtonVariant v) { if (v != null) this.variant = v; }

    public FOrbitTrajectory getTrajectory() { return trajectory; }
    public void setTrajectory(FOrbitTrajectory t) { if (t != null) this.trajectory = t; }

    public int getOrbiterCount() { return orbiterCount; }
    public void setOrbiterCount(int v) { this.orbiterCount = v; }

    public double getOrbitSpeed() { return orbitSpeed; }
    public void setOrbitSpeed(double v) { this.orbitSpeed = v; }

    public boolean isChargeRequired() { return chargeRequired; }
    public void setChargeRequired(boolean b) { this.chargeRequired = b; }

    public int getChargeDurationMs() { return chargeDurationMs; }
    public void setChargeDurationMs(int v) { this.chargeDurationMs = v; }

    public int getArc() { return arc; }
    public void setArc(int v) { this.arc = v; }

    /** Tiefe Kopie. */
    public FOrbitButtonStyler copy() {
        FOrbitButtonStyler s = new FOrbitButtonStyler();
        s.variant          = variant;
        s.trajectory       = trajectory;
        s.orbiterCount     = orbiterCount;
        s.orbitSpeed       = orbitSpeed;
        s.particleSize     = particleSize;
        s.glowIntensity    = glowIntensity;
        s.trailLength      = trailLength;
        s.parallax         = parallax;
        s.arc              = arc;
        s.padX             = padX;
        s.padY             = padY;
        s.orbitMargin      = orbitMargin;
        s.ringGap          = ringGap;
        s.rimStrokeWidth   = rimStrokeWidth;
        s.chargeRequired   = chargeRequired;
        s.chargeDurationMs = chargeDurationMs;
        s.chargeArcWidth   = chargeArcWidth;
        s.chargeColor      = chargeColor;
        s.particleColorA   = particleColorA;
        s.particleColorB   = particleColorB;
        return s;
    }
}
