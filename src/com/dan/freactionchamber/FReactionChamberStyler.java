package com.dan.freactionchamber;

import com.dan.fstyle.FColors;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für die {@link FReactionChamber}.
 *
 * <p>Der Styler setzt ausschließlich Farb-, Geometrie- und Flag-Properties. Er mutiert kein
 * Model, startet keine Timer und ruft kein {@code repaint()} — das erledigen die Setter der
 * Komponente selbst.</p>
 *
 * <p>Java 8 kompatibel, JavaBean-tauglich (no-arg Konstruktor + öffentliche Felder/Properties).</p>
 */
public final class FReactionChamberStyler {

    /** Farbe der Labortisch-Ebene. */
    public Color tableColor = FColors.hex("#0E141B");
    /** Farbe des Reagenzglas-Gestells. */
    public Color rackColor = FColors.hex("#1B2530");
    /** Deckkraft der frontal gesehenen Glaswand (0..1). */
    public float glassBaseAlpha = 0.16f;
    /** Härte des Fresnel-Randabfalls (2.5–4.0 sinnvoll). */
    public float glassFresnelPower = 3.0f;
    /** Glanzexponent der Glasoberfläche. */
    public float glassShininess = 150f;
    /** Globales Umgebungslicht. */
    public float ambientIntensity = 0.30f;
    /** Außenradius eines Reagenzglases in Weltunits. */
    public float tubeRadius = 0.42f;
    /** Gesamthöhe eines Reagenzglases in Weltunits. */
    public float tubeHeight = 3.0f;
    /** Mittenabstand zweier Gläser in Weltunits. */
    public float tubeSpacing = 1.15f;
    /** Renderqualität (Auflösung, Tesselierung, Schatten). */
    public FChamberQuality quality = FChamberQuality.BALANCED;
    /** Schaumkrone auf der Flüssigkeitsoberfläche. */
    public boolean foamVisible = true;
    /** Aufsteigende Blasen bei Wertwechsel. */
    public boolean bubblesEnabled = true;
    /** Beschriftung unter den Gläsern. */
    public boolean labelsVisible = true;
    /** Zahlenwert über der Flüssigkeitsoberfläche. */
    public boolean valuesVisible = true;

    public FReactionChamberStyler() {
    }

    /** Setzt alle Properties dieses Presets auf der übergebenen Kammer. */
    public void apply(FReactionChamber chamber) {
        if (chamber == null) {
            return;
        }
        chamber.setTableColor(tableColor);
        chamber.setRackColor(rackColor);
        chamber.setGlassBaseAlpha(glassBaseAlpha);
        chamber.setGlassFresnelPower(glassFresnelPower);
        chamber.setGlassShininess(glassShininess);
        chamber.setAmbientIntensity(ambientIntensity);
        chamber.setTubeRadius(tubeRadius);
        chamber.setTubeHeight(tubeHeight);
        chamber.setTubeSpacing(tubeSpacing);
        chamber.setQuality(quality);
        chamber.setFoamVisible(foamVisible);
        chamber.setBubblesEnabled(bubblesEnabled);
        chamber.setLabelsVisible(labelsVisible);
        chamber.setValuesVisible(valuesVisible);
    }

    // ------------------------------------------------------------------ Presets

    /** Standard "Laboratory Dark" — dunkler Tisch, mattes Gestell, deutliche Glaskante. */
    public static FReactionChamberStyler laboratoryDark() {
        return new FReactionChamberStyler();
    }

    /** Heller Präsentationsmodus: Milchglas-Tisch, wenig Ambient-Kontrast, hohe Qualität. */
    public static FReactionChamberStyler presentation() {
        FReactionChamberStyler s = new FReactionChamberStyler();
        s.tableColor = FColors.hex("#E8EDF2");
        s.rackColor = FColors.hex("#B9C6D2");
        s.ambientIntensity = 0.55f;
        s.glassBaseAlpha = 0.10f;
        s.quality = FChamberQuality.HIGH;
        return s;
    }

    /** Kompaktes Dashboard-Preset: kleinere Gläser, enger gesetzt, ohne Schaum. */
    public static FReactionChamberStyler compact() {
        FReactionChamberStyler s = new FReactionChamberStyler();
        s.tubeRadius = 0.32f;
        s.tubeHeight = 2.3f;
        s.tubeSpacing = 0.86f;
        s.foamVisible = false;
        s.valuesVisible = false;
        return s;
    }

    /** Schnellster Modus für GUI-Builder-Vorschau und schwache Hardware. */
    public static FReactionChamberStyler draft() {
        FReactionChamberStyler s = new FReactionChamberStyler();
        s.quality = FChamberQuality.DRAFT;
        s.foamVisible = false;
        s.bubblesEnabled = false;
        return s;
    }
}
