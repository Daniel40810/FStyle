package com.dan.forbitfield;

import java.awt.Color;

/**
 * Farb- und Effekt-Presets fuer {@link FOrbitField}.
 *
 * <p>Statische Utility-Klasse mit den Voreinstellungen des F-Stils. Alle
 * Presets liefern <b>keine</b> neue Instanz &ndash; sie konfigurieren ein
 * vorhandenes {@code FOrbitField} in wenigen Zeilen um, sodass NetBeans-
 * Properties-Fenster und JAR-Palette weiter funktionieren.</p>
 *
 * <pre>{@code
 * FOrbitField field = new FOrbitField("E-Mail");
 * FOrbitFieldStyler.applyNebula(field);
 * }</pre>
 *
 * @author com.dan
 */
public final class FOrbitFieldStyler {

    private FOrbitFieldStyler() { /* Utility */ }

    /**
     * <b>Cosmic</b> &ndash; die Default-Palette: Tuerkiser Orbit, kalt-weisser
     * Planet, tiefblauer Kosmos.
     */
    public static void applyCosmic(FOrbitField f) {
        f.setGlassBody(new Color(10, 14, 24, 190));
        f.setGlassRim(new Color(140, 200, 255, 90));
        f.setOrbitColor(new Color(0x00, 0xB5, 0xAD));
        f.setPlanetColor(new Color(0xC8, 0xF5, 0xF0));
        f.setPlanetGlowColor(new Color(0x00, 0xE5, 0xD5));
        f.setStarColor(new Color(0xE8, 0xF4, 0xFF));
        f.setDebrisColor(new Color(0x00, 0xB5, 0xAD));
        f.setTextColor(new Color(0xF0, 0xF6, 0xFF));
        f.setPlaceholderColor(new Color(180, 198, 220, 140));
        f.setLabelColor(new Color(0x8C, 0xE9, 0xE0));
        f.setFieldSelectionColor(new Color(0x00, 0xB5, 0xAD, 90));
    }

    /**
     * <b>Nebula</b> &ndash; violetter Orbit auf pink-blauem Nebel; Planet in
     * kuehlem Rosa.
     */
    public static void applyNebula(FOrbitField f) {
        f.setGlassBody(new Color(24, 12, 36, 195));
        f.setGlassRim(new Color(210, 170, 255, 100));
        f.setOrbitColor(new Color(0xA6, 0x7A, 0xE5));
        f.setPlanetColor(new Color(0xF9, 0xDD, 0xF0));
        f.setPlanetGlowColor(new Color(0xE0, 0x9E, 0xFF));
        f.setStarColor(new Color(0xFC, 0xE7, 0xFF));
        f.setDebrisColor(new Color(0xE0, 0x9E, 0xFF));
        f.setTextColor(new Color(0xFA, 0xF0, 0xFF));
        f.setPlaceholderColor(new Color(210, 190, 230, 140));
        f.setLabelColor(new Color(0xE0, 0x9E, 0xFF));
        f.setFieldSelectionColor(new Color(0xA6, 0x7A, 0xE5, 100));
    }

    /**
     * <b>Aurora</b> &ndash; gruen-cyan-blau Verlauf, Planet in mintgruen.
     * Perfekt fuer 'ready'- oder 'success'-Kontexte.
     */
    public static void applyAurora(FOrbitField f) {
        f.setGlassBody(new Color(6, 22, 28, 200));
        f.setGlassRim(new Color(150, 240, 220, 110));
        f.setOrbitColor(new Color(0x36, 0xE0, 0x9E));
        f.setPlanetColor(new Color(0xE7, 0xFF, 0xF3));
        f.setPlanetGlowColor(new Color(0x8C, 0xFF, 0xDE));
        f.setStarColor(new Color(0xE0, 0xFF, 0xF7));
        f.setDebrisColor(new Color(0x36, 0xE0, 0x9E));
        f.setTextColor(new Color(0xF0, 0xFF, 0xF7));
        f.setPlaceholderColor(new Color(170, 220, 200, 140));
        f.setLabelColor(new Color(0x8C, 0xFF, 0xDE));
        f.setFieldSelectionColor(new Color(0x36, 0xE0, 0x9E, 90));
    }

    /**
     * <b>ReagenzglasBar</b> &ndash; die klassische Weinrot&rarr;Tuerkis-Palette
     * der com.dan-Bibliothek, an Orbit angepasst. Reduziert Sterne, um sich
     * unter FComboBox / FTextfield unauffaellig einzureihen.
     */
    public static void applyReagenzglas(FOrbitField f) {
        f.setGlassBody(new Color(20, 14, 22, 200));
        f.setGlassRim(new Color(140, 200, 255, 160));
        f.setOrbitColor(new Color(0x00, 0xB5, 0xAD));
        f.setPlanetColor(new Color(0xE0, 0xFA, 0xF8));
        f.setPlanetGlowColor(new Color(0x00, 0xB5, 0xAD));
        f.setStarColor(new Color(0xE8, 0xF4, 0xFF));
        f.setDebrisColor(new Color(0x8B, 0x00, 0x24));
        f.setTextColor(new Color(0xF0, 0xF6, 0xFF));
        f.setPlaceholderColor(new Color(190, 208, 224, 150));
        f.setLabelColor(new Color(0x00, 0xB5, 0xAD));
        f.setFieldSelectionColor(new Color(0x00, 0xB5, 0xAD, 90));
        f.setStarCount(6);
    }

    /**
     * <b>Compact</b> &ndash; reduziert Padding und Ring-Rotation fuer dichte
     * Formulare. Farbschema bleibt unveraendert.
     */
    public static void applyCompact(FOrbitField f) {
        f.setArc(12);
        f.setPadTop(20);
        f.setPadBottom(10);
        f.setHorizontalPadding(14);
        f.setStarCount(6);
        f.setOrbitRotationSpeed(0.006f);
    }

    /**
     * <b>Minimal</b> &ndash; schaltet Sterne, Trail und Debris aus. Nur der
     * Orbit-Ring, der Planet-Cursor und das Floating-Label bleiben.
     */
    public static void applyMinimal(FOrbitField f) {
        f.setStarsEnabled(false);
        f.setTrailEnabled(false);
        f.setParticlesEnabled(false);
    }
}
