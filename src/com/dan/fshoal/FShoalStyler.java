package com.dan.fshoal;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset f&uuml;r {@link FShoal} &mdash; b&uuml;ndelt Wasser,
 * Godrays, Partikel, Nebel und Kategoriepalette in <b>einem</b> {@link #apply(FShoal)}-Aufruf
 * und h&auml;lt die Komponente selbst schlank.
 *
 * <p>Der Styler mutiert keine Models und startet keine Timer &mdash; er setzt ausschlie&szlig;lich
 * Properties. Als JavaBean (no-arg Konstruktor + public Felder) ist er selbst konfigurierbar.</p>
 *
 * @author com.dan
 */
public class FShoalStyler {

    // --- Wasser ----------------------------------------------------------
    /** Farbe direkt unter der Oberfl&auml;che. */
    public Color waterSurface = new Color(0x10, 0x50, 0x60);

    /** Farbe in der Tiefe. */
    public Color waterDeep = new Color(0x05, 0x0C, 0x16);

    /** Nebelfarbe (Distanzabsorption). */
    public Color fogColor = new Color(0x07, 0x1E, 0x2A);

    /** Nebeldichte 0..1 &mdash; 0 = klares Wasser, 1 = Sichtweite = halbes Volumen. */
    public float fogDensity = 0.42f;

    // --- Godrays ---------------------------------------------------------
    public Color godrayColor = new Color(0x8E, 0xE6, 0xFF);
    public int godrayCount = 7;
    public float godrayAlpha = 0.16f;
    public float godrayTilt = 0.22f;

    // --- Partikel (Plankton) ---------------------------------------------
    public int particleCount = 90;
    public Color particleColor = new Color(0xC8, 0xF2, 0xFF);

    // --- Licht -----------------------------------------------------------
    public Color ambientColor = new Color(0x3E, 0x86, 0xA4);
    public float ambientIntensity = 0.52f;
    public Color keyLightColor = new Color(0xE8, 0xFA, 0xFF);
    public float keyLightIntensity = 1.25f;

    // --- Fische ----------------------------------------------------------
    /** Mesh-Skalierung des kleinsten Werts. */
    public float minFishScale = 0.55f;

    /** Mesh-Skalierung des gr&ouml;&szlig;ten Werts. */
    public float maxFishScale = 1.55f;

    /** Glanzexponent des Fischmaterials. */
    public float fishShininess = 46f;

    /**
     * Kategoriepalette. Wird zyklisch vergeben; ist eine Kategorie nicht abgedeckt,
     * erzeugt {@link FShoal} eine Ersatzfarbe im gleichen Farbraum.
     */
    public Color[] categoryColors = {
            new Color(0x00, 0xB5, 0xAD),
            new Color(0xF2, 0xA6, 0x23),
            new Color(0x8B, 0x00, 0x24),
            new Color(0x5B, 0x9B, 0xFF),
            new Color(0x39, 0xC6, 0x7A),
            new Color(0xD1, 0x6B, 0xFF)
    };

    public FShoalStyler() {
    }

    /** Schreibt das Preset in die Komponente. */
    public void apply(FShoal shoal) {
        if (shoal == null) {
            return;
        }
        shoal.setWaterSurfaceColor(waterSurface);
        shoal.setWaterDeepColor(waterDeep);
        shoal.setFogColor(fogColor);
        shoal.setFogDensity(fogDensity);

        shoal.setGodrayColor(godrayColor);
        shoal.setGodrayCount(godrayCount);
        shoal.setGodrayAlpha(godrayAlpha);
        shoal.setGodrayTilt(godrayTilt);

        shoal.setParticleCount(particleCount);
        shoal.setParticleColor(particleColor);

        shoal.setAmbientColor(ambientColor);
        shoal.setAmbientIntensity(ambientIntensity);
        shoal.setKeyLightColor(keyLightColor);
        shoal.setKeyLightIntensity(keyLightIntensity);

        shoal.setMinFishScale(minFishScale);
        shoal.setMaxFishScale(maxFishScale);
        shoal.setFishShininess(fishShininess);
        shoal.setCategoryColors(categoryColors);
    }

    // ---------------------------------------------------------- Presets

    /** Standard: tiefes T&uuml;rkis-Blau, deutliche Godrays. */
    public static FShoalStyler deepBlue() {
        return new FShoalStyler();
    }

    /** Flaches, helles Riffwasser &mdash; wenig Nebel, viele Strahlen. */
    public static FShoalStyler reef() {
        FShoalStyler s = new FShoalStyler();
        s.waterSurface = new Color(0x1C, 0x86, 0x9A);
        s.waterDeep = new Color(0x07, 0x28, 0x3C);
        s.fogColor = new Color(0x14, 0x50, 0x66);
        s.fogDensity = 0.26f;
        s.godrayCount = 10;
        s.godrayAlpha = 0.22f;
        s.ambientIntensity = 0.66f;
        s.particleCount = 130;
        return s;
    }

    /** Tiefsee: fast schwarz, ein einzelner harter Lichtschacht. */
    public static FShoalStyler abyss() {
        FShoalStyler s = new FShoalStyler();
        s.waterSurface = new Color(0x08, 0x22, 0x33);
        s.waterDeep = new Color(0x01, 0x03, 0x07);
        s.fogColor = new Color(0x02, 0x0A, 0x12);
        s.fogDensity = 0.72f;
        s.godrayCount = 3;
        s.godrayAlpha = 0.28f;
        s.godrayTilt = 0.10f;
        s.ambientIntensity = 0.28f;
        s.keyLightIntensity = 1.6f;
        s.particleCount = 50;
        return s;
    }
}
