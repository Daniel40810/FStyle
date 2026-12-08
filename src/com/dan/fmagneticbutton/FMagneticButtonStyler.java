package com.dan.fmagneticbutton;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import java.awt.Color;
import java.lang.ref.WeakReference;

/**
 * Wiederverwendbares Aussehens- und Physik-Preset für
 * {@link FMagneticButton}.
 *
 * <p>Bündelt die beiden Achsen, an denen man bei dieser Komponente dreht:
 * <b>Optik</b> (Variante, Geometrie, Leuchten) und <b>Materialgefühl</b>
 * (Steifigkeit, Dämpfung, Oberflächenspannung). Ein Preset wie
 * {@link #mercury()} unterscheidet sich von {@link #jelly()} vor allem durch
 * die Physik &mdash; dieselbe Kapsel fühlt sich damit einmal nach Quecksilber
 * und einmal nach Wackelpudding an.</p>
 *
 * <pre>{@code
 * FMagneticButtonStyler.mercury().apply(okButton);
 * FMagneticButtonStyler.bindTheme(okButton);   // live am FTheme
 * }</pre>
 *
 * @author com.dan
 */
public class FMagneticButtonStyler {

    // ---- Identität ----
    public FMagneticButtonVariant variant = FMagneticButtonVariant.PRIMARY;
    public FMagneticMode          mode    = FMagneticMode.ATTRACT;

    // ---- Feld ----
    public double magnetStrength = 2.2;
    public double magnetRadius   = 70.0;
    public double parallax       = 0.45;

    // ---- Material ----
    public int    hullPoints = 32;
    public double stiffness  = 0.16;
    public double damping    = 0.80;
    public double tension    = 0.30;
    public double maxDeform  = 22.0;

    // ---- Klick / Tropfen ----
    public double  squashAmount = 0.55;
    public double  clickImpulse = 3.2;
    public boolean dropEnabled  = true;
    public double  dropRadius   = 6.5;
    public double  dropSpeed    = 4.2;
    public double  dropGravity  = 0.16;

    // ---- Geometrie / Optik ----
    public int    arc            = 999;
    public int    padX           = 24;
    public int    padY           = 11;
    public int    deformMargin   = 20;
    public float  rimStrokeWidth = 1.7f;
    public double glowIntensity  = 0.85;
    public double smoothing      = 1.0;
    public Color  haloColor      = null;

    public FMagneticButtonStyler() { }

    // ============================================================== Anwenden

    /** Überträgt Optik <i>und</i> Physik in einem Rutsch auf {@code b}. */
    public void apply(FMagneticButton b) {
        if (b == null) return;

        b.setVariant(variant);
        b.setMode(mode);

        b.setMagnetStrength(magnetStrength);
        b.setMagnetRadius(magnetRadius);
        b.setParallax(parallax);

        b.setHullPoints(hullPoints);
        b.setStiffness(stiffness);
        b.setDamping(damping);
        b.setTension(tension);
        b.setMaxDeform(maxDeform);

        b.setSquashAmount(squashAmount);
        b.setClickImpulse(clickImpulse);
        b.setDropEnabled(dropEnabled);
        b.setDropRadius(dropRadius);
        b.setDropSpeed(dropSpeed);
        b.setDropGravity(dropGravity);

        b.setArc(arc);
        b.setPadX(padX);
        b.setPadY(padY);
        b.setDeformMargin(deformMargin);
        b.setRimStrokeWidth(rimStrokeWidth);
        b.setGlowIntensity(glowIntensity);
        b.setSmoothing(smoothing);
        b.setHaloColor(haloColor);
    }

    // ============================================================== Presets

    /** Standard: ausgewogen zwischen straff und weich. */
    public static FMagneticButtonStyler primary() {
        return new FMagneticButtonStyler();
    }

    /** Quecksilber: träge, schwer, sehr hohe Oberflächenspannung, dicke Tropfen. */
    public static FMagneticButtonStyler mercury() {
        FMagneticButtonStyler s = new FMagneticButtonStyler();
        s.hullPoints     = 44;
        s.stiffness      = 0.085;
        s.damping        = 0.90;
        s.tension        = 0.55;
        s.maxDeform      = 30.0;
        s.magnetStrength = 2.6;
        s.magnetRadius   = 90.0;
        s.dropRadius     = 8.5;
        s.dropSpeed      = 3.8;
        s.dropGravity    = 0.22;
        s.deformMargin   = 26;
        return s;
    }

    /** Wackelpudding: kein Cursor-Feld, dafür weiche, lang nachschwingende Wellen. */
    public static FMagneticButtonStyler jelly() {
        FMagneticButtonStyler s = new FMagneticButtonStyler();
        s.mode         = FMagneticMode.JELLY;
        s.variant      = FMagneticButtonVariant.SUCCESS;
        s.hullPoints   = 36;
        s.stiffness    = 0.14;
        s.damping      = 0.93;
        s.tension      = 0.22;
        s.maxDeform    = 26.0;
        s.squashAmount = 0.95;
        s.clickImpulse = 4.6;
        return s;
    }

    /** Scheu: die Kapsel weicht dem Cursor aus &mdash; für "Nein, doch nicht"-Buttons. */
    public static FMagneticButtonStyler shy() {
        FMagneticButtonStyler s = new FMagneticButtonStyler();
        s.mode           = FMagneticMode.REPEL;
        s.variant        = FMagneticButtonVariant.GHOST;
        s.magnetStrength = 2.8;
        s.magnetRadius   = 80.0;
        s.parallax       = 0.55;
        s.dropEnabled    = false;
        return s;
    }

