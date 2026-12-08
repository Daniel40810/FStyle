package com.dan.fdatamicroscope;

import com.dan.rayphong.PhongMaterial;

import java.awt.Color;

/**
 * Zustand einer Zelle in der {@link FDataMicroscope}-Petrischale.
 *
 * <p><b>Sichtbare Kodierung:</b> der Status steuert ausschliesslich die
 * <i>Oberflaeche</i> der Zelle — also die Phong-Koeffizienten und damit die
 * Frage "matt oder glaenzend". Groesse bleibt dem Messwert vorbehalten, Farbe
 * der Kategorie. Damit sind alle drei Datendimensionen unabhaengig ablesbar,
 * ohne dass eine die andere ueberdeckt.</p>
 *
 * <ul>
 *   <li>{@link #ACTIVE} — nasser, klarer Glanzpunkt (vitale Zelle)</li>
 *   <li>{@link #DIVIDING} — noch enger und heller, leicht angehobenes Ambient
 *       (die Zelle "leuchtet" waehrend der Mitose)</li>
 *   <li>{@link #STRESSED} — halbmatt, leicht entsaettigt</li>
 *   <li>{@link #DORMANT} — matt wie Kreide, deutlich entsaettigt</li>
 *   <li>{@link #DEAD} — voellig matt, fast grau und abgedunkelt</li>
 * </ul>
 *
 * @author com.dan
 */
public enum FCellStatus {

    /** Vitale Zelle: nasser Glanz, volle Farbe. */
    ACTIVE("Aktiv", 0.13f, 0.62f, 0.90f, 110f, 1.00f, 1.00f),

    /** Zelle in Teilung: engster, hellster Glanzpunkt, leicht angehobenes Ambient. */
    DIVIDING("In Teilung", 0.22f, 0.66f, 1.00f, 150f, 1.00f, 1.12f),

    /** Beeintraechtigte Zelle: halbmatt, leicht entsaettigt. */
    STRESSED("Gestresst", 0.16f, 0.74f, 0.30f, 22f, 0.82f, 0.88f),

    /** Ruhende Zelle: kreidig matt. */
    DORMANT("Ruhend", 0.22f, 0.88f, 0.05f, 5f, 0.66f, 0.90f),

    /** Abgestorbene Zelle: matt, entsaettigt, abgedunkelt. */
    DEAD("Abgestorben", 0.26f, 0.80f, 0.02f, 3f, 0.22f, 0.60f);

    private final String displayName;
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;
    private final float saturationFactor;
    private final float brightnessFactor;

    FCellStatus(String displayName, float ambientK, float diffuseK, float specularK,
                float shininess, float saturationFactor, float brightnessFactor) {
        this.displayName = displayName;
        this.ambientK = ambientK;
        this.diffuseK = diffuseK;
        this.specularK = specularK;
        this.shininess = shininess;
        this.saturationFactor = saturationFactor;
        this.brightnessFactor = brightnessFactor;
    }

    /** Deutscher Anzeigename, z. B. fuer Tooltip und Legende. */
    public String getDisplayName() {
        return displayName;
    }

    public float getAmbientK() {
        return ambientK;
    }

    public float getDiffuseK() {
        return diffuseK;
    }

    public float getSpecularK() {
        return specularK;
    }

    public float getShininess() {
        return shininess;
    }

    /**
     * {@code true}, wenn die Oberflaeche als "glaenzend" wahrgenommen wird
     * (enger Glanzpunkt). Praktisch fuer Legenden und Tests.
     */
    public boolean isGlossy() {
        return specularK >= 0.25f;
    }

    /**
     * Wendet Saettigungs- und Helligkeitskorrektur des Status auf die
     * Kategoriefarbe an. Die Kategorie bleibt dadurch erkennbar (Farbton
     * unveraendert), der Status faerbt nur die Intensitaet.
     */
    public Color tint(Color base) {
        if (base == null) {
            base = Color.GRAY;
        }
        float[] hsb = Color.RGBtoHSB(base.getRed(), base.getGreen(), base.getBlue(), null);
        float s = clamp01(hsb[1] * saturationFactor);
        float b = clamp01(hsb[2] * brightnessFactor);
        return new Color(Color.HSBtoRGB(hsb[0], s, b));
    }

    /**
     * Baut das Phong-Material fuer eine Zelle dieser Kategorie-Farbe.
     *
     * @param base           Kategoriefarbe (wird per {@link #tint(Color)} korrigiert)
     * @param specularColor  Farbe des Glanzpunkts (typischerweise das kuehle
     *                       Mikroskop-Licht, nicht reines Weiss)
     */
    public PhongMaterial material(Color base, Color specularColor) {
        Color body = tint(base);
        Color spec = (specularColor != null) ? specularColor : Color.WHITE;
        return new PhongMaterial(body, spec, ambientK, diffuseK, specularK, shininess);
    }

    /** Kurzform mit kuehlweissem Glanzpunkt. */
    public PhongMaterial material(Color base) {
        return material(base, new Color(0xE2, 0xFA, 0xF6));
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
