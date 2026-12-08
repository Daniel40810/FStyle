package com.dan.fplanetary;

import com.dan.fstyle.FColors;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.texture.Texture;

import java.awt.Color;

/**
 * Übersetzt einen {@link FPlanetKPI} in Geometrie und Material — hier liegt die gesamte
 * "das Material erzählt die Story"-Logik:
 *
 * <ul>
 *   <li><b>Zielerreichung → Glanz:</b> {@code value} 0..1 mappt auf {@code shininess}
 *       {@link #matteShininess} … {@link #glossyShininess} (matt/staubig → spiegelnd lackiert).</li>
 *   <li><b>Gewicht → Radius:</b> {@code weight} 0..1 mappt auf {@link #minRadius} … {@link #maxRadius}.</li>
 *   <li><b>Kategorie → Farbe:</b> {@code color} des KPI; ohne gesetzte Farbe greift die
 *       Kategorie-Palette {@link #categoryPalette}.</li>
 *   <li><b>Index → Bahnradius:</b> {@link #baseOrbitRadius} + n · {@link #orbitSpacing},
 *       leicht progressiv, damit innere Bahnen nicht verkleben.</li>
 * </ul>
 *
 * <p>Der Styler mutiert weder Model noch Komponente über die dokumentierten Setter hinaus,
 * startet keine Timer und ruft kein {@code repaint()}.</p>
 */
public class FPlanetaryStyler {

    // --- Material --------------------------------------------------------------

    /** Glanzexponent bei Zielerreichung 0 (staubig matt). */
    public float matteShininess = 2f;
    /** Glanzexponent bei Zielerreichung 1 (spiegelnd lackiert). */
    public float glossyShininess = 180f;
    /** Wenn true, wird zusätzlich zur Stufe stufenlos zwischen den Grenzen interpoliert. */
    public boolean continuousShininess = true;
    /** Exponent der Glanz-Kennlinie (>1 = Glanz setzt spät ein, macht Spitzenwerte besonders). */
    public float shininessGamma = 2.0f;
    /** Reflexionsstärke bei Spitzenwerten (0 = aus). */
    public float peakReflectivity = 0.22f;
    /** Ab diesem Wert beginnt die Fresnel-Reflexion. */
    public float reflectionThreshold = 0.85f;

    // --- Geometrie -------------------------------------------------------------

    public float minRadius = 0.40f;
    public float maxRadius = 1.12f;
    public float baseOrbitRadius = 3.2f;
    public float orbitSpacing = 1.9f;
    /** >1 spreizt äußere Bahnen zusätzlich auf. */
    public float orbitProgression = 1.08f;
    /** Kugelauflösung (Stacks); Slices = 2·Stacks. */
    public int sphereStacks = 28;

    // --- Farben ----------------------------------------------------------------

    /** Farbe der Sonne bei niedrigem Gesamtscore (Weinrot). */
    public Color sunLowColor = new Color(0xC4, 0x2B, 0x3A);
    /** Farbe der Sonne bei hohem Gesamtscore (Türkis-Weiß). */
    public Color sunHighColor = new Color(0xBF, 0xF6, 0xF2);
    /** Fallback-Palette für KPIs ohne eigene Farbe. */
    public Color[] categoryPalette = new Color[]{
            new Color(0x00, 0xB5, 0xAD), // Türkis
            new Color(0x8B, 0x00, 0x24), // Weinrot
            new Color(0x4A, 0x9E, 0xD8), // Stahlblau
            new Color(0xE0, 0x8A, 0x3C), // Bernstein
            new Color(0x7E, 0x6B, 0xC4), // Violett
            new Color(0x5F, 0xC0, 0x74), // Moos
            new Color(0xD8, 0x5A, 0x8C), // Magenta
            new Color(0x9A, 0xA5, 0xB1)  // Graphit
    };
    /** Wenn true, wird die Basisfarbe zusätzlich Richtung Türkis/Weinrot nach Wert verschoben. */
    public boolean tintByValue = false;
    /** Stärke der Wert-Einfärbung, wenn {@link #tintByValue} aktiv ist. */
    public float tintStrength = 0.35f;

    public FPlanetaryStyler() {
    }

    // --- Ableitungen -----------------------------------------------------------

    /** Materialstufe des KPI. */
    public FMaterialFinish finishFor(FPlanetKPI k) {
        return FMaterialFinish.forValue(k.getValue());
    }