    /** Destruktiv: straff, kaum nachgiebig, kräftige Klick-Welle. */
    public static FMagneticButtonStyler danger() {
        FMagneticButtonStyler s = new FMagneticButtonStyler();
        s.variant        = FMagneticButtonVariant.DANGER;
        s.stiffness      = 0.26;
        s.damping        = 0.74;
        s.tension        = 0.40;
        s.maxDeform      = 16.0;
        s.magnetStrength = 2.4;
        s.clickImpulse   = 4.2;
        s.arc            = 20;
        return s;
    }

    /** Blickfang: groß, weich, kräftiges Feldleuchten. */
    public static FMagneticButtonStyler hero() {
        FMagneticButtonStyler s = new FMagneticButtonStyler();
        s.variant       = FMagneticButtonVariant.ACCENT;
        s.hullPoints    = 40;
        s.stiffness     = 0.12;
        s.damping       = 0.86;
        s.tension       = 0.38;
        s.maxDeform     = 28.0;
        s.magnetStrength = 3.2;
        s.magnetRadius  = 95.0;
        s.glowIntensity = 1.15;
        s.deformMargin  = 26;
        s.padX          = 30;
        s.padY          = 13;
        return s;
    }

    // ============================================================== FTheme

    /** Zieht Farben, Schrift, Geometrie und Easing einmalig aus dem {@link FTheme}. */
    public static void styleFromTheme(FMagneticButton b) {
        if (b == null) return;
        FTheme t = FTheme.getInstance();

        b.setGlassRim(t.getGlassRim());
        b.setGlassBody(t.getGlassBody());
        b.setGlassHighlight(t.getGlassHighlight());
        b.setShadowColor(t.getShadow());
        b.setNormalTextColor(t.getText());
        b.setHoverTextColor(FColors.lighten(t.getText(), 0.20f));
        b.setHaloColor(FColors.lighten(t.getPrimary(), 0.45f));
        b.setFont(t.getFont(FFontRole.BUTTON));

        FGeometryConfig g = t.getGeometryConfig();
        b.setPadX(g.padX + 10);
        b.setPadY(g.padY + 2);
        b.setRimStrokeWidth(g.rimStrokeWidth);

        FAnimationConfig a = t.getAnimationConfig();
        b.setHoverEaseIn(a.hoverEaseIn);
        b.setHoverEaseOut(a.hoverEaseOut);
    }

    /**
     * Wie {@link #styleFromTheme(FMagneticButton)}, hängt den Button aber per
     * <i>schwacher</i> Referenz an den Theme-Singleton: bei jeder Änderung wird
     * neu gestylt, nach dem GC meldet sich der Listener selbst ab.
     */
    public static FTheme.ThemeListener bindTheme(final FMagneticButton b) {
        styleFromTheme(b);
        final WeakReference<FMagneticButton> ref = new WeakReference<FMagneticButton>(b);
        final FTheme.ThemeListener[] holder = new FTheme.ThemeListener[1];
        FTheme.ThemeListener l = new FTheme.ThemeListener() {
            @Override public void themeChanged(FTheme theme) {
                FMagneticButton btn = ref.get();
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

    public FMagneticButtonVariant getVariant() { return variant; }
    public void setVariant(FMagneticButtonVariant v) { if (v != null) variant = v; }

    public FMagneticMode getMode() { return mode; }
    public void setMode(FMagneticMode m) { if (m != null) mode = m; }

    public double getMagnetStrength() { return magnetStrength; }
    public void setMagnetStrength(double v) { magnetStrength = v; }

    public double getStiffness() { return stiffness; }
    public void setStiffness(double v) { stiffness = v; }

    public double getDamping() { return damping; }
    public void setDamping(double v) { damping = v; }

    public double getTension() { return tension; }
    public void setTension(double v) { tension = v; }

    public int getHullPoints() { return hullPoints; }
    public void setHullPoints(int v) { hullPoints = v; }

    public boolean isDropEnabled() { return dropEnabled; }
    public void setDropEnabled(boolean b) { dropEnabled = b; }

    /** Tiefe Kopie. */
    public FMagneticButtonStyler copy() {
        FMagneticButtonStyler s = new FMagneticButtonStyler();
        s.variant        = variant;
        s.mode           = mode;
        s.magnetStrength = magnetStrength;
        s.magnetRadius   = magnetRadius;
        s.parallax       = parallax;
        s.hullPoints     = hullPoints;
        s.stiffness      = stiffness;
        s.damping        = damping;
        s.tension        = tension;
        s.maxDeform      = maxDeform;
        s.squashAmount   = squashAmount;
        s.clickImpulse   = clickImpulse;
        s.dropEnabled    = dropEnabled;
        s.dropRadius     = dropRadius;
        s.dropSpeed      = dropSpeed;
        s.dropGravity    = dropGravity;
        s.arc            = arc;
        s.padX           = padX;
        s.padY           = padY;
        s.deformMargin   = deformMargin;
        s.rimStrokeWidth = rimStrokeWidth;
        s.glowIntensity  = glowIntensity;
        s.smoothing      = smoothing;
        s.haloColor      = haloColor;
        return s;
    }
}