    /** Basisfarbe: KPI-Farbe, sonst Kategorie-Palette nach Index. */
    public Color colorFor(FPlanetKPI k, int index) {
        Color base = k.getColor();
        if (base == null) {
            Color[] p = (categoryPalette == null || categoryPalette.length == 0)
                    ? new Color[]{new Color(0x00, 0xB5, 0xAD)} : categoryPalette;
            base = p[Math.abs(index) % p.length];
        }
        if (tintByValue) {
            Color low = new Color(0x8B, 0x00, 0x24);
            Color high = new Color(0x00, 0xB5, 0xAD);
            Color target = FColors.blend(low, high, (float) k.getValue());
            base = FColors.blend(base, target, clamp01f(tintStrength));
        }
        return base;
    }

    /** Effektiver Glanzexponent: stufenlos oder aus der Materialstufe. */
    public float shininessFor(FPlanetKPI k) {
        if (!continuousShininess) {
            return finishFor(k).shininess;
        }
        float t = (float) Math.pow(clamp01f((float) k.getValue()), Math.max(0.1f, shininessGamma));
        return matteShininess + (glossyShininess - matteShininess) * t;
    }

    /** Kugelradius aus dem Gewicht. */
    public float radiusFor(FPlanetKPI k) {
        float t = clamp01f((float) k.getWeight());
        return minRadius + (maxRadius - minRadius) * t;
    }

    /** Große Halbachse: explizit am KPI gesetzt oder aus dem Index abgeleitet. */
    public float orbitRadiusFor(FPlanetKPI k, int index) {
        if (k.getSemiMajorAxis() > 0d) {
            return (float) k.getSemiMajorAxis();
        }
        double prog = Math.pow(Math.max(1.0f, orbitProgression), index);
        return (float) (baseOrbitRadius + orbitSpacing * index * prog);
    }

    /** Vollständiges Phong-Material eines Planeten. */
    public PhongMaterial materialFor(FPlanetKPI k, int index) {
        return materialFor(k, index, null);
    }

    /** Wie {@link #materialFor(FPlanetKPI, int)}, optional mit Diffuse-Textur. */
    public PhongMaterial materialFor(FPlanetKPI k, int index, Texture diffuseMap) {
        FMaterialFinish finish = finishFor(k);
        Color base = colorFor(k, index);
        float shin = shininessFor(k);

        // Glanzfarbe: matte Planeten spiegeln ihre Eigenfarbe leicht, glänzende weiß.
        float v = clamp01f((float) k.getValue());
        Color spec = FColors.blend(FColors.lighten(base, 0.25f), Color.WHITE, v);

        PhongMaterial mat = new PhongMaterial(
                base, spec,
                finish.ambientK, finish.diffuseK, finish.specularK, shin);

        if (diffuseMap != null) {
            mat = mat.withDiffuseMap(diffuseMap);
        }

        if (peakReflectivity > 0f && v >= reflectionThreshold) {
            float span = Math.max(1e-4f, 1f - reflectionThreshold);
            float rt = (v - reflectionThreshold) / span;
            mat = mat.withReflection(null, peakReflectivity * rt, 0.06f);
        }
        return mat;
    }

    /** Farbe des Zentralgestirns aus dem Gesamtscore. */
    public Color sunColorFor(double centerValue01) {
        return FColors.blend(sunLowColor, sunHighColor, clamp01f((float) centerValue01));
    }

    /** Emissives Material der Sonne (Ambient 1.0, damit sie unabhängig vom Licht leuchtet). */
    public PhongMaterial sunMaterialFor(double centerValue01) {
        Color c = sunColorFor(centerValue01);
        return new PhongMaterial(c, Color.WHITE, 1.0f, 0.0f, 0.0f, 1f);
    }

    /** Preset mit kräftiger Wert-Einfärbung zusätzlich zum Glanz. */
    public static FPlanetaryStyler tinted() {
        FPlanetaryStyler s = new FPlanetaryStyler();
        s.tintByValue = true;
        s.tintStrength = 0.5f;
        return s;
    }

    /** Preset für kompakte Dashboards: enger, kleiner, weniger Bahnabstand. */
    public static FPlanetaryStyler compact() {
        FPlanetaryStyler s = new FPlanetaryStyler();
        s.baseOrbitRadius = 2.4f;
        s.orbitSpacing = 1.35f;
        s.minRadius = 0.24f;
        s.maxRadius = 0.66f;
        s.sphereStacks = 20;
        return s;
    }

    private static float clamp01f(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
